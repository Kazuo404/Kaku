package dev.kaku.core.lang;

import dev.kaku.core.util.MM;
import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiFunction;

/**
 * Mensajes traducibles con idioma por jugador. Regla: cliente en espanol -&gt; es_ES;
 * cualquier otro idioma -&gt; en_US. Los mensajes a todos (broadcasts) usan el Locale
 * por defecto de config.yml.
 * <pre>
 *   player.sendMessage(Lang.get(player, "common.no-permission"));   // en el idioma del jugador
 *   Bukkit.broadcast(Lang.get("some.key"));                  // idioma por defecto
 * </pre>
 *
 * <p><b>Varios plugins.</b> Cada plugin de la familia trae sus textos en su jar y los guarda en
 * SU carpeta ({@code plugins/<Plugin>/lang/}). Una clave se busca en los plugins por orden de
 * registro y, al final, en los textos base de Kaku:
 * <ul>
 *   <li>{@link #init} — el plugin principal (Chatalyst): aporta sus textos y ademas decide
 *       {@code Locale} y {@code Auto_Detect_Language} desde su config.</li>
 *   <li>{@link #register} — otro plugin (Ichiba...). Si no hay principal, el primero que se
 *       registro decide el idioma por defecto.</li>
 *   <li>{@link #registerBase} — Kaku: lo que usa el codigo del core, siempre lo ultimo.</li>
 * </ul>
 * Gana el primero, dentro de un MISMO idioma: el del jugador se busca en todos los plugins antes
 * de caer al idioma por defecto o al ingles de ninguno (ver {@code find}).
 *
 * <p><b>Cada clave es de quien la trae en su jar.</b> Un servidor antiguo tiene en
 * {@code plugins/Chatalyst/lang} textos que hoy son de otro plugin (regalos, sorteos...): el
 * Chatalyst de antes los escribio enteros. Esas copias viejas NO responden por una clave que ya
 * trae el jar de otro plugin y no el de Chatalyst: taparian los textos nuevos de su dueño (un
 * "/cht reload" donde ya es "/matsuri reload") y cualquier cambio que el dueño haga en la carpeta
 * del plugin nuevo. Lo que el dueño habia personalizado ahi no se pierde: cada plugin, al
 * mudarse, se trae a su carpeta las hojas que difieren de fabrica (ChatalystImport,
 * GiveawayImport). Una clave que no trae ningun jar (un texto propio del dueño) sigue
 * respondiendo desde el archivo donde este. Los textos base de Kaku no cuentan como dueño: son
 * el ultimo recurso, no le quitan nada a nadie.
 */
public final class Lang {

    /**
     * Lo que Lang necesita de quien aporta textos. Va aparte del {@link JavaPlugin} para poder
     * probar el reparto entre plugins sin servidor.
     */
    interface Texts {

        /** Identidad: dos registros con el mismo nombre son el mismo plugin (p. ej. tras un reload). */
        String name();

        /** La carpeta {@code lang/} del dueño en disco. */
        File folder();

        /** El {@code lang/<locale>.yml} del jar, o null si no lo trae. */
        InputStream bundled(String locale) throws IOException;

        /** Escribe en disco el archivo de fabrica de ese idioma si todavia no existe. */
        void saveDefault(String locale);

        /** {@code Locale} de su config, o null si su config no lo dice. */
        String configuredLocale();

        /** {@code Auto_Detect_Language} de su config, o null si su config no lo dice. */
        Boolean configuredAutoDetect();
    }

    /** Los idiomas que viajan en cada jar. Los demas los añade el dueño como archivo. */
    private static final List<String> BUNDLED_LOCALES = List.of("en_US", "es_ES");

