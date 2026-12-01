package dev.kaku.core.util;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Convierte codigos de color legacy (&6, &l, &#RRGGBB...) a etiquetas MiniMessage, para que
 * los jugadores puedan usar el estilo clasico con & ademas de MiniMessage (&lt;gold&gt;).
 */
public final class Legacy {

    private static final Pattern HEX = Pattern.compile("(?i)[&§]#([0-9a-f]{6})");
    private static final Pattern HEX_SECTION = Pattern.compile("(?i)§#([0-9a-f]{6})");
    // El formato hex de Bungee/Spigot: §x§1§2§3§4§5§6. Es el que sueltan los prefijos de
    // LuckPerms/Vault con RGB; sin esto cada §N se leia como un color suelto y "VIP" salia
    // dorado (§6) en vez de #123456.
    private static final Pattern BUNGEE_HEX = bungeeHex("[&§]");
    private static final Pattern BUNGEE_HEX_SECTION = bungeeHex("§");

    private Legacy() {
    }

    /** Devuelve el texto con los codigos & (o §) convertidos a etiquetas MiniMessage. */
    public static String toMini(String input) {
        return convert(input, BUNGEE_HEX, HEX, "&§");
    }

    /**
     * Igual, pero SOLO para los codigos escritos con '§'.
     *
     * <p>El '§' es el codigo interno de Minecraft: nadie lo teclea a proposito en una config, y
     * cuando aparece viene de otro plugin (el prefijo de LuckPerms/Vault, un placeholder de
     * PlaceholderAPI, lo que pinte TAB). El '&', en cambio, es texto legitimo — "Tom &amp;
     * Jerry" no puede volverse un color — asi que esta variante no lo toca.
     */
    public static String sectionToMini(String input) {
        return convert(input, BUNGEE_HEX_SECTION, HEX_SECTION, "§");
    }

    private static Pattern bungeeHex(String marker) {
        String digit = marker + "([0-9a-f])";
        return Pattern.compile("(?i)" + marker + "x" + digit.repeat(6));
    }

    private static String convert(String input, Pattern bungee, Pattern hex, String markers) {
        if (input == null || input.isEmpty()) return input;

        // Un solo recorrido de izquierda a derecha: hace falta el ORDEN para saber que
        // decoraciones (&l, &o...) siguen abiertas cuando llega un color. En legacy un color
        // resetea el formato ("&#b0b0b8&lCABALLERO &fx": la x NO es negrita); en MiniMessage
        // la negrita seguiria, asi que antes de cada color se cierran las decoraciones abiertas.
        StringBuilder out = new StringBuilder(input.length() + 16);
        java.util.ArrayList<String> open = new java.util.ArrayList<>(5);
        Matcher b = bungee.matcher(input);
        Matcher h = hex.matcher(input);
        int i = 0;
        int length = input.length();
        while (i < length) {
            char c = input.charAt(i);
            if (markers.indexOf(c) < 0 || i + 1 >= length) {
                out.append(c);
                i++;
                continue;
            }
            // Hex de Bungee primero: sus §x/§1... se confundirian con codigos de un caracter.
            b.region(i, length);
            if (b.lookingAt()) {
                StringBuilder rgb = new StringBuilder(6);
                for (int group = 1; group <= 6; group++) rgb.append(b.group(group));
                color(out, open, "<#" + rgb + ">");
                i = b.end();
                continue;
            }
            // Hex: &#RRGGBB / §#RRGGBB -> <#RRGGBB>
            h.region(i, length);
            if (h.lookingAt()) {
                color(out, open, "<#" + h.group(1) + ">");
                i = h.end();
                continue;
            }
            // Codigos de un caracter tras & o §.
            char code = Character.toLowerCase(input.charAt(i + 1));
            String colorTag = COLOR_TAGS.get(code);
            String decoration = DECORATION_TAGS.get(code);
            if (colorTag != null) {
                color(out, open, colorTag);
            } else if (decoration != null) {
                if (!open.contains(decoration)) {
                    open.add(decoration);
                    out.append('<').append(decoration).append('>');
                }
            } else if (code == 'r') {
                open.clear();
                out.append("<reset>");
            } else {
                out.append(c);
                i++;
                continue;
            }
            i += 2;
        }
        return out.toString();
    }

    /** Cierra las decoraciones legacy abiertas (de la ultima a la primera) y pone el color. */
    private static void color(StringBuilder out, java.util.List<String> open, String tag) {
        for (int k = open.size() - 1; k >= 0; k--) out.append("</").append(open.get(k)).append('>');
        open.clear();
        out.append(tag);
    }

    private static final java.util.Map<Character, String> COLOR_TAGS = java.util.Map.ofEntries(
            java.util.Map.entry('0', "<black>"), java.util.Map.entry('1', "<dark_blue>"),
            java.util.Map.entry('2', "<dark_green>"), java.util.Map.entry('3', "<dark_aqua>"),
            java.util.Map.entry('4', "<dark_red>"), java.util.Map.entry('5', "<dark_purple>"),
            java.util.Map.entry('6', "<gold>"), java.util.Map.entry('7', "<gray>"),
            java.util.Map.entry('8', "<dark_gray>"), java.util.Map.entry('9', "<blue>"),
            java.util.Map.entry('a', "<green>"), java.util.Map.entry('b', "<aqua>"),
            java.util.Map.entry('c', "<red>"), java.util.Map.entry('d', "<light_purple>"),
            java.util.Map.entry('e', "<yellow>"), java.util.Map.entry('f', "<white>"));

    private static final java.util.Map<Character, String> DECORATION_TAGS = java.util.Map.of(
            'l', "bold", 'm', "strikethrough", 'n', "underlined", 'o', "italic", 'k', "obfuscated");

    /**
     * Codigo legacy del color ("&c" para los 16 vanilla, "&#RRGGBB" para RGB), o "" si es
     * null. El camino inverso a {@link #toMini}: para plugins que solo entienden & (TAB).
     */
    public static String code(net.kyori.adventure.text.format.TextColor color) {
        if (color == null) return "";
        net.kyori.adventure.text.format.NamedTextColor named =
                net.kyori.adventure.text.format.NamedTextColor.namedColor(color.value());
        if (named != null) {
            String c = NAMED_CODES.get(named.toString());
            if (c != null) return "&" + c;
        }
        return String.format("&#%06x", color.value());
    }

    private static final java.util.Map<String, String> NAMED_CODES = java.util.Map.ofEntries(
            java.util.Map.entry("black", "0"), java.util.Map.entry("dark_blue", "1"),
            java.util.Map.entry("dark_green", "2"), java.util.Map.entry("dark_aqua", "3"),
            java.util.Map.entry("dark_red", "4"), java.util.Map.entry("dark_purple", "5"),
            java.util.Map.entry("gold", "6"), java.util.Map.entry("gray", "7"),
            java.util.Map.entry("dark_gray", "8"), java.util.Map.entry("blue", "9"),
            java.util.Map.entry("green", "a"), java.util.Map.entry("aqua", "b"),
            java.util.Map.entry("red", "c"), java.util.Map.entry("light_purple", "d"),
            java.util.Map.entry("yellow", "e"), java.util.Map.entry("white", "f"));
}
