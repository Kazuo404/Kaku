package dev.kaku.core.command;

import dev.kaku.core.Kaku;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.function.Consumer;

/**
 * Resends the command tree to the clients ONCE per batch, never once per registration.
 *
 * <p>Every runtime command registration used to end with its own resync. That resync is not
 * free and it is not local: {@code CraftServer.syncCommands()} on this server does nothing but
 * call {@code Commands.sendCommands(player)} for every online player, and Paper builds each of
 * those trees on its <b>async command builder pool</b>. So a resync leaves N background threads
 * walking the Brigadier node graph while the main thread carries on enabling modules -- and the
 * next module's registration writes into that same graph, because putting a label into Paper's
 * known-commands map registers a literal into the dispatcher root. The async walk hashes a node
 * by iterating its {@code children} map; a write during that iteration is a
 * {@link java.util.ConcurrentModificationException} out of a thread nobody catches.
 *
 * <p>It was reproducible on every startup with players connected: three registrations in the
 * same second, four dead pool threads, and the clients left with the command tree they had.
 *
 * <p>So requests are coalesced. Whoever changes the command map asks for a resend and keeps
 * going; the resend happens one tick later, when the batch has finished and nothing is writing
 * any more. A tick of delay is invisible -- the tree only decides what the client offers when
 * tab-completing, and dispatch never went through it.
 *
 * <p>ONE coalescer for the whole family, and the resend is scheduled in the name of the
 * <b>core</b> (Kaku), not of whoever asked. Two things went wrong when it was per requester
 * (auditoria10, D-08): Chatalyst and Ichiba asking in the same tick each rebuilt the coalescer
 * and each scheduled their own resend -- the very concurrency this class exists to stop -- and a
 * plugin asking from its own {@code onDisable} had its task refused by the scheduler (a plugin
 * that is shutting down may not schedule anything), which also left the flag stuck on. The core
 * is the last to go down, so it can carry the resend for everyone. Without a core (tests, or
 * the core not running) the requester carries it if it is still enabled; if nobody can, there
 * is simply no resend -- the clients get the right tree when they next join.
 *
 * <p>Paper's own resync already sends to every player, so nobody should follow it with
 * {@code Player#updateCommands}: that sent the whole thing twice and doubled the window this
 * class exists to close.
 */
public final class CommandTreeSync {

    /** How a resend gets onto the next tick. Throws if the scheduler refuses the task. */
    interface Scheduler {
        void later(Plugin on, Runnable task);
    }

    /** The resend itself. */
    interface Resend {
        void send(Plugin via);
    }

    private static final CommandTreeSync SHARED =
            new CommandTreeSync(CommandTreeSync::scheduleOnServer, CommandTreeSync::resendVia);

    private final Scheduler scheduler;
    private final Resend resend;
    /** Guarded by {@code this}. */
    private boolean pending;
    /** Whose scheduler holds the pending resend: if it goes down, its task goes with it. */
    private Plugin pendingOn;

    CommandTreeSync(Scheduler scheduler, Resend resend) {
        this.scheduler = scheduler;
        this.resend = resend;
    }

    /** Package-private for the tests that only look at the coalescing, with no server in sight. */
    CommandTreeSync(Consumer<Runnable> scheduler, Runnable resend) {
        this((on, task) -> scheduler.accept(task), via -> resend.run());
    }

    /** Same as {@link #request(Plugin)}; kept for callers compiled against this signature. */
    public static void request(JavaPlugin plugin) {
        request((Plugin) plugin);
    }

    /**
     * Asks for a resend after the current batch of command-map changes. Safe from anywhere,
     * including the requester's own {@code onDisable}: it never throws.
     */
    public static void request(Plugin plugin) {
        Kaku core = Kaku.get();
        SHARED.request(plugin, core == null ? null : core.corePlugin());
    }

    /**
     * Who carries the resend: the core if it is up, otherwise the requester if it still is;
     * {@code null} if neither can schedule anything.
     */
    static Plugin carrier(Plugin requester, Plugin core) {
        if (accepts(core)) return core;
        if (accepts(requester)) return requester;
        return null;
    }

    private static boolean accepts(Plugin plugin) {
        return plugin != null && plugin.isEnabled();
    }

    /** The coalescing with the carrier already chosen from {@code requester} and {@code core}. */
    void request(Plugin requester, Plugin core) {
        Plugin carrier = carrier(requester, core);
        if (carrier == null) return;
        book(carrier);
    }

    /** Package-private for the test: the coalescing itself, with no plugin at all. */
    void request() {
        book(null);
    }

    private void book(Plugin carrier) {
        synchronized (this) {
            // One already waiting is enough -- unless the plugin holding it went down, which
            // cancelled its task: then this request books a new one instead of trusting it.
            if (pending && (pendingOn == null || pendingOn.isEnabled())) return;
            pending = true;
            pendingOn = carrier;
        }
        try {
            scheduler.later(carrier, () -> {
                // Cleared BEFORE resending, so a change made during the resend books the next
                // one instead of being swallowed by the batch that is already leaving.
                synchronized (this) {
                    pending = false;
                    pendingOn = null;
                }
                resend.send(carrier);
            });
        } catch (RuntimeException refused) {
            // Refused (the carrier started shutting down in between): the flag must not stay
            // on, or no resend would ever be booked again.
            synchronized (this) {
                pending = false;
                pendingOn = null;
            }
        }
    }

    private static void scheduleOnServer(Plugin on, Runnable task) {
        // Directly and not through FoliaTasks.globalLater: that one swallows the refusal, and
        // this class needs to know about it to release the flag.
        on.getServer().getGlobalRegionScheduler().runDelayed(on, ignored -> task.run(), 1L);
    }

    private static void resendVia(Plugin plugin) {
        try {
            plugin.getServer().getClass().getMethod("syncCommands").invoke(plugin.getServer());
        } catch (ReflectiveOperationException | RuntimeException failure) {
            plugin.getLogger().warning("Could not resync the Brigadier command tree: "
                    + failure);
        }
    }
}
