package dev.kaku.core.spi;

import java.io.DataInputStream;
import java.io.IOException;
import java.util.Set;

/**
 * El canal entre los servidores de una red (proxy o Redis) para quien no lo lleva. Hoy lo lleva
 * Chatalyst ({@code Proxy} en su network.yml); Mamori lo usa para las peticiones de soporte, el
 * directorio del staff y de jugadores y los avisos de sancion entre servidores.
 *
 * <p>Los paquetes son los de siempre: un {@code writeUTF(tipo)} y detras su cuerpo. Quien envia
 * manda el paquete entero (con su tipo delante); quien escucha recibe los de los tipos que pidio,
 * con el tipo ya leido. Asi el formato en el cable no cambia y un servidor con la version de antes
 * sigue entendiendose con uno nuevo durante una actualizacion por partes.
 *
 * <p>Sin proveedor ({@link #NONE}) no hay red: nada se envia y nadie recibe.
 *
 * @since API 5
 */
public interface NetworkBus {

    /** El que se usa cuando nadie ofrece el servicio: sin red. */
    NetworkBus NONE = new NetworkBus() {
    };

    /** Quien atiende los paquetes de unos tipos. */
    @FunctionalInterface
    interface Listener {
        /**
         * @param type    el tipo, ya leido del paquete
         * @param payload el resto del paquete
         */
        void receive(String type, DataInputStream payload) throws IOException;
    }

    /** Lo que devuelve {@link #listen}: cerrarlo deja de escuchar. No lanza. */
    @FunctionalInterface
    interface Subscription extends AutoCloseable {
        Subscription NONE = () -> {
        };

        @Override
        void close();
    }

    /** Si hay red ahora mismo (el modo de proxy esta encendido y conectado). */
    default boolean available() {
        return false;
    }

    /** El nombre de este servidor en la red, o vacio si aun no se sabe. */
    default String serverId() {
        return "";
    }

    /**
     * Manda un paquete entero al resto de servidores.
     *
     * @param packet      el paquete, con su tipo delante ({@code writeUTF})
     * @param everyRoute  true para que vaya por todas las rutas que haya (proxy y Redis a la vez):
     *                    lo que no se puede perder, como un ticket o un aviso de sancion; el
     *                    receptor descarta el repetido por su id
     * @return false si no salio (sin red)
     */
    default boolean send(byte[] packet, boolean everyRoute) {
        return false;
    }

    /**
     * Recibe los paquetes de esos tipos. Un tipo que ya escucha otro pasa al ultimo que lo pide.
     * Se llama desde el hilo de la red: quien escucha salta al hilo que necesite.
     *
     * <p>Desde la API 5 la escucha se guarda en Kaku ({@link #subscribe}), no en el proveedor: sigue
     * valiendo aunque la red se publique despues, se apague o vuelva a encender (otro proveedor).
     */
    default Subscription listen(Set<String> types, Listener listener) {
        return subscribe(types, listener);
    }

    /**
     * Si la red pasa por el puente nativo del proxy (el jar de la familia en Velocity/Bungee):
     * ese puente arbitra lo que no puede decidir un servidor solo (quien atiende una peticion de
     * soporte, el salto de un staff a otro servidor). Sin el, cada servidor decide por su cuenta.
     */
    default boolean nativeBridge() {
        return false;
    }

    // ---- escuchas independientes del proveedor ------------------------------------------------

    /**
     * Apunta {@code listener} a esos tipos en Kaku. El proveedor de la red de ahora (y el de
     * despues, si cambia) le entrega lo que llegue de esos tipos ({@link #listenerFor}). Un tipo
     * que ya escuchaba otro pasa al ultimo que lo pide. Cerrar la suscripcion suelta solo los
     * tipos que siguen siendo suyos.
     */
    static Subscription subscribe(Set<String> types, Listener listener) {
        if (types == null || listener == null) return Subscription.NONE;
        Set<String> mine = Set.copyOf(types);
        for (String type : mine) Listeners.BY_TYPE.put(type, listener);
        return () -> mine.forEach(type -> Listeners.BY_TYPE.remove(type, listener));
    }

    /** Quien escucha ese tipo, o null. Lo usa el proveedor al repartir lo que llega. */
    static Listener listenerFor(String type) {
        return type == null ? null : Listeners.BY_TYPE.get(type);
    }

    /**
     * Suelta las escuchas cuyo codigo es de ese cargador de clases (un plugin que se apaga): una
     * escucha olvidada retendria el plugin apagado y recibiria paquetes en codigo que ya no corre.
     *
     * @return cuantas se soltaron
     */
    static int withdrawOwnedBy(ClassLoader owner) {
        if (owner == null) return 0;
        int before = Listeners.BY_TYPE.size();
        Listeners.BY_TYPE.values().removeIf(listener -> listener.getClass().getClassLoader() == owner);
        return before - Listeners.BY_TYPE.size();
    }

    /** Donde viven las escuchas (una interfaz no puede tener campos mutables propios). */
    final class Listeners {
        private static final java.util.Map<String, Listener> BY_TYPE =
                new java.util.concurrent.ConcurrentHashMap<>();

        private Listeners() {
        }
    }
}
