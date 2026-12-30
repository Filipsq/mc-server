package pl.mchosting.server.lowisko;

import com.destroystokyo.paper.profile.PlayerProfile;
import java.util.List;
import java.util.UUID;

/** Whose house stands on a plot; stays for a while after the player left, so that guests are not thrown out. */
final class Tenant {

    final UUID id;
    final String name;

    /** Of the journal the player plays with; the last one after they left. */
    Home home;

    List<Relic> relics = List.of();

    /** Whether the player is in the game now. */
    boolean here;

    /** The tick at which the player left. */
    int left;

    /** A stage was bought a moment ago: it is built slowly, for the owner to see. */
    boolean building;

    /** The first house is a present that waits for its owner, see {@link Course#gift}. */
    boolean gift;

    /** Shells the fish have earned since somebody bought the last ticket. */
    long till;

    /** The face for the window with all houses. */
    PlayerProfile face;

    Tenant(UUID id, String name, PlayerProfile face, Home home) {
        this.id = id;
        this.name = name;
        this.face = face;
        this.home = home;
    }
}
