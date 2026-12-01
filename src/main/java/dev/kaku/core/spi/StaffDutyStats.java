package dev.kaku.core.spi;

/**
 * Las horas de servicio del staff. Lo ofrece quien las mide (hoy Chatalyst, con
 * {@code Staff_Activity.Enabled}) y lo lee el panel web.
 *
 * <p>Sin proveedor ({@link #NONE}) no corre y su foto es un objeto vacio.
 *
 * @since API 2
 */
public interface StaffDutyStats {

    /** El que se usa cuando nadie ofrece el servicio. */
    StaffDutyStats NONE = new StaffDutyStats() {
    };

    /** Si se esta midiendo ahora mismo. */
    default boolean running() {
        return false;
    }

    /** La foto actual como un objeto JSON (texto). {@code "{}"} si no hay nada que ensenar. */
    default String snapshotJson() {
        return "{}";
    }
}
