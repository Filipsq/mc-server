package pl.mchosting.server.smecz;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

/** MiniMessage helpers. Player names always come in as {@code Placeholder.unparsed}. */
final class Text {

    private static final MiniMessage MINI = MiniMessage.miniMessage();

    static final String BLUE = "#3d7bff";
    static final String RED = "#ff4a4a";

    private Text() {}

    static Component text(String miniMessage, TagResolver... resolvers) {
        return MINI.deserialize(miniMessage, resolvers);
    }

    /** Item names and lore: not italic like renamed items normally are. */
    static Component item(String miniMessage, TagResolver... resolvers) {
        return MINI.deserialize("<!italic>" + miniMessage, resolvers);
    }

    static String teamColor(int team) {
        return team == Court.BLUE ? BLUE : RED;
    }

    /** "Niebiescy" or "Czerwoni" in the team colour, as MiniMessage. */
    static String teamName(int team) {
        return "<color:" + teamColor(team) + ">" + (team == Court.BLUE ? "Niebiescy" : "Czerwoni") + "</color>";
    }

    /** "Niebieskich" or "Czerwonych": for "Punkt dla ...". */
    static String teamNameOf(int team) {
        return "<color:" + teamColor(team) + ">" + (team == Court.BLUE ? "Niebieskich" : "Czerwonych") + "</color>";
    }
}
