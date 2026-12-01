package dev.kaku.core.db;

import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Backend SQL de un namespace. Cache en memoria (lectura async segura) + escrituras diferidas
 * y coalescidas a la base de datos (batch de cambios cada par de segundos).
 */
public final class SqlStore implements Store {

    private final Plugin plugin;
    private final Database db;
    private final String namespace;
    private final StorageOperationGate gate;
    private final PendingState state = new PendingState();
    private static final String WATCH_SKIPPED = SqlStore.class.getPackageName();
    private final String watchLabel;
    /**
     * Pone en fila flush, reconciliacion y CAS de este namespace. Va antes que {@code state}, que
     * va antes que {@code db}: ese orden es fijo. Asi el SQL masivo corre sin {@code state} y un
     * put() desde el hilo principal nunca espera a la base de datos.
     */
    private final Object writeOrder = new Object();
    private final AtomicBoolean savePending = new AtomicBoolean(false);
    // Publica los ids persistidos para que otros servers de la red invaliden su cache
    // (modo Network_Shared). Lo inyecta StorageManager cuando hay transporte de red.
    private volatile Consumer<Collection<String>> invalidationPublisher;
    private final List<Consumer<Collection<String>>> invalidationListeners =
            new CopyOnWriteArrayList<>();

    public SqlStore(JavaPlugin plugin, Database db, String namespace,
                    StorageOperationGate gate) {
        this(gate, plugin, db, namespace);
    }

    /**
     * Lo mismo con un {@link Plugin} cualquiera (el que crea {@link StorageManager} con una
     * carpeta de datos explicita). Fabrica y no constructor: otro constructor publico de cuatro
     * argumentos haria ambiguo el {@code new SqlStore(null, ...)} que usan los tests.
     */
    static SqlStore open(Plugin plugin, Database db, String namespace,
                         StorageOperationGate gate) {
        return new SqlStore(gate, plugin, db, namespace);
    }

    private SqlStore(StorageOperationGate gate, Plugin plugin, Database db, String namespace) {
        this.plugin = plugin;
        this.db = db;
        this.namespace = namespace;
        this.gate = gate;
        this.watchLabel = "storage '" + namespace + "'";
        preload();
    }

