package dev.kaku.core.family;

import dev.kaku.core.command.RuntimeCommandRegistrar;
import dev.kaku.core.config.CommandConflictReport;
import dev.kaku.core.addon.AddonRegistry;
import dev.kaku.core.command.CommandSpec;
import dev.kaku.core.command.DeclaredCommands;
import dev.kaku.core.service.ConfigChecks;
import dev.kaku.core.spi.FamilyPiece;
import dev.kaku.core.lang.Lang;
import dev.kaku.core.util.MM;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginIdentifiableCommand;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;
import java.util.logging.Logger;

/**
 * La recepcion de la familia: quien esta instalado, como esta, que comandos trae, que problemas
 * tiene y como se recarga. Es lo que hay detras de {@code /kaku}.
 *
 * <p>Ninguna pieza depende de otra: cada una se apunta aqui con {@link #join} (el contrato es
 * {@link FamilyPiece}, de Kaku) y Kaku le pregunta lo que necesita. Cada gancho de una pieza
 * corre aislado: si lanza una excepcion o un {@link LinkageError} (la pieza se descargo), el
 * fallo se guarda como TEXTO (nunca el {@code Throwable}, que retendria el cargador de clases),
 * la pieza queda {@link State#FAULTY} y las demas no se enteran.
 *
 * <p>{@link #pieces}, {@link #help} y {@link #doctor} solo leen memoria (Folia: nada de E/S ni de
 * entidades de otra region). La recarga va al hilo global y es de una en una.
 *
 * @since API 2
 */
public final class Family {

    /** El id con el que el propio core cuenta en {@code /kaku help|doctor|reload}. */
    public static final String CORE_ID = "kaku";
    /** Toda la familia, en {@code /kaku reload all}. */
    public static final String ALL = "all";
    /** Su recarga puede parar el servidor web que atiende la peticion: va la ultima. */
    private static final String LAST_ID = "mado";
    private static final int HELP_PAGE_SIZE = 8;

    public enum State { RUNNING, FAULTY, LEGACY, NOT_STARTED }

    /**
     * @param status lineas de {@code status()} de la pieza (MiniMessage, traducidas)
     * @param faults un texto por gancho que fallo: {@code "help: IllegalStateException: ..."}
     */
    public record PieceView(String id, String name, String version, State state,
                            List<String> status, List<String> faults) {
    }

    public record HelpRow(String piece, String command, String description, String permission) {
    }

    /**
     * @param problems    frases en ingles
     * @param couldNotRun por que la revision de esta pieza no pudo hacerse (entera o en parte),
     *                    o null
     */
    public record Section(String id, String name, List<String> problems, String couldNotRun) {
    }

    public record Reloaded(String id, String name, Outcome outcome, long millis, String detail) {
        public enum Outcome { RELOADED, FAILED, NOT_RELOADABLE, NOT_RUNNING, BUSY }
    }

    /** Lo que Family necesita del servidor; en los tests se sustituye. */
    public interface Host {
        /** El plugin del core, o null si aun no arranco. */
        Plugin core();

        /** Todos los plugins instalados. */
        List<Plugin> plugins();

        /** Ejecuta en el hilo global (Folia) o en el principal. */
        void runGlobal(Runnable task);

        /** La consola, o null si no se puede dar. */
        CommandSender console();
    }

    private static final class Slot {
        final FamilyPiece piece;
        final boolean core;
        /** Gancho -> texto del fallo. Nunca el Throwable. */
        final Map<String, String> faults = new ConcurrentHashMap<>();

        Slot(FamilyPiece piece, boolean core) {
            this.piece = piece;
            this.core = core;
        }
    }

    private final AddonRegistry addons;
    private final ConfigChecks checks;
    private final Host host;
    private final Map<String, Slot> joined = new LinkedHashMap<>();
    private Slot core;
    private final AtomicBoolean reloading = new AtomicBoolean();

    public Family(AddonRegistry addons, ConfigChecks checks, Host host) {
        this.addons = addons;
        this.checks = checks;
        this.host = host;
    }

