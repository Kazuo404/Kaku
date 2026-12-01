package dev.kaku.core.chat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * El orden de la cadena de chat, escrito en un solo sitio.
 *
 * <p>Antes cada funcion registraba su propio listener de {@code AsyncChatEvent} y el orden
 * dentro de una prioridad dependia de en que linea de {@code onEnable} caia su registro. Ahora
 * el orden es el de esta lista y da igual cuando se enganche cada etapa: mover una linea de
 * arranque ya no cambia quien ve el mensaje primero.
 *
 * <p>Cambiar el orden aqui cambia el comportamiento del chat. {@code ChatStagesTest} lo
 * congela a proposito.
 */
public final class ChatStages {

    private static final int STEP = 100;
    private static final List<ChatStage> REGISTERED = new ArrayList<>();

    // ---- GATE (LOWEST): quien corta el mensaje -------------------------------------------
    // Primero quien no puede escribir nada. Despues el saneado, para que TODO lo que venga
    // detras (prompts incluidos) reciba el texto sin invisibles ni codigos de color. Despues
    // los prompts: lo que un jugador teclea como respuesta a un menu (motivo de sancion,
    // precio, titulo) no es chat, asi que ni el mute ni las reglas deben juzgarlo. Y al final
    // los filtros del chat de verdad.
    //
    // Los prompts NO corren sobre un mensaje ya cancelado: asi no se saltan la puerta de
    // Discord ni el silencio de /anonymous, y dos prompts abiertos a la vez no se tragan el
    // mismo mensaje. Y un prompt cuyo texto acabe a la vista de todos (la descripcion de un
    // anuncio) tiene que pasarlo por PublicText antes de guardarlo.
    public static final ChatStage DISCORD_LINK_GATE = gate("discord-link-gate", false);
    public static final ChatStage ANONYMOUS = gate("anonymous", true);
    public static final ChatStage SANITIZER = gate("sanitizer", true);
    public static final ChatStage TEBEX_PRESENTATION_PROMPT = gate("tebex-presentation-prompt", true);
    public static final ChatStage FREQUENCY_PROMPT = gate("frequency-prompt", true);
    public static final ChatStage EVENT_PROMPT = gate("event-prompt", true);
    public static final ChatStage TAG_ADMIN_PROMPT = gate("tag-admin-prompt", true);
    public static final ChatStage FORMAT_EDIT_PROMPT = gate("format-edit-prompt", true);
    public static final ChatStage MODERATION_PROMPT = gate("moderation-prompt", true);
    public static final ChatStage MARKET_COMPOSE_PROMPT = gate("market-compose-prompt", true);
    public static final ChatStage AUCTION_PROMPT = gate("auction-prompt", true);
    public static final ChatStage ANNOUNCE_COMPOSE_PROMPT = gate("announce-compose-prompt", true);
    public static final ChatStage NAMETAG_TITLE_PROMPT = gate("nametag-title-prompt", true);
    public static final ChatStage GIVEAWAY_AMOUNT_PROMPT = gate("giveaway-amount-prompt", true);
    public static final ChatStage MUTE = gate("mute", true);
    public static final ChatStage RULES = gate("rules", true);
    public static final ChatStage ANTIBOT = gate("antibot", true);

    // ---- FILTER (LOW): quien filtra o desvia ---------------------------------------------
    public static final ChatStage SWEAR = stage("swear", ChatPhase.FILTER, true);
    public static final ChatStage FREEZE = stage("freeze", ChatPhase.FILTER, true);
    public static final ChatStage CHAT_MODERATION = stage("chat-moderation", ChatPhase.FILTER, true);
    public static final ChatStage ANTISPAM = stage("antispam", ChatPhase.FILTER, true);
    public static final ChatStage STAFF_MENTION = stage("staff-mention", ChatPhase.FILTER, true);
    public static final ChatStage SUPPORT = stage("support", ChatPhase.FILTER, true);
    public static final ChatStage CHANNEL_ROUTER = stage("channel-router", ChatPhase.FILTER, true);
    public static final ChatStage AUTO_REPLY = stage("auto-reply", ChatPhase.FILTER, true);

    // ---- RENDER (NORMAL) -----------------------------------------------------------------
    public static final ChatStage CHAT_RENDER = stage("chat-render", ChatPhase.RENDER, true);

    // ---- REACT (HIGH) --------------------------------------------------------------------
    public static final ChatStage CHAT_GAME = stage("chat-game", ChatPhase.REACT, false);

    // ---- OBSERVE (MONITOR): solo miran el resultado --------------------------------------
    // Lo primero de la fase: sacar el mensaje fuera (otros servidores, DiscordSRV, historial)
    // ahora que ya nadie puede cancelarlo.
    public static final ChatStage CHAT_OUTBOUND = stage("chat-outbound", ChatPhase.OBSERVE, false);
    public static final ChatStage ANNOUNCER_ACTIVITY = stage("announcer-activity", ChatPhase.OBSERVE, false);
    public static final ChatStage MENTION = stage("mention", ChatPhase.OBSERVE, false);
    public static final ChatStage DISCORD_RELAY = stage("discord-relay", ChatPhase.OBSERVE, false);
    public static final ChatStage LOG = stage("log", ChatPhase.OBSERVE, false);
    public static final ChatStage ROUTE_DRAIN = stage("route-drain", ChatPhase.OBSERVE, false);
    public static final ChatStage AFK = stage("afk", ChatPhase.OBSERVE, false);
    public static final ChatStage STAFF_ACTIVITY = stage("staff-activity", ChatPhase.OBSERVE, false);
    public static final ChatStage PANEL_FEED = stage("panel-feed", ChatPhase.OBSERVE, false);
    /** Kanban: el nametag flotante reacciona (rebota) cuando su jugador habla. */
    public static final ChatStage NAMETAG_REACT = stage("nametag-react", ChatPhase.OBSERVE, false);

    /** Todas las etapas del nucleo, en orden de ejecucion. */
    public static final List<ChatStage> ALL = Collections.unmodifiableList(REGISTERED);

    private ChatStages() {
    }

    private static ChatStage gate(String id, boolean ignoreCancelled) {
        return stage(id, ChatPhase.GATE, ignoreCancelled);
    }

    private static ChatStage stage(String id, ChatPhase phase, boolean ignoreCancelled) {
        ChatStage created = new ChatStage(id, phase, (REGISTERED.size() + 1) * STEP, ignoreCancelled);
        REGISTERED.add(created);
        return created;
    }
}
