package dev.kaku.core.spi;

/**
 * Un aviso para el equipo de staff fuera del juego (hoy, el canal de staff de Discord).
 *
 * <p>Lo ofrece quien tenga un canal por el que mandarlo; lo usa cualquier funcion que quiera
 * dejar constancia de algo que requiere atencion (una compra que no se pudo entregar, el
 * ganador de un sorteo). Sin proveedor el aviso se pierde en silencio: es informativo, nunca
 * la unica constancia de nada.
 */
@FunctionalInterface
public interface StaffAlerts {

    /** El que se usa cuando nadie ofrece el servicio. */
    StaffAlerts NONE = message -> {
    };

    /** @param message texto plano, sin formato de Minecraft */
    void alert(String message);
}