    /**
     * Los textos de UN plugin. {@code user} son los archivos del dueño; {@code jar} las copias
     * del jar (siempre completas): fallback cuando el archivo del dueño, mas viejo, no tiene
     * una clave nueva -&gt; asi un update que añade mensajes no rompe langs ya generados.
     * {@code foreign}: claves que trae el jar de OTRO plugin y no el de este; sus archivos no
     * responden por ellas (son copias viejas de una funcion que se mudo).
     */
    private record Layer(Map<String, YamlConfiguration> user, Map<String, YamlConfiguration> jar,
                         Set<String> foreign) {

        /** En UN idioma concreto: el archivo del dueño y, si no la tiene, la copia del jar. */
        <T> T in(String locale, String key, BiFunction<YamlConfiguration, String, T> read) {
            YamlConfiguration own = foreign.contains(key) ? null : user.get(locale);
            T value = own == null ? null : read.apply(own, key);
            if (value != null) return value;
            YamlConfiguration bundled = jar.get(locale);
            return bundled == null ? null : read.apply(bundled, key);
        }

        /** Ultimo recurso: el primer archivo del dueño, sea del idioma que sea. */
        <T> T anyOwnFile(String key, BiFunction<YamlConfiguration, String, T> read) {
            if (user.isEmpty() || foreign.contains(key)) return null;
            return read.apply(user.values().iterator().next(), key);
        }

        /** Todas las claves (y secciones) que trae su jar, en cualquier idioma. */
        Set<String> shipped() {
            Set<String> keys = new java.util.HashSet<>();
            for (YamlConfiguration bundled : jar.values()) keys.addAll(bundled.getKeys(true));
            return keys;
        }

        Layer withForeign(Set<String> keys) {
            return new Layer(user, jar, Collections.unmodifiableSet(keys));
        }
    }

    /**
     * Todo lo que un lector necesita, publicado de una vez. El chat async lee Lang por mensaje
     * (hover, formato): con un solo campo volatile y una foto inmutable ve la configuracion
     * vieja COMPLETA o la nueva COMPLETA, nunca capas de una recarga con el idioma de otra.
     * Para eso cada llamada lee {@link #snapshot} UNA vez y pasa la foto hacia abajo.
     */
    private record Snapshot(List<Layer> layers, Set<String> locales, String defaultLocale,
                            boolean autoDetect) {
    }

    /** {@code Locale} y {@code Auto_Detect_Language} de la config de un plugin, ya leidos. */
    private record Settings(String locale, Boolean autoDetect) {
    }

    /** Sin nadie registrado (tests, antes del arranque): no hay textos y se devuelve la clave. */
    private static final Snapshot EMPTY = new Snapshot(List.of(), Set.of(), "es_ES", true);

    private static volatile Snapshot snapshot = EMPTY;

    // Quien aporta textos. Solo se toca con el candado de la clase; los lectores usan snapshot.
    private static final List<Texts> registered = new ArrayList<>();
    private static Texts primary;
    private static Texts base;

    /**
     * Ajustes de idioma de cada plugin, leidos de SU config solo cuando ese plugin se registra
     * o se recarga. Asi el {@code /ichiba reload} de un jugador (en Folia, desde el hilo de su
     * region) no lee el {@code getConfig()} de Chatalyst mientras otro hilo lo recarga.
     */
    private static final Map<String, Settings> settings = new java.util.HashMap<>();

    private Lang() {
    }

    // ---- Registro -----------------------------------------------------------

    /**
     * Registra el plugin PRINCIPAL: sus textos, y su config decide {@code Locale} y
     * {@code Auto_Detect_Language} para todos.
     */
    public static void init(JavaPlugin plugin) {
        init(new PluginTexts(plugin));
    }

    /**
     * Añade los textos de otro plugin: guarda sus {@code lang/en_US.yml} y {@code lang/es_ES.yml}
     * en SU carpeta si faltan, y los carga. Sin principal, el primero que se registra decide el
     * idioma por defecto (con las claves de su config si las tiene; si no, en_US y auto-deteccion).
     */
    public static void register(JavaPlugin plugin) {
        register(new PluginTexts(plugin));
    }

    /** Los textos base (Kaku): se consultan los ultimos, cuando ningun plugin tiene la clave. */
    public static void registerBase(JavaPlugin plugin) {
        registerBase(new PluginTexts(plugin));
    }

    /** Retira los textos de un plugin que se apaga. */
    public static void unregister(JavaPlugin plugin) {
        unregister(plugin.getName());
    }

    /**
     * Lo que llama el {@code reload} de un plugin que NO es el principal (Ichiba, Matsuri...):
     * vuelve a leer los textos de todos y la config de idioma de ESE plugin, nada mas. La del
     * principal la lee el principal cuando se recarga el ({@link #load}).
     */
    public static void reload(JavaPlugin plugin) {
        reload(new PluginTexts(plugin));
    }

    static synchronized void init(Texts texts) {
        put(texts);
        primary = texts;
        saveDefaults(texts);
        refresh(texts);
        rebuild();
    }

