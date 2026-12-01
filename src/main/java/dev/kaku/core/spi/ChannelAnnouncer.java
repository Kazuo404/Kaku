package dev.kaku.core.spi;

import dev.kaku.core.util.FoliaTasks;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.UUID;
import java.util.function.Consumer;

/**
 * Un anuncio en un canal de chat con historial: quien tenga canales lo reparte solo a quien
 * escucha ese canal, lo deja en la consola y lo apunta en el historial del canal.
 *
 * <p>Lo usa el mercado para anunciar ventas y subastas sin conocer el sistema de canales. Lo
 * ofrece el plugin que gestiona los canales; sin proveedor ({@link #NONE}) el anuncio llega a
 * todos los conectados, como si el canal no existiera.
 */
public interface ChannelAnnouncer {

    /** El que se usa cuando nadie ofrece el servicio: a todos los conectados, sin historial. */
    ChannelAnnouncer NONE = (plugin, channel, sender, senderName, deliver, console, plain) -> {
        FoliaTasks.onlinePlayers(plugin, deliver);
        Bukkit.getConsoleSender().sendMessage(console);
    };

    /**
     * @param plugin     quien programa el reparto (los hilos de Folia son por jugador)
     * @param channel    nombre del canal; si no existe o los canales estan apagados se reparte a todos
     * @param sender     quien origina el anuncio, para saber a quien le llega en canales con alcance
     * @param senderName su nombre, para el historial
     * @param deliver    lo que se hace con cada espectador (mensaje, sonido); corre en SU hilo
     * @param console    la linea para la consola
     * @param plain      la misma linea en texto plano, para el historial del canal
     */
    void announce(JavaPlugin plugin, String channel, UUID sender, String senderName,
                  Consumer<Player> deliver, Component console, String plain);
}
