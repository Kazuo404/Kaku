package dev.kaku.core.spi;

import java.util.List;

/**
 * Los interruptores de funciones de un plugin: cuales hay, si estan encendidas y poder cambiarlas.
 * Lo ofrece cada plugin con las suyas y lo usa el panel web, que asi no escribe la config de
 * nadie por su cuenta.
 *
 * <p>Sin proveedor ({@link #NONE}) no hay funciones y nada se puede cambiar.
 *
 * @since API 2
 */
public interface FeatureCatalog {

    /** El que se usa cuando nadie ofrece el servicio. */
    FeatureCatalog NONE = new FeatureCatalog() {
    };

    /**
     * Una funcion.
     *
     * @param configPath la clave del interruptor en su archivo ({@code Seccion.Enabled})
     * @param file       el archivo donde vive
     */
    record Feature(String label, String configPath, String file, boolean enabled) {
    }

    default List<Feature> all() {
        return List.of();
    }

    /**
     * Enciende o apaga una funcion y guarda el archivo. Solo acepta claves de {@link #all()}.
     * Se llama desde el hilo global del servidor.
     *
     * @return true si quedo guardado
     */
    default boolean setEnabled(String configPath, boolean enabled) {
        return false;
    }
}
