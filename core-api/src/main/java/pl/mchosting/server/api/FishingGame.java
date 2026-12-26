package pl.mchosting.server.api;

/**
 * What the fishing game is called. The game itself, the hub, the board on the right and the scripts of the resource
 * pack (resourcepack/game_names.py reads this file) all take the name from here, so it is changed in one place.
 */
public final class FishingGame {

    public static final String ID = "lowisko";

    public static final String NAME = "Jak złowić Lewiatana";

    /** Where the whole name does not fit. */
    public static final String SHORT_NAME = "Lewiatan";

    private FishingGame() {}
}
