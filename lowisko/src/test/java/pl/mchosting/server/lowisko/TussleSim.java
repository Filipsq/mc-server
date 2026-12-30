package pl.mchosting.server.lowisko;

import java.util.Random;

/** A pair of hands for {@link Tussle}: they see an order late, answer it a little off and sometimes get it wrong. */
final class TussleSim {

    /**
     * How somebody fights.
     *
     * @param react ticks from the sign of an order to the first move of the hand
     * @param shaky how far off the moment is, in ticks
     * @param wrong percent of swings into a wrong direction
     * @param dreams percent of orders that are not seen at all
     * @param clicks ticks between two clicks of the reel
     */
    record Hands(double react, double shaky, int wrong, int dreams, double clicks) {}

    static final Hands USUAL = new Hands(8.5, 2.3, 5, 3, 3.4);
    static final Hands CLUMSY = new Hands(13, 4.2, 14, 12, 4);
    static final Hands SKILLED = new Hands(6, 1.3, 1, 0, 2.6);

    /** Ticks that everything needs from the server to the eyes and from the hands back. */
    static final int LATE = 2;

    /** Ticks until somebody tries again whose order still waits for them, see {@link Tussle#stands}. */
    private static final int AGAIN = 45;

    private final Hands hands;
    private final Random random;

    private int seen = -1;
    private int waited;
    private int asked;
    private int beat = -1;
    private double at;
    private double until;
    private boolean wrong;
    private boolean dreams;

    /** Ticks of the whole fight. */
    int ticks;

    TussleSim(Hands hands, Random random) {
        this.hands = hands;
        this.random = random;
    }

    /** Fights to the end. */
    Tussle.State fight(Tussle tussle) {
        while (tussle.state() == Tussle.State.FIGHTING && ticks < 4000) {
            step(tussle);
        }
        return tussle.state();
    }

    void step(Tussle tussle) {
        tussle.tick(hand(tussle));
        ticks++;
    }

    private double shaky() {
        return random.nextGaussian() * hands.shaky;
    }

    private Tussle.Hand hand(Tussle tussle) {
        if (tussle.phase() != Tussle.Phase.ASKS) {
            seen = -1;
            return rest(tussle);
        }
        // The coming tick; as long as time stands still for the fight, the hands have a clock of their own.
        waited = seen < 0 ? 1 : waited + 1;
        int now = tussle.stands() ? waited : tussle.since() + 1;
        if (seen < 0 || tussle.stands() && waited > AGAIN) {
            waited = 1;
            now = 1;
            seen = seen < 0 ? asked++ : seen;
            beat = -1;
            dreams = random.nextInt(100) < hands.dreams;
            wrong = random.nextInt(100) < hands.wrong;
            at = LATE + Math.max(3, hands.react + shaky());
            until = at + (Tussle.GOLD + tussle.golden()) / 2 * Tussle.FULL + shaky();
        }
        if (dreams) {
            return still();
        }
        Order order = tussle.order();
        return switch (order) {
            case LEFT, RIGHT, UP, DOWN -> {
                if (now < at || now > at + 3) {
                    yield still();
                }
                int way = wrong ? -1 : 1;
                yield new Tussle.Hand(order.x * way * 9.0, order.y * way * 7.0, false, false, false, LATE);
            }
            case HOLD -> new Tussle.Hand(0, 0, now >= at && now < until, false, false, LATE);
            case STRIKE -> {
                if (beat != tussle.beat()) {
                    beat = tussle.beat();
                    until = LATE + Tussle.RING + Tussle.BEAT * beat + shaky() * 0.75;
                }
                yield new Tussle.Hand(0, 0, false, now >= until && now < until + 1, false, LATE);
            }
            case REEL -> {
                boolean click = now >= at;
                if (click) {
                    at += hands.clicks * (0.8 + 0.4 * random.nextDouble());
                }
                yield new Tussle.Hand(0, 0, false, false, click, LATE);
            }
        };
    }

    /** Between two orders the hard pull comes when the fish still has something to lose. */
    private Tussle.Hand rest(Tussle tussle) {
        boolean pull = tussle.phase() == Tussle.Phase.RESTS && tussle.yankable() && tussle.strength() < 0.8;
        return new Tussle.Hand(0, 0, false, false, pull, LATE);
    }

    private static Tussle.Hand still() {
        return new Tussle.Hand(0, 0, false, false, false, LATE);
    }
}
