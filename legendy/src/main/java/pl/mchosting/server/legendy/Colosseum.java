package pl.mchosting.server.legendy;

/** Coordinates for the northern hatchery, central market, and southern portal gallery. */
final class Colosseum {
    static final int SPACING = 256;
    static final int RADIUS = 56;
    static final int HATCHERY_WIDTH = 38;
    static final int HATCHERY_START = -20;
    static final int HATCHERY_END = -44;

    static final int FIRST_EGG_ROW = -23;
    static final int TERRACE_DEPTH = 6;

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

    /**
     * Places the compass can send a player to (2026-12 rebuild). The map owner keeps {@link #spot}
     * in line with the built Colosseum; menus only use these names.
     */
    enum Stand {
        SPAWN,
        CENTER,
        HATCHERY,
        ARMORY,
        COMPANIONS,
        GUILD,
        CHALLENGES,
        RANKING
    }

    /**
     * A safe landing point relative to the lobby centre ({@link Expedition#center()}): feet at
     * {@code y} above the plaza floor, looking with {@code yaw}/{@code pitch} at the stand.
     */
    record Spot(double x, double y, double z, float yaw, float pitch) {}

    /** Where the compass lands for {@code stand} (placeholder values until the new map is built). */
    static Spot spot(Stand stand) {
        return switch (stand) {
            case SPAWN -> new Spot(0.5, 0, 50.5, 180, 0);
            case CENTER -> new Spot(0.5, 0, 0.5, 180, 0);
            case HATCHERY -> new Spot(0.5, 0, -16.5, 180, -10);
            case ARMORY -> new Spot(-23.5, 0, -9.5, 90, 0);
            case COMPANIONS -> new Spot(24.5, 0, -9.5, -90, 0);
            case GUILD -> new Spot(-23.5, 0, 18.5, 90, 0);
            case CHALLENGES -> new Spot(24.5, 0, 18.5, -90, 0);
            case RANKING -> new Spot(0.5, 0, 13.5, 180, 0);
        };
    }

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
        return new Point(
                -36 + (region % 5) * 15 + (id % 5) * 3, FIRST_EGG_ROW - (region / 5 * 2 + id % 10 / 5) * TERRACE_DEPTH);
    }

    static Point eggLanding(int id) {
        var p = egg(id);
        return new Point(p.x, p.z + 2);
    }

    static int floorRise(int x, int z) {
        return hatchery(x, z) ? Math.clamp(Math.floorDiv(HATCHERY_START - z, TERRACE_DEPTH), 0, 3) : 0;
    }

    static boolean hatchery(double x, double z) {
        return Math.abs(x) <= HATCHERY_WIDTH + .5 && z <= HATCHERY_START + .5 && z >= HATCHERY_END - .5;
    }

    static boolean hatcheryStep(int x, int z) {
        return hatchery(x, z) && z < HATCHERY_START && (HATCHERY_START - z) % TERRACE_DEPTH == 0 && z > HATCHERY_END;
    }

    static Point gate(int id) {
        return new Point(-36 + (id % 25) * 3, id < 25 ? 28 : 40);
    }

    static Point gateLanding(int id) {
        var p = gate(id);
        return new Point(p.x, p.z - 4);
    }

    static boolean contains(double x, double z) {
        return Math.hypot(x, z) < RADIUS + .5 || hatchery(x, z);
    }

    static int localX(int x) {
        return Math.floorMod(x + 128, SPACING) - 128;
    }

    static int district(int x, int z) {
        return Math.clamp(Math.floorDiv(x + 37, 15), 0, 4) + (z <= FIRST_EGG_ROW - 2 * TERRACE_DEPTH || z > 34 ? 5 : 0);
    }

    static int gateAt(double x, double z, double distance) {
        if (z < 28 - distance || z > 40 + distance || Math.abs(x) > 36 + distance) return -1;
        int i = Math.clamp((int) Math.round((x + 36) / 3), 0, 24) + (z > 34 ? 25 : 0);
        Point p = gate(i);
        return Math.hypot(x - p.x, z - p.z) <= distance ? i : -1;
    }

    private Colosseum() {}
}
