package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * The strip of rewards that runs from right to left over a crate on the square, like a case
 * opening: a long row of the crate's rewards (drawn by their weights, so common ones show up more
 * often), fast at first, slower and slower, landing on the won reward. The reward is drawn before
 * the roll; the strip only shows it.
 *
 * @param cards rewards of the strip, left to right; card 0 is in the middle when the roll starts
 * @param stop the card holding the won reward
 * @param landing where the middle of the strip ends, in cards: near {@code stop}, a little off
 *     the centre of the card so it does not look planned
 * @param ticks how long the roll runs
 */
record RollPlan(List<CrateReward> cards, int stop, double landing, int ticks) {

    /** Cards that pass the middle before the won one. */
    static final int CARDS_BEFORE = 18;
    /** Cards after the won one, so the strip is full to the right when it stops. */
    static final int CARDS_AFTER = 5;

    static final int TICKS = CrateAnimation.SLAM;
    /** The middle stops at most this far (in cards) from the centre of the won card. */
    static final double MAX_OFF_CENTRE = 0.3;

    RollPlan {
        cards = List.copyOf(cards);
        if (stop < 0 || stop >= cards.size() || ticks <= 0) {
            throw new IllegalArgumentException("Bad roll plan");
        }
    }

    static RollPlan plan(Crate crate, CrateReward won, RandomGenerator random) {
        List<CrateReward> cards = new ArrayList<>();
        for (int i = 0; i < CARDS_BEFORE + 1 + CARDS_AFTER; i++) {
            cards.add(crate.roll(random).reward());
        }
        cards.set(CARDS_BEFORE, won);
        double off = (random.nextDouble() * 2 - 1) * MAX_OFF_CENTRE;
        return new RollPlan(cards, CARDS_BEFORE, CARDS_BEFORE + off, TICKS);
    }

    /** Where the middle of the strip is after {@code tick} ticks, in cards: fast first, then slow. */
    double position(int tick) {
        double t = Math.clamp((double) tick / ticks, 0.0, 1.0);
        double left = 1 - t;
        return landing * (1 - left * left * left * left);
    }

    /** The card in the middle after {@code tick} ticks. */
    int middleCard(int tick) {
        return Math.clamp(Math.round(position(tick)), 0, cards.size() - 1);
    }

    boolean done(int tick) {
        return tick >= ticks;
    }
}
