package dev.kaku.core.command;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Lo que es un comando, como dato: su nombre, sus alias, lo que se le explica al jugador y, si
 * depende de una funcion que se puede apagar, que interruptor de la configuracion la enciende.
 *
 * <p>Es lo que antes vivia en el bloque {@code commands:} del {@code plugin.yml}. Fuera de ahi,
 * cada plugin de la familia trae su catalogo ({@link CommandCatalog}) y registra sus comandos
 * el mismo, cuando de verdad arranca.
 *
 * @param name                nombre del comando, en minusculas
 * @param aliases             otros nombres, en minusculas
 * @param description         lo que hace, en una frase
 * @param usage               como se escribe; puede citar el comando como {@code <command>}
 * @param permission          el permiso que hace falta, varios separados por {@code ;} (basta
 *                            uno), o {@code null} si lo decide quien atiende el comando
 * @param toggle              el interruptor de su funcion, o {@code null} si existe siempre
 * @param stripForeignWhenOff con la funcion apagada, quitar tambien la palabra a otro plugin
 *                            que la tenga (ver {@link DeclaredCommands#apply})
 */
public record CommandSpec(String name, List<String> aliases, String description, String usage,
                          String permission, Toggle toggle, boolean stripForeignWhenOff) {

    /**
     * El interruptor que enciende la funcion de un comando.
     *
     * @param path      ruta en la configuracion del plugin, p. ej. {@code Mail.Enabled}
     * @param byDefault lo que vale si la configuracion no lo dice
     */
    public record Toggle(String path, boolean byDefault) {
    }

    public CommandSpec {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("a command needs a name");
        name = name.trim().toLowerCase(Locale.ROOT);
        List<String> clean = new ArrayList<>();
        for (String alias : aliases == null ? List.<String>of() : aliases) {
            if (alias == null) continue;
            String label = alias.trim().toLowerCase(Locale.ROOT);
            // Igual que el servidor con plugin.yml: un alias con ':' se confundiria con la
            // forma plugin:comando.
            if (!label.isEmpty() && label.indexOf(':') < 0 && !label.equals(name)
                    && !clean.contains(label)) {
                clean.add(label);
            }
        }
        aliases = List.copyOf(clean);
        description = description == null ? "" : description;
        usage = usage == null ? "" : usage;
        if (permission != null && permission.isBlank()) permission = null;
    }

    /** Si el comando depende de una funcion que se puede apagar. */
    public boolean gated() {
        return toggle != null;
    }

    /** El nombre y los alias, en ese orden. */
    public List<String> labels() {
        List<String> all = new ArrayList<>(aliases.size() + 1);
        all.add(name);
        all.addAll(aliases);
        return all;
    }
}
