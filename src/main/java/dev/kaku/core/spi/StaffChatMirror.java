package dev.kaku.core.spi;

/**
 * Refleja el chat de staff fuera del juego (hoy, en el canal de staff de Discord). Sin
 * proveedor el chat de staff se queda dentro del juego.
 */
@FunctionalInterface
public interface StaffChatMirror {

    /** El que se usa cuando nadie ofrece el servicio. */
    StaffChatMirror NONE = (sender, message) -> {
    };

    /** @param sender nombre mostrado de quien escribe; {@code message} en texto plano */
    void staffChat(String sender, String message);
}
