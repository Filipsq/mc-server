package pl.mchosting.server.legendy;

/**
 * Geometry of the Colosseum lobby (rebuild 2026-12). Pure numbers, no Bukkit: {@link Lobby} turns them into blocks and
 * {@link Plaza} places hosts, signs and floating models on them.
 *
 * <p>Local coordinates: block (0, 0) is the middle of the compass rose ({@link Expedition#center()} is the middle of
 * that block), -z is north, +x is east. The paving is the block layer {@link #FLOOR}; players stand at {@code FLOOR +
 * 1}. A "rise" is how many blocks a floor stands above the paving.
 *
 * <p>Plan: hatchery amphitheatre in the north, forge and armoury in the west, companions grove in the east, guild hall
 * in the south-west, challenges and ranking dais in the south-east, the gate and spawn in the south, an open square with
 * a compass rose in the middle, all inside a ring wall with four bastions on the diagonals.
 */
final class Colosseum {
    /** Distance between two lobby instances along x. */
    static final int SPACING = 256;
    /** World y of the paving. */
    static final int FLOOR = 64;

    /** Radius of the inner face of the ring wall; the square ends one block before it. */
    static final int WALL_INNER = 64;
    /** Radius of the outer face of the ring wall (the bastions stand out beyond it). */
    static final int WALL_RADIUS = 72;
    /** Height of the wall walk above the paving: the top block of the wall is at {@code FLOOR + WALL_HEIGHT}. */
    static final int WALL_HEIGHT = 26;
    /** Half width of the opening of the south gate. */
    static final int GATE_HALF = 4;

    /**
     * A square tower on the ring: centre {@code x, z}, {@code half} blocks from the centre to its sides, its flat roof
     * block at {@code FLOOR + top} (stand at {@code top + 1}), and the yaw that looks from it at the compass rose.
     */
    record Bastion(int x, int z, int half, int top, float yaw) {}

    static final int BASTION_OFFSET = 55;
    /** North-east, south-east, south-west and north-west towers, in that order. */
    static final Bastion[] BASTIONS = {
        new Bastion(BASTION_OFFSET, -BASTION_OFFSET, 7, WALL_HEIGHT + 4, 45),
        new Bastion(BASTION_OFFSET, BASTION_OFFSET, 7, WALL_HEIGHT + 4, 135),
        new Bastion(-BASTION_OFFSET, BASTION_OFFSET, 7, WALL_HEIGHT + 4, -135),
        new Bastion(-BASTION_OFFSET, -BASTION_OFFSET, 7, WALL_HEIGHT + 4, -45)
    };

    // ------------------------------------------------------------------ hatchery amphitheatre

    /** The hatchery terraces are arcs around this point; standing on it shows every egg at once. */
    static final int FOCUS_Z = -14;
    /** Distance from the focus to the first terrace. */
    static final int FIRST_ROW = 16;
    /** Depth of one terrace: two blocks of walkway and the row of pedestals. */
    static final int TERRACE_DEPTH = 3;
    /** Height of one terrace above the one in front of it. */
    static final int RISE = 2;
    /** One terrace per region; the latest and rarest region stands highest. */
    static final int ROWS = 10;
    /** Eggs stand up to this angle from north as seen from the focus. */
    static final double EGG_SPREAD = Math.toRadians(44);
    /** The terraces end at this angle; beyond it stand the side walls. */
    static final double SECTOR = Math.toRadians(54);
    /** Thickness of the side walls of the amphitheatre. */
    static final int SIDE_WALL = 3;
    /** Half width of the stairs in the middle of the amphitheatre. */
    static final int AISLE = 1;
    /** Distance from the focus to the back wall of the amphitheatre (one walkway behind the last row). */
    static final int BACK = FIRST_ROW + ROWS * TERRACE_DEPTH + 1;

    record Point(int x, int z) {}

