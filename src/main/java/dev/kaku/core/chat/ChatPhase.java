package dev.kaku.core.chat;

import org.bukkit.event.EventPriority;

/**
 * Las cinco fases de la tuberia de chat. Cada una corre en una prioridad distinta de Bukkit
 * para que los plugins ajenos sigan pudiendo meterse entre medias (un mute externo que cancela
 * en HIGH tiene que verse antes de que {@link #OBSERVE} reenvie el mensaje a Discord o al log).
 */
public enum ChatPhase {

    /** Corta el mensaje antes que nadie: prompts que capturan texto, mute, saneado, reglas. */
    GATE(EventPriority.LOWEST),
    /** Filtra o desvia lo que paso la puerta: insultos, anti-spam, slowmode, canales. */
    FILTER(EventPriority.LOW),
    /** Decide quien lo ve y como se pinta. */
    RENDER(EventPriority.NORMAL),
    /** Reacciona a un mensaje ya formado (minijuegos). */
    REACT(EventPriority.HIGH),
    /** Solo mira el resultado final: Discord, log, panel, actividad. No cancela ni modifica. */
    OBSERVE(EventPriority.MONITOR);

    private final EventPriority priority;

    ChatPhase(EventPriority priority) {
        this.priority = priority;
    }

    public EventPriority priority() {
        return priority;
    }
}
