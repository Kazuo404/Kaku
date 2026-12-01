package dev.kaku.core.spi;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;

/**
 * El registro en disco del servidor ({@code /chatlog}): una linea por cosa que paso, con su tipo
 * ({@code CHAT}, {@code SWEAR}, {@code COMBAT}, {@code CONTAINER}, {@code XRAY}, {@code AUTOCLICK},
 * {@code FREEZE}...), quien y que. Lo ofrece quien lleva el registro (hoy Chatalyst, con su
 * seccion {@code Log}); lo usan la moderacion y la deteccion para dejar constancia y para leer un
 * dia concreto ({@code /combatlog}, {@code /containerlog}).
 *
 * <p>Sin proveedor ({@link #NONE}) no se registra nada y las lecturas salen vacias; el comando
 * sensible se tacha entero, por si acaso.
 *
 * @since API 5
 */
public interface AuditLog {

    /** El que se usa cuando nadie ofrece el servicio: no registra nada. */
    AuditLog NONE = new AuditLog() {
    };

    /** Lo que se escribe del combate (quien abre cada pelea, quien mata a quien). */
    String COMBAT = "COMBAT";
    /** Lo que se toca en cofres, shulkers y mecanismos. */
    String CONTAINER = "CONTAINER";
    /** Lo que el filtro de palabrotas censuro, con el texto original. */
    String SWEAR = "SWEAR";
    /** El chat publico (y lo que dice un congelado). */
    String CHAT = "CHAT";
    /** El canal de revision de un jugador congelado (lo que hablan el y el staff). */
    String FREEZE = "FREEZE";
    /** Quien esta detras de cada alias del modo anonimo. */
    String ANONYMOUS = "ANONYMOUS";
    /** Las alertas de minado sospechoso. */
    String XRAY = "XRAY";
    /** Las alertas de clics demasiado rapidos. */
    String AUTOCLICK = "AUTOCLICK";
    /** Los paquetes o acciones imposibles que corto la deteccion. */
    String ANTIEXPLOIT = "ANTIEXPLOIT";
    /** Cada respuesta del bot de respuestas automaticas, con la regla que la disparo. */
    String BOT = "BOT";

    /**
     * Una linea leida del registro.
     *
     * @param time    la hora tal como se escribio
     * @param type    el tipo ({@code COMBAT}, {@code CHAT}...)
     * @param who     quien
     * @param content el resto de la linea
     */
    record Entry(String time, String type, String who, String content) {
    }

    /**
     * Si el registro guarda esa clase de linea ahora mismo ({@link #COMBAT}, {@link #CONTAINER},
     * {@link #SWEAR}, {@link #CHAT}). Lo que no tiene interruptor propio (las alertas de la
     * deteccion) se registra siempre que el registro este encendido: se escribe sin preguntar.
     */
    default boolean logs(String type) {
        return false;
    }

    /** Escribe una linea. Seguro desde cualquier hilo; sin registro, no hace nada. */
    default void log(String type, String who, String content) {
    }

    /**
     * Las lineas de un dia, fuera del hilo del servidor.
     *
     * @param who   nombres a los que se limita (el campo "quien"), o null para todos
     * @param types tipos a los que se limita, o null para todos
     * @param limit cuantas como mucho (las ultimas)
     */
    default CompletableFuture<List<Entry>> readDay(LocalDate date, Set<String> who, Set<String> types,
                                                   int limit) {
        return CompletableFuture.completedFuture(List.of());
    }

    /**
     * Como {@link #readDay(LocalDate, Set, Set, int)}, con un filtro mas sobre cada linea que el
     * proveedor aplica MIENTRAS recorre el dia, antes de contar el limite: asi se busca algo que
     * va dentro del contenido (la victima de una pelea) sin que las ultimas N lineas de otros se
     * coman el resultado. El filtro corre fuera del hilo del servidor.
     *
     * <p>Un proveedor que no lo implemente lee con el limite y filtra despues (lo de antes).
     *
     * @param filter lo que debe cumplir cada linea, o null para ninguna condicion mas
     */
    default CompletableFuture<List<Entry>> readDay(LocalDate date, Set<String> who, Set<String> types,
                                                   Predicate<Entry> filter, int limit) {
        if (filter == null) return readDay(date, who, types, limit);
        return readDay(date, who, types, limit).thenApply(entries -> {
            List<Entry> out = new ArrayList<>();
            for (Entry entry : entries) {
                if (filter.test(entry)) out.add(entry);
            }
            return out;
        });
    }

    /**
     * El comando con sus argumentos tachados si lleva credenciales ({@code /login}, {@code /2fa}...)
     * u otra cosa que el dueño marco como sensible. Sin registro se tachan los argumentos de
     * cualquier comando: sin la lista no se puede saber cual lleva una clave.
     */
    default String redactSensitiveCommand(String command) {
        if (command == null) return "";
        String trimmed = command.strip();
        int space = 0;
        while (space < trimmed.length() && !Character.isWhitespace(trimmed.charAt(space))) space++;
        String label = trimmed.substring(0, space);
        if (space == trimmed.length()) return label;
        return (label.isEmpty() ? "<command>" : label) + " <redacted>";
    }
}
