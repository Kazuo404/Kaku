package dev.kaku.core.spi;

/**
 * Los comandos del staff y el permiso que pide cada uno. Lo ofrece quien los registra (la
 * moderacion); lo usa quien esconde comandos del tabulador (el chat) para que un jugador sin ese
 * permiso no vea {@code /ban} ni {@code /freeze} al pulsar TAB.
 *
 * <p>Sin proveedor ({@link #NONE}) no hay comandos del staff que esconder.
 *
 * @since API 5
 */
@FunctionalInterface
public interface StaffCommands {

    /** El que se usa cuando nadie ofrece el servicio. */
    StaffCommands NONE = command -> null;

    /**
     * El permiso del comando del staff que se llama {@code command} (en minusculas, sin barra ni
     * prefijo de plugin), o null si no es uno de ellos.
     */
    String permissionFor(String command);
}