    /** El servidor de verdad: el core es {@code corePlugin} y el hilo global el de Paper/Folia. */
    public static Host serverHost(Supplier<Plugin> corePlugin) {
        return new Host() {
            @Override
            public Plugin core() {
                return corePlugin.get();
            }

            @Override
            public List<Plugin> plugins() {
                Plugin owner = corePlugin.get();
                return owner == null ? List.of()
                        : List.of(owner.getServer().getPluginManager().getPlugins());
            }

            @Override
            public void runGlobal(Runnable task) {
                Plugin owner = corePlugin.get();
                if (owner == null) throw new IllegalStateException("Kaku is not running");
                owner.getServer().getGlobalRegionScheduler().run(owner, scheduled -> task.run());
            }

            @Override
            public CommandSender console() {
                try {
                    return Bukkit.getConsoleSender();
                } catch (RuntimeException | LinkageError noServer) {
                    return null;
                }
            }
        };
    }

    // ---- alta y baja ----------------------------------------------------------------------

    /**
     * Apunta una pieza (y tambien {@code addons().register(id, name)}, para que
     * {@code addons().has()} siga igual). Volver a apuntar el mismo id sustituye a la anterior y
     * borra sus fallos.
     */
    public void join(FamilyPiece piece) {
        String id = normalize(piece.id());
        if (id.isEmpty()) throw new IllegalArgumentException("a piece needs an id");
        if (id.equals(CORE_ID)) throw new IllegalArgumentException("'kaku' is the core itself");
        synchronized (this) {
            joined.remove(id);
            joined.put(id, new Slot(piece, false));
        }
        addons.register(id, nameOf(piece.plugin(), id));
    }

    /** Lo hace el propio core con su pieza ({@code /kaku help|doctor|reload kaku}). */
    public synchronized void attachCore(FamilyPiece piece) {
        core = new Slot(piece, true);
    }

    /** Retira las piezas de ese plugin. Se puede llamar las veces que haga falta. */
    public void leave(Plugin p) {
        if (p == null) return;
        List<String> gone = new ArrayList<>();
        synchronized (this) {
            joined.entrySet().removeIf(entry -> {
                Plugin owner = pluginOf(entry.getValue());
                boolean mine = owner == p;
                if (mine) gone.add(entry.getKey());
                return mine;
            });
        }
        for (String id : gone) addons.unregister(id);
    }

    private synchronized List<Slot> slots(boolean withCore) {
        List<Slot> out = new ArrayList<>(joined.size() + 1);
        if (withCore && core != null) out.add(core);
        out.addAll(joined.values());
        return out;
    }

    // ---- que hay ----------------------------------------------------------------------------

    /** Lo mismo que {@link #pieces(CommandSender)} con la consola como quien mira. */
    public List<PieceView> pieces() {
        return pieces(host.console());
    }

    /**
     * En orden de alta, mas las que solo se apuntaron con {@code addons().register} o llevan
     * Kaku en su plugin.yml sin avisar ({@link State#LEGACY}) y las que lo declaran y no se
     * encendieron ({@link State#NOT_STARTED}). El core no sale: es quien lo cuenta.
     */
    public List<PieceView> pieces(CommandSender viewer) {
        List<PieceView> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        seen.add(CORE_ID);
        Set<String> inside = new HashSet<>();
        for (Slot slot : slots(false)) {
            String id = normalize(slot.piece.id());
            seen.add(id);
            PieceView view = viewOf(slot, id, viewer);
            out.add(view);
            // Solo una pieza encendida lleva addons dentro: apagada, ya no los cuenta nadie.
            if (view.state() != State.RUNNING && view.state() != State.FAULTY) continue;
            for (String bundled : guard(slot, "bundledAddons", slot.piece::bundledAddons, List.<String>of())) {
                inside.add(normalize(bundled));
            }
        }
        for (AddonRegistry.Entry entry : addons.installed()) {
            if (inside.contains(normalize(entry.id())) || inside.contains(normalize(entry.name()))) {
                seen.add(entry.id());
                continue;
            }
            if (!seen.add(entry.id())) continue;
            out.add(new PieceView(entry.id(), entry.name(), versionOfNamed(entry.name()),
                    State.LEGACY, List.of(), List.of()));
        }
        Plugin owner = host.core();
        String coreName = owner == null ? "Kaku" : safeName(owner, "Kaku");
        for (Plugin plugin : host.plugins()) {
            if (plugin == owner || !dependsOn(plugin, coreName)) continue;
            String id = normalize(safeName(plugin, ""));
            if (id.isEmpty() || !seen.add(id)) continue;
            boolean on = safeEnabled(plugin);
            out.add(new PieceView(id, safeName(plugin, id), versionOf(plugin),
                    on ? State.LEGACY : State.NOT_STARTED, List.of(), List.of()));
        }
        return List.copyOf(out);
    }

