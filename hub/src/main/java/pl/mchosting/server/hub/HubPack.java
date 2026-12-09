package pl.mchosting.server.hub;

import net.kyori.adventure.key.Key;
import org.bukkit.Server;

/**
 * The server resource pack ({@code resourcepack/} in the repository): menus and items use its
 * pictures only when every player must have it, otherwise they would show missing textures.
 */
final class HubPack {

    /** Namespace of everything in the pack. */
    static final String NAMESPACE = "mchosting";

    /** Font of the window backgrounds ({@code windows()} in the generator); the profile is window 10. */
    static final Key WINDOWS = Key.key(NAMESPACE, "okna");

    static final int PROFILE_WINDOW = 10;

    private static final char FIRST_WINDOW = (char) 0xE200;
    private static final char LEFT = (char) 0xF801;

    private HubPack() {}

    /**
     * Four characters of {@link #WINDOWS} that draw window {@code index} over a 6 row chest: the
     * title starts at x=8, each quarter is 88 pixels wide and moves the pen by 89.
     */
    static String window(int index) {
        char first = (char) (FIRST_WINDOW + 4 * index);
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
                out.append((char) (LEFT + bit));
            }
        }
        return out.toString();
    }

    /** True if server.properties sends a resource pack that players must accept. */
    static boolean active(Server server) {
        String url = server.getResourcePack();
        return url != null && !url.isBlank() && server.isResourcePackRequired();
    }
}
