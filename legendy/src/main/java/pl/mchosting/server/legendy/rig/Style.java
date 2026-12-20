package pl.mchosting.server.legendy.rig;

/** How an enemy swings its weapon; one style for each kind of enemy (see {@code Pack.NAMES}). */
public enum Style {
    /** Shield bearer: sword overhead, shield pushed forward. */
    SLASH,
    /** Archer: turns side-on and draws the bow. */
    DRAW,
    /** Shaman: lifts the staff with both hands and brings it down. */
    CAST,
    /** Assassin: crouches, then stabs with both daggers. */
    STAB,
    /** Bomber: lifts the bomb and swells until it bursts. */
    BURST,
    /** Berserker: both axes overhead, then a leaping chop. */
    CLEAVE,
    /** Treasurer: never attacks. */
    NONE,
    /** Enchanter: reads from the book and points the wand. */
    POINT,
    /** Tracker: pulls the spear back and lunges. */
    THRUST,
    /** Guard: a wide sweep of the halberd from one side to the other. */
    SWEEP;

    public static Style ofRole(int role) {
        return values()[Math.floorMod(role, values().length)];
    }
}