    private void preload() {
        try {
            synchronized (db) {
                Connection c = db.get();
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT id, value FROM chatalyst_data WHERE namespace = ?")) {
                    ps.setString(1, namespace);
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            state.cache.put(rs.getString("id"), rs.getString("value"));
                        }
                    }
                }
            }
        } catch (Exception failure) {
            db.invalidate();
            // Una lectura fallida NO equivale a un namespace vacio. Continuar permitiria
            // que managers de bans/mail/etc. funcionaran sobre un cache falso y luego
            // reemplazaran filas validas al recuperarse la conexion.
            throw new IllegalStateException("Could not load '" + namespace
                    + "' from the database", failure);
        }
    }

    @Override
    public String get(String id) {
        return shared(() -> state.get(id));
    }

    @Override
    public Map<String, String> all() {
        return shared(state::all);
    }

    @Override
    public void put(String id, String value) {
        shared(() -> {
            state.put(id, value);
            scheduleSave();
        });
    }

    @Override
    public void remove(String id) {
        shared(() -> {
            state.remove(id);
            scheduleSave();
        });
    }

    /**
     * CAS contra la fila real de la base de datos. La escritura condicional final es una sola
     * sentencia (UPDATE o INSERT contra la PK), atomica tanto en MySQL como en SQLite.
     * Cualquier cambio diferido local de la misma clave se materializa antes de comparar.
     */
    @Override
    public boolean compareAndPut(String id, String expected, String value) {
        return shared(() -> compareAndPutUnlocked(id, expected, value));
    }

    private boolean compareAndPutUnlocked(String id, String expected, String value) {
        if (id == null || value == null) return false;
        boolean applied = false;
        boolean persistedPending = false;
        try {
            // writeOrder + state cubren cache, colas y operacion SQL. Sin esto, un flush
            // drenado podia cruzarse con el CAS y dejar el cache mas viejo que la fila.
            synchronized (writeOrder) { synchronized (state) {
                synchronized (db) {
                    Connection c = db.get();
                    // StoreCas lee del cache. Si esa lectura incluye un put/remove aun
                    // diferido, materializamos primero ese estado en SQL; de otro modo el
                    // CAS compararia cinco veces contra una fila deliberadamente atrasada.
                    persistedPending = persistPendingLocked(c, id);

                    if (expected == null) {
                        // Insertar solo si no existe: la PK (namespace, id) rechaza duplicados.
                        try (PreparedStatement ps = c.prepareStatement(
                                "INSERT INTO chatalyst_data (namespace, id, value) VALUES (?, ?, ?)")) {
                            ps.setString(1, namespace);
                            ps.setString(2, id);
                            ps.setString(3, value);
                            try {
                                applied = ps.executeUpdate() == 1;
                            } catch (java.sql.SQLException insertFailure) {
                                // No toda SQLException es una colision de PK. Solo es un CAS
                                // fallido normal si podemos comprobar que la fila ya existe.
                                if (!readRow(c, id).exists()) throw insertFailure;
                                applied = false;
                            }
                        }
                    } else {
                        applied = exactly(c, id, expected, valueMatch -> {
                            try (PreparedStatement ps = c.prepareStatement(
                                    "UPDATE chatalyst_data SET value = ? "
                                            + "WHERE namespace = ? AND id = ? AND " + valueMatch)) {
                                ps.setString(1, value);
                                ps.setString(2, namespace);
                                ps.setString(3, id);
                                ps.setString(4, expected);
                                return ps.executeUpdate() == 1;
                            }
                        });
                    }

                    if (applied) {
                        state.cache.put(id, value);
                        state.dirty.remove(id);
                        state.removed.remove(id);
                    } else {
                        Row row = readRow(c, id);
                        if (row.exists()) state.cache.put(id, row.value());
                        else state.cache.remove(id);
                    }
                }
            } }
        } catch (Throwable t) {
            // Generoso a proposito: este catch tambien atrapa fallos que no son de la
            // conexion, y revalidar de mas solo cuesta un ping. Lo que no puede pasar es
            // quedarse corto — los cinco reintentos del CAS reusarian una conexion muerta.
            db.invalidate();
            plugin.getLogger().warning("compareAndPut failed on '" + namespace + "': " + t.getMessage());
            if (persistedPending) notifyPeers(List.of(id), List.of());
            return false;
        }
        if (applied || persistedPending) notifyPeers(List.of(id), List.of());
        return applied;
    }

    /** DELETE condicional contra la fila real, con la misma serializacion que el CAS de put. */
    @Override
    public boolean compareAndRemove(String id, String expected) {
        return shared(() -> compareAndRemoveUnlocked(id, expected));
    }

    private boolean compareAndRemoveUnlocked(String id, String expected) {
        if (id == null || expected == null) return false;
        boolean applied = false;
        boolean persistedPending = false;
        try {
            synchronized (writeOrder) { synchronized (state) {
                synchronized (db) {
                    Connection c = db.get();
                    persistedPending = persistPendingLocked(c, id);
                    applied = exactly(c, id, expected, valueMatch -> {
                        try (PreparedStatement ps = c.prepareStatement(
                                "DELETE FROM chatalyst_data WHERE namespace = ? AND id = ? AND "
                                        + valueMatch)) {
                            ps.setString(1, namespace);
                            ps.setString(2, id);
                            ps.setString(3, expected);
                            return ps.executeUpdate() == 1;
                        }
                    });
                    if (applied) {
                        state.cache.remove(id);
                        state.dirty.remove(id);
                        state.removed.remove(id);
                    } else {
                        Row row = readRow(c, id);
                        if (row.exists()) state.cache.put(id, row.value());
                        else state.cache.remove(id);
                    }
                }
            } }
        } catch (Throwable t) {
            db.invalidate();
            plugin.getLogger().warning("compareAndRemove failed on '" + namespace + "': "
                    + t.getMessage());
            if (persistedPending) notifyPeers(List.of(id), List.of());
            return false;
        }
        if (applied) notifyPeers(List.of(), List.of(id));
        else if (persistedPending) notifyPeers(List.of(id), List.of());
        return applied;
    }

    /** Una escritura condicional que devuelve si toco la fila. */
    @FunctionalInterface
    private interface ConditionalWrite {
        /** @param valueMatch condicion SQL sobre value, con un unico {@code ?} para el esperado */
        boolean run(String valueMatch) throws java.sql.SQLException;
    }

    private static final String PLAIN_VALUE_MATCH = "value = ?";

    /**
     * Ejecuta {@code write} solo si la fila guarda EXACTAMENTE {@code expected}.
     *
     * <p>En MySQL el {@code value = ?} del CAS compara segun la collation de la columna, que
     * en muchos esquemas no distingue mayusculas ni acentos: un CAS que esperaba "abc" pisaba
     * el "ABC" que otro servidor acababa de escribir. SQLite ya compara en binario, asi que ahi
     * no hace falta nada.
     *
     * <p>Camino normal en MySQL: una sola sentencia que compara los BYTES de la fila con los
     * del esperado (ver {@link Database#exactValueMatch}). Es un viaje a la base de datos.
     *
     * <p>Camino de respaldo, si no se pudo averiguar el juego de caracteres de la columna: se
     * bloquea la fila con FOR UPDATE, se compara en Java caracter a caracter y solo entonces se
     * escribe, todo en una transaccion. Son cinco viajes (abrir transaccion, leer, escribir,
     * confirmar y cerrarla): medido con 40 ms de ida y vuelta, 220 ms por escritura con el hilo
     * que la pidio parado.
     */
    private boolean exactly(Connection c, String id, String expected, ConditionalWrite write)
            throws java.sql.SQLException {
        if (!db.isMySql()) return write.run(PLAIN_VALUE_MATCH);
        String exact = db.exactValueMatch(c);
        if (exact != null) return write.run(exact);
        boolean oldAutoCommit = c.getAutoCommit();
        try {
            c.setAutoCommit(false);
            boolean applied = false;
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT value FROM chatalyst_data WHERE namespace = ? AND id = ? FOR UPDATE")) {
                ps.setString(1, namespace);
                ps.setString(2, id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next() && expected.equals(rs.getString(1))) {
                        applied = write.run(PLAIN_VALUE_MATCH);
                    }
                }
            }
            c.commit();
            return applied;
        } catch (java.sql.SQLException failure) {
            try {
                c.rollback();
            } catch (java.sql.SQLException ignored) {
                // La conexion se invalida igualmente en el catch del llamante.
            }
            throw failure;
        } finally {
            try {
                c.setAutoCommit(oldAutoCommit);
            } catch (java.sql.SQLException ignored) {
                // Idem: una conexion que no acepta esto se descarta y se reabre.
            }
        }
    }

    @Override
    public boolean compareAndPutDurably(String id, String expected, String value) {
        return compareAndPut(id, expected, value);
    }

    /**
     * Version contra la fila real del atajo de {@link Store#putDurably}.
     *
     * <p>El de Store da por hecho el trabajo si el CACHE ya tiene ese valor; con dos
     * servidores sobre la misma base, el cache puede ir atrasado (otro servidor cambio la
     * fila y aun no llego la invalidacion) y el put "durable" volvia true sin escribir nada.
     */
    @Override
    public boolean putDurably(String id, String value) {
        if (id == null || value == null) return false;
        for (int attempt = 0; attempt < StoreCas.DEFAULT_ATTEMPTS; attempt++) {
            Row row = authoritativeRow(id);
            if (row == null) return false;
            if (row.exists() && value.equals(row.value())) return true;
            if (compareAndPut(id, row.exists() ? row.value() : null, value)) return true;
        }
        return false;
    }

    /** Igual que {@link #putDurably}: la ausencia en el cache no prueba que la fila no este. */
    @Override
    public boolean removeDurably(String id) {
        if (id == null) return false;
        for (int attempt = 0; attempt < StoreCas.DEFAULT_ATTEMPTS; attempt++) {
            Row row = authoritativeRow(id);
            if (row == null) return false;
            if (!row.exists()) return true;
            if (compareAndRemove(id, row.value())) return true;
        }
        return false;
    }

    /** La fila tal como esta en la base ahora mismo (y el cache al dia), o null si falla. */
    private Row authoritativeRow(String id) {
        return shared(() -> {
            boolean persistedPending = false;
            Row row;
            try {
                synchronized (writeOrder) { synchronized (state) {
                    synchronized (db) {
                        Connection c = db.get();
                        persistedPending = persistPendingLocked(c, id);
                        row = readRow(c, id);
                        if (row.exists()) state.cache.put(id, row.value());
                        else state.cache.remove(id);
                    }
                } }
            } catch (Throwable t) {
                db.invalidate();
                plugin.getLogger().warning("Could not read '" + id + "' from '" + namespace
                        + "': " + t.getMessage());
                if (persistedPending) notifyPeers(List.of(id), List.of());
                return null;
            }
            if (persistedPending) notifyPeers(List.of(id), List.of());
            return row;
        });
    }

    @Override
    public boolean compareAndRemoveDurably(String id, String expected) {
        return compareAndRemove(id, expected);
    }

    /** Debe llamarse con {@code writeOrder}, {@code state} y {@code db} bloqueados, en ese orden. */
    private boolean persistPendingLocked(Connection c, String id) throws java.sql.SQLException {
        if (state.removed.contains(id)) {
            try (PreparedStatement ps = c.prepareStatement(
                    "DELETE FROM chatalyst_data WHERE namespace = ? AND id = ?")) {
                ps.setString(1, namespace);
                ps.setString(2, id);
                ps.executeUpdate();
            }
            state.removed.remove(id);
            state.dirty.remove(id);
            return true;
        }
        if (!state.dirty.contains(id)) return false;
        String pending = state.cache.get(id);
        if (pending == null) {
            throw new java.sql.SQLException("Dirty key '" + id + "' has no cached value");
        }
        try (PreparedStatement ps = c.prepareStatement(
                "REPLACE INTO chatalyst_data (namespace, id, value) VALUES (?, ?, ?)")) {
            ps.setString(1, namespace);
            ps.setString(2, id);
            ps.setString(3, pending);
            ps.executeUpdate();
        }
        state.dirty.remove(id);
        state.removed.remove(id);
        return true;
    }

    private Row readRow(Connection c, String id) throws java.sql.SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT value FROM chatalyst_data WHERE namespace = ? AND id = ?")) {
            ps.setString(1, namespace);
            ps.setString(2, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? new Row(true, rs.getString(1)) : new Row(false, null);
            }
        }
    }

    private void scheduleSave() {
        if (savePending.compareAndSet(false, true)) {
            try {
                plugin.getServer().getAsyncScheduler().runDelayed(plugin, t -> {
                    savePending.set(false);
                    flushNow();
                }, 2, TimeUnit.SECONDS);
            } catch (Throwable t) {
                // Durante el apagado el scheduler puede estar cerrado. Los ids siguen en
                // dirty/removed y StorageManager hace un flush sincrono antes de cerrar DB.
                savePending.set(false);
                if (plugin.isEnabled()) {
                    plugin.getLogger().warning("Could not schedule save for '" + namespace
                            + "': " + t.getMessage());
                }
            }
        }
    }

    @Override
    public boolean flushNow() {
        return shared(this::flushNowUnlocked);
    }

    private boolean flushNowUnlocked() {
        List<String> upserts;
        List<String> deletes;
        boolean complete = true;
        synchronized (writeOrder) {
            Map<String, String> values = new HashMap<>();
            // Se captura bajo state y se escribe sin el: mientras corre el batch, un put() o
            // remove() solo vuelve a marcar la clave y sale en el siguiente flush.
            synchronized (state) {
                if (state.dirty.isEmpty() && state.removed.isEmpty()) return true;
                upserts = drain(state.dirty);
                deletes = drain(state.removed);
                if (upserts.isEmpty() && deletes.isEmpty()) return true;
                for (String id : upserts) {
                    String value = state.cache.get(id);
                    if (value != null) values.put(id, value);
                }
            }
            Rejected rejected;
            try {
                rejected = writeBatch(values, deletes);
            } catch (Throwable t) {
                db.invalidate();
                requeue(upserts, deletes);
                plugin.getLogger().warning("Could not save '" + namespace + "' to the DB: " + t.getMessage());
                try {
                    scheduleSave();
                } catch (Throwable ignored) {
                    // apagado: el shutdown vuelve a llamar flushNow() de todas formas
                }
                return false;
            }
            if (!rejected.isEmpty()) {
                // Solo las filas que la base rechazo vuelven a la cola; el resto ya esta escrito.
                requeue(new ArrayList<>(rejected.upserts().keySet()),
                        new ArrayList<>(rejected.deletes().keySet()));
                upserts = new ArrayList<>(upserts);
                upserts.removeAll(rejected.upserts().keySet());
                deletes = new ArrayList<>(deletes);
                deletes.removeAll(rejected.deletes().keySet());
                warnRejected(rejected);
                try {
                    scheduleSave();
                } catch (Throwable ignored) {
                    // apagado: el shutdown vuelve a llamar flushNow() de todas formas
                }
                complete = false;
            }
            forgetWarnings(upserts, deletes);
        }
        // Solo los ids que de verdad quedaron escritos; mientras quede uno sin guardar, false
        // (lo usan el apagado, el reload y el import).
        notifyPeers(upserts, deletes);
        return complete;
    }

    /** Filas que la base rechazo con la conexion sana: id -> motivo, por tipo de escritura. */
    record Rejected(Map<String, String> upserts, Map<String, String> deletes) {
        static final Rejected NONE = new Rejected(Map.of(), Map.of());

        boolean isEmpty() {
            return upserts.isEmpty() && deletes.isEmpty();
        }
    }

    // Lo ya avisado ("put:id" o "delete:id" -> motivo): una fila rechazada se reintenta cada
    // 2 s, pero la consola solo lo cuenta una vez por id y motivo.
    private final Map<String, String> warnedRejections = new ConcurrentHashMap<>();

    private void warnRejected(Rejected rejected) {
        rejected.upserts().forEach((id, reason) -> warnRejected("put:" + id,
                "The database rejected row '" + id + "' of '" + namespace + "' (" + reason
                        + "); it stays in memory and is retried, the rest was saved", reason));
        rejected.deletes().forEach((id, reason) -> warnRejected("delete:" + id,
                "The database rejected the removal of row '" + id + "' of '" + namespace + "' ("
                        + reason + "); it is retried, the rest was saved", reason));
    }

    private void warnRejected(String key, String message, String reason) {
        String before = warnedRejections.put(key, reason);
        if (!reason.equals(before)) plugin.getLogger().warning(message);
    }

    private void forgetWarnings(List<String> upserts, List<String> deletes) {
        if (warnedRejections.isEmpty()) return;
        // Guardada la fila (con un put o con un borrado) caduca cualquier aviso suyo: si no,
        // un put rechazado y luego borrado dejaria su entrada para siempre.
        for (String id : upserts) forgetWarning(id);
        for (String id : deletes) forgetWarning(id);
    }

    private void forgetWarning(String id) {
        warnedRejections.remove("put:" + id);
        warnedRejections.remove("delete:" + id);
    }

    /**
     * Escribe el lote en UNA transaccion (un commit, no uno por fila: en SQLite 300 filas pasan
     * de ~1,6 s a ~6 ms con el monitor de la base tomado). Los ids van ordenados para que dos
     * servidores que vuelcan el mismo namespace compartido tomen los bloqueos en el mismo orden.
     *
     * <p>Si la base rechaza el lote con la conexion sana (una fila que no acepta), se repite
     * fila a fila en autocommit y se devuelven solo las que fallen: una fila mala no bloquea
     * las demas ni los DELETE. Si la conexion no responde se relanza y se reencola todo.
     */
    private Rejected writeBatch(Map<String, String> values, List<String> deletes) throws Exception {
        java.util.SortedMap<String, String> upserts = new java.util.TreeMap<>(values);
        List<String> removals = new ArrayList<>(new java.util.TreeSet<>(deletes));
        synchronized (db) {
            Connection c = db.get();
            java.sql.SQLException batchFailure;
            boolean oldAutoCommit = c.getAutoCommit();
            try {
                c.setAutoCommit(false);
                try {
                    upsertBatch(c, upserts);
                    deleteBatch(c, removals);
                    c.commit();
                    batchFailure = null;
                } catch (java.sql.SQLException failure) {
                    try {
                        c.rollback();
                    } catch (java.sql.SQLException rollbackFailure) {
                        failure.addSuppressed(rollbackFailure);
                    }
                    batchFailure = failure;
                }
            } finally {
                // Si no se puede volver a autocommit la excepcion sale: el llamante invalida la
                // conexion y reencola todo (reescribir lo ya confirmado es idempotente).
                c.setAutoCommit(oldAutoCommit);
            }
            if (batchFailure == null) return Rejected.NONE;
            if (!alive(c)) throw batchFailure;
            return rowByRow(c, upserts, removals);
        }
    }

    private void upsertBatch(Connection c, Map<String, String> values)
            throws java.sql.SQLException {
        if (values.isEmpty()) return;
        // REPLACE INTO funciona igual en MySQL y SQLite (upsert por PK).
        try (PreparedStatement ps = c.prepareStatement(
                "REPLACE INTO chatalyst_data (namespace, id, value) VALUES (?, ?, ?)")) {
            for (Map.Entry<String, String> entry : values.entrySet()) {
                ps.setString(1, namespace);
                ps.setString(2, entry.getKey());
                ps.setString(3, entry.getValue());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private void deleteBatch(Connection c, List<String> deletes) throws java.sql.SQLException {
        if (deletes.isEmpty()) return;
        try (PreparedStatement ps = c.prepareStatement(
                "DELETE FROM chatalyst_data WHERE namespace = ? AND id = ?")) {
            for (String id : deletes) {
                ps.setString(1, namespace);
                ps.setString(2, id);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    /** Se llama con el autocommit ya restaurado: cada fila es su propia escritura. */
    private Rejected rowByRow(Connection c, Map<String, String> values, List<String> deletes)
            throws java.sql.SQLException {
        Map<String, String> badUpserts = new java.util.LinkedHashMap<>();
        Map<String, String> badDeletes = new java.util.LinkedHashMap<>();
        if (!values.isEmpty()) {
            try (PreparedStatement ps = c.prepareStatement(
                    "REPLACE INTO chatalyst_data (namespace, id, value) VALUES (?, ?, ?)")) {
                for (Map.Entry<String, String> entry : values.entrySet()) {
                    ps.setString(1, namespace);
                    ps.setString(2, entry.getKey());
                    ps.setString(3, entry.getValue());
                    try {
                        ps.executeUpdate();
                    } catch (java.sql.SQLException failure) {
                        if (!alive(c)) throw failure;
                        badUpserts.put(entry.getKey(), String.valueOf(failure.getMessage()));
                    }
                }
            }
        }
        if (!deletes.isEmpty()) {
            try (PreparedStatement ps = c.prepareStatement(
                    "DELETE FROM chatalyst_data WHERE namespace = ? AND id = ?")) {
                for (String id : deletes) {
                    ps.setString(1, namespace);
                    ps.setString(2, id);
                    try {
                        ps.executeUpdate();
                    } catch (java.sql.SQLException failure) {
                        if (!alive(c)) throw failure;
                        badDeletes.put(id, String.valueOf(failure.getMessage()));
                    }
                }
            }
        }
        return new Rejected(badUpserts, badDeletes);
    }

    /**
     * La conexion sigue sana tras un fallo: entonces fue la fila. Si no responde NO se sigue
     * fila a fila (cada intento esperaria el socketTimeout).
     */
    private static boolean alive(Connection c) {
        try {
            return !c.isClosed() && c.isValid(2);
        } catch (java.sql.SQLException failure) {
            return false;
        }
    }

    /**
     * Un fallo de I/O no debe perder escrituras que siguen en cache. Durante el batch el estado
     * pudo cambiar, asi que cada id solo vuelve a su cola si esa intencion sigue vigente: un id
     * borrado no se reescribe, y un id recreado no se borra.
     */
    private void requeue(List<String> upserts, List<String> deletes) {
        synchronized (state) {
            for (String id : upserts) {
                if (state.cache.containsKey(id)) state.dirty.add(id);
            }
            for (String id : deletes) {
                if (!state.cache.containsKey(id)) state.removed.add(id);
            }
        }
    }

    /** La parte de {@link #put} que toca a los hilos de juego, sin el guardado programado. */
    void markPut(String id, String value) {
        state.put(id, value);
    }

    // Todo lo que puede esperar a la base de datos o al candado de una operacion exclusiva
    // pasa por aqui, asi que aqui se mide: si quien llama es un hilo de tick y espero mas de
    // un tick, ServerThreadWatch apunta la linea que lo provoco.
    private <T> T shared(Supplier<T> operation) {
        return dev.kaku.core.thread.ServerThreadWatch.timed(watchLabel, WATCH_SKIPPED, () -> {
            java.util.concurrent.locks.Lock lock = gate.shared();
            lock.lock();
            try {
                return operation.get();
            } finally {
                lock.unlock();
            }
        });
    }

    private void shared(Runnable operation) {
        shared(() -> {
            operation.run();
            return null;
        });
    }

    /** Extrae de forma atomica (por id) el contenido actual del set concurrente.
     *  Package-private para poder testear la semantica de no-perdida bajo concurrencia. */
    static List<String> drain(Set<String> set) {
        if (set.isEmpty()) return List.of();
        List<String> out = new ArrayList<>();
        for (String id : set) {
            if (set.remove(id)) out.add(id);
        }
        return out;
    }

    /** Inyectado por StorageManager cuando hay red compartida con transporte activo. */
    void setInvalidationPublisher(Consumer<Collection<String>> publisher) {
        this.invalidationPublisher = publisher;
    }

    @Override
    public void addInvalidationListener(Consumer<Collection<String>> listener) {
        if (listener != null) invalidationListeners.add(listener);
    }

    /**
     * Quita los listeners de invalidacion cuya clase es de {@code owner} (el plugin que se
     * apaga). Hilos: cualquiera. La lista es copy-on-write: un aviso que ya estaba recorriendola
     * puede llamar una ultima vez al listener quitado, pero ninguno empezado despues lo vera.
     *
     * @return cuantos se quitaron
     */
    int removeInvalidationListenersOwnedBy(ClassLoader owner) {
        int before = invalidationListeners.size();
        invalidationListeners.removeIf(listener -> listener.getClass().getClassLoader() == owner);
        return before - invalidationListeners.size();
    }

    /** Cuantos listeners de invalidacion hay (para tests). */
    int invalidationListenerCount() {
        return invalidationListeners.size();
    }

    /** Si hay publicador de red enchufado ahora mismo (para tests). */
    boolean hasInvalidationPublisher() {
        return invalidationPublisher != null;
    }

    private void notifyPeers(List<String> upserts, List<String> deletes) {
        Consumer<Collection<String>> publisher = this.invalidationPublisher;
        if (publisher == null || (upserts.isEmpty() && deletes.isEmpty())) return;
        List<String> ids = new ArrayList<>(upserts.size() + deletes.size());
        ids.addAll(upserts);
        ids.addAll(deletes);
        try {
            publisher.accept(ids);
        } catch (Throwable t) {
            plugin.getLogger().warning("Could not broadcast cache invalidation for '"
                    + namespace + "': " + t.getMessage());
        }
    }

    /**
     * Re-lee de la base de datos las filas indicadas (invalidacion llegada de otro server).
     * Las entradas con cambios locales pendientes (dirty/removed) NO se tocan: lo local
     * gana hasta que se persista.
     */
    void refreshFromDatabase(Collection<String> ids) {
        if (ids == null || ids.isEmpty()) return;
        shared(() -> refreshFromDatabaseUnlocked(ids));
    }

    private void refreshFromDatabaseUnlocked(Collection<String> ids) {
        List<String> refreshed = new ArrayList<>();
        try {
            // writeOrder como en la reconciliacion completa: un flush que ya dreno una clave
            // (no esta en dirty) y aun no la escribio dejaba que esta lectura pusiera en el
            // cache la fila VIEJA, y el flush escribia despues la nueva: cache y base
            // quedaban distintos hasta el siguiente sondeo, y un leer-modificar-escribir
            // local partia del valor antiguo.
            synchronized (writeOrder) { synchronized (state) {
                synchronized (db) {
                    Connection c = db.get();
                    try (PreparedStatement ps = c.prepareStatement(
                            "SELECT value FROM chatalyst_data WHERE namespace = ? AND id = ?")) {
                        for (String id : ids) {
                            if (id == null) continue;
                            if (state.dirty.contains(id) || state.removed.contains(id)) continue;
                            ps.setString(1, namespace);
                            ps.setString(2, id);
                            try (ResultSet rs = ps.executeQuery()) {
                                if (rs.next()) {
                                    state.cache.put(id, rs.getString(1));
                                } else {
                                    state.cache.remove(id);
                                }
                                refreshed.add(id);
                            }
                        }
                    }
                }
            } }
        } catch (Throwable t) {
            db.invalidate();
            plugin.getLogger().warning("Could not refresh '" + namespace + "' from the DB: "
                    + t.getMessage());
            // Sin return: los ids que SI se releyeron ya cambiaron en el cache, y si no se
            // avisa a los managers con segunda cache (titulos, colores...) se quedan con el
            // valor viejo para siempre: el sondeo de despues ve cache y SQL iguales y calla.
        }
        if (!refreshed.isEmpty()) {
            List<String> immutable = List.copyOf(refreshed);
            for (Consumer<Collection<String>> listener : invalidationListeners) {
                try {
                    listener.accept(immutable);
                } catch (Throwable t) {
                    plugin.getLogger().warning("Cache listener failed for '" + namespace
                            + "': " + t.getMessage());
                }
            }
        }
    }

    /**
     * Reconciliacion completa usada como red de seguridad de Network_Shared. Redis sigue
     * dando invalidacion inmediata, pero este sondeo evita caches eternamente obsoletos si
     * el transporte esta apagado, reiniciandose o pierde un paquete.
     */
    void refreshAllFromDatabase() {
        try {
            refreshAllFromDatabaseOrThrow();
        } catch (RuntimeException failure) {
            plugin.getLogger().warning("Could not reconcile '" + namespace
                    + "' from the DB: " + failure.getMessage());
        }
    }

    /** Variante fail-fast usada por el reload transaccional para poder hacer rollback. */
    void refreshAllFromDatabaseOrThrow() {
        shared(this::refreshAllFromDatabaseUnlocked);
    }

    private void refreshAllFromDatabaseUnlocked() {
        List<String> refreshed = new ArrayList<>();
        try {
            // writeOrder impide que corra un flush a la vez: lo drenado y aun sin escribir no
            // esta en dirty, y esta lectura lo revertiria. Lo que se marque durante el SELECT
            // si esta en dirty y la fusion de abajo lo respeta.
            synchronized (writeOrder) {
                Map<String, String> authoritative = db.read(this::readNamespace);
                synchronized (state) {
                Set<String> ids = new java.util.HashSet<>(state.cache.keySet());
                ids.addAll(authoritative.keySet());
                for (String id : ids) {
                    if (state.dirty.contains(id) || state.removed.contains(id)) continue;
                    String next = authoritative.get(id);
                    String previous = state.cache.get(id);
                    if (next == null) state.cache.remove(id);
                    else state.cache.put(id, next);
                    if (!java.util.Objects.equals(previous, next)) refreshed.add(id);
                }
                }
            }
        } catch (Exception failure) {
            db.invalidate();
            throw new IllegalStateException("could not reconcile '" + namespace + "'", failure);
        }
        notifyLocalListeners(refreshed);
    }

    private Map<String, String> readNamespace(Connection c) throws java.sql.SQLException {
        Map<String, String> rows = new HashMap<>();
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT id, value FROM chatalyst_data WHERE namespace = ?")) {
            ps.setString(1, namespace);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.put(rs.getString(1), rs.getString(2));
                }
            }
        }
        return rows;
    }

    private void notifyLocalListeners(Collection<String> refreshed) {
        if (refreshed == null || refreshed.isEmpty()) return;
        List<String> immutable = List.copyOf(refreshed);
        for (Consumer<Collection<String>> listener : invalidationListeners) {
            try {
                listener.accept(immutable);
            } catch (Throwable t) {
                plugin.getLogger().warning("Cache listener failed for '" + namespace
                        + "': " + t.getMessage());
            }
        }
    }

    private record Row(boolean exists, String value) {
    }

    /** Estado mutable de una clave y su intencion pendiente, atomico por operacion. */
    static final class PendingState {
        private final Map<String, String> cache = new ConcurrentHashMap<>();
        private final Set<String> dirty = ConcurrentHashMap.newKeySet();
        private final Set<String> removed = ConcurrentHashMap.newKeySet();

        String get(String id) {
            return cache.get(id);
        }

        synchronized Map<String, String> all() {
            return new HashMap<>(cache);
        }

        synchronized void put(String id, String value) {
            cache.put(id, value);
            removed.remove(id);
            dirty.add(id);
        }

        synchronized void remove(String id) {
            cache.remove(id);
            dirty.remove(id);
            removed.add(id);
        }

        synchronized boolean isConsistent(String id) {
            return cache.containsKey(id) ? !removed.contains(id) : !dirty.contains(id);
        }
    }
}