    private PieceView viewOf(Slot slot, String id, CommandSender viewer) {
        Plugin plugin = pluginOf(slot);
        String name = plugin == null ? id : safeName(plugin, id);
        if (plugin == null || !safeEnabled(plugin)) {
            return new PieceView(id, name, plugin == null ? "" : versionOf(plugin),
                    State.NOT_STARTED, List.of(), faultsOf(slot));
        }
        List<String> status = guard(slot, "status", () -> slot.piece.status(viewer), List.of());
        return new PieceView(id, name, versionOf(plugin),
                slot.faults.isEmpty() ? State.RUNNING : State.FAULTY,
                List.copyOf(status), faultsOf(slot));
    }

    private static List<String> faultsOf(Slot slot) {
        List<String> out = new ArrayList<>();
        new java.util.TreeMap<>(slot.faults).forEach((hook, text) -> out.add(hook + ": " + text));
        return List.copyOf(out);
    }

    // ---- ayuda ------------------------------------------------------------------------------

    /**
     * La ayuda de las piezas (o de una): los comandos con permiso fijo que la pieza declara (su
     * {@code commands.yml} y sus {@link RuntimeCommandRegistrar}) mas lo que aporte
     * {@link FamilyPiece#help}, filtrada por lo que {@code viewer} puede usar y con la palabra
     * con la que cada comando responde HOY. Lo de una funcion apagada no sale.
     */
    public List<HelpRow> help(CommandSender viewer, String onlyIdOrNull) {
        String only = onlyIdOrNull == null ? null : normalize(onlyIdOrNull);
        List<HelpRow> out = new ArrayList<>();
        for (Slot slot : slots(true)) {
            if (only != null && !only.equals(normalize(slot.piece.id()))) continue;
            Plugin plugin = pluginOf(slot);
            if (plugin == null || !safeEnabled(plugin)) continue;
            out.addAll(helpOf(slot, plugin, viewer));
        }
        return List.copyOf(out);
    }

    private List<HelpRow> helpOf(Slot slot, Plugin plugin, CommandSender viewer) {
        String piece = safeName(plugin, slot.piece.id());
        Map<String, HelpRow> automatic = new LinkedHashMap<>();
        boolean own = guard(slot, "help", slot.piece::ownHelpOnly, false);
        if (!own) {
            guard(slot, "help", () -> {
                collectAutomatic(piece, plugin, viewer, automatic);
                return Boolean.TRUE;
            }, Boolean.FALSE);
        }
        List<FamilyPiece.HelpLine> lines = guard(slot, "help-lines", slot.piece::help, List.of());
        List<HelpRow> explicit = new ArrayList<>();
        for (FamilyPiece.HelpLine line : lines) {
            if (line == null || line.id() == null) continue;
            String id = normalize(line.id());
            // args null: sin linea automatica de ese id. Sin argumentos: la explicita (con su
            // texto) sustituye a la automatica en vez de salir las dos. Con argumentos: se suma.
            if (line.args() == null || line.args().isBlank()) automatic.remove(id);
            if (line.args() == null) continue;
            HelpRow row = guard(slot, "help-line", () -> explicitRow(piece, plugin, viewer, line),
                    null);
            if (row != null) explicit.add(row);
        }
        List<HelpRow> out = new ArrayList<>(automatic.values());
        out.addAll(explicit);
        return out;
    }

