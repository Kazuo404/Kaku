package dev.kaku.core;

import dev.kaku.core.addon.AddonRegistry;
import dev.kaku.core.service.ConfigChecks;
import dev.kaku.core.service.Features;
import dev.kaku.core.service.Services;

import java.util.logging.Logger;

/**
 * Kaku (核, nucleo): el core. Es un plugin propio y gratuito ({@link KakuPlugin}) que se instala
 * una vez; Chatalyst, Mamori, Ichiba y los demas dependen de el.
 *
 * <p>No tiene ninguna funcion de juego. Guarda lo que las piezas comparten: el registro de
 * servicios por contrato ({@link Services}), lo que cada pieza tiene lista ({@link Features}),
 * las comprobaciones que cada una aporta al doctor ({@link ConfigChecks}) y las piezas
 * encendidas ({@link AddonRegistry}, y {@link #family()} para {@code /kaku}). Hay un solo Kaku por servidor, y por eso el panel puede
 * ver las sanciones o Discord reflejar los reportes: todos hablan con el mismo.
 */
public final class Kaku {

    /**
     * Version del contrato entre Kaku y quien corre encima. Cada plugin lleva dentro la cifra con
     * la que se compilo (el compilador copia la constante) y se la pasa a
     * {@link #incompatibility}: mejor una frase clara al encender que un error raro a mitad de
     * partida.
     *
     * <p><b>La regla para subirla</b> (cada plugin se vende por separado, asi que el dueño puede
     * tener un Ichiba de hace meses con el Kaku de hoy):
     * <ul>
     *   <li>Un cambio que solo AÑADE (un metodo, una clase, una sobrecarga) sube
     *       {@code API_VERSION} y deja {@link #MIN_SUPPORTED_API} como estaba: lo compilado para
     *       las versiones anteriores sigue funcionando, porque nada de lo que usa ha cambiado.</li>
     *   <li>Un cambio que ROMPE algo ya publicado (quitar o cambiar la firma de un metodo,
     *       cambiar lo que hace un contrato) sube {@code API_VERSION} y tambien
     *       {@code MIN_SUPPORTED_API} hasta la nueva cifra: lo compilado antes ya no puede
     *       funcionar y lo dice al arrancar.</li>
     * </ul>
     *
     * <p>Historia: 1 = el core inicial; 2 = {@link #storage()} y {@link #ranks()} (anadidos); 3 = los contratos
     * {@code TextVariables}, {@code NameVetting} y {@code NametagControl}, y en {@code DisplayNames}
     * {@code nick} y {@code disguised} (anadidos, para Kanban); 4 = los paquetes pasan de
     * {@code dev.chatalyst.*} a {@code dev.kaku.core.*} y llega {@code NamedTextStyles} (ROMPE:
     * todo lo compilado antes nombra clases que ya no existen); 5 = lo que necesita la mudanza de la
     * moderacion a Mamori: los contratos {@code Sanctions}, {@code AuditLog}, {@code ChatState},
     * {@code NetworkBus} y {@code StaffCommands}, {@code core.staff.StaffAccess},
     * {@code util.OfflineNameIndex} y {@link #service}, y despues {@code Menu.filtersRepeatedClicks},
     * {@code MenuListener.RepeatedClicks}, {@code util.BedrockPlayers} y
     * {@code spi.SupportDesk.inSession} (anadidos; la 5 aun no se habia publicado).
     */
    public static final int API_VERSION = 5;

    /**
     * La API mas antigua con la que este Kaku sigue siendo compatible: un plugin compilado para
     * {@code N} funciona si {@code MIN_SUPPORTED_API <= N <= API_VERSION}. Solo sube cuando un
     * cambio rompe algo (ver {@link #API_VERSION}).
     */
    public static final int MIN_SUPPORTED_API = 4;

    /**
     * Por que no encajan un plugin y este Kaku, o null si encajan.
     *
     * @param builtFor la {@link #API_VERSION} con la que se compilo el plugin
     */
    public static String incompatibility(int builtFor) {
        return incompatibility(builtFor, API_VERSION, MIN_SUPPORTED_API);
    }

    /** La misma regla con las cifras a la vista, para poder probar cada caso. */
    static String incompatibility(int builtFor, int installed, int minSupported) {
        if (builtFor > installed) {
            return "It needs a newer Kaku (API " + builtFor + ", installed " + installed
                    + "). Update Kaku.";
        }
        if (builtFor < minSupported) {
            return "It was built for an older Kaku (API " + builtFor + ", this Kaku supports "
                    + minSupported + " to " + installed + "). Update this plugin.";
        }
        return null;
    }

