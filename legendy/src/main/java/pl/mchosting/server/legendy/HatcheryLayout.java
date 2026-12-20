package pl.mchosting.server.legendy;

import pl.mchosting.server.legendy.Colosseum.Spot;

/**
 * The hatchery of the 2026-12 rebuild: one continuous, low display along the northern inner arc of the Colosseum. Ten
 * regions follow each other from west (left, seen from the rose looking north) to east; a region shows its eggs in
 * columns of two, the lower egg in front and the higher one right behind it, so a player walking east along the flat
 * alley passes the eggs in the order of their numbers. A column holds the two eggs one dungeon unlocks.
 *
 * <p>Pure numbers, no Bukkit. Coordinates are local to the lobby centre: the rose's middle is (0, 0), -z is north,
 * heights are blocks above the paving's top (where a player's feet stand on the square).
 */
final class HatcheryLayout {
    /** Eggs of one region and eggs in all; the layout follows {@link Atlas}, not a fixed 100. */
    static final int PER_REGION = 10, REGIONS = Atlas.REGIONS.length, EGGS = REGIONS * PER_REGION;
    /** Eggs of one column: bottom (front) and top (back). */
    static final int TIERS = 2;
    /** Columns of a region; an odd count leaves the last column with a single egg. */
    static final int COLUMNS = (PER_REGION + TIERS - 1) / TIERS;
    /** The display spans this angle on both sides of north. */
    static final double HALF_SPAN = Math.toRadians(60);
    /** Distance of the two rows of eggs from the rose's middle. */
    static final double[] RADIUS = {47, 48.5};
    /** Height of the top of the two display steps (the eggs' small plates lie on them). */
    static final double[] BASE = {.5, 2};
    /** Front edge of the lower step; the alley in front of it is flat and free of anything. */
    static final double FRONT = 46;
    /** Free, flat walking space in front of the display. */
    static final double ALLEY = 6;
    /** How tall and wide an egg model is drawn, in blocks. */
    static final double EGG_HEIGHT = 1.2, EGG_WIDTH = .95;
    /** A player opens and reads eggs from this far in front of the lower step. */
    static final double STAND_BACK = 1.6;

    /** Where an egg stands: the middle of its foot, and the yaw that turns its front to the rose. */
    record Slot(int egg, int region, int column, int tier, double x, double y, double z, float yaw) {}

    static int region(int egg) {
        return egg / PER_REGION;
    }

    /** Number of the egg inside its region, from 1. */
    static int number(int egg) {
        return egg % PER_REGION + 1;
    }

    static int column(int egg) {
        return egg % PER_REGION / TIERS;
    }

    /** 0 = lower, front egg (odd numbers 1, 3, ...); 1 = upper egg behind it. */
    static int tier(int egg) {
        return egg % PER_REGION % TIERS;
    }

    /** Angle from north of the west edge of {@code region}, positive towards east; region 10 is the east end. */
    static double edge(int region) {
        return -HALF_SPAN + 2 * HALF_SPAN * region / REGIONS;
    }

    /** Angle from north of the middle of a region. */
    static double middle(int region) {
        return (edge(region) + edge(region + 1)) / 2;
    }

    /** Angle from north of the column an egg stands in. */
    static double angle(int egg) {
        int region = region(egg);
        return edge(region) + (edge(region + 1) - edge(region)) * (column(egg) + .5) / COLUMNS;
    }

    static Slot slot(int egg) {
        double a = angle(egg);
        int tier = tier(egg);
        double x = RADIUS[tier] * Math.sin(a), z = -RADIUS[tier] * Math.cos(a);
        return new Slot(egg, region(egg), column(egg), tier, x, BASE[tier], z, yawTo(-x, -z));
    }

    /** A point of the display's arc at {@code radius} and angle {@code a} from north. */
    static double[] point(double radius, double a) {
        return new double[] {radius * Math.sin(a), -radius * Math.cos(a)};
    }

    /** Where a player stands in the alley in front of an egg, eyes on the egg's middle. */
    static Spot stand(int egg) {
        Slot slot = slot(egg);
        double[] at = point(FRONT - STAND_BACK, angle(egg));
        return Colosseum.look(at[0], 0, at[1], slot.x, slot.y + EGG_HEIGHT / 2, slot.z);
    }

    /** Where a player lands for a whole region: further back in the alley, looking at the region's middle. */
    static Spot stand(double regionMiddle) {
        double[] at = point(FRONT - ALLEY + 1, regionMiddle), to = point(RADIUS[1], regionMiddle);
        return Colosseum.look(at[0], 0, at[1], to[0], BASE[1] + EGG_HEIGHT / 2, to[1]);
    }

    /** The region whose stretch of the alley a point lies in, or -1 outside the hatchery. */
    static int regionAt(double x, double z) {
        double d = Math.hypot(x, z), a = Math.atan2(x, -z);
        if (z >= 0 || d < FRONT - ALLEY - 2 || d > RADIUS[1] + 3 || Math.abs(a) > HALF_SPAN) return -1;
        return Math.min(REGIONS - 1, (int) ((a + HALF_SPAN) / (2 * HALF_SPAN) * REGIONS));
    }

    /**
     * The egg a player looks at: the first egg whose body (an upright ellipsoid) the sight line from the eye crosses
     * within {@code reach} blocks. -1 when none. Directions need not be normalised.
     */
    static int lookedAt(double ex, double ey, double ez, double dx, double dy, double dz, double reach) {
        double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (length < 1e-9) return -1;
        dx /= length;
        dy /= length;
        dz /= length;
        int found = -1;
        double best = reach;
        double rx = EGG_WIDTH / 2 + .08, ry = EGG_HEIGHT / 2 + .08;
        for (int egg = 0; egg < EGGS; egg++) {
            Slot s = slot(egg);
            // Scale the space so the egg becomes a unit sphere, then solve the usual quadratic.
            double ox = (ex - s.x) / rx, oy = (ey - s.y - EGG_HEIGHT / 2) / ry, oz = (ez - s.z) / rx;
            double vx = dx / rx, vy = dy / ry, vz = dz / rx;
            double a = vx * vx + vy * vy + vz * vz,
                    b = ox * vx + oy * vy + oz * vz,
                    c = ox * ox + oy * oy + oz * oz - 1;
            double disc = b * b - a * c;
            if (disc < 0) continue;
            double t = (-b - Math.sqrt(disc)) / a;
            if (t >= 0 && t < best) {
                best = t;
                found = egg;
            }
        }
        return found;
    }

    private static float yawTo(double dx, double dz) {
        return Math.round(Math.toDegrees(Math.atan2(-dx, dz)) * 10) / 10f;
    }

    private HatcheryLayout() {}
}
