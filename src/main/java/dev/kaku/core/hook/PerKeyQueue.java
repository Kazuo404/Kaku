package dev.kaku.core.hook;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * Cola por clave: las tareas asincronas de la misma clave corren una detras de otra; las de
 * claves distintas no se esperan.
 *
 * <p>Existe por LuckPerms: cada {@code modifyUser} es cargar, modificar y guardar, y la carga de
 * una segunda operacion sobre el mismo jugador descarta los cambios aun sin guardar de la
 * primera. Dos concesiones seguidas (rango y permiso de un alquiler, rango y permisos de un
 * premio) podian cobrarse y dejar sin poner una de las dos.
 *
 * <p>La tarea siguiente se crea DENTRO del encadenado (el {@link Supplier} no se invoca hasta
 * que la anterior termina), y un fallo de una tarea no bloquea a las que vienen detras.
 */
final class PerKeyQueue<K> {

    private final ConcurrentHashMap<K, CompletableFuture<Void>> tails = new ConcurrentHashMap<>();

    <T> CompletableFuture<T> submit(K key, Supplier<CompletableFuture<T>> task) {
        // El "turno" de esta tarea: se completa (siempre bien) cuando ella termina. put es
        // atomico, asi que el orden de llegada es el orden de ejecucion.
        CompletableFuture<Void> turn = new CompletableFuture<>();
        CompletableFuture<Void> previous = tails.put(key, turn);
        CompletableFuture<Void> ready = previous == null
                ? CompletableFuture.completedFuture(null) : previous;
        CompletableFuture<T> result = ready.thenCompose(ignored -> run(task));
        result.whenComplete((value, failure) -> {
            tails.remove(key, turn);
            turn.complete(null);
        });
        return result;
    }

    private static <T> CompletableFuture<T> run(Supplier<CompletableFuture<T>> task) {
        try {
            CompletableFuture<T> started = task.get();
            return started != null ? started : CompletableFuture.completedFuture(null);
        } catch (Throwable failure) {
            return CompletableFuture.failedFuture(failure);
        }
    }

    /** Claves con trabajo pendiente o en curso (para las pruebas). */
    int pendingKeys() {
        return tails.size();
    }
}
