package pl.mchosting.server.smecz;

/** The ways a ball can be played. */
enum ShotKind {
    /** Left click on the serve: a normal arc over the net. */
    SERVE("Zagrywka"),
    /** Right click on the serve: low and fast, harder to aim. */
    FAST_SERVE("Szybka zagrywka"),
    /** Left click on the ground: a hit over the net to where the player looks. */
    HIT("Odbicie"),
    /** Left click as the team's first touch: the ball goes straight back over, high and slow. */
    LOB("Lob"),
    /** Left click in a jump with the ball above the net: fast and down. */
    SPIKE("Smecz"),
    /** Left click in a jump at the net while a teammate's set still goes up: fast and flat. */
    QUICK("Szybki atak"),
    /** Right click: a soft high pass, usually for a teammate at the net. */
    SET("Wystawa"),
    /** Diving to a low ball: it pops up on the own side. */
    DIG("Obrona"),
    /** Jumping at the net against a ball coming over: it goes straight back down. */
    BLOCK("Blok");

    private final String displayName;

    ShotKind(String displayName) {
        this.displayName = displayName;
    }

    String displayName() {
        return displayName;
    }

    boolean isServe() {
        return this == SERVE || this == FAST_SERVE;
    }

    /** Aimed at the other side: no teammate may play the ball right after it. */
    boolean crossesTheNet() {
        return switch (this) {
            case SERVE, FAST_SERVE, HIT, LOB, SPIKE, QUICK -> true;
            case SET, DIG, BLOCK -> false;
        };
    }
}
