package pl.mchosting.server.znajomi;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Server;

/**
 * Titles of the friends menus with the server resource pack: a dark 6 row window with a coloured
 * header over the title line and row 0 (left empty by the menus). Window numbers match {@code
 * WINDOWS} in {@code resourcepack/generator.py}.
 */
final class FriendWindows {

    static final int LIST = 17;
    static final int REQUESTS = 18;
    static final int INVITE = 19;
    static final int REMOVE = 20;

    private static final Key FONT = Key.key("mchosting", "okna");

    private FriendWindows() {}

    /** The window picture when every player must have the pack, else the plain {@code fallback}. */
    static Component title(Server server, int window, Component fallback) {
        String url = server.getResourcePack();
        boolean pack = url != null && !url.isBlank() && server.isResourcePackRequired();
        return pack ? Component.text(glyphs(window), NamedTextColor.WHITE).font(FONT) : fallback;
    }

    /** Four characters of the font: the title starts at x=8, each quarter moves the pen by 89. */
    static String glyphs(int index) {
        char first = (char) (0xE200 + 4 * index);
        return left(8)
                + first
                + left(1)
                + (char) (first + 1)
                + left(2 * 89 - 1)
                + (char) (first + 2)
                + left(1)
                + (char) (first + 3);
    }

    private static String left(int pixels) {
        StringBuilder out = new StringBuilder();
        int rest = pixels;
        for (int bit = 0; rest > 0; bit++, rest >>= 1) {
            if ((rest & 1) != 0) {
                out.append((char) (0xF801 + bit));
            }
        }
        return out.toString();
    }
}
