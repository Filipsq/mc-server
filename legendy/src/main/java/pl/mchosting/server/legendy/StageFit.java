package pl.mchosting.server.legendy;

import org.joml.Vector3f;

/**
 * Finds room for the hatching stage where the player stands (Fiq 2026-12-23: "żeby nie nachodziło nigdzie w ścianę, jak
 * stanę krzywo, to nachodzi w ścianę"). The eyes do not move while eggs hatch, and to eyes that do not move a stage half
 * as large and half as far looks just the same. So the stage shrinks towards them until it fits in front of the nearest
 * wall. Pure.
 */
final class StageFit {
    /** How far from the middle of the picture things are measured, to each side and up and down, and in how many steps. */
    static final float WIDE = 1.5f, HIGH = .8f;

    static final int COLUMNS = 10, ROWS = 6;

    /** What it leaves to a wall, and to the ground under the stage: a little less than there is. */
    private static final float SPARE = .94f, GROUND = .92f;

    /** The smallest stage: any smaller and the game cuts off what is right before the eyes. */
    static final float LEAST = .045f;

    /** The view turns away from where the player looked only if the stage would have to be smaller than this. */
    private static final float CRAMPED = .1f;

    /** How many blocks are free along the look at a place of the picture, counted straight ahead. */
    @FunctionalInterface
    interface Free {
        double at(float turn, float x, float y);
    }

    /**
     * @param share how large the stage is
     * @param turn how far the view turns away from where the player looked, in degrees
     */
    record Place(float share, float turn) {}

    /** The best place for a stage, for eyes {@code height} above the ground. */
    static Place find(StageLayout layout, double height, Free free) {
        float most = (float) (height / layout.floor()) * GROUND;
        Place best = null;
        double least = Double.MAX_VALUE;
        for (int degrees : new int[] {0, 25, -25, 50, -50, 80, -80, 115, -115, 150, -150, 180}) {
            float turn = StageView.STEP * Math.round(degrees / StageView.STEP);
            float share = Math.min(most, share(layout, turn, free));
            // Turning away is worth it only for a much better view.
            double cost = Math.abs(degrees) / 180.0 + 1.6 * Math.max(0, CRAMPED - share) / CRAMPED;
            if (cost >= least) continue;
            least = cost;
            best = new Place(Math.max(LEAST, share), turn);
            if (degrees == 0 && share >= Math.min(CRAMPED, most)) break;
        }
        return best;
    }

    /** How large the stage may be before it touches something. */
    static float share(StageLayout layout, float turn, Free free) {
        double share = 1;
        for (int i = -COLUMNS; i <= COLUMNS; i++)
            for (int j = -ROWS; j <= ROWS; j++) {
                float x = WIDE * i / COLUMNS, y = HIGH * j / ROWS;
                share = Math.min(share, free.at(turn, x, y) / layout.depth(x, y));
            }
        return (float) share * SPARE;
    }

    /**
     * How far away a look meets a ball, counted in lengths of {@code way}; infinity when it passes by.
     *
     * @param way where the look goes, and {@code ball} the middle of the ball, both from the eyes
     */
    static double meets(Vector3f way, Vector3f ball, float radius) {
        double square = way.lengthSquared(), along = way.dot(ball) / square;
        double rest = ball.lengthSquared() - along * along * square;
        if (along <= 0 || rest >= radius * radius) return Double.POSITIVE_INFINITY;
        return Math.max(0, along - Math.sqrt((radius * radius - rest) / square));
    }

    private StageFit() {}
}
