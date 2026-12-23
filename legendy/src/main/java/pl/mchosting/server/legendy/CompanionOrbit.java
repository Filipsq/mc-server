package pl.mchosting.server.legendy;

import pl.mchosting.server.legendy.act.Size;

/**
 * Where a companion stands around its owner. In the lobby walkers follow behind the player (Fiq 2026-12-21);
 * in a fight everybody keeps to the sides and leaves the middle to the enemy (Fiq 2026-12-23: "zeby trzymali sie
 * boków"). Flyers keep beside the player's shoulders, drift left and right while the player walks and hover in place,
 * bobbing, while the player stands. The bigger a companion is, the further away it keeps. Pure, no Bukkit: positions
 * are offsets from the owner's feet, frames are the game's 5-tick frames.
 */
final class CompanionOrbit {
    /**
     * In a fight: how far beside its owner an ordinary walker stands and by how much the next one of a side stands further
     * round; how far round the first one is depends on how it fights ({@link CompanionStyle#angle}).
     */
    static final double BESIDE = 3.7, NEXT = Math.toRadians(45);

    /** Nobody stands further round than that: right behind its owner is where they step back to. */
    private static final double ROUND = Math.toRadians(165);

    /** While a boss winds up its blow they step back by this much, and birds by these blocks: the floor is its own. */
    static final double YIELD = Math.toRadians(35), YIELD_FLYING = 1;

    /** In the lobby: how far behind the owner the middle of the walkers is. */
    static final double FOLLOW = 3.2;

    /** Their triangle: how far beside that the two in front go, how much nearer to the owner, and the gap between two. */
    private static final double FLANK = 1.55, NEARER = .5, GAP_WALKING = .3;

    /** The one behind follows no further back than this; it is rather the two in front that move apart. */
    private static final double LAST = 4.5;

    /**
     * Flyers keep close to the owner's shoulders (Fiq 2026-12-21: "jak chodzę, to żeby latał lewo, prawo, delikatnie
     * dryfował, a jak stoję w miejscu, to latał w miejscu"): the first a little to the right and behind, the second
     * to the left, further ones a step out. Height over the feet, sideways distance and how far behind.
     */
    static final double HOVER = 2.2, SHOULDER = 2.6, BEHIND = 1.9;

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
     * The place a big companion needs beyond that of an ordinary one: {@code wide} to each side and {@code ahead} in
     * front and behind.
     */
    record Room(double wide, double ahead) {
        static final Room USUAL = new Room(0, 0);
    }

    /** How much wider a companion is than an ordinary one, to each side, and how much longer in front. */
    private static double[] extra(int hero, int stars, boolean fight, double wish) {
        Size size = CompanionScale.size(hero, stars, fight, wish);
        double wide = Math.clamp(size.width() / 2 - HALF, 0, WIDEST),
                ahead = Math.clamp(size.length() / 2 - NOSE, 0, LONGEST);
        CompanionGait.Rig rig = CompanionGait.of(hero, stars);
        // Those with a skeleton of their own are not as wide in their models as they get when they move.
        if (rig == null || rig.bones() == null) return new double[] {wide, ahead};
        double share = CompanionScale.of(hero, stars, fight, wish);
        return new double[] {Math.max(wide, rig.bones().wide * share), Math.max(ahead, rig.bones().ahead * share)};
    }

    /** The place a companion needs. */
    static Room room(int hero, int stars, boolean fight) {
        return room(hero, stars, fight, 1);
    }

