package pl.mchosting.server.lowisko;

import java.util.Locale;

/**
 * The signs on a {@link Banner}, in the order in which {@link Perk#BANDERA} opens them; resourcepack/lowisko_crew.py makes them.
 * Players read the names.
 */
enum Emblem {
    RYBA("Ryba"),
    KOTWICA("Kotwica"),
    MEWA("Mewa"),
    GWIAZDA("Gwiazda"),
    SERCE("Serce"),
    FALA("Fala"),
    SLONCE("Słońce"),
    KSIEZYC("Księżyc"),
    STER("Ster"),
    HACZYK("Haczyk"),
    MUSZLA("Muszla"),
    STATEK("Statek"),
    LATARNIA("Latarnia"),
    WIELORYB("Wieloryb"),
    ZOLW("Żółw"),
    KRAB("Krab"),
    KONICZYNA("Koniczyna"),
    LAPA("Łapa"),
    KORONA("Korona"),
    OSMIORNICA("Ośmiornica"),
    TROJZAB("Trójząb"),
    PLOMIEN("Płomień"),
    SNIEG("Śnieg"),
    BLYSKAWICA("Błyskawica");

    /** How many there are to choose from at first. */
    static final int FIRST = 6;

    final String label;

    Emblem(String label) {
        this.label = label;
    }

    String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** How many a crew can choose from. */
    static int open(Perks perks) {
        return Math.max(FIRST, perks.amount(Perk.BANDERA));
    }

    boolean open(int many) {
        return ordinal() < many;
    }

    /** The step of {@link Perk#BANDERA} that opens it; 0 for those of the beginning. */
    int step() {
        int step = 0;
        while (ordinal() >= (step == 0 ? FIRST : Perk.BANDERA.amount(step))) {
            step++;
        }
        return step;
    }
}