    static synchronized void register(Texts texts) {
        put(texts);
        saveDefaults(texts);
        refresh(texts);
        rebuild();
    }

    static synchronized void registerBase(Texts texts) {
        // Kaku nunca es a la vez base y plugin: si lo fuera se buscaria dos veces.
        registered.removeIf(known -> known.name().equals(texts.name()));
        settings.remove(texts.name());
        base = texts;
        saveDefaults(texts);
        rebuild();
    }

    static synchronized void unregister(String name) {
        registered.removeIf(known -> known.name().equals(name));
        settings.remove(name);
        if (primary != null && primary.name().equals(name)) primary = null;
        if (base != null && base.name().equals(name)) base = null;
        // Si el idioma pasa a decidirlo otro, se usa lo que se leyo de su config al registrarse.
        rebuild();
    }

    static synchronized void reload(Texts texts) {
        if (registered.stream().anyMatch(known -> known.name().equals(texts.name()))) {
            refresh(texts);
        }
        rebuild();
    }

    /** Solo para tests: deja Lang como antes de que nadie se registrara. */
    static synchronized void reset() {
        registered.clear();
        settings.clear();
        primary = null;
        base = null;
        snapshot = EMPTY;
    }

    /** Lee de la config de ESE plugin sus ajustes de idioma. Solo con el candado de la clase. */
    private static void refresh(Texts texts) {
        settings.put(texts.name(),
                new Settings(texts.configuredLocale(), texts.configuredAutoDetect()));
    }

    /** El mismo plugin que vuelve (reload, PlugMan) conserva su puesto en el orden de busqueda. */
    private static void put(Texts texts) {
        boolean wasPrimary = primary != null && primary.name().equals(texts.name());
        for (int i = 0; i < registered.size(); i++) {
            if (registered.get(i).name().equals(texts.name())) {
                registered.set(i, texts);
                if (wasPrimary) primary = texts;
                return;
            }
        }
        registered.add(texts);
    }

    private static void saveDefaults(Texts texts) {
        for (String locale : BUNDLED_LOCALES) {
            try {
                texts.saveDefault(locale);
            } catch (RuntimeException unwritable) {
                // Sin el archivo en disco siguen valiendo las copias del jar.
            }
        }
    }

    /**
     * Recarga los textos de TODOS los plugins registrados y el idioma por defecto, releyendo la
     * config de quien lo decide (el principal; sin el, el primero que se registro). Es lo que
     * llama el reload del principal, desde su propio hilo; los demas plugins usan
     * {@link #reload(JavaPlugin)}, que no toca la config de nadie mas.
     */
    public static synchronized void load() {
        Texts chief = chief();
        if (chief != null) refresh(chief);
        rebuild();
    }

    /** Quien decide el idioma por defecto: el principal; sin el, el primero que se registro. */
    private static Texts chief() {
        return primary != null ? primary : registered.isEmpty() ? null : registered.get(0);
    }

    /** Construye y publica la foto con lo que hay en disco y los ajustes ya leidos. */
    private static void rebuild() {
        if (registered.isEmpty() && base == null) {
            snapshot = EMPTY;
            return;
        }
        // Se construye una foto NUEVA y se publica de golpe en vez de limpiar/repoblar en sitio:
        // asi un lector concurrente ve la vieja COMPLETA o la nueva COMPLETA.
        List<Texts> order = new ArrayList<>(registered);
        if (base != null) order.add(base);
        List<Layer> read = new ArrayList<>(order.size());
        Set<String> locales = new LinkedHashSet<>();
        for (Texts texts : order) {
            Layer layer = read(texts);
            read.add(layer);
            locales.addAll(layer.user().keySet());
            // Los del jar tambien se detectan: aunque falte su archivo en disco, un jugador en
            // español tiene el es_ES del jar antes que el idioma por defecto.
            locales.addAll(layer.jar().keySet());
        }
        // De quien es cada clave: de los plugins que la traen en su jar (la base de Kaku no
        // cuenta, ver la clase). Una copia vieja en la carpeta de otro plugin no la tapa.
        int plugins = registered.size();
        List<Set<String>> shipped = new ArrayList<>(plugins);
        for (int i = 0; i < plugins; i++) shipped.add(read.get(i).shipped());
        List<Layer> layers = new ArrayList<>(read.size());
        for (int i = 0; i < read.size(); i++) {
            Set<String> foreign = new java.util.HashSet<>();
            if (i < plugins) {
                for (int j = 0; j < plugins; j++) {
                    if (j != i) foreign.addAll(shipped.get(j));
                }
                foreign.removeAll(shipped.get(i));
            }
            layers.add(read.get(i).withForeign(foreign));
        }
        // Manda el principal; sin el, el primero que se registro. Kaku a solas no opina.
        Texts chief = chief();
        String fallbackLocale = chief != null && chief == primary ? "es_ES" : "en_US";
        Settings chosen = chief == null ? null : settings.get(chief.name());
        String locale = chosen == null ? null : chosen.locale();
        Boolean auto = chosen == null ? null : chosen.autoDetect();
        snapshot = new Snapshot(List.copyOf(layers),
                Collections.unmodifiableSet(locales),
                locale == null || locale.isBlank() ? fallbackLocale : configuredLocale(locales, locale),
                auto == null || auto);
    }

