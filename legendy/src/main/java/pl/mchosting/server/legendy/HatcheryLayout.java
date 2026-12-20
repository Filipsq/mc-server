package pl.mchosting.server.legendy;

import java.util.Arrays;
import pl.mchosting.server.legendy.Colosseum.Spot;

/**
 * The hatchery of the 2026-12 rebuild: one continuous, low display along the northern inner arc of the Colosseum. Ten
 * regions follow each other from west (left, seen from the rose looking north) to east; a region shows its eggs in
 * columns of two, the lower egg in front and the higher one right behind it, so a player walking east along the flat
 * alley passes the eggs in the order of their numbers. A column holds the two eggs one dungeon unlocks.
 *
 * <p>Pure numbers, no Bukkit. Coordinates are local to the lobby centre: the rose's middle is (0, 0), -z is north,
 * heights are blocks above the paving's top (where a player's feet stand on the square).
 *
 * <p>The numbers come from {@link Atlas}: {@link Atlas#REGIONS} regions of {@link Atlas#SIGILS} eggs each. The
 * geometry itself is an {@link Arc} built from a list of egg counts, so a region with another number of eggs gets a
 * stretch of the arc as wide as its columns and no egg is left out.
 */
final class HatcheryLayout {
    /** Eggs of one region and eggs in all; the layout follows {@link Atlas}, not a fixed 100. */
    static final int PER_REGION = Atlas.SIGILS.length, REGIONS = Atlas.REGIONS.length, EGGS = REGIONS * PER_REGION;
    /** Eggs of one column: bottom (front) and top (back). */
    static final int TIERS = 2;
    /** Columns of a region; an odd count leaves the last column with a single egg. */
    static final int COLUMNS = (PER_REGION + TIERS - 1) / TIERS;
    /**
     * The display spans this angle on both sides of north. Fiq asked for about 60°; 58° is the sector the ring wall
     * already keeps for the hatchery ({@link Colosseum#SECTOR}) and leaves five blocks between the display's ends and
     * the keepers of the training yard and the herb garden.
     */
    static final double HALF_SPAN = Colosseum.SECTOR;
    /**
     * Distance of the two rows of eggs from the rose's middle. Two blocks apart: with less, the curved steps (built of
     * whole blocks) would cut into the back of the front eggs or leave back eggs hanging over the edge.
     */
    static final double[] RADIUS = {47, 49};
    /** Height of the top of the two display steps: a slab, and two blocks. */
    static final double[] BASE = {.5, 2};
    /** Thickness of the small flat plate under an egg; the egg's foot stands on it. */
    static final double PLATE = .0625;
    /** Front edge of the lower step; the alley in front of it is flat and free of anything. */
    static final double FRONT = 46;
    /** Free, flat walking space in front of the display. */
    static final double ALLEY = 6;
    /** How tall and wide an egg model is drawn, in blocks. */
    static final double EGG_HEIGHT = 1.2, EGG_WIDTH = .95;
    /** Pixels of an egg model: its shell is this tall and stands this far above the bottom of its 16-pixel cube. */
    static final int MODEL_PIXELS = 14, MODEL_FOOT = 1;
    /**
     * How many times an egg model is enlarged so that its shell is {@link #EGG_HEIGHT} tall. The one scale of every
     * egg in the world: the exhibit, the outlines and the copy of the hatch animation.
     */
    static final float MODEL_SCALE = (float) (EGG_HEIGHT * 16 / MODEL_PIXELS);
    /**
     * How far above an egg's foot ({@link Slot#y()}) the display entity of its model sits. A display draws the
     * model's cube around its own position, so the foot hangs {@code (8 - MODEL_FOOT) / 16} of the scale below it;
     * with a 14 pixel shell on pixel 1 that is exactly half the egg's height.
     */
    static final double MODEL_ORIGIN = MODEL_SCALE * (8 - MODEL_FOOT) / 16.0;
    /** A player opens and reads eggs from this far in front of the lower step. */
    static final double STAND_BACK = 1;
    /**
     * Reach that covers both eggs of a column from {@link #stand(int)}, for {@link #lookedAt}. The upper egg's middle
     * is 4.1 blocks from the eye, further than the game's own reach for entities (3 blocks).
     */
    static final double REACH = 4.5;
    /** Height of a player's eyes above the feet. */
    static final double EYE = 1.62;

    /** Where an egg stands: the middle of its foot, and the yaw that turns its front to the rose. */
    record Slot(int egg, int region, int column, int tier, double x, double y, double z, float yaw) {}

    /**
     * The display for a given number of eggs in every region: which column and tier an egg stands in and where. Eggs
     * are numbered region after region; inside a region the lower egg of a column comes first.
     */
    static final class Arc {
        private final int[] first, columns, before;
        private final int[] regionOf;
        private final Slot[] slots;

        Arc(int[] counts) {
            int regions = counts.length;
            first = new int[regions + 1];
            columns = new int[regions];
            before = new int[regions + 1];
            for (int r = 0; r < regions; r++) {
                if (counts[r] < 0) throw new IllegalArgumentException("Region " + r + " with " + counts[r] + " eggs");
                first[r + 1] = first[r] + counts[r];
                columns[r] = (counts[r] + TIERS - 1) / TIERS;
                before[r + 1] = before[r] + columns[r];
            }
            regionOf = new int[first[regions]];
            for (int r = 0; r < regions; r++) Arrays.fill(regionOf, first[r], first[r + 1], r);
            slots = new Slot[regionOf.length];
            for (int egg = 0; egg < slots.length; egg++) slots[egg] = place(egg);
        }

