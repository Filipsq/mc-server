package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.List;

/**
 * The floor an attack will hit, cut into as few rectangles as possible, so that the marks cover exactly the ground that
 * hurts: whoever stands on a field when the blow falls is hit, and nobody else ({@link #covers}). Nothing is written on the screen when a boss attacks: this shape is the whole warning, so it has to be honest
 * and also tell when the blow falls. That is what the waves are for: they fill one after another, away from the
 * attacker, and the last one fills just before the hit.
 *
 * @param fields the dangerous ground; {@link Patch#wave()} says when a field fills
 * @param rim thin strips along the edge, empty for ragged shapes that would need too many
 * @param waves how many waves the fields are divided into
 */
record DangerShape(List<Patch> fields, List<Patch> rim, int waves) {
    /** A rectangle on the floor: its middle, relative to the arena, and its size along x and z. */
    record Patch(double x, double z, double width, double depth, int wave) {}

    /** The ground a blow hits, relative to the arena. */
    interface Ground {
        boolean hits(double x, double z);
    }

    /** Which ground fills first: where this number is the smallest. */
    interface Order {
        double at(double x, double z);
    }

    /** The side of the squares the ground is measured in: half a block, or a whole one for the most ragged attacks. */
    private static final double FINE = .5;

    /** So many fields are fine for a smooth wave; so many displays, with the rim, one attack may lay on the floor. */
    static final int MAX_FIELDS = 200, MAX_DISPLAYS = 300;

    private static final double RIM = .1;

    /**
     * The shape of a boss attack with a warning of {@code warn} frames. The great attacks of the second phase are laid
     * out round the middle of the arena, the others round the boss.
     */
    static DangerShape of(Hazard hazard, int warn) {
        boolean middle = hazard.move() == Hazard.SIGNATURE;
        return of(hazard, middle ? 0 : hazard.bossX(), middle ? 0 : hazard.bossZ(), Math.max(1, warn - 2));
    }

    /**
     * The shape of a boss attack. A wave has a round front, which cuts big fields into many small ones; when that makes
     * too many of them, the front gets steps of one block, then of two, and in the end whole fields fill at once.
     *
     * @param fromX where the waves start, relative to the arena
     */
    static DangerShape of(Hazard hazard, double fromX, double fromZ, int waves) {
        return of(
                (x, z) -> Staging.inside(x, z) && hazard.hits(x, z),
                (x, z) -> Math.hypot(x - fromX, z - fromZ),
                Staging.REACH,
                waves);
    }

    /** The same for any ground no further than {@code reach} blocks from the middle of the arena, both ways. */
    static DangerShape of(Ground ground, Order order, double reach, int waves) {
        Grid grid = new Grid(ground, order, reach, FINE);
        if (grid.whole(waves).size() > MAX_DISPLAYS) grid = new Grid(ground, order, reach, 2 * FINE);
        List<Patch> fields = List.of();
        for (double front = FINE; front <= 2; front *= 2) {
            fields = grid.fields(waves, (int) Math.max(1, Math.round(front / grid.side)));
            if (fields.size() <= MAX_FIELDS) break;
        }
        if (fields.size() > MAX_FIELDS) fields = grid.whole(waves);
        List<Patch> rim = grid.rim();
        return new DangerShape(fields, fields.size() + rim.size() > MAX_DISPLAYS ? List.of() : rim, waves);
    }

    /** Whether a spot, relative to the arena, lies on a dangerous field. */
    boolean covers(double x, double z) {
        for (Patch f : fields)
            if (Math.abs(x - f.x()) <= f.width() / 2 && Math.abs(z - f.z()) <= f.depth() / 2) return true;
        return false;
    }

    /** A belt along z that fills from one end to the other. */
    static DangerShape belt(double x, double halfWidth, double halfLength, int waves) {
        List<Patch> fields = new ArrayList<>();
        double step = 2 * halfLength / waves;
        for (int i = 0; i < waves; i++) fields.add(new Patch(x, -halfLength + (i + .5) * step, 2 * halfWidth, step, i));
        return new DangerShape(
                fields,
                List.of(
                        new Patch(x - halfWidth, 0, RIM, 2 * halfLength, 0),
                        new Patch(x + halfWidth, 0, RIM, 2 * halfLength, 0)),
                waves);
    }

    /**
     * How many waves are full with {@code left} frames to go: none when the warning starts, all of them two frames (half
     * a second) before the hit, when the bell rings.
     *
     * @param warn frames of the whole warning
     */
    static int filled(int waves, int left, int warn) {
        if (left <= 2) return waves;
        return Math.clamp(waves * (warn - left) / Math.max(1, warn - 2), 0, waves);
    }

    /** The arena floor in squares. */
    private static final class Grid {
        private final double side, reach;
        private final Order order;
        private final int size;
        private final boolean[][] danger;
        /** The numbers of the dangerous squares that fill first and last. */
        private double first = Double.MAX_VALUE, last = -Double.MAX_VALUE;

