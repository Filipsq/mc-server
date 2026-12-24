package pl.mchosting.server.api;

/**
 * Where to send a display entity so that the players see it exactly where it should be. Their games learn its turn
 * only in steps of 1.4 degrees, and a camera that turns slowly in such steps jerks. In every tick they move a display
 * a part of the way to where it was sent: with a glide of 10 ticks, a tenth. So it is sent 10 times as far as it
 * should go in the tick, and a step of 1.4 degrees moves the picture by not more than .07 degrees from its place. When
 * a message comes late, the display flies on by itself.
 */
public final class SteadyGlide {

    /** Ticks of the glide; the display entity must have it as its teleport duration. */
    public static final int TICKS = 10;
    /** Minecraft sends an angle as one of 256 steps. */
    public static final double STEP = 360.0 / 256;
    /** Sent farther than half a circle, a display would turn the other way. */
    private static final double FARTHEST_TURN = 170;
    /**
     * Sent farther than this many blocks, it could be out of the players' sight. The server also takes the place of a
     * camera entity for the place of who looks through it. A longer jump takes some ticks.
     */
    private static final double FARTHEST = 24;

    /** A place and a turn. */
    public record Pose(double x, double y, double z, double yaw, double pitch) {}

    private Pose seen;
    private Pose sent;
    /** Ticks until the display would be where it was sent. */
    private int left = 1;

    /** The display rests at {@code at}. */
    public SteadyGlide(Pose at) {
        seen = new Pose(at.x(), at.y(), at.z(), told(at.yaw()), told(at.pitch()));
        sent = seen;
    }

    /** The angle the players' games learn when the server has {@code angle}. */
    private static double told(double angle) {
        return Math.floor(angle / STEP) * STEP;
    }

    /** Where the players see the display. */
    public Pose seen() {
        return seen;
    }

    /** Where to send the display, so that it is seen at {@code to} in this tick. For every tick, also when it rests. */
    public Pose next(Pose to) {
        double x = to.x() - seen.x();
        double y = to.y() - seen.y();
        double z = to.z() - seen.z();
        double ahead = Math.min(TICKS, FARTHEST / Math.max(1e-9, Math.sqrt(x * x + y * y + z * z)));
        double yaw = TICKS * Math.IEEEremainder(to.yaw() - seen.yaw(), 360);
        double pitch = seen.pitch() + TICKS * (to.pitch() - seen.pitch());
        Pose next = new Pose(
                seen.x() + ahead * x,
                seen.y() + ahead * y,
                seen.z() + ahead * z,
                step(seen.yaw() + Math.clamp(yaw, -FARTHEST_TURN, FARTHEST_TURN)),
                step(Math.clamp(pitch, -90, 90)));
        left = next.equals(sent) ? Math.max(1, left - 1) : TICKS;
        sent = next;
        seen = new Pose(
                glide(seen.x(), next.x()),
                glide(seen.y(), next.y()),
                glide(seen.z(), next.z()),
                glide(seen.yaw(), next.yaw()),
                glide(seen.pitch(), next.pitch()));
        return next;
    }

    private static double step(double angle) {
        return Math.round(angle / STEP) * STEP;
    }

    /** What the players' games do in a tick. */
    private double glide(double from, double to) {
        return from + (to - from) / left;
    }
}
