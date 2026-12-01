package dev.kaku.core.spi;

import java.util.List;
import java.util.UUID;

/**
 * Quien esta en la red de servidores y como se llama este. Lo ofrece quien tiene la capa de red
 * (hoy Chatalyst, con su proxy) y lo lee el panel web.
 *
 * <p>Sin proveedor ({@link #NONE}) no hay proxy, no hay otros jugadores y el servidor no tiene
 * nombre.
 *
 * @since API 2
 */
public interface NetworkPresence {

    /** El que se usa cuando nadie ofrece el servicio. */
    NetworkPresence NONE = new NetworkPresence() {
    };

    /** Un jugador conectado a OTRO servidor de la red. */
    record RemotePlayer(UUID id, String name, String rank, String server, String world, int ping,
                        boolean afk) {
    }

    /** El nombre de este servidor en la red, o vacio si no se ha definido. */
    default String serverId() {
        return "";
    }

    /** Si la red entre servidores esta encendida. */
    default boolean proxyEnabled() {
        return false;
    }

    /** Los jugadores de los demas servidores (los ocultos no salen). */
    default List<RemotePlayer> remotePlayers() {
        return List.of();
    }

    /**
     * Los servidores de la red que se conocen ahora (por su nombre), este incluido si ya se sabe.
     *
     * @since API 5
     */
    default List<String> knownServers() {
        return List.of();
    }

    /**
     * Pide a la red que vuelva a contar quien esta en cada servidor (un menu que se abre lo pide
     * para no ensenar datos viejos). Sin red no hace nada.
     *
     * @since API 5
     */
    default void requestRefresh() {
    }

    // ---- presencia de un jugador concreto (el congelado que se desconecta) -------------------

    /**
     * Si la presencia de la red es fiable ahora mismo: el directorio esta en marcha. Si no lo
     * esta, "no aparece en la red" no significa nada y quien decide un castigo con ello espera.
     *
     * @since API 5
     */
    default boolean presenceKnown() {
        return false;
    }

    /**
     * Un numero que crece cada vez que el jugador vuelve a aparecer en la red. Se guarda al
     * desconectarse y se compara despues con {@link #presentOnNetwork}.
     *
     * @since API 5
     */
    default long presenceRevision(UUID player) {
        return 0L;
    }

    /**
     * Si el jugador esta ahora en otro servidor de la red, o volvio a aparecer despues de
     * {@code sinceRevision} (cambio de servidor en vez de irse).
     *
     * @since API 5
     */
    default boolean presentOnNetwork(UUID player, long sinceRevision) {
        return false;
    }

    // ---- los directorios del staff y de jugadores de la red ----------------------------------

    /**
     * Si {@code viewer} puede abrir el directorio del staff de toda la red.
     *
     * @since API 5
     */
    default boolean staffDirectoryAvailable(org.bukkit.entity.Player viewer) {
        return false;
    }

    /**
     * Abre el directorio del staff de la red (quien esta, en que servidor; clic para ir).
     *
     * @return false si no hay directorio o {@code viewer} no puede verlo
     * @since API 5
     */
    default boolean openStaffDirectory(org.bukkit.entity.Player viewer) {
        return false;
    }

    /**
     * Si {@code viewer} puede abrir el directorio de jugadores de toda la red.
     *
     * @since API 5
     */
    default boolean playerDirectoryAvailable(org.bukkit.entity.Player viewer) {
        return false;
    }

    /**
     * Cuantos jugadores hay en cada servidor de la red, tal como los ve {@code viewer} (sin los
     * ocultos que no puede ver), en el orden en que se ensenan.
     *
     * @since API 5
     */
    default java.util.Map<String, Integer> playersPerServer(org.bukkit.entity.Player viewer) {
        return java.util.Map.of();
    }

    /**
     * Abre el directorio de jugadores de la red (servidores, y en cada uno sus jugadores).
     *
     * @param back a donde vuelve el boton de atras, o null para el de siempre
     * @return false si no hay directorio o {@code viewer} no puede verlo
     * @since API 5
     */
    default boolean openPlayerDirectory(org.bukkit.entity.Player viewer,
                                        java.util.function.Consumer<org.bukkit.entity.Player> back) {
        return false;
    }
}
