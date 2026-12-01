package dev.kaku.core.db;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import dev.kaku.core.util.YamlFiles;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Backend YAML: un archivo por namespace (ej. data/colors.yml) con pares id: valor.
 * Cache en memoria + volcado async coalescido (el patron thread-safe de siempre).
 */
public final class YamlStore implements Store {

    private final Plugin plugin;
    private final File file;
    private final Map<String, String> cache = new ConcurrentHashMap<>();
    private final Object stateLock = new Object();
    private final Object saveLock = new Object();
    private final AtomicBoolean savePending = new AtomicBoolean(false);
    // Cambios hechos y cambios ya en disco, ambos bajo stateLock: reescribir un archivo entero
    // para confirmar algo que ya esta guardado es trabajo perdido en el hilo que espera.
    private long changes;
    private long savedChanges;

    public YamlStore(JavaPlugin plugin, String namespace) {
        this(plugin, new File(plugin.getDataFolder(), "data"), namespace);
    }

    /**
     * Igual que {@link #YamlStore(JavaPlugin, String)}, pero el archivo es
     * {@code <dataDir>/<namespace>.yml}: no se llama a {@code plugin.getDataFolder()}. El plugin
     * solo pone el planificador del guardado diferido, el log y {@code isEnabled()}.
     *
     * <p>Hilos: lee el archivo entero en el acto, asi que se construye donde hoy, en el arranque
     * (via {@link StorageManager#store}). Dos YamlStore sobre el MISMO archivo no se coordinan
     * entre si (cada uno tiene su cache y su candado): un archivo, un Store, que es lo que
     * garantiza StorageManager.
     */
    public YamlStore(Plugin plugin, java.nio.file.Path dataDir, String namespace) {
        this(plugin, java.util.Objects.requireNonNull(dataDir, "dataDir").toFile(), namespace);
    }

    private YamlStore(Plugin plugin, File dir, String namespace) {
        this.plugin = plugin;
        dir.mkdirs();
        this.file = new File(dir, namespace + ".yml");
        Map<String, Object> rows;
        try {
            rows = file.exists()
                    ? readFlat(new String(Files.readAllBytes(file.toPath()),
                            java.nio.charset.StandardCharsets.UTF_8))
                    : Map.of();
        } catch (Exception ex) {
            File backup = new File(dir, namespace + ".corrupt-" + System.currentTimeMillis() + ".yml");
            try {
                Files.copy(file.toPath(), backup.toPath(), StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException backupFailure) {
                throw new IllegalStateException("Invalid persistent YAML " + file
                        + " and its backup failed: " + backupFailure.getMessage(), ex);
            }
            throw new IllegalStateException("Invalid persistent YAML " + file
                    + "; preserved as " + backup.getName() + ". Repair it before starting.", ex);
        }
        for (Map.Entry<String, Object> row : rows.entrySet()) {
            String v = text(row.getValue());
            if (v != null) cache.put(row.getKey(), v);
        }
    }

    /**
     * Separador de ruta que ninguna clave lleva. Con el '.' por defecto de Bukkit una clave
     * como "import:v1:paper-1.21.4" se guardaba ANIDADA (paper-1 -> 21 -> 4) y al releer
     * volvia como "MemorySection[...]": el dato se perdia y el importador YAML -> SQL
     * rechazaba el archivo entero.
     */
    private static final char FLAT_SEPARATOR = '\u0000';

    /** YamlConfiguration en la que cada clave es literal, lleve puntos o no. */
    static YamlConfiguration flatYaml() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.options().pathSeparator(FLAT_SEPARATOR);
        return yaml;
    }

    /**
     * Pares clave -> valor crudo de un archivo de datos. Las claves planas se leen igual que
     * siempre. Una seccion anidada solo puede venir de una clave con puntos escrita por una
     * version anterior, asi que se recompone uniendo los tramos con '.': eso recupera el
     * dato original en vez de convertirlo en basura.
     */
    static Map<String, Object> readFlat(String contents)
            throws org.bukkit.configuration.InvalidConfigurationException {
        YamlConfiguration yaml = flatYaml();
        yaml.loadFromString(contents);
        Map<String, Object> out = new java.util.LinkedHashMap<>();
        Map<String, Object> recovered = new java.util.LinkedHashMap<>();
        for (Map.Entry<String, Object> row : yaml.getValues(false).entrySet()) {
            if (row.getValue() instanceof org.bukkit.configuration.ConfigurationSection nested) {
                unnest(row.getKey(), nested, recovered);
            } else {
                out.put(row.getKey(), row.getValue());
            }
        }
        // Una clave literal manda sobre la recompuesta desde un anidado antiguo.
        recovered.forEach(out::putIfAbsent);
        return out;
    }