    private static void collectAutomatic(String piece, Plugin plugin, CommandSender viewer,
                                         Map<String, HelpRow> into) {
        DeclaredCommands declared = DeclaredCommands.of(plugin);
        if (declared != null) {
            for (CommandSpec spec : declared.specs()) {
                if (spec.permission() == null || !allowed(viewer, spec.permission())) continue;
                String label = declared.liveLabel(spec);
                if (label == null) continue;
                into.put(spec.name(), new HelpRow(piece, "/" + label,
                        describe(viewer, "help.cmd-" + spec.name(), spec.description()),
                        spec.permission()));
            }
        }
        for (RuntimeCommandRegistrar registrar : RuntimeCommandRegistrar.registeredBy(plugin)) {
            RuntimeCommandRegistrar.Spec spec = registrar.spec();
            if (spec.permission() == null || !allowed(viewer, spec.permission())) continue;
            String label = registrar.liveLabel();
            if (label == null) continue;
            into.put(normalize(spec.defaultName()), new HelpRow(piece, "/" + label,
                    describe(viewer, "help.cmd-" + normalize(spec.defaultName()),
                            spec.description()), spec.permission()));
        }
    }

    private static HelpRow explicitRow(String piece, Plugin plugin, CommandSender viewer,
                                       FamilyPiece.HelpLine line) {
        if (!allowed(viewer, line.permission())) return null;
        String label = liveLabelOf(plugin, normalize(line.id()));
        if (label == null) return null;
        String args = line.args().isBlank() ? "" : " " + line.args().trim();
        return new HelpRow(piece, "/" + label + args, describe(viewer, line.textKey(),
                line.fallback() == null ? "" : line.fallback()), line.permission());
    }

    /** La palabra con la que ese comando responde hoy, o null si su funcion esta apagada o no existe. */
    private static String liveLabelOf(Plugin plugin, String id) {
        DeclaredCommands declared = DeclaredCommands.of(plugin);
        if (declared != null) {
            for (CommandSpec spec : declared.specs()) {
                if (spec.name().equals(id)) return declared.liveLabel(spec);
            }
        }
        for (RuntimeCommandRegistrar registrar : RuntimeCommandRegistrar.registeredBy(plugin)) {
            if (normalize(registrar.spec().defaultName()).equals(id)) return registrar.liveLabel();
        }
        // Un plugin que aun declara sus comandos en plugin.yml.
        Map<String, Command> known = plugin.getServer().getCommandMap().getKnownCommands();
        String namespaced = normalize(plugin.getName()) + ":" + id;
        if (known.get(namespaced) == null) return null;
        return known.get(id) instanceof PluginIdentifiableCommand owned && owned.getPlugin() == plugin
                ? id : namespaced;
    }

    private static String describe(CommandSender viewer, String textKey, String fallback) {
        if (textKey != null && !textKey.isBlank() && Lang.has(textKey)) {
            return Lang.raw(viewer, textKey);
        }
        return fallback;
    }

    /** Null = todos; varios permisos separados por {@code ;}, basta uno. */
    private static boolean allowed(CommandSender viewer, String permission) {
        if (permission == null || permission.isBlank()) return true;
        if (viewer == null) return false;
        for (String node : permission.split(";")) {
            String trimmed = node.trim();
            if (!trimmed.isEmpty() && viewer.hasPermission(trimmed)) return true;
        }
        return false;
    }

    // ---- doctor -----------------------------------------------------------------------------

    /**
     * Una seccion por pieza (o la pedida), cada una aislada de las demas: primero el core, luego
     * lo que aporta cada pieza. La del core lleva ademas las piezas que no arrancaron.
     */
    public List<Section> doctor(String onlyIdOrNull) {
        String only = onlyIdOrNull == null ? null : normalize(onlyIdOrNull);
        List<Section> out = new ArrayList<>();
        Slot coreSlot;
        synchronized (this) {
            coreSlot = core;
        }
        if (coreSlot != null && (only == null || only.equals(CORE_ID))) {
            List<String> problems = new ArrayList<>(
                    guard(coreSlot, "diagnose", coreSlot.piece::diagnose, List.of()));
            if (only == null) {
                for (PieceView view : pieces()) {
                    if (view.state() == State.NOT_STARTED) {
                        problems.add(view.name() + " is installed but did not start. Read the"
                                + " console from the start of the log to see why.");
                    }
                }
            }
            out.add(new Section(CORE_ID, safeName(pluginOf(coreSlot), "Kaku"),
                    List.copyOf(problems), couldNotRun(coreSlot)));
        }
        for (Slot slot : slots(false)) {
            String id = normalize(slot.piece.id());
            if (only != null && !only.equals(id)) continue;
            out.add(sectionOf(slot, id));
        }
        return List.copyOf(out);
    }

