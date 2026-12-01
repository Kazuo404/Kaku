package dev.kaku.core.util;

/** Que cuenta como nodo de permiso escribible en un yml de la familia. */
public final class PermissionNodes {

    private PermissionNodes() {
    }

    /** Minusculas, digitos, punto, guion, guion bajo y asterisco; hasta 128 caracteres. */
    public static boolean valid(String node) {
        return node != null && !node.isEmpty() && node.length() <= 128
                && node.matches("[a-z0-9._*-]+");
    }
}
