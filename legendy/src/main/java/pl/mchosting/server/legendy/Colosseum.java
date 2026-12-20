package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.List;

/**
 * Layout of the Colosseum lobby (rebuild 2026-12, second pass after Fiq's sketches): every coordinate that the blocks,
 * the hosts, the floating models, the eggs and the compass share. Pure numbers, no Bukkit. {@link Lobby} and its
 * builders turn them into blocks, {@link Plaza} places entities on them; moving a station here moves its building,
 * host, model, sign and compass landing together.
 *
 * <p>Local coordinates: block (0, 0) is the middle of the compass rose ({@link Expedition#center()} is the middle of
 * that block), -z is north, +x is east. The paving is the block layer {@link #FLOOR}; players stand at {@code FLOOR +
 * 1}. A "rise" is how many blocks a floor stands above the paving.
 *
 * <p>Plan: the hatchery amphitheatre fills the north, the armoury (forge) is built into the west wall and the
 * companions' druid garden into the east wall, the guild hall stands in the south-west and the challenges hall in the
 * south-east, the gate and the spawn are in the south, the open square with the compass rose is in the middle. A ring
 * wall of two-storey arcades closes it, with four bastions for the guardians on the diagonals outside.
 */
final class Colosseum {
    /** Distance between two lobby instances along x. */
    static final int SPACING = 256;
    /** World y of the paving. */
    static final int FLOOR = 64;

    // ------------------------------------------------------------------ ring wall

    /** Radius of the inner face of the ring wall (the columns stand one block in front of it). */
    static final int WALL_INNER = 68;
    /** Radius of the outer face of the ring wall (the bastions and the gatehouse stand out beyond it). */
    static final int WALL_RADIUS = 75;
    /** Height of the wall's balustrade above the paving: the highest block of the rim is at {@code FLOOR + 27}. */
    static final int WALL_HEIGHT = 27;
    /** Arcade bays around the ring; the middle of an arch faces due north. */
    static final int BAYS = 32;
    /** Layer of the upper gallery's floor (walk on it at rise {@code GALLERY}). */
    static final int GALLERY = 15;
    /** Inner and outer radius of the walkable passages inside the wall (ground arcade and upper gallery). */
    static final int PASSAGE_IN = WALL_INNER + 2, PASSAGE_OUT = WALL_INNER + 5;
    /** Half width of the middle opening of the south gate. */
    static final int GATE_HALF = 3;

    /**
     * A square tower on the ring: centre {@code x, z}, {@code half} blocks from the centre to its sides, its flat roof
     * block at {@code FLOOR + top} (stand at {@code top + 1}), and the yaw that looks from it at the compass rose.
     */
    record Bastion(int x, int z, int half, int top, float yaw) {}

    static final int BASTION_OFFSET = 57;
    /**
     * North-west, south-west, north-east and south-east towers, in the order of {@link GuardianIdle.Kind}: the Stone
     * Colossus in the north-west, the Troll King in the south-west, the Ice Titan in the north-east and the Magma Lord in
     * the south-east (Fiq, 2026-12).
     */
    static final Bastion[] BASTIONS = {
        new Bastion(-BASTION_OFFSET, -BASTION_OFFSET, 8, WALL_HEIGHT + 4, -45),
        new Bastion(-BASTION_OFFSET, BASTION_OFFSET, 8, WALL_HEIGHT + 4, -135),
        new Bastion(BASTION_OFFSET, -BASTION_OFFSET, 8, WALL_HEIGHT + 4, 45),
        new Bastion(BASTION_OFFSET, BASTION_OFFSET, 8, WALL_HEIGHT + 4, 135)
    };

    // ------------------------------------------------------------------ square

    /** Radius of the compass rose in the paving. */
    static final double ROSE = 16.5;
    /** Half widths of the main north-south road, the east-west road and the diagonal roads. */
    static final int ROAD_MAIN = 4, ROAD = 3, ROAD_DIAGONAL = 2;

    record Point(int x, int z) {}

