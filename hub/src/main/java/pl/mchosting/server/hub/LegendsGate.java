package pl.mchosting.server.hub;

import java.util.Set;

/** The way to Legendy: a dark gate with crystals behind it, guarded by two knights of stone. */
final class LegendsGate {

    /** How far the knights stand to both sides of the middle of the gate. */
    static final int KNIGHTS = 10;

    private static final int SPRING = 5;
    static final int PORTAL = 1;

    private LegendsGate() {}

    static void build(Frame l, Scene scene) {
        road(l);
        wall(l);
        crystals(l);
        GateParts.dig(l, 0, PORTAL + GateParts.DEPTH, SPRING);
        GateParts.whirl(l, PORTAL + GateParts.DEPTH, SPRING, "purple_concrete", "magenta_concrete");
        knight(l.moved(-KNIGHTS, 0, 2));
        knight(l.moved(KNIGHTS, 0, 2));
        scene.model("legendy/plaza/swords", l.at(0, 24.6, 1.5), 9, l.front().yaw(), Scene.Motion.STILL);
        GateParts.board(l, 11, -2, 5, "polished_blackstone_bricks");
        scene.title(l, GateParts.onBoard(11, 6.0), -2.62, Scene.gradient("LEGENDY", "#ffe27a", "#ff9a2e"), 6.0);
        scene.players(l, 9.4, -2.4, "legendy");
        PortalLook.LEGENDY.hang(l, scene, PORTAL);
        for (int side : new int[] {-1, 1}) {
            l.box(side * 5, 1, -5, side * 5, 2, -5, "polished_blackstone_brick_wall");
            l.set(side * 5, 3, -5, "soul_lantern[hanging=false]");
            l.set(side * 6, 1, -2, "amethyst_cluster[facing=up]");
            l.set(side * 5, 1, -1, "large_amethyst_bud[facing=up]");
        }
        scene.host(
                l,
                6,
                -5,
                18,
                "polished_blackstone_brick",
                "legendy/straznik_prob",
                Set.of(),
                Scene.Errand.JOIN_GAME,
                "legendy",
                "Strażnik Legend",
                "Przywołaj swoich bohaterów",
                "#ffcf5a");
    }

    /** The floor of the tunnel; its lines run out of the gate and break up on the way to the meadow. */
    private static void road(Frame l) {
        for (int d = -10; d <= 9; d++) {
            for (int u = -GateParts.HALF; u <= GateParts.HALF; u++) {
                if (d < 0 && Noise.at(l.x(u, d), l.z(u, d), 21) * 10 > d + 11) {
                    continue;
                }
                String stone = switch (Math.abs(u)) {
                    case 0 -> "crying_obsidian";
                    case 1 -> d < -5 ? "crying_obsidian" : "purple_concrete";
                    case 3 -> "gilded_blackstone";
                    default -> Paint.BLACK;
                };
                l.set(u, 0, d, stone);
            }
        }
    }

    private static void wall(Frame l) {
        for (int d = 0; d <= 10; d++) {
            for (int u = -6; u <= 6; u++) {
                int top = Math.abs(u) > 4 ? 11 : 13;
                for (int h = 1; h <= top; h++) {
                    String block = Paint.BLACK;
                    if (GateParts.ring(u, h, SPRING)) {
                        if (d == 0) {
                            block = Math.floorMod(u + h, 3) == 0 ? "gilded_blackstone" : "gold_block";
                        } else if (d % 3 == 0) {
                            block = "amethyst_block";
                        } else if (d % 3 == 1 && d > 1) {
                            block = "purple_concrete";
                        }
                    }
                    l.set(u, h, d, block);
                }
            }
        }
        // A pointed gable with a rose of light.
        for (int u = -6; u <= 6; u++) {
            int peak = 20 - Math.abs(u);
            for (int h = 14; h <= peak; h++) {
                l.box(u, h, 0, u, h, 1, h == peak ? "gold_block" : Paint.BLACK);
            }
        }
        for (int u = -2; u <= 2; u++) {
            for (int h = -2; h <= 2; h++) {
                int far = Math.abs(u) + Math.abs(h);
                if (far <= 2) {
                    l.set(u, 16 + h, 0, far == 2 ? "amethyst_block" : "magenta_stained_glass");
                    l.set(u, 16 + h, 1, "pearlescent_froglight[axis=y]");
                }
            }
        }
    }

