package dev.kaku.core.util;

import net.kyori.adventure.text.logger.slf4j.ComponentLogger;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * El banner de arranque de la familia: el mismo dibujo para Kaku, Chatalyst, Ichiba y los que
 * vengan, cada uno con su simbolo y su color de acento.
 *
 * <p>Dos reglas, arriba y abajo, en vez de un recuadro: la consola antepone
 * {@code [HH:MM:SS INFO]: [Plugin]} a CADA linea, asi que un borde izquierdo nunca alinea y el
 * cuadro se ve partido. Entre las reglas van el nombre (o su rotulo), la version, una linea de
 * subtitulo y filas "etiqueta valor" con la etiqueta a ancho fijo, que es lo que las alinea.
 *
 * <p>Si el plugin trae el simbolo de su marca ({@link ConsoleLogo}), va a la izquierda y todo lo
 * demas a su derecha, como en la firma horizontal del logo.
 *
 * <p>Los textos son MiniMessage. La etiqueta de una fila, los elementos de una lista envuelta y
 * el simbolo son texto plano: se escapan, y su ancho se mide en caracteres (puntos de codigo).
 */
public final class Banner {

    /** Acento de Kaku: no tiene color, blanco y negro. */
    public static final String ACCENT_KAKU = "gray";
    /** Acento de Chatalyst: azul vivo de la chispa del chat (ama-iro). */
    public static final String ACCENT_CHATALYST = "#2CA9E1";
    /** Acento de Ichiba: ambar (yamabuki). */
    public static final String ACCENT_ICHIBA = "#F8B500";
    /** Acento de Matsuri: verde hierba nueva (wakakusa). */
    public static final String ACCENT_MATSURI = "#C3D825";
    /** Acento de Kanban: el tono de un letrero de madera (shirotsurubami). */
    public static final String ACCENT_KANBAN = "#CBB994";
    /** Acento de Mado: azul cielo (sora-iro). */
    public static final String ACCENT_MADO = "#A0D8EF";
    /** Acento de Hashi: verde de bambu joven (wakatake-iro). */
    public static final String ACCENT_HASHI = "#68BE8D";
    /** Acento de Kazari: glicinia (fuji-murasaki). */
    public static final String ACCENT_KAZARI = "#A59ACA";
    /** Acento de Mamori: bermellon (shu-iro), el color de la intervencion. */
    public static final String ACCENT_MAMORI = "#EB6101";
    // Los mismos que brand/NOTAS.md y docs/content/sites.json: una marca, un color.

    /** Caracteres visibles de las reglas (sin simbolo; con el, se alargan lo que ocupa). */
    static final int RULE_WIDTH = 58;
    /** Ancho fijo de la etiqueta de una fila. */
    static final int LABEL_WIDTH = 10;
    /** Caracteres visibles del valor de una fila envuelta: etiqueta y sangria caben en la regla. */
    static final int WRAP_WIDTH = 52;
    /** Lo minimo que se le deja al valor envuelto aunque una etiqueta muy larga ensanche la columna. */
    static final int MIN_WRAP_WIDTH = 20;

    /** Sangria de todo lo que va entre las reglas. */
    private static final String MARGIN = "  ";
    /** Aire entre el simbolo y el texto. */
    private static final String GAP = "   ";

    private final String name;
    private final String version;
    private String accent = "white";
    private List<String> art = List.of();
    private List<String> logo = List.of();
    private String logoColor = "white";
    private String subtitle = "";
    private String footer = "";
    /** Las filas tal como se piden: se componen al pintar, cuando ya se sabe el ancho de la columna. */
    private final List<Row> rows = new ArrayList<>();

    /** Una fila "etiqueta valor", o una lista que se reparte en varias. */
    private sealed interface Row permits Single, Wrapped {
        String label();
    }

    private record Single(String label, String value) implements Row {
    }

    private record Wrapped(String label, List<String> items, String color) implements Row {
    }

    private Banner(String name, String version) {
        this.name = name;
        this.version = version;
    }

    public static Banner of(String name, String version) {
        return new Banner(name, version == null ? "" : version);
    }

    /** Color de las etiquetas: un nombre de MiniMessage ({@code yellow}) o un hex ({@code #F8B500}). */
    public Banner accent(String color) {
        this.accent = color;
        return this;
    }

    /** Rotulo en varias lineas que sustituye al nombre; la version va junto a la ultima. */
    public Banner art(String... lines) {
        this.art = List.of(lines);
        return this;
    }

