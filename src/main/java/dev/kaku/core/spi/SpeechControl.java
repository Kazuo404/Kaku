package dev.kaku.core.spi;

import java.util.Optional;
import java.util.UUID;

/**
 * Silencios y puntos de aviso de los jugadores. Lo ofrece quien tiene la moderacion del chat
 * (hoy Chatalyst) y lo lee el panel web; todo lo que devuelve es de solo lectura.
 *
 * <p>Sin proveedor ({@link #NONE}) nadie esta silenciado y nadie tiene puntos: el panel ensena
 * ceros en vez de fallar.
 *
 * @since API 2
 */
public interface SpeechControl {

    /** El que se usa cuando nadie ofrece el servicio. */
    SpeechControl NONE = new SpeechControl() {
    };

    /**
     * Un silencio activo.
     *
     * @param untilMillis cuando termina (epoch ms), o {@code TimeUtil.PERMANENT} (-1) si es permanente
     * @param staff       nombre de quien lo puso
     * @param soft        si es un silencio en la sombra
     */
    record MuteView(long untilMillis, String reason, String staff, boolean soft) {
    }

    /** El silencio activo de ese jugador, si lo tiene. */
    default Optional<MuteView> mute(UUID player) {
        return Optional.empty();
    }

    default boolean isMuted(UUID player) {
        return mute(player).isPresent();
    }

    /** Cuantos silencios activos hay ahora mismo. */
    default int activeMutes() {
        return 0;
    }

    /** Si el jugador tiene un silencio en la sombra (lo ve el, nadie mas). */
    default boolean isSoftMuted(UUID player) {
        return mute(player).map(MuteView::soft).orElse(false);
    }

    /** Si el chat esta bloqueado para todos ({@code /chatlock}). */
    default boolean chatLocked() {
        return false;
    }

    /**
     * Todos los silencios activos ahora mismo, por jugador. Es una lectura entera: quien la pide
     * la usa enseguida y no la guarda.
     */
    default java.util.Map<UUID, MuteView> muteSnapshot() {
        return java.util.Map.of();
    }

    /** Puntos de aviso acumulados por el jugador. */
    default int warningPoints(UUID player) {
        return 0;
    }
}