    /**
     * A safe landing point relative to the lobby centre ({@link Expedition#center()}): feet {@code y} blocks above the
     * paving's top, looking with {@code yaw}/{@code pitch} at the stand. Whole-block x/z, because the centre already
     * is the middle of a block.
     */
    record Spot(double x, double y, double z, float yaw, float pitch) {}

    /**
     * Places the compass can send a player to (2026-12 rebuild). The map owner keeps {@link #spot} in line with the
     * built Colosseum; menus only use these names.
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

    /** Where the compass lands for {@code stand}. */
    static Spot spot(Stand stand) {
        return switch (stand) {
            case SPAWN -> new Spot(0, 0, 56, 180, -6);
            case CENTER -> new Spot(0, 0, 9, 180, -8);
            case HATCHERY -> new Spot(0, 0, FOCUS_Z, 180, -12);
            case ARMORY -> facing(HOSTS[KUZNIA], 6, 0);
            case COMPANIONS -> facing(HOSTS[EWOLUCJE], 6, 0);
            case GUILD -> facing(HOSTS[GILDIA], 6, 0);
            case CHALLENGES -> facing(HOSTS[PROBY], 6, 0);
            case RANKING -> facing(HOSTS[REKORDY], 6, 0);
        };
    }

    /**
     * A spot {@code distance} blocks in front of a host, on the paving ({@code rise}), looking at the host's face.
     */
    static Spot facing(Host host, double distance, double rise) {
        double yaw = Math.toRadians(host.yaw);
        // Minecraft yaw: 0 looks south (+z), 90 west (-x). The host looks along (-sin, cos).
        double x = Math.rint(host.x - Math.sin(yaw) * distance), z = Math.rint(host.z + Math.cos(yaw) * distance);
        return look(x, rise, z, host.x, host.y + 1.6, host.z);
    }

    /** A spot at {@code x, y, z} whose eyes look at the point {@code tx, ty, tz}. */
    static Spot look(double x, double y, double z, double tx, double ty, double tz) {
        double dx = tx - x, dz = tz - z, dy = ty - (y + 1.62);
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
        return new Spot(x, y, z, Math.round(yaw * 10) / 10f, Math.round(pitch * 10) / 10f);
    }

    // ------------------------------------------------------------------ stations

    static final int KUZNIA = 0,
            EWOLUCJE = 1,
            BESTIARIUSZ = 2,
            TARG = 3,
            TRENING = 4,
            ZLECENIE = 5,
            REKORDY = 6,
            GALERIA = 7,
            GILDIA = 8,
            PROBY = 9;

    /**
     * A villager that opens a station: feet at {@code x, FLOOR + 1 + y, z} (relative to the centre), looking with
     * {@code yaw} at the square.
     */
    record Host(int station, double x, double y, double z, float yaw) {}

    /** Hosts by station number (see {@link Plaza#NAMES}). */
    static final Host[] HOSTS = {
        new Host(KUZNIA, -36, 0, 0, -90),
        new Host(EWOLUCJE, 36, 0, 0, 90),
        new Host(BESTIARIUSZ, -30, 1, 29, -90),
        new Host(TARG, 37, 0, 7, 90),
        new Host(TRENING, -38, 0, -16, -90),
        new Host(ZLECENIE, 31, 1, 34, 90),
        new Host(REKORDY, 31, 1, 39, 90),
        new Host(GALERIA, 37, 0, -7, 90),
        new Host(GILDIA, -30, 1, 34, -90),
        new Host(PROBY, 31, 1, 29, 90)
    };

    /** Where the training dummy stands. */
    static final Point DUMMY = new Point(-45, -19);

    /**
     * What each station is about, for {@link #station}: the host, or the training dummy for the training ground. Index
     * 4 is read by {@link Fray} as the dummy's position.
     */
    static final Point[] PLAZA = anchors();

    private static Point[] anchors() {
        Point[] anchors = new Point[HOSTS.length];
        for (Host host : HOSTS) anchors[host.station] = new Point((int) host.x, (int) host.z);
        anchors[TRENING] = DUMMY;
        return anchors;
    }

