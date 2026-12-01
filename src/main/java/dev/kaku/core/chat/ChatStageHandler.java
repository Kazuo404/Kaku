package dev.kaku.core.chat;

import io.papermc.paper.event.player.AsyncChatEvent;

/** Una etapa de la tuberia de chat. Corre en el hilo async del evento, nunca en el del servidor. */
@FunctionalInterface
public interface ChatStageHandler {

    void onChat(AsyncChatEvent event);
}
