package pl.mchosting.server.lowisko;

/** Which item is where in the hotbar of a player. Everything to look things up in is in the {@link Locker}. */
final class Hotbar {

    static final int ROD = 0;

    /** Only for players who have had some, see {@link Groundbaits}. */
    static final int BAIT = 1;

    static final int BOAT = 2;
    static final int MAP = 3;

    /** The two things that bring a player to a place, see {@link Keepsakes}. */
    static final int HOME = 4;

    static final int BELL = 5;

    /** Only for players who have learned it, see {@link Charms}. */
    static final int HORN = 6;

    static final int WISH = 7;

    static final int DOOR = 8;

    private Hotbar() {}

    /** Whether a click on it in the open inventory leads to a window where the player takes another one, see {@link Creel}. */
    static boolean opens(int slot) {
        return slot == ROD || slot == BAIT || slot == BOAT || slot == BELL;
    }

    /** Whether a click with it always leads away from here, whatever the player looks at. */
    static boolean leaves(int slot) {
        return slot == BOAT || slot == BELL || slot == DOOR;
    }
}
