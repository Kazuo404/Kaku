package dev.kaku.core.util;

/**
 * Identificadores de Discord ("snowflakes") tal como llegan de la config o de los datos.
 *
 * <p>Vive en el core y no en el bot porque lo comprueban piezas que no hablan con Discord: el
 * panel web, la revision de la config, los vinculos guardados. Mirar el formato no necesita
 * JDA.
 */
public final class Snowflakes {

    private Snowflakes() {
    }

    /**
     * True si {@code value} tiene forma de snowflake: solo digitos, de 17 a 20. No dice si
     * existe en Discord, solo que no es un hueco sin rellenar ni un nombre puesto por error.
     */
    public static boolean isValid(String value) {
        if (value == null || value.length() < 17 || value.length() > 20) return false;
        for (int i = 0; i < value.length(); i++) {
            if (!Character.isDigit(value.charAt(i))) return false;
        }
        return true;
    }
}
