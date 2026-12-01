package dev.kaku.core.rank;

import dev.kaku.core.config.ConfigDoctor;
import dev.kaku.core.util.YamlFiles;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.logging.Logger;

/**
 * Deja {@code plugins/Kaku/ranks.yml} listo. Cuando el catalogo de rangos era de Chatalyst, la
 * seccion {@code Rank_Catalog} vivia en {@code plugins/Chatalyst/integrations.yml} (antes, en
 * {@code config.yml} o en {@code moved-out.yml}). Se copia <b>una vez</b> sobre el
 * {@code ranks.yml} de fabrica de Kaku, que conserva asi su documentacion. En
 * {@code plugins/Chatalyst/} no se toca nada. Mismo patron que
 * {@code dev.kaku.core.db.CoreStorageConfig}:
 * <ul>
 *   <li>La marca ({@value RankCatalog#DONE}) se escribe solo si todo fue bien; mientras tanto
 *       queda {@value RankCatalog#PENDING} y el siguiente arranque (o {@code /kaku reload}) lo
 *       reintenta.</li>
 *   <li>Un {@code ranks.yml} que ya existe no se pisa nunca: es del dueno.</li>
 *   <li>Una instalacion ya migrada que perdio su {@code ranks.yml} recibe el de fabrica y un
 *       aviso; no se reimporta sola.</li>
 *   <li><b>Fallo cerrado.</b> Si el archivo de Chatalyst existe pero no se puede leer, no se
 *       escribe nada ({@link Outcome#FAILED}): un catalogo vacio en su lugar rechazaria todos los
 *       pagos de Tebex sin que nadie viera por que.</li>
 * </ul>
 *
 * <p>Sin Bukkit: recibe carpetas y el texto de fabrica, para poder probarlo entero.
 */
public final class RankCatalogImport {

    /** Archivos de Chatalyst donde pudo estar el catalogo, del mas nuevo al mas antiguo. */
    private static final List<String> SOURCES =
            List.of("integrations.yml", "config.yml", "moved-out.yml");

    private RankCatalogImport() {
    }

    /** El texto del {@code ranks.yml} de fabrica (el del jar de Kaku). */
    @FunctionalInterface
    public interface Factory {
        String text() throws IOException;
    }

    public enum Outcome {
        /** Ya habia un {@code ranks.yml}: no se toco. */
        KEPT,
        /** Se copio el catalogo de Chatalyst. */
        IMPORTED,
        /** Chatalyst no tenia catalogo (o estaba vacio): se escribio el de fabrica. */
        FACTORY,
        /** Ya se habia importado y faltaba el archivo: se recreo el de fabrica. */
        RECREATED,
        /** No se pudo: nada escrito y queda pendiente. */
        FAILED
    }

    /** @param message para la consola y para quien hace {@code /kaku reload}; null si no hay nada que decir */
    public record Result(Outcome outcome, String message) {
    }

