package pl.mchosting.server.legendy;

import java.util.List;
import java.util.random.RandomGenerator;
import pl.mchosting.server.legendy.act.Gesture;

/**
 * When a companion that stands about does one of its {@link Gesture}s, and how much of it is to be seen: it comes and
 * goes gently, also when its player walks off in the middle of it. Pure, one step is one tick.
 */
final class CompanionMood {
    /** Ticks it takes to come and to go. */
    static final int COMES = 5, GOES = 7;

    /** Ticks it stands still before the first gesture, and between two of them. */
    static final int SOON = 50, LATER = 240, LEAST = 150, MOST = 420;

    /** Ticks between the beginnings of two gestures in one team. */
    static final int APART = 45;

    /** The companions of one player: they do not all begin at once. */
    static final class Company {
        private int quiet;

        /** Once a tick. */
        void tick() {
            if (quiet > 0) quiet--;
        }
    }

    private final List<Gesture> gestures;
    private final Company company;
    private final RandomGenerator random;

    private Gesture now, last;
    private int age, wait;
    private double share;
    private boolean leaves, walked;

    CompanionMood(List<Gesture> gestures, Company company, RandomGenerator random) {
        this.gestures = gestures;
        this.company = company;
        this.random = random;
        wait = random.nextInt(SOON, LATER);
    }

    /**
     * One tick.
     *
     * @param still whether it stands beside its player with nothing to do
     * @return whether a new gesture begins
     */
    boolean tick(boolean still) {
        if (now == null) {
            if (!still) {
                walked = true;
                return false;
            }
            if (walked) wait = random.nextInt(SOON, LATER);
            walked = false;
            if (wait > 0) wait--;
            if (wait > 0 || company.quiet > 0) return false;
            begin(pick());
            return true;
        }
        age = Math.min(age + 1, now.end());
        leaves |= !still || age >= now.end();
        share = Math.clamp(share + (leaves ? -1.0 / GOES : 1.0 / COMES), 0, 1);
        if (share == 0 && leaves) stop();
        return false;
    }

    /** Another one than the last time, when it has more than one, and rather one of its own than a plain one. */
    private Gesture pick() {
        Gesture next = another();
        return next.plain() ? another() : next;
    }

    private Gesture another() {
        Gesture next = gestures.get(random.nextInt(gestures.size()));
        while (next == last && gestures.size() > 1) next = gestures.get(random.nextInt(gestures.size()));
        return next;
    }

    void begin(Gesture gesture) {
        now = last = gesture;
        age = 0;
        share = 0;
        leaves = false;
        company.quiet = APART;
    }

    /** It is over at once: an attack begins, or it is made anew. */
    void stop() {
        now = null;
        share = 0;
        wait = random.nextInt(LEAST, MOST);
    }

    /** What it does by now, or null. */
    Gesture gesture() {
        return now;
    }

    /** The tick of the gesture. */
    int age() {
        return age;
    }

    /** Whether it goes on with it, or only comes back to rest. */
    boolean busy() {
        return now != null && !leaves;
    }

    /** How much of the gesture is to be seen: 0 it stands as always, 1 the gesture alone. */
    double share() {
        return share * share * (3 - 2 * share);
    }
}
