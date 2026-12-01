package dev.kaku.core.spi;

import java.util.UUID;

/**
 * Si un jugador esta ausente. Lo usa quien no quiera contar a los ausentes (sorteos, repartos).
 *
 * <p>El core publica siempre uno que mira el AFK de Essentials o CMI; la funcion de AFK propia
 * lo sustituye mientras esta encendida por uno que suma el suyo. {@link #NONE} solo se ve antes
 * de que el plugin termine de arrancar o en tests.
 */
@FunctionalInterface
public interface AfkStatus {

    /** El que se usa cuando nadie ofrece el servicio. */
    AfkStatus NONE = player -> false;

    boolean isAfk(UUID player);
}
