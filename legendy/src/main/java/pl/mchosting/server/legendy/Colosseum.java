package pl.mchosting.server.legendy;

/** Local coordinates of the two galleries. The starting district is on the west side. */
final class Colosseum {
    static final int SPACING = 256;
    static final int RADIUS = 118;

    record Point(int x, int z) {}

    static final Point[] PLAZA = {
        new Point(-24, -24),
        new Point(0, -34),
        new Point(24, -24),
        new Point(-34, 0),
        new Point(34, 0),
        new Point(-24, 24),
        new Point(0, 34),
        new Point(24, 24)
    };

    static int station(double x, double z) {
        for (int i = 0; i < PLAZA.length; i++) if (Math.hypot(x - PLAZA[i].x, z - PLAZA[i].z) <= 6) return i;
        return -1;
    }

    static Point landing(int i) {
        var p = PLAZA[i];
        return new Point(p.x - Integer.signum(p.x) * 4, p.z - Integer.signum(p.z) * 4);
    }

    private static final Point[] EGGS = arc(100, 100, -1);
    private static final Point[] GATES = arc(50, 96, 1);

    private static Point[] arc(int count, int radius, int side) {
        Point[] points = new Point[count];
        for (int i = 0; i < count; i++) {
            double angle = Math.PI * (i + .5) / count;
            points[i] = new Point(
                    (int) Math.round(-radius * Math.cos(angle)), (int) Math.round(side * radius * Math.sin(angle)));
        }
        return points;
    }

    static Point egg(int id) {
        return EGGS[id];
    }

    static Point gate(int id) {
        return GATES[id];
    }

    static int localX(int x) {
        return Math.floorMod(x + 128, SPACING) - 128;
    }

    static int district(int x, int z) {
        return Math.min(9, (int) (Math.atan2(Math.abs(z), -x) * 10 / Math.PI));
    }

    static int gateAt(double x, double z, double distance) {
        if (z < 0 || Math.abs(Math.hypot(x, z) - 96) > distance + 1) return -1;
        int i = Math.min(49, (int) (Math.atan2(z, -x) * 50 / Math.PI));
        Point p = gate(i);
        return Math.hypot(x - p.x, z - p.z) <= distance ? i : -1;
    }

    private Colosseum() {}
}
