package pl.mchosting.server.legendy;

/**
 * When a companion turns half see-through, and when it is not shown at all (Fiq 2026-12-23: "jak gracz podbiega to żeby robili sie trochę
 * transparentni"): a player has come right up to it, or in a fight it is between a player and what they fight. Pure, no
 * Bukkit. It takes less to stay so than to become so, or it would flicker at the edge.
 */
final class CompanionVeil {
    /** The gap between a player and the companion's body, in blocks, under which it lets the player see through it. */
    static final double NEAR = 1.2, STAY = 1.5;

    /** Once see-through it stays so for half a second at least, in 5-tick frames: it is solid again as soon as it can be. */
    static final int HOLD = 2;

    /** How far from the line of sight its body may be and still be in the way, in blocks. */
    private static final double SIGHT = .1, SIGHT_STAY = .6;

    /** It hides an enemy only when it is nearer than that by this much. */
    private static final double SHORT = 1.5;

    /**
     * The body as a ball that is a little smaller than the box around it: wings and tails are thin.
     *
     * @param x its middle, as seen from the player's eyes
     */
    record Body(double x, double y, double z, double radius) {
        static double radius(double width, double length) {
            return Math.clamp((width + length) / 4, .4, 2);
        }
    }

    /** Whether the player is that close. Only the flat distance counts, unless it flies well over their head. */
    static boolean near(Body body, boolean was) {
        double over = Math.max(0, body.y - body.radius);
        double gap = Math.hypot(Math.hypot(body.x, body.z), over) - body.radius;
        return gap < (was ? STAY : NEAR);
    }

    /** Whether the player looks its way at all: in a fight nobody minds the one that stands close behind them. */
    static boolean before(Body body, double lookX, double lookZ, boolean was) {
        double look = Math.hypot(lookX, lookZ), far = Math.hypot(body.x, body.z);
        if (look < 1e-6 || far <= body.radius) return true;
        return (body.x * lookX + body.z * lookZ) / (look * far) > (was ? .3 : .5);
    }

    /**
     * Whether it is in the way of a player who fights.
     *
     * @param lookX the player's looking direction (unit)
     * @param enemy how far the player's enemy is, 0 without one
     */
    static boolean hides(Body body, double lookX, double lookY, double lookZ, double enemy, boolean was) {
        double along = body.x * lookX + body.y * lookY + body.z * lookZ;
        if (along <= 0 || along > enemy - SHORT) return false;
        double off = Math.sqrt(Math.max(0, body.x * body.x + body.y * body.y + body.z * body.z - along * along));
        return off < body.radius + (was ? SIGHT_STAY : SIGHT);
    }

    /** The gap under which the camera would be inside its model, and the one at which it may be shown again. */
    static final double INSIDE = .25, OUTSIDE = .7;

    /** How far over or under the eyes its body may end and still be in front of the camera. */
    private static final double LEVEL = .4;

    /**
     * Whether the camera of a player is in the body or about to be: that player alone does not see it at all then. The
     * server cannot tell when somebody looks from behind their own back, so this is about the eyes.
     *
     * @param half half of its height
     */
    static boolean inside(Body body, double half, boolean was) {
        return Math.abs(body.y) - half < LEVEL && Math.hypot(body.x, body.z) - body.radius < (was ? OUTSIDE : INSIDE);
    }

    private CompanionVeil() {}
}