    /**
     * A building facing the square: {@code x, z} is the middle of its front (the outer face of the arch), {@code front}
     * the side it faces. Local coordinates: {@code u} to the right of a player who looks at the front, {@code v} into
     * the building (0 is the front layer).
     */
    record Frame(int x, int z, String front) {
        int[] normal() {
            return LobbyPalette.step(front);
        }

        /** World x of the local point (u, v). */
        int x(int u, int v) {
            int[] n = normal();
            return x + u * n[1] - v * n[0];
        }

        /** World z of the local point (u, v). */
        int z(int u, int v) {
            int[] n = normal();
            return z - u * n[0] - v * n[1];
        }

        /** Local u of the world point (x, z). */
        int u(int wx, int wz) {
            int[] n = normal();
            return (wx - x) * n[1] - (wz - z) * n[0];
        }

        /** Local v of the world point (x, z). */
        int v(int wx, int wz) {
            int[] n = normal();
            return -(wx - x) * n[0] - (wz - z) * n[1];
        }

        /** World direction of a local one: "front" (towards the square), "back", "left" or "right". */
        String dir(String local) {
            int[] n = normal();
            return switch (local) {
                case "front" -> front;
                case "back" -> LobbyPalette.opposite(front);
                case "right" -> LobbyPalette.facing(n[1], -n[0]);
                default -> LobbyPalette.facing(-n[1], n[0]);
            };
        }

        /** Yaw of someone inside looking out at the square. */
        float yaw() {
            int[] n = normal();
            return (float) Math.toDegrees(Math.atan2(-n[0], n[1]));
        }
    }

    /** The four halls of Fiq's sketch: forge in the west, druid garden in the east, guild and challenges in the south. */
    static final Frame ARMORY = new Frame(-56, 0, "east"),
            COMPANIONS = new Frame(56, 0, "west"),
            GUILD = new Frame(-38, 32, "north"),
            CHALLENGES = new Frame(38, 32, "north");

    /** Half width of a hall's opening (u), depth of its room (v of the back wall) and height of the arch's top. */
    static final int HALL_HALF = 7, HALL_DEPTH = 11, HALL_ARCH = 11;

    /** Halls in the order armoury, companions, guild, challenges. */
    static final Frame[] HALLS = {ARMORY, COMPANIONS, GUILD, CHALLENGES};

    /** Training yard (north of the armoury) and the companions' herb garden (north of the druid garden). */
    static final Point DUMMY = new Point(-47, -17), GARDEN = new Point(47, -17);

    /** Notice-board kiosks by the main road: the bestiary at the guild's side, the daily quest at the challenges'. */
    static final Point BOARD_WEST = new Point(-20, 30), BOARD_EAST = new Point(20, 30);

    // ------------------------------------------------------------------ compass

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
            case SPAWN -> new Spot(0, 0, 42, 180, -8);
            case CENTER -> new Spot(0, 0, 6, 180, -10);
            case HATCHERY -> new Spot(0, 0, -8, 180, -14);
            case ARMORY -> facing(HOSTS[KUZNIA], 10, 0);
            case COMPANIONS -> facing(HOSTS[EWOLUCJE], 10, 0);
            case GUILD -> facing(HOSTS[GILDIA], 10, 0);
            case CHALLENGES -> facing(HOSTS[PROBY], 10, 0);
            case RANKING -> facing(HOSTS[REKORDY], 5, 0);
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

    /** Where the keeper of a hall stands: behind the counter on the right of the room. */
    static final int KEEPER_U = 3, KEEPER_V = 8;

    private static Host inside(int station, Frame hall, int u, int v) {
        return new Host(station, hall.x(u, v), 0, hall.z(u, v), hall.yaw());
    }

    private static Host towardsCentre(int station, int x, int z) {
        return new Host(station, x, 0, z, (float) Math.toDegrees(Math.atan2(x, -z)));
    }