    /** Hace lo que toque. Nunca lanza. */
    public static Result run(File kakuDir, File chatalystDir, Factory factory, Logger log) {
        File ranks = new File(kakuDir, RankCatalog.FILE);
        File done = new File(kakuDir, RankCatalog.DONE);
        File pending = new File(kakuDir, RankCatalog.PENDING);
        String kaku = "plugins/" + kakuDir.getName();
        String chatalyst = "plugins/" + chatalystDir.getName();
        if (ranks.exists()) {
            // Del dueno, o de una importacion que llego a escribirlo: no se toca. Una marca
            // pendiente aqui es un corte justo despues de escribirlo: ya esta hecho.
            if (!done.exists()) finish(done, pending, log);
            return new Result(Outcome.KEPT, null);
        }
        if (done.exists()) {
            String text;
            try {
                text = factory.text();
                YamlFiles.writeAtomic(ranks, text);
            } catch (IOException failure) {
                return fail(log, kaku + "/" + RankCatalog.FILE + " is missing and could not be"
                        + " recreated: " + failure.getMessage() + ".");
            }
            log.warning(kaku + "/" + RankCatalog.FILE + " was missing and has been recreated with"
                    + " the factory file, which has NO ranks. It is NOT imported again from "
                    + chatalyst + " (that was done once already): write your ranks here again, or"
                    + " delete " + kaku + "/" + RankCatalog.DONE + " to import them again from "
                    + chatalyst + ".");
            return new Result(Outcome.RECREATED, null);
        }
        boolean retry = pending.exists();
        mark(pending, log);
        if (retry) {
            log.info("Retrying the import of the rank catalog from " + chatalyst
                    + " that did not finish last time.");
        }
        Source source;
        try {
            source = chatalystCatalog(chatalystDir);
        } catch (Unreadable broken) {
            return fail(log, broken.getMessage() + " Kaku has no rank catalog until that file is"
                    + " fixed (or " + kaku + "/" + RankCatalog.FILE + " is written by hand), so"
                    + " Tebex deliveries will be rejected and rank sync has nothing to mirror."
                    + " Fix it and run /kaku reload.");
        }
        String text;
        try {
            text = source == null ? factory.text() : merged(factory.text(), source.catalog());
        } catch (IOException | InvalidConfigurationException failure) {
            return fail(log, "Kaku could not build " + kaku + "/" + RankCatalog.FILE + ": "
                    + failure.getMessage() + ". Restart once the jar is intact.");
        }
        try {
            YamlFiles.writeAtomic(ranks, text);
        } catch (IOException failure) {
            return fail(log, "Kaku could not write " + kaku + "/" + RankCatalog.FILE + ": "
                    + failure.getMessage() + ". Check that the folder is writable.");
        }
        finish(done, pending, log);
        if (source == null) return new Result(Outcome.FACTORY, null);
        String line = "Imported the rank catalog (" + source.catalog().getKeys(false).size()
                + " rank(s)) from " + chatalyst + "/" + source.file() + " into " + kaku + "/"
                + RankCatalog.FILE + ". Nothing was removed from " + chatalyst
                + "; from now on the ranks live in Kaku's file (/kaku reload).";
        log.info(line);
        return new Result(Outcome.IMPORTED, line);
    }

    /**
     * Por que no se puede usar ese {@code ranks.yml}, o null si se lee bien (o no existe). Un
     * error de sintaxis no se lee como "vacio".
     */
    public static String problemWith(File ranks) {
        String shown = "plugins/" + ranks.getAbsoluteFile().getParentFile().getName() + "/"
                + ranks.getName();
        if (!ranks.isFile()) return null;
        try {
            YamlConfiguration yaml = YamlFiles.load(ranks);
            if (yaml.contains(RankCatalog.SECTION)
                    && !yaml.isConfigurationSection(RankCatalog.SECTION)) {
                return shown + " has a " + RankCatalog.SECTION + " entry that is not a section";
            }
            return null;
        } catch (InvalidConfigurationException broken) {
            return shown + " has a YAML syntax error: " + firstLine(broken.getMessage());
        } catch (IOException unreadable) {
            return shown + " could not be read: " + unreadable.getMessage();
        }
    }

    // ---- origen --------------------------------------------------------------------------

    /** El catalogo de Chatalyst y de que archivo sale. */
    private record Source(String file, ConfigurationSection catalog) {
    }

    private static final class Unreadable extends Exception {
        Unreadable(String message) {
            super(message);
        }
    }

    /**
     * El primer archivo (del mas nuevo al mas antiguo) con un catalogo que tenga rangos, o null si
     * ninguno lo tiene. Si CUALQUIERA de los archivos existe y no se lee, no se sabe cual era el
     * bueno: ni se elige otro ni se sustituye por uno vacio.
     */
    private static Source chatalystCatalog(File chatalystDir) throws Unreadable {
        Source first = null;
        for (String name : SOURCES) {
            ConfigurationSection catalog = readCatalog(new File(chatalystDir, name),
                    "plugins/" + chatalystDir.getName() + "/" + name);
            if (first == null && catalog != null && !catalog.getKeys(false).isEmpty()) {
                first = new Source(name, catalog);
            }
        }
        return first;
    }

