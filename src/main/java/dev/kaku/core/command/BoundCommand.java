package dev.kaku.core.command;

import org.bukkit.command.Command;
import org.bukkit.command.CommandException;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginIdentifiableCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Un comando del catalogo, ya en el mapa del servidor y atado a quien lo atiende.
 *
 * <p>Se comporta como el {@code PluginCommand} que el servidor creaba desde {@code plugin.yml},
 * porque quien atiende estos comandos se escribio contando con el:
 * <ul>
 *   <li>comprueba el permiso antes de entrar (lo necesitan los que no lo miran por su cuenta,
 *       y es el unico freno para quien llega por {@code dispatchCommand} o
 *       {@code performCommand}: a esos el arbol de comandos del cliente no les aplica);</li>
 *   <li>si quien lo atiende devuelve {@code false}, ensena el uso;</li>
 *   <li>si el autocompletado devuelve {@code null}, ofrece los jugadores conectados;</li>
 *   <li>no hace nada con el plugin apagado, y envuelve cualquier fallo diciendo de que comando
 *       y de que plugin viene.</li>
 * </ul>
 * Y le pasa a quien lo atiende el {@code Command} de verdad, nunca {@code null}: varios
 * comandos comparten clase y se distinguen por {@code command.getName()}.
 */
public final class BoundCommand extends Command implements PluginIdentifiableCommand {

    private final Plugin owner;
    private final CommandSpec spec;
    private final DeclaredCommands registry;
    private final TabCompleter fallbackCompleter;
    private volatile CommandExecutor executor;
    private volatile TabCompleter completer;

    BoundCommand(Plugin owner, CommandSpec spec, DeclaredCommands registry, TabCompleter fallbackCompleter) {
        super(spec.name(), spec.description(), spec.usage(), spec.aliases());
        this.owner = owner;
        this.spec = spec;
        this.registry = registry;
        this.fallbackCompleter = fallbackCompleter;
        this.completer = fallbackCompleter;
        if (spec.permission() != null) setPermission(spec.permission());
    }

    /** Quien lo atiende desde ahora. Si tambien sabe autocompletar, se usa; si no, el de reserva. */
    void bind(CommandExecutor handler) {
        this.completer = handler instanceof TabCompleter own ? own : fallbackCompleter;
        this.executor = handler;
    }

    public CommandSpec spec() {
        return spec;
    }

    /**
     * True si quien lo atiende sabe autocompletar por su cuenta (no el de reserva). Entonces lo
     * que sugiere es deliberado, por ejemplo filtrado por permiso: una guia de uso que rellene
     * cuando no sugiere nada no debe volver a ofrecer las palabras que el decidio callar.
     *
     * @since API 2
     */
    public boolean hasOwnCompleter() {
        TabCompleter current = completer;
        return current != null && current != fallbackCompleter;
    }

    /** El registro que lo dio de alta: asi cada uno reconoce los suyos en el mapa del servidor. */
    DeclaredCommands registry() {
        return registry;
    }

    @Override
    public boolean execute(@NotNull CommandSender sender, @NotNull String label, @NotNull String[] args) {
        if (!owner.isEnabled()) {
            throw new CommandException("Cannot execute command '" + label + "' in plugin "
                    + owner.getName() + " - plugin is disabled.");
        }
        if (!testPermission(sender)) return true;

        CommandExecutor handler = executor;
        boolean handled;
        try {
            // Sin nadie detras (un modulo que no llego a encender) se queda en ensenar el uso,
            // que es lo que hacia el servidor con un comando de plugin.yml sin ejecutor.
            handled = handler != null && handler.onCommand(sender, this, label, args);
        } catch (Throwable failure) {
            throw new CommandException("Unhandled exception executing command '" + label
                    + "' in plugin " + owner.getName(), failure);
        }
        if (!handled && !usageMessage.isEmpty()) {
            for (String line : usageMessage.replace("<command>", label).split("\n")) {
                sender.sendMessage(line);
            }
        }
        return handled;
    }

    @Override
    public @NotNull List<String> tabComplete(@NotNull CommandSender sender, @NotNull String alias,
                                             @NotNull String[] args) {
        List<String> completions = null;
        TabCompleter source = completer;
        try {
            if (source != null) completions = source.onTabComplete(sender, this, alias, args);
        } catch (Throwable failure) {
            StringBuilder typed = new StringBuilder("/").append(alias);
            for (String arg : args) typed.append(' ').append(arg);
            throw new CommandException("Unhandled exception during tab completion for command '"
                    + typed + "' in plugin " + owner.getName(), failure);
        }
        // null significa "no se": el servidor ofrece entonces los jugadores conectados.
        return completions != null ? completions : super.tabComplete(sender, alias, args);
    }

    @Override
    public @NotNull Plugin getPlugin() {
        return owner;
    }
}
