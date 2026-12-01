package dev.kaku.core.util;

import dev.kaku.core.Kaku;
import dev.kaku.core.spi.NametagControl;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.plugin.Plugin;

import java.util.concurrent.CompletableFuture;

/**
 * Teletransportar a un jugador sin que lo frenen los carteles de nametag montados en el.
 *
 * <p>El nametag fancy de Kanban va montado como pasajero. El servidor rechaza teletransportar a
 * otro mundo a un jugador con pasajeros (en Paper 1.21.1-1.21.8, a cualquier sitio): devuelve
 * false ANTES de lanzar PlayerTeleportEvent, asi que nadie puede soltar el cartel a tiempo y el
 * jugador se queda donde estaba sin aviso. Aqui se sueltan primero
 * ({@link NametagControl#detachForTeleport}) y, si el teletransporte no sale, se reponen.
 */
public final class Teleports {

    private Teleports() {
    }

    /**
     * Como {@code player.teleportAsync(to, cause)}, soltando antes los carteles montados. Se puede
     * llamar desde cualquier hilo: lo de la entidad corre en el suyo.
     *
     * @return true si el jugador llego; false si se cancelo, fallo o el jugador ya no esta
     */
    public static CompletableFuture<Boolean> teleportAsync(Plugin plugin, Player player, Location to,
                                                           PlayerTeleportEvent.TeleportCause cause) {
        NametagControl nametags = nametags();
        try {
            if (plugin.getServer().isOwnedByCurrentRegion(player)) {
                return onOwnThread(nametags, player, to, cause);
            }
            CompletableFuture<Boolean> result = new CompletableFuture<>();
            var scheduled = player.getScheduler().run(plugin,
                    task -> onOwnThread(nametags, player, to, cause).whenComplete((ok, err) ->
                            result.complete(err == null && Boolean.TRUE.equals(ok))),
                    () -> result.complete(false));
            if (scheduled == null) result.complete(false);
            return result;
        } catch (RuntimeException rejected) {
            // plugin apagandose o jugador ya retirado
            return CompletableFuture.completedFuture(false);
        }
    }

    /** En el hilo del jugador: soltar, teletransportar y reponer los carteles si no salio. */
    static CompletableFuture<Boolean> onOwnThread(NametagControl nametags, Player player, Location to,
                                                  PlayerTeleportEvent.TeleportCause cause) {
        try {
            nametags.detachForTeleport(player);
        } catch (RuntimeException broken) {
            // un proveedor roto no puede impedir el teletransporte
        }
        CompletableFuture<Boolean> attempt;
        try {
            attempt = player.teleportAsync(to, cause);
        } catch (RuntimeException failed) {
            attempt = CompletableFuture.failedFuture(failed);
        }
        return attempt.handle((ok, err) -> {
            boolean moved = err == null && Boolean.TRUE.equals(ok);
            // Sin teletransporte no hay PlayerTeleportEvent que los reponga: se piden aqui.
            if (!moved) {
                try {
                    nametags.refresh(player);
                } catch (RuntimeException ignored) {
                }
            }
            return moved;
        });
    }

    private static NametagControl nametags() {
        Kaku kaku = Kaku.get();
        return kaku == null ? NametagControl.NONE
                : kaku.services().get(NametagControl.class, NametagControl.NONE);
    }
}
