package dev.kaku.core.thread;

import org.bukkit.Bukkit;

import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.LongAdder;
import java.util.function.BooleanSupplier;
import java.util.function.LongSupplier;
import java.util.function.Supplier;
import java.util.logging.Logger;

/**
 * Mide el trabajo bloqueante (base de datos, disco) y avisa cuando ha tenido parado un hilo de
 * tick del servidor mas de un tick.
 *
 * <p>Leer el codigo dice DONDE puede pasar; esto dice donde pasa de verdad y cuanto dura en el
 * servidor de cada dueno: con SQLite local son milisegundos, con un MySQL remoto puede ser medio
 * segundo por comando. El aviso nombra la linea que lo provoco, que es la que hay que sacar del
 * hilo del servidor.
 *
 * <p>Fuera de un hilo de tick no hace nada mas que medir: bloquear un hilo async es lo correcto.
 */
public final class ServerThreadWatch {

    /** Un tick. Por debajo de esto el servidor no llega a notarlo. */
    public static final long SLOW_NANOS = 50_000_000L;
    private static final long WARN_EVERY_NANOS = 300_000_000_000L;
    private static final String OWN_CLASS = ServerThreadWatch.class.getName();
    private static final StackWalker WALKER = StackWalker.getInstance();

    /** Lo acumulado por una linea de codigo. */
    public record Stall(long count, long worstMillis) {
    }

    private static final class Site {
        final LongAdder count = new LongAdder();
        final AtomicLong worstNanos = new AtomicLong();
        final AtomicLong lastWarnNanos = new AtomicLong(Long.MIN_VALUE);
    }

    private static final Map<String, Site> SITES = new ConcurrentHashMap<>();
    private static final ThreadLocal<int[]> DEPTH = ThreadLocal.withInitial(() -> new int[1]);

    private static volatile Logger logger;
    private static volatile BooleanSupplier onServerThread = ServerThreadWatch::bukkitTickThread;
    private static volatile LongSupplier clock = System::nanoTime;

    private ServerThreadWatch() {
    }

    /** Empieza a avisar por este logger. Sin llamarlo solo se acumulan las cifras. */
    public static void install(Logger target) {
        logger = target;
    }

    /**
     * Ejecuta {@code work} y, si corria en un hilo de tick y tardo mas de un tick, lo apunta.
     *
     * @param what    que se estaba haciendo, para el aviso (p. ej. {@code storage 'bans'})
     * @param skipped prefijo de paquete de la capa que llama, para no senalarla a ella sino a
     *                quien la uso
     */
    public static <T> T timed(String what, String skipped, Supplier<T> work) {
        int[] depth = DEPTH.get();
        if (depth[0]++ > 0) {
            // Anidada: la exterior ya cuenta todo el tiempo.
            try {
                return work.get();
            } finally {
                depth[0]--;
            }
        }
        long started = clock.getAsLong();
        try {
            return work.get();
        } finally {
            depth[0]--;
            long elapsed = clock.getAsLong() - started;
            if (elapsed >= SLOW_NANOS && onServerThread.getAsBoolean()) {
                record(what, skipped, elapsed);
            }
        }
    }

    public static void timed(String what, String skipped, Runnable work) {
        timed(what, skipped, () -> {
            work.run();
            return null;
        });
    }

    /** Las lineas que han parado un hilo de tick, con cuantas veces y su peor caso. */
    public static Map<String, Stall> stalls() {
        Map<String, Stall> out = new TreeMap<>();
        SITES.forEach((site, stats) -> out.put(site,
                new Stall(stats.count.sum(), stats.worstNanos.get() / 1_000_000L)));
        return out;
    }

    private static void record(String what, String skipped, long elapsed) {
        String caller = caller(skipped);
        Site site = SITES.computeIfAbsent(what + " at " + caller, key -> new Site());
        site.count.increment();
        site.worstNanos.accumulateAndGet(elapsed, Math::max);

        Logger out = logger;
        if (out == null) return;
        long now = clock.getAsLong();
        long last = site.lastWarnNanos.get();
        boolean due = last == Long.MIN_VALUE || now - last >= WARN_EVERY_NANOS;
        if (!due || !site.lastWarnNanos.compareAndSet(last, now)) return;
        out.warning("The server thread waited " + elapsed / 1_000_000L + " ms for " + what
                + " (called from " + caller + "; " + site.count.sum() + " time(s), worst "
                + site.worstNanos.get() / 1_000_000L + " ms). A slow or remote database makes"
                + " this worse; local SQLite or a closer MySQL makes it disappear.");
    }

    private static String caller(String skipped) {
        return WALKER.walk(frames -> frames
                .filter(frame -> !own(frame.getClassName())
                        && !frame.getClassName().startsWith(skipped))
                .findFirst()
                .map(frame -> frame.getClassName() + "." + frame.getMethodName() + ":"
                        + frame.getLineNumber())
                .orElse("unknown"));
    }

    /** Esta clase y sus lambdas; no ServerThreadWatchTest, que empieza igual. */
    private static boolean own(String className) {
        return className.equals(OWN_CLASS) || className.startsWith(OWN_CLASS + "$");
    }

    private static boolean bukkitTickThread() {
        try {
            return Bukkit.getServer() != null && Bukkit.isPrimaryThread();
        } catch (Throwable noServer) {
            return false;
        }
    }

    /** Solo para tests: sustituye el reloj y la deteccion de hilo, y borra lo acumulado. */
    static void reset(BooleanSupplier serverThread, LongSupplier nanos, Logger target) {
        SITES.clear();
        onServerThread = serverThread == null ? ServerThreadWatch::bukkitTickThread : serverThread;
        clock = nanos == null ? System::nanoTime : nanos;
        logger = target;
    }
}
