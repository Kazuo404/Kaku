package dev.kaku.core.spi;

import org.bukkit.entity.Player;

import java.util.UUID;
import java.util.function.Consumer;

/**
 * Lo que la ficha de un jugador de OTRO plugin puede ofrecer del chat: si hay mensajes
 * privados (el boton "mandarle un mensaje") y los colores de su apodo y de su chat, que el staff
 * puede cambiarle. Lo ofrece Chatalyst; lo usa la ficha de gestion de Mamori.
 *
 * <p>Sin proveedor ({@link #NONE}) no hay privados ni colores: esos botones no salen.
 *
 * @since API 5
 */
public interface ChatProfiles {

    /** El que se usa cuando nadie ofrece el servicio: sin chat. */
    ChatProfiles NONE = new ChatProfiles() {
    };

    /** Si los mensajes privados ({@code /msg}) estan encendidos. */
    default boolean privateMessagesEnabled() {
        return false;
    }

    /**
     * Abre la paleta de colores del apodo ({@code nick}) o del chat de {@code target}.
     *
     * @param targetName el nombre con el que el staff lo ve
     * @param back       a donde vuelve el boton de atras, o null
     * @return false si no hay paleta o {@code staff} no puede cambiarle el color
     */
    default boolean openColorPalette(Player staff, UUID target, String targetName, boolean nick,
                                     Consumer<Player> back) {
        return false;
    }
}
