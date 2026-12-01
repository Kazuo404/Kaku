package dev.kaku.core.command;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.function.Supplier;

/**
 * A nombre de quien se ejecuta un comando que lanza la consola.
 *
 * <p>Un staff que actua desde fuera del juego (el panel web, un bot) no tiene jugador que
 * ejecute el comando: lo lanza la consola. Sin esto la sancion quedaria en el historial como
 * "CONSOLE" y nadie sabria quien la puso. No vale con darle otro nombre al emisor: Paper
 * sustituye cualquier consola envuelta por la consola real al despachar el comando.
 *
 * <p>El nombre vive solo mientras dura el despacho, en el hilo que lo hace, y quien firma lo
 * lee con {@link #name(CommandSender)} al empezar (antes de saltar a otro hilo). Nunca cambia
 * permisos: solo la firma.
 */
public final class ActingAs {

    private static final ThreadLocal<String> NAME = new ThreadLocal<>();

    private ActingAs() {
    }

    /**
     * Ejecuta {@code work} en este hilo firmando con {@code name} lo que lance la consola, y
     * deja la firma anterior al terminar (tambien si {@code work} lanza).
     */
    public static <T> T during(String name, Supplier<T> work) {
        String before = NAME.get();
        NAME.set(name);
        try {
            return work.get();
        } finally {
            if (before == null) NAME.remove();
            else NAME.set(before);
        }
    }

    /**
     * El nombre con que firma este emisor: el suyo, salvo un emisor que no es jugador (la
     * consola) dentro de {@link #during}, que firma con el nombre dado si no esta en blanco.
     */
    public static String name(CommandSender sender) {
        if (!(sender instanceof Player)) {
            String acting = NAME.get();
            if (acting != null && !acting.isBlank()) return acting;
        }
        return sender.getName();
    }
}
