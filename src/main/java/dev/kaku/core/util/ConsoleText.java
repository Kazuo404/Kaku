package dev.kaku.core.util;

import java.nio.charset.Charset;
import java.nio.charset.CharsetEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Lo que la consola de este servidor sabe escribir.
 *
 * <p>Una regla de caja ({@code ─}) o un bloque ({@code █}) solo se ven si la consola los puede
 * codificar. Donde no puede (un Windows con su pagina de codigos de siempre, un contenedor con
 * el locale POSIX) Java los cambia por {@code ?} y el banner de arranque sale como una ristra
 * de interrogaciones. Antes de imprimir se pregunta aqui, y lo que no cabe se cambia por su
 * pariente ASCII mas cercano.
 */
public final class ConsoleText {

    /** Lo que se pone en lugar de cada simbolo cuando la consola no lo sabe escribir. */
    private static final Map<Character, String> ASCII = Map.ofEntries(
            Map.entry('─', "-"), Map.entry('━', "="), Map.entry('│', "|"),
            Map.entry('·', "-"), Map.entry('•', "*"), Map.entry('»', ">"), Map.entry('«', "<"),
            Map.entry('→', "->"), Map.entry('…', "..."), Map.entry('✦', "*"), Map.entry('‣', ">"),
            Map.entry('“', "\""), Map.entry('”', "\""), Map.entry('‘', "'"), Map.entry('’', "'"),
            Map.entry('–', "-"), Map.entry('—', "-"));

    private ConsoleText() {
    }

    /**
     * El juego de caracteres con el que la JVM escribe en la consola. {@code stdout.encoding}
     * existe desde Java 19 y es justo eso; los otros dos cubren una JVM que no lo traiga.
     */
    public static Charset charset() {
        for (String property : new String[]{"stdout.encoding", "sun.stdout.encoding", "native.encoding"}) {
            String name = System.getProperty(property);
            if (name == null || name.isBlank()) continue;
            try {
                return Charset.forName(name);
            } catch (RuntimeException unknown) {
                // Un nombre que esta JVM no conoce: se prueba con la propiedad siguiente.
            }
        }
        return Charset.defaultCharset();
    }

    /** Si ese juego de caracteres puede escribir el texto entero, sin sustituir nada. */
    public static boolean canWrite(Charset charset, String text) {
        try {
            return charset.canEncode() && charset.newEncoder().canEncode(text);
        } catch (UnsupportedOperationException decodeOnly) {
            // Un charset de solo decodificacion no sabe escribir nada.
            return false;
        }
    }

    /** Un encoder para {@code charset}, o el de US-ASCII si ese charset no sabe codificar. */
    private static CharsetEncoder encoderFor(Charset charset) {
        try {
            if (charset.canEncode()) return charset.newEncoder();
        } catch (UnsupportedOperationException decodeOnly) {
            // cae al de ASCII
        }
        return StandardCharsets.US_ASCII.newEncoder();
    }

    /**
     * El mismo texto con lo que no se puede escribir cambiado por ASCII: su pariente mas cercano
     * si lo tiene, y si no una interrogacion, que es lo que pondria Java de todos modos.
     */
    public static String fit(Charset charset, String text) {
        CharsetEncoder encoder = encoderFor(charset);
        if (encoder.canEncode(text)) return text;
        StringBuilder out = new StringBuilder(text.length() + 8);
        for (int i = 0; i < text.length(); ) {
            int point = text.codePointAt(i);
            int length = Character.charCount(point);
            String piece = text.substring(i, i + length);
            if (encoder.canEncode(piece)) {
                out.append(piece);
            } else {
                String ascii = length == 1 ? ASCII.get(text.charAt(i)) : null;
                out.append(ascii != null ? ascii : "?");
            }
            i += length;
        }
        return out.toString();
    }
}
