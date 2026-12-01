package dev.kaku.core.gui;

import com.destroystokyo.paper.profile.PlayerProfile;

import java.util.UUID;

/**
 * La skin de incognito de un jugador en modo anonimo, para que {@link PlayerHeads} nunca pinte
 * su cabeza real en un menu.
 *
 * <p>Lo publica en {@code Kaku.get().services()} la pieza que tiene el modo anonimo.
 * {@link #NONE} es lo que se usa sin core (tests) o si nadie lo publica.
 */
@FunctionalInterface
public interface HeadDisguise {

    /** Nadie esta disfrazado. */
    HeadDisguise NONE = id -> null;

    /** El perfil de incognito si {@code id} esta en modo anonimo; null si no lo esta. */
    PlayerProfile disguisedProfile(UUID id);
}
