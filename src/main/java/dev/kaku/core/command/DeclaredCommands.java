package dev.kaku.core.command;

import dev.kaku.core.command.CommandTreeSync;
import dev.kaku.core.command.KakuReservation;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandMap;
import org.bukkit.command.PluginIdentifiableCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.ServerLoadEvent;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;

/**
 * Los comandos que un plugin declara en su {@link CommandCatalog}, puestos en el servidor por
 * el propio plugin.
 *
 * <p>Sustituye a dos cosas: al servidor registrando el bloque {@code commands:} de
 * {@code plugin.yml}, y al paso posterior que quitaba del mapa los comandos de las funciones
 * apagadas. Hace lo mismo que hacian, en el mismo orden, con una diferencia que es el motivo
 * del cambio: los comandos solo existen cuando el plugin ha arrancado de verdad.
 *
 * <ol>
 *   <li>{@link #registerAll()}: al empezar el arranque (ya pasados el core y la licencia) se
 *       dan de alta TODOS, como hacia el servidor. Van antes que nada mas del plugin, asi que
 *       las palabras se reparten con los demas plugins igual que antes.</li>
 *   <li>{@link #bind}: cada funcion ata el suyo a quien lo atiende.</li>
 *   <li>{@link #apply()}: cuando el servidor ha terminado de cargar, y en cada recarga, los
 *       comandos cuya funcion esta apagada se quitan del mapa (y vuelven al encenderla).</li>
 * </ol>
 */
public final class DeclaredCommands implements Listener {

    /** Para quien solo tiene el plugin a mano (el informe de conflictos, el doctor). */
    private static final Map<Plugin, DeclaredCommands> BY_PLUGIN = new ConcurrentHashMap<>();

    private final Plugin plugin;
    private final CommandCatalog catalog;
    private final TabCompleter fallbackCompleter;
    private final String namespace;
    /** Nombre del comando -> el comando, en el orden del catalogo. */
    private final Map<String, BoundCommand> commands = new LinkedHashMap<>();
    /** Etiquetas que se quitaron por estar su funcion apagada, para devolverlas tal cual. */
    private final Map<String, Command> hidden = new LinkedHashMap<>();
    /** El comando de otro plugin que se puso de respaldo en cada palabra al apagar la funcion. */
    private final Map<String, Command> lent = new LinkedHashMap<>();
    /**
     * Condiciones de codigo que se suman al interruptor del catalogo (ver {@link #gate}). Se
     * leen fuera del cerrojo ({@link #enabled} lo llama el informe de conflictos): mapa
     * concurrente.
     */
    private final Map<String, BooleanSupplier> gates = new ConcurrentHashMap<>();

    /**
     * @param fallbackCompleter el autocompletado de los comandos cuyo ejecutor no trae uno
     *                          propio, o {@code null} para el del servidor (jugadores)
     */
    public DeclaredCommands(Plugin plugin, CommandCatalog catalog, TabCompleter fallbackCompleter) {
        this.plugin = plugin;
        this.catalog = catalog;
        this.fallbackCompleter = fallbackCompleter;
        this.namespace = plugin.getName().toLowerCase(Locale.ROOT);
    }

    /** El registro de ese plugin, o {@code null} si no declara comandos por esta via. */
    public static DeclaredCommands of(Plugin plugin) {
        return BY_PLUGIN.get(plugin);
    }

    /**
     * Da de alta todos los comandos del catalogo, todavia sin nadie detras. Es la llamada que
     * hacia el servidor con {@code plugin.yml}: una palabra libre es nuestra, una que ya es el
     * nombre de un comando de otro plugin se queda con el, y la forma {@code plugin:comando}
     * funciona siempre.
     */
    public synchronized void registerAll() {
        if (!commands.isEmpty()) return;
        CommandMap map = plugin.getServer().getCommandMap();
        for (CommandSpec spec : catalog.specs()) {
            // Una palabra que Kaku guardaba de reserva (compras sin tienda) es de su dueno: la
            // reserva se retira y la palabra queda libre para este comando.
            for (String label : spec.labels()) {
                KakuReservation.release(map.getKnownCommands(), label);
                // Un comando de texto del dueño (Command_Aliases) cede la palabra a este.
                String gaveWay = YieldingCommand.yieldLabel(map.getKnownCommands(), label);
                if (gaveWay != null) {
                    plugin.getLogger().info("/" + label + " is " + plugin.getName() + "'s now. The"
                            + " custom /" + label + " left in " + gaveWay + "'s Command_Aliases only"
                            + " answers /" + gaveWay.toLowerCase(Locale.ROOT) + ":" + label
                            + " and its aliases; delete it there if you no longer need it.");
                }
            }
            BoundCommand command = new BoundCommand(plugin, spec, this, fallbackCompleter);
            map.register(namespace, command);
            commands.put(spec.name(), command);
        }
        BY_PLUGIN.put(plugin, this);
    }

