package dev.kaku.core.util;

import dev.kaku.core.lang.Lang;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Entrega de items al jugador sin perdida silenciosa.
 *
 * <p>Regla de la casa: a un jugador MUERTO nunca se le mete nada en el inventario. En la
 * pantalla de muerte el inventario ya se solto, y lo que se meta ahi lo borra el juego al
 * reaparecer. Lo que no se puede dar (muerto, o ya desconectado) espera en una cola y se entrega
 * solo al reaparecer o al volver a entrar.
 *
 * <p>La cola vive en memoria: si el servidor se reinicia con algo pendiente se pierde, y por eso
 * cada vez que alguien sale con cosas en la cola queda escrito en la consola que se le deben.
 */
public final class InventoryUtil {

    /** Ticks tras reaparecer o entrar antes de entregar: el jugador ya es el nuevo y esta vivo. */
    private static final long SETTLE_TICKS = 5L;

    private static final PendingDeliveries<ItemStack> HELD = new PendingDeliveries<>();
    private static final AtomicBoolean LISTENING = new AtomicBoolean(false);

    private InventoryUtil() {
    }

    /**
     * Mete el item en el inventario; lo que no quepa cae al suelo a los pies del jugador, y se
     * le avisa. Si esta muerto o ya no esta conectado, el item se guarda y se entrega cuando
     * reaparezca o vuelva. Hay que llamarlo desde el hilo del jugador (Folia).
     */
    public static void giveOrDrop(Player p, ItemStack item) {
        if (item == null || item.getType().isAir()) return;
        if (!p.isOnline() || p.isDead()) {
            hold(p, item);
            return;
        }
        if (place(p, item)) p.sendMessage(text(p, "common.items-dropped",
                "<dark_gray>» <gray>No cabía todo en tu inventario: el resto está en el suelo, a tus pies.",
                "<dark_gray>» <gray>It did not all fit in your inventory: the rest is on the ground at your feet."));
    }

    /**
     * Guarda el item a nombre del jugador sin tocar su inventario: para quien ya sabe que no
     * se le puede dar ahora (se fue a mitad de la entrega). Vale desde cualquier hilo.
     */
    public static void hold(Player p, ItemStack item) {
        if (item == null || item.getType().isAir()) return;
        UUID id = p.getUniqueId();
        if (!listen()) {
            // Sin escucha (plugin apagandose) nada lo entregaria despues: queda en la consola.
            log().severe("Could not hold " + describe(item) + " for " + p.getName() + " (" + id
                    + "): the plugin is shutting down. Give it back by hand.");
            return;
        }
        boolean first = HELD.count(id) == 0; // un aviso por tanda, no uno por pila
        HELD.add(id, item.clone());
        if (p.isOnline()) {
            if (!first) return;
            try {
                p.sendMessage(text(p, "common.items-held",
                        "<dark_gray>» <gray>Tienes objetos esperando: los recibirás al reaparecer.",
                        "<dark_gray>» <gray>You have items waiting: you will get them when you respawn."));
            } catch (RuntimeException ignored) {
                // El aviso es cortesia; el objeto ya esta a salvo en la cola.
            }
        } else {
            log().warning(p.getName() + " (" + id + ") is owed " + describe(item)
                    + ": it is held in memory and handed over when they join again."
                    + " A restart before that loses it.");
        }
    }

    /**
     * Al apagar Kaku: lo que aun se debe se perderia en silencio (Paper apaga los plugins ANTES
     * de expulsar a los jugadores, asi que el aviso de onQuit no llega para quien esta muerto
     * en la pantalla de muerte). Lo deja en la consola, con el objeto en Base64 para reponerlo,
     * y corta la escucha: lo que llegue despues va directo a la consola desde {@link #hold}.
     */
    public static void shutdown() {
        LISTENING.set(false);
        java.util.logging.Logger log = log();
        report(HELD.drainAll(), InventoryUtil::describeForRestore, log::severe);
    }

    /** Escribe una linea por pila debida. @return cuantas pilas se escribieron */
    static <T> int report(java.util.Map<UUID, List<T>> owed,
                          java.util.function.Function<T, String> describe,
                          java.util.function.Consumer<String> sink) {
        int stacks = 0;
        for (var entry : owed.entrySet()) {
            String who = nameOf(entry.getKey());
            for (T item : entry.getValue()) {
                stacks++;
                String what;
                try {
                    what = describe.apply(item);
                } catch (RuntimeException | LinkageError failure) {
                    what = String.valueOf(item);
                }
                sink.accept("Shutting down with " + what + " still held for " + who + " ("
                        + entry.getKey() + "), who could not receive it (dead or away)."
                        + " Give it back by hand.");
            }
        }
        return stacks;
    }

