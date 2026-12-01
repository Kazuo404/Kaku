package dev.kaku.core.service;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;

/**
 * Lo que cada pieza tiene listo para usarse, por nombre.
 *
 * <p>Sirve a quien necesita saber si algo se puede anunciar o enlazar sin conocer a quien lo
 * hace: el bot de respuestas no debe mandar a nadie a {@code /alquilar} si el addon de
 * alquileres no esta instalado o no tiene ofertas escritas. Una funcion que nadie ha declarado
 * no esta lista: asi desinstalar un addon basta para que deje de anunciarse.
 */
public final class Features {

    private final Map<String, BooleanSupplier> declared = new ConcurrentHashMap<>();

    /** Declara {@code name}; {@code ready} se consulta cada vez, para reflejar la config actual. */
    public void declare(String name, BooleanSupplier ready) {
        declared.put(Objects.requireNonNull(name, "name"), Objects.requireNonNull(ready, "ready"));
    }

    public void retire(String name) {
        declared.remove(name);
    }

    /** False si nadie la declaro, si dice que no, o si preguntarle falla. */
    public boolean ready(String name) {
        BooleanSupplier supplier = declared.get(name);
        if (supplier == null) return false;
        try {
            return supplier.getAsBoolean();
        } catch (RuntimeException | LinkageError broken) {
            // LinkageError: la pieza se descargo y su clase ya no carga (como ConfigChecks.run).
            return false;
        }
    }
}
