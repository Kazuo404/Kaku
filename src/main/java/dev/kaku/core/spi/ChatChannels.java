package dev.kaku.core.spi;

import org.bukkit.entity.Player;

import java.util.Optional;

/**
 * Los canales de chat, de solo lectura. Lo ofrece quien los gestiona (hoy Chatalyst) y lo lee el
 * panel web para ensenar a cada staff solo los canales que podria leer dentro del juego.
 *
 * <p>Sin proveedor ({@link #NONE}) no hay canales: todo cae en {@code global} y nada tiene permiso.
 *
 * @since API 2
 */
public interface ChatChannels {

    /** El que se usa cuando nadie ofrece el servicio. */
    ChatChannels NONE = new ChatChannels() {
    };

    /** El canal por el que salio el ultimo mensaje del jugador, o vacio si no fue por un canal. */
    default String lastDelivered(Player player) {
        return "";
    }

    /**
     * El permiso que exige leer ese canal. Vacio si cualquiera puede (o si el canal no existe).
     */
    default Optional<String> readPermission(String channel) {
        return Optional.empty();
    }

    /**
     * Si ese canal existe y es el GLOBAL (el que lee todo el mundo). Es lo que decide si un
     * puente externo (Discord) puede soltar ahi su texto sin mas: ante la duda es false, nunca
     * se filtra un canal privado.
     */
    default boolean isGlobal(String channel) {
        return false;
    }

    /**
     * Entrega {@code line} a quienes escuchan ese canal (y a la consola). Es lo que usa un puente
     * externo para meter en el juego lo que llega de fuera sin conocer a los jugadores.
     *
     * @return false si el canal no existe (no se entrego nada)
     */
    default boolean deliver(String channel, net.kyori.adventure.text.Component line) {
        return false;
    }

    /**
     * Devuelve al jugador al canal por defecto para escribir (al cerrar una conversacion privada
     * de soporte, por ejemplo, para que su siguiente mensaje no vaya a un canal de paso).
     *
     * @return false si no hay canales o no hay canal por defecto
     * @since API 5
     */
    default boolean resetWriteChannel(Player player) {
        return false;
    }
}
