package dev.kaku.core.spi;

import org.bukkit.entity.Player;

/**
 * Lo que el chat del juego exige a un texto que le llega de FUERA (un puente de Discord): el
 * filtro de insultos, las reglas del chat y el registro. Lo ofrece quien tiene el chat (hoy
 * Chatalyst); lo usa quien trae mensajes de otro sitio para que no se salten lo que se aplicaria
 * si los hubiera escrito un jugador dentro.
 *
 * <p>Sin proveedor ({@link #NONE}) no hay filtro ni reglas ni registro: el texto pasa tal cual.
 *
 * @since API 2
 */
public interface ChatIntake {

    /** El que se usa cuando nadie ofrece el servicio. */
    ChatIntake NONE = new ChatIntake() {
    };

    /**
     * Resultado del filtro de insultos.
     *
     * @param denied si el mensaje se tira entero
     * @param text   el texto a usar (censurado si hubo coincidencia y no se tira)
     */
    record Screened(boolean denied, String text) {
    }

    /**
     * Resultado de las reglas del chat.
     *
     * @param cancelled si una regla impide el mensaje
     * @param text      el texto ya modificado por las reglas
     */
    record Ruling(boolean cancelled, String text) {
    }

    /**
     * Lo mismo para lo que dice un jugador del juego fuera del chat normal (el canal de revision
     * de un congelado): respeta su permiso para saltarse el filtro, le avisa con el mensaje del
     * filtro y lo apunta con su nombre. No suma puntos de aviso.
     *
     * @since API 5
     */
    default Screened screenSwear(Player speaker, String text) {
        return screenSwear(speaker.getName(), text);
    }

    /** Pasa el texto por el filtro de insultos (y lo apunta en el registro si coincide). */
    default Screened screenSwear(String author, String text) {
        return new Screened(false, text);
    }

    /** Si hay reglas del chat que aplicar. */
    default boolean rulesEnabled() {
        return false;
    }

    /**
     * Aplica las reglas del chat como si {@code player} escribiera {@code text} desde Discord.
     * Se llama en el hilo del jugador; puede lanzar {@link RuntimeException}.
     */
    default Ruling checkRules(Player player, String text) {
        return new Ruling(false, text);
    }

    /** Apunta en el registro del servidor un mensaje que entra desde Discord (si el registro lo pide). */
    default void logDiscord(String author, String text) {
    }
}
