package dev.kaku.core.spi;

import org.bukkit.entity.Player;

import java.util.function.Consumer;

/**
 * El modo espia del staff ({@code /spy}): quien lo lleva encendido ve los privados, los comandos,
 * los carteles... y tambien lo que avisa la moderacion (peleas, cofres). Lo ofrece quien lleva los
 * mensajes privados (Chatalyst); lo usan el panel del staff (el boton del espia) y los avisos de
 * combate y de contenedores, que se reparten a los espias.
 *
 * <p>Sin proveedor ({@link #NONE}) nadie espia: el boton no sale y los avisos no se reparten.
 *
 * @since API 5
 */
public interface PrivateSpy {

    /** El que se usa cuando nadie ofrece el servicio: nadie espia. */
    PrivateSpy NONE = new PrivateSpy() {
    };

    /** Si el jugador puede espiar algo (cualquier tipo); decide si el panel le ensena el boton. */
    default boolean canSpyAny(Player player) {
        return false;
    }

    /** Si puede espiar ese tipo ({@code "combat"}, {@code "container"}, {@code "pm"}...). */
    default boolean canSpy(Player player, String kind) {
        return false;
    }

    /** Si lleva el espia encendido ahora. */
    default boolean isSpying(Player player) {
        return false;
    }

    /**
     * Si al espia le toca lo de ese jugador: sin jugadores elegidos ve a todos; con una lista,
     * solo a los de la lista.
     */
    default boolean watches(Player spy, String playerName) {
        return false;
    }

    /** A cuantos jugadores concretos sigue (0 = a todos). */
    default int watchedPlayers(Player spy) {
        return 0;
    }

    /**
     * Enciende o apaga el espia.
     *
     * @return como queda (true = encendido)
     */
    default boolean toggle(Player spy) {
        return false;
    }

    /**
     * Abre el menu del espia.
     *
     * @param back a donde vuelve el boton de atras, o null si no tiene
     * @return false si no hay menu que abrir
     */
    default boolean openMenu(Player viewer, Consumer<Player> back) {
        return false;
    }

    /**
     * Vigila a ese jugador, o deja de vigilarlo si ya lo hacia (el boton del espia en la ficha de
     * un jugador). El aviso al espia lo da quien lleva el espia, con sus textos.
     *
     * @param shownName el nombre con el que se le nombra en el aviso
     * @return false si no hay espia o {@code spy} no puede espiar
     */
    default boolean toggleTarget(Player spy, String playerName, String shownName) {
        return false;
    }
}