    /** La seccion Rank_Catalog de ese archivo; null si no existe el archivo o no la tiene. */
    private static ConfigurationSection readCatalog(File file, String shown) throws Unreadable {
        if (!file.isFile()) return null;
        ConfigurationSection section;
        try {
            YamlConfiguration yaml = YamlFiles.load(file);
            if (!yaml.contains(RankCatalog.SECTION)) return null;
            section = yaml.getConfigurationSection(RankCatalog.SECTION);
            if (section == null) {
                throw new Unreadable(shown + " has a " + RankCatalog.SECTION
                        + " entry that is not a section, so Kaku cannot know your ranks.");
            }
        } catch (InvalidConfigurationException broken) {
            // El error de sintaxis suele estar en otra parte: si el bloque se lee entero, vale.
            ConfigDoctor.SectionRescue rescue;
            try {
                rescue = ConfigDoctor.rescueSection(ConfigDoctor.readLines(file),
                        RankCatalog.SECTION);
            } catch (IOException unreadable) {
                throw unreadable(shown, unreadable.getMessage());
            }
            if (rescue.unreadable()) throw unreadable(shown, firstLine(broken.getMessage()));
            section = rescue.section();
            if (section == null) return null;
        } catch (IOException unreadable) {
            throw unreadable(shown, unreadable.getMessage());
        }
        // Un valor con bytes que no son UTF-8 se copiaria cambiado: mejor que el dueno lo vea.
        if (section.getValues(true).values().toString().indexOf('�') >= 0) {
            throw unreadable(shown, "its " + RankCatalog.SECTION
                    + " has characters that are not UTF-8");
        }
        return section;
    }

    private static Unreadable unreadable(String shown, String detail) {
        return new Unreadable(shown + " exists but could not be read (" + detail + ").");
    }

    /** El ranks.yml de fabrica con el catalogo de Chatalyst puesto en su seccion. */
    static String merged(String factory, ConfigurationSection catalog)
            throws InvalidConfigurationException {
        YamlConfiguration out = new YamlConfiguration();
        out.loadFromString(factory);
        // Se rellena la seccion que ya esta (la de fabrica es "{}") y no se sustituye: asi los
        // comentarios de la clave, que son la documentacion, se quedan.
        ConfigurationSection target = out.getConfigurationSection(RankCatalog.SECTION);
        if (target == null) target = out.createSection(RankCatalog.SECTION);
        RankCatalog.copyInto(catalog, target);
        return out.saveToString();
    }

    // ---- marcas --------------------------------------------------------------------------

    private static Result fail(Logger log, String message) {
        log.severe(message);
        return new Result(Outcome.FAILED, message);
    }

    private static void mark(File marker, Logger log) {
        try {
            Files.createDirectories(marker.getAbsoluteFile().getParentFile().toPath());
            if (!marker.exists()) {
                Files.writeString(marker.toPath(), "Kaku is importing the Rank_Catalog section of"
                        + " plugins/Chatalyst. If this file is still here, it did not finish and"
                        + " will try again on the next start (or /kaku reload).\n",
                        StandardCharsets.UTF_8);
            }
        } catch (IOException failure) {
            log.warning("Could not write " + marker.getName() + ": " + failure.getMessage());
        }
    }

    private static void finish(File done, File pending, Logger log) {
        try {
            Files.createDirectories(done.getAbsoluteFile().getParentFile().toPath());
            Files.writeString(done.toPath(), "Kaku already took the Rank_Catalog section from"
                    + " plugins/Chatalyst (or had nothing to take) and will not do it again.\n",
                    StandardCharsets.UTF_8);
            Files.deleteIfExists(pending.toPath());
        } catch (IOException failure) {
            // Sin la marca se repite la comprobacion, que no pisa nada: solo cuesta un aviso.
            log.warning("Could not write " + done.getName() + ": " + failure.getMessage());
        }
    }

    private static String firstLine(String message) {
        if (message == null) return "unknown error";
        int newline = message.indexOf('\n');
        return newline > 0 ? message.substring(0, newline) : message;
    }
}
