package pl.mchosting.server.legendy.combat;

import static pl.mchosting.server.legendy.combat.ArmorStat.*;

/**
 * The armour sets (Fiq 2026-12-23: small bonuses that take over from the weapon paths Siła and Skupienie). Each comes
 * from the lord of one region and gives one kind of bonus: a little for every part, and more for all four together.
 * Parts of different sets may be mixed.
 */
public enum ArmorSet {
    GOBLIN(
            0,
            "Zbroja Króla Goblinów",
            "na start",
            0x8ED35A,
            ArmorBonus.of(DAMAGE, .02).and(HEALTH, 1),
            ArmorBonus.of(DAMAGE, .02),
            "Korona Króla Goblinów",
            "Kaftan ze złomu",
            "Skórzane spodnie",
            "Futrzane buty"),
    SKELD(
            2,
            "Łuski Skelda",
            "umiejętności",
            0x8FDCFF,
            ArmorBonus.of(POWER, .06),
            ArmorBonus.of(HASTE, .2),
            "Rogaty hełm Skelda",
            "Lodowy pancerz",
            "Łuskowe nogawice",
            "Buty z lodowym pazurem"),
    ZARODNIK(
            4,
            "Szata Matki Zarodników",
            "życie",
            0xFF8A7A,
            ArmorBonus.of(HEALTH, 4),
            ArmorBonus.of(MEND, 8),
            "Kapelusz Matki Zarodników",
            "Szata z żywym sercem",
            "Omszałe spodnie",
            "Buty z kory"),
    KRAGOR(
            5,
            "Pancerz Kragora",
            "siła",
            0xFF9A3A,
            ArmorBonus.of(DAMAGE, .03),
            ArmorBonus.of(DAMAGE, .03),
            "Rogi Kragora",
            "Wulkaniczny napierśnik",
            "Nagolenniki z magmy",
            "Skalne buty"),
    VEYRA(
            8,
            "Szaty Veyry",
            "szybkość",
            0xFFD84A,
            ArmorBonus.of(SPEED, .025),
            ArmorBonus.of(DODGE, .2),
            "Kaptur Veyry",
            "Szata burzy",
            "Jedwabne spodnie",
            "Buty błyskawicy"),
    NOX(
            9,
            "Całun Noxa",
            "krytyki",
            0xC79BFF,
            ArmorBonus.of(CRIT, .04),
            ArmorBonus.of(CRIT_DAMAGE, .4),
            "Maska Noxa",
            "Napierśnik cieni",
            "Nogawice nocy",
            "Buty z ostrzami");

    /** The region (0..9) whose dungeons give fragments of this set. */
    public final int zone;

    public final String title;
    /** What the set is about, in a word or two. */
    public final String style;

    public final int color;
    /** What each worn part gives. */
    public final ArmorBonus part;
    /** What all four parts give on top of that. */
    public final ArmorBonus full;

    private final String[] parts;

    ArmorSet(int zone, String title, String style, int color, ArmorBonus part, ArmorBonus full, String... parts) {
        this.zone = zone;
        this.title = title;
        this.style = style;
        this.color = color;
        this.part = part;
        this.full = full;
        this.parts = parts;
    }

    /** The name in the resource pack and in saves. */
    public String id() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }

    public String name(ArmorPart part) {
        return parts[part.ordinal()];
    }

    /** Number of the first dungeon of its region, as players count them (from 1). */
    public int firstDungeon() {
        return zone * 5 + 1;
    }

    /** Crystals the forge asks for one part. The first set is never forged, winning the first dungeon gives it whole. */
    public int price() {
        return this == GOBLIN ? 0 : 100 * firstDungeon();
    }

    /** Everything a complete set gives. */
    public ArmorBonus whole() {
        ArmorBonus sum = full;
        for (int i = 0; i < ArmorPart.values().length; i++) sum = sum.and(part);
        return sum;
    }

    /** The set found in the dungeons of a region, or null where there is none. */
    public static ArmorSet of(int zone) {
        for (ArmorSet set : values()) if (set.zone == zone) return set;
        return null;
    }

    /** The set of this {@link #id}, or null. */
    public static ArmorSet byId(String id) {
        for (ArmorSet set : values()) if (set.id().equals(id)) return set;
        return null;
    }
}
