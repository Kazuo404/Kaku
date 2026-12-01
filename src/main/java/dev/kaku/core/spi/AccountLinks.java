package dev.kaku.core.spi;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * La vinculacion entre una cuenta de Minecraft y una de Discord. La ofrece quien la guarda (el bot
 * de Discord, hoy dentro de Chatalyst y mas adelante Hashi). La leen el panel web, para entrar con
 * Discord, y los puentes de consola de Chatalyst ({@code /chatalyst discordlink|discordcode|
 * discordunlink}), que ejecutan la tienda web y el bot de la red.
 *
 * <p>Sin proveedor ({@link #NONE}) nadie esta vinculado y las operaciones contestan
 * {@link LinkOutcome#NO_MANAGER}: el puente lo apunta en el log como hasta ahora.
 *
 * @since API 2
 */
public interface AccountLinks {

    /** El estado de quien no tiene a nadie que vincule. */
    String NO_MANAGER = "NO_MANAGER";

    /** El que se usa cuando nadie ofrece el servicio. */
    AccountLinks NONE = new AccountLinks() {
    };

    /** El Discord vinculado a esa cuenta de Minecraft, o null. */
    default String discordId(UUID minecraftId) {
        return null;
    }

    /** La cuenta de Minecraft vinculada a ese Discord, o null. */
    default UUID minecraftId(String discordId) {
        return null;
    }

    /** True si hay quien vincule de verdad: el bot esta encendido y la vinculacion activa. */
    default boolean available() {
        return false;
    }

    /**
     * Completa un codigo de vinculacion que el jugador pidio en el juego, con la cuenta de Discord
     * que lo canjeo (el {@code !link} del bot interno o el {@code /vincular} del bot de la red).
     * El codigo caduca y es de un solo uso.
     */
    default CompletableFuture<LinkOutcome> complete(String code, String discordId, String discordName) {
        return CompletableFuture.completedFuture(LinkOutcome.NONE_RESULT);
    }

    /**
     * Vincula sin codigo, cuando quien llama ya verifico las dos cuentas (la tienda web: Discord
     * por OAuth y Minecraft con su codigo). Devuelve el estado con el que acabo.
     *
     * @param source quien lo pide, para el registro ({@code "console"}, el nombre de la web...)
     */
    default CompletableFuture<String> forceLink(UUID minecraftId, String discordId, String source) {
        return CompletableFuture.completedFuture(NO_MANAGER);
    }

    /** Quita el vinculo de esa cuenta de Minecraft; true si habia uno y se quito. */
    default CompletableFuture<Boolean> unlink(UUID minecraftId) {
        return CompletableFuture.completedFuture(false);
    }

    /**
     * Como acabo un {@link #complete}.
     *
     * @param status     el nombre del estado tal cual ({@code SUCCESS}, {@code INVALID}, {@code EXPIRED},
     *                   {@code ALREADY_USED}, {@code RATE_LIMITED}, {@code STORAGE_FAILED}). El
     *                   puente lo escribe en la linea {@code VINCULO <estado> ...} que lee el bot de la
     *                   red, asi que se conserva el nombre exacto que daba el gestor
     * @param minecraftId la cuenta vinculada, o null
     * @param playerName  su nombre, o null
     */
    record LinkOutcome(String status, UUID minecraftId, String playerName) {

        /** Lo que contesta {@link #NONE}. */
        public static final LinkOutcome NONE_RESULT = new LinkOutcome(NO_MANAGER, null, null);

        public LinkOutcome {
            status = status == null || status.isBlank() ? NO_MANAGER : status;
        }

        /** True si quedo vinculada. */
        public boolean success() {
            return "SUCCESS".equals(status);
        }
    }
}
