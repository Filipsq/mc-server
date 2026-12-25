package pl.mchosting.server.lowisko;

/** The lighthouse on its rock north of the port: a white tower with two red bands and a warm lamp. */
final class Lighthouse {

    private static final String GLOW = "ochre_froglight[axis=y]";

    private Lighthouse() {}

    static void build(Plan plan) {
        int x = Shore.ROCK_X;
        int z = Shore.ROCK_Z;
        int base = Harbour.DECK + 4;
        for (int h = 1; h <= 22; h++) {
            double radius = h <= 3 ? 4.4 : 4.3 - (h - 4) * 0.075;
            boolean band = h >= 9 && h <= 12 || h >= 17 && h <= 20;
            ring(plan, x, base + h, z, radius, h, band);
        }
        int gallery = base + 23;
        plan.round(x, gallery - 1, z, 0, 3.7, "stone_bricks");
        plan.round(x, gallery, z, 0, 4.7, "polished_andesite");
        plan.round(x, gallery + 1, z, 3.9, 4.7, "iron_bars");
        for (int h = 1; h <= 4; h++) {
            plan.round(x, gallery + h, z, 1.6, 2.7, "glass");
            if (h < 4) {
                plan.round(x, gallery + h, z, 0, 1, GLOW);
            }
        }
        for (int h = 0; h <= 3; h++) {
            plan.round(x, gallery + 5 + h, z, 0, 3.6 - h, "deepslate_tiles");
        }
        plan.set(x, gallery + 9, z, "lightning_rod[facing=up,powered=false,waterlogged=false]");
        plan.set(x, base + 1, z + 4, "iron_door[facing=north,half=lower,hinge=left,open=false,powered=false]");
        plan.set(x, base + 2, z + 4, "iron_door[facing=north,half=upper,hinge=left,open=false,powered=false]");
        plan.set(x - 2, base + 1, z + 5, Plan.lantern(false));
        plan.set(x + 2, base + 1, z + 5, Plan.lantern(false));
        window(plan, x, base + 6, z, -1, 0, 4);
        window(plan, x, base + 11, z, 0, 1, 3);
        window(plan, x, base + 15, z, -1, 0, 3);
        window(plan, x, base + 19, z, 0, 1, 3);
    }

    private static void ring(Plan plan, int x, int y, int z, double radius, int h, boolean band) {
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                double away = Math.hypot(dx, dz);
                if (away > radius || away < radius - 1.1) {
                    continue;
                }
                double worn = Harbour.chance(x + dx + y, z + dz, 81);
                String stone =
                        worn < 0.25 ? "mossy_stone_bricks" : worn < 0.4 ? "cracked_stone_bricks" : "stone_bricks";
                plan.set(x + dx, y, z + dz, h <= 3 ? stone : band ? "red_concrete" : "white_concrete");
            }
        }
    }

    /** A lit window in the wall; {@code out} blocks from the middle. */
    private static void window(Plan plan, int x, int y, int z, int wayX, int wayZ, int out) {
        plan.set(x + wayX * out, y, z + wayZ * out, "glass_pane");
        plan.set(x + wayX * (out - 1), y, z + wayZ * (out - 1), GLOW);
    }
}