    private static volatile Kaku instance;

    private final Logger logger;
    private final Services services = new Services();
    private final Features features = new Features();
    private final AddonRegistry addons = new AddonRegistry();
    private final ConfigChecks configChecks = new ConfigChecks();
    private final dev.kaku.core.family.Family family =
            new dev.kaku.core.family.Family(addons, configChecks,
                    dev.kaku.core.family.Family.serverHost(() -> this.plugin));
    private final dev.kaku.core.chat.ChatPipeline chatPipeline;
    /** El plugin del core, dueno de lo que se registra en el servidor. Null en los tests. */
    private volatile org.bukkit.plugin.Plugin plugin;
    /** El almacenamiento de toda la familia. Null en los tests y si no llego a arrancar. */
    private volatile dev.kaku.core.db.StorageManager storage;
    /** El catalogo de rangos de la familia. Vacio y en memoria hasta que {@link KakuPlugin} lo abre. */
    private volatile dev.kaku.core.rank.RankCatalog ranks =
            dev.kaku.core.rank.RankCatalog.inMemory(null);
    /**
     * Quien abre {@code ranks.yml} la primera vez que alguien lo pide. Kaku solo enciende lo que
     * se usa: sin un plugin que lea los rangos (Hashi, Ichiba, Matsuri) el archivo ni se crea.
     */
    private volatile java.util.function.Supplier<dev.kaku.core.rank.RankCatalog> ranksOpener;
    private final java.util.concurrent.atomic.AtomicBoolean chatListening =
            new java.util.concurrent.atomic.AtomicBoolean();

    private Kaku(Logger logger) {
        this.logger = logger;
        this.chatPipeline = new dev.kaku.core.chat.ChatPipeline(logger);
    }

    /** Lo llama {@link KakuPlugin} al encenderse: a su nombre va lo que el core registra. */
    void attach(org.bukkit.plugin.Plugin corePlugin) {
        this.plugin = corePlugin;
    }

    /** Lo llama {@link KakuPlugin} al encenderse, con el almacenamiento ya iniciado. */
    void attachStorage(dev.kaku.core.db.StorageManager started) {
        this.storage = started;
    }

    /**
     * El almacenamiento de la familia: UNO por servidor, del core. Lo crea {@link KakuPlugin} al
     * encenderse (con la seccion {@code Database} de {@code plugins/Kaku/config.yml}) y lo cierra
     * al apagarse, despues de todos los plugins que dependen de el.
     *
     * <p>Un plugin lo usa tal cual ({@code store}, {@code perServerStore}, {@code nextId}) y NO
     * lo cierra: al apagarse solo suelta lo suyo con {@code unbindOwnedBy(su ClassLoader)} y
     * espera sus escrituras con {@code OffTick.awaitIdle}. Uno por servidor porque dos sobre los
     * mismos archivos se pisarian (YAML), se bloquearian (SQLite) o multiplicarian conexiones
     * (MySQL).
     *
     * @return el almacenamiento, o null si no arranco (en los tests, o sin core); un Kaku cuyo
     *         almacenamiento no arranca se apaga entero, asi que con el core en marcha no es null
     * @since API 2
     */
    public dev.kaku.core.db.StorageManager storage() {
        return storage;
    }

    /** Lo llama {@link KakuPlugin} al encenderse, con {@code ranks.yml} ya importado y leido. */
    void attachRanks(dev.kaku.core.rank.RankCatalog opened) {
        this.ranks = opened;
        this.ranksOpener = null;
    }

    /** Lo llama {@link KakuPlugin}: el catalogo se abre al primer {@link #ranks()}. */
    void attachRanksLazily(java.util.function.Supplier<dev.kaku.core.rank.RankCatalog> opener) {
        this.ranksOpener = opener;
    }

    /** El catalogo si ya se abrio; null si nadie lo ha pedido todavia. No lo abre. */
    dev.kaku.core.rank.RankCatalog openedRanks() {
        return ranksOpener == null ? ranks : null;
    }

