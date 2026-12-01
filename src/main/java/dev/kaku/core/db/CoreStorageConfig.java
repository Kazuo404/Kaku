package dev.kaku.core.db;

import dev.kaku.core.config.ConfigDoctor;
import dev.kaku.core.util.YamlFiles;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.logging.Logger;

/**
 * Prepara, antes de abrir el almacenamiento, lo que Kaku necesita saber: su
 * {@code config.yml} (con la seccion {@code Database}) y la carpeta donde viven los datos.
 *
 * <p><b>Importacion, una sola vez.</b> Cuando el almacenamiento era de Chatalyst, la seccion
 * {@code Database} vivia en {@code plugins/Chatalyst/config.yml}. Si Kaku arranca sin
 * {@code config.yml} propio y Chatalyst tiene el suyo, se copia esa seccion entera sobre el
 * {@code config.yml} de fabrica de Kaku (que conserva asi su documentacion). En
 * {@code plugins/Chatalyst/} no se toca nada. Mismo patron que la importacion de Ichiba:
 * <ul>
 *   <li>La marca ({@value #DONE}) se escribe solo si todo fue bien; mientras tanto queda
 *       {@value #PENDING} y el siguiente arranque lo reintenta.</li>
 *   <li>Un {@code config.yml} de Kaku que ya existe no se pisa nunca: es del dueño (o de una
 *       importacion que ya termino).</li>
 *   <li>Una instalacion ya migrada ({@value #DONE} presente) no se reimporta aunque el dueño
 *       borre el {@code config.yml}: se pone el de fabrica y se avisa, salvo que la copia de
 *       Chatalyst diga {@code Enabled: true}; entonces no se arranca ({@link Refused}), porque
 *       el de fabrica (YAML) esconderia los datos de esa base de datos.</li>
 * </ul>
 *
 * <p><b>Fallo cerrado.</b> Si {@code plugins/Chatalyst/config.yml} existe pero no se puede
 * leer (o su seccion {@code Database} no se entiende), o si el {@code config.yml} de Kaku no se
 * puede leer, Kaku NO arranca ({@link Refused}). Arrancar con el almacenamiento de fabrica
 * (YAML local) en un servidor con MySQL esconderia todos sus datos sin que nada lo delatase.
 *
 * <p><b>Carpeta de datos (sin mover nada).</b> {@code Database.Data_Folder} vacio = se decide
 * ahora y se escribe en el config, para que no cambie sola el dia que alguien borre la carpeta
 * de Chatalyst: {@code plugins/Chatalyst/data} si Chatalyst ya tenia datos ahi (YAML,
 * {@code chatalyst.db}, {@code server-id.txt}), y si no {@code plugins/Kaku/data}. Asi
 * {@code server-id.txt} es el mismo de siempre y los namespaces por servidor siguen casando.
 *
 * <p>Sin Bukkit: recibe carpetas y el texto de fabrica, para poder probarlo entero.
 */
public final class CoreStorageConfig {

    public static final String CONFIG = "config.yml";

    /** La importacion termino sin fallos: no se vuelve a intentar. */
    public static final String DONE = ".imported-from-chatalyst";

    /** La importacion empezo y no termino bien: el siguiente arranque la reintenta. */
    public static final String PENDING = ".chatalyst-import-pending";

    /** Donde estan los datos, relativo a la carpeta del servidor (o absoluto). */
    public static final String DATA_FOLDER = "Database.Data_Folder";

    private static final String SECTION = "Database";

    /** Donde Chatalyst deja, al repartir un config.yml muy antiguo, lo que ya no es suyo. */
    private static final String MOVED_OUT = "moved-out.yml";

    private CoreStorageConfig() {
    }

    /** Kaku no puede arrancar. Las lineas van a la consola tal cual, en este orden. */
    public static final class Refused extends Exception {
        private final List<String> lines;

        Refused(List<String> lines) {
            super(String.join(" ", lines));
            this.lines = List.copyOf(lines);
        }

        public List<String> lines() {
            return lines;
        }
    }

