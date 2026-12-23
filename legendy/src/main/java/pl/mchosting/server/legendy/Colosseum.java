package pl.mchosting.server.legendy;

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
 * <p>Plan: the hatchery's display follows the northern arc, the armoury (forge) is built into the west wall and the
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
        ARMOR,
        ALCHEMIST,
        COMPANIONS,
        GUILD,
        CHALLENGES,
        RANKING
    }

    /** The compass lands this far north of the rose for the hatchery: in the middle of its alley. */
    static final int HATCHERY_LANDING = 43;

    /** Where the compass lands for {@code stand}. */
    static Spot spot(Stand stand) {
        return switch (stand) {
            case SPAWN -> new Spot(0, 0, 42, 180, -8);
            case CENTER -> new Spot(0, 0, -10, 180, -10);
            case HATCHERY -> new Spot(0, 0, -HATCHERY_LANDING, 180, -8);
            case ARMORY -> facing(HOSTS[KUZNIA], 10, 0);
            case ARMOR -> before(ARMOR_STATION);
            case ALCHEMIST -> before(ALCHEMIST_STATION);
            case COMPANIONS -> facing(HOSTS[EWOLUCJE], 10, 0);
            case GUILD -> facing(HOSTS[GILDIA], 10, 0);
            case CHALLENGES -> facing(HOSTS[PROBY], 10, 0);
            case RANKING -> facing(HOSTS[REKORDY], 5, 0);
        };
    }

    /** Seven blocks before the keeper of a station by the road, eyes on him. */
    private static Spot before(int station) {
        Spot keeper = keeper(station);
        double[] f = stationFront(station);
        double x = Math.rint(keeper.x + f[0] * 7), z = Math.rint(keeper.z + f[1] * 7);
        return look(x, 0, z, keeper.x, 1.9, keeper.z);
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
     * The spot next to (x, z), counted from the middle of the square, that is {@code clear} blocks away from every keeper;
     * null when that one is free already.
     */
    static double[] beside(double x, double z, double clear) {
        for (double[] keeper : KEEPERS) {
            double dx = x - keeper[0], dz = z - keeper[1], off = Math.hypot(dx, dz);
            if (off >= clear) continue;
            if (off < 1e-3) return new double[] {keeper[0], keeper[1] + clear};
            return new double[] {keeper[0] + dx / off * clear, keeper[1] + dz / off * clear};
        }
        return null;
    }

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
        new Showpiece("egg", 0, 21, -59, 7, 180, 18),
        // Icons floating over the entrances (Fiq 2026-12-20, like the machines in Łowcy): a big one over each front,
        // seen from the whole square. Only the two trading halls repeat their icon over the side doors.
        entrance("sword", ARMORY),
        entrance("book", COMPANIONS),
        entrance("crest", GUILD),
        entrance("trophy", CHALLENGES),
        side("sword", ARMORY, -1),
        side("sword", ARMORY, 1),
        side("book", COMPANIONS, -1),
        side("book", COMPANIONS, 1),
        // Over the two stations (Fiq 2026-12-21); the fountain stays low so it hides no egg from the spawn.
        new Showpiece("sword", -22, 8.5, -21, 6.5f, 0, 24),
        new Showpiece("book", 22, 8.5, -21, 6f, 0, 24)
    };

    private static Showpiece entrance(String model, Frame hall) {
        // Fiq 2026-12-21: "powinny być większe i znacznie bardziej widoczne".
        // High enough to clear the gable of the forge.
        return new Showpiece(model, hall.x(0, -3), 23, hall.z(0, -3), 7.5f, hall.yaw(), 26);
    }

    /** Over the side door of a hall ({@link LobbyHall#doors}), just outside the wall. */
    private static Showpiece side(String model, Frame hall, int s) {
        return new Showpiece(
                model,
                hall.x(s * (LobbyHall.SIDE + 1), 4),
                7.8,
                hall.z(s * (LobbyHall.SIDE + 1), 4),
                3.4f,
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
        new Sign(0, 12, -51),
        before(ARMORY, 3.6),
        new Sign(DUMMY.x() + 4, 2.6, DUMMY.z() + 4),
        new Sign(COMPANIONS.x(0, -9), 3.6, COMPANIONS.z(0, -9)), // before the glasshouse's gate
        before(GUILD, 3.6),
        before(CHALLENGES, 3.6),
        new Sign(BOARD_EAST.x(), 6.6, BOARD_EAST.z()),
        new Sign(CHALLENGES.x(-5, 5), 4.2, CHALLENGES.z(-5, 5))
    };

    // ------------------------------------------------------------------ hatchery

    /**
     * The hatchery's display ends at this angle from north (seen from the rose's middle); beyond it stand its side
     * walls. The ring wall opens its upper gallery onto the seats behind the display inside this sector.
     */
    static final double SECTOR = Math.toRadians(58);

    static double focusDistance(double x, double z) {
        return Math.hypot(x, z);
    }

    /** Angle from north as seen from the rose's middle, positive towards east. */
    static double focusAngle(double x, double z) {
        return Math.atan2(x, -z);
    }

    /** On the hatchery's display and what stands behind it (steps, back wall, seats), not the alley in front. */
    static boolean hatchery(double x, double z) {
        double d = focusDistance(x, z);
        return z < 0 && d >= HatcheryLayout.FRONT && d < WALL_INNER && Math.abs(focusAngle(x, z)) <= SECTOR;
    }

    // ------------------------------------------------------------------ stations and the middle

    /**
     * Big open stations, round plates of radius {@link #STATION_RADIUS} with nothing around them. Two are on the way from
     * the rose to the eggs (Fiq 2026-12-21, instead of five small stands in front of the eggs), a big model floating
     * above each: the forge station in the west (anvil and grindstone, the smith's hologram) and the companions' station
     * in the east (enchanting table and shelves, the druid's hologram). The third is by the road from the gate, on the
     * right of everybody who comes in and beside every sight line from the spawn to the eggs: the armourer (Fiq
     * 2026-12-23: "odzielnie zbrojowego npc"), see {@link Armourer}. The fourth is opposite him, on the left: the
     * alchemist (Fiq 2026-12-23: "nowy NPC-tka alchemika trzeba dać"), see {@link Alchemist}.
     */
    static final Point[] STATIONS = {new Point(-22, -21), new Point(22, -21), new Point(13, 24), new Point(-13, 24)};

    static final int FORGE_STATION = 0, BOOK_STATION = 1, ARMOR_STATION = 2, ALCHEMIST_STATION = 3, STATION_RADIUS = 5;

    /** What the stations face: the rose, and the two by the road the way on which players come from the gate. */
    private static final Point[] STATION_LOOKS = {new Point(0, 0), new Point(0, 0), new Point(2, 36), new Point(-2, 36)
    };

    /** Unit vector {x, z} from a station towards what it faces: its front. */
    static double[] stationFront(int station) {
        Point p = STATIONS[station], to = STATION_LOOKS[station];
        double dx = to.x() - p.x(), dz = to.z() - p.z(), length = Math.hypot(dx, dz);
        return new double[] {dx / length, dz / length};
    }

    /** Where the keeper stands: at the back of the plate, looking over its front. */
    static Spot keeper(int station) {
        Point p = STATIONS[station];
        double[] f = stationFront(station);
        return look(p.x() - f[0] * 2.5, 0, p.z() - f[1] * 2.5, p.x() + f[0] * 6, 1.6, p.z() + f[1] * 6);
    }

    /** Where the armourer's dummy stands, on his left: it shows the armour sets. */
    static Spot armorStand() {
        return beside(ARMOR_STATION, 1);
    }

    /** Where the alchemist's stand with his wares is, on his right: away from the road too, so that it hides no egg. */
    static Spot wareStand() {
        return beside(ALCHEMIST_STATION, -1);
    }

    /** Three blocks beside the axis of a plate: to the left of its keeper, or with {@code side} -1 to his right. */
    private static Spot beside(int station, int side) {
        Point p = STATIONS[station];
        double[] f = stationFront(station);
        double x = p.x() - f[0] + f[1] * 3 * side, z = p.z() - f[1] - f[0] * 3 * side;
        return look(x, 0, z, x + f[0] * 6, 1.6, z + f[1] * 6);
    }

    /** Everybody who keeps a station, {x, z}. */
    private static final double[][] KEEPERS = keepers();

    private static double[][] keepers() {
        double[][] all = new double[HOSTS.length + STATIONS.length][];
        for (int i = 0; i < HOSTS.length; i++) all[i] = new double[] {HOSTS[i].x, HOSTS[i].z};
        for (int i = 0; i < STATIONS.length; i++) {
            Spot spot = keeper(i);
            all[HOSTS.length + i] = new double[] {spot.x(), spot.z()};
        }
        return all;
    }

    /**
     * The altar of the rainbow egg ({@link RainbowStand}), on the road from the rose to the hatchery: a round plate with
     * a low altar, {@link #RAINBOW_TOP} blocks high. The egg floats over it, higher than any sight line from the square to
     * the hundred eggs, so it hides none of them.
     */
    static final Point RAINBOW = new Point(0, -32);

    static final int RAINBOW_RADIUS = 4, RAINBOW_TOP = 1;

    /** Where the compass and an opening from afar bring a player: before the altar, eyes on the egg. */
    static final Spot RAINBOW_LANDING = new Spot(RAINBOW.x(), 0, RAINBOW.z() + 6.0, 180, -10);

    /** The fountain in the middle of the rose: basin radius and the height of its column. */
    static final double FOUNTAIN = 6.5;

    static final int COLUMN = 1;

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
