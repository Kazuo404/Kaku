package dev.kaku.core.spi;

import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Quien esta en cada servidor de la red y los directorios del staff: la presencia de jugadores y
 * de staff que los servidores se mandan por la red ({@link NetworkBus}) y los menus para verla y
 * saltar a otro servidor. Lo publica la moderacion (Mamori); el chat, que lleva la red, lo pasa
 * tal cual por su {@link NetworkPresence} a quien lo pida (el panel web, el congelado).
 *
 * <p>Sin proveedor ({@link #NONE}) no se sabe nada de los demas servidores: nadie aparece, la
 * presencia no es fiable ({@link #presenceKnown} false) y no hay directorio que abrir.
 *
 * @since API 5
 */
public interface NetworkDirectory {

    /** El que se usa cuando nadie ofrece el servicio. */
    NetworkDirectory NONE = new NetworkDirectory() {
    };

    /** Los jugadores vistos en los demas servidores (y en este), para el panel web. */
    default List<NetworkPresence.RemotePlayer> remotePlayers() {
        return List.of();
    }

    /** Ver {@link NetworkPresence#presenceKnown()}. */
    default boolean presenceKnown() {
        return false;
    }

    /** Ver {@link NetworkPresence#presenceRevision(UUID)}. */
    default long presenceRevision(UUID player) {
        return 0L;
    }

    /** Ver {@link NetworkPresence#presentOnNetwork(UUID, long)}. */
    default boolean presentOnNetwork(UUID player, long sinceRevision) {
        return false;
    }

    /** Ver {@link NetworkPresence#staffDirectoryAvailable(Player)}. */
    default boolean staffDirectoryAvailable(Player viewer) {
        return false;
    }

    /** Ver {@link NetworkPresence#openStaffDirectory(Player)}. */
    default boolean openStaffDirectory(Player viewer) {
        return false;
    }

    /** Ver {@link NetworkPresence#playerDirectoryAvailable(Player)}. */
    default boolean playerDirectoryAvailable(Player viewer) {
        return false;
    }

    /** Ver {@link NetworkPresence#playersPerServer(Player)}. */
    default Map<String, Integer> playersPerServer(Player viewer) {
        return Map.of();
    }

    /** Ver {@link NetworkPresence#openPlayerDirectory(Player, Consumer)}. */
    default boolean openPlayerDirectory(Player viewer, Consumer<Player> back) {
        return false;
    }
}
