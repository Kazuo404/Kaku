package dev.kaku.core.service;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lo que una pieza ofrece a las demas, por contrato y no por clase.
 *
 * <p>Antes un addon llegaba a otro con {@code plugin.getStaffNotifier()} o
 * {@code plugin.getAfkManager()}: 89 getters en ChatalystPlugin, y cada uno es un import de la
 * clase concreta de otra funcion. Con esto, quien tiene algo que ofrecer lo publica bajo una
 * interfaz de {@code dev.kaku.core.spi} y quien lo necesita lo pide por esa interfaz. Si
 * la pieza que lo ofrece no esta instalada, quien pide recibe el sustituto que el mismo indico
 * (normalmente uno que no hace nada) y sigue funcionando.
 *
 * <p>Se lee desde cualquier hilo, tambien el del chat async.
 */
public final class Services {

    private final Map<Class<?>, Object> provided = new ConcurrentHashMap<>();

    /** Publica {@code service} como el proveedor de {@code contract}; sustituye al anterior. */
    public <T> void provide(Class<T> contract, T service) {
        Objects.requireNonNull(contract, "contract");
        Objects.requireNonNull(service, "service");
        if (!contract.isInterface()) {
            throw new IllegalArgumentException(contract.getName() + " is not an interface:"
                    + " services are published by contract, never by concrete class");
        }
        provided.put(contract, service);
    }

    /**
     * Retira {@code service} si sigue siendo el proveedor. Si otro lo sustituyo entretanto (un
     * reload que publico el nuevo antes de apagar el viejo) no toca nada.
     */
    public <T> void withdraw(Class<T> contract, T service) {
        provided.remove(contract, service);
    }

    /**
     * Retira todo lo que publico un plugin, reconocido por el cargador de clases de cada
     * proveedor. Lo llama un plugin al apagarse mientras los demas siguen encendidos: sin esto
     * le seguirian pidiendo apodos, AFK o la tienda a codigo apagado, y el registro retendria
     * su cargador de clases entero. Lo publicado por otro plugin (o por el propio core) se queda.
     *
     * @param owner el cargador de clases del plugin que se apaga
     * @return cuantos proveedores se retiraron
     * @since API 2
     */
    public int withdrawOwnedBy(ClassLoader owner) {
        Objects.requireNonNull(owner, "owner");
        int[] removed = {0};
        provided.entrySet().removeIf(entry -> {
            boolean ownedByIt = entry.getValue().getClass().getClassLoader() == owner;
            if (ownedByIt) removed[0]++;
            return ownedByIt;
        });
        return removed[0];
    }

    public <T> Optional<T> find(Class<T> contract) {
        return Optional.ofNullable(contract.cast(provided.get(contract)));
    }

    /** El proveedor de {@code contract}, o {@code fallback} si nadie lo ofrece ahora mismo. */
    public <T> T get(Class<T> contract, T fallback) {
        T service = contract.cast(provided.get(contract));
        return service != null ? service : fallback;
    }
}
