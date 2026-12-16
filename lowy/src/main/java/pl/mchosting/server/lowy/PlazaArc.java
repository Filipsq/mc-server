package pl.mchosting.server.lowy;

/** Three bays around each corner. Local +Z points into the rear wall. */
record PlazaArc(int x, int z, int angle) {
    static final PlazaArc INNER = new PlazaArc(36, 3, 0);
    static final PlazaArc MIDDLE = new PlazaArc(50, -3, 45);
    static final PlazaArc OUTER = new PlazaArc(57, -17, 90);

    static PlazaArc bay(int index) {
        return switch (index) {
            case 0 -> INNER;
            case 1 -> MIDDLE;
            case 2 -> OUTER;
            default -> throw new IllegalArgumentException();
        };
    }

    float yaw(int side) {
        return 180f - side * angle;
    }

    Point at(int side, double across, double height, double depth) {
        double r = Math.toRadians(angle);
        return new Point(
                0.5 + side * (x + across * Math.cos(r) + depth * Math.sin(r)),
                height,
                z + 0.5 - across * Math.sin(r) + depth * Math.cos(r));
    }
    // Sample the rotated block grid backwards so diagonal roofs have no holes.
    void block(Stalls.Setter out, int side, int u, int y, int v, String material) {
        if (angle != 45) {
            out.set(side * (x + (angle == 0 ? u : v)), y, z + (angle == 0 ? v : -u), material);
            return;
        }
        double unit = Math.sqrt(0.5);
        int a = (int) Math.floor((u + v) * unit), b = (int) Math.floor((v - u) * unit);
        for (int i = a; i <= a + 1; i++)
            for (int j = b; j <= b + 1; j++) {
                if (Math.round((i - j) * unit) == u && Math.round((i + j) * unit) == v)
                    out.set(side * (x + i), y, z + j, material);
            }
    }
}
