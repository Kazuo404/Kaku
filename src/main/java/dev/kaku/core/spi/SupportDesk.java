package dev.kaku.core.spi;

import org.bukkit.entity.Player;

/**
 * La mesa de soporte del staff ({@code /support}): una conversacion privada entre un jugador y un
 * miembro del staff, en cualquier servidor de la red. La lleva la moderacion (Mamori). El chat
 * (Chatalyst) solo detecta en el canal general las preguntas del tipo "algun admin?" y le pasa
 * la peticion por aqui.
 *
 * <p>Sin proveedor ({@link #NONE}) no hay mesa: la peticion no se abre ({@link Result#UNAVAILABLE})
 * y el mensaje sigue su camino por el chat normal.
 *
 * @since API 5
 */
public interface SupportDesk {

    /** El que se usa cuando nadie ofrece el servicio. */
    SupportDesk NONE = new SupportDesk() {
    };

    /** Lo que paso con una peticion. */
    enum Result {
        /** Abierta: el staff ya la ve. El mensaje no debe salir al chat publico. */
        CREATED,
        /** Ya tenia una esperando. El mensaje tampoco sale. */
        ALREADY_WAITING,
        /** Ya esta hablando con el staff: el chat lo lleva la conversacion. */
        IN_SESSION,
        /** No hay mesa (apagada o sin proveedor): el mensaje sigue por el chat normal. */
        UNAVAILABLE
    }

    /**
     * Abre una peticion de soporte de {@code player}.
     *
     * @param group   el rango que nombro ("admin", "helper"...), solo informativo
     * @param message lo que escribio, en texto plano
     */
    default Result request(Player player, String group, String message) {
        return Result.UNAVAILABLE;
    }

    /** Si {@code player} atiende peticiones de soporte (no tiene sentido que abra una). */
    default boolean isStaff(Player player) {
        return false;
    }

    /**
     * Si el jugador ya esta hablando con el staff (lo que {@link #request} contestaria con
     * {@link Result#IN_SESSION}): ahi lo que escribe es de la conversacion, y el chat no debe tratarlo como una peticion nueva ni
     * cortarlo por la espera entre peticiones. Solo consulta, no abre nada. Seguro fuera del
     * hilo del jugador (el chat es async). Sin implementar responde false, como antes.
     *
     * @since API 5
     */
    default boolean inSession(java.util.UUID player) {
        return false;
    }
}