    /**
     * El catalogo de rangos de la familia ({@code plugins/Kaku/ranks.yml}): por cada rango su
     * grupo de LuckPerms, su rol de Discord y su venta por Tebex. Es del core para que quien lo
     * lee (la sincronizacion con Discord, la tienda y Tebex, los premios de rango de los sorteos)
     * no dependa de quien lo usa de otra manera.
     *
     * @return nunca null; vacio mientras el core no lo ha abierto (y en los tests)
     * @since API 2
     */
    public dev.kaku.core.rank.RankCatalog ranks() {
        if (ranksOpener == null) return ranks;
        synchronized (this) {
            var opener = ranksOpener;
            if (opener != null) {
                dev.kaku.core.rank.RankCatalog opened = opener.get();
                if (opened != null) ranks = opened;
                ranksOpener = null;
            }
        }
        return ranks;
    }

    /** Arranca el core. Lo llama {@link KakuPlugin} al encenderse. */
    public static Kaku start(Logger logger) {
        Kaku started = new Kaku(logger);
        instance = started;
        return started;
    }

    /** Lo para. Lo llama {@link KakuPlugin} al apagarse, despues de todos los que dependen de el. */
    public static void stop() {
        instance = null;
    }

    /** El core en marcha, o null antes de que arranque (y en tests). */
    public static Kaku get() {
        return instance;
    }

    /**
     * Si la pieza que ofrece {@code feature} esta instalada y la tiene lista. False sin core,
     * para que quien pregunta desde un test o durante el apagado no tenga que mirar nulls.
     */
    public static boolean featureReady(String feature) {
        Kaku core = instance;
        return core != null && core.features.ready(feature);
    }

    /**
     * El proveedor de {@code contract}, o {@code fallback} sin core o si nadie lo ofrece ahora.
     * Es lo que hacia cada pieza a mano ({@code get() == null ? NONE : services().get(...)}); se
     * pide a cada uso porque el proveedor puede apagarse y volver.
     *
     * @since API 5
     */
    public static <T> T service(Class<T> contract, T fallback) {
        Kaku core = instance;
        return core == null ? fallback : core.services.get(contract, fallback);
    }

    public Logger logger() {
        return logger;
    }

    public Services services() {
        return services;
    }

    public Features features() {
        return features;
    }

    public AddonRegistry addons() {
        return addons;
    }

    /**
     * La recepcion de la familia ({@code /kaku}): cada pieza se apunta con {@code join} y Kaku
     * ensena su estado, su ayuda y su doctor, y la recarga.
     *
     * @since API 2
     */
    public dev.kaku.core.family.Family family() {
        return family;
    }

    /**
     * La tuberia de chat de la familia: el UNICO listener de {@code AsyncChatEvent}. Cada plugin
     * engancha en ella sus etapas ({@code ChatStages}) y las suelta al apagarse
     * ({@code unbindOwnedBy}).
     *
     * <p>Es del core para que un plugin pueda leer el chat sin que Chatalyst este instalado, y
     * para que las etapas de todos compartan un solo orden.
     *
     * <p>Se da de alta en el servidor la primera vez que alguien la pide, no al encender Kaku.
     * El orden entre los listeners de plugins distintos lo decide quien se registra antes, y
     * hasta ahora la tuberia se registraba cuando arrancaba Chatalyst: despues de los plugins
     * de los que el depende. Registrarla al encender el core la adelantaria a todos ellos.
     */
    public dev.kaku.core.chat.ChatPipeline chatPipeline() {
        org.bukkit.plugin.Plugin owner = plugin;
        if (owner != null && chatListening.compareAndSet(false, true)) {
            try {
                owner.getServer().getPluginManager().registerEvents(chatPipeline, owner);
            } catch (RuntimeException | LinkageError failure) {
                // Si no se pudo dar de alta, que no quede marcada como registrada: el chat de
                // toda la familia se quedaria sin su unico listener hasta reiniciar. El siguiente
                // que la pida lo reintenta.
                chatListening.set(false);
                throw failure;
            }
        }
        return chatPipeline;
    }

    /**
     * El plugin del core, o null antes de que arranque (y en tests). Lo usa el reenvio del arbol
     * de comandos para programarse a nombre de Kaku y no del plugin que lo pidio, que puede
     * estar apagandose.
     */
    public org.bukkit.plugin.Plugin corePlugin() {
        return plugin;
    }

    /** Las revisiones que cada pieza aporta a {@code /chatalyst doctor}. */
    public ConfigChecks configChecks() {
        return configChecks;
    }
}
