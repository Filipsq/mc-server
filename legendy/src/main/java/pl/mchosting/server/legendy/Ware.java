package pl.mchosting.server.legendy;

import java.util.Arrays;
import java.util.List;

/**
 * What the alchemist of the square sells (Fiq 2026-12-23): potions that work for a while, talismans that work for good
 * and ten eggs that open without crystals. The order is that of the tiles in his window (WARES in
 * {@code resourcepack/legendy_gui_alchemist.py}). Last comes what brings a fallen party back. Pure.
 */
enum Ware {
    STRENGTH("sila", Kind.POTION, "Mikstura siły", "Twoja broń bije mocniej", 3, .2),
    POWER("moc", Kind.POTION, "Mikstura mocy", "Twoi pomocnicy biją mocniej", 3, .2),
    LUCK(
            "szczescie",
            Kind.POTION,
            "Mikstura szczęścia",
            "Większa szansa na epickie i rzadsze postacie z jajka",
            10,
            .5),
    WEALTH("bogactwo", Kind.POTION, "Mikstura bogactwa", "Więcej kryształów z wypraw", 3, .5),
    STRENGTH_TALISMAN(
            "talizman_sily", Kind.TALISMAN, "Talizman siły", "Twoja broń bije mocniej", 0, .05, .08, .11, .13, .15),
    POWER_TALISMAN(
            "talizman_mocy", Kind.TALISMAN, "Talizman mocy", "Twoi pomocnicy biją mocniej", 0, .05, .08, .11, .13, .15),
    LUCK_TALISMAN(
            "talizman_szczescia",
            Kind.TALISMAN,
            "Talizman szczęścia",
            "Większa szansa na najrzadsze postacie z jajka i na broń epicką lub lepszą",
            0,
            .1,
            .16,
            .22,
            .26,
            .3),
    ARMOR_TALISMAN(
            "talizman_zbroi", Kind.TALISMAN, "Talizman zbroi", "Większe bonusy każdej zbroi", 0, .1, .18, .25, .3, .35),
    EGGS("jajka", Kind.EGGS, "10 jajek", "Otwierasz 10 dowolnych jajek bez kryształów", 10, 0),
    /** Not on his stall: a party that has fallen in a dungeon is offered it there ({@link Revival}). */
    REVIVAL("odrodzenie", Kind.REVIVAL, "Odrodzenie", "Cała drużyna wstaje z pełnym życiem i walczy dalej", 0, 0);

    enum Kind {
        POTION,
        TALISMAN,
        EGGS,
        REVIVAL
    }

    /** Prices of one ware: levels of a talisman, or pieces of anything else in one day. */
    static final int STEPS = 5;

    /** What stands on his stall, in the order of the tiles. */
    static final List<Ware> STALL =
            Arrays.stream(values()).filter(ware -> ware.kind != Kind.REVIVAL).toList();

    /** The potions that work on runs; the potion of luck works on eggs. */
    static final List<Ware> BREWS = List.of(STRENGTH, POWER, WEALTH);

    private static final List<Ware> POTIONS = List.of(STRENGTH, POWER, LUCK, WEALTH);

    /** Its name in saves and pictures. */
    final String id;

    final Kind kind;
    final String title, effect;
    /** Runs or eggs one piece is for; 0 for talismans. */
    final int uses;

    private final double[] shares;

    Ware(String id, Kind kind, String title, String effect, int uses, double... shares) {
        this.id = id;
        this.kind = kind;
        this.title = title;
        this.effect = effect;
        this.uses = uses;
        this.shares = shares;
    }

    static Ware byId(String id) {
        for (Ware ware : values()) if (ware.id.equals(id)) return ware;
        return null;
    }

    /** The potion the daily quest gives on this day: each of them comes every fourth day. */
    static Ware daily(int day) {
        return POTIONS.get(Math.floorMod(day, POTIONS.size()));
    }

    /** What a talisman of this level adds, or a potion while it works, as a fraction: .2 is +20%. */
    double share(int level) {
        if (kind != Kind.TALISMAN) return shares[0];
        return level == 0 ? 0 : shares[level - 1];
    }

    /** "3 wyprawy", "1 wyprawę", "10 jajek": how long something still works. */
    String amount(int uses) {
        if (this == LUCK || this == EGGS) return UltimateEgg.eggs(uses);
        int ten = uses % 10, hundred = uses % 100;
        boolean few = ten >= 2 && ten <= 4 && (hundred < 12 || hundred > 14);
        return uses + (uses == 1 ? " wyprawę" : few ? " wyprawy" : " wypraw");
    }
}
