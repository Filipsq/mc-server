package pl.mchosting.server.legendy;

import pl.mchosting.server.legendy.Wilds.Shape;

/**
 * Where the rooms of a mapped dungeon stand. Coordinates are local: {@code x} from the middle of the expedition's
 * strip of the world, {@code row} counted in blocks from the middle of the entrance glade towards the boss (north).
 *
 * <p>Rooms lie on a grid, one row of three lanes for every floor; the entrance, the mini-boss and the boss have only the
 * middle lane. The party goes from room to room through portals (see {@link Crossing}), so nothing joins them. What a
 * room looks like is up to {@link Wilds}.
 */
final class Vault {
    /** Distance between the middles of two neighbouring lanes, and of two floors. */
    static final int LANE = 2 * WildCanvas.HALF_X, PITCH = 2 * WildCanvas.HALF_Z;
    /** A hall reaches this far from its middle: 45 by 35 blocks inside. */
    static final int HALF_X = 22, HALF_Z = 17;

    /**
     * World z of row 0 of the first dungeon, north of every old hall; each dungeon gets its own stretch. Move it
     * whenever the layout changes: chunks a server already generated keep the old layout forever.
     */
    static final int ORIGIN = -150000, SPAN = 9 * PITCH + 8;

    /** Spawn points of later waves, as offsets from the middle of a hall: east and north. */
    static final int[][] NESTS = {{-15, -10}, {15, -10}, {-15, 10}, {15, 10}, {0, 12}};
    /** Index of the first of the two far nests that hold the spawners of an elite hall. */
    static final int SPAWNERS = 2;

    private Vault() {}

    /**
     * Where the portal out of the dungeon stands, as an offset from the middle of the room (east, south): on the left,
     * away from the portals to the next rooms, on ground that is clear in every room.
     */
    static int[] wayOut(int floor) {
        return single(floor) ? new int[] {-10, 0} : new int[] {-12, -Crossing.DEPTH};
    }

    static int originZ(int level) {
        return ORIGIN - level * SPAN;
    }

    /** The dungeon whose stretch of the world holds this z, or -1 outside all of them. */
    static int level(int z) {
        int level = Math.floorDiv(ORIGIN + WildCanvas.HALF_Z - z, SPAN);
        return level < 0 || level > 49 ? -1 : level;
    }

    static boolean arena(int floor) {
        return floor == Chart.GUARDIAN_FLOOR || floor == Chart.BOSS_FLOOR;
    }

    /** Row of the middle of the rooms on a floor; the entrance glade is floor -1. */
    static int middle(int floor) {
        return (floor + 1) * PITCH;
    }

    static int laneX(int lane) {
        return (lane - Chart.MIDDLE) * LANE;
    }

    /** Local x of the room on this floor and lane; arenas always stand in the middle. */
    static int roomX(int floor, int lane) {
        return single(floor) ? 0 : laneX(lane);
    }

    private static boolean single(int floor) {
        return floor < 0 || arena(floor);
    }

    /** The region whose lord is too big for the round arena and waits in a lair of his own. */
    static final int GIANT = 2;

    /** Whether the boss of this dungeon is fought in a {@link Lair}. */
    static boolean lair(int level) {
        return level / 5 == GIANT;
    }

    static Shape shape(int level, int floor) {
        if (floor == Chart.BOSS_FLOOR && lair(level)) return Shape.LAIR;
        return single(floor) ? Shape.ARENA : Shape.HALL;
    }

    /** Which look a room gets (see {@link Wilds#room}); for halls also the layout of the pillars. */
    static int variant(int floor, int lane) {
        return single(floor) ? floor + 1 : (floor + lane) % 3 + 3 * (floor % 2);
    }

    /** Writes the blocks of one column of the world, given the world z and the local x of the strip. */
    static void column(int level, int x, int z, Lobby.Column out) {
        int row = originZ(level) - z;
        // The middle of a room is at its row, and world z grows the other way.
        int floor = Math.floorDiv(row + WildCanvas.HALF_Z, PITCH) - 1;
        if (floor < Chart.ENTRANCE || floor > Chart.BOSS_FLOOR) return;
        int lane = Math.floorDiv(x + WildCanvas.HALF_X, LANE) + Chart.MIDDLE;
        if (lane < 0 || lane >= Chart.LANES || single(floor) && lane != Chart.MIDDLE) return;
        Wilds.room(level, shape(level, floor), variant(floor, lane)).column(x - laneX(lane), middle(floor) - row, out);
    }

    /**
     * Whether a pillar stands this far from the middle of a hall. Halls come in three shapes, so two rooms in a row
     * rarely look the same. All of them are short pillars: enemies walk straight at players and would get stuck
     * behind a long wall.
     */
    static boolean obstacle(int hall, int u, int v) {
        return switch (hall % 3) {
            case 0 -> (u == 8 || u == 9) && (v == 5 || v == 6);
            case 1 -> (u == 13 || u == 14) && v <= 1 || (u == 6 || u == 7) && (v == 11 || v == 12);
            default -> (u == 11 || u == 12) && (v == 11 || v == 12) || (u == 9 || u == 10) && v <= 1;
        };
    }
}
