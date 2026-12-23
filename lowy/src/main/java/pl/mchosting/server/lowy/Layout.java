package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Where everything is in the game world. The stand faces south (+z) into a long tunnel: one
 * hunting zone after another, each with its own floor, walls and ceiling. Behind the stand are the
 * plaza and the players' bases: a pen and a yard with the owner's own training board.
 *
 * <pre>
 *  z -51 .. -32  garden
 *  z -31 .. -29  path
 *  z -28 ..  -9  five bases (pen, then yard right behind the plaza)
 *  z  -8 ..  -1  plaza with the spawn
 *  z   0 ..   6  stand
 *  z   7 .. 1356  tunnel (x -29..29), fields from z 12, 84 blocks per zone, 6 blocks below the stand
 * </pre>
 */
final class Layout {

    /** Floor block of the stand, plaza and pens; players stand one higher. */
    static final int STAND_Y = 63;
    /** Floor block of the fields. */
    static final int FIELD_Y = 57;

    static final int PLATFORM_MIN_X = -64;
    static final int PLATFORM_MAX_X = -PLATFORM_MIN_X;
    static final int PLATFORM_MIN_Z = -51;
    static final int PLATFORM_MAX_Z = 6;
    static final int STAND_MIN_Z = 0;
    static final int PATH_MIN_Z = -31;
    static final int PATH_MAX_Z = -29;

    static final int FIELD_MIN_X = -28;
    static final int FIELD_MAX_X = 28;
    static final int FIRST_ZONE_Z = 12;
    static final int ZONE_DEPTH = 84;
    /** The gate at the start of each zone is this many blocks thick; animals keep off it. */
    static final int GATE_DEPTH = 3;
    /** The tunnel starts right after the stand. */
    static final int TUNNEL_START_Z = PLATFORM_MAX_Z + 1;
    /** Ceiling block of the tunnel. */
    static final int TUNNEL_TOP_Y = FIELD_Y + 35;
    /** Animals flying above this go back down. */
    static final int ANIMAL_MAX_Y = TUNNEL_TOP_Y - 3;
    /** Players stop at the front edge of the stand and at the lane's railing. */
    static final double STAND_EDGE_Z = PLATFORM_MAX_Z + 0.7;

    /** Players below this fell off the stand and go back to the spawn. */
    static final int FALL_Y = STAND_Y - 2;

    static final Point SPAWN = new Point(0.5, STAND_Y + 1, -3.5);

    static final int PLOT_COUNT = 5;
    static final int PLOT_STEP_X = 17;
    private static final int FIRST_PLOT_X = -(PLOT_COUNT / 2 * PLOT_STEP_X + Plot.WIDTH / 2);
    private static final int YARD_Z = PATH_MAX_Z + 1 + Plot.PEN_DEPTH;

    /**
     * When every base of a map is taken, another copy of the whole map is built this many blocks (whole chunks)
     * east. All other coordinates here are of map 0; add {@link #arenaOffset} for the others.
     */
    static final int ARENA_SPACING = 512;
    /** Last complete tunnel inside the Minecraft coordinate limit, including terrain margin. */
    static final int MAX_ARENAS = (29_999_984 - 128) / ARENA_SPACING + 1;

    private Layout() {}

    /** How far east map {@code index} is from map 0. */
    static int arenaOffset(int index) {
        return index * ARENA_SPACING;
    }

    /** The map a spot belongs to (the nearest one). */
    static int arenaAt(double x) {
        return Math.max(0, (int) Math.floor((x + ARENA_SPACING / 2.0) / ARENA_SPACING));
    }

    static int zoneStartZ(Zone zone) {
        return FIRST_ZONE_Z + zone.ordinal() * ZONE_DEPTH;
    }

    static int zoneEndZ(Zone zone) {
        return zoneStartZ(zone) + ZONE_DEPTH - 1;
    }

    static int fieldsEndZ() {
        Zone[] zones = Zone.values();
        return zoneEndZ(zones[zones.length - 1]);
    }

    /** True if the spot is in the tunnel (or right in front of it). */
    static boolean overFields(double x, double z) {
        return x >= FIELD_MIN_X - 2 && x <= FIELD_MAX_X + 3 && z >= TUNNEL_START_Z;
    }

    /** Players cannot walk past the front edge of the stand. An invisible wall: arrows still fly. */
    static boolean beyondStand(double z) {
        return z > STAND_EDGE_Z;
    }

