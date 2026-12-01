package dev.kaku.core.config;

import dev.kaku.core.Kaku;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;

/**
 * Inventario de las features del plugin y su estado (ON/OFF) leido de la config real. Lo usa el
 * banner de arranque (para que un comprador VEA en consola que hay apagado, sin adivinar) y el
 * comando {@code /chatalyst features} (para consultarlo en caliente). Cada feature apunta a su
 * clave de config y al archivo donde vive, asi el aviso dice exactamente que activar y donde.
 */
public final class FeatureReport {

    private FeatureReport() {
    }

    /** Una feature: etiqueta legible, clave de config, archivo donde vive y su default. */
    public record Feature(String label, String configPath, String file, boolean def) {
    }

    /** Estado resuelto de una feature contra la config actual. */
    public record Result(Feature feature, boolean on) {
        public String label() {
            return feature.label();
        }
    }

    // Solo las secciones que se mergean a getConfig() (ver ConfigFiles.LAYOUT) + rules/swear,
    // que se cargan aparte y se resuelven por su manager. Orden = agrupado por archivo.
    /** Package-visible so a test can check every advertised toggle really exists. */
    static final List<Feature> FEATURES = List.of(
            // chat.yml
            new Feature("Chat formatting", "Chat.Enabled", "chat.yml", true),
            new Feature("Channels", "Channels.Enabled", "chat.yml", true),
            new Feature("Mentions", "Mentions.Enabled", "chat.yml", true),
            new Feature("Grammar assist", "Grammar.Enabled", "chat.yml", false),
            new Feature("Tab-complete filter", "Tab_Complete.Enabled", "chat.yml", true),
            new Feature("Message replacements", "Message_Replacements.Enabled", "chat.yml", false),
            new Feature("Server brand (F3)", "Server_Brand.Enabled", "chat.yml", false),
            // moderation.yml
            new Feature("Anti-spam", "Anti_Spam.Enabled", "moderation.yml", true),
            new Feature("Anti-bot", "Anti_Bot.Enabled", "moderation.yml", false),
            new Feature("Chat security", "Chat_Security.Enabled", "moderation.yml", true),
            new Feature("Command blocker", "Command_Blocker.Enabled", "moderation.yml", false),
            new Feature("Chat log", "Log.Enabled", "moderation.yml", true),
            // La suite del staff, los puntos de aviso, la deteccion del staff (Item watch,
            // Anti-exploit, Staff item audit...), Staff security y los reportes son de Mamori: su
            // estado lo da /mamori status.
            // El mercado (/ah, /trade), el ranking de dinero, las cajas de regalo y los
            // alquileres son de Ichiba, que tiene su propia configuracion en plugins/Ichiba/.
            // players.yml
            new Feature("AFK", "Afk.Enabled", "players.yml", false),
            new Feature("Private messages", "Private_Messages.Enabled", "players.yml", true),
            new Feature("Mail", "Mail.Enabled", "players.yml", false),
            new Feature("Item rename", "Item_Name.Enabled", "players.yml", false),
            new Feature("Newcomer welcome", "Newcomer.Enabled", "players.yml", false),
            new Feature("Anonymous mode", "Anonymous.Enabled", "players.yml", false),
            new Feature("Marriage", "Marriage.Enabled", "players.yml", false),
            new Feature("Player profile", "Profile.Enabled", "players.yml", false),
            // Fancy_Signs (carteles de madera con colores) es de Kanban: Kaku.featureReady("fancy-signs").
            // bot.yml
            new Feature("Announcer", "Announcer.Enabled", "bot.yml", false),
            new Feature("Auto responses", "Auto_Responses.Enabled", "bot.yml", false),
            // network.yml
            new Feature("Proxy / network", "Proxy.Enabled", "network.yml", false),
            new Feature("Staff mentions", "Staff_Mentions.Enabled", "network.yml", false),
            // nametag.yml (nametags y tab) es de Kanban: su estado lo da /kanban.

            // integrations.yml
            // Discord (el bot y la vinculacion obligatoria) es de Hashi: su estado lo da /hashi status.
            // La tienda de objetos y Tebex (rangos de pago, /ranks) son de Ichiba, que tiene sus
            // propios store.yml y tebex.yml. Los sorteos son de Matsuri (giveaway.yml). Los
            // carteles flotantes (holograms.yml) son de Kanban: su estado lo da
            // Kaku.featureReady("holograms") y /kanban.
            new Feature("Proximity voice", "Voice.Enabled", "integrations.yml", false),
            new Feature("Scripting", "Scripting.Enabled", "integrations.yml", false));

    /**
     * Nombres con los que el motor de reglas y el filtro de palabrotas se declaran en
     * {@code Kaku.features()}: se cargan aparte (rules.yml, swear.yml) y solo ellos saben si
     * estan encendidos. Sin declarar (sin core, o la pieza no arranco) cuentan como apagados.
     */
    public static final String RULES_FEATURE = "chat-rules";
    public static final String SWEAR_FEATURE = "swear-filter";

    /** Estado de todas las features (config + rules/swear por su pieza), en orden. */
    public static List<Result> evaluate(JavaPlugin plugin) {
        return evaluate(plugin.getConfig(), Kaku.featureReady(RULES_FEATURE),
                Kaku.featureReady(SWEAR_FEATURE));
    }

    /** Lo mismo sin servidor: la config ya cargada y el estado de reglas y filtro. */
    static List<Result> evaluate(ConfigurationSection config, boolean rulesOn, boolean swearOn) {
        List<Result> out = new ArrayList<>(FEATURES.size() + 2);
        for (Feature f : FEATURES) {
            out.add(new Result(f, config.getBoolean(f.configPath(), f.def())));
        }
        out.add(new Result(new Feature("Chat rules", "Enabled", "rules.yml", true), rulesOn));
        out.add(new Result(new Feature("Swear filter", "Enabled", "swear.yml", true), swearOn));
        return out;
    }

    /** Solo las apagadas, para el aviso "esto esta off y asi lo enciendes". */
    public static List<Result> disabled(List<Result> all) {
        List<Result> off = new ArrayList<>();
        for (Result r : all) {
            if (!r.on()) off.add(r);
        }
        return off;
    }
}
