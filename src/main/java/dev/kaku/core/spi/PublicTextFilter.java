package dev.kaku.core.spi;

import org.bukkit.entity.Player;

/**
 * El filtro del chat para texto que NO llega por el chat pero acaba a la vista de todos: la
 * descripcion de un anuncio del mercado, por ejemplo. Un prompt captura lo escrito antes de que
 * el mute, las reglas o el filtro de insultos lo vean; quien publique ese texto lo pasa antes por
 * aqui para que un jugador silenciado no hable por esa puerta.
 *
 * <p>Puede escribir en el almacen (puntos de infraccion): llamarlo fuera de los hilos de tick.
 * Sin proveedor ({@link #NONE}) todo esta permitido.
 */
@FunctionalInterface
public interface PublicTextFilter {

    enum Verdict {
        /** Se puede publicar. */
        ALLOWED,
        /** Rechazado por las reglas o por el filtro de insultos; avisa tu al jugador. */
        BLOCKED,
        /** Rechazado por estar silenciado; el jugador ya recibio el aviso de su mute. */
        MUTED,
        /** Rechazado sin que el jugador deba notarlo (shadow mute o regla silenciosa). */
        SILENT
    }

    /** El que se usa cuando nadie ofrece el servicio. */
    PublicTextFilter NONE = (player, text) -> Verdict.ALLOWED;

    Verdict check(Player player, String text);
}
