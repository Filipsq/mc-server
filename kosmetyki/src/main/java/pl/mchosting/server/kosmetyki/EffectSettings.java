package pl.mchosting.server.kosmetyki;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Players who turned off the cosmetic effects of other players (particles of auras, trails, teleports,
 * capes, wings, pets, gloves and boots). Their own effects they always see. Plain logic, main thread only.
 */
final class EffectSettings {

    private final Set<UUID> hidingOthers = new HashSet<>();

    /** Whether {@code viewer} sees the effects of {@code owner}. */
    static boolean sees(UUID viewer, UUID owner, Set<UUID> hidingOthers) {
        return viewer.equals(owner) || !hidingOthers.contains(viewer);
    }

    boolean hidesOthers(UUID player) {
        return hidingOthers.contains(player);
    }

    void set(UUID player, boolean hideOthers) {
        if (hideOthers) {
            hidingOthers.add(player);
        } else {
            hidingOthers.remove(player);
        }
    }

    /** Switches the setting and returns whether other players' effects are hidden now. */
    boolean toggle(UUID player) {
        set(player, !hidesOthers(player));
        return hidesOthers(player);
    }

    void forget(UUID player) {
        hidingOthers.remove(player);
    }

    Set<UUID> hidingOthers() {
        return hidingOthers;
    }
}
