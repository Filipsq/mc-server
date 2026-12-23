package pl.mchosting.server.lowy;

/**
 * The part of a zone where the middle of a wild animal may be. The gates between the zones are
 * open (arrows fly through them), so nothing in the world stops an animal there: this invisible
 * fence does. It is narrower for wide animals, so the whole body stays inside, a block away from
 * the gate in front and from the next zone's gate (where a player's red wall stands) behind. To the
 * sides it keeps them in the valley, before the hills and houses of the {@link Land} that would hide them.
 */
record ZoneFence(double minX, double maxX, double minZ, double maxZ) {

    /** Free blocks between an animal's body and the gates. */
    static final double GATE_GAP = 1.0;
    /** The body of an animal stays so close to the middle line of the tunnel. */
    static final double VALLEY = 18;
    /** Animals this close to the fence are sent back towards the middle of the zone. */
    static final double TURN_BACK = 2.0;

    /** The fence of a zone on map 0 for an animal whose body is {@code halfWidth} wide to each side. */
    static ZoneFence of(Zone zone, double halfWidth) {
        double half = Math.max(0, halfWidth);
        return new ZoneFence(
                0.5 - VALLEY + half,
                0.5 + VALLEY - half,
                Layout.zoneStartZ(zone) + Layout.GATE_DEPTH + half + GATE_GAP,
                Layout.zoneEndZ(zone) + 1 - half - GATE_GAP);
    }

    double clampX(double x) {
        return Math.clamp(x, minX, maxX);
    }

    double clampZ(double z) {
        return Math.clamp(z, minZ, maxZ);
    }

    /** True if the spot is at the fence or so close that the animal should turn back. */
    boolean nearEdge(double x, double z) {
        return x < minX + TURN_BACK || x > maxX - TURN_BACK || z < minZ + TURN_BACK || z > maxZ - TURN_BACK;
    }
}
