package dev.kaku.core.command;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.command.ConsoleCommandSender;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Una consola que ademas apunta lo que le contestan.
 *
 * <p>Un comando que llega de fuera del juego (un bot de Discord, el panel web) se despacha
 * como consola, y ahi esta el problema: {@code /check} o {@code /seen} existen POR su
 * respuesta, y esa respuesta acababa en el log del servidor — o sea, en el unico sitio donde
 * no puede verla quien pregunto.
 *
 * <p>Esto envuelve al emisor real de la consola y se queda con lo que le mandan, para poder
 * devolverlo. Todo lo demas — permisos, nombre, identidad — lo sigue resolviendo la consola de
 * verdad: no es un emisor falso con permisos regalados, es el mismo escuchando. Lo que se le
 * manda se reenvia SIEMPRE a la consola real, que conserva el rastro completo.
 *
 * <p>Se usa un proxy porque {@code ConsoleCommandSender} tiene decenas de metodos y solo dos
 * interesan; implementarla entera solo para interceptar {@code sendMessage} seria copiar la API
 * de Bukkit y quedarse desactualizado en la siguiente version.
 *
 * <p>Ojo: Paper sustituye una consola envuelta por la real al despachar algunos comandos; para
 * firmar a nombre de alguien no basta con {@link #ConsoleCapture(String)}, hace falta ademas
 * {@link ActingAs#during}.
 */
public final class ConsoleCapture {

    private static final PlainTextComponentSerializer PLAIN =
            PlainTextComponentSerializer.plainText();
    /** Tope de lineas guardadas: Discord corta a 2000 caracteres y el resto se recorta al enviar. */
    private static final int MAX_LINES = 40;

    private final List<String> lines = new CopyOnWriteArrayList<>();
    private final ConsoleCommandSender sender;

    /** Captura la consola tal cual, con su nombre. */
    public ConsoleCapture() {
        this(null);
    }

    /**
     * Igual, pero firmando con otro nombre: quien actua desde fuera sin estar en el juego. Asi
     * lo que haga queda a su nombre y no como "CONSOLE". Solo cambia el nombre: los permisos
     * siguen siendo los de la consola.
     *
     * @param actingAs el nombre que devuelven {@code getName()} y {@code name()}, o {@code null}
     *                 para dejar el de la consola
     */
    public ConsoleCapture(String actingAs) {
        ConsoleCommandSender real = Bukkit.getConsoleSender();
        this.sender = (ConsoleCommandSender) Proxy.newProxyInstance(
                ConsoleCapture.class.getClassLoader(),
                new Class<?>[]{ConsoleCommandSender.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("sendMessage") && args != null) {
                        record(args);
                    }
                    if (actingAs != null && args == null) {
                        if (method.getName().equals("getName")) return actingAs;
                        if (method.getName().equals("name")) return Component.text(actingAs);
                    }
                    // Se reenvia SIEMPRE, tambien el mensaje: la consola del servidor debe
                    // seguir teniendo el rastro completo de lo que se ejecuto desde fuera.
                    try {
                        return method.invoke(real, args);
                    } catch (java.lang.reflect.InvocationTargetException wrapped) {
                        // Se relanza lo que fallo DE VERDAD. Sin esto el proxy envuelve la
                        // excepcion en una UndeclaredThrowableException, y quien la recoge
                        // arriba para contarsela a quien pregunto lee "null" donde deberia
                        // estar el motivo del fallo.
                        throw wrapped.getCause() == null ? wrapped : wrapped.getCause();
                    }
                });
    }

    /** El emisor que hay que pasar a {@code dispatchCommand}. */
    public ConsoleCommandSender sender() {
        return sender;
    }

    /** Lo que contesto el comando en texto plano, una entrada por mensaje, o vacio si no dijo nada. */
    public List<String> captured() {
        return List.copyOf(lines);
    }

    private void record(Object[] args) {
        for (Object argument : args) {
            if (lines.size() >= MAX_LINES) return;
            if (argument instanceof Component component) {
                add(PLAIN.serialize(component));
            } else if (argument instanceof String text) {
                add(text);
            } else if (argument instanceof String[] many) {
                for (String text : many) add(text);
            } else if (argument instanceof Component[] many) {
                for (Component component : many) add(PLAIN.serialize(component));
            }
        }
    }

    private void add(String text) {
        if (text == null) return;
        String flat = text.replace('\r', ' ').trim();
        if (!flat.isEmpty() && lines.size() < MAX_LINES) lines.add(flat);
    }
}
