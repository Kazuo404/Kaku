package dev.kaku.core.staff;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * Las reglas basicas de permiso del staff que comparte toda la familia: quien es superusuario,
 * si los operadores estan protegidos de las sanciones y quien ve a los jugadores ocultos.
 *
 * <p>Vive en Kaku porque la consultan a la vez el chat (Chatalyst: el canal del staff, el tab, los
 * menus), la moderacion (Mamori) y cualquier otro plugin, y ninguno puede depender de otro. Los
 * ajustes ({@code Staff_Moderation.Exempt_Ops}, {@code Vanish.Ops_See_Vanished}) son de la
 * moderacion: quien la lleva los publica con {@link #configure} al arrancar y en cada recarga.
 * Sin nadie que los publique valen los de fabrica de esa config ({@link Settings#DEFAULTS}), que
 * es lo mismo que se hacia antes cuando la config aun no estaba cargada.
 *
 * <p>Lo que depende de rangos o de LuckPerms ({@code canAffect}) no esta aqui: es de la moderacion.
 *
 * @since API 5
 */
public final class StaffAccess {

    /** El nodo que deja ver a los ocultos (vanish). Conserva su nombre: hay servidores que lo dan. */
    public static final String SEE_VANISHED = "chatalyst.seevanished";

    /**
     * Los ajustes de la moderacion que estas reglas necesitan.
     *
     * @param exemptOps      si los operadores no se pueden sancionar ni congelar
     *                       ({@code Staff_Moderation.Exempt_Ops})
     * @param opsSeeVanished si los operadores ven a los ocultos sin el nodo explicito
     *                       ({@code Staff_Moderation.Vanish.Ops_See_Vanished})
     */
    public record Settings(boolean exemptOps, boolean opsSeeVanished) {
        /** Los de fabrica de la config de la moderacion. */
        public static final Settings DEFAULTS = new Settings(true, true);
    }

    private static final Supplier<Settings> FACTORY = () -> Settings.DEFAULTS;
    private static volatile Supplier<Settings> source = FACTORY;

    private StaffAccess() {
    }

    /**
     * Quien lleva la moderacion publica de donde leer sus ajustes. Se pide a cada consulta: una
     * recarga de su config se ve sin volver a llamar aqui.
     */
    public static void configure(Supplier<Settings> settings) {
        source = Objects.requireNonNull(settings, "settings");
    }

    /**
     * Lo retira al apagarse. Solo si sigue siendo el suyo: un plugin que ya publico otro (un
     * reload que arranco antes de apagar el viejo) no se queda sin ajustes.
     */
    public static void withdraw(Supplier<Settings> settings) {
        if (source == settings) source = FACTORY;
    }

    /**
     * Retira los ajustes si los publico codigo de ese cargador de clases (un plugin que se apaga
     * sin haber llegado a llamar a {@link #withdraw}, por ejemplo porque su arranque fallo a
     * medias). Sin esto se seguiria leyendo la config de un plugin apagado.
     *
     * @return true si se retiraron
     */
    public static boolean withdrawOwnedBy(ClassLoader owner) {
        Supplier<Settings> now = source;
        if (owner == null || now == FACTORY || now.getClass().getClassLoader() != owner) return false;
        source = FACTORY;
        return true;
    }

    /** Los ajustes de ahora; si quien los publica falla, los de fabrica. */
    public static Settings settings() {
        try {
            Settings now = source.get();
            return now != null ? now : Settings.DEFAULTS;
        } catch (RuntimeException failure) {
            return Settings.DEFAULTS;
        }
    }

    /** La consola y los operadores son siempre superusuarios, aunque un plugin de permisos niegue el nodo. */
    public static boolean has(CommandSender sender, String permission) {
        return !(sender instanceof Player player) || player.isOp() || sender.hasPermission(permission);
    }

    /**
     * Si los operadores estan protegidos de la moderacion: no se les sanciona ni se les congela,
     * y el silencio no les impide hablar. Configurable para servidores pequenos donde todo el
     * staff de confianza conserva el OP.
     */
    public static boolean exemptsOps() {
        return settings().exemptOps();
    }

    /**
     * Si {@code sender} ve a los ocultos. La consola siempre. Por defecto los operadores tambien;
     * con {@code Ops_See_Vanished} apagado solo quien tenga {@link #SEE_VANISHED} dado de forma
     * explicita (la moderacion le cambia el default al nodo para que el {@code op} no cuente).
     */
    public static boolean canSeeVanished(CommandSender sender) {
        if (!(sender instanceof Player player)) return true;
        if (settings().opsSeeVanished()) return has(sender, SEE_VANISHED);
        return player.hasPermission(SEE_VANISHED);
    }
}
