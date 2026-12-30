package pl.mchosting.server.lowisko;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Random;

/**
 * A pair of hands for {@link Tussle}: they see the fish late, aim a little beside it and look away now and then; and they find the
 * keys of a jerk or the way for the mouse sooner or later, and sometimes the wrong one.
 */
final class TussleSim {

    /**
     * How somebody fights.
     *
     * @param late ticks from what the fish does to what the thumb does about it, with the way through the net
     * @param aims how far off they are with that, as a part of the bar
     * @param ahead for how many ticks they know where their field will be
     * @param away percent of seconds in which they begin to look somewhere else
     * @param react ticks from the first key on the screen to the finger on it
     * @param shaky how far off that is
     * @param beat ticks from one key to the next
     * @param wrong percent of wrong keys
     * @param dreams percent of jerks that are not seen at all
     * @param reads how far they trust the fish when it turns its head: the part of its usual way that they go at once, see {@link Eyes}
     */
    record Hands(
            int late,
            double aims,
            double ahead,
            int away,
            double react,
            double shaky,
            double beat,
            int wrong,
            int dreams,
            double reads) {}

    static final Hands USUAL = new Hands(11, 0.045, 4, 4, 9.5, 2.3, 6.5, 5, 3, 0);
    static final Hands CLUMSY = new Hands(14, 0.07, 1, 12, 14, 4.2, 10, 12, 10, 0);
    static final Hands SKILLED = new Hands(8, 0.02, 6, 0, 6, 1.3, 4.5, 1, 0, 0);

    /** As quick as they are, and they know from its head where the fish swims before it does: nobody plays better than that. */
    static final Hands MASTER = new Hands(8, 0.02, 6, 0, 6, 1.3, 4.5, 1, 0, 1);

    /** Where somebody thinks that the fish is, or will be in a moment. */
    static final class Eyes {

        private final double reads;

        /** Where it was when it turned its head, and how far it usually swims from there. */
        private double from;

        private double usual = 0.35;
        private boolean goes;

        Eyes(Hands hands) {
            this.reads = hands.reads;
        }

        double fish(Reel reel) {
            int heads = reel.heads();
            double fish = reel.fish();
            if (heads == 0) {
                if (goes) {
                    usual += (Math.abs(fish - from) - usual) * 0.3;
                    goes = false;
                }
                return fish;
            }
            if (!goes) {
                goes = true;
                from = fish;
            }
            return Math.abs(fish - from) < usual * reads ? Math.clamp(from + heads * usual * reads, 0.04, 0.96) : fish;
        }
    }

    /** Ticks that everything needs from the server to the eyes and from the hands back. */
    static final int LATE = 2;

    /** So long somebody looks away. */
    private static final int AWAY = 14;

    /** Ticks until somebody tries again whose order still waits for them, see {@link Tussle#stands}. */
    private static final int AGAIN = 45;

    private static final List<Order> KEYS = List.of(Order.LEFT, Order.RIGHT, Order.UP, Order.DOWN);
    private static final List<Order> SWINGS =
            List.of(Order.SWING_LEFT, Order.SWING_RIGHT, Order.SWING_UP, Order.SWING_DOWN);

    /** Ticks from the hand that begins to move the mouse to a swing that counts, see {@link Wrist}. */
    private static final int SWEEPS = 3;

    private final Hands hands;
    private final Eyes eyes;
    private final Random random;
    private final Deque<Boolean> thumb = new ArrayDeque<>();

    private double field;
    private int away;
    private boolean held;

    /** Of the jerk that is on now: its number, the key they are at, and the tick in which they press it. */
    private int jerk;

    private int key;
    private int waited;
    private double at;
    private boolean dreams;

    /** Ticks of the whole fight. */
    int ticks;

    TussleSim(Hands hands, Random random) {
        this.hands = hands;
        this.eyes = new Eyes(hands);
        this.random = random;
        for (int i = 0; i < hands.late; i++) {
            thumb.add(false);
        }
    }

    /** Fights to the end. */
    Tussle.State fight(Tussle tussle) {
        while (tussle.state() == Tussle.State.FIGHTING && ticks < 6000) {
            step(tussle);
        }
        return tussle.state();
    }

    void step(Tussle tussle) {
        tussle.tick(hand(tussle));
        ticks++;
    }

    private Tussle.Hand hand(Tussle tussle) {
        return switch (tussle.phase()) {
            case OPENS, ANSWERS -> thumb(false);
            case HOLDS -> holds(tussle);
            case JERKS -> jerks(tussle);
            case LANDS -> lands(tussle);
        };
    }

    /** The thumb does what the eyes have told it a while ago. */
    private Tussle.Hand thumb(boolean wants, Order... pressed) {
        thumb.add(wants);
        held = thumb.remove();
        return new Tussle.Hand(held, false, List.of(pressed), false, LATE);
    }

    private Tussle.Hand holds(Tussle tussle) {
        Reel reel = tussle.reel();
        double way = reel.field() - field;
        field = reel.field();
        if (away > 0) {
            away--;
        } else if (ticks % 20 == 0 && random.nextInt(100) < hands.away) {
            away = AWAY;
        }
        boolean wants = eyes.fish(reel)
                > reel.field() + reel.width() / 2 + way * hands.ahead + random.nextGaussian() * hands.aims;
        Tussle.Hand hand = thumb(away > 0 ? thumb.peekLast() : wants);
        boolean pull = reel.inside() && tussle.yankable() && reel.progress() > 0.5;
        return new Tussle.Hand(hand.lifts(), false, List.of(), pull, LATE);
    }

    private Tussle.Hand jerks(Tussle tussle) {
        boolean mouse = tussle.order().swings();
        waited++;
        if (jerk != tussle.jerked() || tussle.stands() && waited > AGAIN) {
            jerk = tussle.jerked();
            key = 0;
            waited = 1;
            dreams = random.nextInt(100) < hands.dreams;
            at = LATE + Math.max(3, hands.react + random.nextGaussian() * hands.shaky) + (mouse ? SWEEPS : 0);
        }
        if (key != tussle.key()) {
            key = tussle.key();
            // The keys stand beside each other, but the next move of the mouse is seen only now.
            at = waited
                    + (mouse
                            ? LATE + Math.max(3, hands.react + random.nextGaussian() * hands.shaky) + SWEEPS
                            : Math.max(2, hands.beat + random.nextGaussian() * hands.shaky / 2));
        }
        if (dreams || waited < at) {
            return thumb(false);
        }
        Order wanted = tussle.keys().get(tussle.key());
        at = waited + hands.react;
        List<Order> all = mouse ? SWINGS : KEYS;
        return thumb(false, random.nextInt(100) < hands.wrong ? all.get(random.nextInt(all.size())) : wanted);
    }

    private Tussle.Hand lands(Tussle tussle) {
        return tussle.since() + 1 >= LATE + hands.react ? thumb(true, Order.LAND) : thumb(false);
    }
}
