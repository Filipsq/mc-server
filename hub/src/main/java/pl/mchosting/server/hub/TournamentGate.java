package pl.mchosting.server.hub;

import java.util.Set;

/** The way to Smecz!: a stone gatehouse with a striped canopy, a golden cup and a turning ball over it. */
final class TournamentGate {

    private static final int SPRING = 3;
    /** The portal hangs behind the net. */
    static final int PORTAL = 2;

    private TournamentGate() {}

    static void build(Frame l, Scene scene) {
        court(l);
        gatehouse(l);
        canopy(l, scene);
        GateParts.board(l, 8, -3, 4, "blue_wool");
        scene.title(l, GateParts.onBoard(8, 6.0), -3.62, Scene.gradient("SMECZ!", "#ffffff", "#ff9a2e"), 6.0);
        scene.players(l, 6.3, -3.4, "smecz");
        PortalLook.SMECZ.hang(l, scene, PORTAL);
        scene.host(
                l,
                7,
                -6,
                18,
                "birch",
                "smecz/sprzedawca",
                Set.of("lada"),
                Scene.Errand.JOIN_GAME,
                "smecz",
                "Trenerka",
                "Gramy 1 na 1 do 3 na 3",
                "#8fd0ff");
    }

    /** The white lines of a court in front of the gate, and the sand inside. */
    private static void court(Frame l) {
        for (int d = -7; d <= 9; d++) {
            for (int u = -9; u <= 9; u++) {
                boolean line = d < 0 && (Math.abs(u) == 6 && d >= -7 || d == -5 && Math.abs(u) <= 8);
                boolean worn = Noise.at(l.x(u, d), l.z(u, d), 22) * 4 < Math.max(-5 - d, Math.abs(u) - 6);
                if (line && !worn) {
                    l.set(u, 0, d, "white_concrete");
                } else if (d >= 0 && Math.abs(u) <= GateParts.HALF) {
                    l.set(u, 0, d, Noise.at(l.x(u, d), l.z(u, d), 3) < .3 ? "sandstone" : "smooth_sandstone");
                }
            }
        }
    }

    private static void gatehouse(Frame l) {
        for (int d = 0; d <= 9; d++) {
            for (int u = -6; u <= 6; u++) {
                for (int h = 1; h <= 9; h++) {
                    boolean trim = d == 0 && GateParts.ring(u, h, SPRING) || h == 1 || h == 9;
                    boolean carved = Math.abs(u) == 6 && h % 3 == 0;
                    l.set(u, h, d, trim ? "polished_andesite" : carved ? "chiseled_stone_bricks" : Paint.STONE);
                }
            }
        }
        GateParts.dig(l, 0, PORTAL + GateParts.DEPTH, SPRING);
        for (int d = 1; d <= 7; d += 3) {
            l.set(-4, 4, d, "sea_lantern");
            l.set(4, 4, d, "sea_lantern");
        }
        GateParts.whirl(l, PORTAL + GateParts.DEPTH, SPRING, "orange_concrete", "yellow_concrete");
        // The net hangs at the top of the opening like a portcullis.
        for (int u = -3; u <= 3; u++) {
            for (int h = 5; h <= 7; h++) {
                if (GateParts.arch(u, h, GateParts.HALF, SPRING)) {
                    l.set(u, h, 1, h == 5 ? "white_wool" : "white_stained_glass_pane");
                }
            }
        }
        for (int side : new int[] {-1, 1}) {
            l.set(side * 5, 6, -1, Paint.banner(side < 0 ? "yellow" : "blue", l.front()));
            l.set(side * 5, 1, -1, "stone_brick_wall");
            l.set(side * 5, 2, -1, Paint.LANTERN);
        }
    }

    private static void canopy(Frame l, Scene scene) {
        for (int d = -2; d <= 10; d++) {
            for (int u = -7; u <= 7; u++) {
                String stripe = Math.floorMod(u + 1, 4) < 2 ? "blue_wool" : "white_wool";
                l.set(u, 10, d, stripe);
                if (d == -2) {
                    l.set(u, 9, d, stripe);
                }
                boolean edge = d == 0 || d == 10 || Math.abs(u) == 6 && d > 0;
                if (edge && Math.floorMod(u + d, 2) == 0) {
                    l.set(u, 11, d, Paint.STONE);
                }
            }
        }
        for (int side : new int[] {-7, 7}) {
            l.box(side, 1, -2, side, 9, -2, Paint.log("stripped_birch_log", "y"));
            l.set(side, 1, -2, "gold_block");
            l.set(side, 9, -2, "gold_block");
        }
        l.box(-2, 11, 1, 2, 11, 5, Paint.STONE);
        l.box(-1, 12, 2, 1, 12, 4, "polished_andesite");
        scene.model("legendy/plaza/trophy", l.at(0, 16.6, 3), 9, l.front().yaw() + 180, Scene.Motion.STILL);
        scene.model("hub/pilka", l.at(0, 23.9, 3), 6.2, l.front().yaw() + 28, Scene.Motion.turning(160));
        for (int side : new int[] {-1, 1}) {
            Shapes.flag(
                    l.map(),
                    l.x(side * 6, 1),
                    l.h0() + 11,
                    l.z(side * 6, 1),
                    6,
                    side < 0 ? "yellow" : "blue",
                    side < 0 ? l.left() : l.right());
            // A bench for the crowd.
            for (int u = 6; u <= 9; u++) {
                l.set(side * u, 1, -3, Paint.stairs("birch", l.back(), false));
            }
        }
        // One tent; on the other side the root of the great tree comes down.
        tent(l.moved(10, 0, 2), "light_blue");
    }

    private static void tent(Frame l, String colour) {
        for (int u = -4; u <= 4; u++) {
            for (int d = -4; d <= 4; d++) {
                double r = Math.hypot(u, d);
                int wedge = (int) Math.floor(Math.atan2(d, u) / Math.PI * 6);
                String cloth = Math.floorMod(wedge, 2) == 0 ? colour + "_wool" : "white_wool";
                if (r <= 3.4) {
                    l.set(u, 0, d, "spruce_planks");
                    for (int h = 1; h <= 4; h++) {
                        boolean door = d < 0 && Math.abs(u) <= 1 && h < 4;
                        l.set(u, h, d, r > 2.4 && !door ? cloth : BlockMap.AIR);
                    }
                }
                for (int k = 0; k <= 6; k++) {
                    double edge = 4.5 * Math.pow(1 - k / 6.8, 1.25);
                    if (r <= edge) {
                        l.set(u, 5 + k, d, k == 0 && r > edge - 1 ? colour + "_wool" : cloth);
                    }
                }
            }
        }
        l.set(0, 12, 0, "spruce_fence");
        l.set(0, 13, 0, "gold_block");
        l.set(0, 1, 0, Paint.barrel("up"));
        l.set(0, 2, 0, Paint.LANTERN);
    }
}
