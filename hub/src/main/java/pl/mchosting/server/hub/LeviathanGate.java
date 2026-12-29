package pl.mchosting.server.hub;

import java.util.Locale;
import java.util.Set;
import pl.mchosting.server.api.FishingGame;

/**
 * The way to the fishing game on its own islet: a lagoon, a pier that leads into a boathouse, and
 * the {@link Leviathan} coiled around it, looking at the bait of a giant fishing rod.
 */
final class LeviathanGate {

    static final String GAME = FishingGame.ID;

    /** How far the models are seen: the larger ones from the plaza, the fish under the water only from the shore. */
    private static final float PLAZA = 1;

    private static final float SHORE = .4f;

    /** No part of the islet is further than this from the middle of the entrance, along either axis. */
    static final int LAGOON_REACH = 34;

    /** Where the lagoon runs over the edge of its islet: degrees from the pier to the right, and half the width. */
    private static final double[][] FALLS = {{25, 10}, {-27, 10}, {-96, 13}, {-142, 12}, {118, 11}, {180, 26}};

    private static final int SHORTEST_FALL = 24;
    static final int LONGEST_FALL = 36;

    /** Height of the lowest row of the board with the name. */
    private static final int BOARD = 8;

    private static final int SPRING = 4;
    static final int PORTAL = 1;
    /** The surface of the water, seen from the floor of the blocks at h = 0. */
    private static final double WATER = .888;

    private static final String DECK = "spruce";
    /** The light wood around the walls of the boathouse. */
    private static final String TRIM = "stripped_pale_oak_log";

    private static final String POST = "spruce_log";

    private static final Shapes.Roof ROOF =
            new Shapes.Roof("dark_oak", "deepslate_tile", "dark_oak_planks", "deepslate_tiles");

    private LeviathanGate() {}

    static void build(Frame l, Scene scene, boolean closed) {
        lagoon(l);
        lighthouse(l.moved(24, 0, -4));
        palm(l.moved(17, 0, -13), 8, 1.6);
        palm(l.moved(-16, 0, -8), 7, -1.8);
        boathouse(l);
        Leviathan.build(l);
        pier(l);
        board(l, scene, closed);
        PortalLook.LOWISKO.hang(l, scene, PORTAL);
        rod(l, scene);
        port(l);
        boats(l, scene);
        fish(l, scene);
        scene.host(
                l,
                -6,
                -9,
                -14,
                DECK,
                "hub/rybak",
                Set.of(),
                Scene.Errand.JOIN_GAME,
                GAME,
                "Rybak",
                closed ? "Szykuję łódki, zajrzyj później" : "Wskakuj na pomost, biorą!",
                "#7dffe4");
    }

    // ---- water ------------------------------------------------------------

    /** Below 1 in the lagoon, higher the further a place is from its shore. */
    private static double shore(double u, double d) {
        double ragged = (Noise.soft(u + 40, 0, d + 40, 81, 4) - .5) * .5;
        double front = Shapes.square((u - 2.5) / 17) + Shapes.square((d + 3) / 11.5);
        double back = Shapes.square((u + 2) / 12.0) + Shapes.square((d - 10) / 7.0);
        double left = Shapes.square((u + 13) / 9.0) + Shapes.square((d - 5) / 6.0);
        return Math.min(front, Math.min(back, left)) + ragged;
    }

    private static boolean water(int u, int d) {
        return shore(u, d) <= 1;
    }

    /** The land around the lagoon as {@link Valley#inland}: 0 at its edge, below 0 in the void. */
    static double islet(double x, double z) {
        double u = Valley.LAGOON[1] - z;
        double d = Valley.LAGOON[0] - x;
        double angle = Math.toDegrees(Math.atan2(u, -d));
        double beach = 1.3 + Noise.soft(u * .4, 0, d * .4, 87, 3) * .5;
        for (double[] fall : FALLS) {
            double off = Math.abs(Math.IEEEremainder(angle - fall[0], 360)) - fall[1];
            beach = Math.min(beach, .93 + Math.max(0, off) * .06);
        }
        double rock = 1 - Math.hypot(u - 24, d + 4) / 8.5;
        return Math.max((beach - shore(u, d)) * .13, rock * .17);
    }

