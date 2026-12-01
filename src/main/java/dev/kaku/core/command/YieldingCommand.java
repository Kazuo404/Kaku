package dev.kaku.core.command;

import org.bukkit.command.Command;
import org.bukkit.command.PluginIdentifiableCommand;

import java.util.Map;

/**
 * Un comando que solo enseña un texto o lanza unos comandos de consola que escribio el dueño (los
 * {@code Command_Aliases} de Chatalyst: {@code /discord} con la invitacion, {@code /web}...).
 *
 * <p>Cede su palabra a un comando de verdad de un plugin de la familia. El {@code /discord} de
 * ejemplo de Chatalyst se quedaba la palabra porque Chatalyst arranca antes, y el
 * {@code /discord link} de Hashi (vincular la cuenta) dejaba de existir en una instalacion nueva.
 * El de texto sigue respondiendo por su forma con prefijo ({@code /chatalyst:discord}) y por sus
 * otras palabras ({@code /dc}).
 */
public interface YieldingCommand {

    /**
     * Si {@code label} lo tiene un comando que cede, se lo quita.
     *
     * @return el plugin del comando que la tenia, o {@code null} si no habia nada que ceder
     */
    static String yieldLabel(Map<String, Command> known, String label) {
        Command holder = known.get(label);
        if (!(holder instanceof YieldingCommand)) return null;
        try {
            known.remove(label);
        } catch (UnsupportedOperationException immutable) {
            return null;
        }
        return holder instanceof PluginIdentifiableCommand owned ? owned.getPlugin().getName() : "?";
    }
}
