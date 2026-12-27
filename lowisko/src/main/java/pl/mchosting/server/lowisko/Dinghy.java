package pl.mchosting.server.lowisko;

/**
 * The way of the small boat of {@link Thrower#LODKA}: out to its circle, once around it while it spreads the groundbait, and
 * home to its owner, wherever they are by then. Only numbers; angles as in the game.
 */
final class Dinghy {

    enum Phase {
        OUT,
        SPREADS,
        HOME,
        /** It is back, or its owner is too far away. */
        GONE
    }

    /** Blocks a tick. */
    static final double SPEED = 0.55;

    /** The part of the circle at which it goes round. */
    private static final double ROUND = 0.62;

    /** So near to its owner it is taken out of the water. */
    private static final double HOME = 2.2;

    /** Ticks after which it gives up the way home. */
    private static final int LOST = 260;

    /** The part of a turn it makes in a tick. */
    private static final double RUDDER = 0.25;

    private final double middleX;
    private final double middleZ;
    private final double round;

    private double x;
    private double z;
    private double yaw;
    private double angle;
    private double turned;
    private int homing;
    private Phase phase = Phase.OUT;

    /** @param radius half as wide as the circle of groundbait */
    Dinghy(Aim.Spot start, Aim.Spot middle, double radius) {
        x = start.x();
        z = start.z();
        middleX = middle.x();
        middleZ = middle.z();
        round = radius * ROUND;
        angle = Math.hypot(x - middleX, z - middleZ) < 0.1 ? 0 : Math.atan2(x - middleX, z - middleZ);
        yaw = heading(middleX - x, middleZ - z);
    }

    /** One tick; {@code homeX} and {@code homeZ} are where its owner is now. */
    Phase tick(double homeX, double homeZ) {
        switch (phase) {
            case OUT -> {
                if (sail(middleX + Math.sin(angle) * round, middleZ + Math.cos(angle) * round)) {
                    phase = Phase.SPREADS;
                }
            }
            case SPREADS -> {
                angle += SPEED / round;
                turned += SPEED / round;
                sail(middleX + Math.sin(angle) * round, middleZ + Math.cos(angle) * round);
                if (turned >= 2 * Math.PI) {
                    phase = Phase.HOME;
                }
            }
            case HOME -> {
                sail(homeX, homeZ);
                if (Math.hypot(homeX - x, homeZ - z) < HOME || ++homing > LOST) {
                    phase = Phase.GONE;
                }
            }
            case GONE -> {}
        }
        return phase;
    }

    /** Goes on to a place; true when it is there. */
    private boolean sail(double toX, double toZ) {
        double away = Math.hypot(toX - x, toZ - z);
        if (away > 0.01) {
            yaw += Math.IEEEremainder(heading(toX - x, toZ - z) - yaw, 360) * RUDDER;
        }
        double part = away <= SPEED ? 1 : SPEED / away;
        x += (toX - x) * part;
        z += (toZ - z) * part;
        return part == 1;
    }

    private static double heading(double dx, double dz) {
        return Math.toDegrees(Math.atan2(-dx, dz));
    }

    double x() {
        return x;
    }

    double z() {
        return z;
    }

    double yaw() {
        return yaw;
    }
}
