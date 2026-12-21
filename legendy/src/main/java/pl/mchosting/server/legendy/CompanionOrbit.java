package pl.mchosting.server.legendy;

/**
 * Where a companion moves around its owner (Fiq 2026-12-21): in the lobby walkers follow in a row behind the player,
 * in a fight they stroll round the player on a slowly turning ring and step out of the middle of the view; flyers
 * keep beside the
 * player's shoulders, drift left and right while the player walks and hover in place, bobbing, while the player stands. Pure, no Bukkit: positions are offsets from the owner's feet, frames are the game's 5-tick frames.
 */
final class CompanionOrbit {
    /** In a fight: ring radius of walkers, and how far a walker in front of the player steps aside. */
    static final double WALK = 3.6, CLEAR = 6.2;

    /** In the lobby: how far behind the owner the row of walkers follows, and the gap between two of them. */
    static final double FOLLOW = 3.2, ROW = 2.7;

    /**
     * Flyers keep close to the owner's shoulders (Fiq 2026-12-21: "jak chodzę, to żeby latał lewo, prawo, delikatnie
     * dryfował, a jak stoję w miejscu, to latał w miejscu"): the first a little to the right and behind, the second
     * to the left, further ones a step out. Height over the feet, sideways distance and how far behind.
     */
    static final double HOVER = 2.2, SHOULDER = 1.7, BEHIND = 1.1;

    /** How far a flyer drifts left and right while its owner walks, and how much it bobs up and down. */
    static final double DRIFT = .9, BOB = .15;

    /** Half the angle of the cone in front of the player that walkers keep clear of (radians). */
    static final double VIEW = Math.toRadians(32);

    /** One full turn of the walkers' ring in frames (about 40 s). */
    static final int WALK_TURN = 160;

    /**
     * Companions that fly: the model generator (resourcepack/v2/build.py, {@code flying}) lifts their models into a
     * flight pose, so the server keeps them in the air.
     */
    static boolean flies(int hero) {
        return hero == 5 || hero == 10 || hero == 38 || hero >= 15 && (hero % 15 == 4 || hero % 15 == 8);
    }

    /**
     * Offset {x, y, z} from the owner's feet for companion {@code index} of {@code total}. {@code forwardX, forwardZ}
     * is the owner's flat looking direction (unit), {@code fight} tightens the walkers' ring, {@code motion} is how
     * much the owner walks (0 standing, 1 walking or faster).
     */
    static double[] offset(
            int index,
            int total,
            boolean flying,
            boolean fight,
            long frame,
            double forwardX,
            double forwardZ,
            double motion) {
        double share = 2 * Math.PI * index / Math.max(1, total);
        if (flying) {
            double move = Math.clamp(motion, 0, 1);
            int side = index % 2 == 0 ? 1 : -1, rank = index / 2;
            double lateral = side * (SHOULDER + rank * 1.1)
                    + Math.sin(frame * .21 + index * 1.3) * (DRIFT * move + .12 * (1 - move));
            double back = BEHIND + rank * .6 + .5 * move;
            double y = HOVER + rank * .35 + Math.sin(frame * .9 + index * 1.9) * BOB;
            // The owner's right hand (Minecraft: x east, z south) is (-forwardZ, forwardX).
            return new double[] {-forwardZ * lateral - forwardX * back, y, forwardX * lateral - forwardZ * back};
        }
        if (!fight) {
            // In the lobby the walkers follow in a row behind their owner (Fiq 2026-12-21: "postaci chodzące, tak
            // jak latające, powinny być za mną. Wszystkie"), the outer ones a little further back.
            double lateral = (index - (total - 1) / 2.0) * ROW;
            double back = FOLLOW + Math.abs(lateral) * .3 + Math.sin(frame * .07 + index * 2.3) * .12;
            return new double[] {-forwardZ * lateral - forwardX * back, 0, forwardX * lateral - forwardZ * back};
        }
        // In a fight they stroll round the owner on a slowly turning ring and keep the middle of the view clear.
        double a = share + 2 * Math.PI * frame / WALK_TURN + Math.sin(frame * .05 + index) * .35;
        double r = WALK * .8 + Math.sin(frame * .09 + index * 2.1) * .7;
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
