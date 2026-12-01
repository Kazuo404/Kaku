package dev.kaku.core.spi;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Lleva fuera del juego los rangos de un jugador (hoy, sus roles de Discord).
 *
 * <p>Lo ofrece quien sincroniza rangos con otro sistema; lo usa quien concede rangos (la
 * tienda, Tebex) para avisar de que hay algo nuevo que entregar y para saber si de verdad se
 * entrego. Sin proveedor no hay nada que entregar fuera, asi que {@link #NONE} responde que no
 * se debe nada.
 */
public interface RankRoleSync {

    /** El que se usa cuando nadie ofrece el servicio: nada que entregar, nada pendiente. */
    RankRoleSync NONE = new RankRoleSync() {
        @Override
        public void onRankGranted(UUID player) {
        }

        @Override
        public CompletableFuture<Boolean> deliverNow(UUID player) {
            return CompletableFuture.completedFuture(true);
        }

        @Override
        public boolean enabled() {
            return false;
        }
    };

    /**
     * True si la sincronizacion esta encendida ahora. Quien concede rangos lo pregunta aqui en vez
     * de leer la configuracion de otro plugin (que en su carpeta no existe): sin sincronizacion
     * no hay rol que se deba.
     */
    default boolean enabled() {
        return true;
    }

    /**
     * True si ahora mismo se pueden entregar roles: el sistema externo esta conectado y listo (el
     * bot de Discord dentro de su servidor). Lo usa la autoprueba de compra para decir si el rol
     * llegaria.
     */
    default boolean linkingAvailable() {
        return false;
    }

    /** Un rango acaba de concederse a {@code player}: hay que reflejarlo fuera cuando se pueda. */
    void onRankGranted(UUID player);

    /**
     * Intenta la entrega ahora y dice si QUEDO hecha. Las colas de reintento dependen de esa
     * respuesta: un rango pagado se sigue reintentando hasta que el rol existe, no se da por
     * entregado porque se hizo una llamada.
     *
     * @return false si el sistema externo no esta disponible, la cuenta no esta vinculada, no
     *         se pudieron leer los rangos o se rechazo la escritura
     */
    CompletableFuture<Boolean> deliverNow(UUID player);
}
