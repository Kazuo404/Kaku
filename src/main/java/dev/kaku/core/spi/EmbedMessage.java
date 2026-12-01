package dev.kaku.core.spi;

import java.util.ArrayList;
import java.util.List;

/**
 * Una tarjeta para un chat externo (un embed de Discord), descrita sin depender de ninguno.
 *
 * <p>Quien construye el contenido — el mercado, por ejemplo — no deberia tener que conocer JDA
 * para contar que alguien vendio algo. Aqui se describe QUE se ensena; traducirlo a un embed de
 * verdad es cosa del plugin que habla con Discord, y eso hace que el texto se pueda probar sin
 * levantar un bot.
 *
 * <p>Todo viene recortado a los limites de la API de Discord desde el constructor. Un embed que
 * pasa de ellos no se envia a medias: la peticion entera la rechaza la API, asi que un nombre de
 * objeto absurdamente largo tiraria el aviso completo en vez de solo verse feo. Los campos sin
 * nombre o sin valor se descartan por lo mismo, y nunca hay mas de 25.
 *
 * @param title       titulo, nunca {@code null} (vacio si no hay)
 * @param description texto principal, nunca {@code null}
 * @param color       color de la franja, {@code 0xRRGGBB}
 * @param fields      campos en el orden en que se leen, inmutable
 * @param footer      pie, nunca {@code null}
 */
public record EmbedMessage(String title, String description, int color,
                           List<Field> fields, String footer) {

    /** Limites de la API de Discord, no nuestros. */
    private static final int MAX_TITLE = 256;
    private static final int MAX_DESCRIPTION = 4_096;
    private static final int MAX_FIELD_NAME = 256;
    private static final int MAX_FIELD_VALUE = 1_024;
    private static final int MAX_FOOTER = 2_048;
    private static final int MAX_FIELDS = 25;

    /** Un par nombre/valor; {@code inline} los pone uno al lado del otro. */
    public record Field(String name, String value, boolean inline) {
    }

    public EmbedMessage {
        title = bounded(title, MAX_TITLE);
        description = bounded(description, MAX_DESCRIPTION);
        footer = bounded(footer, MAX_FOOTER);
        List<Field> safe = new ArrayList<>();
        if (fields != null) {
            for (Field field : fields) {
                if (safe.size() >= MAX_FIELDS) break;
                if (field == null) continue;
                String name = bounded(field.name(), MAX_FIELD_NAME);
                String value = bounded(field.value(), MAX_FIELD_VALUE);
                // Discord rechaza un campo con nombre o valor vacio, y con el el embed entero.
                if (name.isBlank() || value.isBlank()) continue;
                safe.add(new Field(name, value, field.inline()));
            }
        }
        fields = List.copyOf(safe);
    }

    /** Empieza una tarjeta con ese titulo y color. */
    public static Builder titled(String title, int color) {
        return new Builder(title, color);
    }

    /** Construccion legible: el orden de los campos es el orden en que se leen. */
    public static final class Builder {

        private final String title;
        private final int color;
        private final List<Field> fields = new ArrayList<>();
        private String description = "";
        private String footer = "";

        private Builder(String title, int color) {
            this.title = title;
            this.color = color;
        }

        public Builder description(String value) {
            this.description = value == null ? "" : value;
            return this;
        }

        public Builder field(String name, String value, boolean inline) {
            fields.add(new Field(name, value, inline));
            return this;
        }

        public Builder footer(String value) {
            this.footer = value == null ? "" : value;
            return this;
        }

        public EmbedMessage build() {
            return new EmbedMessage(title, description, color, fields, footer);
        }
    }

    private static String bounded(String value, int max) {
        if (value == null) return "";
        String flat = value.replace('\r', ' ');
        if (flat.length() <= max) return flat;
        return flat.substring(0, Math.max(0, max - 1)) + "…";
    }
}