    private Section sectionOf(Slot slot, String id) {
        Plugin plugin = pluginOf(slot);
        String name = plugin == null ? id : safeName(plugin, id);
        if (plugin == null || !safeEnabled(plugin)) {
            return new Section(id, name, List.of(name + " is installed but not running."), null);
        }
        List<String> problems = new ArrayList<>();
        Set<String> notRun = new java.util.LinkedHashSet<>();
        List<CommandConflictReport.Lost> lost = guard(slot, "doctor.commands",
                () -> CommandConflictReport.evaluate(plugin), List.of());
        if (slot.faults.containsKey("doctor.commands")) notRun.add("the command check");
        for (CommandConflictReport.Lost one : lost) {
            problems.add("/" + one.label() + " is answered by " + one.owner() + ", not by "
                    + name + (isIntended(plugin, one.label()) ? " (on purpose: Commands_Owned_Elsewhere)"
                    : "; " + name + "'s own is /" + normalize(name) + ":" + one.label()) + ".");
        }
        List<String> configProblems = guard(slot, "doctor.config",
                () -> checks.runOwnedBy(plugin.getClass().getClassLoader(), plugin.getConfig()),
                List.of());
        if (slot.faults.containsKey("doctor.config")) notRun.add("the configuration check");
        problems.addAll(configProblems);
        List<String> own = guard(slot, "diagnose", slot.piece::diagnose, List.of());
        if (slot.faults.containsKey("diagnose")) notRun.add("its own diagnosis");
        problems.addAll(own);
        return new Section(id, name, List.copyOf(problems),
                notRun.isEmpty() ? null : String.join(", ", notRun) + " could not run ("
                        + faultSummary(slot) + ")");
    }

    private static String couldNotRun(Slot slot) {
        return slot.faults.containsKey("diagnose")
                ? "its own diagnosis could not run (" + faultSummary(slot) + ")" : null;
    }

    private static String faultSummary(Slot slot) {
        return String.join("; ", faultsOf(slot));
    }

    private static boolean isIntended(Plugin plugin, String label) {
        try {
            for (String entry : plugin.getConfig().getStringList("Commands_Owned_Elsewhere")) {
                if (entry != null && entry.trim().replaceFirst("^/", "")
                        .equalsIgnoreCase(label)) return true;
            }
        } catch (RuntimeException | LinkageError ignored) {
            // sin config legible, el conflicto se cuenta como inesperado
        }
        return false;
    }

    // ---- recarga ----------------------------------------------------------------------------

    /**
     * Recarga una pieza ({@code onlyIdOrNull} = su id), el core ({@code "kaku"}) o toda la
     * familia ({@code null} o {@value #ALL}: el core y despues cada pieza en orden de alta, con
     * Mado la ultima). De una en una: si ya hay una recarga en marcha el resultado es una sola
     * fila {@link Reloaded.Outcome#BUSY}. Corre en el hilo global y cada pieza va aislada.
     */
    public CompletableFuture<List<Reloaded>> reload(CommandSender requester, String onlyIdOrNull) {
        String only = onlyIdOrNull == null ? ALL : normalize(onlyIdOrNull);
        if (only.isEmpty()) only = ALL;
        String target = only;
        if (!reloading.compareAndSet(false, true)) {
            return CompletableFuture.completedFuture(List.of(
                    new Reloaded(target, target, Reloaded.Outcome.BUSY, 0, "")));
        }
        CompletableFuture<List<Reloaded>> done = new CompletableFuture<>();
        try {
            host.runGlobal(() -> {
                try {
                    done.complete(reloadNow(requester, target));
                } catch (RuntimeException | LinkageError broken) {
                    done.completeExceptionally(broken);
                } finally {
                    reloading.set(false);
                }
            });
        } catch (RuntimeException | LinkageError rejected) {
            reloading.set(false);
            done.completeExceptionally(rejected);
        }
        return done;
    }

