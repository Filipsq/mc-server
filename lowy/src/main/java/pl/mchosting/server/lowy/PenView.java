package pl.mchosting.server.lowy;

/**
 * The flight of the camera over a pen that was just made bigger: it starts low before the gate,
 * rises and drifts towards the middle of the plaza until the whole building fits in the picture.
 */
final class PenView {

    /** Length of the flight in ticks. */
    static final int TICKS = 66;
    /** When the name of the new level is written over the picture: its last blocks are landing. */
    static final int TITLE_TICK = 42;

    /** Sideways angle, seen from the middle of the pen. */
    private static final double FROM_SIDE = 3;

    private static final double TO_SIDE = 29;
    /** How steeply the camera looks down. */
    private static final double FROM_RISE = 14;

    private static final double TO_RISE = 40;
    private static final double FROM_FAR = 17;

    /** Where the camera is and where it looks. */
    record Shot(Point at, float yaw, float pitch) {}

    private PenView() {}

    /** The camera {@code tick} ticks after the start; {@code height} is the top of the building. */
    static Shot at(Plot plot, int height, double tick) {
        double time = Math.clamp(tick / TICKS, 0, 1);
        double part = time * time * (3 - 2 * time);
        double lookX = plot.minX() + Plot.WIDTH / 2.0;
        double side = Math.toRadians(mix(FROM_SIDE, TO_SIDE, part) * (lookX < 0 ? 1 : -1));
        double rise = Math.toRadians(mix(FROM_RISE, TO_RISE, part));
        double far = mix(FROM_FAR, 19 + height * 0.55, part);
        double lookY = Layout.STAND_Y + 1 + height * 0.4;
        double lookZ = plot.penMinZ() + Plot.PEN_DEPTH / 2.0 + 1;
        Point at = new Point(
                lookX + far * Math.cos(rise) * Math.sin(side),
                lookY + far * Math.sin(rise),
                lookZ + far * Math.cos(rise) * Math.cos(side));
        // Yaw 180 looks north, at the pen.
        return new Shot(at, (float) (180 - Math.toDegrees(side)), (float) Math.toDegrees(rise));
    }

    private static double mix(double from, double to, double part) {
        return from + (to - from) * part;
    }
}
