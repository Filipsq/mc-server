package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.List;
import org.joml.Vector3f;

/**
 * Where everything on the hatching stage stands, for one to ten eggs: one podium alone, or two rows with the second one
 * raised on a shelf. Laid out for the eyes at the origin, as the player's picture is ({@link StageView}); how large the
 * stage is in the world comes later ({@link StageFit}). Pure.
 *
 * @param floor how far below the eyes the floor of the stage is
 * @param middle how far away the middle of the round floor is, and {@code radius} its size
 * @param back how far away the veil is that dims the world behind the stage
 * @param spots a place for every egg
 * @param shelf the shelf under the second row, or null
 */
record StageLayout(StageView view, float floor, float middle, float radius, float back, List<Spot> spots, Shelf shelf) {
    static final int MOST = 10;

    /** The podium's foot is this far below its top, for a radius of one block (legendy_scena.py: PODIUM_TALL). */
    static final float PODIUM = 6.4f / 16;

    /**
     * A podium.
     *
     * @param top the middle of its top
     * @param tall how high an egg or a companion on it is
     * @param x where that is in the picture, with {@code y} and {@code far}
     * @param plate how high in the picture the plate with the name is
     */
    record Spot(Vector3f top, float radius, float tall, float x, float y, float far, float plate) {
        /** Names are close to the eyes, so nothing on the stage hides them. */
        static final float NEAR = 1.9f;

        /** The middle of what stands on it. */
        Vector3f heart() {
            return new Vector3f(top).add(0, tall * .5f, 0);
        }
    }

    /** The shelf: its top, the front edge, how wide and deep it is and how far it reaches down. */
    record Shelf(float top, float front, float wide, float deep, float tall) {}

    /** The rows from the front; the first eggs go to the back one, as one reads. */
    static StageLayout of(int count) {
        if (count == 1) {
            StageView view = new StageView(5);
            Spot spot = spot(view, 0, -.33f, 3.8f, 1.5f, 2.2f, -.448f);
            float floor = PODIUM * spot.radius - spot.top.y;
            return new StageLayout(view, floor, 2.9f, 4.9f, 8.6f, List.of(spot), null);
        }
        StageView view = new StageView(9);
        int up = count < 4 ? 0 : count / 2, low = count - up;
        boolean wide = low > 3;
        float gap = wide ? .335f : .50f;
        List<Spot> spots = new ArrayList<>();
        float far = 6, front = 4.4f, big = wide ? .84f : 1.02f, small = wide ? .62f : .80f;
        if (up > 0) row(spots, view, up, gap, .10f, far, big, wide ? 1.62f : 1.8f, -.012f);
        row(spots, view, low, gap, up > 0 ? -.36f : -.20f, front, small, wide ? 1.12f : 1.22f, up > 0 ? -.505f : -.36f);
        Spot first = spots.getLast();
        float floor = PODIUM * first.radius - first.top.y;
        if (up == 0) return new StageLayout(view, floor, 3.4f, 5.4f, 9.2f, List.copyOf(spots), null);
        Spot second = spots.getFirst();
        float top = second.top.y - PODIUM * second.radius;
        Shelf shelf = new Shelf(
                top,
                second.top.z + second.radius + .14f,
                2 * (second.radius - spots.getFirst().top.x) + (wide ? 1.1f : 1.3f),
                2 * second.radius + .3f,
                top + floor);
        return new StageLayout(view, floor, 3.6f, wide ? 7 : 5.6f, 9.8f, List.copyOf(spots), shelf);
    }

    private static void row(
            List<Spot> out,
            StageView view,
            int count,
            float gap,
            float y,
            float far,
            float radius,
            float tall,
            float plate) {
        for (int i = 0; i < count; i++) out.add(spot(view, (i - (count - 1) / 2f) * gap, y, far, radius, tall, plate));
    }

    private static Spot spot(StageView view, float x, float y, float far, float radius, float tall, float plate) {
        return new Spot(view.point(x, y, far), radius, tall, x, y, far, plate);
    }

    /**
     * How much room the stage needs along the look at ({@code x}, {@code y}) of the picture: up to its floor, or to the
     * veil behind everything.
     */
    float depth(float x, float y) {
        float down = -view.point(x, y, 1).y;
        return down <= 0 ? back : Math.min(back, floor / down);
    }
}
