package pl.mchosting.server.znajomi;

import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

/** MiniMessage helpers. Nicks and labels must always come in as {@code Placeholder.unparsed}. */
final class Text {

    private static final MiniMessage MINI = MiniMessage.miniMessage();

    private Text() {}

    static Component text(String miniMessage, TagResolver... resolvers) {
        return MINI.deserialize(miniMessage, resolvers);
    }

    /** Item names and lore: same as {@link #text} but never in italics. */
    static Component item(String miniMessage, TagResolver... resolvers) {
        return MINI.deserialize("<!italic>" + miniMessage, resolvers);
    }

    static List<Component> lore(List<String> lines) {
        return lines.stream().map(line -> item("<gray>" + line)).toList();
    }
}
