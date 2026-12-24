package pl.mchosting.server.legendy;

import java.util.List;
import java.util.Random;

/**
 * The treasurer of a hall and his purse (Fiq 2026-12-24: "zawsze biegnie w kąt, niech biega po mapie i co każde 5 sekund
 * upuszcza część kasy, jak wyrzuci całość, to ucieka/znika"). He runs from one side of the hall to another, never into a
 * corner, turns away from whoever cuts him off, and loses a bag of crystals every few seconds. With an empty purse he runs
 * a moment longer and is gone.
 *
 * <p>Pure logic: spots are blocks from the middle of the hall, and one step is one frame of an expedition (five game
 * ticks). {@link Pack} moves the model and {@link Loot} keeps the bags that lie on the floor.
 */
final class Runaway {
    /** Bags in a full purse, and frames he runs before each of them falls (5 s). */
    static final int BAGS = 4, EVERY = 20;
    /** Frames he still runs with an empty purse before he vanishes. */
    static final int FAREWELL = 4;
    /** Blocks per frame: a player who sprints is faster than both, one who walks only catches him by cutting corners. */
    static final double RUN = .95, SPRINT = 1.2;
    /** A player this close makes him sprint, and turn round when the player stands in his way. */
    static final double SCARED = 5;

    /** How far from the middle he goes, as a part of the way to the wall: he keeps out of the corners. */
    private static final double NEAR = .35, FAR = .85;
    /** Spots he thinks about before he picks where to run, and frames before he may change his mind. */
    private static final int CHOICES = 24, RESOLVE = 4;
    /** Frames after which he picks another spot anyway, should something keep him from this one. */
    private static final int PATIENCE = 40;
    /** Turns away from the straight way he tries when something stands in it, in degrees. */
    private static final int[] TURNS = {0, 25, 50, 75, 100, 130, 160};

    /** The floor of a hall. */
    interface Floor {
        /** Whether an enemy can stand on a spot. */
        boolean free(double x, double z);
    }

    /** A spot of the floor, in blocks from its middle. */
    record Spot(double x, double z) {
        double to(Spot other) {
            return Math.hypot(other.x - x, other.z - z);
        }
    }

    private final Random random;
    private int bags = BAGS, ran, empty, chosen;
    private Spot goal;
    /** Where he is heading, one block long, or nothing before his first step. */
    private double headX, headZ;
    /** Which way round he goes about an obstacle; he keeps to it, so that he does not dither in front of it. */
    private int side = 1;

    Runaway(Random random) {
        this.random = random;
    }

    /** Bags he still carries. */
    int bags() {
        return bags;
    }

    /** Counts one frame of running. Returns whether a bag falls in it. */
    boolean drops() {
        if (bags == 0) {
            empty++;
            return false;
        }
        if (++ran % EVERY != 0) return false;
        bags--;
        return true;
    }

    /** Whether he has thrown everything away and it is time to vanish. */
    boolean gone() {
        return empty >= FAREWELL;
    }

    /**
     * One frame of running.
     *
     * @param at where he stands
     * @param hunters the players he runs from
     * @param halfX half the size of the hall from east to west
     * @param halfZ half its size from north to south
     * @return where he stands after it; the same spot only when there is no way out at all
     */
    Spot run(Spot at, List<Spot> hunters, double halfX, double halfZ, Floor floor) {
        chosen++;
        boolean late = chosen > PATIENCE;
        if (goal == null || late || at.to(goal) < 1.5 || chosen >= RESOLVE && cutOff(at, hunters))
            choose(at, hunters, halfX, halfZ, floor);
        double speed = hunters.stream().anyMatch(h -> at.to(h) < SCARED) || bags == 0 ? SPRINT : RUN;
        double way = Math.max(.001, at.to(goal));
        double x = (goal.x - at.x) / way, z = (goal.z - at.z) / way;
        for (int turn : TURNS)
            for (int s : turn == 0 ? new int[] {side} : new int[] {side, -side}) {
                double a = Math.toRadians(turn * s), dx = x * Math.cos(a) - z * Math.sin(a);
                double dz = x * Math.sin(a) + z * Math.cos(a);
                Spot next = new Spot(at.x + dx * speed, at.z + dz * speed);
                // One look further ahead, so he goes round a pillar instead of along it.
                if (!floor.free(next.x, next.z) || !floor.free(next.x + dx * .6, next.z + dz * .6)) continue;
                side = s;
                headX = dx;
                headZ = dz;
                return next;
            }
        goal = null;
        return at;
    }

    /** Whether a player stands close in front of him. */
    private boolean cutOff(Spot at, List<Spot> hunters) {
        for (Spot h : hunters) {
            double d = at.to(h);
            if (d < SCARED && (h.x - at.x) * headX + (h.z - at.z) * headZ > .5 * d) return true;
        }
        return false;
    }

    /** Picks the next spot: far enough for a real run, past nobody, and rather ahead of him than back. */
    private void choose(Spot at, List<Spot> hunters, double halfX, double halfZ, Floor floor) {
        Spot best = null;
        double score = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < CHOICES; i++) {
            double a = 2 * Math.PI * (i + random.nextDouble()) / CHOICES;
            double r = NEAR + (FAR - NEAR) * random.nextDouble();
            Spot spot = new Spot(Math.cos(a) * r * halfX, Math.sin(a) * r * halfZ);
            if (!floor.free(spot.x, spot.z)) continue;
            double length = Math.max(.001, at.to(spot));
            double ahead = ((spot.x - at.x) * headX + (spot.z - at.z) * headZ) / length;
            double room = hunters.stream()
                    .mapToDouble(h -> distance(at, spot, h))
                    .min()
                    .orElse(8);
            double value = Math.min(room, 8) + .25 * Math.min(length, 16) + ahead;
            if (value > score) {
                best = spot;
                score = value;
            }
        }
        goal = best != null ? best : new Spot(0, 0);
        chosen = 0;
    }

    /** How close the way from one spot to another passes by a third. */
    private static double distance(Spot from, Spot to, Spot by) {
        double dx = to.x - from.x, dz = to.z - from.z, square = dx * dx + dz * dz;
        double t = square < .001 ? 0 : Math.clamp(((by.x - from.x) * dx + (by.z - from.z) * dz) / square, 0, 1);
        return Math.hypot(from.x + dx * t - by.x, from.z + dz * t - by.z);
    }
}
