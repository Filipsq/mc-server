package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import org.joml.Vector3f;

/**
 * Where the double of an angler can come running to its place on land ({@link Runup}): straight, from as far away as it goes and
 * rather from behind. For the places on the boats resourcepack/lowisko_boats_stands.py has found the ways already.
 *
 * <p>Everything is in blocks, counted from the place: x is to the left of somebody who looks at the fish, y up and z ahead.
 */
final class Runway {

    /** The land around the place. */
    interface Ground {
        /**
         * How high somebody stands somewhere, or NaN if they cannot.
         *
         * @param height of the ground beside it
         */
        double under(double left, double ahead, double height);
    }

    /** The longest and the shortest way that is worth it. */
    private static final double LONG = 4.2;

    private static final double SHORT = 1.2;

    /** Blocks from one point to the next. */
    private static final double PIECE = 0.3;

    /** The highest step up or down, and what a block of it costs in blocks of the way. */
    private static final double STEP = 1.05;

    private static final double STAIRS = 1.5;

    /**
     * Degrees from straight behind: the best way comes a little from the side where the eyes are not, so that it does not run into
     * them, and none comes from ahead. On the side of the eyes only one that stays before them is good.
     */
    private static final int BEST = 20;

    private static final int MOST = 110;
    private static final int TURN = 10;
    private static final int BEFORE = 60;

    /** What a degree away from the best way costs, and to come from the side of the eyes. */
    private static final double ASKEW = 0.012;

    private static final double NEAR = 0.6;

    /** What a block costs on which nobody sees it, and near the end, where it stops, twice that. */
    private static final double HIDDEN = 1.5;

    private static final double STOPS = 1;

    private Runway() {}

    /**
     * @param seen whether nothing hides it from the eyes at some place on the ground
     * @param eyes on which side of the double the eyes are: 1 on the right, -1 on the left
     * @return the way from where it begins to the place; empty if there is none
     */
    static List<Vector3f> find(Ground ground, Predicate<Vector3f> seen, int eyes) {
        List<Vector3f> best = List.of();
        double most = Double.NEGATIVE_INFINITY;
        for (int angle = 0; angle <= MOST; angle += TURN) {
            for (int side : new int[] {-eyes, eyes}) {
                if (side == eyes && angle < BEFORE) {
                    continue;
                }
                double turned = Math.toRadians(angle);
                // To the right is less than nothing here.
                List<Vector3f> way = walk(ground, -side * Math.sin(turned), -Math.cos(turned));
                double far = (way.size() - 1) * PIECE;
                double worth = far
                        - STAIRS * climbs(way)
                        - ASKEW * Math.abs(angle - (side == eyes ? -BEST : BEST))
                        - (side == eyes ? NEAR : 0);
                if (far < SHORT || worth <= most) {
                    continue;
                }
                worth -= HIDDEN * hidden(way, seen);
                if (worth > most) {
                    most = worth;
                    best = way;
                }
            }
        }
        return smooth(best).reversed();
    }

    /** From the place in one direction, as far as somebody can come from there. */
    private static List<Vector3f> walk(Ground ground, double left, double ahead) {
        List<Vector3f> way = new ArrayList<>();
        way.add(new Vector3f());
        double height = 0;
        for (double far = PIECE; far <= LONG + 1e-6; far += PIECE) {
            double next = ground.under(left * far, ahead * far, height);
            if (Double.isNaN(next) || Math.abs(next - height) > STEP) {
                break;
            }
            height = next;
            way.add(new Vector3f((float) (left * far), (float) next, (float) (ahead * far)));
        }
        return way;
    }

    /** Blocks of a way on which something hides it, twice as many where it is slow. */
    private static double hidden(List<Vector3f> way, Predicate<Vector3f> seen) {
        double all = 0;
        for (int i = 1; i < way.size(); i++) {
            if (!seen.test(way.get(i))) {
                all += i * PIECE < STOPS ? 2 * PIECE : PIECE;
            }
        }
        return all;
    }

    private static double climbs(List<Vector3f> way) {
        double all = 0;
        for (int i = 1; i < way.size(); i++) {
            all += Math.abs(way.get(i).y - way.get(i - 1).y);
        }
        return all;
    }

    /** It goes up a little before a step and down a little after it, and never through the ground. */
    private static List<Vector3f> smooth(List<Vector3f> way) {
        List<Vector3f> soft = new ArrayList<>();
        for (int i = 0; i < way.size(); i++) {
            float high = way.get(i).y;
            if (i > 0) {
                high = Math.max(high, way.get(i - 1).y);
                high = Math.max(high, way.get(Math.min(way.size() - 1, i + 1)).y);
            }
            soft.add(new Vector3f(way.get(i).x, high, way.get(i).z));
        }
        return soft;
    }
}
