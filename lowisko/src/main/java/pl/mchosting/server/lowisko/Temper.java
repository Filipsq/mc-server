package pl.mchosting.server.lowisko;

import java.util.Set;

/**
 * The character of a fish: what it likes to do in a fight. An angler who has fought a kind before knows what comes, and reads the
 * character in the album.
 */
enum Temper {
    UCIEKINIER("Uciekinier", "Ucieka na boki. Ciągnij myszą w lewo i w prawo.", 7, 1, 1, 2, 1, 2),
    SKOCZEK("Skoczek", "Często chce wyskoczyć z wody. Wtedy myszą w dół.", 2, 1, 6, 1, 2, 2),
    NUREK("Nurek", "Nurkuje w głąb. Ciągnij myszą w górę.", 2, 6, 1, 2, 1, 2),
    SILACZ("Siłacz", "Ciągnie z całej siły. Zapieraj się spacją.", 2, 1, 1, 6, 2, 2),
    WARIAT("Wariat", "Robi wszystko naraz i szarpie głową. Pilnuj lewego przycisku.", 3, 2, 2, 1, 6, 1);

    private static final Set<Species> LEAPS = Set.of(
            Species.MIECZNIK,
            Species.KARP,
            Species.BOJOWNIK,
            Species.RAFOGRZBIET,
            Species.RENIFER,
            Species.RUMAK,
            Species.KOMETA,
            Species.NIETOPEREK,
            Species.FENIKS,
            Species.NAKRECANA,
            Species.KOSMONAUTA,
            Species.MIDAS,
            Species.PIRAT,
            Species.ICHTIOZAUR);

    private static final Set<Species> DIVES = Set.of(
            Species.LATARNIK,
            Species.OSMIORNICA,
            Species.PLASZCZKA,
            Species.PERLOPLAW,
            Species.LAMPION,
            Species.KRAKENEK,
            Species.NUREK,
            Species.SNIEZYNKA,
            Species.UFO,
            Species.ATLANTYDA,
            Species.GORGONA,
            Species.PINGWIN,
            Species.SMOCZEK,
            Species.PLEZJOZAUR);

    private static final Set<Species> PULLS = Set.of(
            Species.SAMOGLOW,
            Species.MAMUT,
            Species.LODOLAMACZ,
            Species.ZOLWWULKAN,
            Species.SMOKWAWELSKI,
            Species.POSEJDON,
            Species.KSIEZYC,
            Species.SKARBNIK,
            Species.KOWAL,
            Species.GLADIATOR,
            Species.KORSARZ,
            Species.SZTABKA,
            Species.PERLOWYSMOK,
            Species.PASZCZA);

    private static final Set<Species> RAVES = Set.of(
            Species.NAJEZKA,
            Species.BOKSER,
            Species.SKORPION,
            Species.SAMURAJ,
            Species.MIMIK,
            Species.KAPITAN,
            Species.ARMATA,
            Species.BACZEK,
            Species.CYKLON,
            Species.CHARYBDA,
            Species.KROLOWASNIEGU,
            Species.SKARBONKA,
            Species.TRYLOBIT,
            Species.KACZKA);

    /** Its name and what to do about it; players read both. */
    final String label;

    final String words;

    /** How often it runs to a side, dives, wants to leap, pulls, shakes its head and gets tired, compared with each other. */
    private final int runs;

    private final int dives;
    private final int leaps;
    private final int pulls;
    private final int shakes;
    private final int tires;

    Temper(String label, String words, int runs, int dives, int leaps, int pulls, int shakes, int tires) {
        this.label = label;
        this.words = words;
        this.runs = runs;
        this.dives = dives;
        this.leaps = leaps;
        this.pulls = pulls;
        this.shakes = shakes;
        this.tires = tires;
    }

    static Temper of(Species species) {
        return LEAPS.contains(species)
                ? SKOCZEK
                : DIVES.contains(species)
                        ? NUREK
                        : PULLS.contains(species) ? SILACZ : RAVES.contains(species) ? WARIAT : UCIEKINIER;
    }

    /** How often it brings this order, compared with the others. */
    int likes(Order order) {
        return switch (order) {
            // Both sides together.
            case LEFT, RIGHT -> runs;
            case UP -> dives * 2;
            case DOWN -> leaps * 2;
            case HOLD -> pulls * 2;
            case STRIKE -> shakes * 2;
            case REEL -> tires * 2;
        };
    }
}
