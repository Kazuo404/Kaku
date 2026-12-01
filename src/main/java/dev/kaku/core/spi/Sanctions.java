package dev.kaku.core.spi;

import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.Optional;
import java.util.UUID;

/**
 * Lo que el filtro del chat le pide a la moderacion: sumar puntos de aviso cuando una regla o una
 * palabrota salta, silenciar al que hace spam y saber si alguien puede hablar. Lo ofrece quien
 * lleva las sanciones (hoy Chatalyst, mas adelante Mamori); lo usan las reglas, el antispam, el
 * filtro de palabrotas, el chat publico, los privados, el correo y los canales.
 *
 * <p>Lo de solo lectura que ya ensena {@link SpeechControl} (el silencio de cada uno, los puntos
 * acumulados) se pide alli; aqui va lo que ACTUA o lo que necesita al jugador conectado.
 *
 * <p>Sin proveedor ({@link #NONE}) el chat sigue filtrando y censurando, pero nadie suma puntos ni
 * queda silenciado: no hay moderacion que los guarde.
 *
 * @since API 5
 */
public interface Sanctions {

    /** El que se usa cuando nadie ofrece el servicio: no sanciona y nadie esta silenciado. */
    Sanctions NONE = new Sanctions() {
    };

    // ---- puntos de aviso ---------------------------------------------------------------------

    /** Si los puntos de aviso estan encendidos ({@code Warning_Points.Enabled}). */
    default boolean warningPointsEnabled() {
        return false;
    }

    /**
     * Suma puntos al jugador y dispara lo que toque (los umbrales y la escalada a baneo).
     *
     * @return los puntos con los que queda, o -1 si no se pudieron guardar
     */
    default int addWarningPoints(Player player, int points) {
        return 0;
    }

    /** Los puntos que tiene ahora el jugador (con el decaimiento aplicado). */
    default int warningPoints(Player player) {
        return 0;
    }

    /** El primer umbral por encima de {@code points}, o -1 si ya no queda ninguno (o no hay puntos). */
    default int nextWarningThreshold(int points) {
        return -1;
    }

    // ---- silencios ---------------------------------------------------------------------------

    /**
     * Silencia a {@code target} durante {@code durationMillis} (el silencio automatico del
     * antispam).
     *
     * @return true si quedo silenciado
     */
    default boolean mute(OfflinePlayer target, long durationMillis, String reason, String by) {
        return false;
    }

    /**
     * Lo que le impide hablar en publico: su silencio propio o, si no hay, el de otro plugin
     * instalado (Essentials...). Sin mirar la exencion de los operadores.
     */
    default Optional<SpeechControl.MuteView> blockingMute(UUID player) {
        return Optional.empty();
    }

    /**
     * El silencio que se aplica a lo que el jugador DICE por un comando ({@code /channel send},
     * {@code /sc}), con la misma exencion de OP que el chat; vacio si puede hablar. Quien lo use
     * debe mirar {@code soft}: un silencio en la sombra no se corta ni se avisa.
     */
    default Optional<SpeechControl.MuteView> speechMute(Player player) {
        return Optional.empty();
    }

    /**
     * Si el jugador tiene un silencio normal, se lo dice con el mensaje de siempre y devuelve
     * true. Un silencio en la sombra devuelve false: nunca se delata al silenciado.
     */
    default boolean notifyIfMuted(Player player) {
        return false;
    }

    /**
     * Quien sigue viendo lo que dice alguien silenciado en la sombra: el mismo, los operadores y
     * el staff que espia. Sin moderacion no hay silencios en la sombra: todos lo ven.
     */
    default boolean seesShadowMuted(Player viewer, UUID sender) {
        return true;
    }

    /**
     * Si un silenciado tampoco puede mandar correo ({@code Mute.Block_Mail}). El correo lo mira
     * en su unico punto de envio; un silencio en la sombra nunca cuenta.
     */
    default boolean blocksMail() {
        return true;
    }
}
