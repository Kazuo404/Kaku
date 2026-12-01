package dev.kaku.core.spi;

import dev.kaku.core.db.StorageManager;
import dev.kaku.core.db.Store;
import dev.kaku.core.db.StoreKeys;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.BiFunction;

/**
 * Las compras que llegaron por un puente de comandos ({@code /chatalyst store ...},
 * {@code /chatalyst tebex ...}) cuando no habia tienda que las atendiera.
 *
 * <p>Los paneles de Tebex y las tiendas web ejecutan esos comandos y los dan por hechos: no los
 * reenvian. Si en ese momento no hay {@link ShopCatalog} (la tienda no esta instalada, o aun no
 * ha arrancado), tirarlos seria perder una compra cobrada. Quien recibe el comando lo
 * {@link #park guarda} aqui y avisa; la tienda, al arrancar, {@link #drain vacia} la cola
 * ejecutando cada entrada por su camino normal, que ya no duplica nada (cada entrega va por su
 * transaccion).
 *
 * <p>La cola es de ESTE servidor (almacen por servidor): la compra la recibio este, y la entrega
 * se hace donde esta su jugador. Sin almacenamiento no se puede guardar nada y
 * {@link #park} lo dice.
 *
 * @since API 2
 */
public final class ShopBridgeQueue {

    /** El almacen por servidor de la cola. */
    public static final String NAMESPACE = "shop_bridge_queue";

    /** Lo que trae cada entrada: el puente, cuando llego y los argumentos tal cual. */
    public record Parked(String id, String kind, long receivedAt, List<String> args) {
    }

    private ShopBridgeQueue() {
    }

    /**
     * Si un comando de puente puede ser una entrega que la tienda tiene que recibir, y por tanto
     * se guarda cuando no hay tienda. Al reves a proposito: solo las CONSULTAS conocidas (estado,
     * ayuda, la autoprueba y el editor de presentaciones) no lo son; todo lo demas se trata como
     * entrega. En un camino de dinero, un verbo de entrega nuevo que alguien olvidara anadir aqui
     * seria una compra perdida, y un comando mal escrito guardado de mas solo es un aviso de mas (la
     * tienda lo atiende al arrancar y sale de la cola). La usan todos los puentes (el de Chatalyst y
     * el respaldo de Ichiba), para que decidan lo mismo.
     *
     * @param kind {@code store} o {@code tebex}
     * @param args lo que viene DETRAS de {@code store}/{@code tebex}
     */
    public static boolean isDelivery(String kind, String[] args) {
        if (args == null || args.length == 0) return false; // "store" a secas es el estado
        return switch (args[0].toLowerCase(Locale.ROOT)) {
            case "status", "estado", "help", "ayuda" -> false;
            case "test", "probar", "selftest", "gui", "presentation", "presentacion" ->
                    !"tebex".equalsIgnoreCase(kind);
            default -> true;
        };
    }

    /**
     * Guarda un comando que nadie pudo atender, de forma duradera.
     *
     * @param kind {@code store} o {@code tebex}: el puente por el que llego
     * @param args lo que venia detras ({@code give <id> <producto> <transaccion>})
     * @return false si no se pudo guardar (sin almacenamiento, o el almacen no lo acepto): quien
     *         llama tiene que gritarlo, es una compra que se pierde
     */
    public static boolean park(StorageManager storage, String kind, String[] args) {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(args, "args");
        if (storage == null) return false;
        try {
            Store queue = storage.perServerStore(NAMESPACE);
            return queue.putDurably(key(kind, args), encode(kind, System.currentTimeMillis(), args));
        } catch (RuntimeException failure) {
            return false;
        }
    }

    /** Lo que hay en la cola, de lo mas antiguo a lo mas nuevo. Vacia sin almacenamiento. */
    public static List<Parked> pending(StorageManager storage) {
        if (storage == null) return List.of();
        List<Parked> out = new ArrayList<>();
        for (Map.Entry<String, String> entry : storage.perServerStore(NAMESPACE).all().entrySet()) {
            Parked parked = decode(entry.getKey(), entry.getValue());
            if (parked != null) out.add(parked);
        }
        out.sort(Comparator.comparingLong(Parked::receivedAt).thenComparing(Parked::id));
        return out;
    }

    /**
     * Ejecuta cada entrada de la cola, de la mas antigua a la mas nueva, y quita las que
     * {@code handler} atendio. Una que no atiende (o que lanza) se queda para la proxima vez.
     *
     * <p>Bloquea en el almacenamiento: llamarlo fuera del hilo del servidor si la tienda lo
     * permite, o en su arranque.
     *
     * <p>Es SECUENCIAL y espera el resultado de cada una antes de empezar la siguiente: un
     * {@code revoke} nunca adelanta al {@code grant} del mismo rango y transaccion, y solo sale de la
     * cola lo que quedo de verdad escrito. Por eso bloquea (hasta {@link #DEFAULT_TIMEOUT} por
     * entrada): llamarlo en un hilo asincrono, nunca en el principal.
     *
     * @param handler recibe el puente ({@code store}/{@code tebex}) y los argumentos; su futuro
     *                es true si la entrega quedo registrada (o ya lo estaba) y false si sigue
     *                debida. Un futuro nulo, fallido, false o que no termina a tiempo deja la
     *                entrada en la cola.
     * @return cuantas se atendieron y salieron de la cola
     */
    public static int drain(StorageManager storage,
                            BiFunction<String, String[], CompletableFuture<Boolean>> handler) {
        return drain(storage, handler, DEFAULT_TIMEOUT);
    }

