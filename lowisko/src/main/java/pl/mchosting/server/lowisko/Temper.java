package pl.mchosting.server.lowisko;

import java.util.Set;

/**
 * The character of a fish: how it swims up and down in a fight, and how it jerks at the line. An angler who has fought a kind before
 * knows what comes, and reads the character in the album.
 */
enum Temper {
    /** Jerks at the line all the time. */
    UCIEKINIER("Uciekinier", "Co chwilę szarpie na boki. Miej palce na A i D.", 1, 1, 1, 1, 0, 0.66, 4, 1, 1),
    /** Lives right below the top. */
    SKOCZEK("Skoczek", "Trzyma się góry i chce wyskoczyć z wody.", 1, 1, 0.95, 1, 0.3, 1, 1, 1, 4),
    /** Lives at the bottom. */
    NUREK("Nurek", "Daje nura na samo dno. Puść spację w porę.", 1, 1, 0.95, 1, -0.3, 1, 1, 4, 1),
    /** Slow, but every way is long, and what it takes hurts. */
    SILACZ("Siłacz", "Pływa powoli, ale ciągnie mocno. Pilnuj zielonego pola.", 0.86, 1, 1.22, 1.3, 0, 1.15, 2, 2, 1),
    /** Never rests. */
    WARIAT("Wariat", "Skacze bez przerwy, krótko i nerwowo.", 1.06, 0.72, 0.72, 0.95, 0, 0.9, 2, 1, 1);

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

    /** How it swims, compared with a fish without any character; see {@link Rarity.Fight}. */
    private final double speed;

    private final double rest;
    private final double far;
    private final double loss;
    private final double leans;

    /** How much time there is between two jerks, compared with the others. */
    final double calm;

    /** How often it jerks to a side, dives and wants to leap, compared with each other. */
    private final int runs;

    private final int dives;
    private final int leaps;

    Temper(
            String label,
            String words,
            double speed,
            double rest,
            double far,
            double loss,
            double leans,
            double calm,
            int runs,
            int dives,
            int leaps) {
        this.label = label;
        this.words = words;
        this.speed = speed;
        this.rest = rest;
        this.far = far;
        this.loss = loss;
        this.leans = leans;
        this.calm = calm;
        this.runs = runs;
        this.dives = dives;
        this.leaps = leaps;
    }

    static Temper of(Species species) {
        return LEAPS.contains(species)
                ? SKOCZEK
                : DIVES.contains(species)
                        ? NUREK
                        : PULLS.contains(species) ? SILACZ : RAVES.contains(species) ? WARIAT : UCIEKINIER;
    }

    /** How often one of its jerks asks for this key, or for the mouse to go there, compared with the others. */
    int likes(Order order) {
        return switch (order.way()) {
            // Both sides together.
            case LEFT, RIGHT -> runs;
            case UP -> dives * 2;
            case DOWN -> leaps * 2;
            default -> 0;
        };
    }

    /** A fish with this character swims so. */
    Rarity.Fight fight(Rarity.Fight plain) {
        return new Rarity.Fight(
                plain.speed() * speed,
                (int) Math.round(plain.restMin() * rest),
                (int) Math.round(plain.restMax() * rest),
                plain.dashMin() * far,
                plain.dashMax() * far,
                plain.gain(),
                plain.loss() * loss,
                leans);
    }
}
