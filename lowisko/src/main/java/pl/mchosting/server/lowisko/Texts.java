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

    /** One letter that is larger than any screen, from resourcepack/legendy_loading.py: the games share it. */
    private static final Key SHEET = Key.key("mchosting", "legendy_loading");

    /** For capital and small letters, "Ł" and "ł". */
    static final Locale POLISH = Locale.forLanguageTag("pl");

    /** Pixels across a screen of 1920 when the game picks the size of its letters, less a little at both sides. */
    static final int SCREEN = 460;

    /** The same of the window the game starts in. Whatever has bold letters fits there too: without them it is shorter. */
    private static final int WINDOW = 427;

    /** A title is so many times as big as the words in the chat, and the words below it are so. */
    private static final int TITLE = 4;

    private static final int BELOW = 2;

    private Texts() {}

    /** Only for our own words, never for what a player typed. */
    static Component text(String miniMessage) {
        return miniMessage().deserialize(miniMessage);
    }

    /** With places for what a player typed, like a name. */
    static Component text(String miniMessage, TagResolver... places) {
        return miniMessage().deserialize(miniMessage, places);
    }

    /** The name or a line of an item: not in italics; with places for what a player typed. */
    static Component item(String miniMessage, TagResolver... places) {
        return text(miniMessage, places).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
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

    /** Words in the middle of the screen. The big ones are bold only if they still fit. */
    static void title(Player player, String above, String below, int ticks) {
        boolean bold = fits(miniMessage().stripTags(above), true);
        player.showTitle(Title.title(
                text(bold ? above : above.replace("<b>", "").replace("</b>", "")),
                text(below),
                Title.Times.times(Duration.ofMillis(100), Duration.ofMillis(ticks * 50L), Duration.ofMillis(300))));
    }

    /** Pictures and words that lie around the middle of the screen, in the smaller line of a title. */
    static Component painted(List<TussleBar.Layer> layers) {
        TextComponent.Builder line = Component.text();
        for (TussleBar.Layer layer : layers) {
            TextComponent.Builder part = Component.text().font(Key.key("mchosting", layer.font()));
            for (ReelBar.Piece piece : layer.pieces()) {
                part.append(Component.text(piece.glyphs(), TextColor.color(piece.colour())));
            }
            line.append(part);
        }
        return line.shadowColor(ShadowColor.none()).build();
    }

    /**
     * Hides the whole world from a player behind one colour, with a few words before it.
     *
     * @param in ticks in which it comes, stays and goes
     */
    static void curtain(Player player, int colour, String words, int in, int stay, int out) {
        Component sheet = player.hasResourcePack()
                ? Component.text("\uE000", TextColor.color(colour)).font(SHEET).shadowColor(ShadowColor.none())
                : Component.empty();
        player.showTitle(Title.title(
                sheet,
                text(words),
                Title.Times.times(
                        Duration.ofMillis(in * 50L), Duration.ofMillis(stay * 50L), Duration.ofMillis(out * 50L))));
    }

    /** Whether a common screen shows a whole title. */
    static boolean fits(String title, boolean bold) {
        return width(title, bold) * TITLE <= (bold ? WINDOW : SCREEN);
    }

    /** Pixels that a title and the words below it take across the screen. */
    static int across(String above, String below) {
        return Math.max(width(text(above)) * TITLE, width(text(below)) * BELOW);
    }

    /** Pixels of a line in the letters of the game, as big as in the chat; measured in the game itself. */
    static int width(String words, boolean bold) {
        return words.chars()
                .map(letter -> (bold ? 1 : 0)
                        + switch (letter) {
                            case 'i', '!', '.', ',', ':', ';', '|', '\'' -> 2;
                            case 'l', '`' -> 3;
                            case 'I', 't', '[', ']', '(', ')', '"', '*', ' ' -> 4;
                            case 'f', 'k', 'ł', '<', '>', '●' -> 5;
                            case 'Ł' -> 7;
                            case '★', '⚓' -> 8;
                            case '⬆', '⬈', '➡', '⬊', '⬇', '⬋', '⬅', '⬉' -> 9;
                            default -> 6;
                        })
                .sum();
    }

    /** The same for a line with parts of its own. */
    static int width(Component line) {
        return width(line, TextDecoration.State.FALSE);
    }

    private static int width(Component part, TextDecoration.State around) {
        TextDecoration.State own = part.decoration(TextDecoration.BOLD);
        TextDecoration.State bold = own == TextDecoration.State.NOT_SET ? around : own;
        int wide = part instanceof TextComponent words ? width(words.content(), bold == TextDecoration.State.TRUE) : 0;
        for (Component child : part.children()) {
            wide += width(child, bold);
        }
        return wide;
    }

    /** Words above the hotbar, and beside the hotbar how fast the boat goes. */
    static Component clock(Component words, Dial dial) {
        TextComponent.Builder pictures = Component.text()
                .font(Key.key("mchosting", Dial.FONT))
                .shadowColor(ShadowColor.none())
                .decoration(TextDecoration.BOLD, false);
        for (ReelBar.Piece piece : dial.behind(width(words))) {
            pictures.append(Component.text(piece.glyphs(), TextColor.color(piece.colour())));
        }
        return Component.text().append(words).append(pictures).build();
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