    private List<Reloaded> reloadNow(CommandSender requester, String target) {
        List<Reloaded> out = new ArrayList<>();
        boolean everything = target.equals(ALL);
        Slot coreSlot;
        synchronized (this) {
            coreSlot = core;
        }
        if (coreSlot != null && (everything || target.equals(CORE_ID))) {
            out.add(reloadOne(coreSlot, CORE_ID, requester));
        }
        List<Slot> ordered = new ArrayList<>(slots(false));
        // Mado la ultima: su recarga puede parar el servidor web que atiende esta peticion.
        ordered.sort((a, b) -> Boolean.compare(isLast(a), isLast(b)));
        for (Slot slot : ordered) {
            String id = normalize(slot.piece.id());
            if (!everything && !target.equals(id)) continue;
            out.add(reloadOne(slot, id, requester));
        }
        if (everything) {
            // Una pieza que Kaku solo conoce de oidas sale igual, sin llamar a ningun gancho suyo.
            Set<String> reported = new HashSet<>();
            out.forEach(row -> reported.add(row.id()));
            for (PieceView view : pieces()) {
                if (view.state() != State.NOT_STARTED && view.state() != State.LEGACY) continue;
                if (!reported.add(view.id())) continue;
                out.add(new Reloaded(view.id(), view.name(),
                        view.state() == State.NOT_STARTED ? Reloaded.Outcome.NOT_RUNNING
                                : Reloaded.Outcome.NOT_RELOADABLE, 0, ""));
            }
        } else if (out.isEmpty()) {
            // Una pieza que Kaku solo conoce de oidas: se puede decir por que no se recarga.
            for (PieceView view : pieces()) {
                if (!view.id().equals(target)) continue;
                out.add(new Reloaded(view.id(), view.name(),
                        view.state() == State.NOT_STARTED ? Reloaded.Outcome.NOT_RUNNING
                                : Reloaded.Outcome.NOT_RELOADABLE, 0, ""));
            }
        }
        return List.copyOf(out);
    }

    private static boolean isLast(Slot slot) {
        return LAST_ID.equals(normalize(slot.piece.id()));
    }

    private Reloaded reloadOne(Slot slot, String id, CommandSender requester) {
        Plugin plugin = pluginOf(slot);
        String name = plugin == null ? id : safeName(plugin, id);
        if (plugin == null || !safeEnabled(plugin)) {
            return new Reloaded(id, name, Reloaded.Outcome.NOT_RUNNING, 0, "");
        }
        boolean can = guard(slot, "reload", slot.piece::reloadable, false);
        if (!can) {
            return new Reloaded(id, name, Reloaded.Outcome.NOT_RELOADABLE, 0, "");
        }
        long started = System.nanoTime();
        try {
            slot.piece.reload(requester);
            slot.faults.remove("reload");
            return new Reloaded(id, name, Reloaded.Outcome.RELOADED,
                    (System.nanoTime() - started) / 1_000_000L, "");
        } catch (RuntimeException | LinkageError broken) {
            String text = describe(broken);
            slot.faults.put("reload", text);
            return new Reloaded(id, name, Reloaded.Outcome.FAILED,
                    (System.nanoTime() - started) / 1_000_000L, text);
        }
    }

    // ---- salida a quien mira ---------------------------------------------------------------

    /** {@code /kaku status}: una linea por pieza con version y estado, y lo que cada una cuente. */
    public void sendStatus(CommandSender viewer) {
        List<PieceView> views = pieces(viewer);
        for (PieceView view : views) {
            viewer.sendMessage(Lang.get(viewer, "kaku.status.line",
                    "name", MM.escape(view.name()), "version", MM.escape(view.version()),
                    "state", Lang.raw(viewer, stateKey(view.state()))));
            for (String line : view.status()) viewer.sendMessage(MM.full(line));
            for (String fault : view.faults()) {
                viewer.sendMessage(Lang.get(viewer, "kaku.status.fault", "fault", MM.escape(fault)));
            }
        }
        if (views.isEmpty()) viewer.sendMessage(Lang.get(viewer, "kaku.status.none"));
    }

