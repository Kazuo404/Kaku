package dev.kaku.core.spi;

import org.bukkit.entity.Player;

import java.util.List;
import java.util.UUID;

/**
 * Lo que el resto de la familia puede pedirle a quien pinta los nametags y el tab (Kanban): que
 * repinte a un jugador, su titulo sobre la cabeza, la animacion de su nombre y el fotograma del
 * rango animado. Lo usan los menus de apodo de Chatalyst, sus placeholders y sus disfraces.
 *
 * <p>Sin proveedor ({@link #NONE}) no hay nametags propios: todo devuelve vacio o false, y los
 * botones que dependen de esto se esconden.
 *
 * @since API 3
 */
public interface NametagControl {

    /** Campos del titulo. */
    int TITLE = 0, ICON_LEFT = 1, ICON_RIGHT = 2;

    NametagControl NONE = new NametagControl() {
    };

    /** Si hay nametags propios en marcha (si no, los menus esconden sus botones). */
    default boolean available() {
        return false;
    }

    /** Repinta ya el nombre del tab y los nametags de ese jugador (cambio de rango, apodo...). */
    default void refresh(Player player) {
    }

    /** Un campo del titulo del jugador en MiniMessage, o "" si no tiene. */
    default String title(UUID player, int field) {
        return "";
    }

    /** Abre la escritura por chat de un campo del titulo (mismas defensas que el comando). */
    default void editTitle(Player player, int field) {
    }

    /** Pone un campo del titulo del propio jugador, con las defensas del comando y su mensaje. */
    default void setTitle(Player player, int field, String value) {
    }

    /** Si los jugadores pueden elegir la animacion de su nametag. */
    default boolean animationChoiceEnabled() {
        return false;
    }

    /** Ids de las animaciones que se pueden elegir. */
    default List<String> animationPresets() {
        return List.of();
    }

    /** La animacion elegida para el nombre, o null. */
    default String nameAnimation(UUID player) {
        return null;
    }

    /** La animacion elegida para el titulo, o null. */
    default String titleAnimation(UUID player) {
        return null;
    }

    /** @param preset id o null para quitarla; false si no es valida o no se pudo guardar */
    default boolean setNameAnimation(Player player, String preset) {
        return false;
    }

    /** @param preset id o null para quitarla; false si no es valida o no se pudo guardar */
    default boolean setTitleAnimation(Player player, String preset) {
        return false;
    }

    /**
     * El apodo con el degradado ESTATICO de su animacion, para listas que no se repintan cada
     * tick (el tab de otro plugin); null si no tiene animacion.
     */
    default String staticGradientNick(UUID player, String nickMiniMessage) {
        return null;
    }

    /** El fotograma actual del prefijo animado de ese rango; {@code prefix} si no se anima. */
    default String rankFrame(String group, String prefix) {
        return prefix == null ? "" : prefix;
    }

    /** Si el titulo flotante sobre la cabeza esta activado (si no, su menu avisa). */
    default boolean titleEnabled() {
        return false;
    }

    /** Lo que ensena el menu de una animacion: icono (material), nombre y descripcion. */
    record PresetInfo(String id, String icon, String display, String description) {
    }

    /** Los datos de una animacion para su menu, o null si no existe. */
    default PresetInfo presetInfo(String id) {
        return null;
    }

    /**
     * Ensena un texto sobre la cabeza del jugador durante {@code millis} sin guardarlo (vista
     * previa de un editor). false si no hay nametag fancy.
     */
    default boolean preview(Player player, String miniMessage, long millis) {
        return false;
    }

    /**
     * Para el chat: mete en {@code variables} el apodo con el cuadro vigente de su animacion
     * (una linea de chat no se puede repintar despues). Seguro desde el hilo async del chat.
     */
    default void applyChatSnapshot(Player player, java.util.Map<String, String> variables) {
    }

    /**
     * Para un plugin de paquetes: la lista de pasajeros de {@code vehicleId} con los carteles de
     * nametag que deben seguir montados; null si no hay que tocarla.
     */
    default int[] keepMountedTags(int vehicleId, int[] passengers) {
        return null;
    }

    /**
     * Suelta los carteles montados en el jugador antes de teletransportarlo: el servidor rechaza
     * teletransportar a otro mundo a un jugador con pasajeros (devuelve false sin evento). Se
     * vuelven a crear solos en el destino. Llamar en el hilo del jugador; mejor por
     * {@link dev.kaku.core.util.Teleports}, que ademas los repone si el teletransporte falla.
     *
     * @since API 4
     */
    default void detachForTeleport(Player player) {
    }
}
