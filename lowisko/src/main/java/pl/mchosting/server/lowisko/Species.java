package pl.mchosting.server.lowisko;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * All fish, 24 for every {@link Island}. The name in lower case is also the name of its models
 * (resourcepack/lowisko.py).
 */
enum Species {
    PLOTKA(Island.PORT, "Płotka", Rarity.ZWYKLA, 0.1, 1.6, 8),
    OKON(Island.PORT, "Okoń", Rarity.ZWYKLA, 0.2, 2.8, 8),
    SLEDZ(Island.PORT, "Śledź", Rarity.ZWYKLA, 0.2, 1.1, 9),
    MAKRELA(Island.PORT, "Makrela", Rarity.ZWYKLA, 0.2, 1.8, 10),
    DORSZ(Island.PORT, "Dorsz", Rarity.ZWYKLA, 0.8, 12, 11),
    LESZCZ(Island.PORT, "Leszcz", Rarity.ZWYKLA, 0.3, 4.5, 8),
    FLADRA(Island.PORT, "Flądra", Rarity.ZWYKLA, 0.2, 2.5, 8, true),
    CIERNIK(Island.PORT, "Ciernik", Rarity.ZWYKLA, 0.01, 0.08, 6),
    KREWETKA(Island.PORT, "Krewetka", Rarity.ZWYKLA, 0.01, 0.12, 7),
    PSTRAG(Island.PORT, "Pstrąg Tęczowy", Rarity.NIEZWYKLA, 0.8, 7.5, 9),
    WEGORZ(Island.PORT, "Węgorz", Rarity.NIEZWYKLA, 0.4, 4, 6),
    SZCZUPAK(Island.PORT, "Szczupak", Rarity.NIEZWYKLA, 1, 16, 11),
    SUM(Island.PORT, "Sum", Rarity.NIEZWYKLA, 3, 60, 8),
    // The joint of a crab is in front of its middle: it moves its claws.
    KRAB(Island.PORT, "Krab", Rarity.NIEZWYKLA, 0.1, 1.2, -4, true),
    MEDUZA(Island.PORT, "Meduza", Rarity.NIEZWYKLA, 0.1, 2, 0),
    NAJEZKA(Island.PORT, "Najeżka", Rarity.RZADKA, 1.2, 9.0, 6),
    KONIK(Island.PORT, "Konik Morski", Rarity.RZADKA, 0.02, 0.3, 1),
    REKIN(Island.PORT, "Rekin Koleń", Rarity.RZADKA, 2, 9.5, 11),
    OSMIORNICA(Island.PORT, "Ośmiornica", Rarity.RZADKA, 1.5, 12, -1),
    MIECZNIK(Island.PORT, "Miecznik", Rarity.EPICKA, 40, 260, 10),
    LATARNIK(Island.PORT, "Latarnik", Rarity.EPICKA, 4, 38, 7),
    SKARBNIK(Island.PORT, "Krab Skarbnik", Rarity.EPICKA, 2.5, 14, -4),
    KARP(Island.PORT, "Kryształowy Karp", Rarity.LEGENDARNA, 6, 32, 8),
    PLASZCZKA(Island.PORT, "Gwiezdna Płaszczka", Rarity.MITYCZNA, 90, 480, 9, true);

    final Island island;
    final String label;
    final Rarity rarity;
    final double lightest;
    final double heaviest;

    /**
     * Where the part that wags is joined to the body: pixels of the model behind its middle. It is the tail of a fish,
     * but the claws of a crab or the arms of an octopus.
     */
    final int tail;

    /** A flat fish is shown from above, all others from the side. */
    final boolean flat;

    Species(Island island, String label, Rarity rarity, double lightest, double heaviest, int tail) {
        this(island, label, rarity, lightest, heaviest, tail, false);
    }

    Species(Island island, String label, Rarity rarity, double lightest, double heaviest, int tail, boolean flat) {
        this.island = island;
        this.label = label;
        this.rarity = rarity;
        this.lightest = lightest;
        this.heaviest = heaviest;
        this.tail = tail;
        this.flat = flat;
    }

    String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The fish of one rarity that live around an island. */
    static List<Species> of(Island island, Rarity rarity) {
        return Arrays.stream(values())
                .filter(fish -> fish.island == island && fish.rarity == rarity)
                .toList();
    }

    /** The page of an island, from the commonest fish to the rarest. */
    static List<Species> of(Island island) {
        return Arrays.stream(values()).filter(fish -> fish.island == island).toList();
    }
}