    /** El texto del {@code config.yml} de fabrica (el del jar de Kaku). */
    @FunctionalInterface
    public interface Factory {
        String text() throws IOException;
    }

    /**
     * Deja el {@code config.yml} de Kaku listo y devuelve la carpeta de datos que hay que usar.
     *
     * @param kakuDir      {@code plugins/Kaku}
     * @param chatalystDir {@code plugins/Chatalyst} (exista o no)
     * @return la carpeta de datos, absoluta
     * @throws Refused si no se puede saber con certeza donde viven los datos
     */
    /**
     * Si el Chatalyst instalado es el de antes de Kaku (el todo en uno, hasta la 1.0.0): no
     * declara Kaku ni en {@code depend} ni en {@code softdepend}, y abre su PROPIO almacenamiento
     * en {@code plugins/Chatalyst}. Kaku abriria la misma carpeta y la misma base de datos a la
     * vez: dos escritores sobre los mismos YAML, un SQLite bloqueado o dos caches de las mismas
     * filas de MySQL. Su {@code StorageManager} es otra clase (otro cargador), asi que la reserva
     * de carpeta de {@link StorageManager} no lo ve: hay que mirarlo aqui, antes de importar nada.
     *
     * @param version      version del Chatalyst instalado (para el aviso)
     * @param depends      su {@code depend}
     * @param softDepends  su {@code softdepend}
     * @param core         el nombre de Kaku en su plugin.yml
     * @return las lineas del aviso, o null si ese Chatalyst ya corre sobre Kaku
     */
    public static List<String> olderChatalystProblem(String version, Collection<String> depends,
                                                     Collection<String> softDepends, String core) {
        if ((depends != null && depends.contains(core))
                || (softDepends != null && softDepends.contains(core))) {
            return null;
        }
        String shown = version == null || version.isBlank() ? "" : " " + version.strip();
        return List.of("Chatalyst" + shown + " is installed, and it is the all-in-one version"
                        + " from before " + core + ": it opens its own storage in plugins/Chatalyst.",
                core + " would open the same data (and the same database) at the same time, so "
                        + core + " is NOT starting. Nothing was changed: that Chatalyst keeps"
                        + " working on its own, as before.",
                "Update Chatalyst to the version that runs on " + core + " (it brings your settings"
                        + " and data along by itself), or remove " + core
                        + " and the plugins that need it.");
    }

    public static Path prepare(File kakuDir, File chatalystDir, Factory factory, Logger log)
            throws Refused {
        importOnce(kakuDir, chatalystDir, factory, log);
        return dataFolder(kakuDir, chatalystDir, log);
    }

    // ---- importacion --------------------------------------------------------------------

    static void importOnce(File kakuDir, File chatalystDir, Factory factory, Logger log)
            throws Refused {
        File config = new File(kakuDir, CONFIG);
        File done = new File(kakuDir, DONE);
        File pending = new File(kakuDir, PENDING);
        if (config.exists()) {
            // Del dueño, o de una importacion que llego a escribirlo: no se toca. Una marca
            // pendiente aqui es un corte justo despues de escribirlo (o un archivo que el
            // dueño creo a mano tras un fallo); en los dos casos ya esta hecho.
            if (!done.exists()) finish(done, pending, log);
            return;
        }
        if (done.exists()) {
            refuseIfOldCopyUsesADatabase(kakuDir, chatalystDir);
            writeFactory(config, factory);
            log.warning("plugins/" + kakuDir.getName() + "/config.yml was missing and has been"
                    + " recreated with the factory settings. The Database section is NOT"
                    + " imported again from plugins/" + chatalystDir.getName() + " (that was done"
                    + " once already): if your data is in MySQL or SQLite, set it here again.");
            return;
        }
        boolean retry = pending.exists();
        mark(pending, log);
        if (retry) {
            log.info("Retrying the import of the Database section from plugins/"
                    + chatalystDir.getName() + " that did not finish last time.");
        }
        Source source = chatalystDatabase(chatalystDir);
        String text;
        try {
            text = source == null ? factory.text() : merged(factory.text(), source.section());
        } catch (IOException | InvalidConfigurationException failure) {
            throw refused("Kaku could not build its config.yml: " + failure.getMessage() + ".",
                    "Nothing was changed; restart once the jar is intact.");
        }
        try {
            YamlFiles.writeAtomic(config, text);
        } catch (IOException failure) {
            throw refused("Kaku could not write plugins/" + kakuDir.getName() + "/config.yml: "
                            + failure.getMessage() + ".",
                    "Check that the folder is writable and restart.");
        }
        finish(done, pending, log);
        if (source != null) {
            log.info("Imported the Database section from plugins/" + chatalystDir.getName()
                    + "/" + source.file() + " into plugins/" + kakuDir.getName() + "/config.yml."
                    + " Nothing was removed from plugins/" + chatalystDir.getName()
                    + "; from now on the storage settings live in Kaku's file (/kaku reload).");
        }
    }

