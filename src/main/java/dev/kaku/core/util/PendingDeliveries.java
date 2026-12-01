package dev.kaku.core.util;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lo que se le debe a cada jugador y todavia no se le pudo dar (estaba muerto o ya no estaba).
 *
 * <p>Cada cosa sale de aqui UNA sola vez: {@link #drain(UUID)} quita y devuelve en el mismo
 * paso, asi que dos hilos que lleguen a la vez (reaparicion y reentrada) no pueden entregar lo
 * mismo dos veces. Vive en memoria: un reinicio lo borra, y por eso quien encola deja escrito en
 * la consola que se debe.
 *
 * @param <T> lo que se guarda; generico para poder probarlo sin un servidor delante
 */
public final class PendingDeliveries<T> {

    private final Map<UUID, List<T>> owed = new ConcurrentHashMap<>();

    /** Apunta una cosa mas a nombre de {@code owner}. */
    public void add(UUID owner, T thing) {
        // Lista nueva en cada alta (nunca se muta la publicada): leerla desde otro hilo es seguro.
        owed.compute(owner, (id, list) -> {
            List<T> next = list == null ? new ArrayList<>() : new ArrayList<>(list);
            next.add(thing);
            return List.copyOf(next);
        });
    }

    /** Todo lo que se le debe, quitandolo de la cola. Vacia si no se le debe nada. */
    public List<T> drain(UUID owner) {
        List<T> list = owed.remove(owner);
        return list == null ? List.of() : list;
    }

    /** Cuantas cosas se le deben, sin tocar la cola. */
    public int count(UUID owner) {
        return owed.getOrDefault(owner, List.of()).size();
    }

    public boolean has(UUID owner) {
        return owed.containsKey(owner);
    }

    /**
     * Todo lo que se debe a todos, vaciando la cola: para dejarlo escrito al apagar. Cada
     * jugador se quita con {@code remove}, asi que lo que otro hilo saque a la vez no sale dos
     * veces; lo que se anada despues espera a la siguiente llamada.
     */
    public Map<UUID, List<T>> drainAll() {
        Map<UUID, List<T>> out = new LinkedHashMap<>();
        for (UUID owner : List.copyOf(owed.keySet())) {
            List<T> list = owed.remove(owner);
            if (list != null && !list.isEmpty()) out.put(owner, list);
        }
        return out;
    }
}
