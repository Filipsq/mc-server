package pl.mchosting.server.rangi;

import java.util.Locale;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

/** MiniMessage helpers. Nicks and chat messages must always come in as placeholders. */
final class Text {

    private static final MiniMessage MINI = MiniMessage.miniMessage();

    private Text() {}

    static Component text(String miniMessage, TagResolver... resolvers) {
        return MINI.deserialize(miniMessage, resolvers);
    }

    /** The bold coloured rank name, e.g. a red bold "ADMIN". */
    static Component tag(Rank rank) {
        return text("<" + rank.color() + "><b><label></b></" + rank.color() + ">", label(rank, true));
    }

    /** The rank name in its colour, e.g. a red "Admin". */
    static Component name(Rank rank) {
        return text("<" + rank.color() + "><label></" + rank.color() + ">", label(rank, false));
    }

    /** What goes before the nick above the head and in Tab: the tag and a space, or nothing. */
    static Component prefix(Rank rank) {
        return rank.hasTag() ? tag(rank).append(Component.space()) : Component.empty();
    }

    /** The nick in the rank's colour, with the tag before it. */
    static Component nick(Rank rank, String nick) {
        return prefix(rank)
                .append(text(
                        "<" + rank.color() + "><nick></" + rank.color() + ">", Placeholder.unparsed("nick", nick)));
    }

    /** The colour of the nick above the head. */
    static NamedTextColor teamColor(Rank rank) {
        NamedTextColor color = NamedTextColor.NAMES.value(rank.color());
        return color == null ? NamedTextColor.WHITE : color;
    }

    private static TagResolver label(Rank rank, boolean upper) {
        return Placeholder.unparsed("label", upper ? rank.label().toUpperCase(Locale.ROOT) : rank.label());
    }
}
