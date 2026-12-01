package dev.kaku.core.util;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.advancement.Advancement;
import org.bukkit.advancement.AdvancementProgress;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Fallback nativo para servidores sin PacketEvents. Reutiliza un conjunto acotado de
 * advancements ocultos y nunca elimina entradas del registro global durante el juego.
 */
final class BukkitToastBridge {

    private static final int MAX_CACHED_PRESENTATIONS = 2_048;
    private static final long CLEANUP_DELAY_TICKS = 5L;
    private static final Set<NamespacedKey> CACHED_PRESENTATIONS =
            ConcurrentHashMap.newKeySet();
    private static final AtomicBoolean LOAD_FAILURE_LOGGED = new AtomicBoolean();
    private static final AtomicBoolean CACHE_LIMIT_LOGGED = new AtomicBoolean();
    // Un barrido por namespace y sesion: Kaku lo comparten varios plugins (chatalyst, kanban,
    // ichiba...) y cada uno deja sus toasts bajo su propio namespace.
    private static final Set<String> LEFTOVERS_SWEPT = ConcurrentHashMap.newKeySet();
    /** Subcarpeta propia de estos advancements dentro de data/&lt;ns&gt;/advancement(s)/. */
    private static final String CACHED_FOLDER = "toast/cached";

    private BukkitToastBridge() {
    }

    static void show(JavaPlugin plugin, List<Player> targets,
                     String title, String description, Material icon,
                     String frame, boolean styled) {
        showCached(plugin, targets, title, description, icon, frame, styled);
    }

    /**
     * Cada presentacion se registra una sola vez, permanece oculta y se deja incompleta
     * despues de mostrarse. Asi una previsualizacion puede repetirse sin guardar progreso.
     */
    private static void showCached(JavaPlugin plugin, List<Player> targets,
                                   String title, String description, Material icon,
                                   String frame, boolean styled) {
        String modernJson = ToastUtil.json(
                title, description, icon, frame, styled, true);
        NamespacedKey key = new NamespacedKey(plugin,
                CACHED_FOLDER + "/" + ToastUtil.cachedIdentity(modernJson));
        FoliaTasks.global(plugin, () -> {
            Advancement advancement = resolveCached(
                    plugin, key, title, description, icon, frame, styled);
            if (advancement == null) return;
            for (Player player : targets) {
                showCachedTo(plugin, player, advancement);
            }
        });
    }

    private static Advancement resolveCached(JavaPlugin plugin, NamespacedKey key,
                                              String title, String description,
                                              Material icon, String frame,
                                              boolean styled) {
        Advancement advancement = Bukkit.getAdvancement(key);
        if (advancement == null && !CACHED_PRESENTATIONS.contains(key)
                && CACHED_PRESENTATIONS.size() >= MAX_CACHED_PRESENTATIONS) {
            logCacheLimit(plugin);
            return null;
        }
        if (advancement == null) {
            advancement = load(key, title, description, icon, frame, styled, true);
            if (advancement == null) {
                advancement = load(key, title, description, icon, frame, styled, false);
            }
            // Ya esta en memoria; su copia en disco no se queda (ver forgetOnDisk).
            if (advancement != null) forgetOnDisk(plugin, key);
        }
        if (advancement == null) {
            logLoadFailure(plugin);
            return null;
        }
        CACHED_PRESENTATIONS.add(key);
        return advancement;
    }

    private static void showCachedTo(JavaPlugin plugin, Player player,
                                     Advancement advancement) {
        FoliaTasks.entity(plugin, player, current -> {
            try {
                revoke(current, advancement);
                award(current, advancement);
                current.getScheduler().runDelayed(plugin,
                        task -> revoke(current, advancement), null,
                        CLEANUP_DELAY_TICKS);
            } catch (Throwable ignored) {
                // El chat y el sonido configurados siguen siendo el fallback visible.
            }
        });
    }

    private static void award(Player player, Advancement advancement) {
        AdvancementProgress progress = player.getAdvancementProgress(advancement);
        for (String criterion : List.copyOf(progress.getRemainingCriteria())) {
            progress.awardCriteria(criterion);
        }
    }

    private static void revoke(Player player, Advancement advancement) {
        AdvancementProgress progress = player.getAdvancementProgress(advancement);
        for (String criterion : List.copyOf(progress.getAwardedCriteria())) {
            progress.revokeCriteria(criterion);
        }
    }

