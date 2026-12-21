package pl.mchosting.server.api;

/**
 * How much account XP (the level on the board on the right) each thing gives. Decided by Fiq on
 * 21.12.2026: the account level grows from playing every game, not only one of them.
 */
public final class AccountXp {

    /** Minutes of active play (the player moved or looked around) for one {@link #PLAYTIME} reward. */
    public static final int PLAYTIME_MINUTES = 10;

    /** For every {@link #PLAYTIME_MINUTES} of active play, in any game or in the hub. */
    public static final long PLAYTIME = 25;

    /** Łowcy Okazów: a new zone of the tunnel opened. */
    public static final long LOWY_NEW_ZONE = 50;

    /** Łowcy Okazów: a rebirth. */
    public static final long LOWY_REBIRTH = 250;

    /** Legendy: a dungeon level beaten for the first time (the next one opens). */
    public static final long LEGENDY_NEW_LEVEL = 50;

    private AccountXp() {}
}
