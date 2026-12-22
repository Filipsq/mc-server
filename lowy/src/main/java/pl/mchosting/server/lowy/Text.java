package pl.mchosting.server.lowy;

import java.math.BigInteger;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

/** MiniMessage helpers. Player names and typed text must always come in as {@code Placeholder.unparsed}. */
final class Text {

    private static final MiniMessage MINI = MiniMessage.miniMessage();

    private Text() {}

    static Component text(String miniMessage, TagResolver... resolvers) {
        return MINI.deserialize(miniMessage, resolvers);
    }

    /** Item names and lore: not italic like renamed items normally are. */
    static Component item(String miniMessage, TagResolver... resolvers) {
        return MINI.deserialize("<!italic>" + miniMessage, resolvers);
    }

    /**
     * Plain text in a colour ({@code #rrggbb} or {@link Colors#RAINBOW}), as MiniMessage. The text must
     * be our own, never a player's.
     */
    static String paint(String color, String text) {
        if (Colors.RAINBOW.equals(color)) {
            return "<rainbow>" + text + "</rainbow>";
        }
        return "<color:" + color + ">" + text + "</color>";
    }

    /** Coins with the coin sign, ready for MiniMessage. */
    static String coins(long amount) {
        return coins(BigInteger.valueOf(amount));
    }

    static String coins(BigInteger amount) {
        return "<gold>" + Money.format(amount) + " ⛁</gold>";
    }

    /** A plain number with spaces between thousands: "12 345". */
    static String number(long value) {
        return String.format(java.util.Locale.ROOT, "%,d", value).replace(',', ' ');
    }

    /** The form of an adjective for several animals: "Wielka" gives "Wielkie", "Złota" gives "Złote". */
    static String plural(String feminine) {
        String stem = feminine.substring(0, feminine.length() - 1);
        return stem + (stem.endsWith("k") || stem.endsWith("g") ? "ie" : "e");
    }

    /** {@link #number} up to a million, then short: "302 600", "71,8 mln". */
    static String compact(long value) {
        return value < 1_000_000 ? number(value) : Money.format(value);
    }
}
