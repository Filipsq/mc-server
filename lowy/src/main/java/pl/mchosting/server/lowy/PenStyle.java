package pl.mchosting.server.lowy;

import org.bukkit.Material;

/**
 * The levels of a pen: their blocks, their name and how they greet the owner. The building of each
 * level is in {@link PenLandmark}.
 */
enum PenStyle {
    LAKA(
            "Łąka",
            "#8ed45a",
            6,
            "entity.sheep.ambient",
            Material.SPRUCE_LOG,
            Material.GRASS_BLOCK,
            Material.OAK_FENCE,
            Material.STRIPPED_SPRUCE_LOG),
    LAS(
            "Leśna polana",
            "#6fd05a",
            9,
            "entity.parrot.ambient",
            Material.DARK_OAK_LOG,
            Material.MOSS_BLOCK,
            Material.DARK_OAK_FENCE,
            Material.OAK_WOOD),
    SAD(
            "Wiśniowy sad",
            "#ff9ec4",
            10,
            "block.bell.resonate",
            Material.STRIPPED_CHERRY_LOG,
            Material.CHERRY_PLANKS,
            Material.CHERRY_FENCE,
            Material.PINK_TERRACOTTA),
    BURSZTYN(
            "Bursztynowy fort",
            "#ffb03a",
            10,
            "item.goat_horn.sound.0",
            Material.MUD_BRICKS,
            Material.CUT_SANDSTONE,
            Material.ACACIA_FENCE,
            Material.SHROOMLIGHT),
    MORZE(
            "Rafa",
            "#4fd6c4",
            12,
            "entity.dolphin.play",
            Material.PRISMARINE_BRICKS,
            Material.DARK_PRISMARINE,
            Material.WARPED_FENCE,
            Material.SEA_LANTERN),
    LOD(
            "Lodowa twierdza",
            "#8fd8ff",
            10,
            "block.amethyst_cluster.break",
            Material.QUARTZ_PILLAR,
            Material.LIGHT_BLUE_CONCRETE,
            Material.WARPED_FENCE,
            Material.PACKED_ICE),
    OGIEN(
            "Kuźnia",
            "#ff7a3a",
            12,
            "block.anvil.land",
            Material.POLISHED_BLACKSTONE_BRICKS,
            Material.RED_NETHER_BRICKS,
            Material.CRIMSON_FENCE,
            Material.SHROOMLIGHT),
    KRYSZTAL(
            "Kryształowy pałac",
            "#c98bff",
            12,
            "block.amethyst_block.resonate",
            Material.PURPUR_PILLAR,
            Material.CALCITE,
            Material.CRIMSON_FENCE,
            Material.AMETHYST_BLOCK),
    KOSMOS(
            "Gwiezdna cytadela",
            "#ffe07a",
            12,
            "block.respawn_anchor.charge",
            Material.POLISHED_DEEPSLATE,
            Material.OBSIDIAN,
            Material.NETHER_BRICK_FENCE,
            Material.OCHRE_FROGLIGHT),
    AURORA(
            "Zorza",
            "#8dffc0",
            12,
            "ui.toast.challenge_complete",
            Material.QUARTZ_PILLAR,
            Material.SMOOTH_QUARTZ,
            Material.WARPED_FENCE,
            Material.PEARLESCENT_FROGLIGHT);

    private final String title;
    private final String color;
    /** Height of the owner's name over the gate, in blocks above the floor. */
    final int labelY;
    /** The sound the finished building greets its owner with. */
    final String voice;

    final Material pillar;
    final Material floor;
    final Material fence;
    final Material accent;

    PenStyle(
            String title,
            String color,
            int labelY,
            String voice,
            Material pillar,
            Material floor,
            Material fence,
            Material accent) {
        this.title = title;
        this.color = color;
        this.labelY = labelY;
        this.voice = voice;
        this.pillar = pillar;
        this.floor = floor;
        this.fence = fence;
        this.accent = accent;
    }

    /** The building a pen of this size gets when it is bought. */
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

    /** True if this building has the second floor. The ones without it have all the animals on the ground. */
    boolean upperFloor() {
        return compareTo(KRYSZTAL) >= 0;
    }

    String label() {
        return "Poz. " + (ordinal() + 1) + " · " + title;
    }

    /** The name in the colour of the building, for a line of text. */
    String fancyName() {
        return "<" + color + ">" + title + "</" + color + ">";
    }

    /** The name in the colour of the building, for the big title. */
    String heading() {
        return "<" + color + "><b>" + title;
    }

    int level() {
        return ordinal() + 1;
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