    /** Crystals that break out of the ground behind the gate. */
    private static void crystals(Frame l) {
        double[][] crystals = {
            {-7, 8, -11, 19, 9, 1.7},
            {7, 8, 11, 18, 9, 1.7},
            {-4, 9, -5, 25, 11, 2.1},
            {4, 9, 6, 23, 11, 1.9},
            {0, 10, 1, 29, 12, 2.4},
            {-9, 5, -13, 12, 6, 1.2},
            {9, 5, 13, 11, 6, 1.2}
        };
        for (double[] c : crystals) {
            Vec from = l.at(c[0], 0, c[1]);
            Vec tip = l.at(c[2], c[3], c[4]);
            straight(l, from, tip, c[5], .4, "amethyst_block");
            straight(l, from.towards(tip, .55, 0), tip.plus(0, .5, 0), c[5] * .5, .3, "budding_amethyst");
        }
    }

    private static void straight(Frame l, Vec from, Vec to, double thick, double thin, String block) {
        Shapes.tube(l.map(), from, from.towards(to, .33, 0), from.towards(to, .7, 0), to, thick, thin, block);
    }

    /** A knight of stone, 21 blocks high, both hands on a sword of ice. */
    private static void knight(Frame l) {
        String armour = Paint.KNIGHT;
        String gold = "gold_block";
        String cape = "purple_wool";
        String black = "black_concrete";
        l.box(-3, 1, -4, 3, 1, 3, Paint.STONE);
        l.box(-3, 2, -4, 3, 2, 3, Paint.slab("stone_brick"));
        l.box(-2, 2, -2, 2, 2, 2, "polished_andesite");
        for (int side : new int[] {-1, 1}) {
            Side inwards = side < 0 ? l.right() : l.left();
            l.box(side * 2, 3, -1, side, 7, 1, armour);
            l.box(side * 2, 3, -2, side, 3, -2, armour);
            l.set(side * 2, 6, -2, gold);
            l.set(side * 3, 5, 0, Paint.stairs("polished_andesite", inwards, true));
        }
        l.box(-2, 8, -1, 2, 9, 1, Paint.DARK);
        l.box(-1, 5, -2, 1, 9, -2, cape);
        l.set(0, 4, -2, cape);
        l.box(-2, 9, -2, 2, 9, -2, gold);
        // Chest with a crystal.
        l.box(-3, 10, -1, 3, 14, 1, armour);
        l.box(-2, 10, -2, 2, 13, -2, armour);
        l.box(-1, 12, -2, 1, 12, -2, gold);
        l.box(0, 11, -2, 0, 13, -2, gold);
        l.set(0, 12, -2, "amethyst_block");
        for (int side : new int[] {-1, 1}) {
            Side inwards = side < 0 ? l.right() : l.left();
            l.box(side * 4, 13, -2, side * 5, 14, 1, armour);
            l.box(side * 4, 15, -1, side * 5, 15, 0, armour);
            l.box(side * 4, 12, -2, side * 5, 12, 1, gold);
            l.set(side * 6, 13, 0, Paint.stairs("polished_andesite", inwards, false));
            l.box(side * 4, 9, -1, side * 5, 11, 0, armour);
            l.box(side * 3, 8, -3, side * 4, 9, -1, Paint.DARK);
            l.box(side, 8, -4, side * 2, 9, -4, Paint.DARK);
        }
        // Helmet: a dark T for the face, glowing eyes, a crest.
        l.box(-2, 15, -2, 2, 19, 2, armour);
        l.box(-1, 20, -1, 1, 20, 1, armour);
        l.box(-1, 17, -2, 1, 17, -2, black);
        l.box(0, 15, -2, 0, 16, -2, black);
        l.set(-1, 17, -2, "sea_lantern");
        l.set(1, 17, -2, "sea_lantern");
        l.box(-2, 18, -2, 2, 18, -2, gold);
        l.set(0, 19, -2, gold);
        for (int d = -2; d <= 3; d++) {
            int drop = Math.max(0, d - 1);
            l.box(0, 20 - drop * 2, d, 0, 21 - drop, d, cape);
        }
        l.box(0, 22, 0, 0, 22, 1, cape);
        // Cape and sword.
        l.box(-3, 4, 2, 3, 14, 2, cape);
        l.box(-2, 3, 3, 2, 8, 3, cape);
        for (int h = 2; h <= 7; h++) {
            l.set(0, h, -4, h % 2 == 0 ? "packed_ice" : "blue_ice");
        }
        l.box(-2, 7, -4, 2, 7, -4, gold);
        l.set(0, 10, -4, gold);
    }
}
