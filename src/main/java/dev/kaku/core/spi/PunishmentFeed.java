package dev.kaku.core.spi;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Baneos, congelados, historial de sanciones y notas del staff, de solo lectura. Lo ofrece quien
 * tiene la moderacion (hoy Chatalyst) y lo lee el panel web.
 *
 * <p>Sin proveedor ({@link #NONE}) todo viene vacio y {@link #available()} es false: el panel
 * oculta lo que depende de esto en lugar de fallar.
 *
 * @since API 2
 */
public interface PunishmentFeed {

    /** El que se usa cuando nadie ofrece el servicio. */
    PunishmentFeed NONE = new PunishmentFeed() {
    };

    /**
     * Un baneo activo.
     *
     * @param untilMillis cuando termina (epoch ms), o {@code TimeUtil.PERMANENT} (-1)
     */
    record BanView(long untilMillis, String reason, String staff) {
    }

    /** Una fila del historial de sanciones de un jugador. */
    record HistoryEntryView(long id, long timeMillis, String type, String staff, String detail) {
    }

    /** Una nota del staff sobre un jugador. */
    record NoteView(long timeMillis, String staff, String text) {
    }

    /** Si la moderacion esta encendida y el historial se puede leer. */
    default boolean available() {
        return false;
    }

    /** El baneo activo de ese jugador, si lo tiene. */
    default Optional<BanView> ban(UUID player) {
        return Optional.empty();
    }

    /** Cuantos baneos activos hay ahora mismo. */
    default int activeBans() {
        return 0;
    }

    default boolean isFrozen(UUID player) {
        return false;
    }

    /** El historial de un jugador, en el orden en que se guardo. */
    default List<HistoryEntryView> history(UUID player) {
        return List.of();
    }

    /** El historial de todos los jugadores. Es una lectura entera: quien la pide la guarda un rato. */
    default Map<UUID, List<HistoryEntryView>> allHistory() {
        return Map.of();
    }

    default List<NoteView> notes(UUID player) {
        return List.of();
    }

    /** Todos los baneos activos, por jugador. Lectura entera: se usa enseguida y no se guarda. */
    default Map<UUID, BanView> banSnapshot() {
        return Map.of();
    }

    /** Los jugadores congelados ahora mismo. */
    default java.util.Set<UUID> frozenSnapshot() {
        return java.util.Set.of();
    }

    /**
     * Quien quiere enterarse en cuanto se sanciona o se levanta una sancion (un espejo en Discord,
     * por ejemplo). Todos los metodos traen un cuerpo vacio: se sobreescribe solo lo que interesa.
     * Se llaman desde el hilo que sanciona, que puede ser cualquiera: nada que bloquee.
     */
    interface Observer {
        /** @param until cuando termina (epoch ms), o {@code TimeUtil.PERMANENT} */
        default void onBanned(UUID target, long until, String reason, String staff) {
        }

        default void onUnbanned(UUID target) {
        }

        /** @param until cuando termina (epoch ms), o {@code TimeUtil.PERMANENT} */
        default void onMuted(UUID target, long until) {
        }

        default void onUnmuted(UUID target) {
        }

        default void onFrozen(UUID target) {
        }

        default void onUnfrozen(UUID target) {
        }
    }

    /** Se suscribe a las sanciones. Cerrar lo devuelto lo da de baja. Sin proveedor no hace nada. */
    default AutoCloseable observe(Observer observer) {
        return () -> {
        };
    }

    /**
     * Banea para siempre a {@code target} porque le han baneado desde fuera del juego (Discord):
     * guarda el baneo, lo apunta en el historial, cierra su congelado y lo expulsa si esta
     * dentro. BLOQUEA esperando al almacen: llamarlo fuera de los hilos de tick.
     *
     * @param actor quien consta como autor
     * @return true si se puso; false si ya estaba baneado o no hay moderacion
     */
    default boolean applyExternalBan(UUID target, String reason, String actor) {
        return false;
    }

    /**
     * Quita el baneo de {@code target} (le han desbaneado desde fuera). El futuro termina en
     * false si el almacen no pudo borrarlo, y en error si fallo del todo.
     */
    default java.util.concurrent.CompletableFuture<Boolean> liftExternalBan(UUID target) {
        return java.util.concurrent.CompletableFuture.completedFuture(false);
    }

    /**
     * Apunta una fila en el historial de {@code target} (lo que ve {@code /check}): la deteccion
     * (x-ray, autoclick) deja ahi sus avisos. BLOQUEA esperando al almacen: llamarlo fuera de los
     * hilos de tick.
     *
     * @param type   el tipo de la fila ({@code "xray"}, {@code "autoclick"})
     * @param staff  quien consta como autor ({@code "X-ray"})
     * @param detail el resumen
     * @return false si no hay moderacion que lo guarde
     * @since API 5
     */
    default boolean recordHistory(UUID target, String type, String staff, String detail) {
        return false;
    }

    /**
     * Si la suite del staff esta encendida ({@code /staff}, el modo staff y su kit,
     * {@code /tpto}): la deteccion solo ofrece su vision de menas y su boton de "ir" con ella.
     * No es lo mismo que {@link #available()}, que solo dice si el historial se puede leer.
     *
     * @since API 5
     */
    default boolean staffSuiteEnabled() {
        return false;
    }
}
