package pl.mchosting.server.lowisko;

/**
 * The way of a boat back into its berth, tick by tick: it turns on the open water in front of it and then goes in with the stern
 * first, slower and slower. One that has only just set off goes straight back. Only numbers; places are those the {@link Berth} is
 * counted in.
 */
final class Glide {

    /** Where the boat is and where its bow looks. */
    record Pose(double x, double z, double yaw) {}

    /** The turn is over so far from the quay. */
    private static final double MOUTH = 16.5;

    /** Blocks a tick on the way in, before it slows down. */
    private static final double PACE = 0.36;

    /** Degrees a tick at most. */
    private static final double TURN = 3.6;

    /** A boat that has turned by less and is less far off the middle of its berth has no reason to go out first. */
    private static final double STRAIGHT = 12;

    private static final double ASIDE = 1;

    private final Pose from;
    private final Pose to;
    private final double[] speed;
    private final double[] mouth;
    private final double[] in;
    private final double turn;
    private final int round;
    private final int back;
    private int ticks;

    /**
     * @param from where the boat is now
     * @param speedX its way in this tick, so that nothing jerks
     */
    Glide(Berth berth, double length, Pose from, double speedX, double speedZ) {
        this.from = from;
        this.to = berthed(berth, length);
        this.speed = new double[] {speedX, speedZ};
        this.in = new double[] {-berth.outX() * PACE, -berth.outZ() * PACE};
        this.turn = Math.IEEEremainder(to.yaw - from.yaw, 360);
        double out = berth.out(from.x, from.z);
        double[] beside = berth.at(out);
        boolean straight = Math.abs(turn) < STRAIGHT && Math.hypot(from.x - beside[0], from.z - beside[1]) < ASIDE;
        this.mouth = straight && out < MOUTH ? beside : berth.at(MOUTH);
        double far = Math.hypot(mouth[0] - from.x, mouth[1] - from.z);
        this.round = (int) Math.ceil(Math.max(18, Math.max(far / PACE, Math.abs(turn) / TURN)));
        double rest = Math.hypot(to.x - mouth[0], to.z - mouth[1]);
        // From full speed to nothing: twice as long as with full speed all the way.
        this.back = (int) Math.ceil(2 * rest / PACE);
    }

    /** How a boat of this length lies in its berth. */
    static Pose berthed(Berth berth, double length) {
        return new Pose(berth.boatX(length), berth.boatZ(length), berth.yaw());
    }

    /** One tick farther. */
    Pose next() {
        ticks = Math.min(ticks + 1, round + back);
        if (ticks <= round) {
            double part = ticks / (double) round;
            return new Pose(
                    curve(from.x, speed[0], mouth[0], in[0], part),
                    curve(from.z, speed[1], mouth[1], in[1], part),
                    from.yaw + turn * Site.smooth(part));
        }
        double part = (ticks - round) / (double) back;
        double gone = 1 - (1 - part) * (1 - part);
        return new Pose(mouth[0] + (to.x - mouth[0]) * gone, mouth[1] + (to.z - mouth[1]) * gone, from.yaw + turn);
    }

    /** From one place to another with the given speeds at both ends. */
    private double curve(double start, double leaves, double end, double comes, double t) {
        double square = t * t;
        double cube = square * t;
        return start * (2 * cube - 3 * square + 1)
                + leaves * round * (cube - 2 * square + t)
                + end * (3 * square - 2 * cube)
                + comes * round * (cube - square);
    }

    boolean done() {
        return ticks >= round + back;
    }

    /**
     * Whether a boat can go this way without touching anything; the way is gone afterwards.
     *
     * @param shadow a boat of the same size in the world that nobody sees
     * @param middle from the places of the berths to those of the world
     */
    boolean clear(Hull shadow, int middle) {
        while (!done()) {
            Pose pose = next();
            shadow.lead(pose.x + middle, pose.z, pose.yaw);
            if (!shadow.afloat()) {
                return false;
            }
        }
        return true;
    }

    /** All ticks it takes. */
    int length() {
        return round + back;
    }
}
