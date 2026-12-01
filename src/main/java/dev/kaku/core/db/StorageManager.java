package dev.kaku.core.db;

import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import dev.kaku.core.util.StableServerIdentity;

/**
 * Decide el backend de persistencia segun config (Database.Enabled): base de datos (SQLite/
 * MySQL) o archivos YAML. Entrega un {@link Store} por namespace y los cierra al apagar.
 */
public final class StorageManager {

    private final Plugin plugin;
    /**
     * Carpeta de datos dada por quien crea el almacenamiento, o null = la de siempre
     * ({@code <carpeta del plugin>/data}, con los constructores y metodos de antes).
     */
    private final Path explicitDataDir;
    private Database database;
    private boolean useSql;
    // Prefijo aplicado a cada namespace. Vacio = datos compartidos por toda la red;
    // "<serverId>:" = cada server guarda lo suyo aparte aunque compartan la misma base de datos.
    private String prefix = "";
    private boolean shared;
    private String serverTag;
    private final Map<String, Store> stores = new ConcurrentHashMap<>();
    private final StorageOperationGate operationGate = new StorageOperationGate();
    private StorageProfile activeProfile;
    private long activeRefreshSeconds;
    // Transporte de red para invalidar caches de otros servers (modo Network_Shared).
    private volatile BiConsumer<String, Collection<String>> invalidationPublisher;
    // El sondeo se reprograma a si mismo desde un hilo async: la generacion invalida la
    // cadena anterior cuando un reload la sustituye o el apagado la corta.
    private volatile io.papermc.paper.threadedregions.scheduler.ScheduledTask refreshTask;
    private final java.util.concurrent.atomic.AtomicLong refreshGeneration =
            new java.util.concurrent.atomic.AtomicLong();

    // Avisos de "la conexion cambio y los Store se releyeron": cada plugin refresca ahi sus
    // segundas caches. Copy-on-write: se recorre sin candado y se suelta por cargador.
    private final List<Runnable> reconnectListeners = new CopyOnWriteArrayList<>();
    // Pone en fila bindNetworkInvalidation y unbindOwnedBy: sin el, soltar el publicador de
    // un plugin podria borrar el que otro acaba de enchufar.
    private final Object publisherLock = new Object();

    public StorageManager(JavaPlugin plugin) {
        this.plugin = plugin;
        this.explicitDataDir = null;
    }

