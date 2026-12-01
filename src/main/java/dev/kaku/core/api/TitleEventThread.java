package dev.kaku.core.api;

import org.bukkit.Bukkit;

/**
 * Keeps public title event construction safe in unit tests and during early shutdown.
 *
 * <p>Same job as {@code ApiEventThread} in Chatalyst, under its own name: the title API lives in
 * Kaku's jar and a package-private class cannot be shared across two plugin jars.
 */
final class TitleEventThread {

    private TitleEventThread() {
    }

    static boolean asynchronous() {
        try {
            return !Bukkit.isPrimaryThread();
        } catch (Throwable unavailable) {
            return true;
        }
    }
}