    /**
     * Ya migrada y sin {@code config.yml} de Kaku: el de fabrica es YAML local. Si la copia que
     * sigue en Chatalyst dice que los datos estaban en una base de datos, arrancar con el de
     * fabrica esconderia todos esos datos y escribiria en otro sitio: no se arranca, y se dicen
     * las dos salidas. Sin copia, o con {@code Enabled: false} (YAML), el de fabrica es lo mismo
     * que habia y es inofensivo. Una copia ilegible tampoco deja arrancar (no se sabe).
     *
     * <p>{@code Enabled} se lee con {@code getBoolean}, igual que lo leia el almacenamiento: un
     * {@code "true"} entre comillas nunca encendio la base de datos.
     */
    private static void refuseIfOldCopyUsesADatabase(File kakuDir, File chatalystDir)
            throws Refused {
        Source copy = chatalystDatabase(chatalystDir);
        if (copy == null || !copy.section().getBoolean("Enabled", false)) return;
        String type = String.valueOf(copy.section().getString("Type", "SQLITE")).strip()
                .toUpperCase(Locale.ROOT);
        String kaku = "plugins/" + kakuDir.getName();
        String chatalyst = "plugins/" + chatalystDir.getName();
        throw refused(kaku + "/config.yml is missing. Kaku already imported its storage settings"
                        + " from " + chatalyst + " once (" + kaku + "/" + DONE + "), and the copy"
                        + " still in " + chatalyst + "/" + copy.file() + " says Database.Enabled:"
                        + " true (" + type + ").",
                "Recreating the factory config.yml would start on local YAML files: it would hide"
                        + " every ban, mail and market deposit in that database and write somewhere"
                        + " else, so Kaku is NOT starting. Nothing was changed.",
                "Either restore " + kaku + "/config.yml (from a backup, or write its Database"
                        + " section again), or delete " + kaku + "/" + DONE + " so the Database"
                        + " section is imported again from " + chatalyst + ". Then restart.");
    }

    /** La seccion Database de Chatalyst y de que archivo sale. */
    private record Source(String file, ConfigurationSection section) {
    }

    /**
     * La seccion {@code Database} que tenia Chatalyst, o null si no tenia ninguna (o no esta
     * instalado): entonces valen los valores de fabrica, que son los mismos que los suyos.
     */
    private static Source chatalystDatabase(File chatalystDir) throws Refused {
        // config.yml primero: es donde vive. moved-out.yml solo por si un reparto la aparto.
        for (String name : List.of(CONFIG, MOVED_OUT)) {
            ConfigurationSection section = readSection(new File(chatalystDir, name),
                    "plugins/" + chatalystDir.getName() + "/" + name);
            if (section != null) return new Source(name, section);
        }
        return null;
    }

