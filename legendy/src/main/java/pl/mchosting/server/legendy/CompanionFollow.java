package pl.mchosting.server.legendy;

/**
 * One shared reference point per party member, updated every five ticks.
 * Only the formation follows this delayed position. Combat still uses the real player and camera.
 */
final class CompanionFollow {
    private double x, z, motion;
    private float yaw;
    private int turn, movingFrames;
    private boolean ready, following;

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
            yaw = camera;
            turn = movingFrames = 0;
            motion = 0;
            following = false;
            return;
        }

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
