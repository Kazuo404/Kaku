package dev.kaku.core.db;

import dev.kaku.core.Kaku;
import dev.kaku.core.lang.Lang;
import dev.kaku.core.util.MM;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.Plugin;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;
import java.util.logging.Level;

/**
 * {@code storage [status | import [--dry-run] [--changed]]}: el estado del almacenamiento comun
 * y la importacion YAML -> SQL. Es UNA sola implementacion para toda la familia: la usan
 * {@code /kaku storage} y {@code /chatalyst storage}, y comparten un unico candado (un import o
 * un estado a la vez en todo el servidor, porque los dos usan la misma conexion).
 *
 * <p>Contrato estable (los plugins programan contra el):
 * <ul>
 *   <li>{@link #run} y {@link #complete} reciben los argumentos DESDE la palabra
 *       {@code storage} incluida ({@code args[0]}), igual que {@code /kaku storage import}
 *       entrega {@code ["storage", "import"]}. Quien monta {@code /chatalyst storage ...} le
 *       pasa sus propios argumentos tal cual.</li>
 *   <li>Permiso: {@code kaku.admin} O {@code chatalyst.admin}. Quien no tiene ninguno recibe
 *       "no tienes permiso"; el que llama puede (y suele) filtrar antes por el suyo.</li>
 *   <li>Los textos son las claves {@code kaku.storage.*} del core, traducidas.</li>
 *   <li>Tras importar, avisa a TODA la familia ({@link StorageManager#notifyStoresReloaded()}),
 *       igual que tras una reconexion.</li>
 *   <li>Sin core o sin almacenamiento en marcha lo dice y no hace nada. Nunca lanza.</li>
 * </ul>
 *
 * @since API 2
 */
public final class StorageCommand {

    /** El permiso del core. */
    public static final String KAKU_ADMIN = "kaku.admin";
    /** El de Chatalyst: lo promete la web ({@code storage.md}, {@code upgrading.md}). */
    public static final String CHATALYST_ADMIN = "chatalyst.admin";

    /** UN solo candado para todos los que llaman: un import o un estado cada vez. */
    private static final AtomicBoolean RUNNING = new AtomicBoolean();

    private StorageCommand() {
    }

    /** Si {@code sender} puede usar el comando: {@code kaku.admin} o {@code chatalyst.admin}. */
    public static boolean allowed(CommandSender sender) {
        return sender.hasPermission(KAKU_ADMIN) || sender.hasPermission(CHATALYST_ADMIN);
    }

    /**
     * Ejecuta el comando con el almacenamiento del core en marcha.
     *
     * @param label la palabra con la que se escribio el comando padre ({@code kaku}, {@code cht})
     * @param args  {@code ["storage", accion, opciones...]}
     */
    public static void run(CommandSender sender, String label, String[] args) {
        Kaku core = Kaku.get();
        Plugin plugin = core == null ? null : core.corePlugin();
        StorageManager storage = core == null ? null : core.storage();
        run(sender, label, args, plugin, storage, () -> shownFolder(plugin, storage));
    }

    /** Lo mismo con todo a la vista (tests). */
    static void run(CommandSender sender, String label, String[] args, Plugin plugin,
                    StorageManager storage, Supplier<String> folder) {
        if (!allowed(sender)) {
            sender.sendMessage(Lang.get(sender, "common.no-permission"));
            return;
        }
        String action = args.length >= 2 ? args[1].toLowerCase(Locale.ROOT) : "status";
        boolean dryRun = false;
        boolean changed = false;
        for (int i = 2; i < args.length; i++) {
            switch (args[i].toLowerCase(Locale.ROOT)) {
                case "--dry-run" -> dryRun = true;
                case "--changed" -> changed = true;
                default -> action = "usage";
            }
        }
        if (!action.equals("status") && !action.equals("import")) {
            sender.sendMessage(Lang.get(sender, "kaku.storage.usage", "label", label));
            return;
        }
        if (storage == null || plugin == null) {
            sender.sendMessage(Lang.get(sender, "kaku.storage.not-running"));
            return;
        }
        sender.sendMessage(Lang.get(sender, "kaku.storage.summary",
                "backend", storage.backendName(),
                "scope", Lang.raw(sender, storage.usingDatabase()
                        ? storage.networkShared() ? "kaku.storage.scope-network"
                        : "kaku.storage.scope-server" : "kaku.storage.scope-files"),
                "folder", MM.escape(folder.get()), "server", MM.escape(storage.serverTag())));
        if (!storage.usingDatabase()) {
            if (action.equals("import")) {
                sender.sendMessage(Lang.get(sender, "kaku.storage.nothing-to-import"));
            }
            return;
        }
        if (!RUNNING.compareAndSet(false, true)) {
            sender.sendMessage(Lang.get(sender, "kaku.storage.busy"));
            return;
        }
        boolean importNow = action.equals("import");
        var options = new YamlSqlImporter.Options(dryRun, changed);
        if (importNow) sender.sendMessage(Lang.get(sender, dryRun
                ? "kaku.storage.simulating" : "kaku.storage.importing"));
        try {
            // Fuera del hilo principal: con MySQL remoto e inventarios grandes tarda segundos.
            plugin.getServer().getAsyncScheduler().runNow(plugin, task -> {
                try {
                    if (importNow) {
                        reportImport(sender, storage, storage.importYaml(options));
                    } else {
                        reportStatus(sender, storage.importStatus());
                    }
                } catch (Exception failure) {
                    plugin.getLogger().log(Level.SEVERE,
                            "storage " + (importNow ? "import" : "status") + " failed", failure);
                    sender.sendMessage(Lang.get(sender, "kaku.storage.task-failed"));
                } finally {
                    RUNNING.set(false);
                }
            });
        } catch (RuntimeException rejected) {
            RUNNING.set(false);
            sender.sendMessage(Lang.get(sender, "kaku.storage.task-failed"));
        }
    }

