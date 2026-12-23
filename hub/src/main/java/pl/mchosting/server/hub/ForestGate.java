package pl.mchosting.server.hub;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * The way to the Przeklęty Las: a mound of roots with a great owl of wood on it. While the game is
 * closed the entrance is a building site: seen from the plaza the left half of the owl is done and
 * the right half is only a frame, a crane holds the missing eye and the tunnel ends in the dark. Its
 * signs and lights are {@link SiteSigns}.
 */
final class ForestGate {

    /** A place of the entrance, in the axes of its {@link Frame}. */
    record Cell(int u, int h, int d) {}

    /** The end of the crane's chain: the missing eye hangs under it. */
    static final Cell HOOK = new Cell(3, 22, -3);

    /** Height of the lowest row of the board with the name. */
    static final int BOARD = 8;

    private static final int SPRING = 4;
    /** Height of the block the owl stands on. */
    private static final int PERCH = 10;

    private static final String EYE = "ochre_froglight[axis=y]";
    private static final String BEAM = Paint.log("stripped_oak_log", "y");

    private ForestGate() {}

    static void build(Frame l, Scene scene, boolean closed) {
        mound(l);
        owl(l, closed);
        GateParts.board(l, BOARD, -3, 6, "warped_planks");
        if (closed) {
            GateParts.whirl(l, 8, SPRING, "black_concrete");
            crane(l);
            scaffolding(l);
            barriers(l);
        } else {
            GateParts.whirl(l, 8, SPRING, "green_concrete", "cyan_concrete", "verdant_froglight[axis=y]");
            scene.title(
                    l,
                    GateParts.onBoard(BOARD, 4.4),
                    -3.62,
                    Scene.gradient("PRZEKLĘTY LAS", "#8dff5a", "#35f0d0"),
                    4.4);
            scene.players(l, 6.3, -3.4, "las");
        }
        scene.host(
                l,
                -6,
                -6,
                -14,
                "dark_oak",
                closed ? "las/budowniczy" : "las/drwal",
                Set.of(),
                3.5,
                Scene.Errand.JOIN_GAME,
                "las",
                closed ? "Budowniczy" : "Drwal",
                closed ? "Jeszcze buduję, zajrzyj później" : "Pilnuj ogniska przez 99 nocy",
                "#9effb8");
    }

    private static void mound(Frame l) {
        for (int d = -5; d <= 9; d++) {
            for (int u = -8; u <= 8; u++) {
                if (Math.hypot(u, d) < 9 + Noise.at(u, d, 6)) {
                    boolean dark = Noise.at(u, d, 7) < .5;
                    boolean ash = Noise.at(u, d, 8) < .5;
                    l.set(u, 0, d, dark ? "podzol" : ash ? "soul_soil" : "pale_moss_block");
                }
            }
        }
        for (int d = 0; d <= 12; d++) {
            for (int u = -9; u <= 9; u++) {
                for (int h = 1; h <= 11; h++) {
                    double shape = Shapes.square(u / 8.6)
                            + Shapes.square(h / 10.9)
                            + Shapes.square((d - 5.5) / 6.6)
                            + (Noise.at(u + h * 9, d, 9) - .5) * .12;
                    if (shape <= 1) {
                        l.set(u, h, d, Paint.MURK);
                    }
                }
            }
        }
        // Two pairs of roots bend over the way in, more creep out to the sides.
        for (int side : new int[] {-1, 1}) {
            for (int k = 0; k < 2; k++) {
                Shapes.tube(
                        l.map(),
                        l.at(side * (5.4 + k), 0, -.6 + k * 1.6),
                        l.at(side * (5.6 + k), 5, -.8 + k),
                        l.at(side * (4.6 + k), 9.4, -.4 + k),
                        l.at(side * -1.5, 9.4 + k, -.2 + k * 1.6),
                        1.25,
                        .8,
                        Paint.DEAD_BARK);
            }
            for (int k = 0; k < 3; k++) {
                Shapes.tube(
                        l.map(),
                        l.at(side * 5, 2.4 - k * .6, -.4),
                        l.at(side * (6 + k), 2, -1.4 - k),
                        l.at(side * (6.5 + k), 1, -2 - k),
                        l.at(side * (6.6 + k * 1.6), -.6, -3.4 + k * 1.4),
                        .9,
                        .5,
                        Paint.DEAD_BARK);
            }
        }
        GateParts.dig(l, -1, 9, SPRING);
        int[][] lights = {{-5, 7, -1}, {5, 4, -1}, {-7, 3, 0}, {6, 7, 0}};
        for (int[] light : lights) {
            l.set(light[0], light[1], light[2], "verdant_froglight[axis=y]");
        }
        int[][] trees = {{-9, 5, 15}, {9, 6, 16}, {-3, 12, 17}};
        for (int[] tree : trees) {
            Shapes.deadTree(l.map(), l.at(tree[0], 0, tree[1]), tree[2], 3, tree[0] * 5 + tree[1]);
        }
    }