    /**
     * The front board of the stand, over the tunnel: stepping on it starts aiming mode.
     */
    static boolean onBoard(double x, double z) {
        return z >= PLATFORM_MAX_Z && x >= FIELD_MIN_X && x < FIELD_MAX_X + 1;
    }

    /** In aiming mode the camera moves along the tunnel up to here: just before the locked zones. */
    static double aimMaxZ(Zone farthest) {
        return arrowLimitZ(farthest) - 2;
    }

    /** Where the camera of aiming mode starts, and arrows count their distance from. */
    static final double AIM_START_Z = PLATFORM_MAX_Z + 0.5;

    /** Height of the camera in aiming mode. */
    static final double AIM_Y = STAND_Y + 1;

    /** Zone of the field at this spot, empty off the fields. */
    static Optional<Zone> zoneAt(double x, double z) {
        if (x < FIELD_MIN_X || x >= FIELD_MAX_X + 1 || z < FIRST_ZONE_Z) {
            return Optional.empty();
        }
        int index = (int) Math.floor((z - FIRST_ZONE_Z) / ZONE_DEPTH);
        Zone[] zones = Zone.values();
        return index < zones.length ? Optional.of(zones[index]) : Optional.empty();
    }

    /** Arrows of a player whose farthest zone is {@code farthest} vanish past this z. */
    static double arrowLimitZ(Zone farthest) {
        return zoneEndZ(farthest) + 1;
    }

    /** Where a zone's big sign floats: high up in the tunnel, just before the zone's gate (and on the red wall). */
    static Point zoneLabel(Zone zone) {
        return new Point(0.5, FIELD_Y + 15, zoneStartZ(zone) - 0.4);
    }

    /** The base whose training board has this block, or -1. */
    static int boardOwnerPlot(int x, int y, int z) {
        for (Plot plot : plots()) {
            if (plot.isBoard(x, y, z)) {
                return plot.index();
            }
        }
        return -1;
    }

    /** The base (pen or yard) at this spot, or -1. */
    static int plotAt(double x, double z) {
        for (Plot plot : plots()) {
            if (plot.contains(x, z)) {
                return plot.index();
            }
        }
        return -1;
    }

    /** The base whose training spot is this floor block, or -1. */
    static int spotPlot(int x, int z) {
        for (Plot plot : plots()) {
            if (plot.spotX() == x && plot.trainingZ() == z) {
                return plot.index();
            }
        }
        return -1;
    }

    static boolean hasRoom(int players) {
        return players < PLOT_COUNT;
    }

    static Plot plot(int index) {
        if (index < 0 || index >= PLOT_COUNT) {
            throw new IllegalArgumentException("No plot " + index);
        }
        int x = FIRST_PLOT_X + index * PLOT_STEP_X;
        return new Plot(index, x, YARD_Z, YARD_Z - Plot.PEN_DEPTH, false);
    }

    static List<Plot> plots() {
        List<Plot> plots = new ArrayList<>();
        for (int i = 0; i < PLOT_COUNT; i++) {
            plots.add(plot(i));
        }
        return plots;
    }

    /** Land around the stand and along the tunnel, so nobody looks into the void. */
    static final int TERRAIN_MARGIN = 22;

    static int terrainMinX() {
        return PLATFORM_MIN_X - TERRAIN_MARGIN;
    }

    static int terrainMaxX() {
        return PLATFORM_MAX_X + TERRAIN_MARGIN;
    }

    static int terrainMinZ() {
        return PLATFORM_MIN_Z - TERRAIN_MARGIN;
    }

    static int terrainMaxZ() {
        return fieldsEndZ() + 10;
    }

    /** The land beside the tunnel ends here, after the first two zones: around the others is only sky. */
    static final int OUTSIDE_MAX_Z = FIRST_ZONE_Z + 2 * ZONE_DEPTH - 1;

    /** Chunks that hold the whole map, as {minX, minZ, maxX, maxZ} in chunk coordinates. */
    static int[] chunkBounds() {
        return new int[] {
            Math.floorDiv(terrainMinX() - 2, 16),
            Math.floorDiv(terrainMinZ() - 2, 16),
            Math.floorDiv(terrainMaxX() + 2, 16),
            Math.floorDiv(terrainMaxZ() + 3, 16)
        };
    }
}
