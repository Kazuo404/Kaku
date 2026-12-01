package dev.kaku.core.command;

import org.bukkit.command.Command;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Marca un comando que Kaku pone de RESERVA en una palabra que su dueno de verdad no ha tomado
 * (ver {@link PurchaseSafetyNet}). Una reserva nunca debe ganarle la palabra a nadie: quien
 * registra comandos ({@code DeclaredCommands}, {@link RuntimeCommandRegistrar}, y el respaldo
 * {@code /chatalyst} de Ichiba) llama a {@link #release} antes de mirar si la palabra esta libre, y
 * la reserva se retira y se la queda el.
 *
 * @since API 2
 */
public interface KakuReservation {

    /**
     * Si la palabra {@code label} del mapa es una reserva de Kaku, la retira del mapa (con todas
     * sus formas) y devuelve true; si no, no toca nada.
     *
     * @param known el mapa de comandos del servidor ({@code CommandMap.getKnownCommands()})
     */
    static boolean release(Map<String, Command> known, String label) {
        if (!(known.get(label) instanceof KakuReservation reservation)) return false;
        return reservation.withdraw(known);
    }

    /**
     * Quita del mapa todas las palabras que apuntan a esta reserva.
     *
     * @return true si quito alguna
     */
    boolean withdraw(Map<String, Command> known);

    /** Las claves del mapa que apuntan a {@code command}, para quitarlas por clave. */
    static List<String> keysOf(Map<String, Command> known, Command command) {
        List<String> keys = new ArrayList<>();
        for (var entry : new ArrayList<>(known.entrySet())) {
            if (entry.getValue() == command) keys.add(entry.getKey());
        }
        return keys;
    }
}
