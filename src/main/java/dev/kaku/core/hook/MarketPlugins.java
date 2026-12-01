package dev.kaku.core.hook;

import org.bukkit.Bukkit;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Catalogo de plugins de mercado de terceros (subastas, tiendas, trades) y su deteccion.
 * Sirve para dejar claro en el log con quien convive el servidor, para que el mercado
 * propio se aparte solo ({@code Market.Defer_To_Plugins}) y para activar los canales de
 * integracion (trade / auction).
 */
public final class MarketPlugins {

    private record Known(String name, Set<String> channels) {
    }

    private static final List<Known> KNOWN = List.of(
            auction("AuctionHouse"), auction("zAuctionHouse"), auction("zAuctionHouseV3"),
            auction("CrazyAuctions"),
            auction("PlayerAuctions"), auction("AuctionMaster"), trade("QuickShop"),
            trade("QuickShop-Hikari"), trade("ChestShop"), trade("ShopGUIPlus"),
            trade("EconomyShopGUI"), trade("DynamicShop"), trade("BossShopPro"));

    private MarketPlugins() {
    }

    private static Known auction(String name) {
        return new Known(name, Set.of("auction"));
    }

    private static Known trade(String name) {
        return new Known(name, Set.of("trade"));
    }

    /** Plugins de mercado conocidos e instalados ahora mismo (para logs y el auto-defer). */
    public static List<String> detected() {
        List<String> found = new ArrayList<>();
        for (Known known : KNOWN) {
            if (Bukkit.getPluginManager().getPlugin(known.name()) != null) {
                found.add(known.name());
            }
        }
        return List.copyOf(found);
    }

    /** Canales requeridos por las integraciones detectadas en este servidor. */
    public static Set<String> detectedChannels() {
        return detectedChannels(name -> Bukkit.getPluginManager().getPlugin(name) != null);
    }

    /** Variante pura para probar el catalogo sin iniciar Bukkit. */
    public static Set<String> detectedChannels(Predicate<String> installed) {
        LinkedHashSet<String> channels = new LinkedHashSet<>();
        for (Known known : KNOWN) {
            if (installed.test(known.name())) channels.addAll(known.channels());
        }
        return Set.copyOf(channels);
    }
}
