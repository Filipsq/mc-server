package pl.mchosting.server.lowisko;

import java.util.Locale;
import java.util.Optional;

/**
 * What hangs on the hook. Everybody begins with bread and buys one better bait after another; it never runs out. Fresh
 * {@link Bait} from the fisherman comes on top of every one of them. The name in lower case is saved for the players.
 */
enum Lure {
    CHLEB("Kulka chleba", "Klasyka. Płotki ją uwielbiają.", 0xE8C48A, 0, 0, 0, 0, 0),
    ROBAK("Robak Zbyszek", "Macha do ryb ogonkiem. Albo głową, trudno powiedzieć.", 0xFF8FA0, 3, 2, 10, 2, 350),
    SER("Ser Śmierdziuszek", "Czuć go na drugim końcu morza. Ryby są zachwycone.", 0xFFD84A, 6, 4, 20, 4, 3_200),
    KREWETKA("Krewetka Disco", "Świeci, błyszczy i tańczy. Impreza na haczyku!", 0xFF7AD9, 9, 6, 30, 6, 14_000),
    KIELBASA(
            "Kiełbasa Kapitana", "Podwędzana nad wulkanem. Kapitan szuka jej do dziś.", 0xFF7A3C, 12, 8, 40, 8, 52_000),
    PACZEK("Pączek Neptuna", "Król mórz odgryzł kawałek i oddał resztę Tobie.", 0x7DE8FF, 15, 10, 50, 10, 180_000);

    final String label;

    /** For the player, just for fun; what it does is told with numbers. */
    final String words;

    /** Of its name, and of the splash when the float falls into the water. */
    final int colour;

    /** By how many percent the wait for a bite is shorter. */
    final int speed;

    /** Added to {@link Luck}, in percent. */
    final int luck;

    /** How much likelier heavy fish are, see {@link Fish#of}. */
    final int heft;

    /** How much stronger it makes an angler: a fish that likes it lets go later, see {@link Might}. */
    final int might;

    /** Shells for the step from the bait before to this one. */
    final long price;

    Lure(String label, String words, int colour, int speed, int luck, int heft, int might, long price) {
        this.label = label;
        this.words = words;
        this.colour = colour;
        this.speed = speed;
        this.luck = luck;
        this.heft = heft;
        this.might = might;
        this.price = price;
    }

    String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The bait that can be bought after this one. */
    Optional<Lure> next() {
        return ordinal() + 1 < values().length ? Optional.of(values()[ordinal() + 1]) : Optional.empty();
    }

    /** The name in its colour. */
    String coloured() {
        return String.format("<#%06x><b>%s</b></#%06x>", colour, label, colour);
    }
}
