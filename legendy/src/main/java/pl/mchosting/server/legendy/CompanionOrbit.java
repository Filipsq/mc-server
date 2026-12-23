package pl.mchosting.server.legendy;

/**
 * Where a companion moves around its owner (Fiq 2026-12-21): in the lobby walkers follow in a row behind the player,
 * in a fight they stroll round the player on a slowly turning ring and step out of the middle of the view; flyers
 * keep beside the player's shoulders, drift left and right while the player walks and hover in place, bobbing, while
 * the player stands. Pure, no Bukkit: positions are offsets from the owner's feet, frames are the game's 5-tick frames.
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

    /**
     * In its attack: the gap a companion leaves between itself and the line from its owner to the enemy, over how many
     * blocks it steps aside and back again, and how high over the feet of its owner it hides nothing any more.
     */
    private static final double GAP = .35, STEP = 2, OVERHEAD = 2.4;

    /** One full turn of the walkers' ring in frames (about 40 s). */
    static final int WALK_TURN = 160;

    /**
     * Companions that fly: the model generator (resourcepack/v2/build.py, {@code flying}) lifts their models into a
     * flight pose, so the server keeps them in the air.
     */
    static boolean flies(int hero) {
        Ultimate ultimate = Ultimate.of(hero);
        if (ultimate != null)
            return ultimate == Ultimate.WALGAR || ultimate == Ultimate.KARMELO || ultimate == Ultimate.ZACMIENIE;
        return hero == 5 || hero == 10 || hero == 38 || hero >= 15 && (hero % 15 == 4 || hero % 15 == 8);
    }

    /**
     * The place a big companion needs beyond that of an ordinary one: {@code wide} to each side, {@code ahead} in
     * front, and how far its place in the row behind the owner is moved because of it and its neighbours.
     */
    record Room(double wide, double ahead, double shift) {
        static final Room USUAL = new Room(0, 0, 0);
    }

    /** The place companion {@code index} of a team needs: only the ultimate ones ({@link Bones}) are that big. */
    static Room room(java.util.List<Integer> team, int[] stars, int index) {
        double[] wide = new double[team.size()];
        double ahead = 0, all = 0, before = 0;
        for (int i = 0; i < wide.length; i++) {
            CompanionGait.Rig rig = CompanionGait.of(team.get(i), stars[team.get(i)]);
            if (rig == null || rig.bones() == null) continue;
            wide[i] = rig.bones().wide;
            if (i == index) ahead = rig.bones().ahead;
            // The flyers are not in the row.
            if (flies(team.get(i))) continue;
            all += 2 * wide[i];
            before += i < index ? 2 * wide[i] : i == index ? wide[i] : 0;
        }
        return new Room(wide[index], ahead, before - all / 2);
    }

    /**
     * How far a companion steps aside on its way to the enemy, so that it does not stand right in front of its owner's
     * eyes: the bigger it is, the more. Nothing where it strikes, behind its owner and high over their head.
     *
     * @param along how far ahead of its owner it is, on the line to the enemy
     * @param left how far it still has from there to the place it strikes from
     * @param across how far it is beside that line; negative when it is on the other side of it
     * @param high its feet over the feet of its owner
     * @param width its width
     */
    static double aside(double along, double left, double across, double high, double width) {
        double need = width / 2 + GAP + .1 * Math.max(0, along) - across;
        if (need <= 0) return 0;
        double near = Math.clamp((along + width / 2 + STEP) / STEP, 0, 1);
        return need * near * Math.clamp(left / STEP, 0, 1) * Math.clamp((OVERHEAD - high) / .8, 0, 1);
    }

    /**
     * In the lobby the walkers follow in a row behind their owner (Fiq 2026-12-21: "postaci chodzące, tak jak latające,
     * powinny być za mną. Wszystkie"), the outer ones a little further back: the place {x, z} from the middle of the
     * row, which goes along (headX, headZ). {@code side} -1 swaps left and right ({@link CompanionFollow#side}).
     */
    static double[] row(int index, int total, double headX, double headZ, int side, Room room) {
        double lateral = side * ((index - (total - 1) / 2.0) * ROW + room.shift);
        double back = Math.abs(lateral) * .3 + room.ahead;
        return new double[] {-headZ * lateral - headX * back, headX * lateral - headZ * back};
    }

    static double[] offset(
            int index, int total, boolean flying, long frame, double forwardX, double forwardZ, double motion) {
        return offset(index, total, flying, frame, forwardX, forwardZ, motion, Room.USUAL);
    }

    /**
     * Offset {x, y, z} from the owner's feet for companion {@code index} of {@code total}. {@code forwardX, forwardZ}
     * is the owner's flat looking direction (unit), {@code motion} is how much the owner walks (0 standing, 1 walking or
     * faster). Walkers are here only in a fight; in the lobby they have their {@link #row}.
     */
    static double[] offset(
            int index,
            int total,
            boolean flying,
            long frame,
            double forwardX,
            double forwardZ,
            double motion,
            Room room) {
        double share = 2 * Math.PI * index / Math.max(1, total);
        if (flying) {
            double move = Math.clamp(motion, 0, 1);
            int side = index % 2 == 0 ? 1 : -1, rank = index / 2;
            double lateral =
                    side * (SHOULDER + rank * 1.1 + room.wide) + Math.sin(frame * .21 + index * 1.3) * DRIFT * move;
            double back = BEHIND + rank * .6 + .5 * move + room.ahead;
            double y = HOVER + rank * .35 + Math.sin(frame * .9 + index * 1.9) * BOB;
            // The owner's right hand (Minecraft: x east, z south) is (-forwardZ, forwardX).
            return new double[] {-forwardZ * lateral - forwardX * back, y, forwardX * lateral - forwardZ * back};
        }
        // In a fight they stroll round the owner on a slowly turning ring and keep the middle of the view clear.
        double a = share + 2 * Math.PI * frame / WALK_TURN + Math.sin(frame * .05 + index) * .35;
        double r = WALK * .8 + Math.sin(frame * .09 + index * 2.1) * .7 + room.wide;
        double x = Math.cos(a), z = Math.sin(a);
        // In the middle of the view: step out to the side of the cone and further away, still in sight.
        double ahead = x * forwardX + z * forwardZ;
        if (ahead > Math.cos(VIEW)) {
            double cross = forwardX * z - forwardZ * x;
            double side = cross >= 0 ? 1 : -1;
            double c = Math.cos(VIEW), s = Math.sin(VIEW) * side;
            x = forwardX * c - forwardZ * s;
            z = forwardZ * c + forwardX * s;
            r = Math.max(r, CLEAR + room.wide);
        }
        return new double[] {x * r, 0, z * r};
    }

    private CompanionOrbit() {}
}
