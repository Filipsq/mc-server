package pl.mchosting.server.hub;

import java.util.Set;

/** The way to Łowcy Okazów: a tunnel through the stump of a giant tree, with a big fox lying on it. */
final class HuntersGate {

    private static final int SPRING = 4;
    /** Blocks from the front of the stump to the portal. */
    static final int PORTAL = 1;

    private HuntersGate() {}

    static void build(Frame l, Scene scene) {
        stump(l);
        hollow(l);
        crown(l);
        fox(l.moved(0, 11, 0));
        GateParts.board(l, 8, -3, 6, "stripped_spruce_wood");
        scene.title(l, GateParts.onBoard(8, 4.4), -3.62, Scene.gradient("ŁOWCY OKAZÓW", "#d9ff5a", "#ffb53a"), 4.4);
        scene.players(l, 6.3, -3.4, "lowy");
        PortalLook.LOWY.hang(l, scene, PORTAL);
        camp(l, scene);
    }

    private static void stump(Frame l) {
        for (int u = -13; u <= 13; u++) {
            for (int d = -8; d <= 16; d++) {
                double angle = Math.atan2(d - 6, u);
                double distance = Math.hypot(u, d - 6);
                double wave = Math.sin(angle * 7 + 1) * .55 + Math.sin(angle * 11) * .35;
                double root = Math.max(0, Math.cos(angle * 6 + .7));
                double rim = 10 + Math.sin(angle * 5) * 1.6 + Noise.at(u, d, 4) * 1.2;
                for (int h = -2; h <= Math.min(13, rim); h++) {
                    double foot = Math.max(0, 5 - h) / 5.0;
                    double radius = 6.9 + wave * .7 + foot * foot * (1.2 + root * 4.2) + Math.max(0, h - 10) * .25;
                    if (distance <= radius) {
                        l.set(u, h, d, Paint.BARK);
                    }
                }
            }
        }
    }

    private static void hollow(Frame l) {
        for (int d = -6; d <= PORTAL + GateParts.DEPTH + 1; d++) {
            for (int u = -4; u <= 4; u++) {
                for (int h = 0; h <= 8; h++) {
                    if (GateParts.arch(u, h, GateParts.HALF, SPRING)) {
                        if (h > 0) {
                            l.set(u, h, d, BlockMap.AIR);
                        } else if (d >= 0 || l.get(u, 0, d).equals(Paint.BARK)) {
                            l.set(u, 0, d, Math.abs(u) == GateParts.HALF ? "moss_block" : Paint.TRAIL);
                        }
                    } else if (h > 0
                            && GateParts.arch(u, h - 1, 4, 4)
                            && l.get(u, h, d).equals(Paint.BARK)) {
                        l.set(u, h, d, Math.floorMod(d, 4) == 0 ? "stripped_oak_wood" : "stripped_spruce_wood");
                    }
                }
            }
        }
        for (int d = 0; d <= 4; d += 4) {
            for (int side : new int[] {-1, 1}) {
                l.set(side * 4, 3, d, Paint.GLOW);
                l.set(side * 2, 6, d + 1, Paint.HANGING_LANTERN);
            }
        }
        GateParts.whirl(l, PORTAL + GateParts.DEPTH, SPRING, "green_concrete", "lime_concrete");
    }

    /** Boughs left and right of the fox and behind it, never in front. */
    private static void crown(Frame l) {
        double[][] boughs = {
            {-6, 10, 8, -13, 17, 9},
            {6, 10, 8, 10, 19, 12},
            {-3, 10, 11, -6, 20, 14},
            {4, 10, 11, 7, 21, 13},
            {0, 9, 12, 1, 17, 18}
        };
        for (double[] b : boughs) {
            Vec from = l.at(b[0], b[1], b[2]);
            Vec end = l.at(b[3], b[4], b[5]);
            Vec b1 = from.towards(end, .3, 1);
            Vec b2 = from.towards(end, .7, 2);
            Shapes.tube(l.map(), from, b1, b2, end, 1.5, .8, Paint.BARK);
            Shapes.ball(l.map(), end.plus(0, 1, 0), 4.6, 1.35, Paint.OAK_LEAVES);
        }
        double[][] leaves = {{-10, 19, 12, 3.6}, {8, 22, 13, 3.4}, {0, 22, 15, 4.4}, {-13, 15, 7, 2.6}};
        for (double[] b : leaves) {
            Shapes.ball(l.map(), l.at(b[0], b[1], b[2]), b[3], 1.35, Paint.OAK_LEAVES);
        }
    }

