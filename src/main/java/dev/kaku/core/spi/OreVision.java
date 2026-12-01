package dev.kaku.core.spi;

import org.bukkit.entity.Player;

/**
 * La vision de menas del staff ({@code /xray}): contornos brillantes de las menas elegidas que
 * solo ve quien la lleva. La ofrece la deteccion (Mamori); la usan el panel del staff y el kit del
 * modo staff, que ponen su boton y la apagan al salir del modo.
 *
 * <p>Sin proveedor ({@link #NONE}) no hay vision: el boton no sale y apagarla no hace nada. Los
 * botones abren el comando {@code /xray} del proveedor, que comprueba sus propios permisos.
 *
 * @since API 5
 */
public interface OreVision {

    /** El que se usa cuando nadie ofrece el servicio: sin vision. */
    OreVision NONE = new OreVision() {
    };

    /** Si tiene sentido ofrecerle la vision a este staff (encendida en la config y con permiso). */
    default boolean available(Player staff) {
        return false;
    }

    /** Si la lleva encendida ahora (para pintar el estado del boton). */
    default boolean watching(Player staff) {
        return false;
    }

    /** La apaga (al salir del modo staff). En el hilo del jugador. */
    default void stop(Player staff) {
    }

    /**
     * El comando con el que se maneja, con su prefijo de plugin ({@code "mamori:xray"}): el boton
     * del panel le anade {@code menu}, {@code suspects} o {@code toggle}. Null si no hay.
     */
    default String command() {
        return null;
    }
}
