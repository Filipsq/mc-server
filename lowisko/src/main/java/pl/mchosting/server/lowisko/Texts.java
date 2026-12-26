package pl.mchosting.server.lowisko;

import static net.kyori.adventure.text.minimessage.MiniMessage.miniMessage;

import java.time.Duration;
import java.util.List;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.ShadowColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.title.Title;
import org.bukkit.entity.Player;

/** Everything the game writes on the screen. */
final class Texts {

    private static final Key FONT = Key.key("mchosting", "lowisko");

    private Texts() {}

    /** Only for our own words, never for what a player typed. */
    static Component text(String miniMessage) {
        return miniMessage().deserialize(miniMessage);
    }

    /** With places for what a player typed, like a name. */
    static Component text(String miniMessage, TagResolver... places) {
        return miniMessage().deserialize(miniMessage, places);
    }

    /** The name or a line of an item: not in italics. */
    static Component item(String miniMessage) {
        return text(miniMessage).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    static void bar(Player player, Reel reel, int fishColour) {
        boolean pictures = player.hasResourcePack();
        List<ReelBar.Piece> pieces = pictures ? ReelBar.draw(reel, fishColour) : ReelBar.letters(reel, fishColour);
        TextComponent.Builder line = Component.text();
        for (ReelBar.Piece piece : pieces) {
            line.append(Component.text(piece.glyphs(), TextColor.color(piece.colour())));
        }
        if (pictures) {
            line.font(FONT).shadowColor(ShadowColor.none());
        }
        player.sendActionBar(line.build());
    }

    static void title(Player player, String above, String below, int ticks) {
        player.showTitle(Title.title(
                text(above),
                text(below),
                Title.Times.times(Duration.ofMillis(100), Duration.ofMillis(ticks * 50L), Duration.ofMillis(300))));
    }

    /** "1 muszelka", "3 muszelki", "28 muszelek", "1 200 muszelek". */
    static String shells(long count) {
        long last = count % 10;
        boolean teen = count % 100 >= 12 && count % 100 <= 14;
        String word = count == 1 ? "muszelka" : last >= 2 && last <= 4 && !teen ? "muszelki" : "muszelek";
        return Tackle.thousands(count) + " " + word;
    }

    /** About how wide the card is: its longest line in pixels of the font. */
    static int cardWidth(Fish fish) {
        int name = fish.species().label.length() * 7;
        int mutation =
                fish.mutation().map(kind -> (kind.label.length() + 11) * 6).orElse(0);
        return Math.max(128, Math.max(name, mutation));
    }

    /**
     * What stands beside a caught fish.
     *
     * @param worth its price in shells
     * @param strained the rod was too weak for the fish that bit and pulled out a smaller one
     * @param learned the experience it brought
     */
    static Component card(
            Fish fish, boolean first, boolean record, boolean perfect, long worth, boolean strained, int learned) {
        Rarity rarity = fish.species().rarity;
        TextComponent.Builder card = Component.text()
                .append(Component.text(
                        rarity.label.toUpperCase(java.util.Locale.ROOT) + " RYBA", TextColor.color(rarity.colour)))
                .appendNewline()
                .append(Component.text(fish.species().label, TextColor.color(0xFFFFFF), TextDecoration.BOLD))
                .appendNewline()
                .append(Component.text("Waga: ", TextColor.color(0xAEB9C7)))
                .append(Component.text(Fish.weight(fish.kilograms()), TextColor.color(0xFFFFFF)));
        fish.mutation()
                .ifPresent(mutation -> card.appendNewline()
                        .append(Component.text("Mutacja: ", TextColor.color(0xAEB9C7)))
                        .append(Component.text(
                                mutation.label + " ×" + mutation.worth, TextColor.color(mutation.colour))));
        card.appendNewline()
                .append(Component.text("Wartość: ", TextColor.color(0xAEB9C7)))
                .append(Component.text(shells(worth), TextColor.color(0xFFC93C)))
                .appendNewline()
                .append(Component.text("Doświadczenie: ", TextColor.color(0xAEB9C7)))
                .append(Component.text("+" + learned + " XP", TextColor.color(0x7BEB80)));
        if (strained) {
            card.appendNewline().append(Component.text("Za ciężka na tę wędkę:", TextColor.color(0xFF9E4A)));
            card.appendNewline().append(Component.text("wyciągnięto mniejszą", TextColor.color(0xFF9E4A)));
        }
        if (first || record) {
            card.appendNewline()
                    .append(Component.text(
                            first ? "Nowa ryba!" : "Twój rekord wagi!", TextColor.color(first ? 0x6BEB6B : 0xFFC93C)));
        }
        if (perfect) {
            card.appendNewline().append(Component.text("Idealny hol!", TextColor.color(0x8FE9FF)));
        }
        return card.build();
    }
}