    static String stateKey(State state) {
        return switch (state) {
            case RUNNING -> "kaku.state.running";
            case FAULTY -> "kaku.state.faulty";
            case LEGACY -> "kaku.state.legacy";
            case NOT_STARTED -> "kaku.state.not-started";
        };
    }

    /** {@code /kaku doctor [pieza]}. */
    public void sendDoctor(CommandSender viewer, String onlyIdOrNull) {
        viewer.sendMessage(Lang.get(viewer, "kaku.doctor.header"));
        for (Section section : doctor(onlyIdOrNull)) {
            viewer.sendMessage(Lang.get(viewer, "kaku.doctor.section",
                    "name", MM.escape(section.name())));
            if (section.couldNotRun() != null) {
                viewer.sendMessage(Lang.get(viewer, "kaku.doctor.could-not-run",
                        "reason", MM.escape(section.couldNotRun())));
            }
            if (section.problems().isEmpty() && section.couldNotRun() == null) {
                viewer.sendMessage(Lang.get(viewer, "kaku.doctor.ok"));
            }
            for (String problem : section.problems()) {
                viewer.sendMessage(Lang.get(viewer, "kaku.doctor.problem",
                        "problem", MM.escape(problem)));
            }
        }
    }

    /**
     * {@code /kaku help [pieza] [pagina]}.
     *
     * @param pageCommand lo que ejecutan los botones de pagina, sin la cifra ({@code /kaku help ichiba})
     */
    public void sendHelp(CommandSender viewer, String onlyIdOrNull, int page, String pageCommand) {
        List<HelpRow> rows = help(viewer, onlyIdOrNull);
        if (rows.isEmpty()) {
            viewer.sendMessage(Lang.get(viewer, "kaku.help.empty"));
            return;
        }
        int pages = (rows.size() + HELP_PAGE_SIZE - 1) / HELP_PAGE_SIZE;
        int shown = Math.max(1, Math.min(page, pages));
        viewer.sendMessage(Lang.get(viewer, "kaku.help.title",
                "count", rows.size(), "page", shown, "pages", pages));
        String last = null;
        int from = (shown - 1) * HELP_PAGE_SIZE;
        for (HelpRow row : rows.subList(from, Math.min(rows.size(), from + HELP_PAGE_SIZE))) {
            if (!row.piece().equals(last)) {
                viewer.sendMessage(Lang.get(viewer, "kaku.help.piece",
                        "piece", MM.escape(row.piece())));
                last = row.piece();
            }
            viewer.sendMessage(Lang.get(viewer, "kaku.help.row",
                            "command", MM.escape(row.command()), "description", row.description())
                    .clickEvent(ClickEvent.suggestCommand(row.command()))
                    .hoverEvent(HoverEvent.showText(Lang.get(viewer, "kaku.help.hover"))));
        }
        if (pages > 1) viewer.sendMessage(paginationFooter(viewer, pageCommand, shown, pages));
    }

    private static Component paginationFooter(CommandSender viewer, String base, int page,
                                              int pages) {
        var footer = Component.text();
        if (page > 1) {
            footer.append(MM.full(Lang.raw(viewer, "pagination.previous"))
                    .clickEvent(ClickEvent.runCommand(base + " " + (page - 1)))
                    .hoverEvent(HoverEvent.showText(
                            Lang.get(viewer, "pagination.hover-page", "page", page - 1))));
            footer.append(Component.space());
        }
        footer.append(Lang.get(viewer, "pagination.page", "page", page, "pages", pages));
        if (page < pages) {
            footer.append(Component.space());
            footer.append(MM.full(Lang.raw(viewer, "pagination.next"))
                    .clickEvent(ClickEvent.runCommand(base + " " + (page + 1)))
                    .hoverEvent(HoverEvent.showText(
                            Lang.get(viewer, "pagination.hover-page", "page", page + 1))));
        }
        return footer.build();
    }

    // ---- al terminar de cargar el servidor -----------------------------------------------

