package dev.kaku.core.gui;

import com.destroystokyo.paper.profile.PlayerProfile;
import dev.kaku.core.Kaku;
import dev.kaku.core.util.FoliaTasks;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Map;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Skins de las cabezas de jugador en TODAS las GUIs del plugin. El patron viejo
 * ({@code setOwningPlayer(getOfflinePlayer(uuid))}) pierde la skin en servidores detras de
 * un proxy (backends en offline-mode: el perfil offline no lleva texturas). Dos fases:
 *
 * <ul>
 *   <li>{@link #apply}: lo mejor disponible sin bloquear ni salir de la region — la cache
 *       si ya se resolvio antes, y si no la cabeza del OfflinePlayer (best-effort), que SI
 *       puede salir a la red en segundo plano. Nunca para un UUID de Bedrock.</li>
 *   <li>{@link #completeLater}: para jugadores online obtiene el perfil en su entity
 *       scheduler; para jugadores offline que SI jugaron aqui lo completa en segundo plano.
 *       El resultado queda en un cache LRU acotado y
 *       refresca ese slot si el espectador sigue con el menu abierto. A quien nunca entro
 *       no se le consulta (decision vieja del correo: no preguntar a Mojang por extraños).</li>
 * </ul>
 *
 * <p>Vive en el core y no conoce el modo anonimo: el disfraz lo pide por el contrato
 * {@link HeadDisguise}, y el plugin para programar tareas es el que lleva dentro este jar,
 * solo mientras el core esta en marcha.
 */
public final class PlayerHeads {

    private static final int MAX_COMPLETED = 2_048;
    private static final int MAX_REQUESTED = 4_096;
    // LRU acotados: balance top, correo y paneles de staff pueden recorrer jugadores
    // historicos. Cachearlos "de por vida" retenia perfiles/texturas sin limite.
    private static final Map<UUID, PlayerProfile> COMPLETED = Collections.synchronizedMap(
            new LinkedHashMap<>(128, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<UUID, PlayerProfile> eldest) {
                    return size() > MAX_COMPLETED;
                }
            });
    // UUIDs ya consultados (en curso o fallidos): LRU mayor que el cache positivo para no
    // golpear Mojang en cada apertura, pero tambien con limite duro.
    private static final Map<UUID, Boolean> REQUESTED = Collections.synchronizedMap(
            new LinkedHashMap<>(128, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<UUID, Boolean> eldest) {
                    return size() > MAX_REQUESTED;
                }
            });

    private PlayerHeads() {
    }

    /**
     * Olvida la skin cacheada de un jugador. Necesario cuando su skin cambia EN VIVO
     * (/anonymous pone o quita el disfraz): sin esto, las cabezas de las GUIs seguirian
     * mostrando la skin vieja — o peor, la real de alguien anonimo.
     */
    public static void invalidate(UUID id) {
        if (id == null) return;
        COMPLETED.remove(id);
        REQUESTED.remove(id);
        LOOKUPS.remove(id);
    }

    /** Aplica la mejor skin disponible ahora mismo (sin red). */
    public static void apply(SkullMeta meta, UUID id) {
        if (id == null) return;
        // Modo anonimo primero: setOwningPlayer haria que el CLIENTE resolviera la skin
        // real del jugador, delatando el disfraz en cada GUI con cabezas.
        PlayerProfile disguised = disguise(id);
        if (disguised != null) {
            meta.setPlayerProfile(disguised);
            return;
        }
        PlayerProfile cached = COMPLETED.get(id);
        if (cached != null) {
            meta.setPlayerProfile(cached);
            return;
        }
        // Conectado: su perfil vivo ya esta en el servidor y no hace falta red. Va antes de las
        // guardas de Mojang (Bedrock, no premium, enfriamiento), que son para los desconectados:
        // si no, la segunda apertura del menu en 30 min, o un conectado v3/Floodgate, salia con
        // la cabeza generica. setOwningPlayer sobre el Player copia su GameProfile, lo mismo
        // que ya hacia getOfflinePlayer(id) con un conectado.
        Player online = Bukkit.getPlayer(id);
        if (online != null) {
            meta.setOwningPlayer(online);
            return;
        }
        // A Mojang NO se le pregunta por cuentas de Bedrock (ver isBedrock). setOwningPlayer
        // sobre un perfil sin texturas hace que el SERVIDOR salga a la red por ese UUID, y para
        // uno de Floodgate esa consulta esta condenada de antemano. Un menu de cabezas son
        // decenas de fallos de golpe, y Mojang responde HTTP 429 dejando limitado al servidor
        // entero un rato: despues fallan tambien las consultas legitimas de los jugadores de
        // Java, y todo el mundo ve cabezas grises. La skin de Bedrock la sirve Geyser, asi que
        // por no preguntar no se pierde nada.
        if (isBedrock(id)) return;
        // Solo cuentas premium (UUID version 4) existen en Mojang. Las de jugadores no premium
        // (UUID offline, version 3) fallan SIEMPRE, y un /baltop con decenas de ellas acababa en
        // HTTP 429: cientos de avisos "Couldn't look up profile properties" en consola.
        if (!mojangCanResolve(id)) return;
        // Y como mucho una consulta por jugador cada LOOKUP_COOLDOWN_MS: Paper no recuerda los
        // fallos, asi que abrir el menu varias veces seguidas repetia todas las consultas.
        if (!claimLookup(id, System.currentTimeMillis())) return;
        meta.setOwningPlayer(Bukkit.getOfflinePlayer(id));
    }

    static final long LOOKUP_COOLDOWN_MS = 30L * 60_000L;
    private static final Map<UUID, Long> LOOKUPS = Collections.synchronizedMap(
            new LinkedHashMap<>(128, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<UUID, Long> eldest) {
                    return size() > MAX_REQUESTED;
                }
            });

    /** Mojang solo conoce cuentas premium: UUID de version 4. */
    static boolean mojangCanResolve(UUID id) {
        return id != null && id.version() == 4;
    }

    /** true si toca consultar ahora a Mojang por {@code id} (y lo apunta). */
    static boolean claimLookup(UUID id, long now) {
        synchronized (LOOKUPS) {
            Long last = LOOKUPS.get(id);
            if (last != null && now - last < LOOKUP_COOLDOWN_MS) return false;
            LOOKUPS.put(id, now);
            return true;
        }
    }

    /**
     * Como {@link #apply}, pero SIN el respaldo que sale a la red.
     *
     * <p>{@code setOwningPlayer} sobre un perfil sin texturas hace que el servidor pregunte a
     * Mojang por ese UUID en segundo plano. En un menu normal eso es una consulta y ya. En uno
     * que redibuja las mismas cabezas muchas veces por segundo (la ruleta del sorteo) son
     * cientos en pocos segundos, y hay dos formas de que acaben mal:
     *
     * <ul>
     *   <li>Los jugadores de BEDROCK entran con UUID de Floodgate
     *       ({@code 00000000-0000-0000-0009-...}), que Mojang no conoce ni conocera: cada
     *       intento falla, y se reintenta en cada fotograma.</li>
     *   <li>Mojang responde {@code HTTP 429} y deja al servidor ENTERO limitado un rato, asi
     *       que despues fallan tambien las consultas legitimas de otros menus.</li>
     * </ul>
     *
     * <p>Aqui una cabeza generica es una perdida cosmetica minima; el rate limit no lo es. Lo
     * que si esta cacheado (o {@link #warm calentado} antes de empezar) se sigue usando.
     */
    public static void applyCached(SkullMeta meta, UUID id) {
        if (id == null) return;
        PlayerProfile disguised = disguise(id);
        if (disguised != null) {
            meta.setPlayerProfile(disguised);
            return;
        }
        PlayerProfile cached = COMPLETED.get(id);
        if (cached != null) meta.setPlayerProfile(cached);
        // Sin cache: cabeza generica. NUNCA setOwningPlayer por este camino.
    }

    /**
     * Cachea la textura VIVA de un jugador conectado sin tocar ningun slot de menu.
     *
     * <p>Para GUIs que redibujan las mismas cabezas muchas veces y en slots que CAMBIAN entre
     * fotogramas (la ruleta del sorteo): ahi {@link #completeLater} no sirve, porque refresca
     * un slot concreto y para cuando llegara la textura ese slot ya muestra a otra persona.
     * Preparando el cache antes de empezar, cada {@link #apply} posterior sale ya con la skin
     * real en vez de la generica del perfil offline.
     *
     * <p>Respeta el modo anonimo igual que el resto: de un disfrazado no se resuelve — ni se
     * cachea — jamas su perfil real.
     */
    public static void warm(Player online) {
        if (online == null) return;
        UUID id = online.getUniqueId();
        if (disguise(id) != null || COMPLETED.containsKey(id)) return;
        JavaPlugin plugin = host();
        if (plugin == null) return;
        // getPlayerProfile lee estado propiedad de la entidad: se pide en SU hilo de region.
        FoliaTasks.entity(plugin, online, target -> {
            try {
                PlayerProfile profile = target.getPlayerProfile();
                if (profile.hasTextures()) COMPLETED.put(id, profile);
            } catch (RuntimeException unavailable) {
                // Sin perfil: se queda la cabeza generica, que es lo que habia antes.
            }
        });
    }

    /**
     * Cuenta de Bedrock entrando por Floodgate/Geyser.
     *
     * <p>Floodgate fabrica su UUID con los 8 primeros bytes a cero
     * ({@code 00000000-0000-0000-0009-01f7f785559e}), porque no es una cuenta de Mojang y
     * nunca lo sera. Preguntar por ella a la API de sesiones falla SIEMPRE — y falla caro:
     * en un menu con muchas cabezas (una tabla de dinero, el correo, la ruleta del sorteo)
     * son decenas de consultas condenadas de golpe, y Mojang responde {@code HTTP 429}
     * dejando limitado al SERVIDOR ENTERO un rato, con lo que despues fallan tambien las
     * consultas legitimas de los jugadores de Java.
     *
     * <p>Su skin la sirve Geyser, no Mojang, asi que no se pierde nada por no preguntar.
     */
    static boolean isBedrock(UUID id) {
        return id != null && id.getMostSignificantBits() == 0L;
    }

    /** Perfil de incognito si el jugador esta en modo anonimo, o null. */
    private static PlayerProfile disguise(UUID id) {
        Kaku core = Kaku.get();
        return core == null ? null
                : core.services().get(HeadDisguise.class, HeadDisguise.NONE).disguisedProfile(id);
    }

    /**
     * El plugin que lleva dentro este jar, para programar tareas; null con el core parado (antes
     * de arrancar, tras apagarse y en tests), igual que antes lo era {@code ChatalystPlugin.get()}.
     */
    private static JavaPlugin host() {
        if (Kaku.get() == null) return null;
        try {
            return JavaPlugin.getProvidingPlugin(PlayerHeads.class);
        } catch (RuntimeException notInsidePlugin) {
            return null;
        }
    }

    /**
     * Completa la textura de un jugador OFFLINE en segundo plano y refresca el slot del menu
     * (nombre y lore intactos) si {@code viewer} sigue mirando ese inventario. Para un
     * conectado cachea su perfil vivo; no repite consultas.
     */
    public static void completeLater(Player viewer, Inventory inv, int slot, UUID id) {
        completeLater(viewer, inv, slot, id, () -> true);
    }

    /**
     * Como {@link #completeLater(Player, Inventory, int, UUID)}, para menus que se repintan EN
     * SITIO con otro orden (el /baltop tras recalcular): {@code stillShown} se evalua en el hilo
     * del espectador justo antes de pintar, y si ya no es true el slot muestra a otra persona y
     * la skin no se pone (se queda en cache para la proxima apertura).
     */
    public static void completeLater(Player viewer, Inventory inv, int slot, UUID id,
                                     BooleanSupplier stillShown) {
        if (id == null) return;
        BooleanSupplier shown = stillShown == null ? () -> true : stillShown;
        // Nunca se resuelve el perfil REAL de un jugador anonimo (ni se cachea).
        if (disguise(id) != null) return;
        // A Mojang NO se le pregunta por cuentas que no son suyas (ver isBedrock).
        if (isBedrock(id)) return;
        if (COMPLETED.containsKey(id)) return;
        synchronized (REQUESTED) {
            if (REQUESTED.putIfAbsent(id, Boolean.TRUE) != null) return;
        }
        JavaPlugin plugin = host();
        if (plugin == null) {
            REQUESTED.remove(id);
            return;
        }
        Player online = Bukkit.getPlayer(id);
        if (online != null) {
            // getPlayerProfile reads entity-owned state. Fetch it from that player's region,
            // then update the viewer from the viewer's region.
            FoliaTasks.entity(plugin, online, target -> {
                try {
                    PlayerProfile profile = target.getPlayerProfile();
                    if (!profile.hasTextures()) return;
                    COMPLETED.put(id, profile);
                    refresh(viewer, inv, slot, profile, plugin, shown);
                } catch (RuntimeException failure) {
                    REQUESTED.remove(id);
                }
            }, () -> REQUESTED.remove(id));
            return;
        }
        try {
            boolean asked = lookupOffline(id,
                    work -> plugin.getServer().getAsyncScheduler().runNow(plugin, task -> work.run()),
                    () -> Bukkit.getOfflinePlayer(id),
                    offline -> {
                        PlayerProfile profile = offline.getPlayerProfile();
                        if (!profile.complete(true) || !profile.hasTextures()) return;
                        COMPLETED.put(id, profile);
                        refresh(viewer, inv, slot, profile, plugin, shown);
                    });
            // Descartado sin tocar disco: no se deja marca, por si entra luego (la rama online
            // tambien mira REQUESTED).
            if (!asked) REQUESTED.remove(id);
        } catch (Throwable rejected) {
            // No dejar una marca REQUESTED eterna si el plugin se apaga entre el click y
            // el envio al scheduler; una instancia futura podra reintentarlo.
            REQUESTED.remove(id);
        }
    }

    /**
     * Consulta de un DESCONECTADO. Primero la guarda gratuita (solo premium, ver
     * {@link #mojangCanResolve}); despues, ya en {@code async}, {@code hasPlayedBefore}, que en
     * Craft lee y descomprime playerdata/&lt;uuid&gt;.dat: en el hilo del menu eran decenas de
     * lecturas de disco por cada /baltop, repetidas en cada apertura en servidores no premium.
     *
     * @return false si se descarta sin programar nada (el llamador quita la marca REQUESTED)
     */
    static boolean lookupOffline(UUID id, Consumer<Runnable> async, Supplier<OfflinePlayer> resolve,
                                 Consumer<OfflinePlayer> fetch) {
        if (!mojangCanResolve(id)) return false;
        async.accept(() -> {
            try {
                OfflinePlayer offline = resolve.get();
                // A quien nunca jugo aqui no se le pregunta (decision vieja del correo).
                if (offline == null || !offline.hasPlayedBefore()) {
                    REQUESTED.remove(id);
                    return;
                }
                fetch.accept(offline);
            } catch (Throwable ex) {
                // sin red o sin perfil: la cabeza generica se queda
            }
        });
        return true;
    }

    private static void refresh(Player viewer, Inventory inv, int slot, PlayerProfile profile,
                                JavaPlugin plugin, BooleanSupplier stillShown) {
        // El refresco corre en el hilo del espectador (Folia-safe) y solo si ese
        // inventario concreto sigue siendo el que tiene abierto, y el slot sigue siendo de
        // ese jugador (un repintado en sitio puede haber cambiado el orden).
        FoliaTasks.entity(plugin, viewer, p -> {
            if (p.getOpenInventory().getTopInventory() != inv) return;
            if (!stillShown.getAsBoolean()) return;
            ItemStack item = inv.getItem(slot);
            if (item == null || item.getType() != Material.PLAYER_HEAD) return;
            item.editMeta(SkullMeta.class, meta -> meta.setPlayerProfile(profile));
            inv.setItem(slot, item);
        });
    }
}
