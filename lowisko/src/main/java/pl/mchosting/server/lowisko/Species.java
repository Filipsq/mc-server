package pl.mchosting.server.lowisko;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * The fish of the harbour. The name in lower case is also the name of its models
 * (resourcepack/lowisko.py).
 */
enum Species {
    PLOTKA("Płotka", Rarity.ZWYKLA, 0.1, 1.6, 8),
    OKON("Okoń", Rarity.ZWYKLA, 0.2, 2.8, 8),
    SLEDZ("Śledź", Rarity.ZWYKLA, 0.2, 1.1, 9),
    MAKRELA("Makrela", Rarity.ZWYKLA, 0.2, 1.8, 10),
    DORSZ("Dorsz", Rarity.ZWYKLA, 0.8, 12, 11),
    LESZCZ("Leszcz", Rarity.ZWYKLA, 0.3, 4.5, 8),
    FLADRA("Flądra", Rarity.ZWYKLA, 0.2, 2.5, 8, true),
    CIERNIK("Ciernik", Rarity.ZWYKLA, 0.01, 0.08, 6),
    KREWETKA("Krewetka", Rarity.ZWYKLA, 0.01, 0.12, 7),
    PSTRAG("Pstrąg Tęczowy", Rarity.NIEZWYKLA, 0.8, 7.5, 9),
    WEGORZ("Węgorz", Rarity.NIEZWYKLA, 0.4, 4, 6),
    SZCZUPAK("Szczupak", Rarity.NIEZWYKLA, 1, 16, 11),
    SUM("Sum", Rarity.NIEZWYKLA, 3, 60, 8),
    // The joint of a crab is in front of its middle: it moves its claws.
    KRAB("Krab", Rarity.NIEZWYKLA, 0.1, 1.2, -4, true),
    MEDUZA("Meduza", Rarity.NIEZWYKLA, 0.1, 2, 0),
    NAJEZKA("Najeżka", Rarity.RZADKA, 1.2, 9.0, 6),
    KONIK("Konik Morski", Rarity.RZADKA, 0.02, 0.3, 1),
    REKIN("Rekin Koleń", Rarity.RZADKA, 2, 9.5, 11),
    OSMIORNICA("Ośmiornica", Rarity.RZADKA, 1.5, 12, -1),
    MIECZNIK("Miecznik", Rarity.EPICKA, 40, 260, 10),
    LATARNIK("Latarnik", Rarity.EPICKA, 4, 38, 7),
    SKARBNIK("Krab Skarbnik", Rarity.EPICKA, 2.5, 14, -4),
    KARP("Kryształowy Karp", Rarity.LEGENDARNA, 6, 32, 8),
    PLASZCZKA("Gwiezdna Płaszczka", Rarity.MITYCZNA, 90, 480, 9, true);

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

    Species(String label, Rarity rarity, double lightest, double heaviest, int tail) {
        this(label, rarity, lightest, heaviest, tail, false);
    }

    Species(String label, Rarity rarity, double lightest, double heaviest, int tail, boolean flat) {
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

    static List<Species> of(Rarity rarity) {
        return Arrays.stream(values()).filter(fish -> fish.rarity == rarity).toList();
    }
}