    /** Los Locale mal escritos de los que ya se aviso (una vez por valor, no en cada reload). */
    private static final Set<String> WARNED_LOCALES =
            java.util.concurrent.ConcurrentHashMap.newKeySet();

    /**
     * El {@code Locale} de la config tal como se llama el archivo: {@code es}, {@code es_es} o
     * {@code es-ES} son {@code es_ES}. Los textos se buscan por el nombre exacto del archivo, asi
     * que sin esto todo salia en ingles sin ningun aviso. Si nada casa se deja como esta (el
     * dueño puede estar a punto de poner ese archivo) y se avisa una vez.
     */
    static String configuredLocale(java.util.Collection<String> available, String configured) {
        String wanted = configured.strip().replace('-', '_');
        for (String key : available) {
            if (key.equalsIgnoreCase(wanted)) return key;
        }
        String[] parts = wanted.split("_", 2);
        String matched = bestMatch(available, parts[0], parts.length > 1 ? parts[1] : null);
        if (matched != null) return matched;
        if (WARNED_LOCALES.add(configured)) {
            java.util.logging.Logger.getLogger("Kaku").warning("Locale: " + configured
                    + " has no lang/" + wanted + ".yml; texts fall back to en_US. Available: "
                    + String.join(", ", available));
        }
        return configured;
    }

    private static Layer read(Texts texts) {
        Map<String, YamlConfiguration> jar = new LinkedHashMap<>();
        for (String locale : BUNDLED_LOCALES) {
            try (InputStream in = texts.bundled(locale)) {
                if (in != null) {
                    jar.put(locale, YamlConfiguration.loadConfiguration(
                            new InputStreamReader(in, StandardCharsets.UTF_8)));
                }
            } catch (Exception ignore) {
                // sin el default del jar simplemente no hay fallback para ese idioma
            }
        }
        Map<String, YamlConfiguration> user = new LinkedHashMap<>();
        File dir = texts.folder();
        File[] files = dir == null ? null
                : dir.listFiles((d, n) -> n.toLowerCase(java.util.Locale.ROOT).endsWith(".yml"));
        if (files != null) {
            java.util.Arrays.sort(files); // el "cualquier archivo" de respaldo no depende del disco
            for (File f : files) {
                String name = f.getName().substring(0, f.getName().length() - 4);
                user.put(name, YamlConfiguration.loadConfiguration(f));
            }
        }
        return new Layer(Collections.unmodifiableMap(user), Collections.unmodifiableMap(jar),
                Set.of());
    }

    // ---- API ----------------------------------------------------------------

    /** Mensaje en el idioma del jugador (consola = idioma por defecto). */
    public static Component get(CommandSender who, String key, Object... replacements) {
        Snapshot now = snapshot; // una sola lectura del volatile por llamada
        return MM.full(rawFor(now, localeFor(now, who), key, replacements));
    }

    /** Mensaje en el idioma por defecto (para broadcasts). */
    public static Component get(String key, Object... replacements) {
        Snapshot now = snapshot;
        return MM.full(rawFor(now, now.defaultLocale(), key, replacements));
    }

    /** Texto crudo en el idioma por defecto. */
    public static String raw(String key, Object... replacements) {
        Snapshot now = snapshot;
        return rawFor(now, now.defaultLocale(), key, replacements);
    }

