package pl.mchosting.server.lowisko;

import java.util.random.RandomGenerator;

/** How a big fish roams as a shadow: slow curves through its own waters, off land, shallows and wrecks. */
final class Swim {

    /** The highest sea floor it swims over. */
    private static final int DEEP = Sea.LEVEL - 9;

    /** Blocks from the middle of an island in which it never comes: there are piers and shallows. */
    private static final int SHORE = 74;

    /** Blocks it keeps from every wreck and rock. */
    private static final int WRECK = 15;

    /** Blocks it keeps from the edge of the map. */
    private static final int EDGE = 36;

    /** The tightest curve, in radians for every block. */
    private static final double CURVE = 0.11;

    /** A fish of the whirlpool swims in circles around it, between these distances from its middle. */
    private static final double INNER = 14;

    private static final double OUTER = 20;

    private final Giant giant;

    /** The whirlpool it swims around; null for a fish that goes where it wants. */
    private final Almanac.Spot leash;

    private final RandomGenerator random;
    double x;
    double z;

    /** In radians: 0 is south, a quarter turn is east. */
    double heading;

    private double homeX;
    private double homeZ;
    private double turn;
    private double wish;
    private double way;
    private int feel;

    private Swim(Giant giant, Almanac.Spot leash, double x, double z, RandomGenerator random) {
        this.giant = giant;
        this.leash = leash;
        this.random = random;
        this.x = homeX = x;
        this.z = homeZ = z;
        heading = random.nextDouble() * Math.PI * 2;
    }

    /** Somewhere in its waters. */
    static Swim anywhere(Giant giant, RandomGenerator random) {
        double x = Sea.ABYSS_X;
        double z = Sea.ABYSS_Z;
        for (int i = 0; i < 2000; i++) {
            if (giant.island == null) {
                x = random.nextDouble(Sea.WEST, Sea.EAST);
                z = random.nextDouble(Sea.NORTH, Sea.SOUTH);
            } else {
                double angle = random.nextDouble() * Math.PI * 2;
                double away = random.nextDouble(SHORE, Sea.WATERS);
                x = giant.island.x + Math.sin(angle) * away;
                z = giant.island.z + Math.cos(angle) * away;
            }
            if (free(giant, x, z)) {
                break;
            }
        }
        return new Swim(giant, null, x, z, random);
    }

    /** Around a whirlpool, for as long as it lives. */
    static Swim around(Giant giant, Almanac.Spot leash, double angle, RandomGenerator random) {
        double away = (INNER + OUTER) / 2;
        Swim swim =
                new Swim(giant, leash, leash.x() + Math.sin(angle) * away, leash.z() + Math.cos(angle) * away, random);
        swim.heading = angle + Math.PI / 2;
        return swim;
    }

    /** Whether it may be here: in its waters, or not too far from its whirlpool. */
    boolean free(double x, double z) {
        return leash == null
                ? free(giant, x, z)
                : Math.hypot(x - leash.x(), z - leash.z()) <= Almanac.REACH
                        && Sea.floor((int) Math.floor(x), (int) Math.floor(z)) <= Sea.LEVEL - 6;
    }

    /** Whether it swims there: deep water of its own, far from everything it could bump into. */
    static boolean free(Giant giant, double x, double z) {
        if (x < Sea.WEST + EDGE || x > Sea.EAST - EDGE || z < Sea.NORTH + EDGE || z > Sea.SOUTH - EDGE) {
            return false;
        }
        if (giant == Giant.LEWIATAN) {
            return Math.hypot(x - Sea.ABYSS_X, z - Sea.ABYSS_Z) < Sea.ABYSS - 8;
        }
        double away = Sea.zone(x, z).away(x, z);
        boolean mine = giant.island == null
                ? away > Sea.WATERS
                : Sea.zone(x, z) == giant.island && away > SHORE && away < Sea.WATERS;
        return mine
                && !Archipelago.busy(x, z, WRECK)
                && Sea.floor((int) Math.floor(x), (int) Math.floor(z)) <= DEEP
                && Sea.sights().stream().noneMatch(sight -> Math.hypot(sight.x() - x, sight.z() - z) < WRECK);
    }

    /** One tick further. */
    void glide(double speed) {
        if (leash != null) {
            circle(speed);
            return;
        }
        way -= speed;
        if (way <= 0) {
            way = random.nextDouble(10, 40);
            wish = (random.nextDouble() - 0.5) * CURVE;
        }
        // Looking around costs a little time and nothing changes in three ticks.
        if (feel-- <= 0) {
            feel = 3;
            double reach = 9 + giant.length;
            if (free(giant, x, z)) {
                homeX = x;
                homeZ = z;
                if (!clear(heading, reach)) {
                    double left = room(heading + 0.8);
                    double right = room(heading - 0.8);
                    wish = left == right ? Math.copySign(CURVE, wish) : left > right ? CURVE : -CURVE;
                    way = 5;
                }
            } else {
                double off = Math.IEEEremainder(Math.atan2(homeX - x, homeZ - z) - heading, Math.PI * 2);
                wish = Math.clamp(off, -1, 1) * CURVE;
                way = 5;
            }
        }
        turn += (wish - turn) * 0.12;
        heading += turn * speed;
        x += Math.sin(heading) * speed;
        z += Math.cos(heading) * speed;
    }

    /** Round and round, now a little nearer to the middle and now a little farther out. */
    private void circle(double speed) {
        double outX = x - leash.x();
        double outZ = z - leash.z();
        way += speed;
        double wanted = (INNER + OUTER) / 2 + (OUTER - INNER) / 2 * Math.sin(way / 9);
        double off = Math.clamp((wanted - Math.hypot(outX, outZ)) / 6, -1, 1);
        double goal = Math.atan2(outX, outZ) + Math.PI / 2 - off;
        double most = CURVE * speed * 2;
        heading += Math.clamp(Math.IEEEremainder(goal - heading, Math.PI * 2), -most, most);
        x += Math.sin(heading) * speed;
        z += Math.cos(heading) * speed;
    }

    private boolean clear(double towards, double reach) {
        return free(giant, x + Math.sin(towards) * reach, z + Math.cos(towards) * reach)
                && free(giant, x + Math.sin(towards) * reach / 2, z + Math.cos(towards) * reach / 2);
    }

    /** How far it is free that way, in steps. */
    private int room(double towards) {
        int steps = 0;
        while (steps < 5
                && free(giant, x + Math.sin(towards) * (steps + 1) * 8, z + Math.cos(towards) * (steps + 1) * 8)) {
            steps++;
        }
        return steps;
    }
}
