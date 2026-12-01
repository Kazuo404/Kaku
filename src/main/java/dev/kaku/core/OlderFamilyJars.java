package dev.kaku.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Plugins de la familia que vienen de una descarga de antes de los paquetes {@code dev.kaku}
 * (API 4): su clase principal sigue en {@code dev.chatalyst.*}. Ven a Kaku encendido, pasan su
 * puerta y mueren al primer nombre de Kaku que ya no existe, con un NoClassDefFoundError que no
 * dice que hacer. Kaku arranca antes que ellos y lo dice en claro, uno por uno.
 */
public final class OlderFamilyJars {

    /** El paquete de la familia antes de pasar a {@code dev.kaku}. */
    static final String OLD_PACKAGE = "dev.chatalyst.";

    private OlderFamilyJars() {
    }

    /**
     * Las lineas del aviso, o una lista vacia si todos estan al dia.
     *
     * @param mains nombre del plugin -&gt; su clase principal, solo los que declaran Kaku
     */
    public static List<String> warning(Map<String, String> mains) {
        List<String> old = new ArrayList<>();
        mains.forEach((name, main) -> {
            if (main != null && main.startsWith(OLD_PACKAGE)) old.add(name);
        });
        if (old.isEmpty()) return List.of();
        old.sort(String.CASE_INSENSITIVE_ORDER);
        List<String> out = new ArrayList<>();
        out.add(String.join(", ", old) + (old.size() == 1 ? " is" : " are")
                + " from an older download than this Kaku and will not start with it.");
        out.add("Update " + (old.size() == 1 ? "it" : "them")
                + " to the same version as Kaku: every jar of the family is updated together.");
        return out;
    }
}
