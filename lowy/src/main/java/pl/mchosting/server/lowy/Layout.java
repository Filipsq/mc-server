package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Where everything is in the game world. The stand faces south (+z) over the hunting fields, one
 * zone after another; behind it are the plaza and the players' pens, and to the east the training
 * lane with its target.
 *
 * <pre>
 *  z -51 .. -36  pens, row 2
 *  z -35 .. -31  path
 *  z -30 .. -20  pens, row 1
 *  z -19 ..  -1  plaza with the spawn
 *  z   0 ..   6  stand                   x 42..56: training lane, target at z 28
 *  z  12 .. 161  fields, 25 blocks per zone, 6 blocks below the stand
 * </pre>
 */
final class Layout {

    /** Floor block of the stand, plaza and pens; players stand one higher. */
    static final int STAND_Y = 63;
    /** Floor block of the fields. */
    static final int FIELD_Y = 57;

    static final int PLATFORM_MIN_X = -41;
    static final int PLATFORM_MAX_X = 58;
    static final int PLATFORM_MIN_Z = -51;
    static final int PLATFORM_MAX_Z = 6;
    static final int STAND_MIN_Z = 0;
    static final int PATH_MIN_Z = -35;
    static final int PATH_MAX_Z = -31;

    static final int FIELD_MIN_X = -36;
    static final int FIELD_MAX_X = 36;
    static final int FIRST_ZONE_Z = 12;
    static final int ZONE_DEPTH = 25;

    static final int LANE_MIN_X = 42;
    static final int LANE_MAX_X = 56;
    static final int LANE_MIN_Z = 7;
    static final int LANE_MAX_Z = 30;
    /** Players shoot from in front of this railing. */
    static final int LANE_RAILING_Z = 10;

    static final int TARGET_MIN_X = 47;
    static final int TARGET_MAX_X = 51;
    static final int TARGET_MIN_Y = STAND_Y + 1;
    static final int TARGET_MAX_Y = STAND_Y + 5;
    static final int TARGET_Z = 28;

    /** Players below this fell off the stand and go back to the spawn. */
    static final int FALL_Y = STAND_Y - 2;

    static final Point SPAWN = new Point(0.5, STAND_Y + 1, -10.5);

    static final int PLOT_COUNT = 12;
    private static final int PLOTS_PER_ROW = 6;
    private static final int FIRST_PLOT_X = -38;
    private static final int PLOT_STEP_X = 13;
    private static final int ROW1_MIN_Z = -30;
    private static final int ROW2_MIN_Z = -46;

    private Layout() {}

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

    /** True if the column is above the hunting fields (or close to them). */
    static boolean overFields(double x, double z) {
        return x >= FIELD_MIN_X - 4 && x <= FIELD_MAX_X + 5 && z >= STAND_MIN_Z;
    }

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

    /** Where a zone's sign floats, above the middle of its near edge. */
    static Point zoneLabel(Zone zone) {
        return new Point(0.5, FIELD_Y + 6, zoneStartZ(zone) + 0.5);
    }

    static Point laneLabel() {
        return new Point((TARGET_MIN_X + TARGET_MAX_X) / 2.0 + 0.5, TARGET_MAX_Y + 1.5, TARGET_Z + 0.5);
    }

    static boolean isTarget(int x, int y, int z) {
        return z == TARGET_Z
                && x >= TARGET_MIN_X
                && x <= TARGET_MAX_X
                && y >= TARGET_MIN_Y
                && y <= TARGET_MAX_Y;
    }

    static Plot plot(int index) {
        if (index < 0 || index >= PLOT_COUNT) {
            throw new IllegalArgumentException("No plot " + index);
        }
        int column = index % PLOTS_PER_ROW;
        boolean firstRow = index < PLOTS_PER_ROW;
        return new Plot(index, FIRST_PLOT_X + column * PLOT_STEP_X, firstRow ? ROW1_MIN_Z : ROW2_MIN_Z, firstRow);
    }

    static List<Plot> plots() {
        List<Plot> plots = new ArrayList<>();
        for (int i = 0; i < PLOT_COUNT; i++) {
            plots.add(plot(i));
        }
        return plots;
    }

    /** Chunks that hold the whole map, as {minX, minZ, maxX, maxZ} in chunk coordinates. */
    static int[] chunkBounds() {
        return new int[] {
            Math.floorDiv(Math.min(PLATFORM_MIN_X, FIELD_MIN_X) - 2, 16),
            Math.floorDiv(PLATFORM_MIN_Z - 2, 16),
            Math.floorDiv(PLATFORM_MAX_X + 2, 16),
            Math.floorDiv(fieldsEndZ() + 2, 16)
        };
    }
}
