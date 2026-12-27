package pl.mchosting.server.lowisko;

import java.util.Locale;

/**
 * What is thrown on the water to call fish. It works for some minutes in a circle around the place where it fell, for every float
 * in it; see {@link Thrower} for how far and how wide. The name in lower case is saved for the players.
 */
enum Groundbait {
    OKRUSZKI("Okruszki Babci", "Bułka tarta prosto z kuchni. We Francji sypią ją wszyscy.", 0xE8C48A, 35, 0, 0, 8),
    KONFETTI("Złote Konfetti", "Kukurydza, która błyszczy w wodzie jak na imprezie.", 0xFFD84A, 55, 0, 0, 60),
    MGIELKA("Krewetkowa Mgiełka", "Różowa chmura krewetek. Hit w Japonii i Korei.", 0xFF9AA8, 80, 15, 0, 300),
    KULE("Kule Mocarza", "Twarde kulki. Maluchy ich nie ugryzą, mocarze tak.", 0xC77B3C, 100, 20, 40, 1_800),
    HALIBUT("Tłusty Halibut", "Pachnie tak mocno, że wielkie ryby płyną z daleka.", 0x5FE0C8, 130, 25, 60, 9_000);

    final String label;

    /** For the player, just for fun; what it does is told with numbers. */
    final String words;

    /** Of its name, and of the ring on the water. */
    final int colour;

    /** On top of the luck of the player, in percent. */
    final int luck;

    /** By how many percent a fish comes sooner. */
    final int speed;

    /** How much likelier heavy fish are, see {@link Fish#of}. */
    final int heft;

    /** Shells for one portion. */
    final long price;

    Groundbait(String label, String words, int colour, int luck, int speed, int heft, long price) {
        this.label = label;
        this.words = words;
        this.colour = colour;
        this.luck = luck;
        this.speed = speed;
        this.heft = heft;
        this.price = price;
    }

    String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Where it pays best; {@code GroundbaitTest} watches over that. */
    Island island() {
        return Island.values()[ordinal()];
    }

    /** The name in its colour. */
    String coloured() {
        return String.format("<#%06x><b>%s</b></#%06x>", colour, label, colour);
    }
}