    private static void unnest(String prefix, org.bukkit.configuration.ConfigurationSection section,
                               Map<String, Object> out) {
        for (Map.Entry<String, Object> row : section.getValues(false).entrySet()) {
            String key = prefix + "." + row.getKey();
            if (row.getValue() instanceof org.bukkit.configuration.ConfigurationSection nested) {
                unnest(key, nested, out);
            } else {
                out.put(key, row.getValue());
            }
        }
    }

    /** Contenido del archivo para estos pares: un nivel, cada clave tal cual. */
    static String dump(Map<String, String> rows) {
        YamlConfiguration yaml = flatYaml();
        for (Map.Entry<String, String> e : rows.entrySet()) {
            // Bukkit rechaza la ruta vacia: sin esto una sola clave "" impediria guardar todo.
            if (e.getKey().isEmpty()) continue;
            yaml.set(e.getKey(), e.getValue());
        }
        return yaml.saveToString();
    }

    /**
     * Valor de una clave como texto. SnakeYAML escribe como {@code !!binary} toda cadena con
     * caracteres de control y la devuelve como {@code byte[]}; {@code getString} le aplicaba
     * {@code toString()} y lo guardado se convertia en "[B@1a2b3c" para siempre. Los bytes son
     * el UTF-8 de la cadena original, asi que se decodifican.
     */
    static String text(Object value) {
        if (value == null) return null;
        if (value instanceof byte[] bytes) {
            return new String(bytes, java.nio.charset.StandardCharsets.UTF_8);
        }
        return value.toString();
    }

    @Override
    public String get(String id) {
        return cache.get(id);
    }

    @Override
    public Map<String, String> all() {
        synchronized (stateLock) {
            return new HashMap<>(cache);
        }
    }

    @Override
    public void put(String id, String value) {
        synchronized (stateLock) {
            cache.put(id, value);
            changes++;
        }
        scheduleSave();
    }

    @Override
    public void remove(String id) {
        synchronized (stateLock) {
            cache.remove(id);
            changes++;
        }
        scheduleSave();
    }

    /**
     * CAS en memoria: YAML es siempre single-server, asi que el cache ES el backend
     * autoritativo y basta con serializar el chequeo+escritura.
     */
    @Override
    public boolean compareAndPut(String id, String expected, String value) {
        if (id == null || value == null) return false;
        synchronized (stateLock) {
            if (!java.util.Objects.equals(cache.get(id), expected)) return false;
            cache.put(id, value);
            changes++;
        }
        scheduleSave();
        return true;
    }

    @Override
    public boolean compareAndRemove(String id, String expected) {
        if (id == null || expected == null) return false;
        synchronized (stateLock) {
            if (!java.util.Objects.equals(cache.get(id), expected)) return false;
            cache.remove(id);
            changes++;
        }
        scheduleSave();
        return true;
    }

    private void scheduleSave() {
        if (savePending.compareAndSet(false, true)) {
            try {
                plugin.getServer().getAsyncScheduler().runDelayed(plugin, t -> {
                    savePending.set(false);
                    flushNow();
                }, 2, TimeUnit.SECONDS);
            } catch (Throwable t) {
                // onDisable puede rechazar tareas nuevas. El flush final de StorageManager
                // persiste el cache; no dejamos que el rechazo aborte la devolucion de escrow.
                savePending.set(false);
                if (plugin.isEnabled()) {
                    plugin.getLogger().warning("Could not schedule save for " + file.getName()
                            + ": " + t.getMessage());
                }
            }
        }
    }

    @Override
    public boolean flushNow() {
        return dev.kaku.core.thread.ServerThreadWatch.timed("storage file '" + file.getName() + "'",
                YamlStore.class.getPackageName(), this::flushNowTimed);
    }

    private boolean flushNowTimed() {
        // TODO el volcado (snapshot + escritura) va dentro del lock: si dos flushes corren a
        // la vez, se serializan y el ultimo en escribir siempre lleva el snapshot mas nuevo.
        // (Antes el lock se soltaba antes del write y un flush viejo podia pisar a uno nuevo.)
        synchronized (saveLock) {
            Map<String, String> snapshot;
            long captured;
            synchronized (stateLock) {
                if (changes == savedChanges) return true;
                captured = changes;
                snapshot = new HashMap<>(cache);
            }
            try {
                YamlFiles.writeAtomic(file, dump(snapshot));
                synchronized (stateLock) {
                    savedChanges = captured;
                }
                return true;
            } catch (IOException ex) {
                plugin.getLogger().warning("Could not save " + file.getName() + ": " + ex.getMessage());
                // El cache sigue siendo autoritativo; reintenta tras un fallo temporal de
                // disco en vez de esperar a otra mutacion (que podria no llegar nunca).
                if (plugin.isEnabled()) scheduleSave();
                return false;
            }
        }
    }
}