    /** Whether the body of the owl fills a place; h counts from {@link #PERCH}. */
    private static double body(int u, int h, int d) {
        return Shapes.square(u / (h > 6 ? 4.9 : 4.4)) + Shapes.square((h - 5.4) / 6.2) + Shapes.square((d - 2.2) / 3.2);
    }

    /** The beams that show where the missing half of the owl will be. */
    private static boolean frame(int u, int h, int d) {
        double shape = body(u, h, d);
        return shape <= 1 && (u % 4 == 0 && shape > .55 || h % 4 == 0 && shape > .6);
    }

    private static void owl(Frame l, boolean closed) {
        for (int u = -5; u <= 5; u++) {
            for (int h = 0; h <= 11; h++) {
                for (int d = -1; d <= 5; d++) {
                    if (body(u, h, d) > 1) {
                        continue;
                    }
                    if (closed && u > 0) {
                        if (frame(u, h, d)) {
                            l.set(u, PERCH + h, d, BEAM);
                        }
                        continue;
                    }
                    boolean chest = d <= 0 && h > 1 && h < 6 && Math.abs(u) < 3;
                    String feather = (h + u) % 2 == 0 ? "stripped_dark_oak_wood" : "brown_wool";
                    l.set(u, PERCH + h, d, chest ? feather : "dark_oak_wood");
                }
            }
        }
        for (int side : closed ? new int[] {-1} : new int[] {-1, 1}) {
            for (int h = 0; h < 4; h++) {
                l.box(side * 4, 20 + h, 1, side * (h < 2 ? 3 : 4), 20 + h, 2, "dark_oak_wood");
            }
            Shapes.ellipsoid(l, new Vec(side * 2, 17, -1), 2.1, 2.1, .8, EYE);
            l.box(side * 2, 16, -2, side * 2, 17, -2, "black_concrete");
        }
        if (closed) {
            l.box(4, 20, 1, 4, 22, 1, BEAM);
        }
        l.box(0, 14, -2, 0, 15, -2, "orange_concrete");
    }

    private static void crane(Frame l) {
        String wood = "stripped_spruce_log";
        int mast = 10;
        for (int h = 1; h <= 24; h++) {
            l.set(mast, h, -1, Paint.log(wood, "y"));
            if (h % 4 == 0) {
                l.set(mast, h, 0, "spruce_planks");
            }
        }
        l.box(0, 25, -1, 13, 25, -1, Paint.log(wood, l.axisU()));
        l.box(12, 23, -1, 13, 24, -1, "cobblestone");
        l.set(8, 24, -1, "spruce_fence");
        l.set(9, 24, -1, "spruce_fence");
        l.box(HOOK.u(), 25, -2, HOOK.u(), 25, HOOK.d(), Paint.log(wood, l.axisD()));
        l.box(HOOK.u(), HOOK.h(), HOOK.d(), HOOK.u(), 24, HOOK.d(), Paint.CHAIN);
    }

    private static void scaffolding(Frame l) {
        for (int u : new int[] {7, 9}) {
            l.box(u, 1, -3, u, 14, -3, "scaffolding[distance=0,bottom=false]");
        }
        for (int h : new int[] {5, 11, 15}) {
            l.box(6, h, -3, 10, h, -3, "spruce_planks");
        }
        l.set(7, 12, -3, Paint.barrel("up"));
        l.set(8, 16, -3, Paint.LANTERN);
    }

    /** Striped barriers beside the way in, building material around them. */
    private static void barriers(Frame l) {
        for (int side : new int[] {-1, 1}) {
            for (int u = 3; u <= 6; u++) {
                l.set(side * u, 1, -4, u == 4 || u == 6 ? "dark_oak_fence" : BlockMap.AIR);
                l.set(side * u, 2, -4, u % 2 == 0 ? "yellow_concrete" : "black_concrete");
            }
            l.set(side * 3, 3, -4, Paint.LANTERN);
        }
        l.box(-10, 1, -3, -9, 1, -3, "dark_oak_planks");
        l.set(-10, 1, -2, "dark_oak_planks");
        l.set(-10, 2, -3, "oak_planks");
        l.set(8, 1, -5, Paint.barrel("up"));
        l.set(7, 1, -5, "anvil[facing=" + l.right().id() + "]");
    }

    /** Free places inside the missing half of the owl, where loose pixels of the plan flicker. */
    static List<Cell> pixels() {
        List<Cell> cells = new ArrayList<>();
        for (int u = 1; u <= 4; u++) {
            for (int h = 2; h <= 11; h++) {
                for (int d = 0; d <= 5; d++) {
                    if (body(u, h, d) <= 1 && !frame(u, h, d)) {
                        cells.add(new Cell(u, PERCH + h, d));
                    }
                }
            }
        }
        return cells;
    }
}
