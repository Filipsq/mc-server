package pl.mchosting.server.uwagi;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

/** MiniMessage helper. What players write must always come in as placeholders. */
final class Text {

    private static final MiniMessage MINI = MiniMessage.miniMessage();

    private Text() {}

    static Component text(String miniMessage, TagResolver... resolvers) {
        return MINI.deserialize(miniMessage, resolvers);
    }
}
