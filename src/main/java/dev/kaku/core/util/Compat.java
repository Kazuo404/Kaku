package dev.kaku.core.util;

import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.Material;

import java.lang.reflect.Method;

/**
 * Lo que cambio de nombre entre las versiones soportadas (1.21.1 a 26.3).
 *
 * <p>Chatalyst se compila contra la API mas antigua y corre en todas. Un nombre que ya no existe
 * no falla al arrancar: falla con {@code NoSuchFieldError} o {@code NoSuchMethodError} la primera
 * vez que alguien abre esa pantalla, asi que se resuelve aqui, en tiempo de ejecucion, y el resto
 * del plugin no tiene que saberlo.
 */
public final class Compat {

    /** {@code CHAIN} paso a llamarse {@code IRON_CHAIN} al llegar las cadenas de cobre. */
    public static final Material CHAIN = firstMaterial("IRON_CHAIN", "CHAIN");

    /** {@code ClickEvent#value()} existe hasta Adventure 4; en la 5 hay que pasar por el payload. */
    private static final Method CLICK_VALUE = method(ClickEvent.class, "value");
    private static final Method CLICK_PAYLOAD = method(ClickEvent.class, "payload");

    private Compat() {
    }

    static Material firstMaterial(String... names) {
        for (String name : names) {
            Material material = Material.getMaterial(name);
            if (material != null) return material;
        }
        return Material.BARRIER;
    }

    /** El texto de un click (comando, URL, portapapeles...), o "" si no lleva texto. */
    public static String clickValue(ClickEvent click) {
        if (click == null) return "";
        try {
            if (CLICK_VALUE != null) return String.valueOf(CLICK_VALUE.invoke(click));
            return CLICK_PAYLOAD == null ? "" : payloadText(CLICK_PAYLOAD.invoke(click));
        } catch (ReflectiveOperationException unreadable) {
            return "";
        }
    }

    /** Solo el payload de texto tiene {@code value()}; los de dialogo o enteros no llevan nombres. */
    static String payloadText(Object payload) {
        Method value = payload == null ? null : method(payload.getClass(), "value");
        if (value == null || value.getReturnType() != String.class) return "";
        try {
            value.setAccessible(true);
            return (String) value.invoke(payload);
        } catch (ReflectiveOperationException | RuntimeException unreadable) {
            return "";
        }
    }

    private static Method method(Class<?> type, String name) {
        try {
            return type.getMethod(name);
        } catch (NoSuchMethodException absent) {
            return null;
        }
    }
}
