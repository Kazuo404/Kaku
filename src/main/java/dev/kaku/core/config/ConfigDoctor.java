package dev.kaku.core.config;

import dev.kaku.core.Kaku;
import dev.kaku.core.service.ConfigChecks;
import dev.kaku.core.util.YamlFiles;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Revisa config.yml al arrancar y, en vez de fallar en silencio, ayuda al dueño:
 *  - Si el YAML esta roto (sintaxis): respalda su archivo, regenera uno valido por defecto
 *    para que el server SIGA funcionando, y reporta EN QUE LINEA esta el error con contexto.
 *  - Si el YAML es valido: avisa de claves de primer nivel mal escritas (typos) sugiriendo
 *    la correcta, y de valores claramente invalidos (p. ej. Database.Type desconocido).
 * Nunca adivina "que quiso poner" el dueño (eso es peligroso): degrada seguro y da un
 * reporte accionable para que lo arregle el mismo.
 */
public final class ConfigDoctor {

    private static final Pattern LINE_IN_MSG = Pattern.compile("line (\\d+)");
    /** Nombre de una clave de primer nivel ("Locale: en_US" -> Locale). */
    private static final Pattern TOP_KEY = Pattern.compile("[\"']?([A-Za-z0-9_]+)[\"']?\\s*:");

    private ConfigDoctor() {
    }

    /** True si el config estaba sano; false si estaba roto y se recupero con defaults. */
    public static boolean check(JavaPlugin plugin) {
        // Se parte de cero: una recarga en caliente no puede heredar el veredicto anterior.
        storageConfigUnreadable = false;
        File file = new File(plugin.getDataFolder(), "config.yml");
        if (!file.exists()) return true; // saveDefaultConfig ya lo creo bien
        boolean healthy = true;
        YamlConfiguration test = new YamlConfiguration();
        try {
            test.load(file);
        } catch (InvalidConfigurationException e) {
            handleBrokenYaml(plugin, file, e);
            healthy = false;
        } catch (IOException e) {
            // Bukkit trata un config ilegible como vacio. El almacenamiento ya no depende de el
            // (es de Kaku, con su propio config.yml), pero el resto si: que se sepa.
            storageConfigUnreadable = true;
            plugin.getLogger().severe("Could not read config.yml (" + e.getMessage() + "); it was"
                    + " left untouched and the plugin runs on its default settings until you"
                    + " fix it and restart.");
            healthy = false;
        }
        if (healthy) {
            // YAML valido: avisos no fatales (el server arranca igual).
            warnUnknownKeys(plugin, test);
            warnInvalidValues(plugin, test);
        }
        for (String resource : knownYamlResources()) {
            File split = new File(plugin.getDataFolder(), resource);
            if (split.exists() && !checkResourceYaml(plugin, split, resource)) healthy = false;
        }
        // Estos no se restauran: su dueño ya sabe vivir con el archivo roto, y poner el de
        // fabrica encima cambiaria el catalogo del servidor. Solo se avisa.
        for (String resource : selfManagedYamlResources()) {
            String problem = yamlProblem(new File(plugin.getDataFolder(), resource), resource);
            if (problem != null) {
                plugin.getLogger().severe(problem + ". The file was left untouched; fix it and"
                        + " run /chatalyst reload.");
                healthy = false;
            }
        }
        return healthy;
    }

    /**
     * Diagnostico bajo demanda (/chatalyst doctor): revisa el config.yml en disco y devuelve
     * los problemas encontrados SIN tocar nada. Lista vacia = todo bien.
     */
    public static List<String> diagnose(JavaPlugin plugin) {
        Kaku core = Kaku.get();
        return diagnose(plugin, core == null ? null : core.configChecks());
    }

    /**
     * Como {@link #diagnose(JavaPlugin)}, con las revisiones que aportan las piezas tomadas de
     * {@code checks} (null = ninguna, como sin core).
     */
    static List<String> diagnose(JavaPlugin plugin, ConfigChecks checks) {
        return diagnose(plugin, checks, true);
    }

    /**
     * Lo que Chatalyst aporta como pieza a {@code /kaku doctor}: sus archivos (YAML roto,
     * ajustes desconocidos, restos de lo mudado, PlaceholderAPI, EssentialsXChat...), SIN el
     * informe de comandos que responde otro plugin ni las revisiones aportadas por las piezas:
     * esas dos ya las pasa Kaku por su cuenta a cada pieza, y saldrian repetidas.
     *
     * @since API 2
     */
    public static List<String> diagnoseFiles(JavaPlugin plugin) {
        return diagnose(plugin, null, false);
    }