    private static void camp(Frame l, Scene scene) {
        l.set(-8, 1, -4, "hay_block[axis=y]");
        l.set(-8, 2, -4, "target");
        l.set(-9, 1, -3, "hay_block[axis=" + l.axisU() + "]");
        for (int side : new int[] {-5, 5}) {
            l.set(side, 1, -4, "mossy_cobblestone_wall");
            l.set(side, 2, -4, "spruce_fence");
            l.set(side, 3, -4, Paint.LANTERN);
        }
        Shapes.mushroom(l.map(), l.x(-11, 1), l.h0(), l.z(-11, 1), 4, 2, "red_mushroom_block");
        scene.model("legendy/plaza/bow", l.at(-7.4, 4.6, -3.4), 4.2, l.front().yaw(), Scene.Motion.STILL);
        l.set(-6, 1, -5, "brown_mushroom");
        l.set(-10, 1, -4, "fern");
        scene.host(
                l,
                7,
                -5,
                20,
                "spruce",
                "lowcy/rusznikarz",
                Set.of("lada"),
                Scene.Errand.JOIN_GAME,
                "lowy",
                "Łowczy",
                "Wchodź, zwierzyna czeka!",
                "#d9ff5a");
    }

    private static void fox(Frame l) {
        String black = "black_concrete";
        // Body, head, muzzle and nose.
        Shapes.ellipsoid(l, new Vec(0, 3, 6), 4.6, 3.6, 5, Paint.FOX);
        Shapes.ellipsoid(l, new Vec(0, 6.6, 1.4), 4.7, 3.9, 3.6, Paint.FOX);
        Shapes.ellipsoid(l, new Vec(0, 4.6, -1.6), 2.1, 1.7, 2.6, Paint.CREAM);
        Shapes.ellipsoid(l, new Vec(0, 5.4, -2), 1.5, 1.2, 2.2, Paint.FOX);
        l.box(0, 5, -5, 0, 5, -4, black);
        l.set(0, 6, -4, black);
        for (int side : new int[] {-1, 1}) {
            Shapes.ellipsoid(l, new Vec(side * 3.4, 4.6, .4), 1.7, 1.7, 2.2, Paint.CREAM);
            for (int h = 0; h <= 4; h++) {
                for (int u = 0; u <= 2 - h / 2; u++) {
                    for (int d = 1; d <= 2; d++) {
                        String fur = u == 1 && d == 1 ? "pink_terracotta" : Paint.FOX;
                        l.set(side * (2 + u + h / 3), 9 + h, d, h >= 3 ? black : fur);
                    }
                }
            }
            // Eye.
            l.box(side * 2, 7, -2, side * 2, 8, -1, black);
            l.set(side * 2, 8, -2, "white_concrete");
            l.set(side * 3, 8, -1, Paint.FOX);
            // Front paw.
            l.box(side * 3, 0, -3, side * 4, 1, 1, Paint.FOX);
            l.box(side * 3, 0, -4, side * 4, 1, -4, black);
        }
        // The tail hangs down beside the board.
        Shapes.tube(l.map(), l.at(4, 3, 8), l.at(9, 4, 8), l.at(9.5, 0, 2), l.at(7, -5, -1), 1.7, 2.1, Paint.FOX);
        Shapes.ellipsoid(l, new Vec(7, -6, -1.4), 1.7, 2.2, 1.7, Paint.CREAM);
        // These two would stick into the name over the hunter.
        l.box(7, -6, -3, 7, -5, -3, BlockMap.AIR);
    }
}
