package dev.kaku.core.config;

import dev.kaku.core.util.YamlFiles;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

/**
 * La configuracion de un plugin pequeño repartida en unos pocos archivos ({@code config.yml}
 * mas las partes que declare: {@code gifts.yml}, {@code rentals.yml}...) y servida como un
 * solo {@code getConfig()}, para que el resto del plugin no sepa que esta partida.
 *
 * <p>Es la version corta de {@link ConfigFiles}, que hace lo mismo para Chatalyst pero carga
 * con años de reubicaciones y de migracion desde un config.yml monolitico. Aqui no hay nada
 * de eso: cada parte es un archivo que el dueño edita a mano, y esta clase solo LEE.
 *
 * <pre>
 *   // en el plugin:
 *   &#64;Override public void reloadConfig() {
 *       super.reloadConfig();          // config.yml
 *       parts.mergeInto(getConfig());  // + las partes, y los valores de fabrica debajo
 *   }
 * </pre>
 */
public final class ConfigParts {

    /** Un recurso del jar. Aparte del plugin para poder probar la mezcla sin servidor. */
    public interface Bundled {
        /** El recurso, o null si el jar no lo trae. */
        InputStream open(String name) throws IOException;
    }

    private final JavaPlugin plugin;
    private final List<String> parts;

    /** @param parts los archivos ademas de config.yml, en el orden en que se leen */
    public ConfigParts(JavaPlugin plugin, String... parts) {
        this.plugin = plugin;
        this.parts = List.of(parts);
    }

    public List<String> parts() {
        return parts;
    }

    /** Escribe {@code config.yml} y cada parte que todavia no exista, con sus comentarios. */
    public void saveDefaults() {
        plugin.saveDefaultConfig();
        for (String part : parts) {
            if (!new File(plugin.getDataFolder(), part).exists()) plugin.saveResource(part, false);
        }
    }

    /** Superpone las partes sobre {@code cfg}, que ya trae config.yml cargado. */
    public void mergeInto(FileConfiguration cfg) {
        mergeIntoReporting(cfg);
    }

    /**
     * Como {@link #mergeInto}, pero dice que partes no se pudieron leer (y por eso quedaron con
     * los valores de fabrica). Para que una recarga no conteste "recargado" a ciegas: quien
     * recarga puede conservar la configuracion anterior o al menos avisar de que archivo falla.
     *
     * @return los nombres de las partes rotas, en el orden en que se leen; vacia si todo bien
     */
    public List<String> mergeIntoReporting(FileConfiguration cfg) {
        return mergeReporting(plugin.getDataFolder(), parts, cfg, plugin::getResource,
                plugin.getLogger());
    }

    /**
     * Nucleo sin servidor. Los archivos en disco entran como VALORES; los del jar como valores
     * por defecto, de modo que una clave que el archivo del dueño todavia no tiene (porque es
     * de una version mas nueva) se resuelve igualmente.
     *
     * <p>Un archivo que no parsea no se mezcla a medias: se dice cual es y esa parte funciona
     * con los valores de fabrica hasta que el dueño lo arregle.
     */
    static void merge(File dir, List<String> parts, FileConfiguration cfg, Bundled bundled,
                      Logger logger) {
        mergeReporting(dir, parts, cfg, bundled, logger);
    }

    /** {@link #merge} que ademas devuelve las partes que no parsearon. */
    static List<String> mergeReporting(File dir, List<String> parts, FileConfiguration cfg,
                                       Bundled bundled, Logger logger) {
        List<String> broken = new ArrayList<>();
        Map<String, String> owner = new LinkedHashMap<>();
        for (String section : cfg.getKeys(false)) owner.put(section, "config.yml");
        for (String part : parts) {
            File file = new File(dir, part);
            if (!file.exists()) continue;
            YamlConfiguration disk;
            try {
                disk = YamlFiles.load(file);
            } catch (Exception failure) {
                logger.severe(part + " could not be read, so its factory values are in use: "
                        + failure.getMessage());
                broken.add(part);
                continue;
            }
            for (String section : disk.getKeys(false)) {
                String before = owner.put(section, part);
                if (before != null && !before.equals(part)) {
                    logger.warning(section + " is written in both " + before + " and " + part
                            + "; the one in " + part + " is used. Remove the other copy.");
                }
            }
            ConfigFiles.copyTopLevel(cfg, disk);
        }
        for (String part : parts) {
            try (InputStream in = bundled.open(part)) {
                if (in == null) continue;
                cfg.addDefaults(YamlConfiguration.loadConfiguration(
                        new InputStreamReader(in, StandardCharsets.UTF_8)));
            } catch (IOException ignored) {
                // sin el recurso simplemente no hay valores de fabrica para esa parte
            }
        }
        return List.copyOf(broken);
    }

    /**
     * Lleva una seccion de {@code source} a {@code target} hoja a hoja, conservando los
     * comentarios que {@code target} ya tuviera en las claves que coinciden. Lo usa quien
     * importa la configuracion que el dueño tenia en otro sitio sobre un archivo de fabrica.
     *
     * @param wholesale la seccion es una coleccion del dueño (el decide que entradas hay): lo
     *                  que traiga {@code target} de fabrica se quita antes, para que una
     *                  entrada que el dueño habia borrado no vuelva
     * @return false si {@code source} no tiene esa seccion (y no se toca nada)
     */
    public static boolean carry(ConfigurationSection source, ConfigurationSection target,
                                String section, boolean wholesale) {
        if (!source.contains(section, true)) return false;
        Object value = source.get(section);
        if (!(value instanceof ConfigurationSection from)) {
            target.set(section, value);
            return true;
        }
        if (wholesale) target.set(section, null);
        if (target.getConfigurationSection(section) == null) target.createSection(section);
        for (String leaf : from.getKeys(true)) {
            Object leafValue = from.get(leaf);
            String path = section + "." + leaf;
            if (leafValue instanceof ConfigurationSection) {
                if (target.getConfigurationSection(path) == null) target.createSection(path);
            } else {
                target.set(path, leafValue);
            }
        }
        return true;
    }
}
