package pl.mchosting.server.legendy;

import pl.mchosting.server.legendy.act.Size;

/**
 * Where a companion stands around its owner. In the lobby walkers follow in a row behind the player (Fiq 2026-12-21);
 * in a fight everybody keeps to the sides and leaves the middle to the enemy (Fiq 2026-12-23: "zeby trzymali sie
 * boków"). Flyers keep beside the player's shoulders, drift left and right while the player walks and hover in place,
 * bobbing, while the player stands. The bigger a companion is, the further away it keeps. Pure, no Bukkit: positions
 * are offsets from the owner's feet, frames are the game's 5-tick frames.
 */
final class CompanionOrbit {
    /**
     * In a fight: how far beside its owner an ordinary walker stands, how far round from straight ahead the first of a
     * side has its place and by how much the next one of that side stands further back.
     */
    static final double BESIDE = 3.1, SIDE = Math.toRadians(100), NEXT = Math.toRadians(45);

    /** While a boss winds up its blow they step back by this much, and birds by these blocks: the floor is its own. */
    static final double YIELD = Math.toRadians(35), YIELD_FLYING = 1;

    /** In the lobby: how far behind the owner the row of walkers follows, and the gap between two of them. */
    static final double FOLLOW = 3.2, ROW = 2.7;

    /**
     * Flyers keep close to the owner's shoulders (Fiq 2026-12-21: "jak chodzę, to żeby latał lewo, prawo, delikatnie
     * dryfował, a jak stoję w miejscu, to latał w miejscu"): the first a little to the right and behind, the second
     * to the left, further ones a step out. Height over the feet, sideways distance and how far behind.
     */
    static final double HOVER = 2.2, SHOULDER = 2.3, BEHIND = 1.6;

    /** How far a flyer drifts left and right while its owner walks, and how much it bobs up and down. */
    static final double DRIFT = .9, BOB = .15;

    /**
     * In its attack: the gap a companion leaves between itself and the line from its owner to the enemy, over how many
     * blocks it steps aside and back again, and how high over the feet of its owner it hides nothing any more.
     */
    private static final double GAP = .35, STEP = 2, OVERHEAD = 2.4;

    /** Half of the width and of the length of an ordinary companion; what is more needs room of its own, up to a point. */
    private static final double HALF = 1.1, NOSE = .7, WIDEST = 1.6, LONGEST = 2.5;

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

    /** How much wider a companion is than an ordinary one, to each side, and how much longer in front. */
    private static double[] extra(int hero, int stars, boolean fight) {
        Size size = CompanionScale.size(hero, stars, fight);
        double wide = Math.clamp(size.width() / 2 - HALF, 0, WIDEST),
                ahead = Math.clamp(size.length() / 2 - NOSE, 0, LONGEST);
        CompanionGait.Rig rig = CompanionGait.of(hero, stars);
        // Those with a skeleton of their own are not as wide in their models as they get when they move.
        if (rig == null || rig.bones() == null) return new double[] {wide, ahead};
        double share = CompanionScale.of(hero, stars, fight);
        return new double[] {Math.max(wide, rig.bones().wide * share), Math.max(ahead, rig.bones().ahead * share)};
    }

    /** The place companion {@code index} of a team needs. */
    static Room room(java.util.List<Integer> team, int[] stars, int index, boolean fight) {
        double all = 0, before = 0;
        double[] own = {0, 0};
        for (int i = 0; i < team.size(); i++) {
            double[] extra = extra(team.get(i), stars[team.get(i)], fight);
            if (i == index) own = extra;
            // The flyers are not in the row.
            if (flies(team.get(i))) continue;
            all += 2 * extra[0];
            before += i < index ? 2 * extra[0] : i == index ? extra[0] : 0;
        }
        return new Room(own[0], own[1], before - all / 2);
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

    /**
     * Offset {x, y, z} from the owner's feet for companion {@code index}. {@code forwardX, forwardZ}
     * is the owner's flat looking direction (unit), {@code motion} is how much the owner walks (0 standing, 1 walking or
     * faster). Walkers are here only in a fight; in the lobby they have their {@link #row}. {@code yielding} is
     * for the time a boss winds up its blow.
     */
    static double[] offset(
            int index,
            boolean flying,
            long frame,
            double forwardX,
            double forwardZ,
            double motion,
            Room room,
            boolean yielding) {
        if (flying) {
            double move = Math.clamp(motion, 0, 1);
            int side = index % 2 == 0 ? 1 : -1, rank = index / 2;
            double lateral =
                    side * (SHOULDER + rank * 1.1 + room.wide) + Math.sin(frame * .21 + index * 1.3) * DRIFT * move;
            double back = BEHIND + rank * .6 + .5 * move + room.ahead + (yielding ? YIELD_FLYING : 0);
            double y = HOVER + rank * .35 + Math.sin(frame * .9 + index * 1.9) * BOB;
            // The owner's right hand (Minecraft: x east, z south) is (-forwardZ, forwardX).
            return new double[] {-forwardZ * lateral - forwardX * back, y, forwardX * lateral - forwardZ * back};
        }
        // One to the right, one to the left, the next one behind the first; they shift their weight now and then.
        int side = index % 2 == 0 ? 1 : -1, rank = index / 2;
        double angle = side
                * (SIDE + rank * NEXT + (yielding ? YIELD : 0) + Math.sin(frame * .05 + index) * Math.toRadians(5));
        double far = BESIDE
                + room.wide
                + Math.max(0, room.ahead - room.wide) * .5
                + rank * .8
                + Math.sin(frame * .09 + index * 2.1) * .2;
        double cos = Math.cos(angle) * far, sin = Math.sin(angle) * far;
        return new double[] {forwardX * cos - forwardZ * sin, 0, forwardZ * cos + forwardX * sin};
    }

    private CompanionOrbit() {}
}