    /** La seccion Database de ese archivo; null si no existe el archivo o no la tiene. */
    private static ConfigurationSection readSection(File file, String shown) throws Refused {
        if (!file.isFile()) return null;
        ConfigurationSection section;
        try {
            YamlConfiguration yaml = YamlFiles.load(file);
            if (!yaml.contains(SECTION)) return null;
            section = yaml.getConfigurationSection(SECTION);
            if (section == null) {
                throw refused(shown + " has a Database entry that is not a section, so Kaku"
                        + " cannot know where your data lives.");
            }
        } catch (InvalidConfigurationException broken) {
            // El error de sintaxis suele estar en otra parte: si el bloque Database se lee
            // entero, vale. Si es justo ese bloque el que no se entiende, no se arranca.
            ConfigDoctor.SectionRescue rescue;
            try {
                rescue = ConfigDoctor.rescueSection(ConfigDoctor.readLines(file), SECTION);
            } catch (IOException unreadable) {
                throw unreadable(shown, unreadable.getMessage());
            }
            if (rescue.unreadable()) throw unreadable(shown, firstLine(broken.getMessage()));
            section = rescue.section();
            if (section == null) return null;
        } catch (IOException unreadable) {
            throw unreadable(shown, unreadable.getMessage());
        }
        // Un valor con bytes que no son UTF-8 (una contraseña guardada en ANSI) se copiaria
        // cambiado: mejor que el dueño lo vea.
        if (section.getValues(true).values().toString().indexOf('�') >= 0) {
            throw unreadable(shown, "its Database section has characters that are not UTF-8");
        }
        return section;
    }

    private static Refused unreadable(String shown, String detail) {
        return refused(shown + " exists but could not be read (" + detail + ").",
                "Kaku needs its Database section to know where your data lives. Starting on"
                        + " the default storage would hide every ban, mail and market deposit,"
                        + " so Kaku is NOT starting. Nothing was changed.",
                "Repair that file, or create plugins/Kaku/config.yml yourself with the right"
                        + " Database section, and restart.");
    }

    /** El config.yml de fabrica con los valores de la seccion Database de Chatalyst encima. */
    static String merged(String factory, ConfigurationSection database)
            throws InvalidConfigurationException {
        YamlConfiguration out = new YamlConfiguration();
        out.loadFromString(factory);
        for (String leaf : database.getKeys(true)) {
            if (database.isConfigurationSection(leaf)) continue;
            out.set(SECTION + "." + leaf, database.get(leaf));
        }
        return out.saveToString();
    }

    private static void writeFactory(File config, Factory factory) throws Refused {
        try {
            YamlFiles.writeAtomic(config, factory.text());
        } catch (IOException failure) {
            throw refused("Kaku could not write " + config.getName() + ": "
                    + failure.getMessage() + ".", "Check that the folder is writable and restart.");
        }
    }

    private static void mark(File marker, Logger log) {
        try {
            Files.createDirectories(marker.getAbsoluteFile().getParentFile().toPath());
            if (!marker.exists()) {
                Files.writeString(marker.toPath(), "Kaku is importing the Database section of"
                        + " plugins/Chatalyst/config.yml. If this file is still here, it did not"
                        + " finish and will try again on the next start.\n",
                        StandardCharsets.UTF_8);
            }
        } catch (IOException failure) {
            log.warning("Could not write " + marker.getName() + ": " + failure.getMessage());
        }
    }

    private static void finish(File done, File pending, Logger log) {
        try {
            Files.createDirectories(done.getAbsoluteFile().getParentFile().toPath());
            Files.writeString(done.toPath(), "Kaku already took the Database section from"
                    + " plugins/Chatalyst/config.yml (or had nothing to take) and will not do it"
                    + " again.\n", StandardCharsets.UTF_8);
            Files.deleteIfExists(pending.toPath());
        } catch (IOException failure) {
            // Sin la marca se repite la comprobacion, que no pisa nada: solo cuesta un aviso.
            log.warning("Could not write " + done.getName() + ": " + failure.getMessage());
        }
    }

    // ---- carpeta de datos ---------------------------------------------------------------