    /** Texto crudo en el idioma del jugador (para concatenar dentro de GUIs). */
    public static String raw(CommandSender who, String key, Object... replacements) {
        Snapshot now = snapshot;
        return rawFor(now, localeFor(now, who), key, replacements);
    }

    /** Lista de textos crudos en el idioma por defecto. */
    public static List<String> rawList(String key, Object... replacements) {
        Snapshot now = snapshot;
        return rawListFor(now, now.defaultLocale(), key, replacements);
    }

    /** Lista de textos crudos en el idioma del jugador (para mensajes multilinea). */
    public static List<String> rawList(CommandSender who, String key, Object... replacements) {
        Snapshot now = snapshot;
        return rawListFor(now, localeFor(now, who), key, replacements);
    }

    /**
     * Si alguna capa trae esa clave (en cualquier idioma). Hoy una clave que falta devuelve la
     * propia clave; esto deja a quien pueda tener un fallback distinguirlo.
     *
     * @since API 2
     */
    public static boolean has(String key) {
        if (key == null || key.isBlank()) return false;
        Snapshot now = snapshot;
        return find(now, now.defaultLocale(), key,
                (yaml, path) -> yaml.isString(path) ? yaml.getString(path) : null) != null;
    }

    // ---- Interno ------------------------------------------------------------

    private static String rawFor(Snapshot now, String locale, String key, Object... replacements) {
        String value = find(now, locale, key,
                (yaml, path) -> yaml.isString(path) ? yaml.getString(path) : null);
        if (value == null) value = key; // no esta ni en el lang del usuario ni en el default
        return applyReplacements(value, replacements);
    }

    private static List<String> rawListFor(Snapshot now, String locale, String key,
                                           Object... replacements) {
        List<String> found = find(now, locale, key,
                (yaml, path) -> yaml.isList(path) ? yaml.getStringList(path) : null);
        if (found == null) return Collections.emptyList();
        // Siempre una lista nueva: el que llama no puede mutilar el YAML.
        List<String> out = new ArrayList<>(found.size());
        for (String value : found) {
            out.add(applyReplacements(value, replacements));
        }
        return out;
    }

    // Sustitucion en UNA sola pasada: los valores insertados nunca se re-escanean. Con el
    // replace secuencial anterior, un valor sustituido temprano que contuviera el token de
    // un placeholder POSTERIOR ("{duration}" escrito dentro de un motivo) se expandia
    // tambien, dejando que texto de usuario inyectara valores de sistema en el mensaje.
    private static String applyReplacements(String value, Object... replacements) {
        if (replacements.length < 2 || value == null || value.indexOf('{') < 0) return value;
        Map<String, String> byToken = new java.util.HashMap<>();
        for (int i = 0; i + 1 < replacements.length; i += 2) {
            byToken.putIfAbsent("{" + replacements[i] + "}",
                    String.valueOf(replacements[i + 1]));
        }
        StringBuilder out = new StringBuilder(value.length() + 16);
        int from = 0;
        while (true) {
            int open = value.indexOf('{', from);
            if (open < 0) break;
            int close = value.indexOf('}', open + 1);
            if (close < 0) break;
            String replacement = byToken.get(value.substring(open, close + 1));
            if (replacement != null) {
                out.append(value, from, open).append(replacement);
                from = close + 1;
            } else {
                // No es un placeholder nuestro ({default:mute}, llaves sueltas): se copia tal
                // cual y se sigue buscando desde el siguiente caracter.
                out.append(value, from, open + 1);
                from = open + 1;
            }
        }
        out.append(value, from, value.length());
        return out.toString();
    }

    /**
     * Busca la clave por IDIOMAS y, dentro de cada idioma, plugin a plugin en orden de registro
     * con Kaku al final (archivo del dueño antes que la copia del jar):
     * <ol>
     *   <li>el idioma pedido, en todas las capas;</li>
     *   <li>el idioma por defecto, en todas las capas;</li>
     *   <li>en_US, en todas las capas;</li>
     *   <li>y solo entonces cualquier archivo del dueño.</li>
     * </ol>
     * Antes se agotaba la capa entera de un plugin (con su ingles, o un {@code de_DE.yml}
     * cualquiera) antes de mirar la siguiente: un jugador en español recibia el ingles de
     * Chatalyst aunque Ichiba tuviera su texto en español.
     */
    private static <T> T find(Snapshot now, String locale, String key,
                              BiFunction<YamlConfiguration, String, T> read) {
        Set<String> tiers = new LinkedHashSet<>(3);
        if (locale != null) tiers.add(locale);
        tiers.add(now.defaultLocale());
        tiers.add("en_US");
        for (String tier : tiers) {
            for (Layer layer : now.layers()) {
                T value = layer.in(tier, key, read);
                if (value != null) return value;
            }
        }
        for (Layer layer : now.layers()) {
            T value = layer.anyOwnFile(key, read);
            if (value != null) return value;
        }
        return null;
    }

