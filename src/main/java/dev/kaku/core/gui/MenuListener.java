package dev.kaku.core.gui;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/**
 * Enruta los clicks de los menus de la familia a su {@link Menu} y bloquea que se saquen items.
 *
 * <p>Lo registra Kaku, una sola vez, para los menus de todos los plugins; ningun plugin de la
 * familia lo registra por su cuenta. Por eso no lleva red contra la doble entrega: con un solo
 * registro Bukkit entrega cada evento una vez, y un menu que dispara otro click desde su
 * {@code onClick} lo recibe como un evento aparte, sin que el primero se repita.
 *
 * <p>Lo que si filtra es el doble clic del JUGADOR ({@link RepeatedClicks}): el cliente lo manda
 * como LEFT, LEFT y, al soltar, DOUBLE_CLICK (que tambien es "clic izquierdo"), y sin filtro un
 * boton de pago cobraba dos veces y un "borrar" se llevaba tambien la fila siguiente. El estado
 * es de la instancia (uno por jugador conectado), nunca estatico.
 */
public final class MenuListener implements Listener {

    private final LongSupplier clock;
    private final Map<UUID, RepeatedClicks> players = new ConcurrentHashMap<>();

    public MenuListener() {
        this(System::currentTimeMillis);
    }

    /** Con un reloj fingido, para los tests. */
    MenuListener(LongSupplier clock) {
        this.clock = clock;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder(false) instanceof MenuHolder holder)) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player p)) return;
        if (event.getClickedInventory() == null) return;
        Menu menu = holder.getMenu();
        if (menu.filtersRepeatedClicks()
                && !clicksOf(p).accept(event.getRawSlot(), event.getClick(), clock.getAsLong())) {
            return;
        }
        if (event.getClickedInventory() == event.getInventory()) {
            menu.onClick(p, event.getRawSlot(), event.getClick());
        } else {
            // Click en el inventario propio: algunos menus lo usan (oferta del mercado).
            menu.onClickBottom(p, event.getSlot(), event.getClick());
        }
    }

    /**
     * Otra pantalla delante: la cola del doble clic que la abrio cae en ella, y no en el mismo
     * hueco (el cliente centra la ventana por su altura y el cursor no se mueve).
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onOpen(InventoryOpenEvent event) {
        if (!(event.getInventory().getHolder(false) instanceof MenuHolder)) return;
        if (!(event.getPlayer() instanceof Player p)) return;
        clicksOf(p).screenOpened(clock.getAsLong());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        players.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder(false) instanceof MenuHolder) {
            event.setCancelled(true);
        }
    }

    private RepeatedClicks clicksOf(Player player) {
        return players.computeIfAbsent(player.getUniqueId(), id -> new RepeatedClicks());
    }

    /**
     * Distingue un doble clic de dos ordenes (lo estreno el armario de Kazari; ahora vale para
     * todos los menus). Pura, sin servidor: el instante lo da quien llama.
     *
     * <ul>
     *   <li>{@code DOUBLE_CLICK} nunca cuenta: es la cola de un doble clic ya atendido.</li>
     *   <li>Un clic de raton en el mismo hueco que el ultimo atendido, antes de
     *       {@link #WINDOW_MS}, tampoco: con el servidor cerca el segundo toque llega como otro
     *       LEFT, y el DOUBLE_CLICK despues.</li>
     *   <li>Ningun clic de raton cuenta durante {@link #WINDOW_MS} tras abrir otra pantalla: el
     *       segundo toque cae en el cofre nuevo, en un hueco cualquiera.</li>
     *   <li>Teclas numericas, soltar, cambiar de mano...: pasan tal cual y no cuentan como clic
     *       atendido.</li>
     * </ul>
     *
     * @since API 5
     */
    public static final class RepeatedClicks {

        /**
         * Lo que pueden separarse los dos toques de un doble clic: el cliente usa 250 ms; el
         * resto es margen para la red.
         */
        public static final long WINDOW_MS = 350L;

        private int slot = -1;
        private long at;
        private boolean opened;
        private long openedAt;

        /**
         * Si el clic cuenta. Un clic que cuenta pasa a ser "el ultimo atendido".
         *
         * @param slot      el hueco en bruto (arriba y abajo no se confunden)
         * @param nowMillis el instante del clic
         */
        public synchronized boolean accept(int slot, ClickType click, long nowMillis) {
            if (click == ClickType.DOUBLE_CLICK) return false;
            if (!isMouse(click)) return true;
            if (opened && within(nowMillis - openedAt)) return false;
            if (slot == this.slot && within(nowMillis - at)) return false;
            this.slot = slot;
            this.at = nowMillis;
            return true;
        }

        /** Se abrio otra pantalla en este instante: lo que llegue enseguida es la cola del clic. */
        public synchronized void screenOpened(long nowMillis) {
            opened = true;
            openedAt = nowMillis;
        }

        private static boolean isMouse(ClickType click) {
            return switch (click) {
                case LEFT, RIGHT, SHIFT_LEFT, SHIFT_RIGHT, MIDDLE -> true;
                default -> false;
            };
        }

        private static boolean within(long since) {
            return since >= 0 && since < WINDOW_MS;
        }
    }
}
