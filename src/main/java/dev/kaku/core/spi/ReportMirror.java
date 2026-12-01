package dev.kaku.core.spi;

import java.util.UUID;

/**
 * Refleja los reportes de jugadores fuera del juego (hoy, en el canal de staff de Discord y por
 * mensaje directo al reportante).
 *
 * <p>Lo ofrece quien tenga ese canal; lo usa el sistema de reportes. Sin proveedor los reportes
 * siguen funcionando dentro del juego y nada sale fuera.
 */
public interface ReportMirror {

    /** El que se usa cuando nadie ofrece el servicio. */
    ReportMirror NONE = new ReportMirror() {
        @Override
        public void created(int id, String reporter, String target, String reason,
                            String reporterUuid, String targetUuid) {
        }

        @Override
        public void updated(String plainText, boolean priority) {
        }

        @Override
        public void messageReporter(UUID reporter, String message) {
        }
    };

    /**
     * Un reporte nuevo.
     *
     * @param reporterUuid quien lo envio, y {@code targetUuid} a quien se reporto; cualquiera
     *                     de los dos puede ser null en un reporte antiguo que no lo guardo
     */
    void created(int id, String reporter, String target, String reason,
                 String reporterUuid, String targetUuid);

    /**
     * Novedad en un reporte ya abierto (respuesta del reportante, cambio de estado).
     *
     * @param plainText texto plano, sin formato de Minecraft
     * @param priority  true si pide atencion inmediata
     */
    void updated(String plainText, boolean priority);

    /** Mensaje privado al reportante por el canal externo, si tiene uno vinculado. */
    void messageReporter(UUID reporter, String message);
}
