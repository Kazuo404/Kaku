package dev.kaku.core.util;

import org.bukkit.plugin.Plugin;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * El simbolo de una marca de la familia, dibujado con caracteres para la consola.
 *
 * <p>Cada plugin lleva el suyo en {@code console/logo.<variante>.txt}, generado desde el SVG de
 * la marca por {@code tools/console_logo.py}: nadie lo dibuja a mano. Vienen tres variantes, de
 * la mas fiel a la mas tosca, y aqui se elige la primera que la consola sabe escribir entera:
 *
 * <ul>
 *   <li>{@code quadrants}: cuadrantes, 2x2 puntos por caracter. Consolas UTF-8.</li>
 *   <li>{@code blocks}: medios bloques. Paginas de codigo antiguas que si tienen bloques.</li>
 *   <li>{@code ascii}: solo ASCII. Cualquier consola.</li>
 * </ul>
 */
public final class ConsoleLogo {

    /** De la mas fiel a la que funciona en todas partes. */
    static final List<String> VARIANTS = List.of("quadrants", "blocks", "ascii");

    private ConsoleLogo() {
    }

    /** El dibujo de ese plugin para la consola de este servidor; vacio si no trae ninguno. */
    public static List<String> of(Plugin plugin) {
        return load(plugin::getResource, ConsoleText.charset());
    }

    /**
     * @param resources como se abre un recurso del jar (null si no existe)
     * @param console   el juego de caracteres de la consola
     */
    static List<String> load(Function<String, InputStream> resources, Charset console) {
        for (String variant : VARIANTS) {
            List<String> lines = read(resources.apply("console/logo." + variant + ".txt"));
            if (lines.isEmpty()) continue;
            if (ConsoleText.canWrite(console, String.join("", lines))) return lines;
        }
        return List.of();
    }

    private static List<String> read(InputStream stream) {
        if (stream == null) return List.of();
        try (stream) {
            String text = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            List<String> lines = new ArrayList<>();
            for (String line : text.split("\n", -1)) {
                lines.add(line.endsWith("\r") ? line.substring(0, line.length() - 1) : line);
            }
            // El archivo acaba en salto de linea: lo que queda detras no es una linea del dibujo.
            while (!lines.isEmpty() && lines.getLast().isBlank()) lines.removeLast();
            return List.copyOf(lines);
        } catch (IOException unreadable) {
            // Un dibujo que no se puede leer no es motivo para estropear el arranque.
            return List.of();
        }
    }
}
