package pl.mchosting.server.legendy;

/**
 * One shared reference point per party member, updated every five ticks.
 * Only the formation follows this delayed position. Combat still uses the real player and camera.
 *
 * <p>In the lobby the triangle of walkers hangs on a rope behind its owner ({@link #tailX}): it goes where they have walked,
 * wherever they look. An owner who only looks around, or walks back towards the row, leaves the rope slack, and the
 * companions stay where they are.
 */
final class CompanionFollow {
    private double x, z, motion;
    private float yaw;
    private int turn, movingFrames;
    private boolean ready, following;

    /** Which way the places in a fight face, and whether they are just being turned. */
    private float stance;

    private boolean turning;

    /** How far the player looks round in a fight before the places turn along, how exactly then, and how fast. */
    private static final float GLANCE = 45, SETTLED = 8, SWING = 20;

    /** The walkers in the lobby: their middle, the way it goes (unit) and whether its left and right have changed places. */
    private double tailX, tailZ, headX, headZ;

    private int side = 1;

    /** Where the owner was last, and how far they have walked since. */
    private double lastX, lastZ, paceX, paceZ;

    void reset() {
        ready = false;
    }

    void update(double px, double pz, float camera) {
        double dx = px - x, dz = pz - z;
        double gap = Math.hypot(dx, dz);
        if (!ready || gap > 10) {
            ready = true;
            x = px;
            z = pz;
            yaw = stance = camera;
            turning = false;
            turn = movingFrames = 0;
            motion = 0;
            following = false;
            lastX = px;
            lastZ = pz;
            paceX = paceZ = 0;
            headX = forwardX();
            headZ = forwardZ();
            tailX = px - headX * CompanionOrbit.FOLLOW;
            tailZ = pz - headZ * CompanionOrbit.FOLLOW;
            side = 1;
            tight = 0;
            file = false;
            return;
        }
        drag(px, pz);
        face(camera);

        // Two different thresholds prevent tiny reversals from repeatedly starting and stopping the row.
        if (gap > .72) following = true;
        if (gap < .24) following = false;
        if (following) {
            double weight = gap > 4 ? .8 : .58;
            x += weight * dx;
            z += weight * dz;
            movingFrames++;
        }
        motion += ((following ? Math.min(1, gap * .65) : 0) - motion) * .45;
        if (motion < .035) motion = 0;

        // A glance lasting one sample should not send the outside companions across the screen.
        float delta = Facing.delta(yaw, camera);
        int direction = delta < 0 ? -1 : 1;
        if (Math.abs(delta) <= (following ? 10 : 18)) {
            turn = 0;
        } else if (turn != direction) {
            turn = direction;
        } else {
            yaw = Facing.turn(yaw, camera, Math.min(following ? 14 : 8, Math.abs(delta) * .24f));
        }
    }

    /** In a fight nobody runs round the player for every look aside, only when they turn to something else. */
    private void face(float camera) {
        float off = Math.abs(Facing.delta(stance, camera));
        if (off > GLANCE) turning = true;
        else if (off < SETTLED) turning = false;
        if (turning) stance = Facing.turn(stance, camera, SWING);
    }

    double stanceX() {
        return -Math.sin(Math.toRadians(stance));
    }

    double stanceZ() {
        return Math.cos(Math.toRadians(stance));
    }

    private void drag(double px, double pz) {
        paceX = px - lastX;
        paceZ = pz - lastZ;
        lastX = px;
        lastZ = pz;
        double dx = px - tailX, dz = pz - tailZ, rope = Math.hypot(dx, dz);
        if (rope <= CompanionOrbit.FOLLOW) return;
        dx /= rope;
        dz /= rope;
        // The owner walked through the row and out on the other side: everybody keeps their side and nobody crosses.
        if (dx * headX + dz * headZ < 0) side = -side;
        headX = dx;
        headZ = dz;
        tailX = px - dx * CompanionOrbit.FOLLOW;
        tailZ = pz - dz * CompanionOrbit.FOLLOW;
    }

    double tailX() {
        return tailX;
    }

    double tailZ() {
        return tailZ;
    }

    double headX() {
        return headX;
    }

    double headZ() {
        return headZ;
    }

    /** How long the place has been too narrow for two of them beside each other, and whether they go in single file. */
    private int tight;

    private boolean file;

    /** A frame in which they walk through a narrow place or not; a single post by the way changes nothing. */
    void narrow(boolean now) {
        tight = Math.clamp(tight + (now ? 2 : -1), 0, 8);
        file = file ? tight > 0 : tight >= 4;
    }

    boolean file() {
        return file;
    }

    int side() {
        return side;
    }

    double paceX() {
        return paceX;
    }

    double paceZ() {
        return paceZ;
    }

    /** Whether the player stands. */
    boolean rests() {
        return Math.hypot(paceX, paceZ) < .05;
    }

    double x() {
        return x;
    }

    double z() {
        return z;
    }

    double motion() {
        return motion;
    }

    double forwardX() {
        return -Math.sin(Math.toRadians(yaw));
    }

    double forwardZ() {
        return Math.cos(Math.toRadians(yaw));
    }

    int movingFrames() {
        return movingFrames;
    }

    /** Brake near the slot, but catch up with a sprinting owner before a teleport becomes necessary. */
    static double step(double distance, boolean flying) {
        if (distance < (flying ? .06 : .23)) return 0;
        if (distance > 16) return distance;
        return Math.min(distance * (flying ? .55 : .47), (flying ? 1.65 : 1.25) + .21 * Math.max(0, distance - 3));
    }

    static float stride(double distance) {
        if (distance <= .14 || distance > 5) return 0;
        return (float) Math.min(1, (distance - .14) / .65);
    }
}