    /**
     * El simbolo de la marca, a la izquierda del texto. Sin lineas (un plugin que no trae
     * dibujo) el banner queda como siempre.
     *
     * @param lines el dibujo, normalmente {@link ConsoleLogo#of}
     * @param color su tinta: un nombre de MiniMessage o un hex
     */
    public Banner logo(List<String> lines, String color) {
        this.logo = lines == null ? List.of() : List.copyOf(lines);
        this.logoColor = color;
        return this;
    }

    public Banner subtitle(String text) {
        this.subtitle = text == null ? "" : text;
        return this;
    }

    /**
     * Fila "etiqueta valor". La etiqueta es texto plano; el valor admite MiniMessage y sin color
     * propio sale en blanco.
     */
    public Banner row(String label, String value) {
        rows.add(new Single(label == null ? "" : label, value == null ? "" : value));
        return this;
    }

    /**
     * Una lista larga repartida en varias filas alineadas: la primera lleva la etiqueta y las de
     * continuacion van sin ella, asi el bloque respeta la rejilla en vez de derramarse en una sola
     * linea. Los elementos son texto plano (se mide su ancho visible) y salen en {@code color}.
     */
    public Banner wrapped(String label, List<String> items, String color) {
        if (!items.isEmpty()) rows.add(new Wrapped(label == null ? "" : label, List.copyOf(items), color));
        return this;
    }

    /**
     * Ancho de la columna de etiquetas: el fijo, o el de la etiqueta mas larga mas un espacio.
     * Una etiqueta larga ensancha la columna de TODAS las filas en vez de empujar solo su valor.
     */
    private int labelColumn() {
        int widest = 0;
        for (Row row : rows) widest = Math.max(widest, width(row.label()));
        return Math.max(LABEL_WIDTH, widest == 0 ? 0 : widest + 1);
    }

    private List<String> renderRows() {
        int column = labelColumn();
        // Lo que la columna crece se le quita al valor envuelto: la fila sigue cabiendo en la regla.
        int wrapWidth = Math.max(MIN_WRAP_WIDTH, WRAP_WIDTH - (column - LABEL_WIDTH));
        List<String> out = new ArrayList<>();
        for (Row row : rows) {
            switch (row) {
                case Single single -> out.add(formatRow(column, single.label(), single.value()));
                case Wrapped list -> wrap(out, column, wrapWidth, list);
            }
        }
        return out;
    }

    private void wrap(List<String> out, int column, int wrapWidth, Wrapped list) {
        String open = "<" + list.color() + ">";
        String separator = "<dark_gray>, " + open;
        List<String> line = new ArrayList<>();
        int length = 0;
        boolean first = true;
        for (String item : list.items()) {
            int addition = line.isEmpty() ? width(item) : 2 + width(item);
            if (!line.isEmpty() && length + addition > wrapWidth) {
                out.add(formatRow(column, first ? list.label() : "", open + String.join(separator, line)));
                first = false;
                line = new ArrayList<>();
                length = 0;
                addition = width(item);
            }
            line.add(plain(item));
            length += addition;
        }
        if (!line.isEmpty()) {
            out.add(formatRow(column, first ? list.label() : "", open + String.join(separator, line)));
        }
    }

    /**
     * Caracteres que se ven: puntos de codigo, no unidades UTF-16 ({@code String.length()}
     * cuenta 2 por cada caracter fuera del plano basico y descuadraba la columna).
     */
    static int width(String text) {
        return text.codePointCount(0, text.length());
    }

    /**
     * Texto plano listo para ir entre etiquetas MiniMessage. {@link MM#escape} ya dobla la
     * {@code \} final que escaparia la etiqueta de detras ({@code </color>}, el separador).
     */
    static String plain(String text) {
        return MM.escape(text);
    }

    private static String padRight(String text, int width) {
        return text + " ".repeat(Math.max(0, width - width(text)));
    }

    /** La fila que dice sobre que core corre un plugin. Kaku no la lleva. */
    public Banner core(String kakuVersion) {
        return row("Core", "Kaku <dark_gray>" + kakuVersion);
    }

    /** Linea de cierre, justo antes de la regla de abajo. */
    public Banner footer(String text) {
        this.footer = text == null ? "" : text;
        return this;
    }

