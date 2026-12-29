package pl.mchosting.server.lowisko;

/**
 * The score of a fight with a big fish. Every won round tires it out a little more, a lost one gives it back the strength of
 * one round. Only the third lost round sets it free.
 */
final class Bout {

    enum Score {
        GOES_ON,
        TIRED,
        AWAY
    }

    /** Lost rounds until it gets away. */
    static final int CHANCES = 3;

    /** How many rounds more a fish has for every angler after the first. */
    static final int MORE = 2;

    private final Giant giant;
    private int anglers = 1;
    private int won;
    private int lost;

    Bout(Giant giant) {
        this.giant = giant;
    }

    /** With more anglers a fish has more strength; it never gets weaker again when some of them go. */
    void anglers(int now) {
        anglers = Math.max(anglers, now);
    }

    /**
     * Whether a lost round counts for everybody on the line: not that of somebody who has not won one yet, as long as
     * others fight too. Otherwise a friend who only watches would set the fish free for all.
     */
    static boolean counts(boolean helped, int lines) {
        return helped || lines == 1;
    }

    int needed() {
        return giant.rounds + (anglers - 1) * MORE;
    }

    int won() {
        return won;
    }

    /** Chances that are left, over all anglers. */
    int chances() {
        return CHANCES * anglers - lost;
    }

    /** What is left of its strength, from 1 to 0. */
    double strength() {
        return 1 - won / (double) needed();
    }

    Score win() {
        won++;
        return won >= needed() ? Score.TIRED : Score.GOES_ON;
    }

    Score lose() {
        won = Math.max(0, won - 1);
        lost++;
        return chances() <= 0 ? Score.AWAY : Score.GOES_ON;
    }
}