    /** The station whose host is nearest, within reach; the training yard around the dummy; otherwise -1. */
    static int station(double x, double z) {
        int found = -1;
        double best = 4;
        for (Host host : HOSTS) {
            double distance = Math.hypot(x - host.x, z - host.z);
            if (distance < best) {
                best = distance;
                found = host.station;
            }
        }
        if (found < 0 && Math.hypot(x - DUMMY.x, z - DUMMY.z) < 6.5) return TRENING;
        return found;
    }

    /** Where a player lands to use station {@code i}: in front of its host. */
    static Point landing(int i) {
        Spot spot = facing(HOSTS[i], 3, 0);
        return new Point((int) spot.x(), (int) spot.z());
    }

    /**
     * A floating model above a stand: item model {@code legendy/plaza/<model>}, its middle at {@code x, FLOOR + 1 + y,
     * z}, {@code scale} times its size, front turned to {@code yaw}; {@code spin} degrees per second, or a gentle sway
     * when 0.
     */
    record Showpiece(String model, double x, double y, double z, float scale, float yaw, float spin) {}

    static final Showpiece[] SHOWPIECES = {
        new Showpiece("sword", -42, 19, 0, 6, -90, 0),
        new Showpiece("bow", -45, 6, -19, 3.4f, -60, 0),
        new Showpiece("book", 38, 8.5, 0, 4.6f, 90, 0),
        new Showpiece("crest", -26, 14, 34, 5, -90, 0),
        new Showpiece("swords", 33, 8.5, 29, 3.6f, 90, 0),
        new Showpiece("trophy", 38, 9, 34, 4.6f, 90, 24),
        new Showpiece("egg", 0, 31, FOCUS_Z - BACK + 2, 7, 180, 18)
    };

    /** A text sign, billboarded towards the player: its lower edge at {@code x, FLOOR + 1 + y, z}. */
    record Sign(double x, double y, double z) {}

    static final int SIGN_GATE = 0,
            SIGN_HATCHERY = 1,
            SIGN_FORGE = 2,
            SIGN_TRAINING = 3,
            SIGN_GROVE = 4,
            SIGN_GUILD = 5,
            SIGN_CHALLENGES = 6,
            SIGN_DAILY = 7,
            SIGN_RANKING = 8;

    /** Zone signs, by the constants above; {@link Plaza} writes their text. */
    static final Sign[] SIGNS = {
        new Sign(0, 4.6, 49),
        new Sign(0, 4.2, -9),
        new Sign(-33.5, 5.4, 0),
        new Sign(-38.5, 3, -19),
        new Sign(33.5, 5.2, 0),
        new Sign(-26.5, 9, 34),
        new Sign(29.5, 5, 29),
        new Sign(29.5, 4.6, 34),
        new Sign(29.5, 5, 39)
    };

    /**
     * Where the plaque of an egg hangs: on the face of its pedestal turned to the focus (centre of the text, height
     * above the paving's top) and the yaw the plaque faces.
     */
    static Spot plaque(int id) {
        Point egg = EGGS[id];
        double d = focusDistance(egg.x, egg.z);
        double ux = egg.x / d, uz = (egg.z - FOCUS_Z) / d;
        double x = egg.x - ux * .53, z = egg.z - uz * .53;
        float yaw = (float) Math.toDegrees(Math.atan2(ux, -uz));
        return new Spot(x, pedestalTop(id) - .62, z, yaw, 0);
    }

    /** Where the name of a terrace's region stands: at both ends of the row, facing the focus. */
    static Spot rowLabel(int row, int side) {
        double rho = FIRST_ROW + row * TERRACE_DEPTH + 1.5, angle = side * (EGG_SPREAD + Math.toRadians(5));
        double x = rho * Math.sin(angle), z = FOCUS_Z - rho * Math.cos(angle);
        float yaw = (float) Math.toDegrees(Math.atan2(Math.sin(angle), Math.cos(angle)));
        return new Spot(x, row * RISE + 1.1, z, yaw, 0);
    }