    /**
     * Almacenamiento cuyos archivos viven en {@code dataDir} y no en la carpeta de
     * {@code plugin}: los YAML ({@code <dataDir>/<namespace>.yml}), el SQLite
     * ({@code <dataDir>/chatalyst.db}), {@code server-id.txt} y {@code .sql-import.json}.
     * Con esta sobrecarga nada del almacenamiento llama a {@code plugin.getDataFolder()}.
     *
     * <p>Del plugin se siguen usando la config ({@code Database.*}), el log, el planificador
     * async (guardado diferido y sondeo de red, ambos de Paper/Folia) y el puerto para migrar
     * la identidad antigua. Es para el core: Kaku crea UN almacenamiento y lo apunta a la
     * carpeta donde ya estan los datos (p. ej. {@code plugins/Chatalyst/data}).
     *
     * <p>Hilos: construir no toca disco; {@link #init()} se llama como hoy, al encender.
     *
     * @param dataDir carpeta de datos; se crea al abrir el primer archivo
     */
    public StorageManager(Plugin plugin, Path dataDir) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.explicitDataDir = Objects.requireNonNull(dataDir, "dataDir");
    }

    /** La carpeta de datos en uso: la explicita, o {@code <carpeta del plugin>/data}. */
    public Path dataDirectory() {
        return explicitDataDir != null ? explicitDataDir
                : new java.io.File(plugin.getDataFolder(), "data").toPath();
    }

    // Los constructores de antes reciben un JavaPlugin, asi que sin carpeta explicita el cast
    // es seguro: ese camino crea las mismas piezas, con las mismas llamadas, que antes.
    private Database newDatabase() {
        return explicitDataDir == null ? new Database((JavaPlugin) plugin)
                : new Database(plugin, explicitDataDir);
    }

    private Store newYamlStore(String namespace) {
        return explicitDataDir == null ? new YamlStore((JavaPlugin) plugin, namespace)
                : new YamlStore(plugin, explicitDataDir, namespace);
    }

    private SqlStore newSqlStore(String namespace) {
        return explicitDataDir == null
                ? new SqlStore((JavaPlugin) plugin, database, namespace, operationGate)
                : SqlStore.open(plugin, database, namespace, operationGate);
    }

    private String resolveIdentity(String configuredId) {
        return explicitDataDir == null
                ? StableServerIdentity.resolve((JavaPlugin) plugin, configuredId)
                : StableServerIdentity.resolve(explicitDataDir, configuredId, plugin.getLogger());
    }

    /**
     * Las carpetas de datos con un almacenamiento abierto en este servidor, y de quien. Es de
     * la clase (cargada una vez, por Kaku), asi que la comparten todos los plugins.
     */
    private static final Map<Path, StorageManager> OPEN = new ConcurrentHashMap<>();

    /** La carpeta que este almacenamiento tiene reservada en {@link #OPEN}; null si ninguna. */
    private Path claimedDir;

    /**
     * Reserva la carpeta de datos, o falla si ya hay otro almacenamiento abierto en ella. Dos
     * sobre los mismos archivos se pisarian (YAML), se bloquearian (SQLite) o cada uno tendria
     * su propia cache de las mismas filas (MySQL). Es lo que pasaria con un plugin compilado
     * para una version de la familia en la que cada uno abria el suyo (un Chatalyst antiguo con
     * este Kaku): asi no arranca, en vez de escribir a la vez que el de Kaku.
     */
    private void claimDataDirectory() {
        Path folder = dataDirectory().toAbsolutePath().normalize();
        StorageManager holder = OPEN.putIfAbsent(folder, this);
        if (holder != null && holder != this) {
            String owner = holder.plugin.getName();
            throw new IllegalStateException("another storage is already open on " + folder
                    + " (opened by " + (owner == null ? "another plugin" : owner) + "). Only Kaku"
                    + " opens the storage of the family: a plugin that opens its own was built"
                    + " for an older Kaku and must be updated");
        }
        claimedDir = folder;
    }

    private void releaseDataDirectory() {
        Path folder = claimedDir;
        claimedDir = null;
        if (folder != null) OPEN.remove(folder, this);
    }

    public void init() {
        claimDataDirectory();
        activeProfile = configuredProfile();
        if (activeProfile.enabled()) {
            database = newDatabase();
            useSql = database.connect(); // falla cerrado: nunca sustituye una DB por YAML vacio
        }
        // Modo de red: el dueño decide si los servers comparten datos (network) o cada uno
        // los suyos (separacion). Solo aplica con base de datos compartida (MySQL); SQLite y
        // YAML ya son por-servidor. Si separa y no da Server_Id, usamos el nombre del mundo
        // principal / el puerto como identificador para que sea unico sin configurar nada.
        shared = activeProfile.shared();
        // Storage identity is deliberately independent from runtime Proxy/Redis identity.
        // Changing a transport id must never silently rename persistent namespaces.
        String configuredStorageId = plugin.getConfig().getString("Database.Server_Id", "");
        serverTag = activeProfile.serverId();
        migrateLegacyIdentity(configuredStorageId);
        if (useSql && !shared) {
            prefix = serverTag() + ":";
            plugin.getLogger().info("Database mode: per-server (data isolated as '" + serverTag() + "').");
        } else if (useSql) {
            plugin.getLogger().info("Database mode: network-shared (data shared across servers).");
            if (database.isMySql()) startSharedRefresh(configuredRefreshSeconds());
        }
        // Antes de que ningun modulo abra su Store: si no, cargaria el namespace SQL vacio y
        // su primera escritura convertiria los datos del YAML en conflictos.
        if (useSql && plugin.getConfig().getBoolean("Database.Import_Yaml_On_Start", true)) {
            YamlSqlImporter.Report report;
            try {
                report = importYaml(YamlSqlImporter.Options.AUTOMATIC);
            } catch (Exception failure) {
                // Sin leer marcas ni limites no se importo ningun namespace: abrir los Store
                // daria a cada modulo el SQL sin los datos del YAML. Se para el arranque; es
                // cierto que no se escribio nada.
                throw new IllegalStateException("the YAML -> SQL import could not run (the YAML"
                        + " files are untouched; set Database.Import_Yaml_On_Start: false to"
                        + " start without it): " + safeFailure(failure), failure);
            }
            blockFailedImports(report);
        }
    }

    /**
     * Namespaces SQL cuyo import del arranque fallo sin haberse importado nunca, con el motivo.
     * {@link #store} se niega a abrirlos: con el SQL vacio, su primera escritura convertiria los
     * datos del YAML en conflictos (y p. ej. los baneados entrarian).
     */
    private final Map<String, String> blockedImports = new ConcurrentHashMap<>();

    private void blockFailedImports(YamlSqlImporter.Report report) {
        Map<String, YamlSqlImporter.NamespaceResult> failed = new java.util.LinkedHashMap<>();
        for (YamlSqlImporter.NamespaceResult result : report.namespaces()) {
            if (result.outcome() == YamlSqlImporter.Outcome.FAILED
                    && result.sqlNamespace() != null) {
                failed.put(result.sqlNamespace(), result);
            }
        }
        if (failed.isEmpty()) return;
        // Un namespace ya importado antes cuyo .yml se estropeo despues tambien sale FAILED
        // (el importador lee el YAML antes de mirar la marca): sus datos SI estan en SQL y se
        // abre. Si no se puede saber, se bloquea: mejor no arrancar ese modulo que vaciarlo.
        java.util.Set<String> importedBefore = new java.util.HashSet<>();
        try {
            for (YamlSqlImporter.NamespaceStatus status : importStatus()) {
                if (status.importedAt() != null) importedBefore.add(status.sqlNamespace());
            }
        } catch (Exception failure) {
            plugin.getLogger().warning("Could not read which namespaces were imported before;"
                    + " every failed one stays closed: " + safeFailure(failure));
        }
        for (Map.Entry<String, YamlSqlImporter.NamespaceResult> entry : failed.entrySet()) {
            if (importedBefore.contains(entry.getKey())) continue;
            YamlSqlImporter.NamespaceResult result = entry.getValue();
            String reason = result.yamlNamespace() + ".yml could not be imported into the"
                    + " database (" + result.problem() + ")";
            blockedImports.put(entry.getKey(), reason);
            plugin.getLogger().severe("Storage '" + entry.getKey() + "' will not open: " + reason
                    + ". Fix the cause and restart, move that file out of the data folder, or"
                    + " set Database.Import_Yaml_On_Start: false.");
        }
    }

    /**
     * Namespaces que el codigo pide con {@link #perServerStore}. El importador necesita
     * saberlo de antemano para dar a cada YAML su namespace SQL real; un test comprueba que
     * esta lista y las llamadas del codigo no se separen.
     */
    static final java.util.Set<String> PER_SERVER_NAMESPACES = java.util.Set.of(
            "market", "market_claims", "market_history", "market_credits",
            "market_negotiation_escrow", "market_settlements", "market_publish_drafts",
            "market_watch", "market_notices", "market_bans", "market_admin_log",
            "trade_escrow", "staff_inventories", "staff_mode_return",
            "marriages", "marriage_bank", "marriage_money", "tag-reward-pending",
            "live_event_arena", "live_event_players", "voice-external-mutes",
            dev.kaku.core.spi.ShopBridgeQueue.NAMESPACE);

    /** Namespace SQL real que usaria el Store de {@code namespace} con esta configuracion. */
    static String sqlNamespace(String namespace, boolean shared, String serverTag) {
        if (!shared) return serverTag + ":" + namespace;
        return PER_SERVER_NAMESPACES.contains(namespace) ? serverTag + "_" + namespace : namespace;
    }

    private YamlSqlImporter importer() {
        return new YamlSqlImporter(dataDirectory(),
                database, serverTag(), ns -> sqlNamespace(ns, shared, serverTag()),
                plugin.getLogger(), java.time.Clock.systemUTC());
    }

    /**
     * Importa (o simula) los YAML pendientes. Con managers vivos se hace bajo el lock
     * exclusivo, como un reload: primero se vuelca lo pendiente, y despues los Store ya
     * abiertos releen sus filas y avisan a las segundas caches.
     */
    public YamlSqlImporter.Report importYaml(YamlSqlImporter.Options options) throws Exception {
        if (!useSql || database == null) {
            throw new IllegalStateException("Database.Enabled is false");
        }
        // La simulacion no escribe nada: con el candado compartido no para las lecturas de
        // los Store mientras lee YAML y SQL. El import real si va en exclusiva, como un reload.
        java.util.concurrent.locks.Lock lock = options.dryRun()
                ? operationGate.shared() : operationGate.exclusive();
        lock.lock();
        try {
            if (!options.dryRun()) {
                for (Store store : stores.values()) {
                    if (!store.flushNow()) {
                        throw new IllegalStateException("pending storage data could not be"
                                + " flushed; nothing was imported");
                    }
                }
            }
            YamlSqlImporter.Report report = importer().run(options);
            for (YamlSqlImporter.NamespaceResult result : report.namespaces()) {
                if (!options.dryRun() && result.sqlNamespace() != null
                        && (result.outcome() == YamlSqlImporter.Outcome.IMPORTED
                        || result.outcome() == YamlSqlImporter.Outcome.ALREADY_IMPORTED)) {
                    blockedImports.remove(result.sqlNamespace());
                }
                if (result.outcome() != YamlSqlImporter.Outcome.IMPORTED
                        || result.inserted() == 0) {
                    continue;
                }
                if (stores.get(result.sqlNamespace()) instanceof SqlStore sql) {
                    try {
                        sql.refreshAllFromDatabaseOrThrow();
                    } catch (RuntimeException failure) {
                        plugin.getLogger().severe("Imported '" + result.sqlNamespace()
                                + "' but its live cache could not be refreshed; restart the"
                                + " server: " + safeFailure(failure));
                    }
                }
            }
            return report;
        } finally {
            lock.unlock();
        }
    }

    /** Estado por namespace para /chatalyst storage status; vacio con backend YAML. */
    public java.util.List<YamlSqlImporter.NamespaceStatus> importStatus() throws Exception {
        if (!useSql || database == null) return java.util.List.of();
        java.util.concurrent.locks.Lock lock = operationGate.shared();
        lock.lock();
        try {
            return importer().status();
        } finally {
            lock.unlock();
        }
    }

    public boolean networkShared() {
        return shared;
    }

    public boolean usingMySql() {
        return useSql && database != null && database.isMySql();
    }

    /** El backend en uso, para consolas y paneles: {@code YAML}, {@code SQLITE} o {@code MYSQL}. */
    public String backendName() {
        if (!useSql) return "YAML";
        return usingMySql() ? "MYSQL" : "SQLITE";
    }

    /**
     * {@code Database.Server_Id} tal como lo escribio el dueño (vacio si no lo fijo), de la
     * configuracion de quien es dueño de este almacenamiento (Kaku). Para codigo que necesita
     * el valor configurado y no el ya resuelto ({@link #serverTag()}), p. ej. para decidir
     * entre varias fuentes de identidad de red.
     */
    public String configuredServerId() {
        String configured = plugin.getConfig().getString("Database.Server_Id", "");
        return configured == null ? "" : configured;
    }

    private void startSharedRefresh(long seconds) {
        stopSharedRefresh();
        activeRefreshSeconds = seconds;
        long generation = refreshGeneration.get();
        scheduleSharedRefresh(seconds, generation, new java.util.concurrent.atomic.AtomicInteger());
    }

    private void stopSharedRefresh() {
        refreshGeneration.incrementAndGet();
        io.papermc.paper.threadedregions.scheduler.ScheduledTask task = refreshTask;
        refreshTask = null;
        if (task != null) task.cancel();
    }

    /**
     * Un namespace cada vez, repartidos por el intervalo: leerlos todos seguidos en cada
     * vuelta ocupa la conexion y deja en fila a todo el que necesite la base de datos.
     *
     * <p>La pausa se recalcula en cada paso con los Store que hay AHORA. Antes se fijaba una
     * vez al arrancar, cuando aun no se habia abierto ninguno: salia el intervalo entero por
     * namespace, y con 40 namespaces la vuelta completa de "30 segundos" tardaba 20 minutos.
     * Sin Redis ese sondeo es lo unico que lleva un mute o un ban al resto de la red.
     */
    private void scheduleSharedRefresh(long seconds, long generation,
                                       java.util.concurrent.atomic.AtomicInteger next) {
        if (generation != refreshGeneration.get()) return;
        long stepMillis = refreshStepMillis(seconds, stores.size());
        try {
            refreshTask = plugin.getServer().getAsyncScheduler().runDelayed(plugin, task -> {
                if (generation != refreshGeneration.get()) return;
                try {
                    java.util.List<Store> current = java.util.List.copyOf(stores.values());
                    if (!current.isEmpty()) {
                        int index = Math.floorMod(next.getAndIncrement(), current.size());
                        if (current.get(index) instanceof SqlStore sql) sql.refreshAllFromDatabase();
                    }
                } finally {
                    scheduleSharedRefresh(seconds, generation, next);
                }
            }, stepMillis, java.util.concurrent.TimeUnit.MILLISECONDS);
        } catch (RuntimeException rejected) {
            // Plugin apagandose: el scheduler ya no acepta tareas y el sondeo termina aqui.
        }
    }

    /** Pausa entre namespaces para dar la vuelta completa en {@code seconds}. */
    static long refreshStepMillis(long seconds, int namespaces) {
        return Math.max(50L, seconds * 1_000L / Math.max(1, namespaces));
    }

    /**
     * Identificador estable de ESTE servidor (config {@code Database.Server_Id}, o
     * {@code srv<puerto>} si no se fija). Sirve para namespaces que NUNCA deben compartirse
     * entre servers aunque la base de datos sea network-shared — p. ej. el mercado, cuya
     * compra/negociacion es local: si dos servers cargaran los mismos anuncios, el mismo
     * item podria venderse dos veces.
     */
    public String serverTag() {
        if (serverTag == null) {
            serverTag = resolveIdentity(plugin.getConfig().getString("Database.Server_Id", ""));
        }
        return serverTag;
    }

    private void migrateLegacyIdentity(String configuredStorageId) {
        if (!useSql || configuredStorageId != null && !configuredStorageId.isBlank()) return;
        String legacyTag = "srv" + plugin.getServer().getPort();
        String separator = shared ? "_" : ":";
        try {
            int moved = database.migrateIdentityPrefix(
                    legacyTag + separator, serverTag() + separator);
            if (moved > 0) {
                plugin.getLogger().info("Migrated " + moved + " SQL row(s) from legacy server"
                        + " identity '" + legacyTag + "' to '" + serverTag() + "'.");
            }
        } catch (Exception ex) {
            throw new IllegalStateException("Could not migrate SQL data from legacy server identity '"
                    + legacyTag + "' to '" + serverTag() + "'", ex);
        }
    }

    /**
     * Store aislado por servidor. Solo la base de datos network-shared necesita el tag de
     * servidor en el namespace; con YAML (archivo local) o SQL per-server (prefijo de modo)
     * el namespace ya esta aislado, asi que se deja tal cual — evita, por ejemplo, meter el
     * puerto en el nombre del .yml y que un cambio de puerto "pierda" los datos.
     */
    public Store perServerStore(String namespace) {
        return (useSql && shared) ? store(serverTag() + "_" + namespace) : store(namespace);
    }

    public boolean usingDatabase() {
        return useSql;
    }

    /**
     * Siguiente id unico para un contador (p. ej. reportes). Con base de datos es ATOMICO y
     * seguro entre varios servers de la red; sin ella devuelve -1 y el llamador usa su propio
     * contador local (single-server, sin riesgo de colision).
     *
     * @param atLeast piso minimo (el mayor id ya existente al arrancar).
     */
    public int nextId(String name, int atLeast) {
        java.util.concurrent.locks.Lock lock = operationGate.shared();
        lock.lock();
        try {
            if (useSql && database != null) {
                try {
                    // El prefijo aisla el contador por server cuando el modo es de separacion,
                    // asi cada server tiene su propia secuencia de ids.
                    return database.nextCounter(prefix + name, atLeast);
                } catch (Exception ex) {
                    plugin.getLogger().warning("Could not reserve id from the DB: " + ex.getMessage());
                }
            }
            return -1;
        } finally {
            lock.unlock();
        }
    }

    /** Store del namespace (se crea una vez y se reutiliza). El prefijo de modo de red se
     *  aplica de forma transparente, asi los managers no saben nada del aislamiento. */
    public Store store(String namespace) {
        java.util.concurrent.locks.Lock lock = operationGate.shared();
        lock.lock();
        try {
            String ns = prefix + namespace;
            Store open = stores.get(ns);
            if (open != null) return open;
            String blocked = blockedImports.get(ns);
            if (blocked != null) {
                throw new IllegalStateException("storage '" + ns + "' was not opened: " + blocked
                        + ". Its data is still only in the YAML file; fix the cause and restart"
                        + " (or run /kaku storage import), move that file out of the data"
                        + " folder, or set Database.Import_Yaml_On_Start: false");
            }
            return stores.computeIfAbsent(ns, key -> {
                if (!useSql) return newYamlStore(key);
                SqlStore sql = newSqlStore(key);
                wireInvalidation(key, sql);
                return sql;
            });
        } finally {
            lock.unlock();
        }
    }

    /**
     * Aplica en caliente host/puerto/schema/usuario/password/SSL y el intervalo de sondeo.
     * El backend, Network_Shared y Server_Id forman parte de la identidad de cada namespace;
     * cambiarlos con managers vivos podria mezclar dos realidades, asi que se reportan como
     * restart-required. Ante cualquier fallo la conexion y los caches anteriores sobreviven.
     *
     * <p>Si de verdad cambio la conexion ({@code RELOADED} y {@code connectionChanged}), al
     * terminar avisa a los {@link #addReconnectListener reconnect listeners}, ya fuera del
     * candado exclusivo y en el hilo que llamo a este metodo.
     */
    public ReloadResult reloadConfiguredConnection() {
        ReloadResult result = applyConfiguredConnection();
        if (result.status() == Status.RELOADED && result.connectionChanged()) {
            notifyReconnected();
        }
        return result;
    }

    private ReloadResult applyConfiguredConnection() {
        StorageProfile requested = configuredProfile();
        List<String> restartReasons = activeProfile.restartReasons(requested);
        if (!restartReasons.isEmpty()) {
            return ReloadResult.restartRequired(restartReasons);
        }
        if (!useSql || database == null) return ReloadResult.unchanged();

        boolean connectionChanged = database.configurationChanged();
        long requestedRefresh = configuredRefreshSeconds();
        boolean refreshChanged = shared && database.isMySql()
                && requestedRefresh != activeRefreshSeconds;
        if (!connectionChanged && !refreshChanged) return ReloadResult.unchanged();

        java.util.concurrent.locks.Lock lock = operationGate.exclusive();
        lock.lock();
        try {
            if (connectionChanged) {
                for (Store store : stores.values()) {
                    if (!store.flushNow()) {
                        plugin.getLogger().severe("Database reload aborted: pending storage data"
                                + " could not be flushed; the previous connection was retained.");
                        return ReloadResult.failed();
                    }
                }

                Database.ConnectionSnapshot previous = null;
                try (Database.PreparedReload candidate = database.prepareReload()) {
                    previous = database.activate(candidate);
                    for (Store store : stores.values()) {
                        if (store instanceof SqlStore sql) sql.refreshAllFromDatabaseOrThrow();
                    }
                    database.commit(previous);
                    previous = null;
                } catch (Throwable failure) {
                    if (previous != null) {
                        database.rollback(previous);
                        restoreCachesAfterRollback();
                    }
                    if (database.activeConnectionHealthy()) {
                        plugin.getLogger().warning("Database reload failed; previous connection"
                                + " retained and verified: " + safeFailure(failure));
                    } else {
                        plugin.getLogger().severe("Database reload failed and the previous"
                                + " connection did not pass its health check: "
                                + safeFailure(failure));
                    }
                    return ReloadResult.failed();
                }
            }

            if (shared && database.isMySql()) startSharedRefresh(requestedRefresh);
            activeRefreshSeconds = requestedRefresh;
            return ReloadResult.reloaded(connectionChanged);
        } finally {
            lock.unlock();
        }
    }

    private void restoreCachesAfterRollback() {
        for (Store store : stores.values()) {
            if (!(store instanceof SqlStore sql)) continue;
            try {
                sql.refreshAllFromDatabaseOrThrow();
            } catch (Throwable rollbackFailure) {
                plugin.getLogger().severe("Database rollback restored the old connection but"
                        + " could not restore one cache: " + safeFailure(rollbackFailure));
            }
        }
    }

    private StorageProfile configuredProfile() {
        boolean enabled = plugin.getConfig().getBoolean("Database.Enabled", false);
        String type = plugin.getConfig().getString("Database.Type", "SQLITE");
        String normalizedType = type != null && type.equalsIgnoreCase("MYSQL")
                ? "MYSQL" : "SQLITE";
        boolean configuredShared = plugin.getConfig()
                .getBoolean("Database.Network_Shared", true);
        String configuredId = plugin.getConfig().getString("Database.Server_Id", "");
        // Una identidad configurada tambien debe pasar por el mismo limite/alfabeto que
        // Redis y los fallbacks. Sin esto podia exceder la columna SQL, introducir ':' en
        // namespaces aislados o incluso saltos de linea en logs. resolve() conserva el id
        // explicito saneado y solo crea el archivo estable cuando realmente esta vacio.
        String effectiveId = resolveIdentity(configuredId);
        return new StorageProfile(enabled, normalizedType, configuredShared, effectiveId);
    }

    private long configuredRefreshSeconds() {
        return Math.max(1L, Math.min(86_400L,
                plugin.getConfig().getLong("Database.Shared_Refresh_Seconds", 30)));
    }

    private String safeFailure(Throwable failure) {
        Throwable shown = failure;
        while (shown.getCause() != null && shown.getCause() != shown) shown = shown.getCause();
        String message = shown.getMessage();
        if (message == null || message.isBlank()) message = shown.getClass().getSimpleName();
        String configuredPassword = plugin.getConfig().getString("Database.Password", "");
        if (configuredPassword != null && !configuredPassword.isEmpty()) {
            message = message.replace(configuredPassword, "<redacted>");
        }
        message = message.replace('\n', ' ').replace('\r', ' ');
        return message.length() <= 240 ? message : message.substring(0, 240) + "...";
    }

    /**
     * Conecta el transporte de red que propaga invalidaciones de cache entre servidores.
     * Solo aplica en modo Network_Shared con base de datos: sin esto, un cambio hecho en
     * un server no se ve en los demas hasta reiniciar (cada uno cachea su namespace).
     */
    public void bindNetworkInvalidation(BiConsumer<String, Collection<String>> publisher) {
        if (!useSql || !shared || publisher == null) return;
        synchronized (publisherLock) {
            this.invalidationPublisher = publisher;
            for (Map.Entry<String, Store> e : stores.entrySet()) {
                if (e.getValue() instanceof SqlStore sql) wireInvalidation(e.getKey(), sql);
            }
        }
        plugin.getLogger().info("Network cache invalidation enabled for shared database.");
    }

    /**
     * Suelta {@code publisher} si es el que esta enchufado (el mismo objeto que se paso a
     * {@link #bindNetworkInvalidation}); si ya lo sustituyo otro, no toca nada. Es lo que hace
     * quien apaga o reinicia su transporte de red sin apagar el plugin entero (un reload del
     * proxy): {@link #unbindOwnedBy} soltaria tambien sus listeners.
     */
    public void unbindNetworkInvalidation(BiConsumer<String, Collection<String>> publisher) {
        if (publisher == null) return;
        synchronized (publisherLock) {
            if (this.invalidationPublisher != publisher) return;
            this.invalidationPublisher = null;
            for (Store store : stores.values()) {
                if (store instanceof SqlStore sql) sql.setInvalidationPublisher(null);
            }
        }
    }

    /** Si hay un transporte de red enchufado (para tests y diagnostico). */
    boolean networkInvalidationBound() {
        return invalidationPublisher != null;
    }

    private void wireInvalidation(String namespace, SqlStore store) {
        if (this.invalidationPublisher == null) return;
        // El Store no se queda con el publicador, sino con "el que haya ahora": asi, soltar
        // el de un plugin que se apaga ({@link #unbindOwnedBy}) no deja una referencia suya en
        // un Store que se estuviera creando a la vez. Mientras haya uno es lo mismo que antes.
        store.setInvalidationPublisher(ids -> {
            BiConsumer<String, Collection<String>> current = this.invalidationPublisher;
            if (current != null) current.accept(namespace, ids);
        });
    }

    /**
     * Registra un aviso para cuando la conexion cambia en caliente y todos los Store ya se
     * releyeron de la nueva base ({@link #reloadConfiguredConnection} con
     * {@code RELOADED} y {@code connectionChanged}). Es donde un plugin rehace las segundas
     * caches que no se enganchan a {@link Store#addInvalidationListener} (o que prefiere
     * reconstruir enteras), en vez de que el comando de reload tenga que conocerlas todas.
     *
     * <p>Hilos: se puede registrar desde cualquiera. El aviso corre en el hilo que hizo el
     * reload (el del comando), DESPUES de soltar el candado exclusivo del almacenamiento: el
     * listener puede leer y escribir Stores sin bloquearse a si mismo; si necesita el mundo o
     * a un jugador, que salte a su hilo con FoliaTasks. Un listener que lanza no impide avisar
     * a los demas. Con YAML nunca se avisa: no hay conexion que recargar.
     *
     * <p>El plugin que lo registra debe soltarlo al apagarse con {@link #unbindOwnedBy}.
     */
    public void addReconnectListener(Runnable listener) {
        reconnectListeners.add(Objects.requireNonNull(listener, "listener"));
    }

    /**
     * Avisa a los reconnect listeners de que los Store releyeron sus filas por otra razon que un
     * reload de la conexion: una importacion YAML -> SQL hecha a mano con
     * {@code /kaku storage import}, que reescribe namespaces vivos. Mismo hilo y mismas reglas
     * que el aviso de {@link #reloadConfiguredConnection}.
     */
    public void notifyStoresReloaded() {
        notifyReconnected();
    }

    /** Avisa a los reconnect listeners. Package-private para probarlo sin un MySQL real. */
    void notifyReconnected() {
        for (Runnable listener : reconnectListeners) {
            try {
                listener.run();
            } catch (Throwable failure) {
                plugin.getLogger().warning("A storage reconnect listener failed: "
                        + safeFailure(failure));
            }
        }
    }

    /**
     * Suelta todo lo que el codigo de ese cargador de clases dejo enganchado al almacenamiento:
     * el publicador de invalidaciones de red, los reconnect listeners y los listeners de
     * invalidacion de cada Store. Lo llama cada plugin al apagarse, con el suyo: el
     * almacenamiento es del core y sigue vivo, y sin esto seguiria llamando al codigo de un
     * plugin apagado (y reteniendo su cargador de clases entero).
     *
     * <p>Mismo criterio que {@code ChatPipeline.unbindOwnedBy}: se mira la clase del listener,
     * y una lambda o una referencia a metodo pertenece al cargador de la clase que la escribe.
     * Un listener que el plugin envuelva en una clase del core no se reconoce como suyo.
     *
     * <p>Lo que NO hace: cerrar Stores ni vaciar sus caches (los datos son de todos y no
     * retienen clases del plugin), ni esperar a un aviso que ya este en marcha en otro hilo;
     * ese puede terminar, pero ninguno empezado despues llega al plugin.
     *
     * <p>Hilos: cualquiera; no toma el candado del almacenamiento, asi que no espera a ningun
     * flush ni reload. Llamarlo al final del {@code onDisable}, cuando el plugin ya no
     * registra nada nuevo.
     */
    public void unbindOwnedBy(ClassLoader owner) {
        Objects.requireNonNull(owner, "owner");
        synchronized (publisherLock) {
            BiConsumer<String, Collection<String>> publisher = this.invalidationPublisher;
            if (publisher != null && publisher.getClass().getClassLoader() == owner) {
                this.invalidationPublisher = null;
                for (Store store : stores.values()) {
                    if (store instanceof SqlStore sql) sql.setInvalidationPublisher(null);
                }
            }
        }
        reconnectListeners.removeIf(listener -> listener.getClass().getClassLoader() == owner);
        for (Store store : stores.values()) {
            if (store instanceof SqlStore sql) sql.removeInvalidationListenersOwnedBy(owner);
        }
    }

    /** Cuantos reconnect listeners hay (para tests). */
    int reconnectListenerCount() {
        return reconnectListeners.size();
    }

    /** Invalidacion llegada de otro server: re-lee esas filas de la base de datos. */
    public void onRemoteInvalidation(String namespace, Collection<String> ids) {
        if (!useSql || !shared) return;
        if (stores.get(namespace) instanceof SqlStore sql) {
            sql.refreshFromDatabase(ids);
        }
    }

    public void shutdown() {
        java.util.concurrent.locks.Lock lock = operationGate.exclusive();
        lock.lock();
        try {
        stopSharedRefresh();
        for (Store s : stores.values()) {
            try {
                if (!s.flushNow()) {
                    plugin.getLogger().severe("A storage namespace could not be durably flushed"
                            + " during shutdown; its pending data remains in memory only.");
                }
            } catch (Throwable t) {
                // Un namespace corrupto no debe impedir guardar los demas ni cerrar JDBC.
                plugin.getLogger().severe("Could not flush a storage namespace during shutdown: "
                        + t.getMessage());
            }
        }
        if (database != null) {
            try {
                database.close();
            } catch (Throwable t) {
                plugin.getLogger().warning("Could not close the database cleanly: " + t.getMessage());
            }
        }
        } finally {
            // Despues de cerrar: hasta aqui otro almacenamiento sobre la misma carpeta seguiria
            // chocando con estos archivos.
            releaseDataDirectory();
            lock.unlock();
        }
    }

    record StorageProfile(boolean enabled, String type, boolean shared, String serverId) {
        List<String> restartReasons(StorageProfile requested) {
            java.util.ArrayList<String> reasons = new java.util.ArrayList<>();
            if (enabled != requested.enabled) reasons.add("Database.Enabled");
            if (!enabled || !requested.enabled) return List.copyOf(reasons);
            if (!type.equals(requested.type)) reasons.add("Database.Type");
            if (shared != requested.shared) reasons.add("Database.Network_Shared");
            if (!serverId.equals(requested.serverId)) reasons.add("Database.Server_Id");
            return List.copyOf(reasons);
        }
    }

    public record ReloadResult(Status status, boolean connectionChanged,
                               List<String> restartReasons) {
        public ReloadResult {
            restartReasons = List.copyOf(restartReasons);
        }

        static ReloadResult unchanged() {
            return new ReloadResult(Status.UNCHANGED, false, List.of());
        }

        static ReloadResult reloaded(boolean connectionChanged) {
            return new ReloadResult(Status.RELOADED, connectionChanged, List.of());
        }

        static ReloadResult restartRequired(List<String> reasons) {
            return new ReloadResult(Status.RESTART_REQUIRED, false, reasons);
        }

        static ReloadResult failed() {
            return new ReloadResult(Status.FAILED, false, List.of());
        }
    }

    public enum Status { UNCHANGED, RELOADED, RESTART_REQUIRED, FAILED }
}