    @SuppressWarnings("deprecation")
    private static Advancement load(NamespacedKey key, String title, String description,
                                    Material icon, String frame, boolean styled,
                                    boolean modernIcon) {
        String json = ToastUtil.json(title, description, icon, frame, styled, modernIcon);
        try {
            Object unsafe = Bukkit.getUnsafe();
            // Paper nuevo deja cargarlo sin escribirlo en el datapack (persist = false).
            Method transient_ = transientLoader(unsafe.getClass());
            Object result = transient_ != null
                    ? transient_.invoke(unsafe, key, json, false)
                    : unsafe.getClass().getMethod("loadAdvancement", NamespacedKey.class,
                            String.class).invoke(unsafe, key, json);
            return result instanceof Advancement advancement ? advancement : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static Method transientLoader(Class<?> unsafe) {
        try {
            return unsafe.getMethod("loadAdvancement",
                    Class.forName("net.kyori.adventure.key.Key"), String.class, boolean.class);
        } catch (ReflectiveOperationException | LinkageError absent) {
            return null;
        }
    }

    /**
     * {@code loadAdvancement(key, json)} ademas de cargarlo lo escribe en
     * world/datapacks/bukkit/data/&lt;ns&gt;/advancement(s)/&lt;key&gt;.json, y la clave es un
     * hash del texto: un archivo por toast distinto, que nadie borraba y que se cargaba en cada
     * arranque. Se borra el archivo y nada mas: el advancement sigue en memoria para esta
     * sesion. No se usa {@code removeAdvancement}: en unas versiones solo borra el archivo, pero
     * nada garantiza que en otras no lo quite tambien del registro con jugadores mirandolo.
     */
    private static void forgetOnDisk(JavaPlugin plugin, NamespacedKey key) {
        try {
            Path world = mainWorldFolder(plugin);
            if (world == null) return;
            if (claimSweep(key.getNamespace())) {
                int swept = sweepLeftovers(world, key.getNamespace());
                if (swept > 0) {
                    plugin.getLogger().info("Removed " + swept + " leftover toast advancement file(s)"
                            + " from the world's 'bukkit' datapack.");
                }
            }
            for (Path file : persistedFiles(world, key)) Files.deleteIfExists(file);
        } catch (Throwable ignored) {
            // Un archivo que no se pudo borrar no impide el toast.
        }
    }

    /** true la primera vez en la sesion que se pide barrer {@code namespace} (y lo apunta). */
    static boolean claimSweep(String namespace) {
        return LEFTOVERS_SWEPT.add(namespace);
    }

    private static Path mainWorldFolder(JavaPlugin plugin) {
        var worlds = plugin.getServer().getWorlds();
        return worlds.isEmpty() ? null : worlds.getFirst().getWorldFolder().toPath();
    }

    /** Donde lo deja Craft: "advancements" hasta 1.20, "advancement" desde 1.21. */
    static List<Path> persistedFiles(Path worldFolder, NamespacedKey key) {
        Path data = worldFolder.resolve("datapacks").resolve("bukkit").resolve("data")
                .resolve(key.getNamespace());
        return List.of(data.resolve("advancement").resolve(key.getKey() + ".json"),
                data.resolve("advancements").resolve(key.getKey() + ".json"));
    }

    /**
     * Borra los restos de versiones anteriores, solo en la subcarpeta propia
     * ({@value #CACHED_FOLDER}) y solo .json. @return cuantos archivos se borraron
     */
    static int sweepLeftovers(Path worldFolder, String namespace) {
        Path data = worldFolder.resolve("datapacks").resolve("bukkit").resolve("data")
                .resolve(namespace);
        int removed = 0;
        for (String kind : List.of("advancement", "advancements")) {
            Path folder = data.resolve(kind).resolve(CACHED_FOLDER);
            if (!Files.isDirectory(folder)) continue;
            try (Stream<Path> files = Files.list(folder)) {
                for (Path file : files.toList()) {
                    if (!Files.isRegularFile(file) || !file.getFileName().toString().endsWith(".json")) {
                        continue;
                    }
                    try {
                        if (Files.deleteIfExists(file)) removed++;
                    } catch (IOException ignored) {
                        // otro archivo bloqueado no detiene el resto
                    }
                }
            } catch (IOException ignored) {
                // carpeta ilegible: se intenta en el proximo arranque
            }
        }
        return removed;
    }

    private static void logLoadFailure(JavaPlugin plugin) {
        if (LOAD_FAILURE_LOGGED.compareAndSet(false, true)) {
            plugin.getLogger().warning("Minecraft rejected a dynamic toast advancement; "
                    + "chat and sound notifications remain available.");
        }
    }

    private static void logCacheLimit(JavaPlugin plugin) {
        if (CACHE_LIMIT_LOGGED.compareAndSet(false, true)) {
            plugin.getLogger().warning("Dynamic toast fallback reached its safe limit of "
                    + MAX_CACHED_PRESENTATIONS + "; install/enable PacketEvents for unlimited "
                    + "fully dynamic achievement notifications.");
        }
    }
}
