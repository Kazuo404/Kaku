package dev.kaku.core.chat;

import java.util.Objects;

/**
 * Un hueco con nombre en la tuberia de chat.
 *
 * @param id              nombre estable para logs y diagnostico
 * @param phase           fase (prioridad de Bukkit) en la que corre
 * @param order           posicion dentro de la fase; menor corre antes
 * @param ignoreCancelled si es true, la etapa no corre cuando el mensaje ya esta cancelado
 */
public record ChatStage(String id, ChatPhase phase, int order, boolean ignoreCancelled) {

    public ChatStage {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(phase, "phase");
        if (id.isBlank()) throw new IllegalArgumentException("stage id is blank");
    }
}
