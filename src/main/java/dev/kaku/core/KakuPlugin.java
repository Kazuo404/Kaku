package dev.kaku.core;

import dev.kaku.core.command.PurchaseSafetyNet;
import dev.kaku.core.spi.StaffAlerts;
import dev.kaku.core.command.CommandCatalog;
import dev.kaku.core.command.DeclaredCommands;
import dev.kaku.core.family.Family;
import dev.kaku.core.rank.RankCatalog;
import dev.kaku.core.spi.FamilyPiece;
import dev.kaku.core.thread.OffTick;
import dev.kaku.core.thread.ServerThreadWatch;
import dev.kaku.core.db.CoreStorageConfig;
import dev.kaku.core.db.StorageManager;
import dev.kaku.core.db.StorageCommand;
import dev.kaku.core.gui.MenuHolder;
import dev.kaku.core.gui.MenuListener;
import dev.kaku.core.lang.Lang;
import dev.kaku.core.util.Banner;
import dev.kaku.core.util.FoliaTasks;
import dev.kaku.core.util.MM;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.event.server.ServerLoadEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

/**
 * El plugin de Kaku. Arranca y para el core; lo compartido vive en {@link Kaku}.
 *
 * <p>Los plugins de la familia declaran {@code softdepend: [Kaku]}, asi que Bukkit lo enciende
 * antes que ellos y lo apaga despues. Por eso es el dueño de lo que todos comparten y debe
 * seguir vivo hasta que el ultimo termine: el almacenamiento ({@link Kaku#storage()}) y el
 * ejecutor de escrituras en segundo plano ({@link OffTick}). Solo Kaku los cierra.
 */
public final class KakuPlugin extends JavaPlugin {

    private static final String RULE = "=".repeat(62);
    private static final String ADMIN = "kaku.admin";
    /** Ver la ayuda de la familia sin ser admin. Por defecto solo op: no se ensena a jugadores. */
    private static final String HELP = "kaku.help";

    private StorageManager storage;
    private DeclaredCommands commands;
    private PurchaseSafetyNet safetyNet;
    private boolean textsRegistered;
    private RankCatalog ranks;

