package pl.mchosting.server.lowisko;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * What hangs on a boat for everybody to see: something of every {@link Giant} that was won, and a skull from the waters of every
 * island, which comes up on the hook instead of a fish now and then. Each makes something better, and more with every
 * {@link Grade}. The models are made by resourcepack/lowisko_trophies.py; the name in lower case is saved for the players.
 */
enum Trophy {
    SUM_OLBRZYM("Głowa Suma", Giant.SUM_OLBRZYM, new Boon(Stat.MIEJSCE, 10, 20, 30)),
    TUNCZYK("Ogon Tuńczyka", Giant.TUNCZYK, new Boon(Stat.PREDKOSC, 4, 7, 10)),
    MANTA("Skrzydła Manty", Giant.MANTA, new Boon(Stat.ZWROTNOSC, 10, 20, 30)),
    REKIN_MLOT("Łeb Rekina Młota", Giant.REKIN_MLOT, new Boon(Stat.SILA, 8, 14, 20)),
    NARWAL("Róg Narwala", Giant.NARWAL, new Boon(Stat.ODMIANY, 15, 30, 50)),
    ORKA("Łeb Orki", Giant.ORKA, new Boon(Stat.ZALOGA, 3, 4, 5)),
    MURENA("Łeb Lawowej Mureny", Giant.MURENA, new Boon(Stat.BRANIE, 4, 7, 10)),
    REKIN_ZAR("Płonąca Płetwa", Giant.REKIN_ZAR, new Boon(Stat.CENA, 4, 7, 10)),
    KALAMARNICA("Macki Kałamarnicy", Giant.KALAMARNICA, new Boon(Stat.PARY, 4, 7, 10)),
    MEGALODON("Szczęka Megalodona", Giant.MEGALODON, new Boon(Stat.WAGA, 5, 10, 15)),
    PLETWAL("Żebra Płetwala", Giant.PLETWAL, new Boon(Stat.DOSWIADCZENIE, 8, 14, 20)),
    LEWIATAN(
            "Czaszka Lewiatana",
            Giant.LEWIATAN,
            new Boon(Stat.PREDKOSC, 3, 5, 7),
            new Boon(Stat.SZCZESCIE, 3, 5, 7),
            new Boon(Stat.CENA, 3, 5, 7),
            new Boon(Stat.WAGA, 3, 5, 7)),
    CZASZKA_PIRATA("Czaszka Pirata", Island.PORT, new Boon(Stat.SKRZYNIE, 7, 10, 14)),
    CZASZKA_KORALOWA("Koralowa Czaszka", Island.ZATOKA, new Boon(Stat.BRANIE, 3, 5, 7)),
    CZASZKA_WIKINGA("Czaszka Wikinga", Island.FIORD, new Boon(Stat.ZYLKA, 6, 10, 15)),
    CZASZKA_PLONACA("Płonąca Czaszka", Island.WULKAN, new Boon(Stat.PREDKOSC, 3, 5, 7)),
    CZASZKA_KRYSZTALOWA("Kryształowa Czaszka", Island.MIASTO, new Boon(Stat.SZCZESCIE, 5, 8, 12));

    /** What it makes better, by grade. */
    record Boon(Stat stat, int... values) {

        int value(Grade grade) {
            return values[grade.ordinal()];
        }
    }

    final String label;

    /** The big fish it comes from; null for a skull. */
    final Giant giant;

    /** The island in whose waters the skull lies; null for all others. */
    final Island island;

    final List<Boon> boons;

    Trophy(String label, Giant giant, Boon... boons) {
        this(label, giant, null, boons);
    }

    Trophy(String label, Island island, Boon... boons) {
        this(label, null, island, boons);
    }

    Trophy(String label, Giant giant, Island island, Boon... boons) {
        this.label = label;
        this.giant = giant;
        this.island = island;
        this.boons = List.of(boons);
    }

    String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    static Trophy of(Giant giant) {
        return Arrays.stream(values())
                .filter(one -> one.giant == giant)
                .findFirst()
                .orElseThrow();
    }

    /** The skull that lies in the waters of an island. */
    static Trophy of(Island island) {
        return Arrays.stream(values())
                .filter(one -> one.island == island)
                .findFirst()
                .orElseThrow();
    }

    int gives(Stat stat, Grade grade) {
        return boons.stream()
                .filter(boon -> boon.stat == stat)
                .mapToInt(boon -> boon.value(grade))
                .sum();
    }

    /** What it does, one line for everything it makes better. */
    List<String> lines(Grade grade) {
        return boons.stream().map(boon -> boon.stat.line(boon.value(grade))).toList();
    }

    /** How one gets it, in a few words. */
    String source() {
        return giant == null ? "Wyłów ją z wód koło " + island.of + "." : "Wygraj z wielką rybą: " + giant.label + ".";
    }

    /** Where to look for it. */
    String waters() {
        return giant == null
                ? "Trafia się rzadko, daleko od brzegu."
                : giant.island == null ? "Pływa na otwartym morzu." : "Pływa koło " + giant.island.of + ".";
    }

    static Optional<Trophy> named(String id) {
        return Arrays.stream(values()).filter(one -> one.id().equals(id)).findFirst();
    }
}
