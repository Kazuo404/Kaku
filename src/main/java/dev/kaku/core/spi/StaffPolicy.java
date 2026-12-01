package dev.kaku.core.spi;

import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;

import java.util.concurrent.CompletableFuture;

/**
 * Las reglas del staff que hay que respetar al actuar desde fuera del juego (el panel web, un bot):
 * quien ve a los ocultos y a quien se le puede sancionar. Lo ofrece quien tiene la moderacion.
 *
 * <p>Sin proveedor ({@link #NONE}) se niega todo: es lo seguro cuando no se puede comprobar.
 *
 * @since API 2
 */
public interface StaffPolicy {

    /** El que se usa cuando nadie ofrece el servicio. */
    StaffPolicy NONE = new StaffPolicy() {
    };

    /** Si {@code who} ve a los jugadores ocultos (vanish). La consola siempre los ve. */
    default boolean canSeeVanished(CommandSender who) {
        return false;
    }

    /**
     * Si un staff sin rango de por medio puede sancionar a {@code target}: false si el objetivo
     * es operador protegido o tiene el permiso {@code bypassPermission}. Desconectado, solo se
     * puede demostrar con LuckPerms; sin el, o si falla, se niega.
     */
    default CompletableFuture<Boolean> canAffect(OfflinePlayer target, String bypassPermission) {
        return CompletableFuture.completedFuture(false);
    }
}
