package dev.kaku.core.addon;

import dev.kaku.core.module.ModuleRegistry;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Los addons que vienen en el jar y cuales estan encendidos. */
public final class AddonRegistry {

    public record Entry(String id, String name) {
    }

    private final Map<String, Entry> enabled = new ConcurrentHashMap<>();

    /**
     * Enciende los addons de {@code found} que {@code allowed} deje pasar, por orden de id para
     * que el arranque sea igual en cada encendido.
     *
     * <p>Un addon que falla al arrancar se registra y NO impide arrancar a los demas ni al
     * plugin: quien compro el chat no puede quedarse sin chat porque fallo la casa de subastas.
     *
     * @param allowed por id; es el sitio donde decide la licencia o la configuracion
     * @return los que quedaron encendidos, en el orden en que arrancaron
     */
    public List<Entry> enableAll(Iterable<Addon> found, Predicate<String> allowed,
                                 ModuleRegistry modules, Logger logger) {
        List<Addon> ordered = new ArrayList<>();
        for (Addon addon : found) ordered.add(addon);
        ordered.sort(Comparator.comparing(addon -> normalize(addon.id())));

        List<Entry> started = new ArrayList<>();
        for (Addon addon : ordered) {
            String id = normalize(addon.id());
            if (id.isEmpty() || enabled.containsKey(id)) {
                logger.warning("Addon skipped: its id '" + addon.id() + "' is empty or repeated.");
                continue;
            }
            if (!allowed.test(id)) {
                logger.info("Addon '" + addon.name() + "' is in this build but not enabled.");
                continue;
            }
            try {
                addon.enable(modules);
            } catch (Throwable failure) {
                logger.log(Level.SEVERE, "Addon '" + addon.name() + "' failed to start."
                        + " The rest of the plugin keeps running.", failure);
                continue;
            }
            Entry entry = new Entry(id, addon.name());
            enabled.put(id, entry);
            started.add(entry);
        }
        return List.copyOf(started);
    }

    /**
     * Apunta una pieza que se enciende por su cuenta: un plugin propio (Ichiba, Mamori) que no
     * viaja dentro de otro jar. Asi {@code /kaku} y {@link #has} la ven igual que a un addon.
     */
    public void register(String id, String name) {
        String key = normalize(id);
        if (!key.isEmpty()) enabled.put(key, new Entry(key, name));
    }

    public void unregister(String id) {
        enabled.remove(normalize(id));
    }

    /** Olvida lo encendido. Los modulos los apaga el anfitrion con su registro. */
    public void clear() {
        enabled.clear();
    }

    public boolean has(String id) {
        return enabled.containsKey(normalize(id));
    }

    public List<Entry> installed() {
        return enabled.values().stream().sorted(Comparator.comparing(Entry::id)).toList();
    }

    private static String normalize(String id) {
        return id == null ? "" : id.trim().toLowerCase(Locale.ROOT);
    }
}
