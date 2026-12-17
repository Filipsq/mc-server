package pl.mchosting.server.legendy;

/** Coordinates for the northern hatchery, central market, and southern portal gallery. */
final class Colosseum {
    static final int SPACING = 256;
    static final int RADIUS = 56;
    static final int HATCHERY_WIDTH = 38;
    static final int HATCHERY_START = -56;
    static final int HATCHERY_END = -87;

    record Point(int x, int z) {}

    static final Point[] PLAZA = {
        new Point(-28, -10),
        new Point(0, -12),
        new Point(28, -10),
        new Point(-28, 4),
        new Point(28, 4),
        new Point(-28, 18),
        new Point(0, 17),
        new Point(28, 18)
    };

    static int station(double x, double z) {
        for (int i = 0; i < PLAZA.length; i++) if (Math.hypot(x - PLAZA[i].x, z - PLAZA[i].z) <= 6) return i;
        return -1;
    }

    static Point landing(int i) {
        var p = PLAZA[i];
        return p.x == 0 ? new Point(0, p.z - Integer.signum(p.z) * 4) : new Point(p.x - Integer.signum(p.x) * 4, p.z);
    }

    static Point egg(int id) {
        int region = id / 10;
        return new Point(-36 + (region % 5) * 15 + (id % 5) * 3, -63 - (region / 5) * 14 - (id % 10 / 5) * 7);
    }

    static Point eggLanding(int id) {
        var p = egg(id);
        return new Point(p.x, p.z + 2);
    }

    static int floorRise(int x, int z) {
        return hatchery(x, z) ? Math.clamp(Math.floorDiv(-z - 59, 7), 0, 3) : 0;
    }

    static boolean hatchery(double x, double z) {
        return Math.abs(x) <= HATCHERY_WIDTH + .5 && z <= HATCHERY_START + .5 && z >= HATCHERY_END - .5;
    }

    static boolean hatcheryStep(int x, int z) {
        return hatchery(x, z) && (z == -66 || z == -73 || z == -80);
    }

    static Point gate(int id) {
        return new Point(-36 + (id % 25) * 3, id < 25 ? 28 : 40);
    }

    static Point gateLanding(int id) {
        var p = gate(id);
        return new Point(p.x, p.z - 4);
    }

    static boolean contains(double x, double z) {
        return Math.hypot(x, z) < RADIUS + .5 || hatchery(x, z) || Math.abs(x) <= 9 && z <= -53 && z >= -58;
    }

    static int localX(int x) {
        return Math.floorMod(x + 128, SPACING) - 128;
    }

    static int district(int x, int z) {
        return Math.clamp(Math.floorDiv(x + 37, 15), 0, 4) + (z < -73 || z > 34 ? 5 : 0);
    }

    static int gateAt(double x, double z, double distance) {
        if (z < 28 - distance || z > 40 + distance || Math.abs(x) > 36 + distance) return -1;
        int i = Math.clamp((int) Math.round((x + 36) / 3), 0, 24) + (z > 34 ? 25 : 0);
        Point p = gate(i);
        return Math.hypot(x - p.x, z - p.z) <= distance ? i : -1;
    }

    private Colosseum() {}
}
