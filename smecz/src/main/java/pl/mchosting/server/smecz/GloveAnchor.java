package pl.mchosting.server.smecz;

/** Third-person wrist in world axes, relative to the feet. Body yaw is independent of head yaw. */
final class GloveAnchor {
    private GloveAnchor() {}

    static Vec3 offset(double yawDegrees, boolean right, boolean diving, boolean sneaking, int swingAge, int tick) {
        double yaw = Math.toRadians(yawDegrees);
        double phase = tick * Math.PI / 12;
        double angle = swingAge >= 0 && swingAge < 6 ? 1.65 * Math.sin(Math.PI * swingAge / 6) : 0;
        double lateral = (right ? 1 : -1) * (0.375 + 0.07 * Math.cos(phase));
        double height = diving ? 0.35 : (sneaking ? 0.76 : 0.95) + 0.56 * (1 - Math.cos(angle));
        double forward = diving ? 0.72 : 0.06 + 0.56 * Math.sin(angle);
        return new Vec3(
                -lateral * Math.cos(yaw) - forward * Math.sin(yaw),
                height + 0.07 * Math.sin(phase),
                forward * Math.cos(yaw) - lateral * Math.sin(yaw));
    }
}
