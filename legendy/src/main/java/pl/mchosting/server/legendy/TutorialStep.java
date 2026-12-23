package pl.mchosting.server.legendy;

/**
 * The lessons of the tutorial in their order (Fiq 2026-12-23: seven steps, nobody can skip them). A lesson opens after
 * the one before it; the parts of the game a player has not reached yet stay shut. Pure.
 */
enum TutorialStep {
    WALK("Droga do Wylęgarni"),
    HATCH("Pierwsze jajko"),
    TEAM("Twoja drużyna"),
    FIGHT("Broń i unik"),
    ROOM("Pierwsza walka w lochu"),
    BOSS("Wybór drogi i boss"),
    FORGE("Ulepszenie broni");

    /** The parts of the game that open one after another. */
    enum Door {
        EGGS(HATCH),
        HELPERS(TEAM),
        DUNGEONS(ROOM),
        /** The anvil, and with it the window of the weapons. */
        FORGE(TutorialStep.FORGE),
        /** Everything the tutorial does not teach. */
        REST(null);

        private final TutorialStep from;

        Door(TutorialStep from) {
            this.from = from;
        }
    }

    /** What is saved once the tutorial is over; before the first visit it is 0, during a lesson its number. */
    static final int DONE = 100;

    static final int COUNT = values().length;

    /** What finishing the tutorial gives, besides one egg of the first region. */
    static final int REWARD = 300;

    /** What the player does in it, a few words. */
    final String title;

    TutorialStep(String title) {
        this.title = title;
    }

    int number() {
        return ordinal() + 1;
    }

    /** The lesson after this one, or null after the last. */
    TutorialStep next() {
        return number() == COUNT ? null : values()[number()];
    }

    /**
     * The lesson a player is in, or null when they do not need the tutorial.
     *
     * @param saved what was saved for them
     * @param dungeons how many dungeons they have won: who has won one before there was a tutorial knows the game
     */
    static TutorialStep of(int saved, int dungeons) {
        if (saved > 0 && saved <= COUNT) return values()[saved - 1];
        return saved == 0 && dungeons == 0 ? WALK : null;
    }

    /** Whether this part of the game is open in this lesson. */
    boolean open(Door door) {
        // The short dungeon is won before the last lesson; the next one waits until that is over.
        if (door == Door.DUNGEONS && this == FORGE) return false;
        return door.from != null && compareTo(door.from) >= 0;
    }
}
