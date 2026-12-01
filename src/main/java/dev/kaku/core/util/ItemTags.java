package dev.kaku.core.util;

import dev.kaku.core.hook.ItemsAdderHook;
import dev.kaku.core.hook.NexoHook;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.text.TranslationArgument;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Etiqueta clicable de un item ({@code [Nombre xN]}) con el tooltip completo al pasar el
 * raton. La usan el token {@code [item]} del chat y los anuncios del mercado. Un item que no
 * cabe en un tooltip (ver {@link #MAX_HOVER_BYTES}) se ensena aligerado o en texto.
 */
public final class ItemTags {

    private static volatile boolean customIds = true;

    private ItemTags() {
    }

    /**
     * Si la etiqueta añade el id del item custom (Nexo / ItemsAdder) como sufijo. Por defecto
     * si; quien lea la configuracion (Chatalyst: {@code Chat.Item_Custom_Ids}) lo ajusta.
     */
    public static void setCustomIds(boolean enabled) {
        customIds = enabled;
    }

    /** [Nombre xN] en aqua. */
    public static Component itemTag(ItemStack item) {
        return itemTag(item, NamedTextColor.AQUA);
    }

    /**
     * Como {@link #itemTag(ItemStack)} pero con un color de tag concreto (highlight del
     * mercado por rango del vendedor). El color tiñe todo el tag; un item con nombre custom
     * conserva su propio estilo dentro.
     */
    public static Component itemTag(ItemStack item, TextColor color) {
        // Nombre del item: el custom si lo tiene, si no el traducible del material.
        // (No usamos ItemStack.effectiveName(): solo existe desde Paper 1.21.4.)
        // El nombre custom lo pone quien tiene el item (yunque, creativo, otro plugin) y puede
        // traer eventos propios: un clickEvent dentro del nombre se volvia un boton vivo en el
        // chat de todos. Se conserva el aspecto y se quitan click, hover e insertion.
        Component itemName = item.hasItemMeta() && item.getItemMeta().hasDisplayName()
                ? withoutInteraction(item.getItemMeta().displayName())
                : Component.translatable(item.getType().translationKey());
        return Component.text()
                .content("[")
                .append(itemName)
                .append(item.getAmount() > 1
                        ? Component.text(" x" + item.getAmount())
                        : Component.empty())
                .append(customItemSuffix(item))
                .append(Component.text("]"))
                .color(color)
                .hoverEvent(safeHover(item, itemName))
                .build();
    }

    /**
     * Lo que pesa, sin comprimir, el item que cabe en un tooltip del chat. Un objeto normal con
     * encantamientos y lore ocupa unos pocos KB; lo que pasa de aqui lleva dentro otros objetos
     * (un shulker de libros firmados) y, enviado a todos los del chat, puede desconectar a quien
     * lo recibe.
     */
    static final int MAX_HOVER_BYTES = 32 * 1024;

    /** Lineas de lore que se ensenan, como mucho, en el tooltip de texto de un item demasiado grande. */
    static final int MAX_SUMMARY_LORE = 8;

    /** Que tooltip lleva la etiqueta. */
    enum Hover {
        /** El item tal cual. */
        FULL,
        /** Una copia sin contenido pesado (cofres, bundles, libros). */
        STRIPPED,
        /** Solo el nombre y unas lineas de lore, en texto. */
        TEXT
    }

    /**
     * Elige el tooltip por lo que pesa: el item entero si cabe; si no, la copia aligerada si esa
     * cabe; si tampoco, texto. Un peso desconocido ({@code < 0}: no se pudo medir) no cabe.
     *
     * @param fullBytes     lo que pesa el item, sin comprimir
     * @param strippedBytes lo que pesa la copia aligerada; solo se mide si hace falta
     */
    static Hover chooseHover(long fullBytes, java.util.function.LongSupplier strippedBytes) {
        if (fits(fullBytes)) return Hover.FULL;
        return fits(strippedBytes.getAsLong()) ? Hover.STRIPPED : Hover.TEXT;
    }

    private static boolean fits(long bytes) {
        return bytes >= 0 && bytes <= MAX_HOVER_BYTES;
    }

    private static net.kyori.adventure.text.event.HoverEventSource<?> safeHover(ItemStack item, Component name) {
        ItemStack[] stripped = new ItemStack[1];
        Hover hover = chooseHover(rawSize(item), () -> {
            stripped[0] = stripHeavyContent(item);
            return stripped[0] == null ? -1 : rawSize(stripped[0]);
        });
        return switch (hover) {
            case FULL -> item;
            case STRIPPED -> stripped[0];
            case TEXT -> net.kyori.adventure.text.event.HoverEvent.showText(
                    summary(name, item.hasItemMeta() ? item.getItemMeta().lore() : null));
        };
    }

    /**
     * El tooltip de texto de un item que no cabe: su nombre y, como mucho,
     * {@link #MAX_SUMMARY_LORE} lineas de lore sin eventos; si habia mas, una linea "...".
     */
    static Component summary(Component name, List<Component> lore) {
        var text = Component.text().append(withoutInteraction(name));
        if (lore != null) {
            int shown = Math.min(lore.size(), MAX_SUMMARY_LORE);
            for (int i = 0; i < shown; i++) {
                text.append(Component.newline()).append(withoutInteraction(lore.get(i)));
            }
            if (lore.size() > shown) {
                text.append(Component.newline()).append(Component.text("...", NamedTextColor.DARK_GRAY));
            }
        }
        return text.build();
    }

    /** Lo que pesa el item serializado, SIN comprimir (lo que viaja en el paquete); -1 si no se sabe. */
    private static long rawSize(ItemStack item) {
        try {
            return uncompressedLength(item.serializeAsBytes(), MAX_HOVER_BYTES + 1L);
        } catch (RuntimeException | LinkageError unknown) {
            // Aire, un item roto o un servidor que serializa distinto: mejor no arriesgar.
            return -1;
        }
    }

    /**
     * Cuantos bytes salen al descomprimir {@code gzip}, contando como mucho hasta {@code cap}
     * (pasado el tope ya no importa cuanto mas). Paper guarda el item comprimido, y un libro con
     * el mismo texto repetido comprime casi a nada: medir lo comprimido dejaba pasar megas.
     * Si no es gzip, cuenta lo que mide tal cual.
     */
    static long uncompressedLength(byte[] gzip, long cap) {
        if (gzip == null) return -1;
        boolean gzipped = gzip.length >= 2 && (gzip[0] & 0xFF) == 0x1F && (gzip[1] & 0xFF) == 0x8B;
        if (!gzipped) return Math.min(gzip.length, cap);
        try (var in = new java.util.zip.GZIPInputStream(new java.io.ByteArrayInputStream(gzip))) {
            byte[] buffer = new byte[8192];
            long total = 0;
            int read;
            while (total < cap && (read = in.read(buffer)) != -1) total += read;
            return Math.min(total, cap);
        } catch (java.io.IOException broken) {
            return -1;
        }
    }

    /**
     * Copia del item sin lo que pesa: el contenido de un cofre o shulker, de un bundle y las
     * paginas de un libro. Null si no se pudo copiar.
     */
    private static ItemStack stripHeavyContent(ItemStack item) {
        try {
            ItemStack copy = item.clone();
            var meta = copy.getItemMeta();
            if (meta == null) return copy;
            if (meta instanceof org.bukkit.inventory.meta.BlockStateMeta blockMeta && blockMeta.hasBlockState()
                    && blockMeta.getBlockState() instanceof org.bukkit.block.Container container) {
                // Un estado que no esta en el mundo: su inventario es la copia (snapshot).
                container.getSnapshotInventory().clear();
                blockMeta.setBlockState(container);
            }
            if (meta instanceof org.bukkit.inventory.meta.BundleMeta bundle) bundle.setItems(null);
            if (meta instanceof org.bukkit.inventory.meta.BookMeta book) book.setPages(List.<String>of());
            copy.setItemMeta(meta);
            return copy;
        } catch (RuntimeException unavailable) {
            return null;
        }
    }

    /**
     * El componente con su aspecto intacto pero sin click, hover ni insertion, recursivo: en
     * los hijos y tambien en los argumentos de un nombre traducible, que no son hijos y se
     * pintan igual ({@code translate "%s"} con un argumento clicable era un boton vivo).
     */
    public static Component withoutInteraction(Component component) {
        if (component == null) return Component.empty();
        Component clean = component.clickEvent(null).hoverEvent(null).insertion(null);
        if (clean instanceof TranslatableComponent translatable && !translatable.arguments().isEmpty()) {
            List<TranslationArgument> arguments = new ArrayList<>(translatable.arguments().size());
            for (TranslationArgument argument : translatable.arguments()) {
                arguments.add(argument.value() instanceof Component value
                        ? TranslationArgument.component(withoutInteraction(value))
                        : argument);
            }
            clean = translatable.arguments(arguments);
        }
        if (clean.children().isEmpty()) return clean;
        List<Component> children = new ArrayList<>(clean.children().size());
        for (Component child : clean.children()) children.add(withoutInteraction(child));
        return clean.children(children);
    }

    private static Component customItemSuffix(ItemStack held) {
        if (!customIds) return Component.empty();
        String id = NexoHook.itemId(held);
        String source = "nexo";
        if (id == null) {
            id = ItemsAdderHook.itemId(held);
            source = "itemsadder";
        }
        if (id == null || id.isBlank()) return Component.empty();
        return Component.text(" · " + source + ":" + id).color(NamedTextColor.DARK_AQUA);
    }
}
