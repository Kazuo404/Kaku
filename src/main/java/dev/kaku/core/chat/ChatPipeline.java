package dev.kaku.core.chat;

import io.papermc.paper.event.player.AsyncChatEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * El unico listener de {@code AsyncChatEvent} del plugin.
 *
 * <p>Cada funcion engancha una etapa en un {@link ChatStage}; la tuberia las ejecuta por fase
 * y, dentro de la fase, por {@link ChatStage#order()}. Hay un handler por prioridad de Bukkit
 * y no uno solo: asi un plugin ajeno que cancela entre medias sigue siendo respetado.
 *
 * <p>El evento es async, asi que la tabla de etapas se publica entera en un campo
 * {@code volatile} y nunca se modifica en sitio: una etapa que se engancha o se suelta durante
 * un reload no puede dejar a un hilo de chat leyendo una lista a medio cambiar.
 */
public final class ChatPipeline implements Listener {

    /**
     * @param owner el plugin que la engancho, si lo dijo ({@link #bind(Plugin, ChatStage,
     *              ChatStageHandler)}); {@code null} en lo enganchado sin dueno, que se suelta
     *              por el cargador de clases del ocupante
     */
    private record Bound(ChatStage stage, ChatStageHandler handler, Plugin owner) {

        /** Si es de ese cargador: por la clase del ocupante o por la del plugin que la engancho. */
        boolean loadedBy(ClassLoader loader) {
            return handler.getClass().getClassLoader() == loader
                    || owner != null && owner.getClass().getClassLoader() == loader;
        }

        /**
         * Si es de ese plugin: lo enganchado a su nombre y, sin dueno, lo que ocupa codigo de su
         * cargador (asi pasar de {@link #unbindOwnedBy(ClassLoader)} a esta no suelta menos).
         */
        boolean ownedBy(Plugin plugin) {
            return owner == plugin
                    || owner == null && handler.getClass().getClassLoader() == plugin.getClass().getClassLoader();
        }
    }

    private static final Comparator<Bound> ORDER =
            Comparator.comparingInt((Bound bound) -> bound.stage().order())
                    .thenComparing(bound -> bound.stage().id());

    /**
     * Mensajes cuyo evento quedo cancelado pero que SI llegaron a los jugadores, porque quien
     * los cancelo se encargo de entregarlos (la traduccion en vivo de Chatalyst: la entrega
     * normal no le sirve, es por espectador). Debiles: cada entrada se va con su evento.
     *
     * <p>Es estatico y no del objeto porque lo consultan etapas de cualquier plugin sin tener
     * la tuberia a mano, y porque un evento no pertenece a ninguna tuberia en concreto.
     */
    private static final java.util.Set<AsyncChatEvent> DELIVERED_WHILE_CANCELLED =
            java.util.Collections.synchronizedSet(
                    java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>()));

    /**
     * Lo llama quien cancela el evento y entrega el mensaje por su cuenta. Sin esta marca, las
     * etapas que no ignoran los cancelados (registro, menciones, AFK, preguntas del chat) no
     * distinguirian ese mensaje de uno que cortaron el silencio o el antispam.
     */
    public static void markDelivered(AsyncChatEvent event) {
        DELIVERED_WHILE_CANCELLED.add(Objects.requireNonNull(event, "event"));
    }

    /** True si el evento esta cancelado solo porque alguien asumio su entrega. */
    public static boolean wasDelivered(AsyncChatEvent event) {
        return event != null && DELIVERED_WHILE_CANCELLED.contains(event);
    }

    private final Logger logger;
    private final Object writeLock = new Object();
    private volatile Map<ChatPhase, Bound[]> table = emptyTable();

    public ChatPipeline(Logger logger) {
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    /**
     * Engancha {@code handler} en {@code stage} y lo devuelve, para poder envolver la expresion
     * que lo crea. Cada etapa tiene un solo ocupante: volver a enganchar lo sustituye.
     */
    public <H extends ChatStageHandler> H bind(ChatStage stage, H handler) {
        put(stage, handler, null);
        return handler;
    }

    /**
     * Como {@link #bind(ChatStage, ChatStageHandler)}, pero a nombre de {@code owner}:
     * {@link #unbindOwnedBy(Plugin)} la suelta aunque el ocupante sea codigo de otro cargador
     * (una lambda escrita en Kaku que envuelve algo del plugin, un proxy, una clase del JDK).
     * Es la forma recomendada para lo que no es una clase del propio plugin.
     */
    public <H extends ChatStageHandler> H bind(Plugin owner, ChatStage stage, H handler) {
        put(stage, handler, Objects.requireNonNull(owner, "owner"));
        return handler;
    }

    /** Engancha un metodo suelto (para clases que ocupan mas de una etapa). */
    public void stage(ChatStage stage, ChatStageHandler handler) {
        put(stage, handler, null);
    }

    /** {@link #stage(ChatStage, ChatStageHandler)} a nombre de {@code owner}; ver {@link #bind(Plugin, ChatStage, ChatStageHandler)}. */
    public void stage(Plugin owner, ChatStage stage, ChatStageHandler handler) {
        put(stage, handler, Objects.requireNonNull(owner, "owner"));
    }

    private void put(ChatStage stage, ChatStageHandler handler, Plugin owner) {
        Objects.requireNonNull(stage, "stage");
        Objects.requireNonNull(handler, "handler");
        synchronized (writeLock) {
            List<Bound> phase = withoutStage(stage);
            phase.add(new Bound(stage, handler, owner));
            phase.sort(ORDER);
            publish(stage.phase(), phase);
        }
    }

    /** Suelta la etapa. No hace nada si estaba vacia. */
    public void unbind(ChatStage stage) {
        Objects.requireNonNull(stage, "stage");
        synchronized (writeLock) {
            publish(stage.phase(), withoutStage(stage));
        }
    }

    /**
     * Suelta todas las etapas cuyo ocupante es codigo de ese cargador de clases. Lo llama cada
     * plugin al apagarse, con el suyo: la tuberia es del core y sigue viva, asi que sin esto
     * el chat seguiria entrando en el codigo de un plugin apagado.
     *
     * <p>Se mira la clase del ocupante: una lambda o una referencia a metodo pertenecen al
     * cargador de la clase que las escribe, que suele ser el del plugin. Cuando no lo es (una
     * lambda que escribe Kaku para el plugin), solo la suelta esta llamada si se engancho con
     * dueno y el dueno es de ese cargador; para eso esta {@link #unbindOwnedBy(Plugin)}.
     */
    public void unbindOwnedBy(ClassLoader owner) {
        Objects.requireNonNull(owner, "owner");
        removeIf(bound -> bound.loadedBy(owner));
    }

    /**
     * Suelta todas las etapas de ese plugin: las enganchadas a su nombre
     * ({@link #bind(Plugin, ChatStage, ChatStageHandler)}), sea cual sea el cargador del
     * ocupante, y las enganchadas sin dueno cuyo ocupante es codigo de su cargador (lo mismo
     * que soltaria {@link #unbindOwnedBy(ClassLoader)} con el suyo).
     */
    public void unbindOwnedBy(Plugin owner) {
        Objects.requireNonNull(owner, "owner");
        removeIf(bound -> bound.ownedBy(owner));
    }

    private void removeIf(java.util.function.Predicate<Bound> doomed) {
        synchronized (writeLock) {
            for (ChatPhase phase : ChatPhase.values()) {
                List<Bound> kept = new ArrayList<>();
                for (Bound bound : table.get(phase)) {
                    if (!doomed.test(bound)) kept.add(bound);
                }
                if (kept.size() != table.get(phase).length) publish(phase, kept);
            }
        }
    }

    /** Las etapas ocupadas ahora mismo, en orden de ejecucion. */
    public List<ChatStage> boundStages() {
        Map<ChatPhase, Bound[]> current = table;
        List<ChatStage> stages = new ArrayList<>();
        for (ChatPhase phase : ChatPhase.values()) {
            for (Bound bound : current.get(phase)) stages.add(bound.stage());
        }
        return List.copyOf(stages);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onGate(AsyncChatEvent event) {
        run(ChatPhase.GATE, event);
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onFilter(AsyncChatEvent event) {
        run(ChatPhase.FILTER, event);
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onRender(AsyncChatEvent event) {
        run(ChatPhase.RENDER, event);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onReact(AsyncChatEvent event) {
        run(ChatPhase.REACT, event);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onObserve(AsyncChatEvent event) {
        run(ChatPhase.OBSERVE, event);
    }

    /** Visible para tests: ejecuta una fase como lo haria Bukkit con handlers separados. */
    void run(ChatPhase phase, AsyncChatEvent event) {
        for (Bound bound : table.get(phase)) {
            if (bound.stage().ignoreCancelled() && event.isCancelled()) continue;
            try {
                bound.handler().onChat(event);
            } catch (Throwable failure) {
                // Igual que Bukkit con un handler que lanza: se registra y siguen los demas.
                // Una etapa rota no puede dejar sin mute, sin reglas o sin log al resto.
                logger.log(Level.SEVERE, "Chat stage '" + bound.stage().id()
                        + "' failed; the remaining stages still run.", failure);
            }
        }
    }

    private List<Bound> withoutStage(ChatStage stage) {
        List<Bound> kept = new ArrayList<>();
        for (Bound bound : table.get(stage.phase())) {
            if (!bound.stage().id().equals(stage.id())) kept.add(bound);
        }
        return kept;
    }

    private void publish(ChatPhase phase, List<Bound> bounds) {
        Map<ChatPhase, Bound[]> next = new EnumMap<>(table);
        next.put(phase, bounds.toArray(Bound[]::new));
        table = next;
    }

    private static Map<ChatPhase, Bound[]> emptyTable() {
        Map<ChatPhase, Bound[]> empty = new EnumMap<>(ChatPhase.class);
        for (ChatPhase phase : ChatPhase.values()) empty.put(phase, new Bound[0]);
        return empty;
    }
}