    static Path dataFolder(File kakuDir, File chatalystDir, Logger log) throws Refused {
        File config = new File(kakuDir, CONFIG);
        YamlConfiguration yaml = loadOwn(config);
        Path root = serverRoot(kakuDir);
        String configured = yaml.getString(DATA_FOLDER, "");
        if (configured != null && !configured.isBlank()) {
            return resolve(root, configured.strip());
        }
        File chatalystData = new File(chatalystDir, "data");
        boolean inherited = hasData(chatalystDir);
        Path chosen = (inherited ? chatalystData : new File(kakuDir, "data"))
                .getAbsoluteFile().toPath().normalize();
        String written = shown(root, chosen);
        yaml.set(DATA_FOLDER, written);
        try {
            YamlFiles.saveAtomic(yaml, config);
        } catch (IOException failure) {
            // Este arranque usa la misma carpeta igual; solo se pierde que quede escrita.
            log.warning("Could not write " + DATA_FOLDER + " to " + config.getName() + " ("
                    + failure.getMessage() + "); set it to '" + written + "' yourself so it"
                    + " never changes on its own.");
        }
        log.info(inherited
                ? "Storage data folder: " + written + " (the data Chatalyst already had stays"
                        + " where it is; nothing was moved or copied). Saved as " + DATA_FOLDER
                        + " in " + config.getName() + "."
                : "Storage data folder: " + written + " (new). Saved as " + DATA_FOLDER + " in "
                        + config.getName() + ".");
        return chosen;
    }

    /**
     * El {@code config.yml} de Kaku, leido con rigor: un error de sintaxis no se convierte en
     * "vacio" (que es lo que haria Bukkit, y vacio es almacenamiento de fabrica).
     */
    static YamlConfiguration loadOwn(File config) throws Refused {
        String problem = problemWith(config);
        if (problem != null) {
            throw refused(problem + ".",
                    "Starting on the default storage would hide every ban, mail and market"
                            + " deposit, so Kaku is NOT starting. Nothing was changed.",
                    "Fix plugins/Kaku/config.yml and restart (or delete it to get the factory"
                            + " one back).");
        }
        try {
            return YamlFiles.load(config);
        } catch (IOException | InvalidConfigurationException failure) {
            throw refused("plugins/Kaku/config.yml could not be read: " + failure.getMessage());
        }
    }

    /** Por que no se puede usar ese config.yml de Kaku, o null si se lee bien. */
    public static String problemWith(File config) {
        if (!config.isFile()) return "plugins/Kaku/config.yml is missing";
        try {
            YamlConfiguration yaml = YamlFiles.load(config);
            if (yaml.contains(SECTION) && yaml.getConfigurationSection(SECTION) == null) {
                return "plugins/Kaku/config.yml has a Database entry that is not a section";
            }
            // Una ruta que el sistema no acepta (Windows: '?', '*', un tabulador de un "\t"
            // entre comillas dobles) se dice aqui: si no, Path.of tumbaria Kaku con una traza.
            String folder = yaml.getString(DATA_FOLDER, "");
            if (folder != null && !folder.isBlank()) {
                try {
                    Path.of(folder.strip());
                } catch (java.nio.file.InvalidPathException invalid) {
                    return "plugins/Kaku/config.yml has a " + DATA_FOLDER + " that is not a"
                            + " valid folder path (" + invalid.getMessage() + ")";
                }
            }
            return null;
        } catch (InvalidConfigurationException broken) {
            return "plugins/Kaku/config.yml has a YAML syntax error: "
                    + firstLine(broken.getMessage());
        } catch (IOException unreadable) {
            return "plugins/Kaku/config.yml could not be read: " + unreadable.getMessage();
        }
    }

    /**
     * Si Chatalyst tenia datos en su carpeta: un YAML de datos, {@code chatalyst.db},
     * {@code server-id.txt} o la marca de importacion. Tambien cuenta el
     * {@code plugins/Chatalyst/chatalyst.db} de las versiones mas antiguas, que el almacenamiento
     * mete en {@code data/} la primera vez que lo abre (como hacia Chatalyst).
     */
    static boolean hasData(File chatalystDir) {
        if (new File(chatalystDir, "chatalyst.db").isFile()) return true;
        File data = new File(chatalystDir, "data");
        File[] files = data.listFiles();
        if (files == null) return false;
        for (File file : files) {
            if (!file.isFile()) continue;
            String name = file.getName().toLowerCase(Locale.ROOT);
            if (name.equals("chatalyst.db") || name.equals("server-id.txt")
                    || name.equals(".sql-import.json")
                    || (name.endsWith(".yml") && !name.startsWith("."))) {
                return true;
            }
        }
        return false;
    }

