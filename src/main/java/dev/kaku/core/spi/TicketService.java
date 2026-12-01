package dev.kaku.core.spi;

import org.bukkit.permissions.Permissible;

import java.util.List;
import java.util.Optional;

/**
 * Los reportes (tickets) de los jugadores, de solo lectura. Lo ofrece quien los gestiona (hoy
 * Chatalyst) y lo lee el panel web; las acciones sobre ellos (tomar, resolver...) van por el
 * comando de siempre y no por aqui.
 *
 * <p>Sin proveedor ({@link #NONE}) no hay reportes y ninguno se puede ver.
 *
 * @since API 2
 */
public interface TicketService {

    /** El que se usa cuando nadie ofrece el servicio. */
    TicketService NONE = new TicketService() {
    };

    /**
     * Un ticket.
     *
     * @param status el estado en minusculas: open, claimed, pending, resolved o rejected
     * @param where  donde se hizo ({@code "mundo x, y, z"}), o vacio si no se guardo
     */
    record TicketView(int id, String reporter, String target, String targetUuid, String reason,
                      long timeMillis, String status, String handler, String note,
                      boolean priority, String where) {
    }

    default boolean available() {
        return false;
    }

    /** Cuantos tickets estan sin cerrar. */
    default int openCount() {
        return 0;
    }

    /** Los tickets sin cerrar. */
    default List<TicketView> listOpen() {
        return List.of();
    }

    default Optional<TicketView> get(int id) {
        return Optional.empty();
    }

    /** Si {@code viewer} puede ver ese ticket (nivel y prioridad), con sus permisos de ahora. */
    default boolean canSee(Permissible viewer, int id) {
        return false;
    }

    /**
     * Si ese ticket se puede ensenar a alguien cuyos permisos no se pueden consultar (el staff
     * fuera del juego): solo los que no exigen mas que gestionar reportes.
     */
    default boolean needsNoExtraPermission(int id) {
        return false;
    }

    // ---- Lo que un bot externo (Discord) hace con los tickets ---------------------------------

    /**
     * Un ticket tal como lo necesita quien lo gestiona desde fuera.
     *
     * @param status    el estado tal cual lo escribe el proveedor
     * @param free      si nadie lo atiende todavia
     * @param levelName el nombre del nivel de escalado, vacio si el ticket esta en el base
     */
    record TicketDetail(int id, String status, String target, String targetDisplay, String reporter,
                        String reason, String handler, String note, boolean priority, boolean free,
                        int level, String levelName) {
    }

    /** Un mensaje de la conversacion de un ticket. */
    record TicketMessage(String author, boolean staff, String text) {
    }

    /** Lo que se puede hacer con un ticket desde fuera. */
    enum TicketAction { TAKE, PENDING, RESOLVE, REJECT, RELEASE, REPLY, REOPEN }

    enum TicketResult { OK, NOT_FOUND, CLOSED, TAKEN, NOT_YOURS, MAX_LEVEL }

    /** @param ticket el ticket tal como quedo (o como estaba si no se pudo); puede ser null */
    record TicketOutcome(TicketResult result, TicketDetail ticket) {
        public boolean ok() {
            return result == TicketResult.OK;
        }
    }

    /** Los tickets sin cerrar, con todos sus datos. */
    default List<TicketDetail> openDetails() {
        return List.of();
    }

    default Optional<TicketDetail> detail(int id) {
        return Optional.empty();
    }

    /** La conversacion del ticket, de mas antigua a mas nueva. */
    default List<TicketMessage> conversation(int id) {
        return List.of();
    }

    /**
     * Actua sobre un ticket en nombre de alguien que ya fue autorizado fuera (el canal y el rol de
     * Discord): no hay nivel que mirar, pero vale la regla de una persona por ticket.
     *
     * @param handler quien firma la accion
     * @param text    la nota de cierre, o el mensaje si la accion es {@code REPLY}
     */
    default TicketOutcome perform(TicketAction action, int id, String handler, String text) {
        return new TicketOutcome(TicketResult.NOT_FOUND, null);
    }
}
