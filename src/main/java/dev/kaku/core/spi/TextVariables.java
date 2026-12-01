package dev.kaku.core.spi;

import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;

/**
 * Las variables de texto de un jugador ({@code {player_name}}, {@code {player_prefix}},
 * {@code {ping}}...) y como se sustituyen en una plantilla, PlaceholderAPI incluido. Lo ofrece
 * quien tiene el catalogo completo de variables (Chatalyst); lo usa quien pinta texto por
 * jugador sin ser el chat: el tab, el scoreboard, los nametags.
 *
 * <p>Las variables se piden UNA vez por jugador y repintado ({@link #variables}) y se reutilizan
 * en todas las lineas con {@link #apply}: construir el mapa cuesta varios lookups (rango, AFK,
 * ping...) y repetirlo por linea multiplicaba ese coste.
 *
 * <p>Sin proveedor ({@link #NONE}) hay un juego minimo de variables de Bukkit y no se resuelve
 * PlaceholderAPI: quien lo use puede tener un respaldo mejor por su cuenta.
 *
 * @since API 3
 */
public interface TextVariables {

    /** Lo minimo, sin mas plugins que el servidor. */
    TextVariables NONE = new TextVariables() {
        @Override
        public Map<String, String> variables(Player player) {
            Map<String, String> out = new HashMap<>();
            out.put("player_name", player.getName());
            out.put("player", player.getName());
            out.put("world", player.getWorld().getName());
            out.put("ping", Integer.toString(player.getPing()));
            out.put("online", Integer.toString(player.getServer().getOnlinePlayers().size()));
            out.put("max_players", Integer.toString(player.getServer().getMaxPlayers()));
            return out;
        }

        @Override
        public String apply(Player player, String template, Map<String, String> variables) {
            return replaceTokens(template, variables);
        }
    };

    /** Variables del jugador, ya calculadas; el mapa es del que llama (puede anadir las suyas). */
    Map<String, String> variables(Player player);

    /**
     * La plantilla con sus {@code {variables}} sustituidas y, si el proveedor lo sabe hacer,
     * PlaceholderAPI. El resultado puede llevar MiniMessage o codigos {@code &} sin convertir.
     */
    String apply(Player player, String template, Map<String, String> variables);

    /** Atajo para una sola plantilla. */
    default String apply(Player player, String template) {
        return apply(player, template, variables(player));
    }

    /** {@code {clave}} -> valor; las que no estan se quedan como estan. */
    static String replaceTokens(String template, Map<String, String> variables) {
        if (template == null || template.isEmpty()) return "";
        if (template.indexOf('{') < 0) return template;
        StringBuilder out = new StringBuilder(template.length() + 16);
        int i = 0;
        while (i < template.length()) {
            char c = template.charAt(i);
            if (c == '{') {
                int end = template.indexOf('}', i + 1);
                if (end > i + 1) {
                    String value = variables.get(template.substring(i + 1, end));
                    if (value != null) {
                        out.append(value);
                        i = end + 1;
                        continue;
                    }
                }
            }
            out.append(c);
            i++;
        }
        return out.toString();
    }
}