    /**
     * Ata un comando del catalogo a quien lo atiende.
     *
     * @throws IllegalArgumentException si el catalogo no lo declara: es un error de programacion
     *                                  (un nombre mal escrito), y callarlo dejaria un comando
     *                                  que no existe sin que nadie se entere
     */
    public synchronized void bind(String name, CommandExecutor executor) {
        BoundCommand command = commands.get(name.toLowerCase(Locale.ROOT));
        if (command == null) {
            throw new IllegalArgumentException("/" + name + " is not declared in "
                    + CommandCatalog.RESOURCE + " of " + plugin.getName());
        }
        command.bind(executor);
    }

    /** Si ese comando lo dio de alta este registro. */
    public boolean owns(Command command) {
        return command instanceof BoundCommand bound && bound.registry() == this;
    }

    /** Lo que declara el plugin, este encendido o no. */
    public Collection<CommandSpec> specs() {
        return catalog.specs();
    }

    /**
     * Una condicion que el catalogo no puede expresar, sumada (Y logico) a su interruptor
     * {@code enabled-by}: el comando existe solo si los dos dicen que si. Es para lo que se
     * decide al arrancar segun el servidor, no segun la configuracion: el mercado propio que
     * cede {@code /ah} a otro plugin de subastas aunque {@code Market.Enabled} siga a true.
     *
     * <p>Vale tambien para un comando sin interruptor. Se consulta en cada {@link #apply()} y
     * en {@link #enabled}; volver a llamarlo con el mismo nombre sustituye la condicion.
     *
     * @throws IllegalArgumentException si el catalogo no declara ese comando, como {@link #bind}
     */
    public void gate(String name, BooleanSupplier on) {
        Objects.requireNonNull(on, "on");
        CommandSpec spec = catalog.spec(name);
        if (spec == null) {
            throw new IllegalArgumentException("/" + name + " is not declared in "
                    + CommandCatalog.RESOURCE + " of " + plugin.getName());
        }
        gates.put(spec.name(), on);
    }

    /**
     * Si la funcion de ese comando esta encendida ahora: su interruptor del catalogo (los que
     * no tienen, siempre) y, si la hay, su {@link #gate compuerta}.
     */
    public boolean enabled(CommandSpec spec) {
        boolean toggled = !spec.gated()
                || plugin.getConfig().getBoolean(spec.toggle().path(), spec.toggle().byDefault());
        return toggled && gateAllows(spec);
    }

    /**
     * La palabra con la que el comando responde HOY: {@code ah} si es nuestra, {@code ichiba:ah}
     * si otro plugin se quedo con la llana, o {@code null} con su funcion apagada. Solo lee
     * memoria (el mapa de comandos y la configuracion): vale para ensenarla a quien pregunta.
     *
     * @since API 2
     */
    public synchronized String liveLabel(CommandSpec spec) {
        if (!enabled(spec)) return null;
        BoundCommand mine = commands.get(spec.name());
        if (mine == null) return null;
        Map<String, Command> known = plugin.getServer().getCommandMap().getKnownCommands();
        for (String label : spec.labels()) {
            if (known.get(label) == mine) return label;
        }
        return namespace + ":" + spec.name();
    }

    /** Si algo puede apagarlo: interruptor o compuerta. Lo que no, {@link #apply()} ni lo mira. */
    private boolean switchable(CommandSpec spec) {
        return spec.gated() || gates.containsKey(spec.name());
    }

    private boolean gateAllows(CommandSpec spec) {
        BooleanSupplier gate = gates.get(spec.name());
        if (gate == null) return true;
        try {
            return gate.getAsBoolean();
        } catch (RuntimeException broken) {
            // Una compuerta rota no puede quitarle al servidor un comando que la configuracion
            // tiene encendido: se queda como si no hubiera compuerta, y se dice.
            plugin.getLogger().warning("The condition for /" + spec.name() + " failed ("
                    + broken + "); treating it as on.");
            return true;
        }
    }

