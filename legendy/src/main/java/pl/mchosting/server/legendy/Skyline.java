package pl.mchosting.server.legendy;

import java.util.List;

/**
 * The parts of the Colosseum that the showpieces (Aurelion and the four guardians) must fit around, in blocks
 * relative to the lobby centre ({@link Expedition#center()}, feet level on the plaza floor).
 *
 * @param wallRadius distance from the centre to the inner face of the outer wall
 * @param wallHeight height of the wall top above the plaza floor
 * @param bastions where the guardians stand (on the bastion tops), each facing the centre
 */
record Skyline(double wallRadius, double wallHeight, List<Bastion> bastions) {
    /** A guardian's footing: x, z of its middle, the floor it stands on (above the plaza floor). */
    record Bastion(double x, double y, double z) {
        /**
         * Turn around +y in radians that makes a part looking at -z (how item displays show our models) face the
         * lobby centre.
         */
        double facing() {
            return Math.atan2(x, z);
        }
    }

    /**
     * Space kept around each guardian's vertical axis that the dragon never flies through (guardian depth plus a
     * margin), and how far above its head the dragon may still pass.
     */
    static final double GUARDIAN_REACH = 9, GUARDIAN_TOP = 30;

    /**
     * The lobby as built by {@link Lobby}: outer wall face, wall top and the four diagonal bastions of {@link Colosseum}.
     */
    static Skyline lobby() {
        var bastions = new java.util.ArrayList<Bastion>();
        for (var b : Colosseum.BASTIONS) bastions.add(new Bastion(b.x(), b.top() + 1, b.z()));
        return new Skyline(Colosseum.WALL_RADIUS, Colosseum.WALL_HEIGHT + 1, List.copyOf(bastions));
    }
}