    private static String nameOf(UUID id) {
        try {
            Player online = org.bukkit.Bukkit.getPlayer(id);
            if (online != null) return online.getName();
        } catch (RuntimeException | LinkageError ignored) {
            // sin servidor: basta con el UUID
        }
        return "?";
    }

    private static String describeForRestore(ItemStack item) {
        String base = describe(item);
        try {
            return base + " [base64 " + java.util.Base64.getEncoder()
                    .encodeToString(item.serializeAsBytes()) + "]";
        } catch (RuntimeException | LinkageError failure) {
            return base;
        }
    }

    /** Cuantos objetos esperan a este jugador. */
    public static int held(UUID id) {
        return HELD.count(id);
    }

    /** @return true si algo no cupo y cayo al suelo */
    private static boolean place(Player p, ItemStack item) {
        boolean dropped = false;
        for (ItemStack leftover : p.getInventory().addItem(item).values()) {
            p.getWorld().dropItemNaturally(p.getLocation(), leftover);
            dropped = true;
        }
        return dropped;
    }

    /** En el hilo del jugador: entrega lo que espera, si ya se le puede dar. */
    private static void flush(Player p) {
        if (!p.isOnline() || p.isDead()) return; // sigue en la cola: otra reaparicion lo saca
        List<ItemStack> owed = HELD.drain(p.getUniqueId());
        if (owed.isEmpty()) return;
        boolean dropped = false;
        for (ItemStack item : owed) dropped |= place(p, item);
        p.sendMessage(text(p, "common.items-held-delivered",
                "<dark_gray>» <gray>Recibiste los objetos que te esperaban.",
                "<dark_gray>» <gray>You received the items that were waiting for you."));
        if (dropped) p.sendMessage(text(p, "common.items-dropped",
                "<dark_gray>» <gray>No cabía todo en tu inventario: el resto está en el suelo, a tus pies.",
                "<dark_gray>» <gray>It did not all fit in your inventory: the rest is on the ground at your feet."));
    }

    private static void flushSoon(Player p) {
        if (!HELD.has(p.getUniqueId())) return;
        try {
            // retired == null: si se va antes de que corra, la cola sigue intacta para la vuelta.
            p.getScheduler().runDelayed(plugin(), task -> flush(p), null, SETTLE_TICKS);
        } catch (RuntimeException rejected) {
            // Apagando: nada que hacer; onQuit/hold ya lo dejaron en la consola.
        }
    }

    /** Registra la escucha la primera vez que hace falta. @return false si no se pudo. */
    private static boolean listen() {
        if (LISTENING.get()) return true;
        synchronized (LISTENING) {
            if (LISTENING.get()) return true;
            try {
                JavaPlugin plugin = plugin();
                if (!plugin.isEnabled()) return false;
                plugin.getServer().getPluginManager().registerEvents(new Redelivery(), plugin);
                LISTENING.set(true);
                return true;
            } catch (RuntimeException | LinkageError failure) {
                return false;
            }
        }
    }

    private static JavaPlugin plugin() {
        return JavaPlugin.getProvidingPlugin(InventoryUtil.class);
    }

    private static java.util.logging.Logger log() {
        try {
            return plugin().getLogger();
        } catch (RuntimeException | LinkageError failure) {
            return java.util.logging.Logger.getLogger("Chatalyst");
        }
    }

    private static String describe(ItemStack item) {
        return item.getAmount() + "x " + item.getType().getKey();
    }

    /** Texto propio mientras la clave no este en los lang (ver pedidos de cierre). */
    private static Component text(Player p, String key, String spanish, String english) {
        String raw = Lang.raw(p, key);
        if (!raw.equals(key)) return Lang.get(p, key);
        return MM.full(Lang.isSpanish(p) ? spanish : english);
    }

    /** Devuelve lo guardado cuando el jugador vuelve a estar vivo y presente. */
    private static final class Redelivery implements Listener {

        @EventHandler(priority = EventPriority.MONITOR)
        public void onRespawn(PlayerRespawnEvent event) {
            flushSoon(event.getPlayer());
        }

        @EventHandler(priority = EventPriority.MONITOR)
        public void onJoin(PlayerJoinEvent event) {
            // Si entra muerto no se le da nada: su reaparicion lo dispara despues.
            flushSoon(event.getPlayer());
        }

        @EventHandler(priority = EventPriority.MONITOR)
        public void onQuit(PlayerQuitEvent event) {
            Player p = event.getPlayer();
            int owed = HELD.count(p.getUniqueId());
            if (owed > 0) {
                log().warning(p.getName() + " (" + p.getUniqueId() + ") left with " + owed
                        + " item stack(s) still held for them: they are handed over when they"
                        + " join again. A restart before that loses them.");
            }
        }
    }
}
