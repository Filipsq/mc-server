package pl.mchosting.server.lowisko;

import java.util.List;

/** The small places between the islands: wrecks, rocks and everything else that makes a voyage worth looking around. */
final class OpenSea implements Isle {

    private static final int SEA = Harbour.SEA;

    @Override
    public int height(int x, int z) {
        return NONE;
    }

    @Override
    public void build(Plan plan) {
        wreck(plan, -55, -22);
        arch(plan, -52, 27);
    }

    @Override
    public List<Sight> sights() {
        return List.of(
                new Sight("wrak_kutra", "Rozbity kuter", Mark.WRAK, -55, -22, 24, 40),
                new Sight("luk", "Skalny Łuk", Mark.SKALA, -52, 27, 24, 40));
    }

    /** A broken hull on a shoal north-west of the pier, its bow in the air. */
    private static void wreck(Plan plan, int x, int z) {
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -8; dz <= 8; dz++) {
                int top = SEA - 3 - (int) (Math.hypot(dx, dz * 0.7) * 0.9);
                for (int y = Sea.floor(x + dx, z + dz) + 1; y <= top; y++) {
                    plan.set(x + dx, y, z + dz, Plan.rock(x + dx, z + dz, y));
                }
            }
        }
        for (int along = -7; along <= 7; along++) {
            int half = (int) Math.round(2.4 * Math.sqrt(1 - Math.pow(along / 8.0, 2)));
            int lift = (int) Math.round(-along * 0.45);
            for (int across = -half; across <= half; across++) {
                boolean edge = Math.abs(across) == half || Math.abs(along) == 7;
                plan.set(x + across, SEA - 2 + lift, z + along, "dark_oak_planks");
                if (edge) {
                    boolean rib = along % 3 == 0;
                    plan.set(
                            x + across,
                            SEA - 1 + lift,
                            z + along,
                            rib ? "stripped_dark_oak_log[axis=y]" : "dark_oak_planks");
                    plan.set(
                            x + across, SEA + lift, z + along, rib ? "stripped_dark_oak_log[axis=y]" : "spruce_planks");
                    if (rib || Harbour.chance(across, along, 74) < 0.5) {
                        plan.set(
                                x + across,
                                SEA + 1 + lift,
                                z + along,
                                rib ? "stripped_dark_oak_log[axis=y]" : "dark_oak_planks");
                    }
                }
            }
        }
        for (int h = 0; h <= 9; h++) {
            plan.set(x + h / 3, SEA - 1 + h, z + 1, "stripped_spruce_log[axis=y]");
            plan.set(x + (h + 1) / 3, SEA - 1 + h, z + 1, "stripped_spruce_log[axis=y]");
        }
        plan.box(x + 2, SEA + 6, z - 1, x + 2, SEA + 6, z + 3, "spruce_fence");
    }

    /** A wall of rock with a hole worn through it, south-west of the pier. */
    private static void arch(Plan plan, int x, int z) {
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -10; dz <= 10; dz++) {
                double shape = 1 - Math.pow(dz / 10.5, 2);
                if (shape <= 0) {
                    continue;
                }
                int top = SEA
                        + (int) (12 * Math.sqrt(shape) * (1 - dx * dx / 13.0 * 0.6)
                                + Harbour.chance(x + dx, z + dz, 75) * 1.5)
                        - 1;
                for (int y = Sea.floor(x + dx, z + dz) + 1; y <= top; y++) {
                    boolean hole = y < SEA + 7 - dz * dz * 0.35;
                    if (!hole) {
                        plan.set(
                                x + dx,
                                y,
                                z + dz,
                                y == top && top > SEA + 7 ? "grass_block[snowy=false]" : Plan.rock(x + dx, z + dz, y));
                    }
                }
                if (top > SEA + 8 && Harbour.chance(x + dx, z + dz, 76) < 0.3) {
                    plan.set(x + dx, top + 1, z + dz, "short_grass");
                }
            }
        }
        Shore.spruce(plan, x, SEA + 9, z + 6, 5);
    }
}
