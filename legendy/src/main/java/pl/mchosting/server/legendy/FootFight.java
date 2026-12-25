package pl.mchosting.server.legendy;

import java.util.List;
import java.util.random.RandomGenerator;

/**
 * What those fights have in common in which the boss goes about on the same floor as the party: where he is, which way
 * he looks, and that he never walks into the wall or into what stands in his {@link Lair}. Pure logic without Bukkit.
 *
 * @param <A> what this boss can do
 */
abstract class FootFight<A extends Enum<A> & DuelFight.Step> extends DuelFight<A> {
    /**
     * Something that stands in the lair.
     *
     * @param keeps how near he comes to its middle
     */
    record Pillar(double x, double z, double keeps) {}

    /** Longer than any act takes. */
    static final int NEVER = 100000;

    /** Where he is and which way he looks: 0 is south, a quarter turn east. */
    double x, z, faces;
    /** Where the act or the step under way began. */
    double fromX, fromZ, fromFaces;

    /** He does not come nearer than this to the wall. */
    private final double shy;

    private final List<Pillar> pillars;

    /**
     * @param shy how near he comes to the wall
     * @param startX where he waits for the party, which may be outside the open ground
     */
    FootFight(
            Lair lair,
            RandomGenerator random,
            boolean awakened,
            A enter,
            A watch,
            A stun,
            int entrance,
            double shy,
            List<Pillar> pillars,
            double startX,
            double startZ) {
        super(lair, random, awakened, enter, watch, stun, entrance);
        this.shy = shy;
        this.pillars = pillars;
        x = fromX = startX;
        z = fromZ = startZ;
    }

    /** From here on he goes and turns with {@link #glide}. */
    final void setsOut() {
        fromX = x;
        fromZ = z;
        fromFaces = faces;
    }

    final double far(Prey prey) {
        return Math.hypot(prey.x() - x, prey.z() - z);
    }

    /** Which way somebody is. */
    final double way(Prey prey) {
        return far(prey) < .1 ? faces : Math.atan2(prey.x() - x, prey.z() - z);
    }

    /** The shorter turn from one way to another, positive to the left. */
    static double between(double from, double to) {
        return Math.IEEEremainder(to - from, 2 * Math.PI);
    }

    final void turns(double goal, double fast) {
        faces += Math.clamp(between(faces, goal), -fast, fast);
    }

    /** Which way to go so as not to run into anything. */
    final double around(double goal) {
        return around(goal, 8);
    }

    /** Which way round he goes: 1 or -1. */
    private int circling = 1;

    /**
     * Sideways round whoever he looks at, and never with his back to them.
     *
     * @param keeps how far from them he likes to be
     */
    final void circles(double keeps, double pace) {
        Prey prey = prey();
        double way = way(prey), off = far(prey) - keeps;
        turns(way, .14);
        if (at == 1) circling = random.nextBoolean() ? 1 : -1;
        // The farther he is from where he likes to be, the more directly he goes there or back.
        double goal = way + circling * Math.PI / 2 * (1 - Math.clamp(off / 3, -1, 1));
        double fast = pace * (off > 3 ? 1.5 : 1), beforeX = x, beforeZ = z;
        moves(around(goal), fast, fast);
        // Whatever is in his way, he goes back the way he came.
        if (Math.hypot(x - beforeX, z - beforeZ) < .4 * fast) circling = -circling;
    }

    /** The same for somebody who goes only so far. */
    private double around(double goal, double ahead) {
        for (Pillar pillar : pillars) {
            double far = Math.hypot(pillar.x - x, pillar.z - z);
            if (far > ahead) continue;
            double off = between(Math.atan2(pillar.x - x, pillar.z - z), goal);
            double half = Math.asin(Math.min(1, pillar.keeps / far));
            if (Math.abs(off) < half) return goal + (off < 0 ? -1 : 1) * (half - Math.abs(off));
        }
        return goal;
    }

    /** Goes so many blocks one way, or as near to that as he has room, but never much faster than {@code most}. */
    final void moves(double way, double step, double most) {
        double[] to = free(x + step * Math.sin(way), z + step * Math.cos(way));
        double far = Math.hypot(to[0] - x, to[1] - z), k = far > 1.2 * most ? 1.2 * most / far : 1;
        x += (to[0] - x) * k;
        z += (to[1] - z) * k;
    }

    /** The nearest place where he has room to stand. */
    final double[] free(double px, double pz) {
        for (Pillar pillar : pillars) {
            double dx = px - pillar.x, dz = pz - pillar.z, far = Math.hypot(dx, dz);
            if (far >= pillar.keeps) continue;
            if (far < .05) {
                dx = -pillar.x;
                dz = -pillar.z;
                far = Math.hypot(dx, dz);
            }
            px = pillar.x + dx / far * pillar.keeps;
            pz = pillar.z + dz / far * pillar.keeps;
        }
        return lair.within(px, pz, shy);
    }

    /** He is on his way from where the act began to somewhere, and turns meanwhile. */
    final void glide(int from, int to, double goalX, double goalZ, double goalFaces) {
        if (at < from || at > to) return;
        double k = (at - from) / (double) (to - from);
        x = fromX + (goalX - fromX) * k;
        z = fromZ + (goalZ - fromZ) * k;
        faces = fromFaces + between(fromFaces, goalFaces) * Math.min(1, 1.4 * k);
    }

    /** Like {@link #glide}, but round whatever stands in his way. */
    final void rounds(int from, int to, double goalX, double goalZ, double goalFaces) {
        if (at <= from || at > to) return;
        double far = Math.hypot(goalX - x, goalZ - z), step = far / (to - at + 1);
        if (far > 1e-6) moves(around(Math.atan2(goalX - x, goalZ - z), far), step, step);
        double k = (at - from) / (double) (to - from);
        faces = fromFaces + between(fromFaces, goalFaces) * Math.min(1, 1.4 * k);
    }

    /** How many blocks it is from a spot, going one way, until the wall is only {@code left} blocks away. */
    final double room(double px, double pz, double wayX, double wayZ, double left) {
        // Backwards from far outside: the spot itself may be too near to the wall behind it.
        double far = 4 * lair.side;
        for (int i = 0; i < 400 && far > 0; i++) {
            double over = lair.wall(px + far * wayX, pz + far * wayZ) + left;
            if (over < 1e-6) return far;
            far -= over;
        }
        return Math.max(0, far);
    }
}
