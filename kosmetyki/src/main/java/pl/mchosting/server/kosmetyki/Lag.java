package pl.mchosting.server.kosmetyki;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * How far the body of a player is, in somebody's game, from the place where the server has it at the same moment. A
 * particle stays where the server sends it, so on somebody who runs it has to be sent there. In blocks, plain maths.
 */
final class Lag {

    /** The others see a player where the server had them this many ticks ago: their games glide to what they hear of. */
    private static final int BEHIND = 3;

    private static final double MS_IN_A_TICK = 50;

    /** The furthest the player's own steps are guessed, in ticks: with a longer way they could be anywhere. */
    private static final double FURTHEST = 4;

    /**
     * A ring around a player stays behind when they run out of it. Sent this many ticks early they have it around them
     * for as long as it is bright.
     */
    static final int AROUND = 3;

    private final Deque<AuraPattern.Offset> steps = new ArrayDeque<>();

    /** One tick later. @param step how far the server saw the player move in it */
    void tick(AuraPattern.Offset step) {
        steps.addLast(step);
        if (steps.size() > BEHIND) {
            steps.removeFirst();
        }
    }

    /** The player is somewhere else all of a sudden, and nobody saw them on the way. */
    void jump() {
        steps.clear();
    }

    /**
     * For everybody else: the body has yet to get where the server has it.
     *
     * @param early 0 for where the body is now, or how many ticks from now it will be there
     */
    AuraPattern.Offset others(int early) {
        return way((early - BEHIND) / (double) BEHIND);
    }

    /**
     * For the player: their steps are on the way to the server while a particle is on the way to them.
     *
     * @param ping how long a word takes to the player's game and back, in milliseconds
     * @param early like that of {@link #others(int)}
     */
    AuraPattern.Offset own(int ping, int early) {
        return way(Math.min(FURTHEST, ping / MS_IN_A_TICK + early) / BEHIND);
    }

    /** The last steps together, this many times. */
    private AuraPattern.Offset way(double times) {
        double x = 0;
        double y = 0;
        double z = 0;
        for (AuraPattern.Offset step : steps) {
            x += step.x();
            y += step.y();
            z += step.z();
        }
        return new AuraPattern.Offset(x * times, y * times, z * times);
    }
}
