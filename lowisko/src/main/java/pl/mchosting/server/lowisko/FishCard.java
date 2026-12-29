package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;

/**
 * What stands beside a caught fish. First it says what came out of the water, then it counts the price in front of the angler:
 * what a fish as rare as this is worth, and one line for everything that makes it worth more or less.
 */
final class FishCard {

    /** How high a line is, in pixels of the font. */
    static final int LINE = 10;

    private static final int WHITE = 0xFFFFFF;
    private static final int SOFT = 0xAEB9C7;
    private static final int GOLD = 0xFFC93C;
    private static final int GREEN = 0x7BEB80;
    private static final int ORANGE = 0xFF9E4A;
    private static final int RULE = 0x4A5670;

    /** Spaces under a line through them: they keep the card as wide as it is, whatever it says. */
    private static final int WIDE = 32;

    /** What is left free on both sides of the words, and how wide that is; above and below them an empty line is. */
    private static final String EDGE = "  ";

    private static final int EDGE_WIDE = 8;

    /** One line and about how wide it is, in pixels of the font. */
    private record Line(Component words, int width) {}

    private final List<Line> head = new ArrayList<>();
    private final List<Line> price = new ArrayList<>();
    private final List<Line> foot = new ArrayList<>();

    /** What the sound at the end of the card tells. */
    final boolean first;

    final boolean perfect;

    /**
     * @param landed the fish as it came out of the water
     * @param note the same one with its price
     * @param strained the rod was too weak for the fish that bit and pulled out a smaller one
     * @param perfect nothing went wrong in the fight
     * @param learned the experience it brought
     */
    FishCard(Fish landed, Catch note, boolean strained, boolean perfect, int learned) {
        this(landed, note, note.first(), perfect);
        foot.add(line("+" + Market.number(learned) + " XP", GREEN));
        if (strained) {
            foot.add(line("Za ciężka na tę wędkę:", ORANGE));
            foot.add(line("wyciągnięto mniejszą", ORANGE));
        }
        if (note.first()) {
            foot.add(line("Nowa ryba!", 0x6BEB6B));
        } else if (note.best()) {
            foot.add(line("Twój rekord wagi!", GOLD));
        }
        if (perfect) {
            foot.add(line("Idealny hol!", 0x8FE9FF));
        }
    }

    /** Somebody else has lost it, see {@link Theft}: it brings no experience and is no record. */
    static FishCard stolen(Fish fish, Catch note) {
        FishCard card = new FishCard(fish, note, false, false);
        card.foot.add(line("Kradziona: połowa ceny", ORANGE));
        return card;
    }

    /** It is with its owner again: {@code whom} is where it goes back to. */
    static FishCard back(Fish fish, Catch note, String whom) {
        FishCard card = new FishCard(fish, note, false, false);
        card.foot.add(line("Wraca do: ", GREEN, whom, WHITE));
        return card;
    }

    private FishCard(Fish landed, Catch note, boolean first, boolean perfect) {
        this.first = first;
        this.perfect = perfect;
        Rarity rarity = landed.species().rarity;
        Weight weight = landed.weight();
        head.add(line(rarity.label.toUpperCase(Locale.ROOT) + " RYBA", rarity.colour));
        String name = landed.species().label;
        head.add(new Line(Component.text(name, TextColor.color(WHITE), TextDecoration.BOLD), name.length() * 7));
        String heavy = Fish.weight(landed.kilograms());
        head.add(line(heavy + "  ", WHITE, weight.label, weight.colour));
        head.add(new Line(
                Component.text(" ".repeat(WIDE), TextColor.color(RULE), TextDecoration.STRIKETHROUGH), WIDE * 4));

        price.add(line(Market.number(Prices.base(note.island(), rarity)) + " ", GOLD, "za rzadkość", SOFT));
        price.add(factor(Prices.times(note.share()), "za wagę", Optional.empty()));
        note.mutation().ifPresent(kind -> price.add(factor(kind.worth * 100, "za mutację: ", Optional.of(kind))));
        if (note.pays() != Catch.PLAIN) {
            price.add(factor(note.pays(), note.pays() < Catch.PLAIN ? "bo kradziona" : "za hol", Optional.empty()));
        }
        String sum = "= " + Texts.shells(note.value());
        foot.add(new Line(Component.text(sum, TextColor.color(GOLD), TextDecoration.BOLD), sum.length() * 7));
    }

    private static Line line(String words, int colour) {
        return new Line(Component.text(words, TextColor.color(colour)), words.length() * 6);
    }

    private static Line line(String words, int colour, String more, int other) {
        return new Line(
                Component.text(words, TextColor.color(colour)).append(Component.text(more, TextColor.color(other))),
                (words.length() + more.length()) * 6);
    }

    /** "×1,5 za wagę": green for what makes the fish dearer, soft for what makes it cheaper. */
    private static Line factor(int percent, String what, Optional<Mutation> kind) {
        String times = "×" + Texts.times(percent) + " ";
        Line line = line(times, percent >= 100 ? GREEN : ORANGE, what, SOFT);
        return kind.map(one -> new Line(
                        line.words.append(Component.text(one.label, TextColor.color(one.colour))),
                        line.width + one.label.length() * 6))
                .orElse(line);
    }

    /** With so many steps the whole card is there: one for every line of the price and one for the sum. */
    int steps() {
        return price.size() + 1;
    }

    /** The card after some of its steps. What is not there yet leaves its place empty, so that nothing moves. */
    Component after(int step) {
        TextComponent.Builder card = Component.text().append(Component.text(EDGE));
        int there = step >= steps() ? words() : head.size() + step;
        for (int i = 0; i < words(); i++) {
            card.appendNewline().append(Component.text(EDGE));
            if (i < there) {
                card.append(at(i).words).append(Component.text(EDGE));
            }
        }
        return card.appendNewline().append(Component.text(EDGE)).build();
    }

    private Line at(int line) {
        int below = line - head.size();
        return below < 0 ? head.get(line) : below < price.size() ? price.get(below) : foot.get(below - price.size());
    }

    private int words() {
        return head.size() + price.size() + foot.size();
    }

    /** How high it is, with the empty lines above and below. */
    int lines() {
        return words() + 2;
    }

    /** About how wide it is: its longest line in pixels of the font, with what is left free beside it. */
    int width() {
        int widest = 0;
        for (int i = 0; i < words(); i++) {
            widest = Math.max(widest, at(i).width);
        }
        return widest + 2 * EDGE_WIDE;
    }
}
