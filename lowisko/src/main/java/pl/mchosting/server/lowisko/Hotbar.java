package pl.mchosting.server.lowisko;

/** Which item is where in the hotbar of a player. */
final class Hotbar {

    static final int ROD = 0;

    /** Only for players who have had some, see {@link Groundbaits}. */
    static final int BAIT = 1;

    static final int BOAT = 2;
    static final int MAP = 3;
    static final int ALBUM = 4;
    static final int TREE = 5;

    /** Only for players who have learned it, see {@link Charms}. */
    static final int HORN = 6;

    static final int WISH = 7;

    /** The two things that bring a player back to a place, see {@link Keepsakes}. They make room for the two above. */
    static final int HOME = 6;

    static final int BELL = 7;

    static final int DOOR = 8;

    private Hotbar() {}
}