    /**
     * Otro plugin que carga despues puede quedarse con la palabra de una funcion apagada (asi
     * volvia a salir {@code /itemname}: Essentials lo tomaba como alias de su
     * {@code /itemrename}). Por eso se repasa cuando todos han terminado de cargar.
     */
    @EventHandler
    public void onServerLoad(ServerLoadEvent event) {
        apply();
    }

    /**
     * Quita o devuelve cada comando segun la configuracion de ahora mismo.
     *
     * <p>Con la funcion apagada el comando no existe para nadie: ni al escribir {@code /}, ni
     * con TAB, ni ejecutandolo. Solo se tocan las etiquetas que siguen apuntando a NUESTRO
     * comando; al soltar una, si otro plugin tiene un comando con ese nombre
     * ({@code essentials:afk}), la palabra pasa a el en vez de quedarse vacia. La excepcion son
     * los marcados {@code strip-foreign-when-off}: ahi la palabra debe desaparecer del todo.
     */
    public synchronized void apply() {
        Map<String, Command> known = plugin.getServer().getCommandMap().getKnownCommands();
        boolean changed = false;
        List<String> off = new ArrayList<>();
        for (BoundCommand command : commands.values()) {
            CommandSpec spec = command.spec();
            if (!switchable(spec)) continue;
            boolean on = enabled(spec);
            for (String label : labelsOf(command)) {
                boolean stripped = spec.stripForeignWhenOff() && label.equals(spec.name());
                if (on) {
                    Command back = hidden.remove(label);
                    Command lentOut = lent.remove(label);
                    Command now = known.get(label);
                    // Era nuestra: se recupera aunque la tenga el comando de respaldo puesto al
                    // apagar, o alguien que solo la tiene de alias. Lo que no se pisa es otro
                    // plugin cuyo comando se LLAMA asi y la tomo mientras estaba libre: es la
                    // misma regla que el servidor aplica al registrar (y que registerAll respeta).
                    if (back != null && now != back) {
                        if (now != null && now != lentOut && isForeign(now) && namedAs(now, label)) {
                            plugin.getLogger().warning("/" + label + " now belongs to "
                                    + ownerName(now) + ", so " + plugin.getName()
                                    + " did not take it back. Use /" + namespace + ":" + label + ".");
                        } else {
                            known.put(label, back);
                            changed = true;
                        }
                    }
                } else if (stripped && isForeign(known.get(label))) {
                    // Otro plugin sobre la palabra de una funcion apagada: fuera tambien (su
                    // forma plugin:comando se queda).
                    try {
                        known.remove(label);
                        changed = true;
                    } catch (UnsupportedOperationException immutable) {
                        // mapa inmutable: se queda como esta
                    }
                } else if (known.get(label) == command) {
                    try {
                        known.remove(label);
                        hidden.put(label, command);
                        changed = true;
                        Command fallback = stripped ? null : fallback(known, label);
                        if (fallback != null) {
                            known.put(label, fallback);
                            lent.put(label, fallback);
                        }
                    } catch (UnsupportedOperationException immutable) {
                        plugin.getLogger().warning("Could not hide /" + label
                                + ": this server does not allow removing commands at runtime.");
                    }
                }
            }
            if (!on) off.add(spec.name());
        }
        if (changed) {
            CommandTreeSync.request(plugin);
            if (!off.isEmpty()) {
                plugin.getLogger().info("Commands of disabled features hidden: /"
                        + String.join(", /", off));
            }
        }
    }

