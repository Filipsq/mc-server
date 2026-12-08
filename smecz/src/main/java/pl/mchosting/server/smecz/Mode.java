package pl.mchosting.server.smecz;

/** Kinds of matches a player can queue for. */
enum Mode {
    SOLO(1, "1 na 1"),
    DUO(2, "2 na 2"),
    TRIO(3, "3 na 3"),
    /** One player against the bot, no queue. */
    BOT(1, "Trening z botem"),
    /** One against one for ranking points: the winner takes points from the loser. */
    RANKED(1, "Rankingowy 1 na 1"),
    /** Alone on a court: a ball machine keeps feeding balls, no score and no rewards. */
    PRACTICE(1, "Trening sam");

    private final int teamSize;
    private final String displayName;

    Mode(int teamSize, String displayName) {
        this.teamSize = teamSize;
        this.displayName = displayName;
    }

    int teamSize() {
        return teamSize;
    }

    /** Players needed to start: both teams, or only the player against the bot. */
    int players() {
        return instant() ? 1 : teamSize * 2;
    }

    /** Starts at once for one player, without a queue (the bot and the practice court). */
    boolean instant() {
        return this == BOT || this == PRACTICE;
    }

    boolean ranked() {
        return this == RANKED;
    }

    String displayName() {
        return displayName;
    }
}
