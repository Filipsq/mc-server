package pl.mchosting.server.lowy;

import org.bukkit.Material;

/** Permanent structures use solid blocks so the pen still contains the animals. */
enum PenStyle {
    LAKA("Łąka", Material.SPRUCE_LOG, Material.GRASS_BLOCK, Material.OAK_FENCE, Material.STRIPPED_SPRUCE_LOG),
    LAS("Leśna polana", Material.DARK_OAK_LOG, Material.MOSS_BLOCK, Material.DARK_OAK_FENCE, Material.OAK_WOOD),
    SAD(
            "Wiśniowy sad",
            Material.STRIPPED_CHERRY_LOG,
            Material.CHERRY_PLANKS,
            Material.CHERRY_FENCE,
            Material.PINK_TERRACOTTA),
    BURSZTYN(
            "Bursztynowy fort",
            Material.MUD_BRICKS,
            Material.CUT_SANDSTONE,
            Material.ACACIA_FENCE,
            Material.SHROOMLIGHT),
    MORZE("Rafa", Material.PRISMARINE_BRICKS, Material.DARK_PRISMARINE, Material.WARPED_FENCE, Material.SEA_LANTERN),
    LOD(
            "Lodowa twierdza",
            Material.QUARTZ_PILLAR,
            Material.LIGHT_BLUE_CONCRETE,
            Material.WARPED_FENCE,
            Material.PACKED_ICE),
    OGIEN(
            "Kuźnia",
            Material.POLISHED_BLACKSTONE_BRICKS,
            Material.RED_NETHER_BRICKS,
            Material.CRIMSON_FENCE,
            Material.SHROOMLIGHT),
    KRYSZTAL(
            "Kryształowy pałac",
            Material.PURPUR_PILLAR,
            Material.CALCITE,
            Material.CRIMSON_FENCE,
            Material.AMETHYST_BLOCK),
    KOSMOS(
            "Gwiezdna cytadela",
            Material.POLISHED_DEEPSLATE,
            Material.OBSIDIAN,
            Material.NETHER_BRICK_FENCE,
            Material.OCHRE_FROGLIGHT),
    AURORA(
            "Zorza",
            Material.QUARTZ_PILLAR,
            Material.SMOOTH_QUARTZ,
            Material.WARPED_FENCE,
            Material.PEARLESCENT_FROGLIGHT);

    private final String title;
    final Material pillar;
    final Material floor;
    final Material fence;
    final Material accent;

    PenStyle(String title, Material pillar, Material floor, Material fence, Material accent) {
        this.title = title;
        this.pillar = pillar;
        this.floor = floor;
        this.fence = fence;
        this.accent = accent;
    }

    static PenStyle forSlots(int slots) {
        int stage = 0;
        for (PenUpgrade step : PenUpgrade.ALL) {
            if (slots < step.slots()) {
                break;
            }
            stage++;
        }
        return values()[stage];
    }

    String label() {
        return "Poz. " + (ordinal() + 1) + " · " + title;
    }

    Material tile(int dx, int dz) {
        if (this == LAKA) {
            return floor;
        }
        int x = Math.abs(dx - Plot.WIDTH / 2);
        int z = Math.abs(dz - Plot.PEN_DEPTH / 2);
        if (this == AURORA && (x == 6 || z == 6 || x + z == 4)) {
            return switch ((dx + dz) / 3 % 5) {
                case 0 -> Material.PINK_CONCRETE;
                case 1 -> Material.PURPLE_CONCRETE;
                case 2 -> Material.LIGHT_BLUE_CONCRETE;
                case 3 -> Material.CYAN_CONCRETE;
                default -> Material.LIME_CONCRETE;
            };
        }
        if (x + z == 4 || (x == 6 && z == 6)) {
            return this == LOD ? Material.WHITE_CONCRETE : accent;
        }
        return x == 6 || z == 6 ? pillar : floor;
    }
}