    // ------------------------------------------------------------------ hatchery geometry

    static double focusDistance(double x, double z) {
        return Math.hypot(x, z - FOCUS_Z);
    }

    /** Angle from north as seen from the focus, positive towards east. */
    static double focusAngle(double x, double z) {
        return Math.atan2(x, FOCUS_Z - z);
    }

    /** Inside the amphitheatre's sector (terraces, aisle and the back walkway), not its side walls. */
    static boolean hatchery(double x, double z) {
        double d = focusDistance(x, z);
        return z < FOCUS_Z && d >= FIRST_ROW && d < BACK + 1 && Math.abs(focusAngle(x, z)) <= SECTOR;
    }

    /** Terrace under a block of the amphitheatre (0 = lowest, {@link #ROWS} = back walkway), or -1. */
    static int terrace(double x, double z) {
        if (!hatchery(x, z)) return -1;
        return Math.min(ROWS, (int) ((focusDistance(x, z) - FIRST_ROW) / TERRACE_DEPTH));
    }

    /** Position inside a terrace: 0 front edge, 1 walkway, 2 pedestals. */
    static int terraceRow(double x, double z) {
        int k = terrace(x, z);
        return k < 0 || k == ROWS ? -1 : (int) (focusDistance(x, z) - FIRST_ROW) - k * TERRACE_DEPTH;
    }

    static boolean aisle(double x, double z) {
        return Math.abs(x) <= AISLE && hatchery(x, z);
    }

    /**
     * How high the walkable floor of a block of the amphitheatre stands above the paving (0 elsewhere). In the aisle
     * the first two rows of every terrace are stairs.
     */
    static int floorRise(int x, int z) {
        int k = terrace(x, z);
        if (k <= 0) return 0;
        int rise = k * RISE;
        if (aisle(x, z) && k < ROWS && terraceRow(x, z) == 0) return rise - 1;
        return rise;
    }

    /** Stair block in the aisle (the first two rows of terraces 1..ROWS). */
    static boolean hatcheryStep(int x, int z) {
        int k = terrace(x, z);
        return k > 0 && aisle(x, z) && (k == ROWS ? terraceDepth(x, z) < 2 : terraceRow(x, z) < 2);
    }

    private static int terraceDepth(int x, int z) {
        return (int) (focusDistance(x, z) - FIRST_ROW) - terrace(x, z) * TERRACE_DEPTH;
    }

    private static final Point[] EGGS = layEggs();

    /**
     * Ten eggs per terrace, five on each side of the aisle, spread evenly up to {@link #EGG_SPREAD}; odd terraces are
     * shifted by half a step so no egg hides behind the one below.
     */
    private static Point[] layEggs() {
        Point[] eggs = new Point[100];
        for (int k = 0; k < ROWS; k++) {
            double rho = FIRST_ROW + k * TERRACE_DEPTH + 2.5;
            double first = Math.asin((AISLE + 2.2) / rho);
            for (int i = 0; i < 10; i++) {
                int slot = i < 5 ? 4 - i : i - 5; // 0 next to the aisle, 4 at the end of the row
                int side = i < 5 ? -1 : 1;
                double angle = side * (first + (EGG_SPREAD - first) * (slot + .5 * (k % 2)) / 4.5);
                eggs[k * 10 + i] = pedestal(rho, angle, k);
            }
        }
        return eggs;
    }

    /** The block nearest to the arc point that lies in the pedestal row of terrace {@code k}. */
    private static Point pedestal(double rho, double angle, int k) {
        for (double r = 0; r < 1; r += .1)
            for (int sign : new int[] {1, -1}) {
                double reach = rho + sign * r;
                int x = (int) Math.round(reach * Math.sin(angle));
                int z = (int) Math.round(FOCUS_Z - reach * Math.cos(angle));
                if (terrace(x, z) == k && terraceRow(x, z) == 2) return new Point(x, z);
            }
        throw new IllegalStateException("No pedestal for terrace " + k);
    }

