package pl.mchosting.server.legendy;

/**
 * Where a companion moves around its owner (Fiq 2026-12-21): walkers stroll round the player on a slowly turning ring,
 * so a look round always catches one of them, but they step out of the middle of the view; flyers circle high above
 * the player's head. Pure, no Bukkit: positions are offsets from the owner's feet, frames are the game's 5-tick frames.
 */
final class CompanionOrbit {
    /** Ring radius of walkers, and how far a walker in front of the player steps aside. */
    static final double WALK = 3.6, CLEAR = 6.2;

    /** Height of flyers over the owner's feet: in the Colosseum, and in a fight (rooms have ceilings). */
    static final double SOAR = 7.5, LOW_FLIGHT = 3.4;

    /** Ring radius of flyers. */
    static final double SKY = 4.2;

    /** Half the angle of the cone in front of the player that walkers keep clear of (radians). */
    static final double VIEW = Math.toRadians(32);

    /** One full turn of the walkers' ring in frames (about 40 s), and of the flyers' (about 16 s). */
    static final int WALK_TURN = 160, FLY_TURN = 64;

    /**
     * Companions that fly: the model generator (resourcepack/v2/build.py, {@code flying}) lifts their models into a
     * flight pose, so the server keeps them in the air.
     */
    static boolean flies(int hero) {
        return hero == 5 || hero == 10 || hero == 38 || hero >= 15 && (hero % 15 == 4 || hero % 15 == 8);
    }

    /**
     * Offset {x, y, z} from the owner's feet for companion {@code index} of {@code total}. {@code forwardX, forwardZ}
     * is the owner's flat looking direction (unit), {@code fight} lowers flyers and tightens the ring.
     */
    static double[] offset(
            int index, int total, boolean flying, boolean fight, long frame, double forwardX, double forwardZ) {
        double share = 2 * Math.PI * index / Math.max(1, total);
        if (flying) {
            double a = share + 2 * Math.PI * frame / FLY_TURN;
            double r = (fight ? SKY * .7 : SKY) + Math.sin(frame * .11 + index) * .6;
            double y = (fight ? LOW_FLIGHT : SOAR) + Math.sin(frame * .23 + index * 1.7) * .5;
            return new double[] {Math.cos(a) * r, y, Math.sin(a) * r};
        }
        double a = share + 2 * Math.PI * frame / WALK_TURN + Math.sin(frame * .05 + index) * .35;
        double r = (fight ? WALK * .8 : WALK) + Math.sin(frame * .09 + index * 2.1) * .7;
        double x = Math.cos(a), z = Math.sin(a);
        // In the middle of the view: step out to the side of the cone and further away, still in sight.
        double ahead = x * forwardX + z * forwardZ;
        if (ahead > Math.cos(VIEW)) {
            double cross = forwardX * z - forwardZ * x;
            double side = cross >= 0 ? 1 : -1;
            double c = Math.cos(VIEW), s = Math.sin(VIEW) * side;
            x = forwardX * c - forwardZ * s;
            z = forwardZ * c + forwardX * s;
            r = Math.max(r, CLEAR);
        }
        return new double[] {x * r, 0, z * r};
    }

    private CompanionOrbit() {}
}
