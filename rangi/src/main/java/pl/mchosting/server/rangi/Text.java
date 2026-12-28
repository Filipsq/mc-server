package pl.mchosting.server.rangi;

import java.util.Locale;
import net.kyori.adventure.text.Component;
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

    /**
     * The badge of the rank; pointing at it in chat shows what the rank is. Without the resource
     * pack ({@code pack} false) the bold coloured name instead, e.g. a red "ADMIN".
     */
    static Component tag(Rank rank, boolean pack) {
        String tag = pack ? rank.badge() : colored(rank, "<b><label></b>");
        return text(tag, label(rank, true))
                .hoverEvent(text(
                        "<rank><newline><gray><description>",
                        Placeholder.component("rank", name(rank)),
                        Placeholder.unparsed("description", rank.description())));
    }

    /** The rank name in its colour, e.g. a red "Admin". */
    static Component name(Rank rank) {
        return text(colored(rank, "<label>"), label(rank, false));
    }

    /** What goes before the nick above the head and in Tab: the tag and a space, or nothing. */
    static Component prefix(Rank rank, boolean pack) {
        return rank.hasTag() ? Component.textOfChildren(tag(rank, pack), Component.space()) : Component.empty();
    }

    /** The nick in the rank's colour, with the tag before it. */
    static Component nick(Rank rank, String nick, boolean pack) {
        return Component.textOfChildren(
                prefix(rank, pack), text(colored(rank, "<nick>"), Placeholder.unparsed("nick", nick)));
    }

    private static String colored(Rank rank, String content) {
        return "<" + rank.color() + ">" + content + "</" + rank.color() + ">";
    }

    private static TagResolver label(Rank rank, boolean upper) {
        return Placeholder.unparsed("label", upper ? rank.label().toUpperCase(Locale.ROOT) : rank.label());
    }
}
