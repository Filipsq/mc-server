package pl.mchosting.server.kosmetyki;

import java.util.Locale;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

/** MiniMessage helpers. Player names must always come in as {@code Placeholder.unparsed}. */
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

    /** "12 345". */
    static String number(long value) {
        return String.format(Locale.ROOT, "%,d", value).replace(',', ' ');
    }
}
