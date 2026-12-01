package dev.kaku.core.spi;

/**
 * Donde acaba lo que el mercado cuenta fuera del juego (una venta cerrada, una subasta
 * adjudicada, algo devuelto). El mercado construye la tarjeta; quien la ofrece decide si va a
 * Discord, a que canal y si ese tipo de aviso esta encendido.
 *
 * <p>Sin proveedor ({@link #NONE}) la tarjeta se descarta.
 */
@FunctionalInterface
public interface MarketFeed {

    /** El que se usa cuando nadie ofrece el servicio. */
    MarketFeed NONE = (event, embed) -> { };

    /**
     * @param event el tipo de aviso: {@code "Sales"}, {@code "Auctions"} o {@code "Returns"}
     * @param embed la tarjeta ya construida
     */
    void publish(String event, EmbedMessage embed);
}
