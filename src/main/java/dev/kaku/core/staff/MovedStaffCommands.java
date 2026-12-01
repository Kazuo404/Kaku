package dev.kaku.core.staff;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Los comandos de la moderacion que antes registraba Chatalyst y ahora registra Mamori: su
 * nombre con espacio de nombres cambia ({@code chatalyst:ban} -> {@code mamori:ban}). Lo que el
 * dueño tenia escrito con el nombre viejo (un alias, una accion de una regla, el comando de
 * bienvenida, un script) dejaria de encontrar el comando sin avisar; con esta lista se reescribe.
 *
 * <p>Vive en Kaku porque la usan los dos lados: Chatalyst al actualizar su propia config y Mamori
 * al importar la suya. Mamori comprueba en un test que coincide con sus comandos (nombres y
 * alias).
 *
 * @since API 5
 */
public final class MovedStaffCommands {

    /** Nombres y alias (en minusculas) de los comandos que se fueron de Chatalyst a Mamori. */
    public static final Set<String> LABELS = Set.of(
            "advertir", "alts", "amonestar", "antiexploit", "antiexploits", "autoclick",
            "ban", "baneados", "banear", "banearip", "banip", "banlist", "banstyle",
            "bantemporal", "borrarhistorial", "bring", "cerrarred", "checar", "check",
            "checkban", "checkmute", "checkwarn", "chestview", "ci", "cierre",
            "clearinv", "clearinventory", "cofres", "combate", "combatlog", "congelar",
            "containerlog", "contlog", "cps", "cuentas", "desamonestar", "desbanear",
            "desbanearip", "descongelar", "desilenciar", "desilenciarip", "desmutear",
            "disenoban", "dupeip", "dupes", "echest", "esfumarse", "estiloban",
            "exploits", "expulsar", "freeze", "goto", "hist", "historial",
            "historialip", "historialnombres", "historialstaff", "history",
            "inspeccionar", "invsee", "ipban", "iphistory", "ipmute", "ipreport",
            "ipunban", "irhacia", "itemaudit", "itemwatch", "kick", "lastseen",
            "lastuuid", "limpiarinv", "listaavisos", "listabans", "listamutes",
            "lockdown", "modmode", "multicuentas", "mute", "mutear", "muteip",
            "mutelist", "namehistory", "nombres", "nota", "note", "pardon",
            "prunehistory", "pvplog", "quitaraviso", "report", "reporteip",
            "reportlist", "reports", "revertirstaff", "seen", "silenciados",
            "silenciar", "silenciarip", "soporte", "staff", "staffhistory",
            "staffitems", "staffmode", "staffrollback", "support", "tempban", "ticket",
            "tphere", "tpto", "traer", "ultimauuid", "unban", "unbanip", "unfreeze",
            "unipmute", "unmute", "unmuteip", "unwarn", "v", "vanish", "vaultsee",
            "veravisos", "verban", "vercofre", "verender", "verinv", "vermochila",
            "vermochilas", "vermute", "vervaults", "vigilancia", "visto", "warn",
            "warnings", "warnlist", "warnpoints", "warns", "xray", "xv");

    private static final Pattern NAMESPACED = Pattern.compile(
            "(?i)(?<![\\w.-])chatalyst:([a-z]+)(?![\\w-])");

    private MovedStaffCommands() {
    }

    /** Si {@code label} (sin barra ni espacio de nombres) es de uno de esos comandos. */
    public static boolean moved(String label) {
        return label != null && LABELS.contains(label.toLowerCase(Locale.ROOT));
    }

    /**
     * El texto con cada {@code chatalyst:<comando mudado>} cambiado a {@code mamori:<comando>}
     * (tambien con barra delante). Lo demas, incluidos los comandos que siguen siendo de
     * Chatalyst ({@code chatalyst:chatlog}), queda igual.
     */
    public static String rewrite(String text) {
        if (text == null || text.isEmpty()) return text;
        Matcher matcher = NAMESPACED.matcher(text);
        StringBuilder out = new StringBuilder(text.length());
        boolean any = false;
        while (matcher.find()) {
            if (!moved(matcher.group(1))) continue;
            matcher.appendReplacement(out, Matcher.quoteReplacement("mamori:" + matcher.group(1)));
            any = true;
        }
        if (!any) return text;
        matcher.appendTail(out);
        return out.toString();
    }
}
