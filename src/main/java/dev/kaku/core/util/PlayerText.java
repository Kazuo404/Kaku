package dev.kaku.core.util;

import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

/**
 * Convierte el texto que escribe un jugador en un Component seguro:
 * texto plano por defecto, o colores/decoraciones (MiniMessage restringido) si tiene
 * el permiso {@code chatalyst.chat.color}. Nunca permite click/hover/insertion.
 */
public final class PlayerText {

    public static final String COLOR_PERMISSION = "chatalyst.chat.color";

    /** Permiso del constructor de degradados de /chatcolor (gui.ChatGradientBuilderMenu). */
    public static final String GRADIENT_BUILDER_PERMISSION = "chatalyst.gradient.custom";

    /**
     * Marca de "esto lo tecleo un jugador": una insercion VACIA. No se ve, no hace nada al
     * pulsar con shift, y viaja con el componente hasta el paquete, donde
     * {@code anonymous.AnonymousNameGuard} la mira para no reescribir lo que escribio un jugador.
     */
    public static final String AUTHORED_INSERTION = "";

    private PlayerText() {
    }

    /** Hex escrito a mano: el mismo permiso que los colores extra de /chatcolor. */
    public static boolean canUseHex(org.bukkit.permissions.Permissible who) {
        return who.hasPermission("chatalyst.color.*");
    }

    /** Degradados escritos a mano: el mismo permiso que los de /chatcolor. */
    public static boolean canUseGradients(org.bukkit.permissions.Permissible who) {
        return who.hasPermission("chatalyst.gradient.*")
                || who.hasPermission(GRADIENT_BUILDER_PERMISSION);
    }

    public static Component styled(Player sender, String raw) {
        if (raw == null) return Component.empty();
        if (sender.hasPermission(COLOR_PERMISSION)) {
            // MM.safe ya neutraliza el caracter de seccion y limita los tags a color/decoracion.
            return authored(MM.safe(raw, canUseHex(sender), canUseGradients(sender)));
        }
        // Sin permiso: texto tal cual, pero sin el caracter de seccion (evita colores inyectados).
        return authored(Component.text(raw.replace('§', ' ')));
    }

    /**
     * Marca el texto que escribio un jugador con {@link #AUTHORED_INSERTION}. Si el componente
     * ya trae una insercion propia se deja sin marcar: pisar algo que alguien configuro es peor.
     */
    public static Component authored(Component text) {
        if (text == null || text.insertion() != null) return text;
        return text.insertion(AUTHORED_INSERTION);
    }
}
