package pl.mchosting.server.legendy.combat;

/** The family of a weapon: how it is held and how heavy its swings feel. */
public enum WeaponKind {
    KATANA("Katana", 5, false, true),
    SWORD("Miecz", 6, false, true),
    GREATSWORD("Wielki miecz", 10, false, true),
    SCYTHE("Kosa", 9, false, true),
    HAMMER("Młot", 12, false, true),
    DAGGERS("Sztylety", 4, true, true),
    SPEAR("Włócznia", 6, false, true),
    BOW("Łuk", 6, false, false),
    STAFF("Kostur", 7, false, false),
    TRIDENT("Trójząb", 7, false, true),
    GAUNTLETS("Rękawice", 4, true, true),
    TOME("Księga", 7, false, false),
    CROSSBOW("Kusza", 6, false, false);

    public final String label;
    /** Length of the arm swing in ticks; long swings read as weight. */
    public final int swing;
    /** A copy of the weapon is held in the other hand. */
    public final boolean dual;

    public final boolean melee;

    WeaponKind(String label, int swing, boolean dual, boolean melee) {
        this.label = label;
        this.swing = swing;
        this.dual = dual;
        this.melee = melee;
    }

    /** Heavy weapons shake the view and stop for a moment when they connect. */
    public boolean heavy() {
        return this == HAMMER || this == GREATSWORD || this == SCYTHE;
    }
}
