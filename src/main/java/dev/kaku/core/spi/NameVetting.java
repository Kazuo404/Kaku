package dev.kaku.core.spi;

import dev.kaku.core.util.Legacy;
import dev.kaku.core.util.MM;
import dev.kaku.core.util.Sanitize;
import dev.kaku.core.util.TitleEffects;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

/**
 * El filtro que pasa un texto que un jugador pone JUNTO A SU NOMBRE (un titulo sobre la cabeza,
 * una etiqueta): las mismas defensas que un apodo. Sin invisibles, colores solo con permiso,
 * reglas y filtro de insultos, y que no sirva para hacerse pasar por otro.
 *
 * <p>Lo ofrece quien gestiona los apodos (Chatalyst, con su politica de color, sus reglas y sus
 * nombres reservados). Sin proveedor ({@link #NONE}) se aplica lo que se puede comprobar con el
 * servidor solo: invisibles fuera, formato fuera si no hay permiso, longitud y nombres reales de
 * otros jugadores.
 *
 * <p>Puede escribir en el almacen (puntos de infraccion de las reglas): llamarlo en el hilo del
 * jugador, no en uno de tick ajeno.
 *
 * @since API 3
 */
@FunctionalInterface
public interface NameVetting {

    enum Status {
        /** Se puede guardar: usar {@link Result#stored()}. */
        OK,
        /** Mas largo que el maximo (en texto plano). */
        TOO_LONG,
        /** Vacio de texto, rechazado por reglas o insultos, o suplanta a otro. */
        BLOCKED
    }

    /**
     * @param stored lo que se guarda (MiniMessage permitido para ese jugador)
     * @param plain  lo que se lee, sin formato
     */
    record Result(Status status, String stored, String plain) {
    }

    /** Lo que se puede comprobar sin apodos ni reglas. */
    NameVetting NONE = (target, raw, allowFormat, maxLength) -> {
        String clean = Sanitize.stripInvisible(raw == null ? "" : raw);
        String stored;
        String plain;
        if (allowFormat) {
            // Con permiso: solo color, decoracion y degradado (y los efectos de titulo, que el
            // cartel anima). Guardar la entrada cruda dejaba click, hover, <newline> y <lang>
            // vivos, y el largo y la suplantacion se median sobre un texto que no los contaba.
            stored = TitleEffects.sanitizeKeeping(Legacy.toMini(clean), MM::sanitizeInteraction);
            plain = MM.strip(stored).trim();
        } else {
            // Sin permiso: texto plano de verdad, tambien sin los codigos '&' (el cartel los
            // pinta). MM.escape solo neutraliza '<'.
            plain = withoutFormat(clean).trim();
            stored = MM.escape(plain);
        }
        if (plain.length() > Math.max(1, maxLength)) return new Result(Status.TOO_LONG, stored, plain);
        if (plain.isBlank()) return new Result(Status.BLOCKED, stored, plain);
        if (!target.hasPermission("chatalyst.nick.impersonate")) {
            Player online = Bukkit.getPlayerExact(plain);
            if (online != null && !online.getUniqueId().equals(target.getUniqueId())) {
                return new Result(Status.BLOCKED, stored, plain);
            }
            OfflinePlayer known = Bukkit.getOfflinePlayerIfCached(plain);
            if (known != null && !known.getUniqueId().equals(target.getUniqueId())) {
                return new Result(Status.BLOCKED, stored, plain);
            }
        }
        return new Result(Status.OK, stored, plain);
    };

    /**
     * Quita etiquetas y codigos {@code &} (y el caracter de seccion) hasta que no cambia nada:
     * una sola pasada deja que {@code &&cc} se recomponga en {@code &c}. Si tras el tope aun
     * cambia (algo construido para eso), fuera todos los {@code &}.
     */
    private static String withoutFormat(String input) {
        String flat = input.replace('\u00A7', ' ');
        for (int pass = 0; pass < 8; pass++) {
            String next = MM.strip(Legacy.toMini(flat));
            if (next.equals(flat)) return flat;
            flat = next;
        }
        return MM.strip(Legacy.toMini(flat)).equals(flat) ? flat : flat.replace("&", "");
    }

    /**
     * @param allowFormat si puede llevar colores, degradados o iconos (permiso del que llama)
     * @param maxLength   largo maximo en texto plano
     */
    Result vet(Player target, String raw, boolean allowFormat, int maxLength);
}
