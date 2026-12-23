package pl.mchosting.server.legendy;

/** What the player can do about somebody on the lists of the duo window: the button at the end of the row. */
enum DuoState {
    /** Can be asked now. */
    INVITE,
    /** Has been asked and has not answered yet. */
    SENT,
    /** Has asked the player: one click and they play together. */
    JOIN,
    /** In a dungeon of Legends right now. */
    FIGHTING,
    /** Plays in two with somebody else. */
    TAKEN,
    /** Does not take invitations from this player. */
    CLOSED,
    OFFLINE;

    /**
     * @param fighting in a dungeon of Legends
     * @param taken plays in two already
     * @param allowed their settings let this player ask them
     * @param asks has invited the player
     * @param asked was invited by the player
     */
    static DuoState of(boolean online, boolean fighting, boolean taken, boolean allowed, boolean asks, boolean asked) {
        if (!online) return OFFLINE;
        if (asks) return JOIN;
        if (taken) return TAKEN;
        if (asked) return SENT;
        if (fighting) return FIGHTING;
        return allowed ? INVITE : CLOSED;
    }
}