    /** Whether a column of the world belongs to the lagoon, whose water is turquoise like a warm sea. */
    static boolean isLagoon(int x, int z) {
        int u = Valley.LAGOON[1] - z;
        int d = Valley.LAGOON[0] - x;
        return Valley.inland(x, z) > 0 ? water(u, d) : falls(u, d, x, z);
    }

    /** Whether the lagoon falls into the void there: next to its water, but over the edge of the islet. */
    private static boolean falls(int u, int d, int x, int z) {
        if (Math.abs(u) > LAGOON_REACH || Math.abs(d) > LAGOON_REACH) {
            return false;
        }
        for (Side side : Side.values()) {
            int nextX = x + side.dx;
            int nextZ = z + side.dz;
            if (islet(nextX, nextZ) > 0 && water(Valley.LAGOON[1] - nextZ, Valley.LAGOON[0] - nextX)) {
                return true;
            }
        }
        return false;
    }

    private static void lagoon(Frame l) {
        for (int u = -LAGOON_REACH; u <= LAGOON_REACH; u++) {
            for (int d = -LAGOON_REACH; d <= LAGOON_REACH; d++) {
                int x = l.x(u, d);
                int z = l.z(u, d);
                if (islet(x, z) > 0) {
                    if (water(u, d)) {
                        water(l, u, d, x, z);
                    } else if (shore(u, d) < (d < -9 ? 1.42 : 1.18)) {
                        l.set(u, 0, d, Noise.at(x, z, 82) < .25 ? Paint.COBBLE : "smooth_sandstone");
                    }
                } else if (falls(u, d, x, z)) {
                    int length = SHORTEST_FALL + (int) (Noise.at(x, z, 88) * (LONGEST_FALL - SHORTEST_FALL));
                    l.map().column(x, z, -length, 0, "water");
                }
            }
        }
    }

    private static void water(Frame l, int u, int d, int x, int z) {
        boolean deep = islet(x, z) > .06 && water(u - 2, d) && water(u + 2, d) && water(u, d - 2) && water(u, d + 2);
        int floor = deep ? -3 : -1;
        for (int h = 0; h > floor; h--) {
            l.set(u, h, d, "water");
        }
        l.set(u, floor, d, bottom(x, z));
        l.set(u, floor - 1, d, Paint.ROCK);
        if (Math.abs(u) > 3 && Noise.at(x, z, 85) < .04) {
            l.set(u, 1, d, "lily_pad");
        } else if (deep && Noise.at(x, z, 86) < .3) {
            l.set(u, floor + 1, d, "seagrass");
        }
    }

    private static String bottom(int x, int z) {
        double kind = Noise.at(x, z, 83);
        if (kind < .09) {
            return "sea_lantern";
        }
        double patch = Noise.soft(x, 0, z, 84, 4);
        if (patch > .66) {
            return kind < .4 ? "tube_coral_block" : kind < .7 ? "brain_coral_block" : "fire_coral_block";
        }
        return patch < .4 ? "prismarine" : "smooth_sandstone";
    }

    // ---- wood -------------------------------------------------------------

    private static void pier(Frame l) {
        for (int d = -14; d <= -1; d++) {
            for (int u = -2; u <= 2; u++) {
                l.set(u, 1, d, Paint.slab(Math.floorMod(d, 4) == 0 ? "dark_oak" : DECK));
            }
        }
        // The deck of the fisherman.
        for (int u = -8; u <= -3; u++) {
            for (int d = -11; d <= -7; d++) {
                l.set(u, 1, d, Paint.slab(Math.floorMod(u, 4) == 1 ? "dark_oak" : DECK));
            }
        }
        int[][] posts = {
            {-3, -14, 2}, {3, -14, 2}, {3, -10, 1}, {3, -6, 2}, {-3, -6, 2}, {-9, -11, 1}, {-9, -7, 2}, {-6, -6, 1}
        };
        for (int[] post : posts) {
            l.box(post[0], -2, post[1], post[0], post[2], post[1], Paint.log(POST, "y"));
            if (post[2] == 2 && post[1] > -14) {
                l.set(post[0], 3, post[1], Paint.LANTERN);
            }
        }
        for (int side : new int[] {-1, 1}) {
            l.set(side * 3, 3, -14, Paint.LANTERN);
        }
    }

