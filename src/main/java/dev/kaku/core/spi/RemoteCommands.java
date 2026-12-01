package dev.kaku.core.spi;

/**
 * Las herramientas de staff que se pueden pedir desde FUERA del juego (un bot de Discord que las
 * ejecuta como consola). Lo ofrece quien es dueño de esos comandos (hoy Chatalyst): dice cuales
 * se aceptan y con que prefijo hay que despacharlos, para no caer en el comando de otro plugin
 * que se llame igual.
 *
 * <p>Sin proveedor ({@link #NONE}) ningun verbo se conoce y no hay prefijo: nada se ejecuta.
 *
 * @since API 2
 */
public interface RemoteCommands {

    /** El que se usa cuando nadie ofrece el servicio. */
    RemoteCommands NONE = new RemoteCommands() {
    };

    /** Que se puede hacer con un verbo desde fuera. */
    enum Access {
        /** No es una herramienta de este plugin. */
        UNKNOWN,
        /** Se puede pedir desde fuera. */
        ALLOWED,
        /** Existe, pero abre algo delante del jugador o lo mueve: hay que estar dentro. */
        NEEDS_A_PLAYER,
        /** Existe, pero no se deshace (un inventario no vuelve): solo en el juego. */
        IRREVERSIBLE
    }

    /** Lo que se permite de ese verbo (sin barra, en minusculas). */
    default Access access(String verb) {
        return Access.UNKNOWN;
    }

    /**
     * El prefijo de comando del dueno ({@code "chatalyst:"}), o vacio si no hay. Lo que se
     * autoriza y lo que se ejecuta tienen que ser lo mismo: la etiqueta plana la gana quien
     * llegue primero.
     */
    default String commandPrefix() {
        return "";
    }
}