    /**
     * Una linea con la familia y, de las piezas apuntadas con {@link #join}, los comandos que se
     * quedo otro plugin (sin los que el dueno cedio en {@code Commands_Owned_Elsewhere}). Las que
     * no se apuntaron siguen dando su propio aviso.
     */
    public void logStartup(Logger logger) {
        List<PieceView> views = pieces();
        List<String> names = new ArrayList<>();
        for (PieceView view : views) {
            if (view.state() == State.RUNNING || view.state() == State.FAULTY) {
                names.add(view.name() + " " + view.version());
            }
        }
        if (!names.isEmpty()) logger.info("Family: " + String.join(", ", names) + ". Run /kaku.");
        for (Slot slot : slots(false)) {
            Plugin plugin = pluginOf(slot);
            if (plugin == null || !safeEnabled(plugin)) continue;
            try {
                List<String> lost = new ArrayList<>();
                for (CommandConflictReport.Lost one : CommandConflictReport.evaluate(plugin)) {
                    if (!isIntended(plugin, one.label())) {
                        lost.add("/" + one.label() + " -> " + one.owner());
                    }
                }
                if (lost.isEmpty()) continue;
                String name = safeName(plugin, slot.piece.id());
                logger.warning(lost.size() + " " + name + " command(s) are answered by another"
                        + " plugin: " + String.join(", ", lost) + ". " + name + "'s versions"
                        + " still work as /" + normalize(name) + ":<command>. This is decided by"
                        + " plugin load order; see /kaku doctor " + normalize(slot.piece.id()) + ".");
            } catch (RuntimeException | LinkageError broken) {
                slot.faults.put("startup", describe(broken));
            }
        }
    }

    // ---- aislamiento y utilidades ------------------------------------------------------------

    /**
     * Corre un gancho de la pieza. Si lanza, guarda el fallo como TEXTO (nunca el Throwable:
     * retendria el cargador de clases de la pieza) y devuelve {@code fallback}; si va bien,
     * limpia el fallo anterior de ese gancho.
     */
    private <T> T guard(Slot slot, String hook, Supplier<T> call, T fallback) {
        try {
            T value = call.get();
            slot.faults.remove(hook);
            return value == null ? fallback : value;
        } catch (RuntimeException | LinkageError broken) {
            slot.faults.put(hook, describe(broken));
            return fallback;
        }
    }

    private static String describe(Throwable broken) {
        String message = broken.getMessage();
        String text = broken.getClass().getSimpleName()
                + (message == null || message.isBlank() ? "" : ": " + message);
        text = text.replace('\n', ' ').replace('\r', ' ');
        return text.length() <= 200 ? text : text.substring(0, 200) + "...";
    }

    private static Plugin pluginOf(Slot slot) {
        try {
            return slot.piece.plugin();
        } catch (RuntimeException | LinkageError broken) {
            slot.faults.put("plugin", describe(broken));
            return null;
        }
    }

    private static String nameOf(Plugin plugin, String fallback) {
        return plugin == null ? fallback : safeName(plugin, fallback);
    }

    private static String safeName(Plugin plugin, String fallback) {
        if (plugin == null) return fallback;
        try {
            String name = plugin.getName();
            return name == null || name.isBlank() ? fallback : name;
        } catch (RuntimeException | LinkageError broken) {
            return fallback;
        }
    }

    private static boolean safeEnabled(Plugin plugin) {
        try {
            return plugin.isEnabled();
        } catch (RuntimeException | LinkageError broken) {
            return false;
        }
    }

    private static String versionOf(Plugin plugin) {
        try {
            String version = plugin.getPluginMeta().getVersion();
            return version == null ? "" : version;
        } catch (RuntimeException | LinkageError broken) {
            return "";
        }
    }

    private String versionOfNamed(String name) {
        for (Plugin plugin : host.plugins()) {
            if (safeName(plugin, "").equalsIgnoreCase(name)) return versionOf(plugin);
        }
        return "";
    }

    private static boolean dependsOn(Plugin plugin, String coreName) {
        try {
            var meta = plugin.getPluginMeta();
            return meta.getPluginDependencies().contains(coreName)
                    || meta.getPluginSoftDependencies().contains(coreName);
        } catch (RuntimeException | LinkageError broken) {
            return false;
        }
    }

    private static String normalize(String id) {
        return id == null ? "" : id.trim().toLowerCase(Locale.ROOT);
    }
}
