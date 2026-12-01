package dev.kaku.core.config;

import dev.kaku.core.util.YamlFiles;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Splits the configuration across per-domain files on disk (chat.yml, moderation.yml,
 * economy.yml, players.yml, bot.yml, network.yml, integrations.yml) while the rest of the
 * plugin keeps using a single merged {@code getConfig()} — no other class needs to know the
 * config is split.
 *
 * <ul>
 *   <li>{@link #merge} overlays the disk split files (as values) and the jar split resources
 *       (as defaults) onto the already-loaded main config; call it after super.reloadConfig().</li>
 *   <li>{@link #save} writes the in-memory config back to its files, preserving each file's
 *       comments (loads the file, overlays leaf values, saves).</li>
 *   <li>{@link #ensureSplit} runs once on enable: brand-new installs get the commented jar
 *       defaults; an existing monolithic config.yml is migrated (values kept, backed up).</li>
 * </ul>
 */
public final class ConfigFiles {

    private ConfigFiles() {
    }

    /** Split file -&gt; the top-level sections it owns. config.yml keeps everything else. */
    public static final Map<String, List<String>> LAYOUT = layout();
    private static final Map<String, String> SECTION_FILE = invert(LAYOUT);

    private static Map<String, List<String>> layout() {
        Map<String, List<String>> m = new LinkedHashMap<>();
        m.put("chat.yml", List.of("Chat", "Channels", "Channel_Router", "Me", "Say",
                "Mentions", "Grammar", "Tab_Complete", "Vanilla_Messages", "Unknown_Command",
                "Message_Replacements", "Server_Brand"));
        // La deteccion del staff (Staff_Item_Audit, Item_Watch, Autoclick, Xray, Anti_Exploit) y
        // Staff_Security son de Mamori (plugins/Mamori/detection.yml y staff.yml), los reportes
        // (Reports) tambien (plugins/Mamori/reports.yml), y los silencios (Mute), los puntos de
        // aviso (Warning_Points) y la suite del staff (Staff_Moderation) igual (staff.yml). Ver
        // MOVED_OUT_OWNERS.
        m.put("moderation.yml", List.of(
                "Anti_Spam", "Anti_Bot", "Chat_Security", "Command_Blocker",
                "Command_Cooldowns", "Log"));
        // Market y Trade (/ah y /trade) son de Ichiba; aqui queda el anuncio de los mercados
        // de OTROS plugins en el chat.
        m.put("economy.yml", List.of("Trade_Plugins"));
        // Tag (Tag.Max_Length) es de Kanban, con los tags y titulos; Fancy_Signs (carteles de
        // madera con colores) tambien. Ver MOVED_OUT_OWNERS.
        m.put("players.yml", List.of("Afk", "Private_Messages", "Mail", "Nick",
                "Chat_Color", "Item_Name", "Newcomer", "Spy", "Anonymous",
                "Marriage", "Profile"));
        m.put("bot.yml", List.of("Announcer", "Auto_Responses"));
        m.put("network.yml", List.of("Staff_Mentions", "Proxy", "Network_Admin", "Redis"));
        // store.yml (Store, Store_Catalog, Store_Sections) y la seccion Tebex ya no son de este
        // plugin: son de Ichiba (plugins/Ichiba/store.yml y tebex.yml). Ver MOVED_OUT_OWNERS.
        // nametag.yml (Nametag, Tab_List, TAB: como se DIBUJA al jugador) ya no es de este
        // plugin: es de Kanban (plugins/Kanban/nametag.yml). Ver MOVED_OUT_OWNERS.
        // holograms.yml (Holograms, Hologram_Presets: los carteles flotantes /cartel) ya no es de
        // este plugin: es de Kanban (plugins/Kanban/holograms.yml). Ver MOVED_OUT_OWNERS.
        // El bot de Discord (Discord) es de Hashi (plugins/Hashi/config.yml). Ver MOVED_OUT_OWNERS.
        // Dynmap (los marcadores de los reportes) es de Mamori, con los reportes.
        m.put("integrations.yml", List.of("External_Mutes", "DiscordSRV_Bridge", "Voice",
                "PacketEvents", "Scripting",
                "Variables", "Command_Aliases"));
        return java.util.Collections.unmodifiableMap(m);
    }

    /**
     * Sections that used to live in another file. Applied on every startup and idempotent:
     * once the source no longer holds the section there is nothing left to do.
     */
    private static final List<Relocation> RELOCATIONS = List.of();
    // La unica que hubo (integrations.yml -> nametag.yml) se fue con Kanban: ahora es Kanban
    // quien busca Nametag/Tab_List/TAB en nametag.yml o en el integrations.yml antiguo.

    private record Relocation(String from, String to, List<String> sections) {
    }

    /**
     * Cada seccion que ya no es de este plugin y el plugin de la familia que la tiene ahora.
     * Se fueron con Ichiba (ranking, regalos, alquileres), con Matsuri (preguntas del chat,
     * sorteos) o con Kaku (el almacenamiento), que las leen de su propia carpeta y las importan
     * de aqui la primera vez que arrancan. El dueño de cada una es lo que le dice al dueño del
     * servidor {@code ConfigDoctor} ("ahora es de X: cambialo en plugins/X/"): al mudar una
     * seccion, se añade AQUI con su plugin y {@link #MOVED_OUT} la recoge sola.
     */
    public static final Map<String, String> MOVED_OUT_OWNERS = Map.ofEntries(
            Map.entry("Balance_Top", "Ichiba"), Map.entry("Gifts", "Ichiba"),
            Map.entry("Gift_Tiers", "Ichiba"), Map.entry("Rentals", "Ichiba"),
            Map.entry("Rental_Categories", "Ichiba"), Map.entry("Rental_Offers", "Ichiba"),
            Map.entry("Chat_Games", "Matsuri"), Map.entry("Chat_Game_Questions", "Matsuri"),
            // Los sorteos son de Matsuri (plugins/Matsuri/giveaway.yml), que lo importa de aqui.
            Map.entry("Giveaway", "Matsuri"), Map.entry("Giveaway_Categories", "Matsuri"),
            Map.entry("Giveaway_Menu", "Matsuri"), Map.entry("Giveaway_Prizes", "Matsuri"),
            // El mercado (/ah y /trade) es de Ichiba (plugins/Ichiba/market.yml), que lo importa
            // de aqui. Trade_Plugins NO: es el anuncio de mercados ajenos y se queda en Chatalyst.
            Map.entry("Market", "Ichiba"), Map.entry("Trade", "Ichiba"),
            // La tienda de objetos y Tebex (rangos de pago, vitrina /ranks, presentaciones) son de
            // Ichiba (plugins/Ichiba/store.yml y tebex.yml), que los importa de aqui. Lo de
            // Discord que NOMBRA un producto (Discord.Linking.Reward.Product, Discord.Boost.Product)
            // va con el bot, a Hashi.
            Map.entry("Store", "Ichiba"), Map.entry("Store_Catalog", "Ichiba"),
            Map.entry("Store_Sections", "Ichiba"), Map.entry("Tebex", "Ichiba"),
            // El catalogo de rangos es de Kaku (plugins/Kaku/ranks.yml), que lo importa de aqui: lo
            // leen la tienda, Tebex, Discord y los premios de rango, y ninguno depende de otro.
            // El panel web es de Mado (plugins/Mado/config.yml), que lo importa de aqui (de
            // config.yml, o de moved-out.yml si lo repartio un config.yml monolitico antiguo).
            Map.entry("Panel", "Mado"),
            // Lo que se ve del jugador (nametags y tab) es de Kanban (plugins/Kanban/nametag.yml),
            // que lo importa de aqui (nametag.yml, o integrations.yml de una instalacion anterior).
            Map.entry("Nametag", "Kanban"), Map.entry("Tab_List", "Kanban"),
            Map.entry("TAB", "Kanban"),
            // El bot de Discord es de Hashi (plugins/Hashi/config.yml), que lo importa de aqui
            // (integrations.yml, config.yml o moved-out.yml de una instalacion anterior).
            Map.entry("Discord", "Hashi"),
            // Los tags, titulos y sus efectos son de Kanban (lo que se ve del jugador), que lo
            // importa de aqui (players.yml; tags.yml y tagfx.yml van enteros, MOVED_OUT_FILES).
            Map.entry("Tag", "Kanban"),
            // Los carteles flotantes (/cartel: plugins/Kanban/holograms.yml) y los carteles de madera
            // con colores (Fancy_Signs: plugins/Kanban/signs.yml) son de Kanban, que los importa
            // de aqui (holograms.yml y players.yml; los carteles y las imagenes, de data/ e images/).
            Map.entry("Holograms", "Kanban"), Map.entry("Hologram_Presets", "Kanban"),
            Map.entry("Fancy_Signs", "Kanban"),
            Map.entry("Rank_Catalog", "Kaku"),
            // La deteccion del staff y su registro de seguridad son de Mamori (plugins/Mamori/
            // detection.yml y staff.yml), que los importa de aqui (moderation.yml). Los registros de
            // contenedores y de combate (Spy.Containers y Spy.Combat de players.yml) tambien, pero
            // son subsecciones de Spy, que se queda: Chatalyst simplemente ya no las lee.
            Map.entry("Staff_Item_Audit", "Mamori"), Map.entry("Item_Watch", "Mamori"),
            Map.entry("Autoclick", "Mamori"), Map.entry("Xray", "Mamori"),
            Map.entry("Anti_Exploit", "Mamori"), Map.entry("Staff_Security", "Mamori"),
            // Los reportes y sus marcadores en Dynmap (plugins/Mamori/reports.yml), importados de
            // moderation.yml e integrations.yml.
            Map.entry("Reports", "Mamori"), Map.entry("Dynmap", "Mamori"),
            // Los silencios, los puntos de aviso, la suite del staff (/staff) y sus horas de
            // servicio (plugins/Mamori/staff.yml), importados de moderation.yml y config.yml.
            Map.entry("Mute", "Mamori"), Map.entry("Staff_Moderation", "Mamori"),
            Map.entry("Warning_Points", "Mamori"), Map.entry("Staff_Activity", "Mamori"),
            // El almacenamiento es de Kaku (plugins/Kaku/config.yml), que la importa de aqui.
            Map.entry("Database", "Kaku"));

    /**
     * Secciones que ya no son de este plugin (las de {@link #MOVED_OUT_OWNERS}).
     *
     * <p>Una instalacion antigua las sigue teniendo escritas (Balance_Top en economy.yml, y
     * los ficheros gifts.yml, rentals.yml y chatgames.yml enteros). No se borran — son la
     * copia de la que el otro plugin importa, y borrar configuracion ajena no es cosa de este
     * — pero tampoco se cargan: si entraran en {@code getConfig()}, {@link #save} las mandaria
     * a config.yml por no tener fichero, y ahi quedaria una segunda copia que nadie lee.
     */
    public static final Set<String> MOVED_OUT = MOVED_OUT_OWNERS.keySet();

    /**
     * Archivos repartidos que se fueron ENTEROS a otro plugin de la familia, con su dueño. El
     * plugin nuevo los copia a su carpeta con el mismo nombre la primera vez que arranca y el de
     * aqui se queda (es la copia de la que importa y la que leeria una version anterior), pero
     * Chatalyst ya no lo lee: {@code ConfigDoctor} lo dice para que nadie lo edite esperando un
     * cambio. Ninguno puede estar a la vez en {@link #LAYOUT}.
     */
    public static final Map<String, String> MOVED_OUT_FILES = Map.of(
            "gifts.yml", "Ichiba", "rentals.yml", "Ichiba",
            "chatgames.yml", "Matsuri", "events.yml", "Matsuri", "giveaway.yml", "Matsuri",
            "store.yml", "Ichiba", "nametag.yml", "Kanban",
            "tags.yml", "Kanban", "tagfx.yml", "Kanban", "holograms.yml", "Kanban");

    /**
     * Las de {@link #MOVED_OUT} que vivian en el propio config.yml. Al repartir un config.yml
     * antiguo se quedan en el (no van a {@link #MOVED_OUT_FILE}): es donde las busca quien las
     * importa y donde las leeria una version anterior si el dueño vuelve atras. Tampoco aqui
     * se cargan ni se guardan.
     */
    static final Set<String> MOVED_OUT_STAYING_IN_CONFIG = Set.of("Database", "Staff_Activity");

    /**
     * Secciones de funciones que Chatalyst 2.0.0 retiro (traduccion en vivo y candados de
     * cofres): no son de ningun plugin. Una instalacion antigua las conserva en disco tal cual
     * (integrations.yml, config.yml o su chestlocks.yml entero): no se cargan, no se guardan y
     * no son erratas. Quien las avisa, una vez, es el propio Chatalyst al arrancar.
     */
    static final Set<String> RETIRED = Set.of("Translation", "Chest_Locks");

    /** Si la seccion no entra en {@code getConfig()} ni se escribe: mudada o retirada. */
    private static boolean notOurs(String section) {
        return MOVED_OUT.contains(section) || RETIRED.contains(section);
    }

    private static Map<String, String> invert(Map<String, List<String>> layout) {
        Map<String, String> out = new LinkedHashMap<>();
        for (var e : layout.entrySet()) {
            for (String section : e.getValue()) out.put(section, e.getKey());
        }
        return out;
    }

    /** True si es una seccion de primer nivel del plugin, viva en el fichero que viva. */
    static boolean isKnownSection(String section) {
        // Las que se mudaron siguen escritas en ficheros antiguos: son secciones, no erratas.
        return SECTION_FILE.containsKey(section) || CORE_SECTIONS.contains(section)
                || notOurs(section);
    }

    /** File a top-level section belongs to (config.yml when it is not mapped to a split file). */
    public static String fileFor(String section) {
        return SECTION_FILE.getOrDefault(section, "config.yml");
    }

    /**
     * Las secciones que son del propio config.yml. Todo lo demas o esta en {@link #LAYOUT}, o
     * no tiene casa — y no tener casa es como nace el residuo que reventaba las
     * actualizaciones (ver {@code migrateFromMonolithic}): {@link #save} manda a config.yml
     * cualquier seccion sin fichero declarado, y el dia que alguien la añade a LAYOUT quedan
     * dos copias vivas de lo mismo.
     */
    static final Set<String> CORE_SECTIONS = Set.of(
            "Config_Version", "License", "Permissions_List", "Updates", "Groups",
            "Locale", "Auto_Detect_Language", "Commands_Owned_Elsewhere");

    /** Una linea por seccion y por arranque: es un aviso para quien desarrolla, no un bucle. */
    private static final Set<String> HOMELESS_ALREADY_REPORTED =
            java.util.concurrent.ConcurrentHashMap.newKeySet();

    /**
     * Avisa de una seccion que se esta escribiendo en config.yml sin ser suya.
     *
     * <p>Es el unico sitio donde el residuo puede nacer, asi que es el unico sitio donde se
     * puede ver venir: cuando aparece, la seccion todavia no le ha hecho daño a nadie.
     */
    private static void warnIfHomeless(JavaPlugin plugin, String section) {
        warnIfHomeless(plugin.getLogger(), section);
    }

    private static void warnIfHomeless(java.util.logging.Logger logger, String section) {
        if (isKnownSection(section)) return;
        if (!HOMELESS_ALREADY_REPORTED.add(section)) return;
        logger.warning(section + " has no file of its own and is being written to"
                + " config.yml. It belongs in one of the per-domain files; leaving it here"
                + " means a future version that gives it a file would find two live copies.");
    }

    /**
     * Texto de configuracion con el default del JAR como respaldo.
     *
     * <p>Bukkit da prioridad al default EXPLICITO de {@code getString(path, def)} sobre el
     * empaquetado: pasar {@code ""} ahi deja la clave vacia en cuanto falta del archivo del
     * usuario — y falta en cualquier config generada antes de que la clave existiera. El
     * sintoma es una funcion que "no hace nada" sin ningun error (un hover que no sale, un
     * prefijo que desaparece). Esta variante mira el VALOR, luego el default del jar y solo
     * al final el respaldo del codigo.
     */
    public static String string(FileConfiguration cfg, String path, String fallback) {
        String value = cfg.getString(path);
        return value != null ? value : fallback;
    }

    // ---- reload (merge) --------------------------------------------------------------------

    public static void merge(JavaPlugin plugin, FileConfiguration cfg) {
        mergeReporting(plugin, cfg);
    }

    /**
     * {@link #merge} que dice que ficheros de dominio no se pudieron leer. De esos sigue en uso
     * la ultima version que se leyo bien (en un reload, la de antes de la edicion rota); solo si
     * nunca se leyo bien (primer arranque) funcionan con los valores de fabrica.
     *
     * @return los ficheros rechazados (p. ej. {@code moderation.yml}); vacia si todo bien
     */
    public static List<String> mergeReporting(JavaPlugin plugin, FileConfiguration cfg) {
        List<String> rejected = mergeDisk(plugin.getDataFolder(), cfg, plugin.getLogger());
        // 2) Jar split resources as DEFAULTS, so any missing key still resolves at runtime even
        //    if a user's split file is incomplete (or a future version adds keys).
        for (String file : LAYOUT.keySet()) {
            try (InputStream in = plugin.getResource(file)) {
                if (in == null) continue;
                cfg.addDefaults(YamlConfiguration.loadConfiguration(
                        new InputStreamReader(in, StandardCharsets.UTF_8)));
            } catch (IOException ignored) {
                // a missing/broken resource just means no extra defaults for that file
            }
        }
        return rejected;
    }

    /**
     * Ultima version que se leyo bien de cada fichero de dominio (clave: ruta absoluta). Un
     * reload con un moderation.yml roto no puede dejar el bloqueador de comandos o el anti-bot
     * con los valores de fabrica: sigue la version anterior hasta que el dueño lo arregle.
     */
    private static final Map<String, YamlConfiguration> LAST_GOOD =
            new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * La mitad de {@link #merge} que lee del disco, sin plugin para poder probarla.
     *
     * @return los ficheros que no se pudieron leer
     */
    static List<String> mergeDisk(File dir, FileConfiguration cfg, java.util.logging.Logger logger) {
        List<String> rejected = new ArrayList<>();
        // 1) Disk split files as VALUES (they win over the monolithic config.yml if both exist).
        for (String file : LAYOUT.keySet()) {
            File f = new File(dir, file);
            String key = f.getAbsoluteFile().toPath().normalize().toString();
            if (!f.exists()) {
                LAST_GOOD.remove(key);
                continue;
            }
            YamlConfiguration disk;
            try {
                disk = YamlFiles.load(f);
            } catch (Exception ex) {
                rejected.add(file);
                YamlConfiguration previous = LAST_GOOD.get(key);
                if (previous != null) {
                    logger.severe(file + " has a syntax error and was not reloaded; the version"
                            + " read before stays in use until it is fixed: " + ex.getMessage());
                    copyTopLevel(cfg, previous);
                } else {
                    logger.severe("Refusing to merge invalid " + file + ": "
                            + ex.getMessage() + ". Run /cht doctor or restore its backup.");
                }
                continue;
            }
            LAST_GOOD.put(key, disk);
            copyTopLevel(cfg, disk);
        }
        // Un economy.yml antiguo trae Balance_Top, y un config.yml sin repartir puede traerlas
        // todas: se quitan de la memoria DESPUES de leer, que es cuando ya han entrado.
        dropMovedOut(cfg);
        return List.copyOf(rejected);
    }

    /**
     * Saca de la config en memoria lo que ya es de otro plugin (ver {@link #MOVED_OUT}) y lo
     * retirado ({@link #RETIRED}). En disco no se toca nada: el economy.yml o el config.yml
     * antiguos conservan esas secciones.
     */
    static void dropMovedOut(FileConfiguration cfg) {
        for (String section : MOVED_OUT) {
            if (cfg.isSet(section)) cfg.set(section, null);
        }
        for (String section : RETIRED) {
            if (cfg.isSet(section)) cfg.set(section, null);
        }
    }

    static void copyTopLevel(FileConfiguration target, ConfigurationSection src) {
        for (String key : src.getKeys(false)) {
            Object value = src.get(key);
            if (value instanceof ConfigurationSection section) {
                target.set(key, null);
                copySection(section, target.createSection(key));
            } else {
                target.set(key, value);
            }
        }
    }

    private static void copySection(ConfigurationSection from, ConfigurationSection to) {
        for (String key : from.getKeys(false)) {
            Object value = from.get(key);
            if (value instanceof ConfigurationSection section) {
                copySection(section, to.createSection(key));
            } else {
                to.set(key, value);
            }
        }
    }

    // ---- save (distribute, comment-preserving) --------------------------------------------

    public static boolean save(JavaPlugin plugin, FileConfiguration cfg) {
        return save(plugin.getDataFolder(), cfg, plugin.getLogger());
    }

    /** {@link #save(JavaPlugin, FileConfiguration)} sin plugin, para poder probarlo. */
    static synchronized boolean save(File dir, FileConfiguration cfg,
                                     java.util.logging.Logger logger) {
        Map<String, YamlConfiguration> byFile = new LinkedHashMap<>();
        Map<String, File> paths = new LinkedHashMap<>();
        try {
            for (String section : cfg.getKeys(false)) {
                // Por si alguien la volvio a poner en memoria: lo de otro plugin no se escribe.
                // La copia antigua que haya en disco sigue ahi tal cual (se carga el fichero y
                // solo se le superponen las secciones propias).
                if (notOurs(section)) continue;
                warnIfHomeless(logger, section);
                String file = fileFor(section);
                File f = new File(dir, file);
                YamlConfiguration disk = byFile.get(file);
                if (disk == null) {
                    disk = f.exists() ? YamlFiles.load(f) : new YamlConfiguration();
                    byFile.put(file, disk);
                }
                paths.put(file, f);
                overlay(disk, cfg, section);
            }
            for (var e : byFile.entrySet()) {
                YamlFiles.saveAtomic(e.getValue(), paths.get(e.getKey()));
            }
            return true;
        } catch (Exception ex) {
            logger.warning("Could not save split configuration: " + ex.getMessage());
            return false;
        }
    }

    /**
     * Guarda UNA ruta (p. ej. {@code Command_Blocker.Enabled}) en su fichero, sin tocar los
     * demas. {@link #save} vuelca toda la memoria y revertiria cualquier edicion a mano que el
     * dueño aun no haya recargado (en ese fichero y en todos); quien cambia un solo interruptor
     * (un menu, el panel web) debe usar esta.
     *
     * @return false si no se pudo escribir
     */
    public static boolean savePath(JavaPlugin plugin, FileConfiguration cfg, String path) {
        return savePath(plugin.getDataFolder(), cfg, path, plugin.getLogger());
    }

    /** {@link #savePath(JavaPlugin, FileConfiguration, String)} sin plugin, para probarlo. */
    static boolean savePath(File dir, FileConfiguration cfg, String path,
                            java.util.logging.Logger logger) {
        // Mismo cerrojo que save(): los dos leen y reescriben los mismos ficheros.
        synchronized (ConfigFiles.class) {
            int dot = path.indexOf('.');
            String section = dot < 0 ? path : path.substring(0, dot);
            if (notOurs(section)) return true;
            warnIfHomeless(logger, section);
            File f = new File(dir, fileFor(section));
            try {
                YamlConfiguration disk = f.exists() ? YamlFiles.load(f) : new YamlConfiguration();
                Object value = cfg.get(path);
                if (value instanceof ConfigurationSection mem) {
                    if (disk.getConfigurationSection(path) == null) disk.createSection(path);
                    for (String leaf : mem.getKeys(true)) {
                        Object leafValue = mem.get(leaf);
                        String full = path + "." + leaf;
                        if (leafValue instanceof ConfigurationSection) {
                            if (disk.getConfigurationSection(full) == null) disk.createSection(full);
                        } else {
                            disk.set(full, leafValue);
                        }
                    }
                } else {
                    disk.set(path, value);
                }
                YamlFiles.saveAtomic(disk, f);
                return true;
            } catch (Exception ex) {
                logger.warning("Could not save " + path + " to " + f.getName() + ": "
                        + ex.getMessage());
                return false;
            }
        }
    }

    /** Overlay a section's leaf values from memory onto the on-disk file (keeps its comments). */
    private static void overlay(YamlConfiguration disk, FileConfiguration cfg, String section) {
        Object value = cfg.get(section);
        if (value instanceof ConfigurationSection mem) {
            for (String leaf : mem.getKeys(true)) {
                Object leafValue = mem.get(leaf);
                String path = section + "." + leaf;
                if (leafValue instanceof ConfigurationSection) {
                    if (disk.getConfigurationSection(path) == null) disk.createSection(path);
                } else {
                    disk.set(path, leafValue);
                }
            }
        } else {
            disk.set(section, value);
        }
    }

    // ---- first-run split / migration ------------------------------------------------------

    public static void ensureSplit(JavaPlugin plugin) {
        File dir = plugin.getDataFolder();
        File main = new File(dir, "config.yml");
        // La limpieza del residuo ya NO va gateada por "falta algun fichero". Una seccion que
        // pertenece a un fichero de dominio y sigue escrita tambien en config.yml es una bomba
        // de relojeria: merge() lee las dos copias y cual gana lo decide el orden de los
        // ficheros, y el dia que una version estrene un fichero nuevo ese residuo se
        // interpretaba como "config monolitica" y disparaba el reparto entero. Mientras siga
        // ahi el peligro no desaparece solo, asi que se resuelve en cuanto se detecta.
        if (main.exists() && mainHasForeignSections(main)) {
            migrateFromMonolithic(plugin, main);
        } else {
            // Brand-new install (or already-split core): write the commented jar defaults.
            for (String file : LAYOUT.keySet()) {
                if (!new File(dir, file).exists()) plugin.saveResource(file, false);
            }
        }
        // Runs even when nothing was missing: a section can move between two files that both
        // already exist, and merge() reads every split file, so leaving the old copy behind
        // would let file order decide which one is live.
        for (Relocation relocation : RELOCATIONS) {
            relocate(plugin, relocation);
        }
    }

    /**
     * Moves sections that changed file, keeping the owner's values.
     *
     * <p>Reassigning a section in {@link #LAYOUT} is not enough on an existing install: the
     * jar default of the new file is written with factory values while the owner's customised
     * section is still sitting in the old file. Both are then read by {@link #merge}, and
     * whichever comes last silently wins — which is how someone's four hundred lines of
     * nametag configuration would quietly revert. So the values are carried across and the
     * old copy is removed, leaving exactly one home per section.
     */
    private static void relocate(JavaPlugin plugin, Relocation relocation) {
        File dir = plugin.getDataFolder();
        File source = new File(dir, relocation.from());
        if (!source.exists()) return;

        YamlConfiguration from;
        try {
            from = YamlFiles.load(source);
        } catch (Exception ex) {
            plugin.getLogger().severe("Refusing to relocate sections out of "
                    + relocation.from() + ": " + ex.getMessage()
                    + ". Run /cht doctor and repair it first.");
            return;
        }
        List<String> present = relocation.sections().stream()
                .filter(from::contains).toList();
        if (present.isEmpty()) return; // already relocated on an earlier startup

        try {
            Files.copy(source.toPath(),
                    new File(dir, relocation.from() + ".pre-move.bak").toPath(),
                    StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            // Without a verified backup, leaving the working file untouched beats risking it.
            plugin.getLogger().severe("Could not back up " + relocation.from()
                    + "; the move to " + relocation.to() + " was skipped: " + ex.getMessage());
            return;
        }

        File target = new File(dir, relocation.to());
        boolean targetExisted = target.exists();
        if (!targetExisted) plugin.saveResource(relocation.to(), false);
        // The target is about to be overlaid too. If a previous attempt wrote it and then
        // failed before clearing the source, the owner may already have edited THIS file, so
        // it needs its own recoverable copy — not just the source.
        if (targetExisted) {
            try {
                Files.copy(target.toPath(),
                        new File(dir, relocation.to() + ".pre-move.bak").toPath(),
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException ex) {
                plugin.getLogger().severe("Could not back up " + relocation.to()
                        + "; the move from " + relocation.from() + " was skipped: "
                        + ex.getMessage());
                return;
            }
        }
        try {
            YamlConfiguration to = YamlFiles.load(target);
            // Overlaid leaf by leaf onto the commented jar defaults, so the new file keeps
            // its documentation and the owner keeps every value they had set.
            for (String section : present) overlay(to, from, section);
            YamlFiles.saveAtomic(to, target);

            for (String section : present) {
                from.set(section, null);
                from.setComments(section, null);
                from.setInlineComments(section, null);
            }
            YamlFiles.saveAtomic(from, source);
            plugin.getLogger().info("Moved " + String.join(", ", present) + " from "
                    + relocation.from() + " to " + relocation.to()
                    + " (your values were carried over; backups: "
                    + relocation.from() + ".pre-move.bak"
                    + (targetExisted ? " and " + relocation.to() + ".pre-move.bak" : "")
                    + ").");
        } catch (Exception ex) {
            plugin.getLogger().severe("Could not finish moving sections to "
                    + relocation.to() + ": " + ex.getMessage()
                    + ". Restore " + relocation.from() + ".pre-move.bak if anything looks off.");
        }
    }

    /**
     * Reparte las secciones que aun vivan en config.yml a su fichero de dominio.
     *
     * <p>Solo config.yml se reescribe con el default comentado, y solo porque acaba de quedar
     * respaldado y sus valores se vuelven a poner encima acto seguido. Un fichero de dominio
     * que YA existe no se toca: antes se reescribian todos con {@code saveResource(file,
     * true)} y, como los valores que se volvian a poner encima salian unicamente del viejo
     * config.yml, la configuracion que el dueño tuviera en chat.yml, players.yml,
     * moderation.yml… se perdia entera y sin copia de seguridad de ninguno de ellos. Bastaba
     * con que una version estrenase un fichero nuevo (store.yml, nametag.yml, giveaway.yml,
     * rentals.yml, gifts.yml se fueron añadiendo uno a uno) teniendo residuo en config.yml.
     *
     * <p>Por eso el fichero de dominio que ya existe manda sobre su propia seccion: si esa
     * seccion aparece ademas en config.yml, la de config.yml es residuo viejo, no la copia
     * buena — y se descarta en vez de escribirse encima de la que esta viva.
     */
    private static void migrateFromMonolithic(JavaPlugin plugin, File main) {
        YamlConfiguration old;
        try {
            old = YamlFiles.load(main);
        } catch (Exception ex) {
            plugin.getLogger().severe("Refusing to split invalid config.yml: "
                    + ex.getMessage() + ". Run /cht doctor and repair it first.");
            return;
        }
        File dir = plugin.getDataFolder();
        // Se captura ANTES de crear ninguno: en cuanto se escriban los que faltan dejan de
        // distinguirse de los que el dueño ya tenia configurados.
        Set<String> authoritative;
        try {
            authoritative = sectionsPresentOnDisk(dir);
        } catch (Exception ex) {
            // Sin poder leer un fichero de dominio no se sabe que copia es la buena, y
            // elegir a ciegas es como se perdia configuracion. Se deja todo como esta.
            plugin.getLogger().severe("Split migration was skipped because a per-domain file"
                    + " could not be read: " + ex.getMessage()
                    + ". Run /cht doctor and repair it first.");
            return;
        }
        try {
            Files.copy(main.toPath(), new File(dir, "config.yml.pre-split.bak").toPath(),
                    StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            // Splitting overwrites config.yml. Without a verified backup, keeping the working
            // monolith for this run is safer than risking owner data.
            plugin.getLogger().severe("Could not back up config.yml; split migration was skipped: "
                    + ex.getMessage());
            return;
        }
        old.getKeys(false).forEach(section -> warnIfHomeless(plugin, section));
        List<String> dropped;
        try {
            dropped = split(dir, old, authoritative, name -> {
                try (InputStream in = plugin.getResource(name)) {
                    if (in == null) throw new IOException("the jar has no " + name);
                    return new String(in.readAllBytes(), StandardCharsets.UTF_8);
                }
            });
        } catch (Exception ex) {
            plugin.getLogger().severe("Could not split config.yml; it was left as it was and the"
                    + " split will be retried on the next start: " + ex.getMessage());
            return;
        }
        plugin.reloadConfig();
        if (dropped.isEmpty()) {
            plugin.getLogger().info("Split config.yml into per-domain files ("
                    + String.join(", ", LAYOUT.keySet()) + "). Your previous file was backed up"
                    + " as config.yml.pre-split.bak.");
        } else {
            plugin.getLogger().info("Removed a stale copy of " + String.join(", ", dropped)
                    + " from config.yml; the live values in "
                    + String.join(", ", filesOwning(dropped)) + " were left untouched."
                    + " Your previous file was backed up as config.yml.pre-split.bak.");
        }
        List<String> setAside = old.getKeys(false).stream().filter(MOVED_OUT::contains)
                .filter(section -> !MOVED_OUT_STAYING_IN_CONFIG.contains(section)).toList();
        if (!setAside.isEmpty()) {
            plugin.getLogger().info(String.join(", ", setAside) + " now belong to another plugin"
                    + " of the family; they were kept in " + MOVED_OUT_FILE + " (not in"
                    + " config.yml), where Ichiba, Matsuri and Mado import them from.");
        }
    }

    /** Texto de un recurso del jar. */
    interface Bundled {
        String text(String name) throws IOException;
    }

    /**
     * Escribe el reparto de un config.yml monolitico y devuelve las secciones descartadas por
     * vivir ya en su fichero de dominio.
     *
     * <p>Todo se compone en memoria y cada fichero se sustituye de una vez, ya con los valores
     * del dueño; config.yml el ultimo. Escribir primero los de fabrica y los valores despues
     * perdia la configuracion si algo fallaba en medio: al arrancar otra vez, esos ficheros de
     * fabrica mandaban sobre lo suyo. Asi un corte deja el monolito intacto, y lo que si llego
     * a escribirse ya es lo del dueño.
     */
    static List<String> split(File dir, YamlConfiguration old, Set<String> authoritative,
                              Bundled bundled)
            throws IOException, InvalidConfigurationException {
        YamlConfiguration core = new YamlConfiguration();
        core.loadFromString(bundled.text("config.yml"));
        Map<String, YamlConfiguration> targets = new LinkedHashMap<>();
        List<String> dropped = new ArrayList<>();
        List<String> setAside = new ArrayList<>();
        for (String section : old.getKeys(false)) {
            if (MOVED_OUT_STAYING_IN_CONFIG.contains(section) || RETIRED.contains(section)) {
                // Se queda donde estaba, con los valores del dueño (ver las constantes).
                overlay(core, old, section);
                continue;
            }
            if (MOVED_OUT.contains(section)) {
                // Ya no es de este plugin: no puede ir a config.yml (fileFor la mandaria ahi por
                // no tener fichero, y quedaria un residuo que nadie lee). Va aparte, a donde
                // Ichiba, Matsuri y Mado la buscan al importar.
                setAside.add(section);
                continue;
            }
            if (authoritative.contains(section)) {
                // El fichero de dominio ya tiene esta seccion viva; lo de config.yml es residuo.
                dropped.add(section);
                continue;
            }
            String file = fileFor(section);
            YamlConfiguration target = file.equals("config.yml") ? core : targets.get(file);
            if (target == null) {
                File existing = new File(dir, file);
                if (existing.exists()) {
                    target = YamlFiles.load(existing);
                } else {
                    target = new YamlConfiguration();
                    target.loadFromString(bundled.text(file));
                }
                targets.put(file, target);
            }
            overlay(target, old, section);
        }
        for (String file : LAYOUT.keySet()) {
            File path = new File(dir, file);
            YamlConfiguration target = targets.get(file);
            if (target != null) YamlFiles.saveAtomic(target, path);
            else if (!path.exists()) YamlFiles.writeAtomic(path, bundled.text(file));
        }
        // Antes que config.yml: si algo falla aqui, el monolito sigue intacto y nada se pierde.
        if (!setAside.isEmpty()) setAside(dir, old, setAside);
        YamlFiles.saveAtomic(core, new File(dir, "config.yml"));
        return dropped;
    }

    /**
     * Archivo donde quedan las secciones de {@link #MOVED_OUT} de un config.yml monolitico al
     * repartirlo. Este plugin no lo lee nunca; Ichiba, Matsuri y Mado importan de el la primera vez.
     */
    public static final String MOVED_OUT_FILE = "moved-out.yml";

    /**
     * Guarda en {@link #MOVED_OUT_FILE} lo que ya es de otro plugin. Si el archivo ya existe
     * (un reparto anterior), lo que tenga manda: solo se añaden las secciones que le falten.
     */
    private static void setAside(File dir, YamlConfiguration old, List<String> sections)
            throws IOException, InvalidConfigurationException {
        File file = new File(dir, MOVED_OUT_FILE);
        YamlConfiguration aside = file.exists() ? YamlFiles.load(file) : new YamlConfiguration();
        if (!file.exists()) {
            aside.options().setHeader(List.of(
                    "Settings that used to live in config.yml and now belong to another plugin",
                    "of the family (Balance_Top, gifts and rentals: Ichiba; chat games: Matsuri).",
                    "Chatalyst does NOT read this file. Those plugins copy what they need from",
                    "here the first time they start; after that it can be deleted."));
        }
        boolean changed = false;
        for (String section : sections) {
            if (aside.contains(section)) continue;
            Object value = old.get(section);
            if (value instanceof ConfigurationSection from) {
                copySection(from, aside.createSection(section));
            } else {
                aside.set(section, value);
            }
            changed = true;
        }
        if (changed || !file.exists()) YamlFiles.saveAtomic(aside, file);
    }

    /** Los ficheros de dominio que ya estan escritos en disco. */
    private static Set<String> existingSplitFiles(File dir) {
        Set<String> present = new LinkedHashSet<>();
        for (String file : LAYOUT.keySet()) {
            if (new File(dir, file).exists()) present.add(file);
        }
        return present;
    }

    /**
     * Secciones que de verdad ESTAN escritas en su fichero de dominio.
     *
     * <p>Que el fichero exista no basta. Una instalacion a medio repartir puede tener un
     * players.yml valido que todavia no trae {@code Mail}, con la unica copia personalizada
     * de {@code Mail} en config.yml: dar la seccion por "ya vive en players.yml" tiraba esa
     * copia y dejaba los valores de fabrica.
     */
    private static Set<String> sectionsPresentOnDisk(File dir) throws Exception {
        Set<String> present = new LinkedHashSet<>();
        for (var entry : LAYOUT.entrySet()) {
            File file = new File(dir, entry.getKey());
            if (!file.exists()) continue;
            YamlConfiguration yaml = YamlFiles.load(file);
            for (String section : entry.getValue()) {
                if (yaml.contains(section)) present.add(section);
            }
        }
        return present;
    }

    /**
     * Secciones cuyo fichero de dominio ya existe. Cota superior de
     * {@link #sectionsPresentOnDisk}: la migracion usa aquella, que mira dentro del fichero.
     */
    static Set<String> authoritativeSections(Set<String> splitFilesOnDisk) {
        Set<String> owned = new LinkedHashSet<>();
        for (var entry : LAYOUT.entrySet()) {
            if (splitFilesOnDisk.contains(entry.getKey())) owned.addAll(entry.getValue());
        }
        return owned;
    }

    /** Primer segmento de una ruta de configuracion: {@code "Chat.Format"} -&gt; {@code "Chat"}. */
    static String topSection(String path) {
        int dot = path.indexOf('.');
        return dot < 0 ? path : path.substring(0, dot);
    }

    /** Los ficheros a los que pertenecen esas secciones, sin repetir, para el log. */
    private static List<String> filesOwning(List<String> sections) {
        List<String> files = new ArrayList<>();
        for (String section : sections) {
            String file = fileFor(section);
            if (!files.contains(file)) files.add(file);
        }
        return files;
    }

    private static boolean mainHasForeignSections(File main) {
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(main);
        for (String key : cfg.getKeys(false)) {
            if (SECTION_FILE.containsKey(key)) return true; // a section that now lives elsewhere
        }
        return false;
    }
}