    /** @param wish as in {@link CompanionScale#of(int, int, boolean, double)} */
    static Room room(int hero, int stars, boolean fight, double wish) {
        double[] own = extra(hero, stars, fight, wish);
        return new Room(own[0], own[1]);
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
     * In the lobby the walkers follow in a loose triangle (Fiq 2026-12-23): two beside each other behind their owner and
     * the biggest one last, where it is out of view. In a narrow place they go one behind the other.
     *
     * @param rooms the places the walkers need, in the order of the team
     * @param file whether the place is narrow
     * @return for each of them how far it is beside the middle and how far behind it
     */
    static double[][] triangle(Room[] rooms, boolean file) {
        int count = rooms.length, last = count - 1;
        for (int i = count - 1; i >= 0; i--) if (bulk(rooms[i]) > bulk(rooms[last])) last = i;
        double[][] places = new double[count][];
        if (count == 0) return places;
        double behind = 0, end = -1;
        if (file) {
            // The biggest one last here as well.
            for (int k = 0; k < count; k++) {
                int i = k == count - 1 ? last : k < last ? k : k + 1;
                double half = NOSE + rooms[i].ahead;
                behind = end < 0 ? rooms[i].ahead : end + GAP_WALKING + half;
                places[i] = new double[] {0, behind};
                end = behind + half;
            }
            return places;
        }
        if (count == 1) return new double[][] {{0, rooms[0].ahead}};
        for (int i = 0; i < count; i++) {
            if (i == last && count > 2) continue;
            double back = rooms[i].ahead - NEARER;
            behind = Math.max(behind, back + NOSE + rooms[i].ahead);
            places[i] = new double[] {FLANK + rooms[i].wide, back};
        }
        double apart = 0;
        if (count > 2) {
            double back = behind + GAP_WALKING + NOSE + rooms[last].ahead;
            apart = Math.max(0, back - LAST) * .4;
            places[last] = new double[] {0, Math.min(back, LAST)};
        }
        int side = 1;
        for (int i = 0; i < count; i++) {
            if (places[i][0] == 0) continue;
            places[i][0] = side * (places[i][0] + apart);
            side = -side;
        }
        return places;
    }

    private static double bulk(Room room) {
        return room.wide + room.ahead;
    }

    /**
     * Offset {x, y, z} from the owner's feet for the companion at {@code post}. {@code forwardX, forwardZ}
     * is the owner's flat looking direction (unit), {@code motion} is how much the owner walks (0 standing, 1 walking or
     * faster). Walkers are here only in a fight; in the lobby they have their {@link #triangle}. {@code yielding} is
     * for the time a boss winds up its blow.
     */
    static double[] offset(
            CompanionStyle.Post post,
            long frame,
            double forwardX,
            double forwardZ,
            double motion,
            Room room,
            boolean yielding) {
        int side = post.side(), rank = post.rank();
        // Each one shifts its weight at its own time.
        double own = rank * 2 + (side > 0 ? 0 : 1);
        if (post.style() == CompanionStyle.FLYING) {
            double move = Math.clamp(motion, 0, 1);
            double lateral =
                    side * (SHOULDER + rank * 1.1 + room.wide) + Math.sin(frame * .21 + own * 1.3) * DRIFT * move;
            double back = BEHIND + rank * .6 + .5 * move + room.ahead + (yielding ? YIELD_FLYING : 0);
            double y = HOVER + rank * .35 + Math.sin(frame * .9 + own * 1.9) * BOB;
            // The owner's right hand (Minecraft: x east, z south) is (-forwardZ, forwardX).
            return new double[] {-forwardZ * lateral - forwardX * back, y, forwardX * lateral - forwardZ * back};
        }
        // One to the right, one to the left, the next one behind the first; they shift their weight now and then.
        double round = Math.toRadians(post.style().angle) + rank * NEXT + (yielding ? YIELD : 0);
        double angle = side * (Math.min(ROUND, round) + Math.sin(frame * .05 + own) * Math.toRadians(5));
        double far = BESIDE
                + post.style().out
                + room.wide
                + Math.max(0, room.ahead - room.wide) * .5
                + rank * .8
                + Math.sin(frame * .09 + own * 2.1) * .2;
        double cos = Math.cos(angle) * far, sin = Math.sin(angle) * far;
        return new double[] {forwardX * cos - forwardZ * sin, 0, forwardZ * cos + forwardX * sin};
    }

    private CompanionOrbit() {}
}
