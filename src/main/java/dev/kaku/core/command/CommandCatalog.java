package dev.kaku.core.command;

import org.bukkit.plugin.Plugin;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Los comandos que declara un plugin, leidos de su {@code commands.yml}.
 *
 * <p>El archivo tiene la forma del bloque {@code commands:} de un {@code plugin.yml}, y tres
 * claves mas para lo que alli no cabia:
 * <pre>
 * commands:
 *   inbox:
 *     description: Read and send mail
 *     aliases: [mail]
 *     usage: /inbox [send &lt;player&gt; &lt;message&gt;]
 *     permission: chatalyst.command.mail
 *     enabled-by: Mail.Enabled          # el comando solo existe con esa funcion encendida
 *     enabled-default: false            # lo que vale Mail.Enabled si falta en la configuracion
 *     strip-foreign-when-off: true      # apagada, quitar tambien la palabra a otro plugin
 * </pre>
 *
 * <p>Por que fuera de {@code plugin.yml}: lo que se declara alli lo registra el servidor ANTES
 * de encender el plugin, y se queda registrado aunque el plugin no llegue a arrancar (sin core,
 * sin licencia). El resultado era un {@code /msg} que ya no era de nadie: quitado a Essentials y
 * sin nadie detras.
 *
 * <p>Se lee con el YAML a pelo y no con {@code YamlConfiguration}: esa clase descarta al cargar
 * las claves sin valor, y {@code nombre:} sin nada debajo es un comando valido (sin alias ni
 * permiso), igual que en {@code plugin.yml}. Se perdia sin avisar.
 */
public final class CommandCatalog {

    /** El recurso que trae cada jar. */
    public static final String RESOURCE = "commands.yml";

    private final Map<String, CommandSpec> specs;

    private CommandCatalog(Map<String, CommandSpec> specs) {
        this.specs = Collections.unmodifiableMap(specs);
    }

    /** El catalogo que viaja dentro del jar de ese plugin; vacio si no trae ninguno. */
    public static CommandCatalog load(Plugin plugin) {
        try (InputStream in = plugin.getResource(RESOURCE)) {
            if (in == null) return new CommandCatalog(Map.of());
            return parse(new InputStreamReader(in, StandardCharsets.UTF_8));
        } catch (IOException unreadable) {
            throw new IllegalStateException(RESOURCE + " cannot be read from " + plugin.getName(), unreadable);
        }
    }

    /** @param yaml el documento entero; {@code null} o vacio es un catalogo sin comandos */
    public static CommandCatalog parse(String yaml) {
        return yaml == null ? new CommandCatalog(Map.of()) : parse(new StringReader(yaml));
    }

    /** @param document el documento entero; los comandos cuelgan de su clave {@code commands} */
    public static CommandCatalog parse(Reader document) {
        Map<String, CommandSpec> specs = new LinkedHashMap<>();
        Object root = new Yaml(new SafeConstructor(new LoaderOptions())).load(document);
        Object commands = root instanceof Map<?, ?> map ? map.get("commands") : null;
        if (!(commands instanceof Map<?, ?> declared)) return new CommandCatalog(specs);
        for (Map.Entry<?, ?> command : declared.entrySet()) {
            // "nombre:" sin nada debajo (o con algo que no es un mapa) sigue siendo un comando.
            Map<?, ?> entry = command.getValue() instanceof Map<?, ?> keys ? keys : Map.of();
            String switchPath = text(entry.get("enabled-by"));
            CommandSpec.Toggle toggle = switchPath == null || switchPath.isBlank() ? null
                    : new CommandSpec.Toggle(switchPath.trim(), flag(entry.get("enabled-default")));
            CommandSpec spec = new CommandSpec(String.valueOf(command.getKey()),
                    aliases(entry.get("aliases")),
                    text(entry.get("description")),
                    text(entry.get("usage")),
                    text(entry.get("permission")),
                    toggle,
                    flag(entry.get("strip-foreign-when-off")));
            specs.put(spec.name(), spec);
        }
        return new CommandCatalog(specs);
    }

    /** Una lista, o una sola palabra suelta, como admite plugin.yml. */
    private static List<String> aliases(Object value) {
        List<String> out = new ArrayList<>();
        if (value instanceof List<?> list) {
            for (Object alias : list) {
                if (alias != null) out.add(String.valueOf(alias));
            }
        } else if (value != null) {
            out.add(String.valueOf(value));
        }
        return out;
    }

    private static String text(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private static boolean flag(Object value) {
        return value instanceof Boolean on ? on : value != null && Boolean.parseBoolean(String.valueOf(value));
    }

    /** El comando con ese nombre (no un alias), o {@code null}. */
    public CommandSpec spec(String name) {
        return name == null ? null : specs.get(name.toLowerCase(Locale.ROOT));
    }

    /** Todos, en el orden del archivo. */
    public Collection<CommandSpec> specs() {
        return specs.values();
    }

    public boolean isEmpty() {
        return specs.isEmpty();
    }
}
