package dev.kaku.core.spi;

import org.bukkit.command.CommandSender;
import org.bukkit.plugin.Plugin;

import java.util.List;

/**
 * Una pieza de la familia (Chatalyst, Ichiba, Matsuri, Mado...) tal como Kaku la ve desde
 * {@code /kaku}: lo unico que Kaku necesita para ensenarla, diagnosticarla, ayudar con sus
 * comandos y recargarla, sin que ningun plugin de pago dependa de otro.
 *
 * <p>Se entrega con {@code Kaku.get().family().join(piece)} al encender y se retira con
 * {@code leave(plugin)} al apagar (Kaku tambien lo hace solo al ver el
 * {@code PluginDisableEvent}).
 *
 * <p>Todo gancho corre aislado: si lanza una excepcion (o un {@link LinkageError}, porque la
 * pieza se descargo), Kaku guarda el fallo como texto, deja la pieza como averiada y sigue con
 * las demas. {@link #status} y {@link #help} solo pueden leer memoria: nada de E/S ni de
 * entidades de otra region (Folia).
 *
 * @since API 2
 */
public interface FamilyPiece {

    /** Su nombre de plugin en minusculas: {@code "ichiba"}. */
    String id();

    Plugin plugin();

    /**
     * Lineas de {@code /kaku status} bajo esta pieza, en MiniMessage y ya traducidas para
     * {@code viewer}. Cuando nadie concreto mira (el doctor, la linea del arranque, una recarga)
     * Kaku pasa la consola. Solo memoria: puede llamarse desde cualquier hilo.
     */
    default List<String> status(CommandSender viewer) {
        return List.of();
    }

    /**
     * Ids (o nombres) de los addons que esta pieza lleva dentro de su jar y ya cuenta en su
     * {@link #status}: {@code /kaku} no los lista aparte como piezas que no avisan. Solo memoria.
     *
     * @since API 2
     */
    default List<String> bundledAddons() {
        return List.of();
    }

    /** Si {@link #reload} hace algo; Kaku no la recarga (y lo dice) si es false. */
    default boolean reloadable() {
        return false;
    }

    /** Lo mismo que su {@code /<id> reload}. Corre en el hilo global. */
    default void reload(CommandSender requester) {
    }

    /** Problemas a anadir a {@code /kaku doctor}, en ingles y una frase cada uno (como {@link ConfigCheck}). */
    default List<String> diagnose() {
        return List.of();
    }

    /** Lineas de ayuda que Kaku no puede deducir de los comandos con permiso fijo de la pieza. */
    default List<HelpLine> help() {
        return List.of();
    }

    /** True: Kaku no saca ayuda automatica de esta pieza, solo lo que aporte {@link #help}. */
    default boolean ownHelpOnly() {
        return false;
    }

    /**
     * Una linea de ayuda.
     *
     * @param id         comando de su {@code commands.yml} o {@code defaultName} de su
     *                   {@code Spec}; Kaku le pone delante la palabra que llega HOY ({@code /msg},
     *                   {@code /chatalyst:msg}, {@code /tienda}) y oculta la linea si su funcion
     *                   esta apagada
     * @param args       lo que va detras ({@code "reload"}, {@code "<player>"}), {@code ""} si
     *                   nada, {@code null} oculta la linea automatica de ese id
     * @param permission {@code null} = todos; varios separados por {@code ;}, basta uno
     * @param textKey    clave {@code help.cmd-...} en el lang del dueno; si falta, se usa
     *                   {@code fallback} (en ingles)
     */
    record HelpLine(String id, String args, String permission, String textKey, String fallback) {
    }
}
