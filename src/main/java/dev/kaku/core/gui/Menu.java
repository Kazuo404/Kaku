package dev.kaku.core.gui;

import dev.kaku.core.Kaku;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;

/**
 * Un menu de inventario. Implementaciones definen titulo, tamano, contenido y que hacer al
 * hacer click. Se abre con {@link #open(Player, Menu)}.
 */
public interface Menu {

    Component title();

    default Component title(Player viewer) {
        return title();
    }

    /**
     * True si el menu enseña contenido AJENO tal cual esta (la copia de un cofre, un
     * inventario): su forma la decide ese contenido, no el diseño, asi que no se le pide
     * simetria ni se avisa de ella en el log.
     */
    default boolean mirrorsForeignContent() {
        return false;
    }

    /**
     * True (por defecto) si Kaku filtra los clics repetidos antes de repartirlos: la segunda mitad
     * de un doble clic ({@code DOUBLE_CLICK}), un segundo clic en el mismo hueco antes de
     * {@link MenuListener.RepeatedClicks#WINDOW_MS} y cualquier clic de raton en ese tiempo tras
     * abrir otra pantalla. Un menu que necesite clics rapidos a proposito (subir una cantidad o
     * un precio de uno en uno) devuelve false y recibe todos los clics tal cual.
     *
     * @since API 5
     */
    default boolean filtersRepeatedClicks() {
        return true;
    }

    /** Tamano en slots (multiplo de 9). */
    int size();

    /** Rellena el inventario para este espectador. */
    void build(Inventory inv, Player viewer);

    /** Reaccion a un click en un slot. */
    void onClick(Player player, int slot, ClickType click);

    /**
     * Reaccion a un click en el INVENTARIO PROPIO del jugador mientras este menu esta abierto
     * (el click ya llega cancelado: ningun item se mueve solo). Lo usan menus que "toman"
     * items del inventario, como la oferta de trueque del mercado. Por defecto, nada.
     */
    default void onClickBottom(Player player, int slot, ClickType click) {
    }

    // NOTA: los huecos se dejan VACIOS a proposito (sin panel de cristal de relleno).
    // Los jugadores de Bedrock (via Geyser) ven los menus como inventarios tactiles donde
    // cada item de relleno es ruido tocable; sin relleno la GUI queda limpia en ambas
    // plataformas. MenuListener cancela todo click/drag, asi que un hueco vacio no permite
    // meter items en la GUI.
    static void open(Player player, Menu menu) {
        MenuHolder holder = new MenuHolder(menu);
        Inventory inv = Bukkit.createInventory(holder, menu.size(),
                MenuTheme.inventoryTitle(menu.title(player)));
        holder.setInventory(inv);
        menu.build(inv, player);
        reportAsymmetry(menu, inv);
        player.openInventory(inv);
    }

    /** Clases ya avisadas: el aviso sale una vez por menu y arranque, no en cada apertura. */
    java.util.Set<String> REPORTED_ASYMMETRIC = java.util.concurrent.ConcurrentHashMap.newKeySet();

    /**
     * Todos los menus deben ser simetricos (KZ, 2026-10-04). Si alguno se abre torcido (por
     * permisos, datos o un cambio futuro), queda apuntado en el log con su clase y filas.
     */
    private static void reportAsymmetry(Menu menu, Inventory inv) {
        if (menu.mirrorsForeignContent()) return;
        try {
            boolean[] occupied = new boolean[inv.getSize()];
            for (int i = 0; i < occupied.length; i++) {
                var item = inv.getItem(i);
                occupied[i] = item != null && !item.getType().isAir();
            }
            var rows = MenuSymmetry.asymmetricRows(occupied);
            String name = menu.getClass().getName();
            if (rows.isEmpty() || !REPORTED_ASYMMETRIC.add(name + rows)) return;
            // El logger del core es el del plugin anfitrion (se lo pasa a Kaku.start).
            Kaku core = Kaku.get();
            if (core != null && core.logger() != null) {
                core.logger().info("[Menus] " + menu.getClass().getSimpleName()
                        + " is not symmetric on rows " + rows + " (please report this to the "
                        + ownerPluginOf(name) + " maintainer).");
            }
        } catch (RuntimeException ignored) {
            // un aviso nunca puede impedir abrir el menu
        }
    }

    /**
     * El plugin de la familia al que pertenece una clase (por su nombre completo), por su paquete
     * ({@code dev.kaku.<plugin>...}): "Matsuri", "Kanban"... El core es "Kaku". Fuera de la
     * familia, un texto neutro.
     */
    private static String ownerPluginOf(String name) {
        String prefix = "dev.kaku.";
        if (!name.startsWith(prefix)) return "plugin";
        int end = name.indexOf('.', prefix.length());
        if (end <= prefix.length()) return "plugin";
        String id = name.substring(prefix.length(), end);
        if (id.equals("core") || id.equals("boot")) return "Kaku";
        // Kizuna viaja dentro de Chatalyst.jar: quien lo mantiene es Chatalyst
        if (id.equals("kizuna")) return "Chatalyst";
        return Character.toUpperCase(id.charAt(0)) + id.substring(1);
    }
}
