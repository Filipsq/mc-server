package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.List;
import pl.mchosting.server.legendy.rig.Stance.Foot;

/**
 * Four or six feet that stand on the floor and not under the body: each stays where it has come down until the body has
 * gone too far from it. Half of them always stand while the others swing to where they are needed next: on six legs the
 * first and the last one of a side with the middle one of the other side, on four legs the two across from each other.
 * Spots are in blocks, in the arena. Pure logic, no Bukkit.
 */
final class PlantedFeet {
    /** Ticks a foot swings: when he takes his time, and when he runs. */
    private static final int SLOW = 6, QUICK = 3;
    /** Blocks the body goes while a foot stands. */
    private static final double STRIDE = 1.7;
    /** A foot that is farther than this from where it should be takes a step, and one that is much farther away slides. */
    private static final double LAZY = .35, STRETCH = 2.6;
    /** No foot is set down farther ahead of where it should be than this. */
    private static final double REACHES = 2.4;
    /** Whoever goes farther than this in a tick has not walked there. */
    private static final double LEAP = 3;

    /** One foot. */
    private static final class Leg {
        /** Where it stands as a rule, seen from his middle: to his right side and ahead; and which way the knee looks. */
        private final double aside, ahead, knee;
        /** With which others it swings: 0 or 1. */
        private final int group;

        private double x, z, high, fromX, fromZ;
        /** Ticks it has swung already, and how many it takes; it stands when that is 0. */
        private int swung, takes;

        private Leg(double aside, double ahead, double knee, int group) {
            this.aside = aside;
            this.ahead = ahead;
            this.knee = knee;
            this.group = group;
        }

        private double restX(double px, double yaw) {
            return px + aside * Math.cos(yaw) + ahead * Math.sin(yaw);
        }

        private double restZ(double pz, double yaw) {
            return pz - aside * Math.sin(yaw) + ahead * Math.cos(yaw);
        }
    }

    /** The feet, pair after pair from behind to the front, of each pair the right one first. */
    private final List<Leg> legs = new ArrayList<>();

    private final double units;
    /** How high a foot is lifted, in blocks. */
    private final double lift;

    private double lastX, lastZ, lastYaw;
    /** How fast he goes and turns, a little smoothed. */
    private double goesX, goesZ, turns;

    private final List<double[]> trod = new ArrayList<>();

    /**
     * @param units units of his model to a block
     * @param lift how high a foot is lifted, in blocks
     * @param rest for each pair: units to the side and ahead of his middle, and which way its knees look
     */
    PlantedFeet(double units, double lift, double[][] rest) {
        this.units = units;
        this.lift = lift;
        for (int pair = 0; pair < rest.length; pair++)
            for (int side = 1; side >= -1; side -= 2)
                legs.add(new Leg(
                        side * rest[pair][0] / units,
                        rest[pair][1] / units,
                        side * rest[pair][2],
                        (pair + (side > 0 ? 0 : 1)) % 2));
    }

    /** All of them stand where they should, as if he had always been here. */
    void plant(double x, double z, double yaw) {
        for (Leg leg : legs) {
            leg.x = leg.restX(x, yaw);
            leg.z = leg.restZ(z, yaw);
            leg.high = 0;
            leg.takes = 0;
        }
        lastX = x;
        lastZ = z;
        lastYaw = yaw;
        goesX = goesZ = turns = 0;
        trod.clear();
    }

    /** One tick: his middle is there now, and he looks that way. */
    void walk(double x, double z, double yaw) {
        double dx = x - lastX, dz = z - lastZ, turn = Math.IEEEremainder(yaw - lastYaw, 2 * Math.PI);
        if (Math.hypot(dx, dz) > LEAP) {
            plant(x, z, yaw);
            return;
        }
        lastX = x;
        lastZ = z;
        lastYaw = yaw;
        goesX += (dx - goesX) * .5;
        goesZ += (dz - goesZ) * .5;
        turns += (turn - turns) * .5;
        trod.clear();
        for (Leg leg : legs) {
            if (leg.takes > 0) swings(leg, x, z, yaw);
            else drags(leg, x, z, yaw);
        }
        if (legs.stream().anyMatch(leg -> leg.takes > 0)) return;
        double first = lag(0, x, z, yaw), second = lag(1, x, z, yaw);
        if (Math.max(first, second) < LAZY) return;
        int group = first >= second ? 0 : 1;
        double fast = 0;
        for (Leg leg : legs) if (leg.group == group) fast = Math.max(fast, fast(leg, x, z, yaw));
        int takes = Math.clamp(Math.round(STRIDE / Math.max(.01, fast)), QUICK, SLOW);
        for (Leg leg : legs) {
            if (leg.group != group) continue;
            leg.fromX = leg.x;
            leg.fromZ = leg.z;
            leg.swung = 0;
            leg.takes = takes;
        }
    }

