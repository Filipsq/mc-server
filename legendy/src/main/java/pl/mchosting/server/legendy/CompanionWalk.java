package pl.mchosting.server.legendy;

/**
 * How a companion on the ground gets to its place (Fiq 2026-12-23: "tak jak człowiek się obraca, to one tak dziwnie
 * chodzą"): front first, round its owner instead of through them, and out of the way when they walk towards it. Pure,
 * no Bukkit; everything is flat, one step is one 5-tick frame.
 */
final class CompanionWalk {
    /** How far the middle of an ordinary companion stays from its owner. */
    static final double CLEAR = 1.9;

    /** For how many frames ahead a companion keeps out of the way its owner walks. */
    private static final double AHEAD = 3;

    /** Degrees a bird turns in one frame at most: half a turn takes one second. */
    static final float TURN = 45;

    /** How far away its place must be before it sets out at all, and how far before it does not wait to notice. */
    private static final double SETS_OUT = .23, FAR = 3;

    /** From this distance to its place on it is left behind. */
    private static final double LEFT = 5;

    /** The furthest one companion moves another aside in a frame. */
    private static final double PUSH = .35;

    /** One that stands does not mind it when others come this little too close. */
    private static final double NARROW = .12;

    /** How fast it steps out of the way, in blocks a frame. */
    private static final double HASTE = 1.7;

    /**
     * One step.
     *
     * @param yaw where it looks now
     * @param legs how far its legs go: also a turn on the spot takes a few steps
     */
    record Step(double x, double z, float yaw, double moved, double legs) {}

    /**
     * The next step of a companion at (x, z) that looks along {@code yaw} and wants to get to (goalX, goalZ).
     *
     * @param ownerX where its owner is
     * @param paceX how far the owner walked in the last frame
     * @param clear how far it stays from its owner
     * @param side 1 or -1: which way it goes when both are equally good
     * @param build how it carries its weight
     * @param speed how far it went in the last frame: it takes a moment to get going
     */
    static Step step(
            double x,
            double z,
            float yaw,
            double goalX,
            double goalZ,
            double ownerX,
            double ownerZ,
            double paceX,
            double paceZ,
            double clear,
            int side,
            CompanionBuild build,
            double speed) {
        double[] out = aside(x, z, ownerX, ownerZ, paceX, paceZ, clear, side);
        if (out != null && speed == 0 && Math.hypot(out[0] - x, out[1] - z) < NARROW) out = null;
        double[] goal = out != null ? out : aside(goalX, goalZ, ownerX, ownerZ, paceX, paceZ, clear, side);
        if (goal == null) goal = new double[] {goalX, goalZ};
        double distance = Math.hypot(goal[0] - x, goal[1] - z);
        double hurry = hurry(distance);
        double step = out != null
                ? Math.min(distance, HASTE)
                : Math.min(CompanionFollow.step(distance, false), speed + build.haste() * hurry);
        if (step < 1e-6) return new Step(x, z, yaw, 0, 0);
        double[] way = out != null
                ? new double[] {(goal[0] - x) / distance, (goal[1] - z) / distance}
                : around(x, z, goal[0], goal[1], ownerX, ownerZ, clear, side);
        float wanted = Facing.yaw(way[0], way[1]);
        // A tiny correction is no reason to turn round.
        float turned = distance < .6 ? yaw : Facing.turn(yaw, wanted, (float) Math.min(90, build.turn() * hurry));
        // It turns first and walks then: nobody walks sideways. Out of the way it hurries all the same.
        if (distance >= .6) step *= Math.max(out != null ? .6 : 0, straight(turned, wanted));
        double legs = Math.max(step, Math.abs(Facing.delta(yaw, turned)) / 90);
        return new Step(x + way[0] * step, z + way[1] * step, turned, step, legs);
    }

    /** How much faster than its build it turns and gets going when its owner leaves it behind: 1 near them, 3 at most. */
    static double hurry(double distance) {
        return Math.clamp(1 + (distance - LEFT) / 3, 1, 3);
    }

    /** How much room a companion of this width keeps from the others; big ones let them come a little under their wings. */
    static double radius(double width) {
        return Math.clamp(width * .4, .5, 1.3);
    }

    /** Whether one that rests would set out for a place this far away, had it not yet to notice. */
    static boolean waits(double distance) {
        return distance >= SETS_OUT && distance < FAR;
    }

    /**
     * The step to the side that keeps a companion off the others, or null when none is too close.
     *
     * @param others {x, z, radius} of each of them
     */
    static double[] apart(double x, double z, double radius, java.util.List<double[]> others) {
        double pushX = 0, pushZ = 0;
        for (double[] other : others) {
            double dx = x - other[0], dz = z - other[1], off = Math.hypot(dx, dz), need = radius + other[2];
            if (off >= need || off < 1e-6) continue;
            double by = Math.min(PUSH, (need - off) / 2);
            pushX += dx / off * by;
            pushZ += dz / off * by;
        }
        return pushX == 0 && pushZ == 0 ? null : new double[] {pushX, pushZ};
    }

