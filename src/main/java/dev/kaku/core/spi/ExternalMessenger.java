package dev.kaku.core.spi;

import java.util.function.Consumer;

/**
 * Mensajes privados a un usuario fuera del juego (hoy Discord). Lo ofrece quien tiene el bot y
 * lo usa el panel web para mandar el codigo de entrada.
 *
 * <p>Sin proveedor ({@link #NONE}) no esta listo y nada se entrega.
 *
 * @since API 2
 */
public interface ExternalMessenger {

    /** El que se usa cuando nadie ofrece el servicio. */
    ExternalMessenger NONE = new ExternalMessenger() {
    };

    /** Si se puede mandar mensajes ahora mismo. */
    default boolean ready() {
        return false;
    }

    /**
     * Manda un mensaje privado.
     *
     * @param delivered se llama con si se pudo entregar (puede ser desde otro hilo); admite null
     */
    default void directMessage(String externalUserId, String text, Consumer<Boolean> delivered) {
        if (delivered != null) delivered.accept(false);
    }
}
