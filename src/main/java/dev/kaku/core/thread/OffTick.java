package dev.kaku.core.thread;

import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Saca trabajo bloqueante (base de datos, disco, red) de los hilos de tick.
 *
 * <p>Con un MySQL a 40 ms de distancia, cada escritura durable hecha en un hilo de tick lo
 * tiene parado decenas de milisegundos; un /ban eran tres seguidas. La regla es: lo que espera
 * a la base de datos corre aqui, y lo que toca el mundo o a un jugador vuelve despues a su hilo
 * con {@code FoliaTasks}.
 *
 * <p>Usa hilos propios y no el scheduler async de Bukkit por una razon: al desactivarse el
 * plugin, Bukkit cancela las tareas que aun no han empezado, y una sancion que el staff ya dio
 * por hecha se perderia sin dejar rastro. Aqui {@link #drain} espera a que termine todo lo
 * aceptado antes de que se cierre el almacen.
 */
public final class OffTick {

    private static final int THREADS = 4;
    private static final AtomicInteger NAMES = new AtomicInteger();
    private static final AtomicInteger IN_FLIGHT = new AtomicInteger();
    private static final Object IDLE = new Object();
    /** Cuantas tareas contadas corre este hilo ahora mismo (para que awaitIdle no se espere a si mismo). */
    private static final ThreadLocal<int[]> INSIDE_TASK = new ThreadLocal<>();

    private static volatile ExecutorService pool = newPool();
    private static volatile boolean draining;
    private static volatile BooleanSupplier onTick = OffTick::bukkitTickThread;
    private static volatile Logger logger = Logger.getLogger(OffTick.class.getName());

    private OffTick() {
    }

    /**
     * Ejecuta {@code blocking} fuera de los hilos de tick. Si quien llama ya esta fuera (el chat
     * async, otro {@code OffTick}), lo ejecuta en el acto: no se gana nada saltando otra vez y
     * asi el orden de una secuencia de pasos se conserva.
     *
     * <p>Mientras se apaga ({@link #drain} en marcha o ya hecho) tambien se ejecuta en el acto:
     * perder una escritura es peor que parar un tick de un servidor que se esta cerrando.
     */
    public static void run(JavaPlugin plugin, Runnable blocking) {
        if (draining || !onTickThread()) {
            blocking.run();
            return;
        }
        IN_FLIGHT.incrementAndGet();
        try {
            pool.execute(() -> runCounted(blocking));
        } catch (RuntimeException rejected) {
            runCounted(blocking);
        }
    }

    private static void runCounted(Runnable blocking) {
        int[] depth = INSIDE_TASK.get();
        if (depth == null) {
            depth = new int[1];
            INSIDE_TASK.set(depth);
        }
        depth[0]++;
        try {
            blocking.run();
        } catch (Throwable failure) {
            // Nadie espera el resultado de esta tarea: sin esto el fallo no se veria nunca.
            logger.log(Level.SEVERE, "A background write failed.", failure);
        } finally {
            if (--depth[0] == 0) INSIDE_TASK.remove();
            if (IN_FLIGHT.decrementAndGet() == 0) {
                synchronized (IDLE) {
                    IDLE.notifyAll();
                }
            }
        }
    }

    /**
     * Espera a que termine todo lo aceptado, hasta {@code timeoutMillis}. Se llama al apagar,
     * ANTES de cerrar el almacen. Desde aqui lo nuevo se ejecuta en el acto.
     *
     * @return true si no quedo nada pendiente; false si se agoto el tiempo
     */
    public static boolean drain(long timeoutMillis) {
        draining = true;
        long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMillis);
        synchronized (IDLE) {
            while (IN_FLIGHT.get() > 0) {
                long left = TimeUnit.NANOSECONDS.toMillis(deadline - System.nanoTime());
                if (left <= 0) return false;
                try {
                    IDLE.wait(left);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Espera, hasta {@code timeoutMillis}, a que no quede trabajo aceptado sin terminar, SIN
     * cerrar el ejecutor: a diferencia de {@link #drain}, lo que llegue despues sigue yendo a
     * segundo plano. Es lo que usa un plugin de la familia que se apaga solo: el ejecutor es
     * del core y lo comparten los demas, que siguen encendidos; {@code drain} queda para el
     * apagado del core.
     *
     * <p>Espera a TODO lo aceptado, tambien lo de otros plugins (no hay forma de saber de quien
     * es cada tarea): con mucho trabajo ajeno puede agotar el tiempo. Lo que se ejecuta en el
     * acto (quien llama a {@link #run} fuera de un hilo de tick) no se cuenta, igual que en
     * {@code drain}. El plugin debe dejar de encargar trabajo antes de llamarlo: lo que encargue
     * despues correra cuando ya este apagado.
     *
     * <p>Hilos: cualquiera menos una tarea de OffTick, que se estaria esperando a si misma y
     * siempre agotaria el tiempo; ahi lanza {@link IllegalStateException}. Lo normal es el hilo
     * del {@code onDisable}. Si se interrumpe al hilo, vuelve en el acto con false y deja la
     * marca de interrupcion puesta.
     *
     * @return true si no quedo nada pendiente; false si se agoto el tiempo o lo interrumpieron
     * @throws IllegalStateException si se llama desde dentro de una tarea de OffTick
     */
    public static boolean awaitIdle(long timeoutMillis) {
        int[] depth = INSIDE_TASK.get();
        if (depth != null && depth[0] > 0) {
            throw new IllegalStateException("OffTick.awaitIdle called from an OffTick task:"
                    + " it would wait for itself");
        }
        long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMillis);
        synchronized (IDLE) {
            while (IN_FLIGHT.get() > 0) {
                long left = TimeUnit.NANOSECONDS.toMillis(deadline - System.nanoTime());
                if (left <= 0) return false;
                try {
                    IDLE.wait(left);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    return false;
                }
            }
        }
        return true;
    }

    /** Vuelve a aceptar trabajo en segundo plano. Se llama al encender (tambien tras /reload). */
    public static void open(Logger target) {
        if (target != null) logger = target;
        draining = false;
    }

    /** Cuantas tareas aceptadas no han terminado aun. */
    public static int pending() {
        return IN_FLIGHT.get();
    }

    /** True en el hilo principal de Paper o en cualquier hilo de region de Folia. */
    public static boolean onTickThread() {
        return onTick.getAsBoolean();
    }

    private static boolean bukkitTickThread() {
        try {
            return Bukkit.getServer() != null && Bukkit.isPrimaryThread();
        } catch (Throwable noServer) {
            return false;
        }
    }

    private static ExecutorService newPool() {
        ThreadPoolExecutor executor = new ThreadPoolExecutor(THREADS, THREADS, 30L,
                TimeUnit.SECONDS, new LinkedBlockingQueue<>(), work -> {
            Thread thread = new Thread(work, "Chatalyst-OffTick-" + NAMES.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        });
        executor.allowCoreThreadTimeOut(true);
        return executor;
    }

    /** Solo para tests: finge estar (o no) en un hilo de tick y deja el estado limpio. */
    static void reset(BooleanSupplier tickThread) {
        onTick = tickThread == null ? OffTick::bukkitTickThread : tickThread;
        draining = false;
    }
}