    /**
     * La carpeta que pide un valor de {@code Database.Data_Folder}, absoluta; null si esta
     * vacio (aun sin decidir). Para comparar en un reload con la que esta en uso.
     */
    public static Path configuredDataFolder(File kakuDir, String value) {
        if (value == null || value.isBlank()) return null;
        return resolve(serverRoot(kakuDir), value.strip());
    }

    /** La carpeta del servidor: la que contiene la de plugins. */
    static Path serverRoot(File kakuDir) {
        File plugins = kakuDir.getAbsoluteFile().getParentFile();
        File root = plugins == null ? null : plugins.getParentFile();
        return (root != null ? root : kakuDir.getAbsoluteFile()).toPath().normalize();
    }

    /** {@code value} relativo a la carpeta del servidor, salvo que sea absoluto. */
    static Path resolve(Path root, String value) {
        Path path = Path.of(value);
        return (path.isAbsolute() ? path : root.resolve(path)).toAbsolutePath().normalize();
    }

    /** Como se escribe en el config: relativo a la carpeta del servidor y con '/'. */
    static String shown(Path root, Path folder) {
        try {
            Path relative = root.relativize(folder);
            if (!relative.startsWith("..")) return relative.toString().replace('\\', '/');
        } catch (IllegalArgumentException otherRoot) {
            // Otra unidad en Windows: se escribe absoluta.
        }
        return folder.toString().replace('\\', '/');
    }

    // ---- aviso de la copia vieja ----------------------------------------------------------

    /**
     * Las claves que el dueño tiene escritas en la seccion {@code Database} de
     * {@code plugins/Chatalyst/config.yml} con un valor distinto del que usa Kaku. Esa copia ya
     * no la lee nadie: quien la edita por costumbre no veria ningun efecto. Vacio si no hay
     * copia, si coincide o si no se puede leer (el arranque ya lo habria dicho).
     *
     * @param active la seccion {@code Database} en uso (la de Kaku, con sus valores de fabrica)
     */
    public static List<String> ignoredChatalystKeys(File chatalystDir, ConfigurationSection active) {
        List<String> differing = new ArrayList<>();
        if (active == null) return differing;
        ConfigurationSection old;
        try {
            YamlConfiguration yaml = YamlFiles.load(new File(chatalystDir, CONFIG));
            old = yaml.getConfigurationSection(SECTION);
        } catch (IOException | InvalidConfigurationException | RuntimeException unreadable) {
            return differing;
        }
        if (old == null) return differing;
        for (String leaf : old.getKeys(true)) {
            if (old.isConfigurationSection(leaf)) continue;
            if (!sameSetting(leaf, old.get(leaf), active.get(leaf))) {
                differing.add(SECTION + "." + leaf);
            }
        }
        return differing;
    }

    /**
     * Si dos valores de la misma clave dicen lo mismo para el almacenamiento: {@code 3306} y
     * {@code "3306"} si; {@code Type} y {@code SSL_Mode} se leen sin mayusculas ni espacios
     * (asi los lee {@code Database}), asi que {@code mysql} y {@code MYSQL} tambien.
     */
    static boolean sameSetting(String leaf, Object a, Object b) {
        String left = String.valueOf(a);
        String right = String.valueOf(b);
        if (leaf.equals("Type") || leaf.equals("SSL_Mode")) {
            return left.strip().equalsIgnoreCase(right.strip());
        }
        return Objects.equals(left, right);
    }

    // ---- utilidades -----------------------------------------------------------------------

    private static Refused refused(String... lines) {
        return new Refused(List.of(lines));
    }

    private static String firstLine(String message) {
        if (message == null) return "unknown error";
        int newline = message.indexOf('\n');
        return newline > 0 ? message.substring(0, newline) : message;
    }
}