    @Override
    public void onEnable() {
        // Kaku solo enciende lo que alguien usa. Sin ningun plugin que lo necesite se queda en
        // reposo: ni almacenamiento, ni base de datos, ni archivos; solo /kaku y el aviso.
        boolean needed = !familyPlugins().isEmpty();
        // Lo primero, antes de que nadie pueda ver el core: donde viven los datos. Si no se sabe
        // con certeza, Kaku no arranca, y los plugins lo cuentan con CoreGate ("Kaku is
        // installed but did not start") sin haber escrito nada.
        if (needed) {
            StorageManager started = startStorage();
            if (started == null) {
                getServer().getPluginManager().disablePlugin(this);
                return;
            }
            storage = started;
        }

        Kaku kaku = Kaku.start(getLogger());
        kaku.attach(this);
        if (storage != null) kaku.attachStorage(storage);
        // El catalogo de rangos de la familia: se abre (y se crea ranks.yml) la primera vez que
        // un plugin lo pide. No impide arrancar: si no se puede leer queda dicho en consola y se
        // reintenta con /kaku reload.
        kaku.attachRanksLazily(() -> {
            RankCatalog opened = RankCatalog.open(getDataFolder(),
                    new File(getDataFolder().getAbsoluteFile().getParentFile(), "Chatalyst"),
                    this::factoryRanks, getLogger());
            ranks = opened;
            return opened;
        });
        getServer().getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void onPluginDisable(PluginDisableEvent event) {
                if (event.getPlugin() == KakuPlugin.this) return;
                // Un plugin que se apaga no deja avisos suyos colgando del catalogo, ni su
                // pieza en la recepcion de la familia.
                if (ranks != null) ranks.releaseOwnedBy(event.getPlugin());
                kaku.family().leave(event.getPlugin());
            }

            /** Con el servidor ya cargado: la familia en una linea y lo que se quedo otro plugin. */
            @EventHandler(priority = EventPriority.MONITOR)
            public void onServerLoad(ServerLoadEvent event) {
                try {
                    kaku.family().logStartup(getLogger());
                } catch (RuntimeException | LinkageError broken) {
                    getLogger().warning("Could not summarise the family: " + broken);
                }
            }
        }, this);
        kaku.family().attachCore(new CorePiece());
        // Los textos base: lo que usa el propio codigo del core (botones de los menus,
        // "no tienes permiso"...). Se consultan los ultimos, cuando ningun plugin trae la clave.
        Lang.registerBase(this);
        textsRegistered = true;
        // UN solo guardian de clics para los menus de toda la familia, y es de Kaku: asi un
        // plugin que se apaga no deja a los demas sin el, y ninguno lo registra dos veces.
        // Cada plugin cierra sus propios menus al apagarse (su codigo deja de existir).
        getServer().getPluginManager().registerEvents(new MenuListener(), this);
        // /kaku sale de commands.yml, como el resto de la familia: registrado desde plugin.yml
        // quedaria vivo aunque Kaku no arrancara.
        commands = new DeclaredCommands(this, CommandCatalog.load(this), null);
        commands.registerAll();
        commands.bind("kaku", this);
        getServer().getPluginManager().registerEvents(commands, this);
        // La ultima red de las compras: si Ichiba esta instalado y no arranco, guarda en la cola
        // lo que Tebex le mande en vez de perderlo. Se arma al terminar de cargar el servidor.
        safetyNet = new PurchaseSafetyNet(this, kaku.family(), kaku::storage,
                () -> kaku.services().get(StaffAlerts.class, StaffAlerts.NONE),
                name -> {
                    Plugin other = getServer().getPluginManager().getPlugin(name);
                    return other != null && other.isEnabled();
                },
                task -> getServer().getGlobalRegionScheduler().runDelayed(this,
                        scheduled -> task.run(), 1L));
        getServer().getPluginManager().registerEvents(safetyNet, this);
        if (storage != null) warnIgnoredChatalystCopy(null);
        printBanner();
        warnOlderFamilyJars();
    }

    /** Un plugin de la familia de una descarga anterior no arranca con este Kaku: se dice cual. */
    private void warnOlderFamilyJars() {
        Map<String, String> mains = new java.util.LinkedHashMap<>();
        for (String name : familyPlugins()) {
            Plugin plugin = getServer().getPluginManager().getPlugin(name);
            if (plugin != null) mains.put(name, plugin.getClass().getName());
        }
        for (String line : OlderFamilyJars.warning(mains)) getLogger().severe(line);
    }

    /** Los plugins instalados que declaran Kaku (depend o softdepend): los que lo van a usar. */
    private List<String> familyPlugins() {
        List<String> waiting = new ArrayList<>();
        for (Plugin plugin : getServer().getPluginManager().getPlugins()) {
            if (plugin == this) continue;
            var meta = plugin.getPluginMeta();
            // La familia lo declara como softdepend (para poder avisar ella misma si falta);
            // un plugin ajeno podria declararlo como depend. Cuentan los dos.
            if (meta.getPluginDependencies().contains(getName())
                    || meta.getPluginSoftDependencies().contains(getName())) {
                waiting.add(plugin.getName());
            }
        }
        return waiting;
    }

    /**
     * Config, carpeta de datos, ejecutor de fondo y almacenamiento, en ese orden.
     *
     * @return el almacenamiento ya iniciado, o null si no se puede arrancar (ya dicho en consola)
     */
    private StorageManager startStorage() {
        // Antes que nada (antes de importar o crear archivos): un Chatalyst de antes de Kaku
        // tiene su propio almacenamiento en la misma carpeta y no sabe nada de este.
        Plugin installedChatalyst = getServer().getPluginManager().getPlugin("Chatalyst");
        if (installedChatalyst != null) {
            var meta = installedChatalyst.getPluginMeta();
            List<String> older = CoreStorageConfig.olderChatalystProblem(meta.getVersion(),
                    meta.getPluginDependencies(), meta.getPluginSoftDependencies(), getName());
            if (older != null) {
                refuse(older);
                return null;
            }
        }
        File mine = getDataFolder();
        File chatalyst = new File(mine.getAbsoluteFile().getParentFile(), "Chatalyst");
        Path dataDir;
        try {
            dataDir = CoreStorageConfig.prepare(mine, chatalyst, this::factoryConfig, getLogger());
        } catch (CoreStorageConfig.Refused refused) {
            refuse(refused.lines());
            return null;
        }
        reloadConfig();
        warnInvalidType();

        // Vuelve a aceptar escrituras en segundo plano (tras un /reload venia de drain()).
        OffTick.open(getLogger());
        // Desde aqui se avisa si el almacenamiento tiene parado un hilo de tick.
        ServerThreadWatch.install(getLogger());
        StorageManager candidate = new StorageManager(this, dataDir);
        try {
            candidate.init();
            return candidate;
        } catch (RuntimeException | LinkageError failure) {
            // Lo que llegara a abrir (una conexion antes de fallar la migracion) se cierra.
            try {
                candidate.shutdown();
            } catch (RuntimeException | LinkageError ignored) {
                // Ya se va a decir por que no arranca; un segundo fallo no aporta nada.
            }
            String backend = getConfig().getBoolean("Database.Enabled", false)
                    ? String.valueOf(getConfig().getString("Database.Type", "SQLITE"))
                            .toUpperCase(Locale.ROOT)
                    : "YAML";
            refuse(List.of("Kaku could not open its storage (" + backend + ", data folder "
                            + dataDir + "): " + redacted(failure) + ".",
                    "Nothing was written. Every plugin of the family needs this storage, so"
                            + " none of them will start either.",
                    "Fix it (is the database up? are Host, Port, User and Password right?) in"
                            + " plugins/" + mine.getName() + "/config.yml and restart."));
            return null;
        }
    }

    private String factoryConfig() throws IOException {
        try (InputStream in = getResource(CoreStorageConfig.CONFIG)) {
            if (in == null) throw new IOException("the jar has no config.yml");
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private String factoryRanks() throws IOException {
        try (InputStream in = getResource(RankCatalog.FILE)) {
            if (in == null) throw new IOException("the jar has no ranks.yml");
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private void refuse(List<String> lines) {
        getLogger().severe(RULE);
        getLogger().severe(" Kaku did NOT start.");
        for (String line : lines) getLogger().severe(" " + line);
        getLogger().severe(RULE);
    }

    private void warnInvalidType() {
        String type = getConfig().getString("Database.Type", "SQLITE");
        if (type != null && !type.equalsIgnoreCase("SQLITE") && !type.equalsIgnoreCase("MYSQL")) {
            getLogger().warning("config.yml: Database.Type '" + type + "' is not valid (use"
                    + " SQLITE or MYSQL). Falling back to SQLITE.");
        }
    }

    /** El motivo de un fallo, en una linea y sin la contraseña configurada. */
    private String redacted(Throwable failure) {
        Throwable shown = failure;
        while (shown.getCause() != null && shown.getCause() != shown) shown = shown.getCause();
        String message = shown.getMessage();
        if (message == null || message.isBlank()) message = shown.getClass().getSimpleName();
        String password = getConfig().getString("Database.Password", "");
        if (password != null && !password.isEmpty()) message = message.replace(password, "<redacted>");
        message = message.replace('\n', ' ').replace('\r', ' ');
        return message.length() <= 240 ? message : message.substring(0, 240) + "...";
    }

    /**
     * Quien edite por costumbre la seccion Database de plugins/Chatalyst/config.yml no veria
     * ningun efecto: se dice en consola (y a quien lanzo el reload, si lo hubo).
     */
    private void warnIgnoredChatalystCopy(CommandSender sender) {
        File chatalyst = new File(getDataFolder().getAbsoluteFile().getParentFile(), "Chatalyst");
        List<String> ignored = CoreStorageConfig.ignoredChatalystKeys(chatalyst,
                getConfig().getConfigurationSection("Database"));
        if (ignored.isEmpty()) return;
        String line = "plugins/Chatalyst/config.yml has " + String.join(", ", ignored)
                + " with a different value, but the storage settings now live in plugins/"
                + getDataFolder().getName() + "/config.yml: that copy is ignored. Make the change"
                + " here (and /kaku reload), or delete the Database section from Chatalyst's file.";
        getLogger().warning(line);
        if (sender != null) sender.sendMessage(line);
    }

    /**
     * Kaku se enciende antes que quien depende de el, asi que aqui todavia no corre ninguna
     * pieza: el banner dice que plugins instalados lo van a usar. Cuantas corren de verdad lo
     * responde {@code /kaku} con el servidor ya arrancado.
     */
    private void printBanner() {
        List<String> waiting = familyPlugins();
        Banner banner = Banner.of("Kaku", getPluginMeta().getVersion())
                .accent(Banner.ACCENT_KAKU)
                .logo(dev.kaku.core.util.ConsoleLogo.of(this), "white")
                .subtitle("The free core every plugin of the family runs on")
                .row("API", Kaku.API_VERSION + " <dark_gray>· <gray>plugins built for "
                        + Kaku.MIN_SUPPORTED_API + "-" + Kaku.API_VERSION + " run on it")
                .row("Storage", storage == null
                        ? "<gray>not opened <dark_gray>· <gray>no plugin needs it" : storageSummary());
        if (waiting.isEmpty()) {
            banner.row("Plugins", "<gray>none installed yet <dark_gray>· <gray>Kaku stays idle"
                    + " until a plugin of the family is installed (then restart)");
        } else {
            banner.row("Plugins", waiting.size() + " <gray>starting on this core")
                    .wrapped("", waiting, "white");
        }
        banner.footer("Core ready. <dark_gray>Run /kaku to list the pieces that are running.")
                .print(getComponentLogger());
    }

    private String storageSummary() {
        return storage.backendName() + " <dark_gray>· <gray>" + shownDataFolder()
                + " <dark_gray>· <gray>server <white>" + storage.serverTag();
    }

    private String shownDataFolder() {
        String configured = getConfig().getString(CoreStorageConfig.DATA_FOLDER, "");
        return configured == null || configured.isBlank()
                ? storage.dataDirectory().toString() : configured;
    }

    @Override
    public void onDisable() {
        // Kaku se apaga el ultimo: los plugins que lo usan ya soltaron lo suyo. Fuera /kaku.
        closeOpenMenus();
        if (safetyNet != null) {
            try {
                safetyNet.withdrawAll();
            } catch (RuntimeException failure) {
                getLogger().warning("Could not remove the purchase safety net: " + failure.getMessage());
            }
            safetyNet = null;
        }
        if (commands != null) {
            try {
                commands.unregisterAll();
            } catch (RuntimeException failure) {
                getLogger().warning("Could not unregister /kaku: " + failure.getMessage());
            }
            commands = null;
        }
        if (textsRegistered) {
            Lang.unregister(this);
            textsRegistered = false;
        }
        // Lo retenido a un jugador muerto o ausente vive en memoria: que quede en la consola.
        try {
            dev.kaku.core.util.InventoryUtil.shutdown();
        } catch (RuntimeException | LinkageError failure) {
            getLogger().warning("Could not report held item deliveries: " + failure.getMessage());
        }
        if (storage != null) {
            // Solo Kaku drena: desde aqui lo nuevo se ejecuta en el acto, y lo aceptado termina
            // antes de cerrar el almacen. Un plugin que se apaga solo espera (awaitIdle) y el
            // ejecutor sigue abierto para los demas.
            if (!OffTick.drain(10_000L)) {
                getLogger().warning(OffTick.pending()
                        + " background write(s) did not finish within 10 s of shutdown.");
            }
            try {
                storage.shutdown();
            } catch (RuntimeException failure) {
                getLogger().severe("Could not close the storage cleanly: " + failure.getMessage());
            }
            storage = null;
        }
        Kaku.stop();
    }

    /**
     * Cierra los menus de Kaku que algun jugador tenga abiertos. {@code ShulkerViewMenu} ensena
     * copias de objetos reales: tras un /reload el clic ya no tiene quien lo atienda y no deben
     * poder sacarse. Solo los de este plugin (por el cargador de la clase del menu); los demas
     * los cierra cada dueno al apagarse.
     *
     * <p>En Folia no se hace: el apagado detiene los ticks regionales ANTES de onDisable y tocar
     * jugadores de varias regiones desde aqui seria ilegal; alli la desconexion los cierra.
     */
    private void closeOpenMenus() {
        if (FoliaTasks.isFolia()) return;
        ClassLoader ours = getClass().getClassLoader();
        int closed = 0;
        for (Player player : getServer().getOnlinePlayers()) {
            try {
                Inventory top = player.getOpenInventory().getTopInventory();
                if (top.getHolder(false) instanceof MenuHolder holder
                        && holder.getMenu().getClass().getClassLoader() == ours) {
                    player.closeInventory();
                    closed++;
                }
            } catch (RuntimeException | LinkageError ignored) {
                // Un jugador que se va justo ahora no puede impedir el resto del apagado.
            }
        }
        if (closed > 0) getLogger().info("Closed " + closed + " open menu(s) before shutting down.");
    }

    // ---- /kaku ----------------------------------------------------------------------------

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        boolean admin = sender.hasPermission(ADMIN);
        boolean help = admin || sender.hasPermission(HELP);
        if (!help) {
            sender.sendMessage(Lang.get(sender, "common.no-permission"));
            return true;
        }
        String action = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
        // Quien solo tiene kaku.help ve la ayuda; todo lo demas es de kaku.admin.
        if (!admin && !action.equals("help")) {
            if (args.length == 0) {
                helpCommand(sender, label, new String[]{"help"});
            } else {
                sender.sendMessage(Lang.get(sender, "common.no-permission"));
            }
            return true;
        }
        Kaku kaku = Kaku.get();
        switch (action) {
            case "", "status" -> statusCommand(sender, kaku);
            case "doctor" -> doctorCommand(sender, label, kaku, args);
            case "help" -> helpCommand(sender, label, args);
            case "reload" -> reloadCommand(sender, label, kaku, args);
            // Una sola implementacion (y un solo candado) para toda la familia.
            case "storage" -> StorageCommand.run(sender, label, args);
            default -> sender.sendMessage(Lang.get(sender, "kaku.usage", "label", label));
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label,
                                      String[] args) {
        boolean admin = sender.hasPermission(ADMIN);
        if (!admin && !sender.hasPermission(HELP)) return List.of();
        String typed = args.length == 0 ? "" : args[args.length - 1].toLowerCase(Locale.ROOT);
        String first = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
        Stream<String> options;
        if (args.length <= 1) {
            options = admin ? Stream.of("status", "doctor", "help", "reload", "storage")
                    : Stream.of("help");
        } else if (!admin && !first.equals("help")) {
            options = Stream.empty();
        } else if (first.equals("storage")) {
            options = StorageCommand.complete(sender, args).stream();
        } else if (args.length == 2 && (first.equals("doctor") || first.equals("help")
                || first.equals("reload"))) {
            Kaku kaku = Kaku.get();
            List<String> ids = new ArrayList<>();
            ids.add(Family.CORE_ID);
            if (kaku != null) {
                for (var piece : kaku.family().pieces()) ids.add(piece.id());
            }
            if (first.equals("reload")) ids.add(Family.ALL);
            options = ids.stream();
        } else {
            options = Stream.empty();
        }
        return options.filter(option -> option.startsWith(typed)).toList();
    }

    /** {@code /kaku} y {@code /kaku status}: una linea por pieza con version y estado. */
    private void statusCommand(CommandSender sender, Kaku kaku) {
        int pieces = kaku == null ? 0 : kaku.family().pieces(sender).size();
        sender.sendMessage(Lang.get(sender, "kaku.status.header",
                "version", getPluginMeta().getVersion(), "api", Kaku.API_VERSION,
                "count", pieces));
        if (kaku != null) kaku.family().sendStatus(sender);
        if (storage != null) {
            sender.sendMessage(Lang.get(sender, "kaku.status.storage", "backend",
                    storage.backendName(), "folder", MM.escape(shownDataFolder()),
                    "server", MM.escape(storage.serverTag())));
        }
    }

    private void doctorCommand(CommandSender sender, String label, Kaku kaku, String[] args) {
        if (kaku == null) return;
        String piece = args.length >= 2 ? args[1] : null;
        if (piece != null && !knownPiece(kaku, piece)) {
            unknownPiece(sender, kaku, piece);
            return;
        }
        kaku.family().sendDoctor(sender, piece);
    }

    /** {@code /kaku help [pieza] [pagina]}: la pagina puede ir sola, sin pieza. */
    private void helpCommand(CommandSender sender, String label, String[] args) {
        Kaku kaku = Kaku.get();
        if (kaku == null) return;
        String piece = null;
        int page = 1;
        for (int i = 1; i < args.length && i <= 2; i++) {
            Integer number = parsePage(args[i]);
            if (number != null) {
                page = number;
            } else if (i == 1) {
                piece = args[i];
            } else {
                sender.sendMessage(Lang.get(sender, "kaku.usage", "label", label));
                return;
            }
        }
        if (piece != null && !knownPiece(kaku, piece)) {
            unknownPiece(sender, kaku, piece);
            return;
        }
        kaku.family().sendHelp(sender, piece, page,
                "/" + label + " help" + (piece == null ? "" : " " + piece.toLowerCase(Locale.ROOT)));
    }

    private static Integer parsePage(String text) {
        try {
            return Math.max(1, Integer.parseInt(text));
        } catch (NumberFormatException notANumber) {
            return null;
        }
    }

    private static boolean knownPiece(Kaku kaku, String id) {
        if (id.equalsIgnoreCase(Family.CORE_ID)) return true;
        for (var piece : kaku.family().pieces()) {
            if (piece.id().equalsIgnoreCase(id)) return true;
        }
        return false;
    }

    private static void unknownPiece(CommandSender sender, Kaku kaku, String id) {
        List<String> ids = new ArrayList<>(List.of(Family.CORE_ID));
        for (var piece : kaku.family().pieces()) ids.add(piece.id());
        sender.sendMessage(Lang.get(sender, "kaku.unknown-piece", "piece", MM.escape(id),
                "pieces", String.join(", ", ids)));
    }

    /**
     * {@code /kaku reload} recarga solo el core, como siempre. {@code /kaku reload all} y
     * {@code /kaku reload <pieza>} recargan por la recepcion de la familia, de una en una.
     */
    private void reloadCommand(CommandSender sender, String label, Kaku kaku, String[] args) {
        if (args.length < 2) {
            reload(sender);
            return;
        }
        if (kaku == null) return;
        String target = args[1].toLowerCase(Locale.ROOT);
        if (!target.equals(Family.ALL) && !knownPiece(kaku, target)) {
            unknownPiece(sender, kaku, target);
            return;
        }
        kaku.family().reload(sender, target).whenComplete((results, failure) -> {
            if (failure != null) {
                getLogger().warning("/kaku reload " + target + " failed: " + failure);
                sender.sendMessage(Lang.get(sender, "kaku.reload.failed-all"));
                return;
            }
            for (Family.Reloaded result : results) {
                sender.sendMessage(Lang.get(sender, "kaku.reload." + result.outcome().name()
                                .toLowerCase(Locale.ROOT).replace('_', '-'),
                        "name", MM.escape(result.name()), "ms", result.millis(),
                        "detail", MM.escape(result.detail())));
            }
        });
    }

    /** El core de la familia como una pieza mas: su ayuda, su doctor y su recarga. */
    private final class CorePiece implements FamilyPiece {
        @Override
        public String id() {
            return Family.CORE_ID;
        }

        @Override
        public Plugin plugin() {
            return KakuPlugin.this;
        }

        @Override
        public boolean reloadable() {
            return true;
        }

        @Override
        public void reload(CommandSender requester) {
            KakuPlugin.this.reload(requester);
        }

        @Override
        public List<String> diagnose() {
            List<String> problems = new ArrayList<>();
            String config = CoreStorageConfig.problemWith(
                    new File(getDataFolder(), CoreStorageConfig.CONFIG));
            if (config != null) problems.add(config + ".");
            if (ranks != null && ranks.problem() != null) problems.add("Ranks: " + ranks.problem());
            return problems;
        }

        @Override
        public List<HelpLine> help() {
            return List.of(
                    new HelpLine("kaku", "status", ADMIN, "kaku.help-status",
                            "see the pieces of the family, their version and state"),
                    new HelpLine("kaku", "doctor [piece]", ADMIN, "kaku.help-doctor",
                            "diagnose Kaku and every piece"),
                    new HelpLine("kaku", "help [piece]", ADMIN + ";" + HELP, "kaku.help-help",
                            "the commands of the whole family"),
                    new HelpLine("kaku", "reload [all | piece]", ADMIN, "kaku.help-reload",
                            "reload Kaku, one piece or the whole family"),
                    new HelpLine("kaku", "storage [status | import]", ADMIN, "kaku.help-storage",
                            "the shared storage and the YAML import"));
        }

        @Override
        public boolean ownHelpOnly() {
            return true;
        }
    }

    /**
     * Relee plugins/Kaku/config.yml y aplica en caliente lo que se puede (la conexion MySQL y el
     * sondeo); lo que cambia donde viven los datos se queda para el reinicio. Si la conexion
     * cambio, cada plugin refresca sus segundas caches por su reconnect listener.
     */
    private void reload(CommandSender sender) {
        reloadStorageConfig(sender);
        reloadRanks(sender);
    }

    /** Relee plugins/Kaku/ranks.yml; los plugins que lo leen se enteran por su aviso de recarga. */
    private void reloadRanks(CommandSender sender) {
        if (ranks == null) return;
        if (ranks.reload()) {
            sender.sendMessage(Lang.get(sender, "kaku.core.ranks-reloaded", "file",
                    RankCatalog.FILE, "count", ranks.ids().size()));
        } else {
            sender.sendMessage(Lang.get(sender, "kaku.core.ranks-problem",
                    "problem", MM.escape(String.valueOf(ranks.problem()))));
        }
    }

    private void reloadStorageConfig(CommandSender sender) {
        File config = new File(getDataFolder(), CoreStorageConfig.CONFIG);
        String problem = CoreStorageConfig.problemWith(config);
        if (problem != null) {
            // Bukkit leeria un archivo roto como vacio: Database.Enabled false, otra realidad.
            sender.sendMessage(Lang.get(sender, "kaku.core.config-broken",
                    "problem", MM.escape(problem)));
            return;
        }
        reloadConfig();
        warnInvalidType();
        if (storage == null) {
            sender.sendMessage(Lang.get(sender, "kaku.core.config-reloaded"));
            return;
        }
        List<String> restart = new ArrayList<>();
        Path requested = CoreStorageConfig.configuredDataFolder(getDataFolder(),
                getConfig().getString(CoreStorageConfig.DATA_FOLDER, ""));
        if (requested != null && !requested.equals(
                storage.dataDirectory().toAbsolutePath().normalize())) {
            restart.add(CoreStorageConfig.DATA_FOLDER);
        }
        StorageManager.ReloadResult result = storage.reloadConfiguredConnection();
        restart.addAll(result.restartReasons());
        sender.sendMessage(Lang.get(sender, "kaku.core.config-reloaded"));
        switch (result.status()) {
            case RELOADED -> sender.sendMessage(Lang.get(sender, result.connectionChanged()
                    ? "kaku.core.storage-reconnected" : "kaku.core.storage-polling"));
            case FAILED -> sender.sendMessage(Lang.get(sender, "kaku.core.storage-failed"));
            case UNCHANGED, RESTART_REQUIRED -> {
                // El de reinicio va abajo, junto al de Data_Folder.
            }
        }
        if (!restart.isEmpty()) {
            sender.sendMessage(Lang.get(sender, "kaku.core.storage-restart",
                    "keys", MM.escape(String.join(", ", restart))));
        }
        warnIgnoredChatalystCopy(sender);
    }

}
