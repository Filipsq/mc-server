package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.Comparator;
import java.util.List;

/**
 * The clouds that hide what nobody has seen yet: round puffs, one over the other, so that the edge of the known sea is
 * soft whatever squares are uncovered. A puff that has to go gets smaller and drifts off, away from the boat.
 */
final class Clouds {

    /** Pixels between two puffs. */
    private static final int GAP = 6;

    /** How far a puff drifts while it goes, and how far its shadow falls, in pixels. */
    private static final double DRIFT = 7;

    private static final int SHADOW = 2;

    /** The colours of a puff from its sunny side to its rim: who looks closely can tell what waits below. */
    private static final int[] FAIR = {0xFFFFFF, 0xFFFCF5, 0xDCDCDC, 0xC7C7C7};

    private static final int[] FROST = {0xFFFFFF, 0xE4ECFA, 0xA4A8B8, 0x8D909E};
    private static final int[] ASH = {0xFFE9C8, 0xD8AF93, 0xBA967E, 0x987B67};
    private static final int[] THUNDER = {0xA7A7A7, 0x707070, 0x565656, 0x353535};

    /** One puff: its middle and size in pixels, the square of the map it hides and the colours of its waters. */
    record Puff(double x, double y, double wide, int cell, int[] colours) {}

    static final List<Puff> PUFFS = puffs();

    private Clouds() {}

    private static List<Puff> puffs() {
        List<Puff> puffs = new ArrayList<>();
        for (int row = -1; row * GAP < ChartArt.SIDE + GAP; row++) {
            for (int column = -1; column * GAP * 1.6 < ChartArt.SIDE + GAP; column++) {
                double x = column * GAP * 1.6
                        + (row % 2 == 0 ? 0 : GAP * 0.8)
                        + Harbour.chance(column, row, 501) * 3
                        - 1.5;
                double y = row * GAP + Harbour.chance(column, row, 502) * 3 - 1.5;
                double wide = 5.6 + Math.pow(Harbour.chance(column, row, 503), 2) * 5;
                double worldX = Sea.WEST + Math.clamp(x, 0, ChartArt.SIDE - 0.5) * ChartArt.BLOCKS;
                double worldZ = Sea.NORTH + Math.clamp(y, 0, ChartArt.SIDE - 0.5) * ChartArt.BLOCKS;
                int[] colours = switch (Sea.zone(worldX, worldZ).water) {
                    case CALM -> FAIR;
                    case ICE -> FROST;
                    case HOT -> ASH;
                    case STORM -> THUNDER;
                };
                puffs.add(new Puff(x, y, wide, Sea.cell(worldX, worldZ), colours));
            }
        }
        puffs.sort(Comparator.comparingDouble(Puff::y));
        return List.copyOf(puffs);
    }

    /**
     * Draws the puffs over a picture of the whole map, only inside a box.
     *
     * @param there how much of every puff is left, 1 for all and 0 for nothing
     * @param goal how much of it will be left; a puff that goes for good drifts off
     * @param known the uncovered squares
     * @param fromX where the boat is that they drift away from, in pixels
     */
    static void draw(int[] picture, float[] there, float[] goal, BitSet known, double fromX, double fromY, Box box) {
        boolean[] dark = new boolean[picture.length];
        boolean[] hidden = new boolean[picture.length];
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < PUFFS.size(); i++) {
                if (there[i] <= 0) {
                    continue;
                }
                Puff puff = PUFFS.get(i);
                double left = there[i];
                double away = Math.max(1, Math.hypot(puff.x - fromX, puff.y - fromY));
                double drift = goal[i] > 0 ? 0 : DRIFT * (1 - left) / away;
                double x = puff.x + (puff.x - fromX) * drift;
                double y = puff.y + (puff.y - fromY) * drift;
                double wide = puff.wide * Math.sqrt(left);
                if (pass == 0) {
                    disc(picture, dark, x + 1, y + SHADOW, wide, box, null);
                } else {
                    disc(picture, hidden, x, y, wide, box, puff.colours);
                }
            }
        }
        close(picture, known, hidden, box);
    }

    /** Closes the small holes between puffs that are not at the edge of the known sea. */
    private static void close(int[] picture, BitSet known, boolean[] hidden, Box box) {
        for (int y = box.top; y <= box.low; y++) {
            for (int x = box.left; x <= box.right; x++) {
                int place = y * ChartArt.SIDE + x;
                if (!hidden[place]
                        && !known(known, x, y)
                        && !known(known, x - 4, y)
                        && !known(known, x + 4, y)
                        && !known(known, x, y - 4)
                        && !known(known, x, y + 4)) {
                    picture[place] = FAIR[2];
                }
            }
        }
    }

    private static boolean known(BitSet known, int x, int y) {
        int cell = Sea.cell(Sea.WEST + (x + 0.5) * ChartArt.BLOCKS, Sea.NORTH + (y + 0.5) * ChartArt.BLOCKS);
        return cell >= 0 && known.get(cell);
    }

    /** One puff, or its shadow when it has no colours. */
    private static void disc(int[] picture, boolean[] done, double x, double y, double wide, Box box, int[] colours) {
        for (int py = Math.max(box.top(), (int) (y - wide)); py <= Math.min(box.low(), (int) (y + wide) + 1); py++) {
            for (int px = Math.max(box.left(), (int) (x - wide));
                    px <= Math.min(box.right(), (int) (x + wide) + 1);
                    px++) {
                double dx = (px + 0.5 - x) / wide;
                double dy = (py + 0.5 - y) / wide;
                double away = Math.sqrt(dx * dx + dy * dy);
                if (away > 1) {
                    continue;
                }
                int place = py * ChartArt.SIDE + px;
                if (colours == null) {
                    if (!done[place]) {
                        done[place] = true;
                        picture[place] = ChartArt.mix(picture[place], 0x0C1430, 0.42);
                    }
                    continue;
                }
                // Every puff hides the lower half of those behind it, so what can be told apart is their upper rim.
                boolean edge = away > 1 - 1.05 / wide;
                double low = dy + dx * 0.25;
                picture[place] = colours[edge ? 3 : low < -0.42 ? 0 : low < 0.05 ? 1 : low < 0.5 ? 2 : 3];
                done[place] = true;
            }
        }
    }

    /** A part of the map, both ends included. */
    record Box(int left, int top, int right, int low) {

        static final Box ALL = new Box(0, 0, ChartArt.SIDE - 1, ChartArt.SIDE - 1);

        Box and(Box other) {
            return new Box(
                    Math.min(left, other.left),
                    Math.min(top, other.top),
                    Math.max(right, other.right),
                    Math.max(low, other.low));
        }

        static Box around(double x, double y, double reach) {
            return new Box(
                    Math.clamp((int) Math.floor(x - reach), 0, ChartArt.SIDE - 1),
                    Math.clamp((int) Math.floor(y - reach), 0, ChartArt.SIDE - 1),
                    Math.clamp((int) Math.ceil(x + reach), 0, ChartArt.SIDE - 1),
                    Math.clamp((int) Math.ceil(y + reach), 0, ChartArt.SIDE - 1));
        }
    }
}
