package dev.kaku.core.spi;

/**
 * El registro de seguridad del staff: deja constancia de los cambios de administracion que hace
 * alguien con permisos (editar un titulo, dar o quitar uno a otro jugador, cambiar un catalogo).
 *
 * <p>Lo ofrece quien guarda ese registro (Mamori, con su {@code Staff_Security}: lo escribe en
 * la consola y lo manda al canal de staff). Lo usa cualquier plugin de la familia
 * que tenga menus de administracion. Sin proveedor no queda constancia: no hay registro que
 * llevar, y el cambio se hace igual.
 */
@FunctionalInterface
public interface StaffAudit {

    /** El que se usa cuando nadie ofrece el servicio: no registra nada. */
    StaffAudit NONE = (actor, action, detail) -> {
    };

    /**
     * @param actor  nombre de quien hizo el cambio ({@code "console"} desde la consola)
     * @param action que hizo, en ingles y corto ({@code "edited title"})
     * @param detail sobre que, o {@code null}/vacio si no hace falta
     */
    void audit(String actor, String action, String detail);

    /** Lo mismo con quien envio el comando o pulso el boton; {@code null} cuenta como "unknown". */
    default void audit(org.bukkit.command.CommandSender sender, String action, String detail) {
        audit(sender != null ? sender.getName() : "unknown", action, detail);
    }
}
