package dev.kaku.core.config;

import java.util.Locale;

/**
 * Los valores validos de {@code Proxy.Mode}. Viven aqui y no en el proxy porque los necesita
 * tambien la revision de config del arranque, que corre antes de que exista el ProxyManager y
 * no puede conocerlo (config/ esta en el core). ProxyManager delega en esta clase.
 */
public final class ProxyModes {

    private ProxyModes() {
    }

    /** True para native, legacy, both o redis, sin distinguir mayusculas ni espacios. */
    public static boolean isSupported(String configuredMode) {
        if (configuredMode == null) return false;
        return switch (configuredMode.trim().toLowerCase(Locale.ROOT)) {
            case "native", "legacy", "both", "redis" -> true;
            default -> false;
        };
    }
}
