package dev.kaku.core.service;

import dev.kaku.core.spi.ConfigCheck;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Las revisiones de configuracion que cada pieza aporta al doctor.
 *
 * <p>No cabe en {@link Services} (alli hay UN proveedor por contrato y aqui muchos) ni en
 * {@link Features} (aquello responde si o no; esto devuelve frases). Se registran por nombre para
 * que volver a construir la pieza sustituya su revision en vez de duplicarla, y con un orden
 * para que el informe salga siempre igual aunque las piezas arranquen en otro orden.
 *
 * <p>Se lee y se escribe desde cualquier hilo.
 */
public final class ConfigChecks {

    private record Entry(String name, int order, ConfigCheck check) {
    }

    private static final Comparator<Entry> REPORT_ORDER =
            Comparator.comparingInt(Entry::order).thenComparing(Entry::name);

    private final Map<String, Entry> contributed = new ConcurrentHashMap<>();

    /**
     * Registra {@code check} bajo {@code name}; sustituye a la anterior con ese nombre.
     * {@code order} decide su sitio en el informe: menor, antes.
     */
    public void contribute(String name, int order, ConfigCheck check) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(check, "check");
        contributed.put(name, new Entry(name, order, check));
    }

    public void withdraw(String name) {
        contributed.remove(name);
    }

    /**
     * Retira todas las revisiones que aporto un plugin, reconocido por el cargador de clases de
     * cada una (como {@link Services#withdrawOwnedBy}). Lo llama un plugin al apagarse: sin esto
     * el doctor de otro plugin seguiria ejecutando codigo de uno apagado, y el registro retendria
     * su cargador de clases entero.
     *
     * @return cuantas se retiraron
     * @since API 2
     */
    public int withdrawOwnedBy(ClassLoader owner) {
        Objects.requireNonNull(owner, "owner");
        int[] removed = {0};
        contributed.values().removeIf(entry -> {
            boolean ownedByIt = entry.check().getClass().getClassLoader() == owner;
            if (ownedByIt) removed[0]++;
            return ownedByIt;
        });
        return removed[0];
    }

    /**
     * Pasa todas las revisiones sobre {@code config}, en su orden. Una revision que revienta no
     * se lleva por delante a las demas: deja una linea diciendo cual fue y se sigue.
     */
    public List<String> run(FileConfiguration config) {
        return runAll(config, null);
    }

    /**
     * Pasa solo las revisiones que aporto un plugin (reconocido por el cargador de clases de cada
     * una, como {@link #withdrawOwnedBy}), sobre la configuracion de ESE plugin. {@link #run} las
     * pasa todas sobre la de Chatalyst, que no es la de Ichiba ni la de Matsuri.
     *
     * @since API 2
     */
    public List<String> runOwnedBy(ClassLoader owner, FileConfiguration ownersConfig) {
        Objects.requireNonNull(owner, "owner");
        return runAll(ownersConfig, owner);
    }

    private List<String> runAll(FileConfiguration config, ClassLoader onlyOwner) {
        List<Entry> ordered = new ArrayList<>();
        for (Entry entry : contributed.values()) {
            if (onlyOwner == null || entry.check().getClass().getClassLoader() == onlyOwner) {
                ordered.add(entry);
            }
        }
        ordered.sort(REPORT_ORDER);
        List<String> problems = new ArrayList<>();
        for (Entry entry : ordered) {
            try {
                entry.check().check(config, problem -> problems.add(
                        Objects.requireNonNull(problem, "problem")));
            } catch (RuntimeException | LinkageError broken) {
                // LinkageError: la pieza se descargo o la cambiaron en caliente y su clase ya
                // no carga. Eso es un fallo de esa revision, no del doctor entero.
                problems.add("The " + entry.name() + " check could not run: " + broken);
            }
        }
        return problems;
    }
}
