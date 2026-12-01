package dev.kaku.core.util;

import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.UUID;
import java.util.logging.Logger;
import java.util.regex.Pattern;

/** Stable installation identity used when the owner did not configure a network server id. */
public final class StableServerIdentity {

    private static final Pattern INVALID = Pattern.compile("[^A-Za-z0-9_.-]");
    private static final int MAX_ID_LENGTH = 45;
    private static final String FILE_NAME = "server-id.txt";

    private StableServerIdentity() {
    }

    /**
     * Returns the explicit id when present; otherwise creates data/server-id.txt once.
     * A port is not an identity: two hosts routinely use the same one.
     */
    public static String resolve(JavaPlugin plugin, String explicit) {
        String configured = sanitize(explicit);
        if (!configured.isEmpty()) return configured;
        return resolveFile(new File(new File(plugin.getDataFolder(), "data"), FILE_NAME),
                plugin.getLogger(), "data/" + FILE_NAME);
    }

    /**
     * Igual que {@link #resolve(JavaPlugin, String)}, pero con la carpeta de datos dada en vez
     * de {@code <carpeta del plugin>/data}: el archivo es {@code <dataDir>/server-id.txt}. Es
     * la que usa un almacenamiento que no vive en la carpeta del plugin que lo crea (el de
     * Kaku, que puede seguir leyendo {@code plugins/Chatalyst/data}).
     *
     * <p>Hilos: cualquiera. La lectura y la creacion van bajo {@link YamlFiles#lock}, que es por
     * ruta absoluta normalizada y de todo el proceso: dos plugins (o esta sobrecarga y la
     * antigua) que pidan la misma carpeta a la vez obtienen el mismo id, nunca dos distintos.
     *
     * @param dataDir carpeta de datos; se crea si no existe
     * @param log     donde avisar de que se genero un id nuevo
     * @throws IllegalStateException si no hay id configurado y el archivo no se puede guardar
     */
    public static String resolve(Path dataDir, String explicit, Logger log) {
        Objects.requireNonNull(dataDir, "dataDir");
        Objects.requireNonNull(log, "log");
        String configured = sanitize(explicit);
        if (!configured.isEmpty()) return configured;
        File file = dataDir.resolve(FILE_NAME).toFile();
        return resolveFile(file, log, file.getAbsolutePath());
    }

    private static String resolveFile(File file, Logger log, String shownAs) {
        synchronized (YamlFiles.lock(file)) {
            try {
                if (file.isFile()) {
                    String existing = sanitize(Files.readString(
                            file.toPath(), StandardCharsets.UTF_8));
                    if (!existing.isEmpty()) return existing;
                }
                String generated = "server-" + UUID.randomUUID();
                YamlFiles.writeAtomic(file, generated + System.lineSeparator());
                log.warning("No stable server id was configured; generated '"
                        + generated + "' in " + shownAs + ". Copy this file when moving "
                        + "this backend so isolated SQL/Redis state keeps its identity.");
                return generated;
            } catch (IOException ex) {
                throw new IllegalStateException("Could not persist a unique server identity at "
                        + file.getAbsolutePath(), ex);
            }
        }
    }

    public static String sanitize(String value) {
        String clean = value == null ? "" : INVALID.matcher(value.trim()).replaceAll("-");
        return clean.length() <= MAX_ID_LENGTH ? clean : clean.substring(0, MAX_ID_LENGTH);
    }
}
