package dev.kaku.core.spi;

/**
 * Lo que el servidor le cuenta al panel web mientras pasa: lineas de chat que no salen de este
 * servidor y avisos de seguridad. Lo ofrece el panel mientras esta encendido; quien tiene algo
 * que contar lo pide a cada vez, nunca lo guarda.
 *
 * <p>Sin proveedor ({@link #NONE}) no hay panel y lo publicado se descarta. Se puede llamar desde
 * cualquier hilo.
 *
 * @since API 2
 */
public interface ActivityFeed {

    /** El que se usa cuando nadie ofrece el servicio. */
    ActivityFeed NONE = new ActivityFeed() {
    };

    /** Una linea de chat (del staff, o llegada de otro servidor de la red). */
    default void publishChat(String server, String channel, String player, String text) {
    }

    /** Un aviso de seguridad (XRAY, SPAM...). El panel decide cuales le interesan. */
    default void publishAlert(String type, String who, String detail) {
    }
}
