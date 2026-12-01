package dev.kaku.core.util;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.UUID;

/**
 * Si un jugador juega desde Bedrock (Geyser/Floodgate). Lo usan los menus para no ensenarle lo
 * que su mando no tiene: el clic derecho, Mayusculas+clic, la tecla F5.
 *
 * <p>Dos senales, de la mas barata a la mas completa:
 * <ul>
 *   <li>El UUID que fabrica Floodgate tiene los 8 primeros bytes a cero (no es una cuenta de
 *       Mojang y nunca lo sera). Vale aunque Floodgate solo este en el proxy.</li>
 *   <li>Con Floodgate en este servidor, su API ({@code FloodgateApi.isFloodgatePlayer}), que
 *       reconoce tambien a quien enlazo su cuenta de Java y entra con el UUID de esa cuenta.
 *       Va por reflexion: Floodgate no es dependencia de compilacion, y cualquier fallo suyo
 *       se queda aqui y equivale a "no se sabe" (la regla del UUID).</li>
 * </ul>
 *
 * @since API 5
 */
public final class BedrockPlayers {

    private static final String FLOODGATE_API = "org.geysermc.floodgate.api.FloodgateApi";

    /** La API de Floodgate y su metodo, una vez encontrados; null mientras no. */
    private static volatile Lookup lookup;
    /** Floodgate estaba instalado pero su API no se pudo usar: no se vuelve a intentar. */
    private static volatile boolean broken;

    private record Lookup(Object api, Method isFloodgatePlayer) {
    }

    private BedrockPlayers() {
    }

    /** Si {@code player} juega desde Bedrock. Seguro desde cualquier hilo; null es false. */
    public static boolean isBedrock(Player player) {
        return player != null && isBedrock(player.getUniqueId());
    }

    /** Si la cuenta {@code id} es de Bedrock. Null es false. */
    public static boolean isBedrock(UUID id) {
        if (id == null) return false;
        if (hasFloodgateId(id)) return true;
        return floodgateSays(id);
    }

    /** La regla del UUID de Floodgate, sin servidor. */
    static boolean hasFloodgateId(UUID id) {
        return id != null && id.getMostSignificantBits() == 0L;
    }

    private static boolean floodgateSays(UUID id) {
        if (broken) return false;
        try {
            Lookup found = lookup;
            if (found == null) {
                found = find();
                if (found == null) return false;
                lookup = found;
            }
            return Boolean.TRUE.equals(found.isFloodgatePlayer().invoke(found.api(), id));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            // Floodgate cambiado o a medio apagar: se queda la regla del UUID.
            broken = true;
            lookup = null;
            return false;
        }
    }

    /** La API de Floodgate, o null si Floodgate no esta (todavia) encendido en este servidor. */
    private static Lookup find() throws ReflectiveOperationException {
        Plugin floodgate;
        try {
            floodgate = Bukkit.getPluginManager().getPlugin("floodgate");
        } catch (RuntimeException noServer) {
            return null;
        }
        if (floodgate == null || !floodgate.isEnabled()) return null;
        Class<?> type = Class.forName(FLOODGATE_API, true, floodgate.getClass().getClassLoader());
        Object api = type.getMethod("getInstance").invoke(null);
        if (api == null) return null;
        return new Lookup(api, type.getMethod("isFloodgatePlayer", UUID.class));
    }
}
