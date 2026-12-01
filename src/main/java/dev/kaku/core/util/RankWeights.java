package dev.kaku.core.util;

import java.util.Locale;
import java.util.Map;

/**
 * Peso de un rango escrito como permiso ({@code chatalyst.rank.<n>}). Es aritmetica pura: vive
 * en el core para que la usen el puente de LuckPerms y la jerarquia de staff sin conocerse.
 */
public final class RankWeights {

    public static final int MAX_WEIGHT = 1_000_000;

    private RankWeights() {
    }

    /** Mayor {@code <prefix><n>} concedido en un mapa nodo → valor. */
    public static int fromNodes(Map<String, Boolean> nodes, String prefix) {
        int best = 0;
        for (Map.Entry<String, Boolean> node : nodes.entrySet()) {
            if (Boolean.TRUE.equals(node.getValue())) best = Math.max(best, parse(node.getKey(), prefix));
        }
        return best;
    }

    /** El peso de un nodo, o 0 si no lleva el prefijo o lo que sigue no es un numero. */
    public static int parse(String node, String prefix) {
        String lower = node.toLowerCase(Locale.ROOT);
        if (!lower.startsWith(prefix)) return 0;
        try {
            return Math.max(0, Math.min(MAX_WEIGHT, Integer.parseInt(lower.substring(prefix.length()))));
        } catch (NumberFormatException notANumber) {
            return 0;
        }
    }
}