    /** Block of the pedestal of egg {@code id} (0..99): terrace {@code id / 10}. */
    static Point egg(int id) {
        return EGGS[id];
    }

    /** Index of the egg on this pedestal block, or -1. */
    static int eggAt(int x, int z) {
        for (int i = 0; i < EGGS.length; i++) if (EGGS[i].x == x && EGGS[i].z == z) return i;
        return -1;
    }

    /** How big the egg model is drawn: higher terraces are farther away, so their eggs are larger. */
    static float eggScale(int id) {
        return 1.25f + .06f * (id / 10);
    }

    /** Height above the paving of the top of a pedestal (the egg stands on it). */
    static int pedestalTop(int id) {
        return (id / 10) * RISE + 1;
    }

    private static final Point[] LANDINGS = landings();

    private static Point[] landings() {
        Point[] landings = new Point[EGGS.length];
        for (int id = 0; id < EGGS.length; id++) landings[id] = findLanding(id);
        return landings;
    }

    /** Walkway block right in front of an egg, where a player stands to open it. */
    static Point eggLanding(int id) {
        return LANDINGS[id];
    }

    /** Index of an egg whose landing is this block, or -1. */
    static int landingAt(int x, int z) {
        for (int i = 0; i < LANDINGS.length; i++) if (LANDINGS[i].x == x && LANDINGS[i].z == z) return i;
        return -1;
    }

    private static Point findLanding(int id) {
        Point egg = EGGS[id];
        double d = focusDistance(egg.x, egg.z);
        double ux = egg.x / d, uz = (egg.z - FOCUS_Z) / d;
        double ix = egg.x - ux * 1.6, iz = egg.z - uz * 1.6;
        Point found = null;
        double best = 2;
        for (int x = egg.x - 3; x <= egg.x + 3; x++)
            for (int z = egg.z - 3; z <= egg.z + 3; z++) {
                double distance = Math.hypot(x - ix, z - iz);
                if (distance < best && Math.abs(x) > AISLE + 1 && terrace(x, z) == id / 10 && terraceRow(x, z) == 1) {
                    best = distance;
                    found = new Point(x, z);
                }
            }
        if (found != null) return found;
        throw new IllegalStateException("No landing for egg " + id);
    }

    /** Landing in front of an egg, looking at it. */
    static Spot eggSpot(int id) {
        Point at = eggLanding(id), egg = EGGS[id];
        return look(at.x, floorRise(at.x, at.z), at.z, egg.x, pedestalTop(id) + .7, egg.z);
    }

    /**
     * The egg a player at {@code x, y, z} (y = feet above the paving's top) points at: on the player's own terrace,
     * within reach, preferring the one in front. -1 when none.
     */
    static int eggNear(double x, double y, double z, double dirX, double dirZ) {
        double px = x + dirX * .8, pz = z + dirZ * .8;
        int found = -1;
        double best = 3.25;
        for (int i = 0; i < EGGS.length; i++) {
            // Feet stand on the terrace floor: one block below the pedestal top.
            if (Math.abs(y - (pedestalTop(i) - 1)) > 1.2) continue;
            double distance = Math.hypot(px - EGGS[i].x, pz - EGGS[i].z);
            if (distance < best) {
                best = distance;
                found = i;
            }
        }
        return found;
    }

    // ------------------------------------------------------------------ the square

    /** Inside the ring wall (players outside it are sent back to the spawn). */
    static boolean contains(double x, double z) {
        return Math.hypot(x, z) < WALL_INNER + 2.5;
    }

    static int localX(int x) {
        return Math.floorMod(x + 128, SPACING) - 128;
    }

    private Colosseum() {}
}