    /**
     * Retira del servidor todo lo que este registro dio de alta. Al apagarse el plugin: sin
     * esto sus comandos seguirian ocupando palabras con un plugin apagado detras.
     *
     * <p>Como {@link #apply()} al apagar una funcion: cada palabra llana que suelta pasa al
     * comando de otro plugin con ese nombre, si lo hay ({@code /msg} vuelve a
     * {@code essentials:msg} en vez de quedarse en "comando desconocido"), y se pide un reenvio
     * del arbol para que los clientes conectados dejen de ver en el TAB lo que ya no existe.
     */
    public synchronized void unregisterAll() {
        BY_PLUGIN.remove(plugin, this);
        if (commands.isEmpty()) return;
        CommandMap map = plugin.getServer().getCommandMap();
        Map<String, Command> known = map.getKnownCommands();
        // No entrySet().removeIf: en Paper el mapa es una vista cuyo iterador rechaza el borrado.
        List<String> ours = new ArrayList<>();
        for (var entry : new LinkedHashSet<>(known.entrySet())) {
            if (owns(entry.getValue())) ours.add(entry.getKey());
        }
        boolean changed = false;
        for (String key : ours) {
            try {
                known.remove(key);
                changed = true;
            } catch (UnsupportedOperationException immutable) {
                // Nada mas que intentar: el comando se niega solo con el plugin apagado.
                continue;
            }
            // El plugin se va: aqui ya no hay funcion que "deba desaparecer del todo"
            // (strip-foreign-when-off), asi que toda palabra llana vuelve a quien la tenga.
            Command fallback = fallback(known, key);
            if (fallback != null) known.put(key, fallback);
        }
        for (BoundCommand command : commands.values()) command.unregister(map);
        commands.clear();
        hidden.clear();
        lent.clear();
        if (changed) CommandTreeSync.request(plugin);
    }

    /**
     * Si es de otro: un comando de otro plugin, o uno que no dice de quien es (los del juego).
     * Lo que este plugin pone en el mapa por otras vias (los alias de {@code Command_Aliases},
     * la suite de staff) no es ajeno porque se identifica con este plugin; tampoco es
     * {@link #owns suyo}: eso solo lo son los {@link BoundCommand} de este registro.
     */
    private boolean isForeign(Command current) {
        return current != null
                && !(current instanceof PluginIdentifiableCommand owned && owned.getPlugin() == plugin);
    }

    /** Si ese comando se llama asi (no solo lo tiene de alias). */
    private static boolean namedAs(Command command, String label) {
        return command.getName().equalsIgnoreCase(label);
    }

    private static String ownerName(Command command) {
        return command instanceof PluginIdentifiableCommand owned
                ? owned.getPlugin().getName() : command.getClass().getSimpleName();
    }

    /**
     * El comando de otro plugin con ese nombre, para no dejar la palabra vacia.
     *
     * <p>Con la regla del propio servidor: un comando de plugin pisa al del juego. Las claves
     * {@code minecraft:*} se dan de alta antes que las de ningun plugin, asi que quedarse con
     * el primero que casa devolvia {@code /msg} al susurro vanilla aunque Essentials tuviera el
     * suyo. Orden: 1) de otro plugin y se llama asi; 2) de otro plugin que la tiene de alias;
     * 3) solo si no hay ninguno, el que no es de ningun plugin (el del juego).
     */
    private Command fallback(Map<String, Command> known, String label) {
        if (label.indexOf(':') >= 0) return null;
        Command aliased = null;
        Command unowned = null;
        for (var entry : new LinkedHashMap<>(known).entrySet()) {
            String key = entry.getKey();
            if (!key.endsWith(":" + label) || key.startsWith(namespace + ":")) continue;
            Command candidate = entry.getValue();
            if (!isForeign(candidate)) continue;
            if (!(candidate instanceof PluginIdentifiableCommand)) {
                if (unowned == null) unowned = candidate;
            } else if (namedAs(candidate, label)) {
                return candidate;
            } else if (aliased == null) {
                aliased = candidate;
            }
        }
        return aliased != null ? aliased : unowned;
    }

    /**
     * Cada palabra que el comando declara, sola y con el espacio de nombres del plugin.
     *
     * <p>Las que DECLARA, no las que tiene activas ({@code getAliases()}): cuando la palabra de
     * un alias ya era de otro plugin, el servidor lo saca de los activos pero deja registrada
     * su forma {@code plugin:alias}. Mirando solo los activos, esa forma seguia llevando al
     * comando con la funcion apagada. Recorrer de mas no toca nada ajeno: solo se actua sobre
     * una etiqueta que apunta a nuestro comando.
     */
    private List<String> labelsOf(BoundCommand command) {
        List<String> declared = command.spec().labels();
        List<String> out = new ArrayList<>(declared.size() * 2);
        for (String label : declared) {
            out.add(label);
            out.add(namespace + ":" + label);
        }
        return out;
    }
}