    private static void boathouse(Frame l) {
        int w = 6;
        for (int d = 0; d <= 9; d++) {
            for (int u = -w; u <= w; u++) {
                for (int h = -2; h <= 8; h++) {
                    l.set(u, h, d, h < 1 ? Paint.COBBLE : wall(l, u, h, d, w));
                }
            }
        }
        aquarium(l);
        GateParts.dig(l, 0, PORTAL + GateParts.DEPTH, SPRING);
        l.box(-GateParts.HALF, 0, 0, GateParts.HALF, 0, 9, "spruce_planks");
        for (int u = -4; u <= 4; u++) {
            for (int h = 1; h <= 8; h++) {
                if (GateParts.ring(u, h, SPRING)) {
                    l.set(u, h, -1, Paint.log("stripped_spruce_wood", "y"));
                }
            }
        }
        for (int d = 1; d <= 4; d += 3) {
            l.set(0, 7, d, Paint.HANGING_LANTERN);
        }
        GateParts.whirl(l, PORTAL + GateParts.DEPTH, SPRING, "blue_concrete", "cyan_concrete", "light_blue_concrete");
        roof(l, w);
    }

    private static String wall(Frame l, int u, int h, int d, int w) {
        boolean corner = Math.abs(u) == w && (d == 0 || d == 9);
        if (corner || Math.abs(u) == w && d % 3 == 0) {
            return Paint.log(TRIM, "y");
        }
        if (h == 8 || h == 1) {
            return Paint.log(TRIM, Math.abs(u) == w ? l.axisD() : l.axisU());
        }
        if (Math.abs(u) == w && h >= 3 && h <= 5) {
            return "light_blue_stained_glass";
        }
        return "mangrove_planks";
    }

    /** Fish tanks in both walls of the tunnel. */
    private static void aquarium(Frame l) {
        String[] corals = {"tube_coral", "brain_coral", "bubble_coral", "fire_coral", "horn_coral"};
        for (int side : new int[] {-1, 1}) {
            for (int d = 1; d <= 6; d++) {
                l.set(side * 5, 1, d, "sea_lantern");
                l.box(side * 5, 2, d, side * 5, 5, d, "water");
                l.set(side * 5, 2, d, corals[Math.floorMod(d + side, 5)] + "[waterlogged=true]");
                l.box(side * 4, 2, d, side * 4, 4, d, "glass");
            }
        }
    }

    /** A gable roof with its ridge along the tunnel; the monster lies on it. */
    private static void roof(Frame l, int w) {
        for (int d = -2; d <= 10; d++) {
            for (int u = -w - 2; u <= w + 2; u++) {
                int rise = Math.min(4, w + 2 - Math.abs(u));
                int h = 8 + rise;
                int x = l.x(u, d);
                int z = l.z(u, d);
                boolean rim = d == -2 || d == 10;
                if (d >= 0 && d <= 9 && Math.abs(u) <= w) {
                    for (int y = 9; y < h; y++) {
                        l.set(u, y, d, "spruce_planks");
                    }
                }
                Side up = u < 0 ? l.right() : l.left();
                boolean flat = rise == 4;
                if (flat) {
                    l.set(u, h, d, rim ? "dark_oak_planks" : ROOF.full(x, h, z));
                } else {
                    l.set(u, h, d, rim ? Paint.stairs("dark_oak", up, false) : ROOF.stairs(x, h, z, up));
                }
            }
        }
    }

    private static void board(Frame l, Scene scene, boolean closed) {
        int half = 7;
        int d = -3;
        for (int u = -half; u <= half; u++) {
            for (int k = 0; k <= 3; k++) {
                boolean frame = k == 0 || k == 3;
                l.set(u, BOARD + k, d, frame ? Paint.log("stripped_dark_oak_log", l.axisU()) : "dark_oak_planks");
            }
        }
        for (int side : new int[] {-1, 1}) {
            l.box(side * 8, -2, d, side * 8, BOARD + 4, d, Paint.log(POST, "y"));
            l.set(side * 8, BOARD + 5, d, Paint.LANTERN);
            l.set(side * 7, BOARD - 1, d, Paint.HANGING_LANTERN);
        }
        // The last word of the name is the large one.
        String name = FishingGame.NAME.toUpperCase(Locale.ROOT);
        int last = name.lastIndexOf(' ');
        if (last > 0) {
            Vec above = l.at(0, BOARD + 2.5, d - .62);
            scene.label(
                    above,
                    "<#fff3c4><b>" + name.substring(0, last) + "</b>",
                    4.2,
                    l.front().yaw(),
                    false);
        }
        String large = name.substring(last + 1);
        scene.title(l, BOARD + .4, d - .62, Scene.gradient(large, "#7dffe4", "#4fb4ff"), 8.4);
        if (closed) {
            scene.label(
                    l.at(0, 6.3, d - .4),
                    "<#ffd95a>Otwarcie wkrótce",
                    2.5,
                    l.front().yaw(),
                    true);
        } else {
            scene.players(l, 6.3, d - .4, GAME);
        }
    }

