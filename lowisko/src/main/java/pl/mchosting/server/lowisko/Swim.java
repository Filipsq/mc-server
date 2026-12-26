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

    private final Giant giant;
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

    Swim(Giant giant, double x, double z, RandomGenerator random) {
        this.giant = giant;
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
        return new Swim(giant, x, z, random);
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
                && Sea.floor((int) Math.floor(x), (int) Math.floor(z)) <= DEEP
                && Sea.sights().stream().noneMatch(sight -> Math.hypot(sight.x() - x, sight.z() - z) < WRECK);
    }

    /** One tick further. */
    void glide(double speed) {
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
