package dev.kaku.core.spi;

import dev.kaku.core.util.MM;
import dev.kaku.core.util.OfflineNameIndex;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/**
 * El nombre con el que se ensena a un jugador (su apodo, o el alias de incognito) en vez del de
 * su cuenta. Lo ofrece quien gestiona los apodos; lo usa cualquier pieza que pinte nombres en un
 * menu, un ranking o un mensaje. Sin proveedor se ensena el nombre real.
 *
 * <p>Solo {@link #shownName} es obligatorio: el resto trae un valor por defecto que equivale a
 * "no hay apodos", asi que un proveedor antiguo sigue valiendo.
 */
@FunctionalInterface
public interface DisplayNames {

    /** El que se usa cuando nadie ofrece el servicio. */
    DisplayNames NONE = (uuid, realName) -> realName;

    /** @param uuid el UUID en texto; {@code realName} el nombre de la cuenta */
    String shownName(String uuid, String realName);

    /**
     * El nombre mostrado, plano y ESCAPADO para meterlo en una plantilla MiniMessage: un apodo
     * lo controla el jugador y sin el escape inyectaria formato en el mensaje.
     */
    default String safeName(Player player) {
        return MM.escape(MM.strip(shownName(player.getUniqueId().toString(), player.getName())));
    }

    /** El conectado que se llama (o tiene el apodo) {@code nameOrNick}, o null. */
    default Player resolveOnline(String nameOrNick) {
        return Bukkit.getPlayerExact(nameOrNick);
    }

    /** Lo que se sugiere en el tab-complete de comandos para este jugador. */
    default String suggestedName(Player player) {
        return player.getName();
    }

    /**
     * Si lo escrito solo alcanza a un anonimo por su nombre REAL: contestarle con el alias
     * resolveria su identidad en un comando.
     */
    default boolean revealsAnonymous(Player target, String typed) {
        return false;
    }

    /**
     * La cuenta (conectada o no) que se llama, o tiene el apodo, {@code nameOrNick}; null si no
     * se encuentra. Sin apodos, solo el nombre real.
     *
     * <p>Por defecto busca en el mismo orden que el chat: el usercache de Paper, los conectados
     * ({@link #resolveOnline}), el indice propio de quien entro alguna vez
     * ({@link OfflineNameIndex}, que alimenta la moderacion) y, con el UUID de ahi, la cuenta.
     * Asi, sin Chatalyst, la moderacion sigue encontrando a quien ya salio del usercache
     * (~1000 entradas / 30 dias).
     *
     * @since API 2
     */
    default org.bukkit.OfflinePlayer resolveOffline(String nameOrNick) {
        if (nameOrNick == null || nameOrNick.isBlank()) return null;
        org.bukkit.OfflinePlayer cached = Bukkit.getOfflinePlayerIfCached(nameOrNick);
        if (cached != null) return cached;
        Player online = resolveOnline(nameOrNick);
        if (online != null) return online;
        java.util.UUID id = OfflineNameIndex.find(nameOrNick);
        return id != null ? Bukkit.getOfflinePlayer(id) : null;
    }

    /**
     * Si el servidor ya anuncio la marcha de ese jugador (el hueco de una transicion de
     * {@code /anonymous}): contarla otra vez la duplicaria.
     *
     * @since API 2
     */
    default boolean departureAnnounced(java.util.UUID id) {
        return false;
    }

    /**
     * El apodo del jugador en MiniMessage, o null si no tiene (o no hay apodos).
     *
     * @since API 3
     */
    default String nick(java.util.UUID id) {
        return null;
    }

    /**
     * Si el jugador va disfrazado de otro (un plugin de disfraces): su nametag no debe delatarle.
     *
     * @since API 3
     */
    default boolean disguised(Player player) {
        return false;
    }

    /**
     * Si el jugador esta oculto a proposito un momento (la transicion de {@code /anonymous}): lo
     * que se pinte aparte del cuerpo, como un cartel sobre la cabeza, tambien debe esconderse.
     *
     * @since API 3
     */
    default boolean hiddenForTransition(java.util.UUID id) {
        return false;
    }

    /**
     * Si la cuenta esta ahora en modo anonimo ({@code /anonymous}): lo que la identifica (sus
     * titulos, sus puntos, su nombre real) no se enseña a los demas. Sin quien lleve el modo
     * anonimo, nunca.
     *
     * @since API 3
     */
    default boolean anonymous(java.util.UUID id) {
        return false;
    }
}
