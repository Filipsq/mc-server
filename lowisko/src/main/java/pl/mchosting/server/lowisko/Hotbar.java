package pl.mchosting.server.lowisko;

/** Which item is where in the hotbar of a player. */
final class Hotbar {

    static final int ROD = 0;
    static final int BOAT = 1;
    static final int MAP = 2;
    static final int ALBUM = 3;
    static final int TREE = 4;

    /** Only for players who have learned them, see {@link Charms}. */
    static final int HORN = 5;

    static final int GULL = 6;
    static final int WISH = 7;

    static final int DOOR = 8;

    private Hotbar() {}
}
