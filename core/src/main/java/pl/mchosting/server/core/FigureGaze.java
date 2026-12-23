package pl.mchosting.server.core;

import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Where a figure looks when a player is near: it turns its head to them, not further than a neck goes, and back to its work
 * when they leave. In the space of {@link FigurePlan}: z to where the figure faces, x to its left.
 */
final class FigureGaze {
    /** It notices a player this close, in blocks. */
    static final double NOTICES = 8;
    /** How far the head turns: to a side, up and down, in degrees. */
    static final float ASIDE = 60, UP = 20, DOWN = 16;
    /** Who stands further round than this is behind its back; it does not twist its neck for them. */
    private static final float BEHIND = 110;
    /** How much of the way it goes in one step, and how much of its attention a step takes. */
    private static final float QUICK = .5f, ATTENTION = .34f;

    private float aside, up, attention;

    /** Whether the head only does what the plan says. */
    boolean idle() {
        return attention == 0;
    }

    /**
     * One step, every few ticks.
     *
     * @param to from its eyes to the eyes of the player, in blocks; null when nobody is there
     */
    void step(Vector3f to) {
        boolean seen = to != null && Math.hypot(to.x, to.z) > .3 && to.length() < NOTICES;
        float side = seen ? (float) Math.toDegrees(Math.atan2(to.x, to.z)) : 0;
        if (!seen || Math.abs(side) > BEHIND) {
            attention = Math.max(0, attention - ATTENTION);
            return;
        }
        float wantedAside = Math.clamp(side, -ASIDE, ASIDE);
        float wantedUp = Math.clamp((float) Math.toDegrees(Math.atan2(to.y, Math.hypot(to.x, to.z))), -DOWN, UP);
        // The first glance goes straight there; the attention brings the head slowly.
        float way = idle() ? 1 : QUICK;
        aside += (wantedAside - aside) * way;
        up += (wantedUp - up) * way;
        attention = Math.min(1, attention + ATTENTION);
    }

    /** The turn of a head that the plan turns to {@code turn}. */
    Quaternionf over(Quaternionf turn) {
        Quaternionf look =
                new Quaternionf().rotateY((float) Math.toRadians(aside)).rotateX((float) -Math.toRadians(up));
        return new Quaternionf(turn).slerp(look, attention);
    }
}