        Grid(Ground ground, Order order, double reach, double side) {
            this.side = side;
            this.order = order;
            this.reach = reach;
            size = (int) Math.round(2 * (reach + .5) / side);
            danger = new boolean[size][size];
            for (int i = 0; i < size; i++)
                for (int j = 0; j < size; j++) {
                    double x = middle(i), z = middle(j);
                    if (!ground.hits(x, z)) continue;
                    danger[i][j] = true;
                    double turn = order.at(x, z);
                    first = Math.min(first, turn);
                    last = Math.max(last, turn);
                }
        }

        /** The middle of a square, or the edge between two with a half. */
        private double middle(double index) {
            return (index + .5) * side - reach - .5;
        }

        private int wave(double x, double z, int waves) {
            return (int) Math.clamp(waves * (order.at(x, z) - first) / Math.max(1e-6, last - first), 0, waves - 1);
        }

        /** Fields that belong to one wave each; the front of a wave has steps of {@code front} squares. */
        List<Patch> fields(int waves, int front) {
            int[][] left = new int[size][size];
            for (int i = 0; i < size; i++)
                for (int j = 0; j < size; j++)
                    left[i][j] = !danger[i][j]
                            ? -1
                            : wave(
                                    middle(i / front * front + (front - 1) / 2.0),
                                    middle(j / front * front + (front - 1) / 2.0),
                                    waves);
            return cut(left);
        }

        /** As few fields as possible; each fills at once, when the wave reaches its middle. */
        List<Patch> whole(int waves) {
            int[][] left = new int[size][size];
            for (int i = 0; i < size; i++) for (int j = 0; j < size; j++) left[i][j] = danger[i][j] ? 0 : -1;
            return cut(left).stream()
                    .map(f -> new Patch(f.x(), f.z(), f.width(), f.depth(), wave(f.x(), f.z(), waves)))
                    .toList();
        }

        /** Cuts squares of the same wave into rectangles: from each square that is left the bigger of two, row by row. */
        private List<Patch> cut(int[][] left) {
            List<Patch> fields = new ArrayList<>();
            for (int i = 0; i < size; i++)
                for (int j = 0; j < size; j++) {
                    int wave = left[i][j];
                    if (wave < 0) continue;
                    int[] deep = grow(left, i, j, true), wide = grow(left, i, j, false);
                    int[] best = deep[0] * deep[1] >= wide[0] * wide[1] ? deep : wide;
                    for (int a = i; a < i + best[0]; a++) for (int b = j; b < j + best[1]; b++) left[a][b] = -1;
                    fields.add(new Patch(
                            middle(i + (best[0] - 1) / 2.0),
                            middle(j + (best[1] - 1) / 2.0),
                            best[0] * side,
                            best[1] * side,
                            wave));
                }
            return fields;
        }

        /** The rectangle of one wave that starts in a square and grows along z first, or along x first. */
        private int[] grow(int[][] left, int i, int j, boolean deepFirst) {
            int wave = left[i][j], width = 1, depth = 1;
            for (int turn = 0; turn < 2; turn++) {
                if (deepFirst == (turn == 0)) while (same(left, i, j + depth, width, 1, wave)) depth++;
                else while (same(left, i + width, j, 1, depth, wave)) width++;
            }
            return new int[] {width, depth};
        }

        private boolean same(int[][] left, int i, int j, int width, int depth, int wave) {
            if (i + width > size || j + depth > size) return false;
            for (int a = i; a < i + width; a++)
                for (int b = j; b < j + depth; b++) if (left[a][b] != wave) return false;
            return true;
        }

        private boolean red(int i, int j) {
            return i >= 0 && j >= 0 && i < size && j < size && danger[i][j];
        }

        /** The border between dangerous and safe squares, in strips as long as they go. */
        List<Patch> rim() {
            List<Patch> rim = new ArrayList<>();
            for (int edge = 0; edge <= size; edge++) {
                int alongZ = -1, alongX = -1;
                for (int k = 0; k <= size; k++) {
                    boolean z = red(edge - 1, k) != red(edge, k);
                    boolean x = red(k, edge - 1) != red(k, edge);
                    if (z && alongZ < 0) alongZ = k;
                    if (!z && alongZ >= 0) {
                        rim.add(new Patch(
                                middle(edge - .5), middle((alongZ + k - 1) / 2.0), RIM, (k - alongZ) * side + RIM, 0));
                        alongZ = -1;
                    }
                    if (x && alongX < 0) alongX = k;
                    if (!x && alongX >= 0) {
                        rim.add(new Patch(
                                middle((alongX + k - 1) / 2.0), middle(edge - .5), (k - alongX) * side + RIM, RIM, 0));
                        alongX = -1;
                    }
                }
            }
            return rim;
        }
    }
}
