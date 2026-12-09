package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * How the crate wheel spins: which reward sits in each field of the ring, where the pointer stops
 * and how long it waits before every step (fast at first, slower and slower at the end). The
 * reward is drawn before the spin; the wheel only shows it.
 *
 * @param fields rewards around the ring, clockwise from the top left corner
 * @param stop field the pointer stops on, holding the won reward
 * @param delays ticks to wait before each step; one step per entry, the last one lands on stop
 */
record WheelPlan(List<CrateReward> fields, int stop, List<Integer> delays) {

    /** Full turns before the wheel starts to land. */
    static final int LAPS = 2;
    /** Ticks per step at the start and at the very end. */
    static final int FASTEST = 1;

    static final int SLOWEST = 9;

    WheelPlan {
        fields = List.copyOf(fields);
        delays = List.copyOf(delays);
    }

    /** Steps the pointer makes, starting from field 0. */
    int steps() {
        return delays.size();
    }

    /** Field the pointer is on after {@code step} steps (0 = before the first step). */
    int fieldAfter(int step) {
        return step % fields.size();
    }

    /**
     * Lays out the ring with the crate's rewards in turn and picks a field holding {@code won}. If
     * the ring is too small to hold every reward and {@code won} did not fit, it replaces a random
     * field.
     */
    static WheelPlan plan(Crate crate, CrateReward won, int size, RandomGenerator random) {
        if (size <= 0) {
            throw new IllegalArgumentException("Wheel needs fields");
        }
        List<Crate.Entry> rewards = crate.rewards();
        List<CrateReward> fields = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            fields.add(rewards.get(i % rewards.size()).reward());
        }
        List<Integer> holding = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            if (fields.get(i).equals(won)) {
                holding.add(i);
            }
        }
        int stop;
        if (holding.isEmpty()) {
            stop = random.nextInt(size);
            fields.set(stop, won);
        } else {
            stop = holding.get(random.nextInt(holding.size()));
        }
        return new WheelPlan(fields, stop, delays(LAPS * size + stop));
    }

    /** Waits for {@code steps} steps: growing with the cube of progress, so the end is slow. */
    static List<Integer> delays(int steps) {
        List<Integer> delays = new ArrayList<>(steps);
        for (int i = 1; i <= steps; i++) {
            double progress = (double) i / steps;
            delays.add(FASTEST + (int) Math.round((SLOWEST - FASTEST) * progress * progress * progress));
        }
        return delays;
    }
}
