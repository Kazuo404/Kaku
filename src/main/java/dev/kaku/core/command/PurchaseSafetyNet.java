package dev.kaku.core.command;

import dev.kaku.core.family.Family;
import dev.kaku.core.spi.ShopBridgeQueue;
import dev.kaku.core.spi.StaffAlerts;
import dev.kaku.core.db.StorageManager;
import dev.kaku.core.lang.Lang;
import org.bukkit.command.Command;
import org.bukkit.command.CommandMap;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.command.PluginIdentifiableCommand;
import org.bukkit.command.RemoteConsoleCommandSender;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.event.server.PluginEnableEvent;
import org.bukkit.event.server.ServerLoadEvent;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * La ultima red de las compras. Tebex ejecuta {@code ichiba tebex grant ...} (o
 * {@code ichiba store give ...}) y lo da por entregado; si Ichiba esta instalado pero no arranco,
 * la palabra no existe y la compra cobrada se pierde sin quedar en ninguna cola. Kaku esta
 * siempre (todos dependen de el), asi que cuando el servidor termina de cargar pone de RESERVA:
 * <ul>
 *   <li>{@code ichiba}: si Ichiba esta instalado y no arranco ({@link Family.State#NOT_STARTED})
 *       y la palabra quedo libre;</li>
 *   <li>{@code chatalyst}: si ademas Chatalyst no esta en marcha y la palabra quedo libre (con
 *       Ichiba en marcha la coge su respaldo; con Chatalyst, su puente).</li>
 * </ul>
 *
 * <p>Una ENTREGA que llega por la consola o por RCON se APARCA en {@link ShopBridgeQueue}, la
 * misma cola que Ichiba vacia al arrancar y en {@code /ichiba reload}: con una linea SEVERE y un
 * aviso al staff ({@link StaffAlerts}). Igual que el {@code parkOrWarn} de Ichiba. Cualquier otra
 * cosa (un jugador, una consulta como {@code status}) solo recibe un mensaje traducido.
 *
 * <p>La reserva CEDE: marcada con {@link KakuReservation}, quien registra la palabra de verdad
 * la retira ({@code DeclaredCommands}, {@link RuntimeCommandRegistrar}), y se retira tambien al
 * encenderse el dueno ({@link PluginEnableEvent}). Nunca duplica una entrega: la clave de la cola
 * es por paquete y transaccion.
 *
 * @since API 2
 */
public final class PurchaseSafetyNet implements Listener {

    static final String ICHIBA = "ichiba";
    static final String CHATALYST = "chatalyst";

    private final Plugin plugin;
    private final Family family;
    private final Supplier<StorageManager> storage;
    private final Supplier<StaffAlerts> alerts;
    /** Si el plugin con ese nombre esta instalado Y encendido. */
    private final Predicate<String> running;
    /** Planifica una tarea para el tick siguiente (planificador global de Kaku). */
    private final Consumer<Runnable> nextTick;
    private final Map<String, Reserve> reserves = new LinkedHashMap<>();

    public PurchaseSafetyNet(Plugin plugin, Family family, Supplier<StorageManager> storage,
                             Supplier<StaffAlerts> alerts, Predicate<String> running,
                             Consumer<Runnable> nextTick) {
        this.nextTick = nextTick;
        this.plugin = plugin;
        this.family = family;
        this.storage = storage;
        this.alerts = alerts;
        this.running = running;
    }

    /** Con el servidor ya cargado: cada palabra libre cuyo dueno no arranco. Idempotente. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onServerLoad(ServerLoadEvent event) {
        try {
            reserve();
        } catch (RuntimeException | LinkageError broken) {
            plugin.getLogger().warning("Could not set the purchase safety net: " + broken);
        }
    }

    /**
     * Ichiba o Chatalyst se encienden (PlugMan, /reload, arranque tardio). Paper lanza este evento
     * AUNQUE el plugin se apagara solo dentro de su onEnable, asi que no se retira nada a ciegas:
     * se vuelve a evaluar UN TICK DESPUES, cuando el estado ya es el definitivo.
     */
    @EventHandler
    public void onPluginEnable(PluginEnableEvent event) {
        recheckLater(event.getPlugin().getName());
    }

    /** El dueno se apaga en caliente: si ya no responde la palabra, la red se arma otra vez. */
    @EventHandler
    public void onPluginDisable(PluginDisableEvent event) {
        recheckLater(event.getPlugin().getName());
    }

    private void recheckLater(String pluginName) {
        String name = pluginName.toLowerCase(Locale.ROOT);
        if (!name.equals(ICHIBA) && !name.equals(CHATALYST)) return;
        try {
            nextTick.accept(() -> {
                try {
                    reserve();
                } catch (RuntimeException | LinkageError broken) {
                    plugin.getLogger().warning("Could not re-check the purchase safety net: "
                            + broken);
                }
            });
        } catch (RuntimeException | LinkageError rejected) {
            // Kaku se esta apagando: ya retira sus reservas en onDisable.
        }
    }

    /**
     * Pone las reservas que toquen ahora y quita las que ya no. Cada palabra se decide sola.
     * Publico para que quien arranca un plugin a mano pueda repasarlo.
     */
    public synchronized void reserve() {
        boolean ichibaDown = notStarted(ICHIBA) && !running.test("Ichiba");
        boolean chatalystDown = notStarted(CHATALYST);
        want(ICHIBA, ichibaDown, "Ichiba");
        // /chatalyst tambien lleva "chatalyst tebex|store ...": se guarda si cualquiera de los dos
        // no arranco (aunque Ichiba no este instalado y nadie vacie la cola hasta que lo este).
        want(CHATALYST, (ichibaDown || chatalystDown) && !running.test("Chatalyst"),
                ichibaDown ? "Ichiba" : "Chatalyst");
    }

    private boolean notStarted(String id) {
        return family.pieces().stream().anyMatch(
                piece -> piece.id().equals(id) && piece.state() == Family.State.NOT_STARTED);
    }

    /** Las palabras que Kaku tiene de reserva ahora mismo. */
    public synchronized List<String> reservedLabels() {
        return List.copyOf(reserves.keySet());
    }

    /** Quita todas (Kaku se apaga: no puede dejar comandos con un plugin apagado detras). */
    public synchronized void withdrawAll() {
        for (String label : List.copyOf(reserves.keySet())) withdraw(label);
    }

    private void want(String label, boolean wanted, String culprit) {
        if (!wanted) {
            withdraw(label);
            return;
        }
        if (reserves.containsKey(label)) return;
        CommandMap map = plugin.getServer().getCommandMap();
        // Solo una palabra libre: lo que otro plugin tenga ya es suyo.
        if (map.getKnownCommands().get(label) != null) return;
        Reserve command = new Reserve(label, culprit);
        if (!map.register(plugin.getName().toLowerCase(Locale.ROOT), command)
                || map.getKnownCommands().get(label) != command) {
            // Alguien se la quedo entre medias: queda solo la forma con prefijo, que se quita.
            command.withdraw(map.getKnownCommands());
            return;
        }
        reserves.put(label, command);
        CommandTreeSync.request(plugin);
        plugin.getLogger().warning("/" + label + " is not answered because " + culprit + " did not start:"
                + " Kaku answers it so a purchase sent to it is saved instead of lost.");
    }

    private synchronized void withdraw(String label) {
        Reserve command = reserves.remove(label);
        if (command == null) return;
        try {
            command.withdraw(plugin.getServer().getCommandMap().getKnownCommands());
        } catch (UnsupportedOperationException immutable) {
            plugin.getLogger().warning("Could not remove the reserve /" + label
                    + ": this server does not allow removing commands at runtime.");
        }
        CommandTreeSync.request(plugin);
    }

    /** La reserva de una palabra: aparca las entregas de la consola y dice la verdad al resto. */
    private final class Reserve extends Command implements PluginIdentifiableCommand,
            KakuReservation {

        private final String culprit;

        Reserve(String label, String culprit) {
            super(label, "Kaku keeps purchases sent to " + label + " until the plugin starts",
                    "/" + label + " <store|tebex> ...", List.of());
            this.culprit = culprit;
        }

        @Override
        public boolean withdraw(Map<String, Command> known) {
            boolean removed = false;
            for (String key : KakuReservation.keysOf(known, this)) {
                known.remove(key);
                removed = true;
            }
            synchronized (PurchaseSafetyNet.this) {
                reserves.remove(getName(), this);
            }
            if (removed) CommandTreeSync.request(plugin);
            return removed;
        }

        @Override
        public boolean execute(@NotNull CommandSender sender, @NotNull String label,
                               @NotNull String[] args) {
            String kind = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
            String[] rest = args.length == 0 ? args : Arrays.copyOfRange(args, 1, args.length);
            boolean fromConsole = sender instanceof ConsoleCommandSender
                    || sender instanceof RemoteConsoleCommandSender;
            if (!fromConsole || !(kind.equals("store") || kind.equals("tebex"))
                    || !ShopBridgeQueue.isDelivery(kind, rest)) {
                sender.sendMessage(Lang.get(sender, "kaku.reserve.not-started",
                        "plugin", culprit, "command", "/" + label));
                return true;
            }
            park(sender, label, kind, rest);
            return true;
        }

        @Override
        public @NotNull List<String> tabComplete(@NotNull CommandSender sender,
                                                 @NotNull String alias, @NotNull String[] args) {
            return List.of();
        }

        @Override
        public @NotNull Plugin getPlugin() {
            return plugin;
        }
    }

    /**
     * Guarda la compra en la cola de siempre y lo grita: SEVERE en consola y aviso al staff.
     * Mismo hilo que el que ejecuta el comando y mismos textos que el de Ichiba.
     */
    private void park(CommandSender sender, String label, String kind, String[] rest) {
        String command = "/" + label + " " + kind
                + (rest.length == 0 ? "" : " " + String.join(" ", rest));
        boolean saved;
        try {
            saved = ShopBridgeQueue.park(storage.get(), kind, rest);
        } catch (RuntimeException failure) {
            saved = false;
        }
        String line = saved
                ? "The store is not running, so a purchase arrived with nowhere to go and was SAVED"
                + " (not delivered): " + command + " . It will be delivered when the store starts."
                : "The store is not running AND the purchase could NOT be saved: " + command
                + " . It was NOT recorded: deliver it by hand.";
        plugin.getLogger().severe(line);
        try {
            alerts.get().alert(line);
        } catch (RuntimeException | LinkageError failure) {
            plugin.getLogger().warning("The staff alert failed: " + failure);
        }
        sender.sendMessage(Lang.get(sender, saved ? "kaku.reserve.parked" : "kaku.reserve.lost",
                "command", command));
    }
}