    /** Lo que se espera a cada entrega antes de darla por no hecha (y dejarla en la cola). */
    public static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(30);

    /** Como {@link #drain(StorageManager, BiFunction)} con el tope por entrada a la vista (tests). */
    public static int drain(StorageManager storage,
                            BiFunction<String, String[], CompletableFuture<Boolean>> handler,
                            Duration timeout) {
        Objects.requireNonNull(handler, "handler");
        Objects.requireNonNull(timeout, "timeout");
        if (storage == null) return 0;
        Store queue = storage.perServerStore(NAMESPACE);
        int handled = 0;
        // Las entregas (puente + producto o rango + transaccion) que no salieron: lo que venga
        // DETRAS de la misma espera tambien. Si no, un revoke que si sale dejaria atras su grant
        // fallido, y en el siguiente vaciado el grant concederia un rango ya reembolsado. Por
        // ENTREGA y no por pago: un paquete que falla no retiene a los demas de su carrito.
        java.util.Set<String> blocked = new java.util.HashSet<>();
        for (Parked parked : pending(storage)) {
            String block = blockKey(parked);
            if (block != null && blocked.contains(block)) continue;
            boolean done;
            try {
                CompletableFuture<Boolean> outcome =
                        handler.apply(parked.kind(), parked.args().toArray(String[]::new));
                done = outcome != null
                        && Boolean.TRUE.equals(outcome.get(timeout.toMillis(), TimeUnit.MILLISECONDS));
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                return handled; // nos paran: lo que falta sigue en la cola
            } catch (ExecutionException | TimeoutException | RuntimeException failure) {
                done = false;
            }
            if (!done) {
                if (block != null) blocked.add(block);
                continue;
            }
            // Solo si sigue siendo la misma entrada: otra llegada con la misma clave no se borra.
            if (queue.compareAndRemoveDurably(parked.id(),
                    encode(parked.kind(), parked.receivedAt(), parked.args().toArray(String[]::new)))) {
                handled++;
            }
        }
        return handled;
    }

    /**
     * Lo que ata una entrega a las que vienen detras: el puente, el producto o rango (el tercer
     * argumento, tambien en la forma antigua {@code grant <id> <grupo> <duracion> <tx>}) y la
     * transaccion (el ultimo). Sin la accion, para que {@code revoke vip T} espere a
     * {@code grant vip T}; sin el jugador, porque un grant con {@code {id}} y su revoke con el
     * nombre tienen que casar (el pago es de un solo comprador). Null si no trae transaccion.
     */
    private static String blockKey(Parked parked) {
        List<String> args = parked.args();
        if (args.size() < 4) return null;
        return parked.kind().trim().toLowerCase(Locale.ROOT) + ":"
                + args.get(2).trim().toLowerCase(Locale.ROOT) + ":"
                + args.get(args.size() - 1).trim().toLowerCase(Locale.ROOT);
    }

    // ---- formato -------------------------------------------------------------------------

    /**
     * Una clave por ENTREGA, no por pago: el puente, la accion, el jugador, el producto o rango
     * y la transaccion (el ultimo argumento). El {@code {transaction}} de Tebex identifica el
     * PAGO, y un carrito con dos paquetes ejecuta dos comandos con la misma: con la transaccion
     * sola el segundo pisaba al primero y una compra pagada se perdia (como ya aprendio
     * {@code StoreClaims.key}). La misma entrega repetida cae en la misma entrada; conceder y
     * retirar la misma transaccion son dos. Sin transaccion (menos de 4 argumentos), una clave
     * unica por comando. Siempre acotada a la columna del almacen.
     */
    static String key(String kind, String[] args) {
        if (args.length < 4) {
            return StoreKeys.bounded(kind.toLowerCase(Locale.ROOT) + ":"
                    + (args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT)) + ":"
                    + UUID.randomUUID());
        }
        StringBuilder key = new StringBuilder(kind.toLowerCase(Locale.ROOT));
        // Todo menos el ultimo (accion, jugador, producto o rango, y la duracion de la forma
        // antigua) mas la transaccion: lo que distingue una entrega de otra.
        for (String arg : args) key.append(':').append(arg.trim().toLowerCase(Locale.ROOT));
        // '.' separa rutas en YAML: una transaccion con puntos no puede partirse en claves anidadas.
        return StoreKeys.bounded(key.toString().replace(".", "%2E"));
    }

    /** Una linea por campo: puente, hora y un argumento por linea (un argumento no lleva saltos). */
    static String encode(String kind, long receivedAt, String[] args) {
        StringBuilder out = new StringBuilder(kind).append('\n').append(receivedAt);
        for (String arg : args) out.append('\n').append(arg.replace('\n', ' '));
        return out.toString();
    }

    static Parked decode(String id, String value) {
        if (value == null) return null;
        String[] lines = value.split("\n", -1);
        if (lines.length < 2) return null;
        long at;
        try {
            at = Long.parseLong(lines[1]);
        } catch (NumberFormatException broken) {
            return null;
        }
        return new Parked(id, lines[0], at, List.copyOf(Arrays.asList(lines).subList(2, lines.length)));
    }
}