    /** Las lineas del banner, en MiniMessage y en orden, para una consola que lo escribe todo. */
    public List<String> lines() {
        return lines(StandardCharsets.UTF_8);
    }

    /**
     * Las lineas del banner para una consola con ese juego de caracteres. Lo que no sabe
     * escribir se cambia por ASCII: una regla de guiones en vez de una ristra de interrogaciones.
     */
    List<String> lines(Charset console) {
        // El rotulo esta hecho de bloques: donde no se pueden escribir, vuelve el nombre.
        boolean drawArt = !art.isEmpty() && ConsoleText.canWrite(console, String.join("", art));
        List<String> text = new ArrayList<>();
        if (drawArt) {
            for (int i = 0; i < art.size(); i++) {
                String line = "<white>" + art.get(i) + "</white>";
                text.add(i == art.size() - 1 ? line + versionTag() : line);
            }
        } else {
            text.add("<white><bold>" + name + "</bold></white>" + versionTag());
        }
        if (!subtitle.isEmpty()) text.add("<italic><gray>" + subtitle + "</gray></italic>");
        if (!rows.isEmpty()) {
            text.add("");
            text.addAll(renderRows());
        }

        List<String> out = new ArrayList<>();
        int ruleWidth = RULE_WIDTH;
        if (logo.isEmpty()) {
            for (String line : text) out.add(line.isEmpty() ? "" : MARGIN + line);
            out.add("");
            if (!footer.isEmpty()) out.add(MARGIN + "<gray>" + footer);
        } else {
            if (!footer.isEmpty()) {
                text.add("");
                text.add("<gray>" + footer);
            }
            int logoWidth = logo.stream().mapToInt(Banner::width).max().orElse(0);
            ruleWidth += logoWidth + GAP.length();
            out.addAll(beside(logoWidth, text));
            out.add("");
        }

        String rule = "<white>" + "─".repeat(ruleWidth) + "</white>";
        out.addAll(0, List.of("", rule, ""));
        out.add(rule);
        out.add("");
        out.replaceAll(line -> ConsoleText.fit(console, line));
        return out;
    }

    /**
     * El simbolo a la izquierda y el texto a su derecha. Si el simbolo es mas alto, el texto
     * se centra contra el; si el texto es mas largo, sigue por debajo en su misma columna.
     */
    private List<String> beside(int logoWidth, List<String> text) {
        int textTop = Math.max(0, (logo.size() - text.size()) / 2);
        int height = Math.max(logo.size(), textTop + text.size());
        List<String> out = new ArrayList<>(height);
        for (int i = 0; i < height; i++) {
            String mark = i < logo.size() ? logo.get(i) : "";
            int at = i - textTop;
            String words = at >= 0 && at < text.size() ? text.get(at) : "";
            if (words.isEmpty()) {
                out.add(mark.isBlank() ? "" : MARGIN + ink(mark.stripTrailing()));
            } else {
                out.add(MARGIN + ink(padRight(mark, logoWidth)) + GAP + words);
            }
        }
        return out;
    }

    /**
     * El dibujo en su tinta. Escapado: el simbolo es un dibujo, no MiniMessage, y un {@code <}
     * en un logo se comeria la linea (o la tiraria entera en {@link #print}).
     */
    private String ink(String mark) {
        return mark.isBlank() ? mark : "<color:" + logoColor + ">" + plain(mark) + "</color>";
    }

    /** Lo imprime en la consola de este servidor, con lo que esa consola sabe escribir. */
    public void print(ComponentLogger logger) {
        List<String> rendered;
        try {
            rendered = lines(ConsoleText.charset());
        } catch (RuntimeException broken) {
            // El banner es decoracion: si algo sale mal al armarlo, el plugin arranca igual.
            logger.info(net.kyori.adventure.text.Component.text(
                    name + (version.isEmpty() ? "" : " v" + version)));
            return;
        }
        for (String line : rendered) {
            try {
                logger.info(MM.full(line));
            } catch (RuntimeException broken) {
                // Una etiqueta MiniMessage mal formada (un nombre de comprador o de carpeta con
                // un '<' suelto) no puede llevarse por delante el arranque: se salta esa linea.
            }
        }
    }

    private String versionTag() {
        return version.isEmpty() ? "" : "  <white>v" + version + "</white>";
    }

    private String formatRow(int column, String label, String value) {
        return "<color:" + accent + ">" + plain(padRight(label, column))
                + "</color><white>" + value;
    }
}
