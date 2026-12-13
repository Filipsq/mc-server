package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.List;

/**
 * Where the crates float on the square (Fiq 13.12): the same three crates on both back corners of
 * the shooting stand, right by the mouth of the tunnel, so the middle stays free for shooting.
 * Coordinates of map 0.
 */
final class CrateSpots {

    /** A crate of the crate file ({@code drewniana}) over this spot of the stand. */
    record Spot(String crate, Point ground) {}

    /** The crates of each corner, from the outer edge of the west corner to the east. */
    static final List<String> ORDER = List.of("drewniana", "zlota", "diamentowa");
    /** Blocks between two crates of a corner. */
    static final double STEP = 2.5;
    /** Centre of the westmost crate: one block in from the west edge of the stand. */
    static final double WEST_X = Layout.FIELD_MIN_X + 1.0;
    /** Line of the crates: a block and a half before the stand's edge over the tunnel. */
    static final double Z = Layout.PLATFORM_MAX_Z - 1.5;
    /** The bottom of a crate, a little over the floor of the stand. */
    static final double Y = Layout.STAND_Y + 1.3;

    private CrateSpots() {}

    /** Every crate spot: west corner first, then the east one (mirrored around the spawn). */
    static List<Spot> all() {
        double mirror = 2 * Layout.SPAWN.x();
        List<Spot> west = new ArrayList<>();
        List<Spot> east = new ArrayList<>();
        for (int i = 0; i < ORDER.size(); i++) {
            double x = WEST_X + i * STEP;
            west.add(new Spot(ORDER.get(i), new Point(x, Y, Z)));
            east.add(new Spot(ORDER.get(i), new Point(mirror - WEST_X - (ORDER.size() - 1 - i) * STEP, Y, Z)));
        }
        west.addAll(east);
        return List.copyOf(west);
    }
}