        int eggs() {
            return slots.length;
        }

        int regions() {
            return columns.length;
        }

        /** Eggs of a region. */
        int eggs(int region) {
            return first[region + 1] - first[region];
        }

        /** Columns of a region. */
        int columns(int region) {
            return columns[region];
        }

        /** Number of the first egg of a region. */
        int first(int region) {
            return first[region];
        }

        int region(int egg) {
            return regionOf[egg];
        }

        /** Number of the egg inside its region, from 1. */
        int number(int egg) {
            return egg - first[regionOf[egg]] + 1;
        }

        int column(int egg) {
            return (egg - first[regionOf[egg]]) / TIERS;
        }

        int tier(int egg) {
            return (egg - first[regionOf[egg]]) % TIERS;
        }

        /** The egg in a column and tier of a region, or -1 when the column has no such egg. */
        int egg(int region, int column, int tier) {
            int egg = first[region] + column * TIERS + tier;
            return column >= 0 && column < columns[region] && tier >= 0 && tier < TIERS && egg < first[region + 1]
                    ? egg
                    : -1;
        }

        /** Angle from north of the west edge of a region; every column of the display is equally wide. */
        double edge(int region) {
            int all = before[columns.length];
            return all == 0 ? -HALF_SPAN : -HALF_SPAN + 2 * HALF_SPAN * before[region] / all;
        }

        double middle(int region) {
            return (edge(region) + edge(region + 1)) / 2;
        }

        /** Angle from north of the column an egg stands in. */
        double angle(int egg) {
            int region = regionOf[egg];
            return edge(region) + (edge(region + 1) - edge(region)) * (column(egg) + .5) / columns[region];
        }

        Slot slot(int egg) {
            return slots[egg];
        }

        private Slot place(int egg) {
            double a = angle(egg);
            int tier = tier(egg);
            double x = RADIUS[tier] * Math.sin(a), z = -RADIUS[tier] * Math.cos(a);
            return new Slot(egg, region(egg), column(egg), tier, x, BASE[tier] + PLATE, z, yawTo(-x, -z));
        }

        /** The region whose stretch of the arc an angle from north lies in, or -1 outside the display. */
        int regionAt(double a) {
            if (Math.abs(a) > HALF_SPAN || slots.length == 0) return -1;
            for (int r = 0; r < columns.length; r++) if (columns[r] > 0 && a < edge(r + 1)) return r;
            for (int r = columns.length - 1; r >= 0; r--) if (columns[r] > 0) return r;
            return -1;
        }

        /** See {@link HatcheryLayout#lookedAt}. */
        int lookedAt(double ex, double ey, double ez, double dx, double dy, double dz, double reach) {
            double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (length < 1e-9) return -1;
            dx /= length;
            dy /= length;
            dz /= length;
            int found = -1;
            double best = reach;
            double rx = EGG_WIDTH / 2 + GRACE, ry = EGG_HEIGHT / 2 + GRACE;
            double far = (reach + rx) * (reach + rx);
            for (Slot s : slots) {
                // Only eggs within reach can be hit; the rest of the hundred costs two multiplications each.
                if ((ex - s.x) * (ex - s.x) + (ez - s.z) * (ez - s.z) > far) continue;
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
                    found = s.egg;
                }
            }
            return found;
        }
    }

    /** An egg is a little easier to point at than it is drawn. */
    private static final double GRACE = .08;

    private static final Arc ARC = new Arc(counts());

    private static int[] counts() {
        int[] counts = new int[REGIONS];
        Arrays.fill(counts, PER_REGION);
        return counts;
    }

    /** The display of the eggs the game has. */
    static Arc arc() {
        return ARC;
    }

    static int region(int egg) {
        return ARC.region(egg);
    }

    /** Number of the egg inside its region, from 1. */
    static int number(int egg) {
        return ARC.number(egg);
    }

    static int column(int egg) {
        return ARC.column(egg);
    }

    /** 0 = lower, front egg (odd numbers 1, 3, ...); 1 = upper egg behind it. */
    static int tier(int egg) {
        return ARC.tier(egg);
    }

    /** Angle from north of the west edge of {@code region}, positive towards east; region 10 is the east end. */
    static double edge(int region) {
        return ARC.edge(region);
    }

    /** Angle from north of the middle of a region. */
    static double middle(int region) {
        return ARC.middle(region);
    }

    /** Angle from north of the column an egg stands in. */
    static double angle(int egg) {
        return ARC.angle(egg);
    }

    static Slot slot(int egg) {
        return ARC.slot(egg);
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
        double d = Math.hypot(x, z);
        if (z >= 0 || d < FRONT - ALLEY - 2 || d > RADIUS[1] + 3) return -1;
        return ARC.regionAt(Math.atan2(x, -z));
    }

    /**
     * The egg a player looks at: the first egg whose body (an upright ellipsoid) the sight line from the eye crosses
     * within {@code reach} blocks. -1 when none. Directions need not be normalised.
     */
    static int lookedAt(double ex, double ey, double ez, double dx, double dy, double dz, double reach) {
        return ARC.lookedAt(ex, ey, ez, dx, dy, dz, reach);
    }

    private static float yawTo(double dx, double dz) {
        return Math.round(Math.toDegrees(Math.atan2(-dx, dz)) * 10) / 10f;
    }

    private HatcheryLayout() {}
}
