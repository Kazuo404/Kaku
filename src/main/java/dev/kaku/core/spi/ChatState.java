package dev.kaku.core.spi;

/**
 * El estado del chat que imponen sus comandos ({@code /chatlock}, {@code /slowmode}). Lo ofrece
 * quien lleva el chat (Chatalyst); lo leen la moderacion (que lo ensena en su panel y en el
 * contrato {@link SpeechControl}) y el panel web.
 *
 * <p>Sin proveedor ({@link #NONE}) el chat no esta bloqueado ni va lento: no hay chat que lo haga.
 *
 * @since API 5
 */
public interface ChatState {

    /** El que se usa cuando nadie ofrece el servicio. */
    ChatState NONE = new ChatState() {
    };

    /** Si el chat esta bloqueado para todos ({@code /chatlock}). */
    default boolean chatLocked() {
        return false;
    }

    /**
     * Bloquea o desbloquea el chat (el boton del panel del staff).
     *
     * @return false si no hay chat que bloquear
     */
    default boolean setChatLocked(boolean locked) {
        return false;
    }

    /** Segundos entre mensajes impuestos con {@code /slowmode}; 0 si no hay modo lento. */
    default int slowmodeSeconds() {
        return 0;
    }
}
