package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Where everything is in the game world. The stand faces south (+z) into a long tunnel: one
 * hunting zone after another, each with its own floor, walls and ceiling. Behind the stand are the
 * plaza and the players' bases: a pen and a yard with the owner's own training dummy.
 *
 * <pre>
 *  z -51 .. -32  bases, row 2 (pen, then yard with the training dummy)
 *  z -31 .. -27  path
 *  z -26 ..  -7  bases, row 1 (pen, then yard right behind the plaza)
 *  z  -6 ..  -1  plaza with the spawn
 *  z   0 ..   6  stand
 *  z   7 .. 972  tunnel (x -21..21), fields from z 12, 60 blocks per zone, 6 blocks below the stand
 * </pre>
 */
final class Layout {

    /** Floor block of the stand, plaza and pens; players stand one higher. */
    static final int STAND_Y = 63;
    /** Floor block of the fields. */
    static final int FIELD_Y = 57;

    static final int PLATFORM_MIN_X = -46;
    static final int PLATFORM_MAX_X = 58;
    static final int PLATFORM_MIN_Z = -51;
    static final int PLATFORM_MAX_Z = 6;
    static final int STAND_MIN_Z = 0;
    static final int PATH_MIN_Z = -31;
    static final int PATH_MAX_Z = -27;

    static final int FIELD_MIN_X = -20;
    static final int FIELD_MAX_X = 20;
    static final int FIRST_ZONE_Z = 12;
    static final int ZONE_DEPTH = 60;
    /** The gate at the start of each zone is this many blocks thick; animals keep off it. */
    static final int GATE_DEPTH = 3;
    /** The tunnel starts right after the stand. */
    static final int TUNNEL_START_Z = PLATFORM_MAX_Z + 1;
    /** Ceiling block of the tunnel. */
    static final int TUNNEL_TOP_Y = FIELD_Y + 21;
    /** Animals flying above this go back down. */
    static final int ANIMAL_MAX_Y = TUNNEL_TOP_Y - 3;
    /** Players stop at the front edge of the stand and at the lane's railing. */
    static final double STAND_EDGE_Z = PLATFORM_MAX_Z + 0.7;

    /** Players below this fell off the stand and go back to the spawn. */
    static final int FALL_Y = STAND_Y - 2;

    static final Point SPAWN = new Point(0.5, STAND_Y + 1, -3.5);

    static final int PLOT_COUNT = 12;
    private static final int PLOTS_PER_ROW = 6;
    private static final int FIRST_PLOT_X = -44;
    private static final int PLOT_STEP_X = 17;
    private static final int ROW1_YARD_Z = -11;
    private static final int ROW2_YARD_Z = -36;

    /**
     * When every base of a map is taken, another copy of the whole map is built this many blocks (whole chunks)
     * east. All other coordinates here are of map 0; add {@link #arenaOffset} for the others.
     */
    static final int ARENA_SPACING = 512;
    /** At most this many copies of the map. */
    static final int MAX_ARENAS = 8;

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
        return new Point(0.5, TUNNEL_TOP_Y - 7, zoneStartZ(zone) - 0.4);
    }

    /** The base whose dummy has this block, or -1. */
    static int dummyOwnerPlot(int x, int y, int z) {
        for (Plot plot : plots()) {
            if (plot.isDummy(x, y, z)) {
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

    static Plot plot(int index) {
        if (index < 0 || index >= PLOT_COUNT) {
            throw new IllegalArgumentException("No plot " + index);
        }
        int column = index % PLOTS_PER_ROW;
        boolean firstRow = index < PLOTS_PER_ROW;
        int x = FIRST_PLOT_X + column * PLOT_STEP_X;
        if (firstRow) {
            return new Plot(index, x, ROW1_YARD_Z, ROW1_YARD_Z - Plot.PEN_DEPTH, false);
        }
        return new Plot(index, x, ROW2_YARD_Z, ROW2_YARD_Z - Plot.PEN_DEPTH, false);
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
