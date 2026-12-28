package pl.mchosting.server.lowisko;

import static net.kyori.adventure.text.minimessage.MiniMessage.miniMessage;

import java.time.Duration;
import java.util.List;
import java.util.Locale;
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

    /** For capital and small letters, "Ł" and "ł". */
    static final Locale POLISH = Locale.forLanguageTag("pl");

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

    /** "1,35" for 135 percent, "2" for 200. */
    static String times(int percent) {
        String times = percent / 100 + "," + String.format(Locale.ROOT, "%02d", percent % 100);
        return times.replaceAll(",?0+$", "");
    }

    /** "1 muszelka", "3 muszelki", "28 muszelek", "1 200 muszelek". */
    static String shells(long count) {
        long last = count % 10;
        boolean teen = count % 100 >= 12 && count % 100 <= 14;
        String word = count == 1 ? "muszelka" : last >= 2 && last <= 4 && !teen ? "muszelki" : "muszelek";
        return Tackle.thousands(count) + " " + word;
    }
}