    /** Hosts by station number (see {@link Plaza#NAMES}). */
    static final Host[] HOSTS = {
        inside(KUZNIA, ARMORY, KEEPER_U, KEEPER_V),
        inside(EWOLUCJE, COMPANIONS, KEEPER_U, KEEPER_V),
        new Host(BESTIARIUSZ, BOARD_WEST.x() + 2, 0, BOARD_WEST.z() + 2, -90),
        towardsCentre(TARG, GARDEN.x() - 3, GARDEN.z() - 3),
        towardsCentre(TRENING, DUMMY.x() + 3, DUMMY.z() - 3),
        new Host(ZLECENIE, BOARD_EAST.x() - 2, 0, BOARD_EAST.z() + 2, 90),
        inside(REKORDY, CHALLENGES, -5, 7),
        towardsCentre(GALERIA, GARDEN.x() - 3, GARDEN.z() + 3),
        inside(GILDIA, GUILD, KEEPER_U, KEEPER_V),
        inside(PROBY, CHALLENGES, 5, 7)
    };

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
        if (found < 0 && Math.hypot(x - DUMMY.x, z - DUMMY.z) < YARD) return TRENING;
        return found;
    }

    /** Radius of the training yard and of the herb garden. */
    static final double YARD = 6.5;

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

    private static Showpiece above(String model, Frame hall, double y, float scale, float spin) {
        return new Showpiece(model, hall.x(0, 4), y, hall.z(0, 4), scale, hall.yaw(), spin);
    }

    /** Model above the training yard's dummy and above the hatchery. */
    static final Showpiece[] SHOWPIECES = {
        above("sword", ARMORY, 7.6, 5.2f, 0),
        above("book", COMPANIONS, 7.8, 4.6f, 0),
        above("crest", GUILD, 7.8, 5f, 0),
        above("trophy", CHALLENGES, 7.6, 4.4f, 22),
        new Showpiece("bow", DUMMY.x() - 2, 7, DUMMY.z() - 2, 3.2f, -60, 0),
        new Showpiece("egg", 0, 27, -60, 7, 180, 18),
        // Icons floating over the entrances (Fiq 2026-12-20, like the machines in Łowcy): a big one over each front,
        // seen from the whole square, and a small one over each side door.
        entrance("sword", ARMORY),
        entrance("book", COMPANIONS),
        entrance("crest", GUILD),
        entrance("trophy", CHALLENGES),
        side("sword", ARMORY, -1),
        side("sword", ARMORY, 1),
        side("book", COMPANIONS, -1),
        side("book", COMPANIONS, 1),
        side("crest", GUILD, -1),
        side("crest", GUILD, 1),
        side("trophy", CHALLENGES, -1),
        side("trophy", CHALLENGES, 1)
    };

    private static Showpiece entrance(String model, Frame hall) {
        return new Showpiece(model, hall.x(0, -3), 19, hall.z(0, -3), 4.4f, hall.yaw(), 26);
    }

    /** Over the side door of a hall ({@link LobbyHall#doors}), just outside the wall. */
    private static Showpiece side(String model, Frame hall, int s) {
        return new Showpiece(
                model,
                hall.x(s * (LobbyHall.SIDE + 1), 4),
                7.2,
                hall.z(s * (LobbyHall.SIDE + 1), 4),
                2.2f,
                hall.yaw(),
                30);
    }

    /** Index of the book in {@link #SHOWPIECES}: it turns its pages now and then. */
    static final int BOOK = 1;

    /** A still model (no hover): the cups on the challenges podium. */
    record Prop(String model, double x, double y, double z, float scale, float yaw) {}

    static final Prop[] PROPS = {
        new Prop("cup_gold", CHALLENGES.x(0, 8), 2.65, CHALLENGES.z(0, 8), 1.3f, CHALLENGES.yaw()),
        new Prop("cup_silver", CHALLENGES.x(-2, 8), 2.05, CHALLENGES.z(-2, 8), 1.1f, CHALLENGES.yaw()),
        new Prop("cup_bronze", CHALLENGES.x(2, 8), 1.55, CHALLENGES.z(2, 8), 1.1f, CHALLENGES.yaw())
    };

    /** Where sparks fly now and then: the anvil of the forge (the middle of its top). */
    static final double[] ANVIL = {ARMORY.x(-1, 5), 1.1, ARMORY.z(-1, 5)};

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

    private static Sign before(Frame hall, double y) {
        return new Sign(hall.x(0, -2), y, hall.z(0, -2));
    }

    /** Zone signs, by the constants above; {@link Plaza} writes their text. */
    static final Sign[] SIGNS = {
        new Sign(0, 3.4, 48),
        new Sign(0, .2, -22.5),
        before(ARMORY, 3.6),
        new Sign(DUMMY.x() + 4, 2.6, DUMMY.z() + 4),
        before(COMPANIONS, 3.6),
        before(GUILD, 3.6),
        before(CHALLENGES, 3.6),
        new Sign(BOARD_EAST.x(), 6.6, BOARD_EAST.z()),
        new Sign(CHALLENGES.x(-5, 5), 4.2, CHALLENGES.z(-5, 5))
    };

    // ------------------------------------------------------------------ hatchery amphitheatre

    /** Distance from the rose's middle to the front of the lowest terrace. */
    static final int FIRST_ROW = 24;
    /** Depth of one terrace: a walkway of two blocks and three blocks of pedestals against the next terrace. */
    static final int TERRACE_DEPTH = 5;
    /** Terraces of eggs; behind the top one a walk at the same height leads into the wall's upper gallery. */
    static final int ROWS = 8;
    /** The terraces end at this angle from north (seen from the rose's middle); beyond it stand their side walls. */
    static final double SECTOR = Math.toRadians(58);
    /** Middle of the two straight flights of stairs (|x|), and their half width. */
    static final int FLIGHT_X = 18, FLIGHT_HALF = 2;
    /** Back of the top terrace's pedestals; the walk behind them reaches the face of the ring wall. */
    static final int BACK = FIRST_ROW + ROWS * TERRACE_DEPTH;

    /** Rise of terrace {@code k}: 1, 3, 5 ... 15; the top terrace is the floor of the upper gallery. */
    static int rise(int k) {
        return 1 + 2 * k;
    }

    static double focusDistance(double x, double z) {
        return Math.hypot(x, z);
    }

    /** Angle from north as seen from the rose's middle, positive towards east. */
    static double focusAngle(double x, double z) {
        return Math.atan2(x, -z);
    }

    /** Inside the amphitheatre's sector (terraces and flights), not its side walls. */
    static boolean hatchery(double x, double z) {
        double d = focusDistance(x, z);
        return z < 0 && d >= FIRST_ROW && d < WALL_INNER && Math.abs(focusAngle(x, z)) <= SECTOR;
    }

    /** Terrace under a block of the amphitheatre (0 = lowest), or -1. */
    static int terrace(double x, double z) {
        if (!hatchery(x, z)) return -1;
        return Math.min(ROWS - 1, (int) ((focusDistance(x, z) - FIRST_ROW) / TERRACE_DEPTH));
    }

    /** Distance into terrace {@code terrace(x, z)} from its front edge, 0..TERRACE_DEPTH. */
    static double terraceDepth(double x, double z) {
        return focusDistance(x, z) - FIRST_ROW - terrace(x, z) * TERRACE_DEPTH;
    }

    /** The flights start where their middle line meets the front of the lowest terrace. */
    static final int FLIGHT_START = (int) Math.round(edge(0));

    /** z where the middle line of a flight crosses the front of terrace {@code k}. */
    static double edge(int k) {
        return -Math.sqrt(Math.pow(FIRST_ROW + k * TERRACE_DEPTH, 2) - FLIGHT_X * FLIGHT_X);
    }

    /** On one of the two straight flights of stairs, their balustrades included. */
    static boolean flight(int x, int z) {
        return Math.abs(Math.abs(x) - FLIGHT_X) <= FLIGHT_HALF + 1 && z <= FLIGHT_START && focusDistance(x, z) < BACK;
    }

    /** On the walkable part of a flight (between its balustrades). */
    static boolean flightWay(int x, int z) {
        return Math.abs(Math.abs(x) - FLIGHT_X) <= FLIGHT_HALF && flight(x, z);
    }

    /**
     * Layer of the walkable block of a flight at {@code z} (the same across the flight): a landing on every terrace,
     * and two stairs climbing north into the next one, on the block of its edge and the block before it.
     */
    static int flightRise(int z) {
        for (int k = ROWS - 1; k >= 0; k--) {
            long edge = Math.round(edge(k));
            if (z <= edge - 1) return rise(k);
            if (z == edge) return rise(k);
            if (z == edge + 1 && k > 0) return rise(k) - 1;
        }
        return 0;
    }

    /** Whether the flight block at {@code z} is a stair rather than a landing. */
    static boolean flightStep(int z) {
        for (int k = 0; k < ROWS; k++) {
            long edge = Math.round(edge(k));
            if (z == edge || k > 0 && z == edge + 1) return true;
        }
        return false;
    }

    /** Floor height of the amphitheatre at a block, terraces and flights; -1 outside it. */
    static int hatcheryRise(int x, int z) {
        int k = terrace(x, z);
        return k < 0 ? -1 : rise(k);
    }

    /**
     * How high the walkable floor of a block stands above the paving: terraces, flights, 0 elsewhere on the square.
     */
    static int floorRise(int x, int z) {
        if (flightWay(x, z)) return flightRise(z);
        return Math.max(0, hatcheryRise(x, z));
    }

    // ------------------------------------------------------------------ eggs

    /** Egg ring of a terrace: the middle of its pedestals, this far into the terrace. */
    static final double EGG_DEPTH = 3.4;
    /** Pedestals keep this far from the middle of a flight and from the end of the terraces (blocks). */
    static final double FLIGHT_CLEAR = 5.2, END_CLEAR = 2.6;
    /** Viewpoints every egg must be seen from: the spawn, the rose's middle and the foot of the hatchery. */
    static final double[][] VIEWS = {{0, 42}, {0, 6}, {0, -8}};

    private static final Point[] EGGS = new Point[100];
    private static final int[] EGG_ROW = new int[100];

    static {
        layEggs();
    }

    /** Free stretches of a row (angle from, angle to, east half only), at egg radius {@code rho}. */
    private static double[][] stretches(double rho) {
        double inner = Math.asin((FLIGHT_X - FLIGHT_CLEAR) / rho), outer = Math.asin((FLIGHT_X + FLIGHT_CLEAR) / rho);
        double end = SECTOR - END_CLEAR / rho;
        List<double[]> out = new ArrayList<>();
        out.add(new double[] {0, inner});
        if (end > outer) out.add(new double[] {outer, end});
        return out.toArray(new double[0][]);
    }

    /** Eggs a row holds, from its free length: 100 in all, more on the longer upper terraces. */
    private static int[] counts() {
        double[] length = new double[ROWS];
        double total = 0;
        for (int k = 0; k < ROWS; k++) {
            double rho = FIRST_ROW + k * TERRACE_DEPTH + EGG_DEPTH;
            for (double[] s : stretches(rho)) length[k] += 2 * (s[1] - s[0]) * rho;
            total += length[k];
        }
        int[] counts = new int[ROWS];
        int given = 0;
        double[] rest = new double[ROWS];
        for (int k = 0; k < ROWS; k++) {
            double exact = 100 * length[k] / total;
            counts[k] = (int) Math.floor(exact / 2) * 2; // even: rows are mirror images
            rest[k] = exact - counts[k];
            given += counts[k];
        }
        while (given < 100) {
            int best = 0;
            for (int k = 1; k < ROWS; k++) if (rest[k] > rest[best]) best = k;
            counts[best] += 2;
            rest[best] -= 2;
            given += 2;
        }
        return counts;
    }

    /**
     * Eggs fill the terraces from the front (the commonest) to the top (the rarest), west to east, mirrored around the
     * north axis. Each row picks how many eggs stand between the flights and how far its eggs are shifted so that, seen
     * from the spawn, the rose and the hatchery's foot, no egg hides behind an egg of a lower row.
     */
    private static void layEggs() {
        int[] counts = counts();
        List<double[]> placed = new ArrayList<>(); // x, z, top height, radius
        int id = 0;
        for (int k = 0; k < ROWS; k++) {
            double rho = FIRST_ROW + k * TERRACE_DEPTH + EGG_DEPTH;
            double[][] parts = stretches(rho);
            int half = counts[k] / 2;
            Point[] best = null;
            double bestScore = -1e9;
            for (int middle = 0; middle <= Math.min(half, 3); middle++) {
                int wing = half - middle;
                if (wing > 0 && parts.length < 2) continue;
                for (int s = 0; s < 16; s++)
                    for (int t = 0; t < (middle == 0 ? 1 : 6); t++) {
                        double shift = .15 + .7 * s / 15, spread = .3 + .65 * t / 5;
                        List<Point> right = new ArrayList<>();
                        // The middle stretch is shared by both halves: its eggs are spread around the axis.
                        double m = parts[0][1];
                        for (int i = 0; i < middle; i++) right.add(cell(rho, m * (i + spread) / middle, k));
                        if (wing > 0) {
                            double a0 = parts[1][0], a1 = parts[1][1];
                            for (int i = 0; i < wing; i++) right.add(cell(rho, a0 + (a1 - a0) * (i + shift) / wing, k));
                        }
                        Point[] row = mirrored(right);
                        if (row == null) continue;
                        double score = score(row, k, placed);
                        if (score > bestScore) {
                            bestScore = score;
                            best = row;
                        }
                    }
            }
            if (best == null) throw new IllegalStateException("No egg layout for terrace " + k);
            java.util.Arrays.sort(best, java.util.Comparator.comparingDouble(p -> focusAngle(p.x(), p.z())));
            for (Point p : best) {
                EGGS[id] = p;
                EGG_ROW[id] = k;
                id++;
                placed.add(new double[] {p.x(), p.z(), rise(k) + 1 + .05 + .94 * eggScaleOf(k), .42 * eggScaleOf(k)});
            }
        }
    }

    /** The block of terrace {@code k} at angle {@code a} that is nearest to the egg ring. */
    private static Point cell(double rho, double a, int k) {
        Point found = null;
        double best = 1e9;
        int x0 = (int) Math.round(rho * Math.sin(a)), z0 = (int) Math.round(-rho * Math.cos(a));
        for (int x = x0 - 2; x <= x0 + 2; x++)
            for (int z = z0 - 2; z <= z0 + 2; z++) {
                if (terrace(x, z) != k) continue;
                double d = Math.abs(terraceDepth(x, z) - EGG_DEPTH) * 2 + Math.abs(focusAngle(x, z) - a) * rho;
                if (d < best) {
                    best = d;
                    found = new Point(x, z);
                }
            }
        return found;
    }

    /** The row with its west half mirrored from the east half; null when two pedestals would touch. */
    private static Point[] mirrored(List<Point> right) {
        List<Point> all = new ArrayList<>();
        for (Point p : right) {
            if (p == null || p.x() < 2) return null;
            all.add(p);
            all.add(new Point(-p.x(), p.z()));
        }
        for (int i = 0; i < all.size(); i++)
            for (int j = i + 1; j < all.size(); j++) {
                Point a = all.get(i), b = all.get(j);
                if (Math.max(Math.abs(a.x() - b.x()), Math.abs(a.z() - b.z())) < 4) return null;
            }
        return all.toArray(new Point[0]);
    }

    /** Smallest sideways gap, over the viewpoints, between a sight line to a new egg and an egg of a lower row. */
    private static double score(Point[] row, int k, List<double[]> placed) {
        double worst = 1e9;
        double s = eggScaleOf(k);
        for (Point p : row)
            for (double[] view : VIEWS) {
                double dx = p.x() - view[0], dz = p.z() - view[1], length = Math.hypot(dx, dz);
                double low = rise(k) + 1 + .05 + .2 * s; // lowest sample on the egg
                for (double[] other : placed) {
                    double t = ((other[0] - view[0]) * dx + (other[1] - view[1]) * dz) / (length * length);
                    if (t <= 0 || t >= 1) continue;
                    double eye = 1.62 + (low - 1.62) * t;
                    if (eye > other[2] + .1) continue; // the sight line passes over it
                    double side = Math.abs((other[0] - view[0]) * dz - (other[1] - view[1]) * dx) / length;
                    worst = Math.min(worst, side - other[3] - .42 * s * t);
                }
            }
        return worst;
    }

    private static float eggScaleOf(int row) {
        return 2.0f + .06f * row;
    }

    /** Block of the pedestal of egg {@code id} (0..99); the rarest stand highest. */
    static Point egg(int id) {
        return EGGS[id];
    }

    /** Terrace of egg {@code id}. */
    static int eggRow(int id) {
        return EGG_ROW[id];
    }

    /** Index of the egg on this pedestal block, or -1. */
    static int eggAt(int x, int z) {
        for (int i = 0; i < EGGS.length; i++) if (EGGS[i].x == x && EGGS[i].z == z) return i;
        return -1;
    }

    /** The egg whose 3×3 pedestal covers this block, or -1. */
    static int pedestalAt(int x, int z) {
        for (int i = 0; i < EGGS.length; i++)
            if (Math.abs(EGGS[i].x - x) <= 1 && Math.abs(EGGS[i].z - z) <= 1) return i;
        return -1;
    }

    /** How big the egg model is drawn (about this many blocks tall); higher terraces are farther away. */
    static float eggScale(int id) {
        return eggScaleOf(EGG_ROW[id]);
    }

    /** Height above the paving's top of the top of a pedestal (the egg stands on it). */
    static int pedestalTop(int id) {
        return rise(EGG_ROW[id]) + 1;
    }

    /** Unit vector from the egg towards the rose's middle. */
    private static double[] inward(int id) {
        Point egg = EGGS[id];
        double d = focusDistance(egg.x, egg.z);
        return new double[] {-egg.x / d, -egg.z / d};
    }

    /**
     * Where the plaque of an egg hangs: on the face of its pedestal turned to the rose (centre of the text, height
     * above the paving's top) and the yaw the plaque faces.
     */
    static Spot plaque(int id) {
        Point egg = EGGS[id];
        double[] in = inward(id);
        double reach = 1.52 / Math.max(Math.abs(in[0]), Math.abs(in[1]));
        double x = egg.x + in[0] * reach, z = egg.z + in[1] * reach;
        float yaw = (float) Math.toDegrees(Math.atan2(-in[0], in[1]));
        return new Spot(x, pedestalTop(id) - .62, z, yaw, 0);
    }

    private static final Point[] LANDINGS = new Point[100];

    static {
        for (int id = 0; id < 100; id++) LANDINGS[id] = findLanding(id);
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
        double[] in = inward(id);
        double ix = egg.x + in[0] * 2.9, iz = egg.z + in[1] * 2.9;
        Point found = null;
        double best = 2.5;
        for (int x = egg.x - 4; x <= egg.x + 4; x++)
            for (int z = egg.z - 4; z <= egg.z + 4; z++) {
                double distance = Math.hypot(x - ix, z - iz);
                if (distance < best
                        && terrace(x, z) == EGG_ROW[id]
                        && pedestalAt(x, z) < 0
                        && !flight(x, z)
                        && terraceDepth(x, z) < EGG_DEPTH - 1) {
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
        return look(at.x, floorRise(at.x, at.z), at.z, egg.x, pedestalTop(id) + .9, egg.z);
    }

    /**
     * The egg a player at {@code x, y, z} (y = feet above the paving's top) points at: on the player's own terrace,
     * within reach, preferring the one in front. -1 when none.
     */
    static int eggNear(double x, double y, double z, double dirX, double dirZ) {
        double px = x + dirX * .8, pz = z + dirZ * .8;
        int found = -1;
        double best = 3.4;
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

    /** Inside the Colosseum: the square, the halls and the passages inside the wall (players outside go to the spawn). */
    static boolean contains(double x, double z) {
        return Math.hypot(x, z) < PASSAGE_OUT + .5;
    }

    static int localX(int x) {
        return Math.floorMod(x + 128, SPACING) - 128;
    }

    private Colosseum() {}
}
