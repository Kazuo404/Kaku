package dev.kaku.core.addon;

import dev.kaku.core.module.ModuleRegistry;

/**
 * Una pieza opcional que viene dentro del jar: Market, Guard, Panel...
 *
 * <p>Cada addon es un modulo de Gradle aparte, con su propio codigo y sus tests, y solo puede
 * usar el core y sus contratos. Al compilar se elige cuales entran en el jar; el plugin los
 * descubre con {@link java.util.ServiceLoader} (cada addon se declara en
 * {@code META-INF/services/dev.kaku.core.addon.Addon}) y enciende los que encuentre y esten
 * permitidos. Quitar un addon del jar basta para que no exista: nada del core lo nombra.
 */
public interface Addon {

    /** Identificador estable, en minusculas y sin espacios ({@code market}). Es el que se usa
     *  para permitirlo o no, asi que no debe cambiar entre versiones. */
    String id();

    /** Nombre para mostrar ({@code Chatalyst Market}). */
    String name();

    /**
     * Enciende sus modulos en {@code modules}. El anfitrion ya arranco todo lo suyo. Los modulos
     * que se enciendan aqui se recargan y se apagan con los demas, en orden inverso.
     */
    void enable(ModuleRegistry modules);
}