    private static List<String> diagnose(JavaPlugin plugin, ConfigChecks checks, boolean commandReport) {
        List<String> out = new ArrayList<>();
        // Which of our commands another plugin actually answers. Decided by load order, so
        // it is invisible from configuration and worth stating outright.
        if (commandReport) {
            for (CommandConflictReport.Lost lost : CommandConflictReport.evaluate(plugin)) {
                out.add("/" + lost.label() + " is answered by " + lost.owner()
                        + ", not Chatalyst (use /chatalyst:" + lost.command()
                        + " for ours, or remove the other plugin's command)");
            }
        }
        File file = new File(plugin.getDataFolder(), "config.yml");
        if (!file.exists()) {
            out.add("config.yml not found");
            return out;
        }
        YamlConfiguration test = new YamlConfiguration();
        boolean mainValid = true;
        try {
            test.load(file);
        } catch (InvalidConfigurationException e) {
            int line = extractLine(e.getMessage());
            out.add("config.yml: YAML syntax error" + (line > 0 ? " at line " + line : "")
                    + ": " + firstLine(e.getMessage()));
            mainValid = false;
        } catch (IOException e) {
            out.add("Cannot read config.yml: " + e.getMessage());
            mainValid = false;
        }
        if (mainValid) {
            Set<String> known = defaultTopKeys(plugin);
            if (!known.isEmpty()) {
                for (String key : test.getKeys(false)) {
                    if (known.contains(key)) continue;
                    String s = closest(key, known);
                    out.add("Unknown setting '" + key + "'"
                            + (s != null ? " - did you mean '" + s + "'?" : ""));
                }
            }
            out.addAll(movedOutNotes(test.getKeys(false)));
            String dbType = test.getString("Database.Type");
            if (dbType != null && !dbType.equalsIgnoreCase("SQLITE")
                    && !dbType.equalsIgnoreCase("MYSQL")) {
                out.add("Database.Type '" + dbType + "' is not valid (use SQLITE or MYSQL)");
            }
        }
        List<String> resources = new ArrayList<>(knownYamlResources());
        resources.addAll(selfManagedYamlResources());
        for (String resource : resources) {
            String problem = yamlProblem(new File(plugin.getDataFolder(), resource), resource);
            if (problem != null) out.add(problem);
        }
        // Market en economy.yml, Rank_Catalog en integrations.yml, gifts.yml entero: tras
        // actualizar sigue todo ahi, y editarlo no cambia nada.
        out.addAll(movedOutLeftovers(plugin.getDataFolder()));
        // El formato de fabrica pinta el rango con %luckperms_prefix%: sin PlaceholderAPI sale
        // tal cual en cada mensaje, y el dueño no sabe por que.
        out.addAll(placeholderApiMissing(new File(plugin.getDataFolder(), "formats"),
                org.bukkit.Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null));
        // EssentialsX Chat formatea el chat por el evento legacy y PISA el renderer moderno
        // de Chatalyst (mensajes planos pegados, sin boton de borrar ni hovers). Es un
        // reemplazo, no un complemento: hay que quitar su jar.
        if (org.bukkit.Bukkit.getPluginManager().getPlugin("EssentialsChat") != null) {
            out.add("EssentialsXChat is installed: it overrides Chatalyst's chat format"
                    + " (plain glued messages, no delete button/hover). Remove"
                    + " EssentialsXChat.jar - Chatalyst replaces it completely");
        }
        // Tienda, Discord y Tebex aportan su propia revision (core.spi.ConfigCheck): el doctor
        // no las conoce, solo las recorre en su orden. Si la pieza no esta, su revision tampoco.
        var merged = plugin.getConfig();
        if (checks != null) out.addAll(checks.run(merged));
        if (merged.getBoolean("Proxy.Enabled", false)) {
            String mode = merged.getString("Proxy.Mode", "legacy");
            if (!ProxyModes.isSupported(mode)) {
                out.add("Proxy.Mode '" + mode
                        + "' is invalid (use native, legacy, both or redis); forwarding is blocked");
            } else if ("redis".equalsIgnoreCase(mode)
                    && !merged.getBoolean("Redis.Enabled", false)) {
                out.add("Proxy.Mode is redis but Redis.Enabled is false; forwarding is blocked");
            }
        }
        return out;
    }

    // ---- YAML roto ------------------------------------------------------------------

