package dev.kaku.core.spi;

import org.bukkit.OfflinePlayer;

import java.util.Optional;
import java.util.UUID;

/**
 * Lo que el CHAT engancha a un silencio que lleva la moderacion: los silencios de otros plugins
 * instalados (LiteBans, Essentials...: {@code External_Mutes}), el chat de voz
 * ({@code Voice}), el evento publico de la API de Chatalyst ({@code PlayerMuteEvent}, que otro
 * plugin puede cancelar) y el correo que se esta escribiendo en un libro.
 *
 * <p>Lo ofrece Chatalyst (que tiene esas integraciones y su config) y lo usa quien lleva los
 * silencios (Mamori). Sin proveedor ({@link #NONE}) no hay silencios ajenos, la voz no se toca,
 * nadie veta un silencio y nadie escribe correo: la moderacion funciona igual, sola.
 *
 * @since API 5
 */
public interface MuteHooks {

    /** El que se usa cuando nadie ofrece el servicio: sin integraciones. */
    MuteHooks NONE = new MuteHooks() {
    };

    /**
     * El silencio que otro plugin instalado le tiene puesto al jugador (se consulta en segundo
     * plano cada pocos segundos: esto lee la copia, nunca bloquea), o vacio.
     */
    default Optional<SpeechControl.MuteView> externalMute(UUID player) {
        return Optional.empty();
    }

    /** Silencia tambien su voz (Simple Voice Chat, Plasmo Voice), si esta integrada. */
    default void voiceMute(OfflinePlayer player, long durationMillis, String reason, String by) {
    }

    /** Le devuelve la voz, si esta integrada. */
    default void voiceUnmute(OfflinePlayer player) {
    }

    /**
     * Si otro plugin deja poner este silencio (el evento de la API de Chatalyst, cancelable). Se
     * llama ANTES de guardarlo.
     *
     * @param untilMillis cuando termina (epoch ms), o -1 si es permanente
     * @param soft        si es un silencio en la sombra
     * @return false si alguien lo cancelo
     */
    default boolean allowMute(UUID target, long untilMillis, String reason, String by, boolean soft) {
        return true;
    }

    /**
     * Si el jugador esta escribiendo un correo en un libro: el silencio no le corta el libro, ya
     * que el correo tiene su propio control ({@code Mute.Block_Mail}) al enviarse.
     */
    default boolean composingMailBook(UUID player) {
        return false;
    }
}
