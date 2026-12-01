package dev.kaku.core.spi;

import org.bukkit.OfflinePlayer;

/**
 * Los tags y titulos de un jugador, para quien los ENSENA sin ser su dueno: el chat de Chatalyst
 * ({@code {tag_prefix}} / {@code {tag_suffix}} en cada formato) y sus placeholders de siempre
 * ({@code %chatalyst_title_*%}, {@code %chatalyst_counter_*%}, {@code %chatalyst_fx_*%}...).
 *
 * <p>Lo ofrece Kanban, que tiene los tags, el catalogo de titulos y sus efectos. Sin proveedor
 * ({@link #NONE}) no hay tag: cadenas vacias, y ningun placeholder se resuelve.
 *
 * <p>Las tres llamadas son de lectura, rapidas y seguras desde cualquier hilo (el chat las pide
 * en el hilo asincrono del evento): el proveedor contesta de su cache, sin E/S.
 *
 * @since API 3
 */
public interface PlayerTags {

    /** El que se usa cuando nadie ofrece el servicio. */
    PlayerTags NONE = new PlayerTags() {
    };

    /** Lo que va delante del nombre en el chat (MiniMessage), o {@code ""}. */
    default String prefix(OfflinePlayer player) {
        return "";
    }

    /** Lo que va detras del nombre en el chat (MiniMessage), o {@code ""}. */
    default String suffix(OfflinePlayer player) {
        return "";
    }

    /**
     * Un placeholder de los que Chatalyst publicaba con su prefijo, sin el prefijo: {@code
     * title_display}, {@code counter_<clave>}, {@code achievement_count}, {@code fx_<efecto>}...
     *
     * @return el valor, o {@code null} si el proveedor no conoce ese placeholder
     */
    default String placeholder(OfflinePlayer player, String params) {
        return null;
    }
}
