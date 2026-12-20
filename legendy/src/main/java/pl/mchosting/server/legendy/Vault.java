package pl.mchosting.server.legendy;

/**
 * Where the rooms of a mapped dungeon stand. Coordinates are local: {@code x} from the middle of the expedition's
 * strip of the world, {@code row} counted in blocks from the entrance hall towards the boss (north).
 *
 * <p>Every floor is a cross gallery followed by its rooms: three wide halls side by side, or one round arena for the
 * mini-boss and the boss. The gallery is where the party picks the next door.
 */
final class Vault {
    enum Cell {
        NONE,
        FLOOR,
        WALL,
        DOOR,
        PATH,
        NEST,
        RIM,
        PILLAR
    }

    /** Distance between the middles of two neighbouring lanes. */
    static final int LANE = 56;
    /** A hall reaches this far from its middle: 45 by 35 blocks inside. */
    static final int HALF_X = 22, HALF_Z = 17;

    static final int GALLERY = 7, PITCH = GALLERY + 2 * HALF_Z + 3, ENTRY = 13;
    static final int EDGE = 81, HALL = 7, ARENA = 13;
    /**
     * World z of row 0 of the first dungeon, north of every old hall; each dungeon gets its own stretch. Move it
     * whenever the layout changes: chunks a server already generated keep the old layout forever.
     */
    static final int ORIGIN = -30000, SPAN = 400, MARGIN = 8;

    /** Spawn points of later waves, as offsets from the middle of a hall. */
    static final int[][] NESTS = {{-16, -11}, {16, -11}, {-16, 11}, {16, 11}, {0, 13}};
    /** Index of the first of the two far nests that hold the spawners of an elite hall. */
    static final int SPAWNERS = 2;

    private Vault() {}

    static int originZ(int level) {
        return ORIGIN - level * SPAN;
    }

    /** The dungeon whose stretch of the world holds this z, or -1 outside all of them. */
    static int level(int z) {
        int level = Math.floorDiv(ORIGIN + MARGIN - z, SPAN);
        return z > ORIGIN + MARGIN || level > 49 ? -1 : level;
    }

    static int row(int level, int z) {
        return originZ(level) - z;
    }

    static boolean arena(int floor) {
        return floor == Chart.GUARDIAN_FLOOR || floor == Chart.BOSS_FLOOR;
    }

    /** First row of the gallery in front of a floor. */
    static int gallery(int floor) {
        return ENTRY + floor * PITCH;
    }

    /** Row of the wall with the doors into a floor's rooms. */
    static int south(int floor) {
        return gallery(floor) + GALLERY;
    }

    static int middle(int floor) {
        return south(floor) + 1 + HALF_Z;
    }

    /** Row of the wall with the doors out of a floor's rooms. */
    static int north(int floor) {
        return gallery(floor) + PITCH - 1;
    }

    static int laneX(int lane) {
        return (lane - Chart.MIDDLE) * LANE;
    }

    /** Local x of the room on this floor and lane; arenas always stand in the middle. */
    static int roomX(int floor, int lane) {
        return floor < 0 || arena(floor) ? 0 : laneX(lane);
    }

    static int nearestLane(int x) {
        return Math.clamp(Math.floorDiv(x + LANE / 2, LANE) + Chart.MIDDLE, 0, Chart.LANES - 1);
    }

    static Cell cell(int x, int row) {
        if (row < ENTRY - 1) {
            if (row < -1 || Math.abs(x) > HALL + 1) return Cell.NONE;
            return row == -1 || Math.abs(x) == HALL + 1 ? Cell.WALL : Cell.FLOOR;
        }
        if (Math.abs(x) > EDGE) return Cell.NONE;
        if (row == ENTRY - 1) return Math.abs(x) <= 1 ? Cell.DOOR : Cell.WALL;
        int floor = (row - ENTRY) / PITCH, step = (row - ENTRY) % PITCH;
        if (floor > Chart.BOSS_FLOOR) return Cell.NONE;
        if (step < GALLERY) return Math.abs(x) == EDGE ? Cell.WALL : Cell.PATH;
        boolean arena = arena(floor);
        int local = arena ? x : x - laneX(nearestLane(x));
        // Nothing stands behind the boss arena, so there is no wall or door row there.
        if (step == PITCH - 1 && floor == Chart.BOSS_FLOOR) return Cell.NONE;
        if (step == GALLERY || step == PITCH - 1) return Math.abs(local) <= 1 ? Cell.DOOR : Cell.WALL;
        int depth = step - GALLERY - 1 - HALF_Z;
        if (arena) {
            int r = x * x + depth * depth;
            if (r <= ARENA * ARENA + 6) return Cell.FLOOR;
            boolean corridor = depth < 0 || floor != Chart.BOSS_FLOOR;
            if (corridor && Math.abs(x) <= 1) return Cell.FLOOR;
            return r <= (ARENA + 2) * (ARENA + 2) || corridor && Math.abs(x) == 2 ? Cell.WALL : Cell.NONE;
        }
        if (Math.abs(local) > HALF_X + 1) return Cell.NONE;
        if (Math.abs(local) == HALF_X + 1) return Cell.WALL;
        for (int[] nest : NESTS) {
            int reach = Math.max(Math.abs(local - nest[0]), Math.abs(depth - nest[1]));
            if (reach <= 1) return reach == 0 ? Cell.NEST : Cell.RIM;
        }
        return obstacle(floor + nearestLane(x), Math.abs(local), Math.abs(depth)) ? Cell.PILLAR : Cell.FLOOR;
    }

    /**
     * Whether a pillar stands this far from the middle of a hall. Halls come in three shapes, so two rooms in a row
     * rarely look the same. All of them are short pillars: enemies walk straight at players and would get stuck
     * behind a long wall.
     */
    static boolean obstacle(int hall, int u, int v) {
        return switch (hall % 3) {
            case 0 -> (u == 8 || u == 9) && (v == 5 || v == 6);
            case 1 -> (u == 13 || u == 14) && v <= 1 || (u == 6 || u == 7) && (v == 8 || v == 9);
            default -> (u == 11 || u == 12) && (v == 9 || v == 10) || (u == 9 || u == 10) && v <= 1;
        };
    }
}