    /**
     * The spot near (x, z) with nobody else on it. A place somebody else already stands on is no place to go to: one
     * would walk towards it and be pushed back for ever.
     *
     * @param others {x, z, radius} of each of them
     */
    static double[] free(double x, double z, double radius, java.util.List<double[]> others) {
        double[] spot = {x, z};
        for (int round = 0; round < 8; round++) {
            double[] nearest = null;
            double most = 1e-6;
            for (double[] other : others) {
                double under = radius + other[2] - Math.hypot(spot[0] - other[0], spot[1] - other[1]);
                if (under > most) {
                    most = under;
                    nearest = other;
                }
            }
            if (nearest == null) break;
            double dx = spot[0] - nearest[0], dz = spot[1] - nearest[1], off = Math.hypot(dx, dz);
            if (off < 1e-6) dx = off = 1;
            spot[0] += dx / off * most;
            spot[1] += dz / off * most;
        }
        return spot;
    }

    /**
     * Where one goes that stands at (x, z) and has its place at (goalX, goalZ). When somebody is on that place it stays
     * where it is, or makes room there when it is too close to somebody.
     */
    static double[] settle(
            double x, double z, double goalX, double goalZ, double radius, java.util.List<double[]> others) {
        double[] spot = free(goalX, goalZ, radius, others);
        boolean taken = Math.hypot(spot[0] - goalX, spot[1] - goalZ) > NARROW;
        if (!taken) return spot;
        return apart(x, z, radius - NARROW, others) == null ? new double[] {x, z} : free(x, z, radius, others);
    }

    /**
     * Whether the others are in the way so that a step brings one no nearer to its place: then it stays where it is.
     *
     * @param nextX where the step ends, after the others moved it aside
     */
    static boolean stuck(
            double x,
            double z,
            double nextX,
            double nextZ,
            double goalX,
            double goalZ,
            double radius,
            java.util.List<double[]> others) {
        return Math.hypot(goalX - nextX, goalZ - nextZ) > Math.hypot(goalX - x, goalZ - z) - .15
                && apart(x, z, radius - NARROW, others) == null;
    }

    /** How much of its pace a companion has that looks along {@code yaw} and wants to go along {@code way}: .1 to 1. */
    static double straight(float yaw, float way) {
        double ahead = Math.max(0, Math.cos(Math.toRadians(Facing.delta(yaw, way))));
        return Math.max(.1, ahead * ahead);
    }

    /**
     * Where something at (x, z) has to go so as not to be in the way of the owner, who walks on for a few frames;
     * null when it is not in the way.
     */
    private static double[] aside(
            double x, double z, double ownerX, double ownerZ, double paceX, double paceZ, double clear, int side) {
        double lengthX = paceX * AHEAD, lengthZ = paceZ * AHEAD;
        double length = lengthX * lengthX + lengthZ * lengthZ;
        double along = length < 1e-6 ? 0 : Math.clamp(((x - ownerX) * lengthX + (z - ownerZ) * lengthZ) / length, 0, 1);
        double nearX = ownerX + lengthX * along, nearZ = ownerZ + lengthZ * along;
        double dx = x - nearX, dz = z - nearZ, off = Math.hypot(dx, dz);
        if (off >= clear - 1e-6) return null;
        // Straight in the way, or at the very end of it: to the side, never on along it.
        if (length >= 1e-6 && (along > 0 || off < 1e-3)) {
            double whole = Math.sqrt(length), rightX = -lengthZ / whole, rightZ = lengthX / whole;
            double right = (x - ownerX) * rightX + (z - ownerZ) * rightZ;
            double by = (Math.abs(right) < 1e-3 ? side : Math.signum(right)) * clear - right;
            return new double[] {x + rightX * by, z + rightZ * by};
        }
        if (off < 1e-3) return new double[] {nearX + side * clear, nearZ};
        return new double[] {nearX + dx / off * clear, nearZ + dz / off * clear};
    }

    /** The direction (unit) from (x, z) to the goal that goes round the circle of {@code clear} around the owner. */
    static double[] around(
            double x, double z, double goalX, double goalZ, double ownerX, double ownerZ, double clear, int side) {
        double dx = goalX - x, dz = goalZ - z, distance = Math.hypot(dx, dz);
        if (distance < 1e-9) return new double[] {0, 0};
        dx /= distance;
        dz /= distance;
        double toX = ownerX - x, toZ = ownerZ - z, far = Math.hypot(toX, toZ);
        double along = toX * dx + toZ * dz, cross = toX * dz - toZ * dx;
        if (far < 1e-6 || along <= 0 || along >= distance || Math.abs(cross) >= clear) return new double[] {dx, dz};
        // Along the tangent of the circle, on the side of the owner the goal is on.
        double by = Math.asin(Math.min(1, clear / far)) * (Math.abs(cross) < 1e-3 ? side : Math.signum(cross));
        double cos = Math.cos(by), sin = Math.sin(by);
        return new double[] {(toX * cos - toZ * sin) / far, (toX * sin + toZ * cos) / far};
    }

    private CompanionWalk() {}
}
