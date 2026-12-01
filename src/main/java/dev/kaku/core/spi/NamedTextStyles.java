package dev.kaku.core.spi;

import java.util.Map;

/**
 * Los estilos de texto con nombre que el dueno del servidor definio ({@code <galaxy>Texto}): cada
 * uno es un identificador y un formato MiniMessage con {@code {text}} donde va el texto. Nacieron
 * para los carteles de madera ({@code Fancy_Signs.Styles}, hoy de Kanban) y los usan tambien los
 * carteles flotantes y los motivos de sancion de Chatalyst.
 *
 * <p>Lo ofrece quien guarda los estilos (Kanban). Sin proveedor ({@link #NONE}) no hay estilos
 * con nombre: el texto se escribe con sus colores y degradados de siempre.
 *
 * <p>Es de lectura y rapida; el mapa que devuelve no cambia (cada recarga trae otro).
 *
 * @since API 3
 */
@FunctionalInterface
public interface NamedTextStyles {

    /** El que se usa cuando nadie ofrece el servicio. */
    NamedTextStyles NONE = Map::of;

    /** id en minusculas -&gt; formato con {@code {text}}; nunca null. */
    Map<String, String> styles();
}