    /** A fishing rod as high as the gate; its line ends in front of the monster's mouth. */
    private static void rod(Frame l, Scene scene) {
        Vec foot = new Vec(-13, 1, -7);
        Vec b = new Vec(-17, 15, -6);
        Vec c = new Vec(-14, 36, -8);
        Vec tip = new Vec(0, 33, -10);
        for (int i = 0; i <= 200; i++) {
            double t = i / 200.0;
            Vec p = Vec.onCurve(foot, b, c, tip, t);
            boolean handle = t < .15;
            boolean ring = (int) (t * 24) % 5 == 0;
            double radius = handle ? .95 : .62;
            Shapes.ellipsoid(
                    l,
                    p,
                    radius,
                    radius,
                    radius,
                    handle ? Paint.log("stripped_oak_wood", "y") : ring ? "gold_block" : "red_concrete");
        }
        for (int k = -1; k <= 1; k++) {
            l.set(-13 + k, 6, -8, "light_gray_concrete");
            l.set(-13, 6 + k, -8, "light_gray_concrete");
        }
        l.set(-13, 6, -9, "gold_block");
        l.box(0, 18, -10, 0, 32, -10, "end_rod[facing=down]");
        fish(scene, "karp", "_zlota", l.at(0, 16.3, -10), 1.9, 0, Scene.Motion.turning(200), PLAZA);
    }

    // ---- things around ----------------------------------------------------

    private static void lighthouse(Frame l) {
        for (int h = 0; h <= 3; h++) {
            Shapes.disc(l.map(), l.x0(), h, l.z0(), 5.2 - h * .7, Paint.COBBLE);
        }
        int top = 15;
        for (int h = 3; h < top; h++) {
            String colour = (h - 3) / 3 % 2 == 0 ? "white_concrete" : "red_concrete";
            Shapes.disc(l.map(), l.x0(), h, l.z0(), h < 9 ? 2.9 : 2.5, colour);
        }
        Shapes.disc(l.map(), l.x0(), top, l.z0(), 3.3, "polished_deepslate");
        for (int u = -3; u <= 3; u++) {
            for (int d = -3; d <= 3; d++) {
                double r = Math.hypot(u, d);
                if (r < 3.3 && r >= 2.5) {
                    l.set(u, top + 1, d, "dark_oak_fence");
                }
            }
        }
        for (int h = top + 1; h <= top + 2; h++) {
            Shapes.disc(l.map(), l.x0(), h, l.z0(), 1.9, "ochre_froglight[axis=y]");
        }
        Shapes.disc(l.map(), l.x0(), top + 3, l.z0(), 2.9, "deepslate_tiles");
        Shapes.disc(l.map(), l.x0(), top + 4, l.z0(), 1.9, "deepslate_tiles");
        l.set(0, top + 5, 0, "deepslate_tiles");
        l.set(0, top + 6, 0, "lightning_rod[facing=up]");
    }

    /** A palm {@code height} blocks high whose top leans {@code lean} blocks to the right. */
    private static void palm(Frame l, int height, double lean) {
        Vec top = l.at(lean, height, 0);
        Shapes.tube(
                l.map(),
                l.at(0, 0, 0),
                l.at(0, height * .4, 0),
                l.at(lean, height * .6, 0),
                top,
                .8,
                .5,
                "jungle_wood");
        for (int k = 0; k < 7; k++) {
            double angle = Math.PI * 2 * k / 7 + height;
            for (double r = 0; r <= 4.4; r += .5) {
                double drop = .5 - r * r * .13;
                Vec leaf = top.plus(Math.cos(angle) * r, 1 + drop, Math.sin(angle) * r);
                l.map()
                        .setIfAir(
                                (int) Math.round(leaf.x()),
                                (int) Math.round(leaf.h()),
                                (int) Math.round(leaf.z()),
                                Paint.leaves("jungle"));
            }
        }
    }

