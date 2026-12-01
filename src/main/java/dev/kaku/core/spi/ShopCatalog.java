package dev.kaku.core.spi;

import dev.kaku.core.store.StoreProduct;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Lo que la tienda del servidor sabe de lo que vende: sus productos de un solo uso
 * ({@code Store_Catalog}) y que rangos vende por Tebex, con su entrega.
 *
 * <p>Lo ofrece quien lleva la tienda; lo usan quien REGALA esas mismas cosas sin venderlas (los
 * sorteos de Matsuri, los premios de Discord), la sincronizacion de rangos con Discord, que no
 * puede quitar lo pagado, y los puentes de los comandos que ya ejecutan los paneles de Tebex.
 * Ninguno puede leer la configuracion de otro plugin. Sin proveedor no hay
 * tienda: {@link #NONE} no conoce ningun producto ni vende ningun rango, y un premio de rango se
 * concede directamente en LuckPerms. El grupo de LuckPerms de cada rango no es de la tienda: lo
 * dice el catalogo de rangos de Kaku ({@code Kaku.get().ranks().luckPermsGroup(id)}).
 *
 * <p>Se pide en cada uso, no se guarda: la tienda puede encenderse, apagarse o recargarse con
 * quien pregunta en marcha.
 *
 * @since API 2
 */
public interface ShopCatalog {

    /** Sin tienda: nada que resolver, nada que se venda. */
    ShopCatalog NONE = new ShopCatalog() {
        @Override
        public Optional<StoreProduct> product(String productId) {
            return Optional.empty();
        }

        @Override
        public boolean sellsRank(String rankId) {
            return false;
        }

        @Override
        public CompletableFuture<Boolean> grantRank(UUID player, String rankId,
                                                    String transaction, String duration) {
            return CompletableFuture.completedFuture(false);
        }
    };

    /** Un producto del catalogo de la tienda por su id; vacio si no existe. */
    Optional<StoreProduct> product(String productId);

    /**
     * True si el rango se vende por Tebex y, por tanto, regalarlo tiene que pasar por el libro de
     * compras: el reconciliador quita cualquier grupo del que no tenga recibo, asi que escribirlo
     * a mano en LuckPerms duraria un minuto.
     */
    boolean sellsRank(String rankId);

    /**
     * Concede el rango por la misma puerta que una compra y dice si quedo REGISTRADO.
     *
     * @param transaction identificador unico de la concesion ({@code [A-Za-z0-9._:@-]})
     * @param duration    la duracion que dice quien regala ("7d", "permanent"...), o null para la
     *                    del catalogo
     */
    CompletableFuture<Boolean> grantRank(UUID player, String rankId, String transaction,
                                         String duration);

    // ---- entregas de un solo uso pedidas desde fuera de la tienda ---------------------------

    /** Como quedo una entrega de un solo uso pedida desde fuera de la tienda. */
    enum Delivery {
        /** Queda debida y se entrega en cuanto se pueda (ahora, o cuando el jugador entre). */
        QUEUED,
        /** Esa misma transaccion ya estaba debida: no se duplica. */
        ALREADY_QUEUED,
        /** Esa misma transaccion ya se entrego: no se duplica. */
        ALREADY_DELIVERED,
        /** La tienda esta apagada: no se registro nada. */
        STORE_OFF,
        /** El producto no esta en el catalogo de la tienda: no se registro nada. */
        UNKNOWN_PRODUCT,
        /** El almacenamiento no la acepto, o la transaccion no tiene forma valida. */
        FAILED;

        /** Esta debida o ya se dio: quien la pidio no tiene que reintentar. */
        public boolean settled() {
            return this == QUEUED || this == ALREADY_QUEUED || this == ALREADY_DELIVERED;
        }
    }

    /**
     * Deja debido un producto del catalogo con la misma garantia que una compra: la misma
     * transaccion nunca se debe dos veces, y lo que no cabe o es de alguien desconectado espera.
     * Para quien regala fuera de la tienda (el premio por vincular Discord o por hacer boost).
     *
     * <p>Bloquea en el almacenamiento: llamarlo fuera del hilo del servidor.
     *
     * @param transaction identificador unico de la entrega ({@code [A-Za-z0-9._:@-]})
     */
    default Delivery grantProduct(UUID player, String productId, String transaction) {
        return Delivery.STORE_OFF;
    }

    // ---- lo que la sincronizacion de rangos con Discord necesita saber de lo pagado ---------

    /**
     * Los grupos de LuckPerms que {@code player} tiene PAGADOS ahora: quien sincroniza rangos con
     * otro sistema no puede quitarlos aunque alli falte el rol.
     */
    default Set<String> paidGroups(UUID player) {
        return Set.of();
    }

    /** True si {@code player} tiene un rango pagado cuyo rol fuera del juego sigue pendiente. */
    default boolean owesDiscordDelivery(UUID player) {
        return false;
    }

    /** {@code player} acaba de vincular su cuenta: lo que tenga pagado se entrega pronto. */
    default void accountLinked(UUID player) {
    }

    // ---- puentes de los comandos que ya llaman los paneles de Tebex -------------------------

    /**
     * Atiende lo que viene detras de {@code store} en {@code /chatalyst store ...} (la entrega de
     * objetos que ejecutan las tiendas web). True si la tienda lo atendio; false si no hay tienda
     * que lo haga, y entonces quien llama no puede tirarlo: lo guarda ({@link ShopBridgeQueue}).
     */
    default boolean handleStoreCommand(CommandSender sender, String[] args) {
        return false;
    }

    /** Lo mismo para {@code /chatalyst tebex ...} (conceder y retirar rangos pagados). */
    default boolean handleTebexCommand(CommandSender sender, String[] args) {
        return false;
    }

    /**
     * Entrega UNA compra aparcada en {@link ShopBridgeQueue} y dice, con resultado real, si quedo
     * escrita. A diferencia de {@link #handleStoreCommand}/{@link #handleTebexCommand} (que solo
     * LANZAN la entrega y devuelven true siempre), el futuro se completa cuando ya se sabe.
     *
     * <p>true = la entrega quedo REGISTRADA o ya lo estaba: se puede quitar de la cola. false =
     * sigue debida (tienda o Tebex apagados, catalogo de rangos con problema o sin ese rango,
     * producto desconocido, almacenamiento que no la acepto): se queda en la cola. Sin tienda
     * ({@link #NONE}) siempre false.
     *
     * @param kind {@code store} o {@code tebex}
     * @param args lo que venia detras, tal cual se aparco
     */
    default CompletableFuture<Boolean> deliverParked(String kind, String[] args) {
        return CompletableFuture.completedFuture(false);
    }

    /** Los ids del catalogo de productos, para autocompletar. */
    default List<String> productIds() {
        return List.of();
    }

    /** Los ids de los rangos que se venden, para autocompletar. */
    default List<String> rankIds() {
        return List.of();
    }

    // ---- vitrina de rangos y presentaciones --------------------------------------------------

    /** True si la vitrina de rangos ({@code /ranks}) esta abierta ahora. */
    default boolean rankShopOpen() {
        return false;
    }

    /** La etiqueta actual del comando de la vitrina, sin barra ("ranks"), o null si no hay. */
    default String rankShopCommand() {
        return null;
    }

    /** Abre la vitrina de rangos a {@code player}; false si no hay vitrina. */
    default boolean openRankShop(Player player) {
        return false;
    }

    /**
     * Abre el editor de presentaciones de compra a {@code player}; false si no hay.
     *
     * @param onBack lo que hace el boton de volver en la primera pagina (el menu de quien lo
     *               abrio), o null para cerrar
     */
    default boolean openPresentations(Player player, Runnable onBack) {
        return false;
    }
}
