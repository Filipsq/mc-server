package pl.mchosting.server.hub;

/** A free place for the next game: a broken arch with a golden question mark. */
final class RuinGate {

    private static final int SPRING = 4;
    private static final int[][] QUESTION_MARK = {{-1, 6}, {0, 7}, {1, 7}, {2, 6}, {2, 5}, {1, 4}, {0, 3}, {0, 1}};

    private RuinGate() {}

    static void build(Frame l, Scene scene) {
        for (int d = 0; d <= 3; d++) {
            for (int u = -5; u <= 5; u++) {
                double top = 9 - Math.max(0, u - 1) * 1.1 - Noise.at(u, d, 3);
                for (int h = 1; h <= 9; h++) {
                    if (GateParts.arch(u, h, GateParts.HALF, SPRING)) {
                        if (d >= 2) {
                            l.set(u, h, d, d == 2 ? "light_blue_stained_glass" : "white_concrete");
                        }
                    } else if (h <= top) {
                        l.set(u, h, d, GateParts.ring(u, h, SPRING) ? "mossy_stone_bricks" : Paint.COBBLE);
                    }
                }
            }
        }
        for (int[] dot : QUESTION_MARK) {
            l.set(dot[0], dot[1], 1, "gold_block");
        }
        int[][] rubble = {{6, 0}, {7, 1}, {5, -1}, {-6, 1}};
        for (int[] r : rubble) {
            l.set(r[0], 1, r[1], Paint.COBBLE);
        }
        l.set(7, 1, 0, Paint.slab("stone_brick"));
        scene.label(
                l.at(0, 10.2, 0),
                "<gradient:#bfe9ff:#ffffff><b>WKRÓTCE</b></gradient>",
                3.6,
                l.front().yaw(),
                true);
        scene.label(
                l.at(0, 9.2, 0), "<white>Tu powstanie nowa gra", 1.6, l.front().yaw(), true);
    }
}