    /** How fast the place moves over the floor where this foot should stand. */
    private double fast(Leg leg, double x, double z, double yaw) {
        return Math.hypot(goesX + turns * (leg.restZ(z, yaw) - z), goesZ - turns * (leg.restX(x, yaw) - x));
    }

    /** It swings to where the body will be in the middle of the time for which it is going to stand. */
    private void swings(Leg leg, double x, double z, double yaw) {
        leg.swung++;
        double restX = leg.restX(x, yaw), restZ = leg.restZ(z, yaw);
        double wayX = goesX + turns * (restZ - z), wayZ = goesZ - turns * (restX - x);
        double ahead =
                Math.min(leg.takes - leg.swung + leg.takes * .5, REACHES / Math.max(1e-6, Math.hypot(wayX, wayZ)));
        double toX = restX + ahead * wayX, toZ = restZ + ahead * wayZ;
        double k = (double) leg.swung / leg.takes, glide = k * k * (3 - 2 * k);
        leg.x = leg.fromX + (toX - leg.fromX) * glide;
        leg.z = leg.fromZ + (toZ - leg.fromZ) * glide;
        double far = Math.hypot(toX - leg.fromX, toZ - leg.fromZ);
        leg.high = lift * Math.min(1, .35 + far * .5) * Math.sin(Math.PI * k);
        if (leg.swung < leg.takes) return;
        leg.takes = 0;
        leg.high = 0;
        trod.add(new double[] {leg.x, leg.z});
    }

    /** It stands, unless the body tears it away. */
    private void drags(Leg leg, double x, double z, double yaw) {
        double dx = leg.x - leg.restX(x, yaw), dz = leg.z - leg.restZ(z, yaw), far = Math.hypot(dx, dz);
        if (far <= STRETCH) return;
        leg.x -= dx * (1 - STRETCH / far);
        leg.z -= dz * (1 - STRETCH / far);
    }

    /** How far the feet of a group are behind the body, the worst of them. */
    private double lag(int group, double x, double z, double yaw) {
        double worst = 0;
        for (Leg leg : legs) {
            if (leg.group != group) continue;
            double dx = leg.restX(x, yaw) - leg.x, dz = leg.restZ(z, yaw) - leg.z;
            double vx = goesX + turns * (leg.restZ(z, yaw) - z), vz = goesZ - turns * (leg.restX(x, yaw) - x);
            double fast = Math.hypot(vx, vz);
            worst = Math.max(worst, fast < .04 ? Math.hypot(dx, dz) : (dx * vx + dz * vz) / fast);
        }
        return worst;
    }

    /** Where feet have come down in this tick. */
    List<double[]> trod() {
        return trod;
    }

    /** How many of them stand. */
    int standing() {
        return (int) legs.stream().filter(leg -> leg.takes == 0).count();
    }

    /** How far the swing under way has come, 0 to 1. */
    double swing() {
        return legs.stream()
                .filter(leg -> leg.takes > 0)
                .mapToDouble(leg -> (double) leg.swung / leg.takes)
                .findFirst()
                .orElse(0);
    }

    double x(int foot) {
        return legs.get(foot).x;
    }

    double z(int foot) {
        return legs.get(foot).z;
    }

    /** How high it is over the floor. */
    double high(int foot) {
        return legs.get(foot).high;
    }

    /**
     * A foot as the rig wants it, seen from him.
     *
     * @param y how high his feet are drawn, and {@code floor} how high the floor is under this one, in blocks
     * @param ankle units from the floor to its joint
     */
    Foot seen(int foot, double x, double y, double z, double yaw, double floor, double ankle) {
        Leg leg = legs.get(foot);
        double dx = leg.x - x, dz = leg.z - z, sin = Math.sin(yaw), cos = Math.cos(yaw);
        return new Foot(
                (float) ((dx * cos - dz * sin) * units),
                (float) ((floor + leg.high - y) * units + ankle),
                (float) ((dx * sin + dz * cos) * units),
                0,
                (float) leg.knee);
    }
}
