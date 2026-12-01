package dev.kaku.core.spi;

import org.bukkit.configuration.file.FileConfiguration;

import java.util.function.Consumer;

/**
 * Una revision de lo que el dueno escribio en los yml, aportada por la pieza que lo entiende.
 *
 * <p>{@code /chatalyst doctor} solo sabe leer archivos; si un producto de la tienda entrega algo,
 * si un ID de Discord tiene la forma correcta o si una URL de Tebex es comprable lo sabe la
 * tienda, Discord o Tebex. Antes el doctor importaba sus clases para preguntarselo, y eso le
 * impedia bajar al core. Ahora cada pieza registra aqui su revision al arrancar
 * ({@link dev.kaku.core.service.ConfigChecks}) y el doctor solo las recorre: si la pieza no
 * esta instalada, su revision tampoco, y no se avisa de lo que nadie va a leer.
 *
 * <p>No toca nada ni hace E/S: recibe la config ya combinada (config.yml y sus archivos
 * repartidos) tal como esta en memoria.
 */
@FunctionalInterface
public interface ConfigCheck {

    /**
     * Revisa {@code config} y entrega a {@code problem} una frase por cada cosa que esta mal, en
     * ingles y lista para mostrar tal cual. Sin problemas, no llama a {@code problem}.
     */
    void check(FileConfiguration config, Consumer<String> problem);
}
