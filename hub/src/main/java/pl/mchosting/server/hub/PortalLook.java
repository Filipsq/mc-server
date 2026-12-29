package pl.mchosting.server.hub;

import java.util.Arrays;
import java.util.Optional;
import pl.mchosting.server.api.FishingGame;
import pl.mchosting.server.api.Stats;

/**
 * The colour of each game's portal: the veil in its entrance ({@code resourcepack/hub_portals.py}) and the loading
 * screen behind it. A new game needs a line here and one there.
 */
enum PortalLook {
    LOWY(Stats.LOWY, 0x12260c, "#d9ff5a", "#ffb53a"),
    SMECZ(Stats.SMECZ, 0x321803, "#fff0d0", "#ff9a2e"),
    LEGENDY("legendy", 0x1d0b36, "#f0b8ff", "#b45aff"),
    LOWISKO(FishingGame.ID, 0x042a33, "#7dffe4", "#4fb4ff");

    /** Blocks from side to side of the picture, and from its bottom to its top: as wide as every tunnel. */
    static final int SIZE = 2 * GateParts.HALF + 1;

    static final double BEHIND = .4;

    private final String gameId;
    private final int screen;
    private final String from;
    private final String to;

    PortalLook(String gameId, int screen, String from, String to) {
        this.gameId = gameId;
        this.screen = screen;
        this.from = from;
        this.to = to;
    }

    static Optional<PortalLook> of(String gameId) {
        return Arrays.stream(values())
                .filter(look -> look.gameId.equals(gameId))
                .findFirst();
    }

    /** The model of the veil in the resource pack. */
    String item() {
        return "hub/portal_" + gameId;
    }

    /** The colour of the loading screen, #RRGGBB as a number. */
    int screen() {
        return screen;
    }

    /** The name of the game in its colours, as MiniMessage. */
    String title() {
        return Scene.gradient(HubDestination.byGameId(gameId).orElseThrow().displayName(), from, to);
    }

    /**
     * Hangs the veil across a tunnel, {@code d} blocks into it. The walls hide its corners, so the
     * tunnel has to be open at this place and stone around the arch. It hangs at the back of the
     * first block that takes players into the game: until the screen comes up they walk on a little.
     */
    void hang(Frame l, Scene scene, int d) {
        // The lower edge lies on the floor, whose top is one block over h = 0.
        scene.model(item(), l.at(0, 1 + SIZE / 2.0, d + BEHIND), SIZE, l.front().yaw(), Scene.Motion.STILL);
    }
}
