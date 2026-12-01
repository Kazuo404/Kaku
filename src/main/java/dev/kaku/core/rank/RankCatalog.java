package dev.kaku.core.rank;

import dev.kaku.core.util.YamlFiles;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * El catalogo de rangos de la familia ({@code plugins/Kaku/ranks.yml}, seccion
 * {@code Rank_Catalog}): por cada rango su grupo de LuckPerms, su rol de Discord y su venta por
 * Tebex. Lo leen funciones que viven en plugins distintos (la sincronizacion con Discord, la
 * tienda y Tebex, los premios de rango de los sorteos) y ninguna puede depender de otra, asi que
 * es del core: {@code Kaku.get().ranks()}.
 *
 * <p>Todo lo que devuelve es una <b>foto</b>: una copia suelta que se puede leer y hasta
 * modificar sin que cambie el catalogo ni lo vea nadie mas. Para cambiar el catalogo esta
 * {@link #update}. Se lee desde cualquier hilo.
 *
 * <p><b>Un archivo ilegible no se convierte en un catalogo vacio.</b> Si {@code ranks.yml}
 * tiene un error de sintaxis al recargar, se conserva el catalogo que habia y {@link #problem}
 * dice por que. Con el catalogo vacio un pago de Tebex se rechazaria.
 *
 * @since API 2
 */
public final class RankCatalog {

    /** El archivo, dentro de la carpeta de Kaku. */
    public static final String FILE = "ranks.yml";

    /** La seccion de primer nivel del archivo. */
    public static final String SECTION = "Rank_Catalog";

    /** Marca: la importacion desde Chatalyst termino bien y no se repite. */
    public static final String DONE = ".imported-ranks-from-chatalyst";

    /** Marca: la importacion empezo y no termino; el siguiente arranque (o reload) la reintenta. */
    public static final String PENDING = ".ranks-import-pending";

    /** Quien quiere enterarse de que el catalogo cambio, y de quien es el aviso. */
    private record Listener(Plugin owner, ClassLoader loader, Runnable action) {
    }

    private final File kakuDir;
    private final File chatalystDir;
    private final RankCatalogImport.Factory factory;
    private final Logger log;
    private final Object lock = new Object();
    private final List<Listener> listeners = new CopyOnWriteArrayList<>();

    /** Lo ultimo que se leyo bien: solo la seccion Rank_Catalog, nunca se modifica en sitio. */
    private volatile YamlConfiguration current = new YamlConfiguration();
    private volatile String problem;

    private RankCatalog(File kakuDir, File chatalystDir, RankCatalogImport.Factory factory,
                        Logger log) {
        this.kakuDir = kakuDir;
        this.chatalystDir = chatalystDir;
        this.factory = factory;
        this.log = log;
    }

    /**
     * Un catalogo en memoria, sin archivo: para probar a quien lo lee. {@link #update} y
     * {@link #reload} no hacen nada en el (dicen que no).
     *
     * @param catalog el contenido: una clave por rango (sin la seccion {@code Rank_Catalog}
     *                alrededor); null = vacio
     */
    public static RankCatalog inMemory(ConfigurationSection catalog) {
        RankCatalog ranks = new RankCatalog(null, null, null, Logger.getAnonymousLogger());
        YamlConfiguration copy = new YamlConfiguration();
        if (catalog != null) copyInto(catalog, copy);
        ranks.current = copy;
        return ranks;
    }

    /**
     * El catalogo del core en marcha, o uno vacio si no hay core (en los tests, o mientras se
     * apaga): quien lo lee no tiene que mirar nulls.
     */
    public static RankCatalog running() {
        dev.kaku.core.Kaku core = dev.kaku.core.Kaku.get();
        return core == null ? inMemory(null) : core.ranks();
    }

    /**
     * Abre el catalogo de una carpeta de Kaku: importa una vez desde Chatalyst si toca
     * ({@link RankCatalogImport}) y lo lee. Nunca lanza: un fallo queda en {@link #problem} y en
     * la consola.
     */
    public static RankCatalog open(File kakuDir, File chatalystDir,
                                   RankCatalogImport.Factory factory, Logger log) {
        RankCatalog ranks = new RankCatalog(kakuDir, chatalystDir, factory, log);
        ranks.reload();
        return ranks;
    }

    // ---- lectura ---------------------------------------------------------------------------

    /** Los ids de los rangos, en el orden del archivo. */
    public List<String> ids() {
        return List.copyOf(current.getKeys(false));
    }

    /**
     * La seccion de un rango (una foto), o vacio si no esta en el catalogo. Primero se busca el id
     * tal cual y, si no, sin distinguir mayusculas ({@code Vip:} se encuentra como {@code vip}).
     */
    public Optional<ConfigurationSection> section(String id) {
        ConfigurationSection found = find(current, id);
        if (found == null) return Optional.empty();
        YamlConfiguration copy = new YamlConfiguration();
        copyInto(found, copy);
        return Optional.of(copy);
    }

    /**
     * El grupo de LuckPerms de un rango: su {@code LuckPerms_Group} si lo tiene escrito, y si no
     * el propio id (tambien si el rango no esta en el catalogo). Tal como esta escrito: quien lo
     * usa decide si lo pasa a minusculas.
     *
     * @return nunca null; vacio solo si {@code id} es null o vacio
     */
    public String luckPermsGroup(String id) {
        if (id == null) return "";
        ConfigurationSection rank = find(current, id);
        String group = rank == null ? null : rank.getString("LuckPerms_Group");
        return group == null || group.isBlank() ? id : group;
    }

    /**
     * El catalogo entero (una foto): una clave por rango, sin la seccion {@code Rank_Catalog}
     * alrededor. Vacio si no hay ninguno.
     */
    public ConfigurationSection snapshot() {
        YamlConfiguration copy = new YamlConfiguration();
        copyInto(current, copy);
        return copy;
    }

    /** True si no hay ningun rango. */
    public boolean isEmpty() {
        return current.getKeys(false).isEmpty();
    }

    /**
     * Por que el catalogo en uso puede no ser el del dueno, o null si esta al dia: el archivo no
     * se pudo leer en el ultimo reload (se conserva el anterior), o la importacion desde Chatalyst
     * quedo pendiente (no hay archivo todavia).
     */
    public String problem() {
        return problem;
    }

    // ---- cambios ---------------------------------------------------------------------------

    /**
     * Cambia el catalogo y lo guarda en {@code ranks.yml} de forma atomica (los comentarios del
     * archivo se conservan), y avisa a quien se apunto con {@link #onReload}.
     *
     * <p>{@code change} recibe una <b>copia</b> del catalogo; lo que escriba en ella es lo que se
     * guarda. Si lanza una excepcion o el archivo no se puede escribir, no se guarda nada y el
     * catalogo queda como estaba. No se cambia mientras {@link #problem} diga que el archivo no es
     * fiable: se pisaria lo que el dueno tiene escrito.
     *
     * @return true si quedo guardado
     */
    public boolean update(Consumer<ConfigurationSection> change) {
        Objects.requireNonNull(change, "change");
        if (kakuDir == null) return false;
        synchronized (lock) {
            if (problem != null) return false;
            File file = new File(kakuDir, FILE);
            YamlConfiguration document;
            try {
                document = YamlFiles.load(file);
            } catch (IOException | InvalidConfigurationException unreadable) {
                log.warning("ranks.yml was not changed: it could not be read ("
                        + unreadable.getMessage() + ").");
                return false;
            }
            ConfigurationSection catalog = document.getConfigurationSection(SECTION);
            if (catalog == null) catalog = document.createSection(SECTION);
            change.accept(catalog);
            try {
                YamlFiles.saveAtomic(document, file);
            } catch (IOException failure) {
                log.warning("ranks.yml could not be saved: " + failure.getMessage());
                return false;
            }
            publish(document);
        }
        notifyListeners();
        return true;
    }

    /**
     * Vuelve a leer {@code ranks.yml} (y reintenta la importacion si quedo pendiente). Un archivo
     * que no se lee deja el catalogo como estaba.
     *
     * @return true si el catalogo quedo al dia
     */
    public boolean reload() {
        if (kakuDir == null) return false;
        synchronized (lock) {
            RankCatalogImport.Result imported =
                    RankCatalogImport.run(kakuDir, chatalystDir, factory, log);
            File file = new File(kakuDir, FILE);
            String found = null;
            if (imported.outcome() == RankCatalogImport.Outcome.FAILED) {
                found = imported.message();
            } else {
                String unreadable = RankCatalogImport.problemWith(file);
                if (unreadable != null) {
                    found = unreadable + ". The previous catalog stays in use.";
                    log.severe(found);
                } else {
                    try {
                        publish(YamlFiles.load(file));
                    } catch (IOException | InvalidConfigurationException failure) {
                        found = "plugins/" + kakuDir.getName() + "/" + FILE + " could not be read: "
                                + failure.getMessage() + ". The previous catalog stays in use.";
                        log.severe(found);
                    }
                }
            }
            problem = found;
        }
        notifyListeners();
        return problem == null;
    }

    private void publish(YamlConfiguration document) {
        YamlConfiguration next = new YamlConfiguration();
        ConfigurationSection catalog = document.getConfigurationSection(SECTION);
        if (catalog != null) copyInto(catalog, next);
        current = next;
    }

    // ---- avisos de recarga -----------------------------------------------------------------

    /**
     * Avisa cada vez que el catalogo se recarga o se cambia, en el hilo de quien lo hace (el de
     * {@code /kaku reload} o el de quien llama a {@link #update}: casi siempre el principal), asi
     * que el aviso debe ser corto; lo que tarde, que lo mande a otro hilo el mismo. {@code owner}
     * es el dueno del aviso: al apagarse ese plugin
     * se suelta solo ({@link #releaseOwnedBy(Plugin)}). Un aviso que lanza excepcion no impide los
     * demas.
     */
    public void onReload(Plugin owner, Runnable action) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(action, "action");
        listeners.add(new Listener(owner, owner.getClass().getClassLoader(), action));
    }

    /**
     * Suelta los avisos de ese plugin. Kaku lo llama solo cuando un plugin se apaga; un plugin
     * puede llamarlo antes, al apagarse.
     *
     * @return cuantos soltó
     */
    public int releaseOwnedBy(Plugin owner) {
        Objects.requireNonNull(owner, "owner");
        int before = listeners.size();
        listeners.removeIf(l -> l.owner() == owner);
        return before - listeners.size();
    }

    /** Como {@link #releaseOwnedBy(Plugin)}, por el cargador de clases del plugin. */
    public int releaseOwnedBy(ClassLoader loader) {
        Objects.requireNonNull(loader, "loader");
        int before = listeners.size();
        listeners.removeIf(l -> l.loader() == loader);
        return before - listeners.size();
    }

    private void notifyListeners() {
        for (Listener listener : listeners) {
            try {
                listener.action().run();
            } catch (RuntimeException | LinkageError failure) {
                log.log(Level.WARNING, "A rank catalog reload listener of "
                        + listener.owner().getName() + " failed", failure);
            }
        }
    }

    // ---- utilidades ------------------------------------------------------------------------

    private static ConfigurationSection find(ConfigurationSection root, String id) {
        if (id == null || id.isEmpty()) return null;
        if (root.isConfigurationSection(id) && !id.contains(".")) {
            return root.getConfigurationSection(id);
        }
        String wanted = id.toLowerCase(Locale.ROOT);
        for (String key : root.getKeys(false)) {
            if (key.toLowerCase(Locale.ROOT).equals(wanted) && root.isConfigurationSection(key)) {
                return root.getConfigurationSection(key);
            }
        }
        return null;
    }

    /** Copia profunda de {@code from} en {@code to}, con los comentarios y las secciones vacias. */
    static void copyInto(ConfigurationSection from, ConfigurationSection to) {
        for (String key : from.getKeys(false)) {
            to.setComments(key, from.getComments(key));
            to.setInlineComments(key, from.getInlineComments(key));
            if (from.isConfigurationSection(key)) {
                ConfigurationSection child = to.isConfigurationSection(key)
                        ? to.getConfigurationSection(key) : to.createSection(key);
                copyInto(from.getConfigurationSection(key), child);
                // createSection reinicia los comentarios de la clave: se vuelven a poner.
                to.setComments(key, from.getComments(key));
                to.setInlineComments(key, from.getInlineComments(key));
            } else {
                Object value = from.get(key);
                to.set(key, value instanceof List<?> list ? new ArrayList<>(list) : value);
                to.setComments(key, from.getComments(key));
                to.setInlineComments(key, from.getInlineComments(key));
            }
        }
    }
}
