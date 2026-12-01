package dev.kaku.core.util;

import org.bukkit.event.Event;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;

/** Lectura correcta de un {@link PlayerInteractEvent}, cuyo "cancelado" engaña con el aire. */
public final class Interactions {

    private Interactions() {
    }

    /**
     * Si OTRO plugin ya nego esta interaccion.
     *
     * <p>No vale {@code ignoreCancelled = true}: un clic al AIRE llega siempre como cancelado
     * (Bukkit lo deriva de "no hay bloque que usar"), asi que un manejador que ignora los
     * cancelados nunca ve a nadie usar un objeto apuntando al cielo. Con eso las cajas de
     * regalo y los vales solo funcionaban mirando a un bloque, y un jugador congelado podia
     * lanzar perlas o beber pociones con solo levantar la vista. En el aire lo que cuenta es si
     * se nego el USO DEL OBJETO; contra un bloque, la cancelacion de siempre.
     */
    public static boolean deniedByOther(PlayerInteractEvent event) {
        Action action = event.getAction();
        if (action == Action.RIGHT_CLICK_AIR || action == Action.LEFT_CLICK_AIR) {
            return event.useItemInHand() == Event.Result.DENY;
        }
        return event.isCancelled();
    }
}