    /** True if this sender's client is in Spanish (used for bilingual command aliases). */
    public static boolean isSpanish(CommandSender who) {
        // Cualquier variante de español (es_ES, es_MX, ...) usa el convenio _es de la config
        // (Reply_es, Message_es, etiquetas {$}). El idioma completo lo dan los archivos lang/.
        String locale = localeFor(snapshot, who);
        return locale != null && locale.toLowerCase(java.util.Locale.ROOT).startsWith("es");
    }

    // Espanol (cualquier variante) -> es_ES; el resto -> en_US.
    private static String localeFor(Snapshot now, CommandSender who) {
        // Sin auto-deteccion (o para la consola) TODOS reciben el idioma por defecto.
        if (!now.autoDetect() || !(who instanceof Player p)) return now.defaultLocale();
        try {
            java.util.Locale loc = p.locale();
            // Escanea los lang/*.yml de TODOS los plugins (incluye los que el dueño añada, p. ej.
            // zh_CN.yml o fr_FR.yml): con solo poner el archivo, el idioma se detecta y se asocia.
            String matched = bestMatch(now.locales(), loc.getLanguage(), loc.getCountry());
            return matched != null ? matched : now.defaultLocale();
        } catch (Throwable t) {
            return now.defaultLocale();
        }
    }

    /**
     * Nucleo testeable: elige el mejor locale de {@code available} para language+country.
     * Prioridad:
     *   1) coincidencia exacta idioma_PAIS (pt_BR -&gt; pt_BR.yml),
     *   2) mismo idioma, cualquier pais (pt_BR -&gt; pt_PT.yml).
     * Null si no hay ninguno; el que llama cae al idioma por defecto.
     */
    static String bestMatch(java.util.Collection<String> available, String language, String country) {
        if (language == null || language.isBlank()) return null;
        String lang = language.toLowerCase(java.util.Locale.ROOT);
        if (country != null && !country.isBlank()) {
            String full = lang + "_" + country.toLowerCase(java.util.Locale.ROOT);
            for (String key : available) {
                if (key.toLowerCase(java.util.Locale.ROOT).equals(full)) return key;
            }
        }
        String prefix = lang + "_";
        for (String key : available) {
            String lower = key.toLowerCase(java.util.Locale.ROOT);
            // Solo nombres con forma de idioma: una copia "es_ES copy.yml" o "es_ES.old.yml" no
            // es un idioma y no puede servirse antes que es_ES.yml.
            if (lower.equals(lang) || (lower.startsWith(prefix)
                    && lower.substring(prefix.length()).matches("[a-z0-9]{2,4}"))) {
                return key;
            }
        }
        return null;
    }

    /** Los textos de un plugin de verdad: su jar, su carpeta y su config. */
    private record PluginTexts(JavaPlugin plugin) implements Texts {

        @Override
        public String name() {
            return plugin.getName();
        }

        @Override
        public File folder() {
            return new File(plugin.getDataFolder(), "lang");
        }

        @Override
        public InputStream bundled(String locale) {
            return plugin.getResource(resource(locale));
        }

        @Override
        public void saveDefault(String locale) {
            if (new File(plugin.getDataFolder(), resource(locale)).exists()) return;
            // saveResource lanza si el jar no lo trae: un plugin sin ese idioma no es un error.
            try (InputStream in = plugin.getResource(resource(locale))) {
                if (in == null) return;
            } catch (IOException ignore) {
                return;
            }
            plugin.saveResource(resource(locale), false);
        }

        @Override
        public String configuredLocale() {
            return plugin.getConfig().getString("Locale");
        }

        @Override
        public Boolean configuredAutoDetect() {
            var config = plugin.getConfig();
            return config.contains("Auto_Detect_Language")
                    ? config.getBoolean("Auto_Detect_Language") : null;
        }

        private static String resource(String locale) {
            return "lang/" + locale + ".yml";
        }
    }
}
