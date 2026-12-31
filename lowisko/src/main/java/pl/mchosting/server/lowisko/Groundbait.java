package pl.mchosting.server.lowisko;

import java.util.Locale;

/**
 * What is thrown on the water: to call fish, or to calm them. It works for some minutes in a circle around the place where it fell,
 * for every float in it; see {@link Thrower} for how far and how wide. The name in lower case is saved for the players.
 */
enum Groundbait {
    OKRUSZKI(
            "Okruszki Babci",
            "Bułka tarta prosto z kuchni. We Francji sypią ją wszyscy.",
            0xE8C48A,
            Island.PORT,
            35,
            0,
            0,
            8),
    KONFETTI(
            "Złote Konfetti",
            "Kukurydza, która błyszczy w wodzie jak na imprezie.",
            0xFFD84A,
            Island.ZATOKA,
            55,
            0,
            0,
            60),
    MGIELKA(
            "Krewetkowa Mgiełka",
            "Różowa chmura krewetek. Hit w Japonii i Korei.",
            0xFF9AA8,
            Island.FIORD,
            80,
            15,
            0,
            300),
    KULE(
            "Kule Mocarza",
            "Twarde kulki. Maluchy ich nie ugryzą, mocarze tak.",
            0xC77B3C,
            Island.WULKAN,
            100,
            20,
            40,
            1_800),
    HALIBUT(
            "Tłusty Halibut",
            "Pachnie tak mocno, że wielkie ryby płyną z daleka.",
            0x5FE0C8,
            Island.MIASTO,
            130,
            25,
            60,
            9_000),
    /** The only one that calls nothing: whoever fishes in it is stronger, see {@link Might}. */
    MELISA(
            "Spokojna Melisa",
            "Melisa na uspokojenie. Nawet rekin po niej ziewa.",
            0x9BE05A,
            Island.FIORD,
            0,
            0,
            0,
            15,
            2_500);

    final String label;

    /** For the player, just for fun; what it does is told with numbers. */
    final String words;

    /** Of its name, and of the ring on the water. */
    final int colour;

    /** Where it pays best; {@code GroundbaitTest} watches over that. */
    final Island island;

    /** On top of the luck of the player, in percent. */
    final int luck;

    /** By how many percent a fish comes sooner. */
    final int speed;

    /** How much likelier heavy fish are, see {@link Fish#of}. */
    final int heft;

    /** How much stronger it makes an angler whose float lies in it, see {@link Might}; 0 for one that calls fish. */
    final int calm;

    /** Shells for one portion. */
    final long price;

    Groundbait(String label, String words, int colour, Island island, int luck, int speed, int heft, long price) {
        this(label, words, colour, island, luck, speed, heft, 0, price);
    }

    Groundbait(
            String label,
            String words,
            int colour,
            Island island,
            int luck,
            int speed,
            int heft,
            int calm,
            long price) {
        this.label = label;
        this.words = words;
        this.colour = colour;
        this.island = island;
        this.luck = luck;
        this.speed = speed;
        this.heft = heft;
        this.calm = calm;
        this.price = price;
    }

    String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Whether it calms fish and does not call them. */
    boolean calms() {
        return calm > 0;
    }

    /** The name in its colour. */
    String coloured() {
        return String.format("<#%06x><b>%s</b></#%06x>", colour, label, colour);
    }
}
