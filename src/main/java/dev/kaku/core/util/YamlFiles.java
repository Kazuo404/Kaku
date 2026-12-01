package dev.kaku.core.util;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.concurrent.ConcurrentHashMap;

/** Strict, atomic YAML file I/O shared by configuration editors and persistent stores. */
public final class YamlFiles {

    private static final ConcurrentHashMap<Path, Object> LOCKS = new ConcurrentHashMap<>();

    private YamlFiles() {
    }

    /**
     * Returns the process-wide lock for one file. Callers doing a read-modify-write must hold
     * this lock for the complete transaction, not only for the final write.
     */
    public static Object lock(File file) {
        Path path = file.toPath().toAbsolutePath().normalize();
        return LOCKS.computeIfAbsent(path, ignored -> new Object());
    }

    /** Loads YAML strictly. Unlike loadConfiguration, syntax errors are never converted to empty. */
    public static YamlConfiguration load(File file)
            throws IOException, InvalidConfigurationException {
        YamlConfiguration yaml = new YamlConfiguration();
        if (file.exists()) yaml.load(file);
        return yaml;
    }

    /** Writes through a sibling temporary file and atomically replaces the destination. */
    public static void saveAtomic(YamlConfiguration yaml, File file) throws IOException {
        writeAtomic(file, yaml.saveToString());
    }

    /** Atomic UTF-8 write used by text-preserving migrations too. */
    public static void writeAtomic(File file, String contents) throws IOException {
        synchronized (lock(file)) {
            Path target = file.toPath().toAbsolutePath().normalize();
            Path parent = target.getParent();
            if (parent != null) Files.createDirectories(parent);
            Path tmp = Files.createTempFile(parent, file.getName() + ".", ".tmp");
            try {
                // El temporal se fuerza a disco ANTES del rename: sin esto, tras un corte de
                // luz el nombre puede apuntar ya a un archivo cuyo contenido nunca llego al
                // disco (ceros o vacio) y la version anterior ya no existe.
                ByteBuffer bytes = ByteBuffer.wrap(contents.getBytes(StandardCharsets.UTF_8));
                try (FileChannel channel = FileChannel.open(tmp,
                        StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING)) {
                    while (bytes.hasRemaining()) channel.write(bytes);
                    forcer.force(channel, tmp);
                }
                try {
                    Files.move(tmp, target, StandardCopyOption.ATOMIC_MOVE,
                            StandardCopyOption.REPLACE_EXISTING);
                } catch (AtomicMoveNotSupportedException ex) {
                    Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
                }
                syncDirectory(parent);
            } finally {
                Files.deleteIfExists(tmp);
            }
        }
    }

    /**
     * Fsync del directorio para que el rename tambien sobreviva a un corte. Mejor esfuerzo: en
     * Windows abrir un directorio lanza AccessDeniedException y NTFS ya registra el rename.
     */
    private static void syncDirectory(Path dir) {
        if (dir == null) return;
        try (FileChannel channel = FileChannel.open(dir, StandardOpenOption.READ)) {
            channel.force(true);
        } catch (IOException | UnsupportedOperationException ignored) {
            // sin fsync de directorio en esta plataforma; el contenido ya esta en disco
        }
    }

    /** Costura de test: lo que fuerza el temporal a disco antes de renombrarlo. */
    @FunctionalInterface
    interface Forcer {
        void force(FileChannel channel, Path tmp) throws IOException;
    }

    static final Forcer DEFAULT_FORCER = (channel, tmp) -> channel.force(true);

    static volatile Forcer forcer = DEFAULT_FORCER;
}
