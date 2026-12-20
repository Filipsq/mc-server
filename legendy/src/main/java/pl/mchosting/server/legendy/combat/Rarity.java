package pl.mchosting.server.legendy.combat;

/** Weapon rarity: its colour, how often it drops and how much stronger it is. */
public enum Rarity {
    COMMON("Zwykła", "white", 0xFFFFFF, 4200, 1.00),
    UNCOMMON("Niepospolita", "green", 0x55FF55, 3000, 1.06),
    RARE("Rzadka", "blue", 0x5599FF, 1700, 1.12),
    EPIC("Epicka", "light_purple", 0xC060FF, 760, 1.19),
    LEGENDARY("Legendarna", "gold", 0xFFAA00, 270, 1.27),
    MYTHIC("Mityczna", "red", 0xFF4040, 62, 1.36),
    SECRET("Sekretna", "#ff67c9", 0xFF67C9, 7, 1.46),
    DIVINE("Boska", "#fff3b0", 0xFFF3B0, 1, 1.58);

    public final String label;
    /** MiniMessage colour tag (without brackets). */
    public final String tag;

    public final int color;
    /** Weight of this rarity in a drop roll out of {@link #TOTAL}. */
    public final int weight;
    /** Damage multiplier. */
    public final double power;

    public static final int TOTAL = 10000;

    Rarity(String label, String tag, int color, int weight, double power) {
        this.label = label;
        this.tag = tag;
        this.color = color;
        this.weight = weight;
        this.power = power;
    }

    /** Legendary and better get the long reveal seen by players nearby. */
    public boolean grand() {
        return ordinal() >= LEGENDARY.ordinal();
    }

    /** Mythic and better are announced to the whole server. */
    public boolean announced() {
        return ordinal() >= MYTHIC.ordinal();
    }

    /** MiniMessage for the rarity name; the secret rarity shimmers through a gradient. */
    public String styled() {
        return this == SECRET
                ? "<gradient:#ff67c9:#6af0ff:#ffe24a>" + label + "</gradient>"
                : this == DIVINE ? "<gradient:#ffffff:#ffd24a>" + label + "</gradient>" : "<" + tag + ">" + label;
    }

    /**
     * Picks a rarity for a roll in [0, {@link #TOTAL}). {@code luck} moves weight from the three commonest
     * rarities to the rest: 0 is the base table, 1 doubles the chance of everything from epic up.
     */
    public static Rarity roll(int roll, double luck) {
        double[] weights = new double[values().length];
        double moved = 0;
        for (Rarity r : values()) {
            weights[r.ordinal()] = r.weight;
            if (r.ordinal() >= EPIC.ordinal()) {
                weights[r.ordinal()] += r.weight * luck;
                moved += r.weight * luck;
            }
        }
        double common = COMMON.weight + UNCOMMON.weight + RARE.weight;
        for (Rarity r : new Rarity[] {COMMON, UNCOMMON, RARE}) weights[r.ordinal()] -= moved * r.weight / common;
        double left = roll;
        for (Rarity r : values()) {
            left -= weights[r.ordinal()];
            if (left < 0) return r;
        }
        return COMMON;
    }
}
