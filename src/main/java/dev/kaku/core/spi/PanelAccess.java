package dev.kaku.core.spi;

import org.bukkit.entity.Player;

/**
 * La entrada al panel web desde los comandos del juego ({@code /chatalyst panel}, {@code panelcode}).
 * Lo ofrece el panel (este o apagado: {@link #running()} lo dice) y lo usa quien tiene el comando.
 *
 * <p>Sin proveedor ({@link #NONE}) no hay panel instalado: no corre y no responde a nada.
 *
 * @since API 2
 */
public interface PanelAccess {

    /** El que se usa cuando nadie ofrece el servicio. */
    PanelAccess NONE = new PanelAccess() {
    };

    /** Si el panel esta escuchando ahora mismo. */
    default boolean running() {
        return false;
    }

    /** Da al jugador un codigo de un solo uso para entrar (o le dice por que no puede). */
    default void issueCode(Player player) {
    }

    /** Cierra las sesiones del panel de ese jugador y se lo dice. */
    default void signOut(Player player) {
    }

    /** Desde la consola: deja en el log el codigo para la cuenta vinculada a ese Discord. */
    default void codeForDiscord(String discordId) {
    }

    /** Relee la config del panel ({@code /chatalyst reload}) sin soltar el puerto si no hace falta. */
    default void reload() {
    }
}