    /**
     * El TAB de {@code storage ...}: {@code args[0]} es {@code storage}, {@code args[1]} la
     * accion y los demas las opciones. Vacio sin permiso.
     */
    public static List<String> complete(CommandSender sender, String[] args) {
        if (!allowed(sender) || args.length < 2) return List.of();
        String typed = args[args.length - 1].toLowerCase(Locale.ROOT);
        List<String> options;
        if (args.length == 2) {
            options = List.of("status", "import");
        } else if (args[1].equalsIgnoreCase("import")) {
            options = List.of("--dry-run", "--changed");
        } else {
            options = List.of();
        }
        return options.stream().filter(option -> option.startsWith(typed)).toList();
    }

    private static String shownFolder(Plugin plugin, StorageManager storage) {
        if (storage == null) return "";
        String configured = plugin == null ? "" : plugin.getConfig()
                .getString(CoreStorageConfig.DATA_FOLDER, "");
        return configured == null || configured.isBlank()
                ? storage.dataDirectory().toString() : configured;
    }

    static void reportStatus(CommandSender sender, List<YamlSqlImporter.NamespaceStatus> rows) {
        if (rows.isEmpty()) {
            sender.sendMessage(Lang.get(sender, "kaku.storage.nothing-waiting"));
            return;
        }
        for (var row : rows) {
            String state = switch (row.state()) {
                case IMPORTED -> Lang.raw(sender, "kaku.storage.state-imported",
                        "date", MM.escape(String.valueOf(row.importedAt())));
                case CHANGED -> Lang.raw(sender, "kaku.storage.state-changed",
                        "date", MM.escape(String.valueOf(row.importedAt())));
                case PENDING -> Lang.raw(sender, "kaku.storage.state-pending");
                case EMPTY -> Lang.raw(sender, "kaku.storage.state-empty");
                case INVALID -> Lang.raw(sender, "kaku.storage.state-invalid",
                        "problem", MM.escape(String.valueOf(row.problem())));
            };
            sender.sendMessage(Lang.get(sender, "kaku.storage.status-line",
                    "namespace", MM.escape(row.yamlNamespace()),
                    "target", MM.escape(row.sqlNamespace()),
                    "yaml", row.yamlRows() < 0 ? "?" : row.yamlRows(),
                    "sql", row.sqlRows(), "state", state));
        }
    }

    static void reportImport(CommandSender sender, StorageManager current,
                             YamlSqlImporter.Report report) {
        for (var row : report.namespaces()) {
            String outcome = switch (row.outcome()) {
                case IMPORTED -> Lang.raw(sender, "kaku.storage.outcome-imported");
                case WOULD_IMPORT -> Lang.raw(sender, "kaku.storage.outcome-would-import");
                case ALREADY_IMPORTED -> Lang.raw(sender, "kaku.storage.outcome-already");
                case CHANGED_SKIPPED -> Lang.raw(sender, "kaku.storage.outcome-changed");
                case EMPTY -> Lang.raw(sender, "kaku.storage.outcome-empty");
                case IGNORED -> Lang.raw(sender, "kaku.storage.outcome-ignored");
                case FAILED -> Lang.raw(sender, "kaku.storage.outcome-failed",
                        "problem", MM.escape(String.valueOf(row.problem())));
            };
            sender.sendMessage(Lang.get(sender, "kaku.storage.result-line",
                    "namespace", MM.escape(row.yamlNamespace()),
                    "outcome", outcome, "new", row.inserted(), "equal", row.equal(),
                    "conflicts", row.conflicts()));
        }
        var done = report.dryRun() ? YamlSqlImporter.Outcome.WOULD_IMPORT
                : YamlSqlImporter.Outcome.IMPORTED;
        sender.sendMessage(Lang.get(sender, report.dryRun()
                        ? "kaku.storage.dry-run-result" : "kaku.storage.import-result",
                "done", report.count(done),
                "failed", report.count(YamlSqlImporter.Outcome.FAILED),
                "conflicts", report.conflicts()));
        if (!report.dryRun() && report.count(YamlSqlImporter.Outcome.IMPORTED) > 0) {
            // Los Store ya releyeron sus filas; las segundas caches de cada plugin, igual que
            // tras una reconexion.
            current.notifyStoresReloaded();
            sender.sendMessage(Lang.get(sender, "kaku.storage.restart-advice"));
        }
    }
}