    /** Barrels and buoys. */
    private static void port(Frame l) {
        l.set(-8, 2, -11, Paint.barrel("up"));
        l.set(-7, 2, -11, Paint.barrel("up"));
        l.set(-8, 3, -11, Paint.barrel("up"));
        int[][] buoys = {{5, -11}, {17, -1}, {-12, -1}};
        for (int[] buoy : buoys) {
            l.set(buoy[0], 0, buoy[1], "white_concrete");
            l.set(buoy[0], 1, buoy[1], "red_nether_brick_wall");
            l.set(buoy[0], 2, buoy[1], Paint.LANTERN);
        }
    }

    // ---- models of the game -----------------------------------------------

    /** Part of a boat: a model of the fishing game and its place, x to the left of the crew and z to the stern. */
    private record Part(String model, double x, double h, double z) {}

    /** Two boats of the game at the pier: the red cutter and the rowing boat. */
    private static void boats(Frame l, Scene scene) {
        boat(scene, l.at(12.5, WATER, -10), 2.8522, l.front().yaw() + 62, new Part("kuter_kadlub", 0, 1.6043, 0));
        boat(
                scene,
                l.at(-10.5, WATER, -4.5),
                1.8087,
                l.front().yaw() + 14,
                new Part("lodz_kadlub", 0, 1.0174, 0),
                new Part("lodz_wioslo_prawe", 1.2435, 1.0174, 0),
                new Part("lodz_wioslo_lewe", -1.2435, 1.0174, 0));
    }

    /** A boat whose bow points to {@code heading}. */
    private static void boat(Scene scene, Vec at, double scale, double heading, Part... parts) {
        double yaw = heading + 180;
        double cos = Math.cos(Math.toRadians(yaw));
        double sin = Math.sin(Math.toRadians(yaw));
        for (Part part : parts) {
            Vec place = at.plus(part.x * cos - part.z * sin, part.h, part.x * sin + part.z * cos);
            scene.model("lowisko/lodka_" + part.model, place, scale, yaw, new Scene.Motion(0, 0, .07), PLAZA);
        }
    }

    /** Fish of the game that go around in the lagoon; the fin of the shark is above the water. */
    private static void fish(Frame l, Scene scene) {
        fish(scene, "rekin", "", l.at(13, .1, -2.5), 1.9, 78, new Scene.Motion(600, 3, 0), PLAZA);
        // The pike goes around a post of the pier, so it comes out from under the boards again and again.
        fish(scene, "szczupak", "", l.at(3, -.9, -5.5), 1.3, 0, new Scene.Motion(-420, 2.4, 0), SHORE);
        for (int i = 0; i < 2; i++) {
            fish(scene, "makrela", "", l.at(-4.5, -.8, -3), 1.1, i * 170, new Scene.Motion(300, 1.6, 0), SHORE);
            fish(scene, "okon", "", l.at(8.5, -.7, -6.5), 1.1, 60 + i * 190, new Scene.Motion(-320, 1.8, 0), SHORE);
        }
        // In the tanks of the tunnel, along the glass.
        String[][] kinds = {{"konik", "ciernik"}, {"okon", "makrela"}};
        for (int side = 0; side < 2; side++) {
            for (int i = 0; i < 2; i++) {
                double yaw = l.front().yaw() + i * 180;
                Vec at = l.at(side == 0 ? -5 : 5, 4.1 - i * .5, 2.3 + i * 2.6);
                fish(scene, kinds[side][i], "", at, .75, yaw, new Scene.Motion(0, 0, .12), SHORE);
            }
        }
    }

    /** One fish: its body and its tail. */
    private static void fish(
            Scene scene,
            String kind,
            String colour,
            Vec at,
            double scale,
            double yaw,
            Scene.Motion motion,
            float range) {
        for (String part : new String[] {"_cialo", "_ogon"}) {
            scene.model("lowisko/" + kind + part + colour, at, scale, yaw, motion, range);
        }
    }
}