    private static void handleBrokenYaml(JavaPlugin plugin, File file, InvalidConfigurationException e) {
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        File backup = new File(plugin.getDataFolder(), "config-broken-" + stamp + ".yml");
        int errorLine = extractLine(e.getMessage());
        List<String> lines;
        try {
            lines = readLines(file);
            Files.copy(file.toPath(), backup.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException backupFailure) {
            storageConfigUnreadable = true;
            plugin.getLogger().severe("config.yml is invalid and could not be read or backed up;"
                    + " it was not touched and the plugin runs on its default settings until"
                    + " you fix it: " + backupFailure.getMessage());
            return;
        }

        // La seccion Database ya no es de este archivo (la lee Kaku de plugins/Kaku/config.yml),
        // pero una instalacion antigua la conserva aqui: es la copia de la que Kaku importa la
        // primera vez y la que leeria una version anterior si se vuelve atras. Por eso se
        // rescata y se pone en el archivo regenerado; si es justo ese bloque el ilegible, el
        // archivo no se toca para no perderla.
        SectionRescue database = rescueSection(lines, "Database");
        if (database.unreadable()) {
            storageConfigUnreadable = true;
            var log = plugin.getLogger();
            log.severe("==============================================================");
            log.severe(" Your config.yml has a YAML syntax error inside (or around) its old");
            log.severe(" Database section. Details: " + firstLine(e.getMessage()));
            log.severe(" The file was NOT changed (a copy is in " + backup.getName() + "),");
            log.severe(" and the plugin runs on its default settings until you fix it and");
            log.severe(" restart. Your storage is not affected: it is set up in");
            log.severe(" plugins/Kaku/config.yml.");
            log.severe("==============================================================");
            return;
        }

        // Rescata la License.Key del archivo roto (aunque el YAML no parsee, la linea suele
        // ser legible) para que el server pueda ARRANCAR igual en vez de morir por la licencia.
        String rescuedKey = rescueValue(lines, "Key");
        // Y la version: regenerar con la del jar haria creer a ConfigUpgrader que ya esta al
        // dia y se saltaria las migraciones pendientes de los demas archivos.
        int rescuedVersion = rescueVersion(lines);

        // Regenera un config valido para que el plugin funcione con defaults. Se compone en
        // memoria y se sustituye de una sola vez: si algo falla queda el archivo roto, que en
        // el proximo arranque se vuelve a revisar — nunca un config de fabrica a medias.
        boolean recoveredKey = rescuedKey != null && !rescuedKey.isEmpty();
        try (var bundled = plugin.getResource("config.yml")) {
            if (bundled == null) throw new IOException("the jar has no default config.yml");
            YamlFiles.writeAtomic(file, recoveredConfig(
                    new String(bundled.readAllBytes(), StandardCharsets.UTF_8),
                    rescuedKey, database.section(), rescuedVersion));
        } catch (IOException | InvalidConfigurationException saveFailure) {
            storageConfigUnreadable = true;
            plugin.getLogger().severe("config.yml is invalid and could not be regenerated; it was"
                    + " not touched and the plugin runs on its default settings until you fix"
                    + " it: " + saveFailure.getMessage());
            return;
        }

        var log = plugin.getLogger();
        log.severe("==============================================================");
        log.severe(" Your config.yml has a YAML syntax error and could not be read.");
        if (errorLine > 0) {
            log.severe(" Problem around line " + errorLine + ":");
            for (String ctx : contextAround(lines, errorLine)) log.severe("   " + ctx);
        }
        log.severe(" Details: " + firstLine(e.getMessage()));
        log.severe("");
        log.severe(" What Chatalyst did so you don't lose anything:");
        log.severe("   - Saved your broken file as " + backup.getName());
        log.severe("   - Started with default settings so the server keeps working");
        if (recoveredKey) {
            log.severe("   - Recovered your License.Key so the server still starts");
        }
        log.severe(" Fix the line above in the backup, copy it back to config.yml,");
        log.severe(" then run /chatalyst reload. Tip: /chatalyst doctor re-checks it.");
        log.severe("==============================================================");
    }

    /**
     * True si config.yml no se pudo leer ni regenerar en la ultima revision. Antes decidia si
     * Chatalyst arrancaba (sin ese archivo no se sabia donde estaban los datos); desde que el
     * almacenamiento es de Kaku, esa decision la toma Kaku con su propio config.yml
     * ({@code dev.kaku.core.db.CoreStorageConfig}) y esto solo informa.
     */
    private static volatile boolean storageConfigUnreadable;

    public static boolean storageConfigUnreadable() {
        return storageConfigUnreadable;
    }

    /**
     * Un bloque de primer nivel rescatado de un YAML que no parsea entero.
     * {@code section == null && !unreadable} = el bloque no estaba en el archivo.
     */
    public record SectionRescue(org.bukkit.configuration.ConfigurationSection section,
                                boolean unreadable) {
    }

    /**
     * El config.yml de fabrica con la licencia y el bloque Database rescatados encima. Sin nada
     * que rescatar sale tal cual viene en el jar.
     */
    static String recoveredConfig(String bundled, String key,
                                  org.bukkit.configuration.ConfigurationSection database)
            throws InvalidConfigurationException {
        return recoveredConfig(bundled, key, database, 0);
    }

    /**
     * @param version el Config_Version del archivo roto (0 = no se pudo leer). Si es anterior a
     *                la actual se conserva, para que las migraciones pendientes corran igual.
     */
    static String recoveredConfig(String bundled, String key,
                                  org.bukkit.configuration.ConfigurationSection database,
                                  int version)
            throws InvalidConfigurationException {
        boolean hasKey = key != null && !key.isEmpty();
        boolean olderVersion = version > 0 && version < ConfigUpgrader.CURRENT_VERSION;
        if (!hasKey && database == null && !olderVersion) return bundled;
        YamlConfiguration recovered = new YamlConfiguration();
        recovered.loadFromString(bundled);
        if (olderVersion) recovered.set("Config_Version", version);
        if (hasKey) recovered.set("License.Key", key);
        if (database != null) {
            for (String leaf : database.getKeys(true)) {
                if (database.isConfigurationSection(leaf)) continue;
                recovered.set("Database." + leaf, database.get(leaf));
            }
        }
        return recovered.saveToString();
    }

    /**
     * Saca el bloque {@code name:} de primer nivel leyendo lineas, y lo parsea SOLO.
     *
     * <p>El error de sintaxis suele estar en otra parte del archivo, asi que el bloque casi
     * siempre se lee bien aunque el archivo entero no. Si el bloque mismo no parsea se dice,
     * en vez de devolver "no estaba": quien llama tiene que distinguir "usa los valores de
     * fabrica" de "aqui habia algo y no lo entiendo".
     */
    public static SectionRescue rescueSection(List<String> lines, String name) {
        String quoted = Pattern.quote(name);
        Pattern header = Pattern.compile("[\"']?" + quoted + "[\"']?\\s*:.*");
        StringBuilder block = new StringBuilder();
        boolean inside = false;
        boolean found = false;
        for (String line : lines) {
            if (header.matcher(line).matches()) {
                // Dos bloques con el mismo nombre: no se sabe cual es el bueno.
                if (found) return new SectionRescue(null, true);
                found = inside = true;
                block.append(line).append('\n');
                continue;
            }
            if (!inside) continue;
            // Otra clave de primer nivel cierra el bloque; lineas vacias y comentarios no.
            boolean topLevel = !line.isEmpty() && !Character.isWhitespace(line.charAt(0))
                    && line.charAt(0) != '#';
            if (!topLevel) {
                block.append(line).append('\n');
                continue;
            }
            // Si lo que lo cierra no es una seccion conocida, es una linea del bloque que
            // perdio la sangria: lo leido hasta aqui esta cortado.
            Matcher next = TOP_KEY.matcher(line);
            if (!next.lookingAt() || !ConfigFiles.isKnownSection(next.group(1))) {
                return new SectionRescue(null, true);
            }
            inside = false;
        }
        if (!found) {
            // La cabecera estropeada (sangrada o sin los dos puntos) tambien es "aqui habia
            // algo y no lo entiendo", no "no habia bloque".
            Pattern damaged = Pattern.compile("\\s*[\"']?" + quoted + "[\"']?(\\s*[:=;].*)?\\s*");
            boolean traces = lines.stream().anyMatch(line -> damaged.matcher(line).matches());
            return new SectionRescue(null, traces);
        }
        YamlConfiguration parsed = new YamlConfiguration();
        try {
            parsed.loadFromString(block.toString());
        } catch (InvalidConfigurationException broken) {
            return new SectionRescue(null, true);
        }
        org.bukkit.configuration.ConfigurationSection section =
                parsed.getConfigurationSection(name);
        // "Database:" seguido de algo que no es un mapa tampoco se puede interpretar. Y un
        // valor con caracteres que no son UTF-8 (una contraseña guardada en ANSI) se
        // reescribiria cambiado: mejor no tocarlo.
        return section == null
                || section.getValues(true).values().toString().indexOf('\uFFFD') >= 0
                ? new SectionRescue(null, true)
                : new SectionRescue(section, false);
    }

    private static boolean checkResourceYaml(JavaPlugin plugin, File file, String resource) {
        try {
            YamlFiles.load(file);
            return true;
        } catch (InvalidConfigurationException ex) {
            String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
            String safe = resource.replace('/', '-').replace('\\', '-');
            File backup = new File(plugin.getDataFolder(), safe + ".broken-" + stamp + ".bak");
            try {
                Files.copy(file.toPath(), backup.toPath(), StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException backupFailure) {
                plugin.getLogger().severe(resource + " is invalid and backup failed; refusing to"
                        + " overwrite it: " + backupFailure.getMessage());
                return false;
            }
            try (var bundled = plugin.getResource(resource)) {
                if (bundled == null) {
                    plugin.getLogger().severe(resource + " is invalid. Preserved as "
                            + backup.getName() + "; no bundled default exists, so repair it manually.");
                    return false;
                }
            } catch (IOException resourceFailure) {
                plugin.getLogger().severe("Could not inspect bundled " + resource + ": "
                        + resourceFailure.getMessage());
                return false;
            }
            try {
                plugin.saveResource(resource, true);
                plugin.getLogger().severe(resource + " was invalid and was restored from defaults."
                        + " The original is preserved as " + backup.getName() + ".");
            } catch (RuntimeException restoreFailure) {
                plugin.getLogger().severe("Could not restore " + resource + ": "
                        + restoreFailure.getMessage());
            }
            return false;
        } catch (IOException ex) {
            plugin.getLogger().severe("Could not read " + resource + ": " + ex.getMessage());
            return false;
        }
    }

    private static List<String> knownYamlResources() {
        List<String> files = new ArrayList<>(ConfigFiles.LAYOUT.keySet());
        // events.yml no esta: es de Matsuri. El que quede en plugins/Chatalyst es la copia de
        // la que Matsuri importa; este plugin ya no trae uno de fabrica con el que "repararla".
        files.addAll(List.of("messages.yml", "rules.yml",
                "formats/chat.yml", "formats/staff.yml", "formats/trade.yml",
                "formats/auction.yml", "formats/pm-sender.yml", "formats/pm-receiver.yml",
                "formats/spy.yml", "lang/en_US.yml", "lang/es_ES.yml"));
        return List.copyOf(files);
    }

    /** YAML que carga y repara su propio modulo: aqui solo se diagnostica. */
    static List<String> selfManagedYamlResources() {
        // tags.yml y tagfx.yml son de Kanban: los diagnostica su plugin.
        return List.of("swear.yml", "itemname-adornos.yml");
    }

    /** Linea de diagnostico de un YAML ilegible; null si esta sano o no existe. */
    static String yamlProblem(File file, String resource) {
        if (!file.exists()) return null;
        try {
            YamlFiles.load(file);
            return null;
        } catch (InvalidConfigurationException ex) {
            int line = extractLine(ex.getMessage());
            return resource + ": YAML syntax error" + (line > 0 ? " at line " + line : "")
                    + ": " + firstLine(ex.getMessage());
        } catch (IOException ex) {
            return "Cannot read " + resource + ": " + ex.getMessage();
        }
    }

    /** Extrae "line N" del mensaje de SnakeYAML (1-indexado). 0 si no se encuentra. */
    private static int extractLine(String msg) {
        if (msg == null) return 0;
        Matcher m = LINE_IN_MSG.matcher(msg);
        int line = 0;
        while (m.find()) line = Integer.parseInt(m.group(1)); // el ultimo suele ser el util
        return line;
    }

    /** Muestra las lineas alrededor del error con una flecha en la culpable. */
    private static List<String> contextAround(List<String> lines, int errorLine) {
        List<String> out = new ArrayList<>();
        int from = Math.max(1, errorLine - 2);
        int to = Math.min(lines.size(), errorLine + 1);
        for (int i = from; i <= to; i++) {
            String prefix = i == errorLine ? " >> " : "    ";
            out.add(prefix + i + " | " + lines.get(i - 1));
        }
        return out;
    }

    /**
     * Lectura tolerante y sin BOM. {@code Files.readAllLines} revienta con un solo byte que no
     * sea UTF-8 (un acento guardado en ANSI), y eso se confundia con un archivo vacio.
     */
    public static List<String> readLines(File file) throws IOException {
        String text = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
        if (text.startsWith("\uFEFF")) text = text.substring(1);
        return text.lines().toList();
    }

    /** Lee el valor de la primera linea "clave: valor" del archivo roto (sin parsear YAML). */
    // Forma de una clave de licencia del owner: "<base64url>.<base64url>" (Ed25519 firmada).
    private static final Pattern LICENSE_TOKEN =
            Pattern.compile("[A-Za-z0-9_-]{20,}\\.[A-Za-z0-9_-]{20,}");

    /** {@code Config_Version: N} de primer nivel de un archivo que no parsea; 0 si no esta. */
    static int rescueVersion(List<String> lines) {
        Pattern p = Pattern.compile("^Config_Version:\\s*(\\d{1,6})\\s*(#.*)?$");
        for (String line : lines) {
            Matcher m = p.matcher(line);
            if (m.matches()) return Integer.parseInt(m.group(1));
        }
        return 0;
    }

    static String rescueValue(List<String> lines, String key) {
        // Primero: cualquier cosa con forma de clave de licencia, en cualquier parte del archivo.
        // Asi un pegado chueco (Key: duplicado, o un "License:" metido dentro del valor) recupera
        // el token real en vez de la basura de una linea anterior.
        // Las lineas comentadas no cuentan: ahi es donde se dejan las claves viejas.
        lines = lines.stream().filter(line -> !line.strip().startsWith("#")).toList();
        for (String line : lines) {
            Matcher token = LICENSE_TOKEN.matcher(line);
            if (token.find()) return token.group();
        }
        // Fallback: el primer valor "key:", sin comillas ni comentario (comportamiento previo).
        Pattern p = Pattern.compile("^\\s*" + Pattern.quote(key) + ":\\s*(.+?)\\s*$");
        for (String line : lines) {
            Matcher m = p.matcher(line);
            if (m.matches()) {
                String v = m.group(1).trim();
                // Quita comillas y un posible comentario al final.
                int hash = v.indexOf(" #");
                if (hash > 0) v = v.substring(0, hash).trim();
                if (v.length() >= 2 && (v.charAt(0) == '"' || v.charAt(0) == '\'')
                        && v.charAt(v.length() - 1) == v.charAt(0)) {
                    v = v.substring(1, v.length() - 1);
                }
                return v;
            }
        }
        return null;
    }

    private static String firstLine(String msg) {
        if (msg == null) return "unknown";
        int nl = msg.indexOf('\n');
        return nl > 0 ? msg.substring(0, nl) : msg;
    }

    // ---- Avisos no fatales (YAML valido) --------------------------------------------

    /** Claves de primer nivel que no existen en el config por defecto -> posible typo. */
    private static void warnUnknownKeys(JavaPlugin plugin, YamlConfiguration user) {
        Set<String> known = defaultTopKeys(plugin);
        if (known.isEmpty()) return;
        for (String key : user.getKeys(false)) {
            if (known.contains(key)) continue;
            String suggestion = closest(key, known);
            if (suggestion != null) {
                plugin.getLogger().warning("config.yml: unknown setting '" + key
                        + "' - did you mean '" + suggestion + "'? (ignored)");
            } else {
                plugin.getLogger().warning("config.yml: unknown top-level setting '" + key + "' (ignored)");
            }
        }
    }

    /** Valores con un conjunto cerrado de opciones que estan fuera de ese conjunto. */
    private static void warnInvalidValues(JavaPlugin plugin, YamlConfiguration user) {
        String dbType = user.getString("Database.Type");
        if (dbType != null && !dbType.equalsIgnoreCase("SQLITE") && !dbType.equalsIgnoreCase("MYSQL")) {
            plugin.getLogger().warning("config.yml: Database.Type '" + dbType
                    + "' is not valid (use SQLITE or MYSQL). Falling back to SQLITE.");
        }
        // Sin getConfig(): esto corre antes del upgrader y del reparto, y cargarla aqui la
        // dejaria en memoria con lo de antes de migrar.
        YamlConfiguration proxy = user;
        try {
            YamlConfiguration network =
                    YamlFiles.load(new File(plugin.getDataFolder(), "network.yml"));
            if (network.contains("Proxy")) proxy = network;
        } catch (IOException | InvalidConfigurationException ignored) {
            // el network.yml roto se reporta en la revision de archivos
        }
        String proxyMode = proxy.getString("Proxy.Mode", "legacy");
        if (proxy.getBoolean("Proxy.Enabled", false)
                && !ProxyModes.isSupported(proxyMode)) {
            plugin.getLogger().warning("Proxy.Mode '" + proxyMode
                    + "' is invalid; cross-server forwarding will remain disabled.");
        }
    }

    private static Set<String> defaultTopKeys(JavaPlugin plugin) {
        Set<String> keys = new LinkedHashSet<>();
        try (InputStreamReader r = new InputStreamReader(
                plugin.getResource("config.yml"), StandardCharsets.UTF_8)) {
            YamlConfiguration def = YamlConfiguration.loadConfiguration(r);
            keys.addAll(def.getKeys(false));
        } catch (Exception ignore) {
            // sin recurso base no podemos comparar; no pasa nada
        }
        return keys.isEmpty() ? keys : knownTopKeys(keys);
    }

    /**
     * Lo del config.yml del jar mas todo lo que tiene fichero propio: un config.yml todavia sin
     * repartir lleva Chat, Market o Discord, y no son erratas.
     */
    static Set<String> knownTopKeys(Set<String> bundled) {
        Set<String> keys = new LinkedHashSet<>(bundled);
        ConfigFiles.LAYOUT.values().forEach(keys::addAll);
        keys.addAll(ConfigFiles.CORE_SECTIONS);
        // Un config.yml sin repartir de una version antigua puede traer lo que hoy es de Ichiba.
        keys.addAll(ConfigFiles.MOVED_OUT);
        // Y las de funciones retiradas, que el dueño conserva aunque ya no hagan nada.
        keys.addAll(ConfigFiles.RETIRED);
        return keys;
    }

    /**
     * Secciones de otro plugin que siguen escritas en config.yml. No son erratas (por eso
     * {@link #knownTopKeys} las acepta), pero Chatalyst las ignora: quien las edite ahi esta
     * editando nada. Las dejo un reparto antiguo (antes de que fueran a
     * {@link ConfigFiles#MOVED_OUT_FILE}); no se mueven solas porque son la copia de la que el
     * otro plugin puede estar a punto de importar.
     */
    static List<String> movedOutNotes(java.util.Collection<String> configTopKeys) {
        return movedOutNotes("config.yml", configTopKeys);
    }

    /**
     * Lo mismo para cualquier archivo de la carpeta: tras actualizar, una seccion mudada sigue
     * tambien en el archivo repartido donde vivia ({@code Market} en economy.yml,
     * {@code Rank_Catalog} en integrations.yml), porque el plugin nuevo la COPIA de ahi.
     */
    static List<String> movedOutNotes(String file, java.util.Collection<String> topKeys) {
        List<String> notes = new ArrayList<>();
        for (String key : topKeys) {
            if (!ConfigFiles.MOVED_OUT.contains(key)) continue;
            if (key.equals("Database")) {
                notes.add(file + " still has 'Database', but the storage settings now live in"
                        + " plugins/Kaku/config.yml (Kaku owns the storage of the whole family):"
                        + " Chatalyst ignores this copy. Kaku imported it from here the first time"
                        + " it started; edit Kaku's file and run /kaku reload, and delete the"
                        + " section from " + file + " once you no longer need to go back to an"
                        + " older Chatalyst");
                continue;
            }
            if (key.equals("Rank_Catalog")) {
                notes.add(file + " still has 'Rank_Catalog', but the rank catalog now lives in"
                        + " plugins/Kaku/ranks.yml (Kaku owns it for the whole family: the store,"
                        + " Tebex, Discord and the rank prizes read it there): Chatalyst ignores"
                        + " this copy. Kaku imported it from here the first time it started; edit"
                        + " Kaku's file and run /kaku reload, and delete the section from " + file
                        + " once you no longer need to go back to an older Chatalyst");
                continue;
            }
            // Antes era "Chat_Game* es de Matsuri y lo demas de Ichiba": los sorteos salian como
            // de Ichiba. Cada seccion dice su dueño en ConfigFiles.
            String owner = ConfigFiles.MOVED_OUT_OWNERS.getOrDefault(key, "another plugin of the family");
            notes.add(file + " still has '" + key + "', which now belongs to " + owner
                    + ": Chatalyst ignores it. " + owner + " imports it from here the first time"
                    + " it starts; change it in plugins/" + owner + "/ instead, and delete it"
                    + " from " + file + " once imported");
        }
        return notes;
    }

    /** Un marcador de PlaceholderAPI: %expansion_lo-que-sea% (siempre con un guion bajo). */
    private static final Pattern PAPI_TOKEN = Pattern.compile("%[A-Za-z0-9]+_[A-Za-z0-9_]+%");

    /**
     * Los formatos que usan marcadores de PlaceholderAPI sin PlaceholderAPI instalado: salen tal
     * cual en el chat ({@code %luckperms_prefix%Steve} en cada mensaje). Solo cuentan las lineas que
     * no son comentario: el formato de fabrica los nombra en su documentacion.
     */
    static List<String> placeholderApiMissing(File formats, boolean papiInstalled) {
        if (papiInstalled || !formats.isDirectory()) return List.of();
        File[] files = formats.listFiles((dir, name) -> name.toLowerCase(Locale.ROOT).endsWith(".yml"));
        if (files == null) return List.of();
        Arrays.sort(files);
        Set<String> tokens = new java.util.TreeSet<>();
        List<String> where = new ArrayList<>();
        for (File file : files) {
            List<String> lines;
            try {
                lines = Files.readAllLines(file.toPath(), StandardCharsets.UTF_8);
            } catch (IOException | java.io.UncheckedIOException unreadable) {
                continue; // de su lectura avisa otra parte del doctor
            }
            boolean found = false;
            for (String line : lines) {
                if (line.stripLeading().startsWith("#")) continue;
                Matcher m = PAPI_TOKEN.matcher(line);
                while (m.find()) {
                    tokens.add(m.group());
                    found = true;
                }
            }
            if (found) where.add("formats/" + file.getName());
        }
        if (tokens.isEmpty()) return List.of();
        List<String> shown = new ArrayList<>(tokens).subList(0, Math.min(3, tokens.size()));
        return List.of(String.join(", ", where) + " use" + (where.size() == 1 ? "s" : "")
                + " PlaceholderAPI placeholders (" + String.join(", ", shown)
                + (tokens.size() > shown.size() ? ", ..." : "") + ") but PlaceholderAPI is not"
                + " installed, so they show up as typed in chat. Install PlaceholderAPI with its"
                + " expansions, or use Chatalyst's own {player_prefix} and {player_suffix}");
    }

    /**
     * Lo mudado que sigue en la carpeta de Chatalyst: secciones en sus archivos repartidos y
     * archivos que se fueron enteros a otro plugin ({@link ConfigFiles#MOVED_OUT_FILES}). Nada de
     * eso lo borra una actualizacion (cada plugin nuevo lo COPIA), y quien lo edite ahi no cambia
     * nada. Un archivo roto se salta: de su sintaxis ya avisa {@link #yamlProblem}.
     */
    static List<String> movedOutLeftovers(File folder) {
        // UNA nota para todo: tras actualizar desde el Chatalyst de antes es lo normal (nada se
        // borra solo), y diez avisos sueltos asustaban a un dueño que no hizo nada mal.
        List<String> parts = new ArrayList<>();
        java.util.Set<String> owners = new java.util.TreeSet<>();
        for (String name : ConfigFiles.LAYOUT.keySet()) {
            File file = new File(folder, name);
            if (!file.isFile()) continue;
            YamlConfiguration yaml = new YamlConfiguration();
            try {
                yaml.load(file);
            } catch (IOException | InvalidConfigurationException broken) {
                continue;
            }
            List<String> sections = new ArrayList<>();
            for (String key : yaml.getKeys(false)) {
                if (!ConfigFiles.MOVED_OUT.contains(key)) continue;
                // Una seccion vacia ("Rank_Catalog: {}" de fabrica) no es nada del dueño.
                if (yaml.isConfigurationSection(key)
                        && yaml.getConfigurationSection(key).getKeys(false).isEmpty()) continue;
                String owner = ConfigFiles.MOVED_OUT_OWNERS.get(key);
                sections.add(key + " (" + owner + ")");
                owners.add(owner);
            }
            if (!sections.isEmpty()) parts.add(name + ": " + String.join(", ", sections));
        }
        java.util.Map<String, List<String>> files = new java.util.TreeMap<>();
        for (var moved : new java.util.TreeMap<>(ConfigFiles.MOVED_OUT_FILES).entrySet()) {
            if (!new File(folder, moved.getKey()).isFile()) continue;
            files.computeIfAbsent(moved.getValue(), owner -> new ArrayList<>()).add(moved.getKey());
            owners.add(moved.getValue());
        }
        if (!files.isEmpty()) {
            List<String> whole = new ArrayList<>();
            files.forEach((owner, names) -> whole.add(String.join(", ", names) + " (" + owner + ")"));
            parts.add("whole files it no longer reads: " + String.join(", ", whole));
        }
        if (parts.isEmpty()) return List.of();
        List<String> where = owners.stream().map(owner -> "plugins/" + owner + "/").toList();
        return List.of("Left over from before the family split and ignored by Chatalyst (each"
                + " plugin copied its part the first time it started): " + String.join(" · ", parts)
                + ". Change them in " + String.join(", ", where) + " instead; these copies can go"
                + " once you no longer need to go back to an older Chatalyst");
    }

    /** Sugerencia mas cercana por distancia de edicion (solo si es razonablemente parecida). */
    private static String closest(String input, Set<String> options) {
        String lc = input.toLowerCase(Locale.ROOT);
        String best = null;
        int bestDist = Integer.MAX_VALUE;
        for (String opt : options) {
            int d = levenshtein(lc, opt.toLowerCase(Locale.ROOT));
            if (d < bestDist) {
                bestDist = d;
                best = opt;
            }
        }
        // Acepta la sugerencia solo si el cambio es pequeño respecto al largo de la palabra.
        return best != null && bestDist <= Math.max(2, input.length() / 3) ? best : null;
    }

    private static int levenshtein(String a, String b) {
        return dev.kaku.core.util.TextDistance.levenshtein(a, b);
    }
}
