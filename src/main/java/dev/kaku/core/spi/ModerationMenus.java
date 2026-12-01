package dev.kaku.core.spi;

import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.function.Consumer;

/**
 * Los menus del staff para moderar a un jugador sin escribir comandos: el de gestion si sigue
 * conectado (y el staff puede verlo) y el de sin conexion si no, cuyo congelado o baneo le espera
 * en su proxima entrada. Lo ofrece el nucleo del staff (la suite de {@code /staff}); lo usan los
 * reportes (el boton "moderar" de un reporte).
 *
 * <p>Sin proveedor ({@link #NONE}) no hay menus: el boton no sale.
 *
 * @since API 5
 */
public interface ModerationMenus {

    /** El que se usa cuando nadie ofrece el servicio: sin menus. */
    ModerationMenus NONE = new ModerationMenus() {
    };

    /** Si este staff puede moderar desde un menu (la suite encendida y con permiso de congelar o banear). */
    default boolean canModerate(Player staff) {
        return false;
    }

    /**
     * Abre el menu que toque para {@code target}.
     *
     * @param shownName el nombre con el que el staff lo conoce (el del reporte)
     * @param back      a donde vuelve el boton de atras del menu sin conexion, o null
     * @return false si no hay menu que abrir (la suite esta apagada)
     */
    default boolean open(Player staff, OfflinePlayer target, String shownName, Consumer<Player> back) {
        return false;
    }

    /**
     * Abre el panel del staff ({@code /staff}) a quien pueda verlo (el boton del menu de
     * administracion del chat).
     *
     * @return false si no hay panel (sin la suite) o {@code staff} no puede abrirlo
     * @since API 5
     */
    default boolean openDashboard(Player staff) {
        return false;
    }
}
