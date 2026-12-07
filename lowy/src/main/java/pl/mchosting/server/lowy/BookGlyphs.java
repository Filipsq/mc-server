package pl.mchosting.server.lowy;

import net.kyori.adventure.key.Key;
import org.bukkit.Server;

/**
 * The title of the book of catches when players have the server resource pack: one character of
 * the font {@code mchosting:ksiega} draws the coloured page of the chosen zone over the right part
 * of the chest (7 slots wide, 5 rows high). Must match {@code book()} in
 * {@code resourcepack/generator.py}.
 */
final class BookGlyphs {

    static final Key FONT = Key.key("mchosting", "ksiega");
    /** The item model of an animal not caught yet. */
    static final String SILHOUETTE = "lowy/sylwetka";

    private static final char FIRST_PAGE = (char) 0xE100;
    private static final char RIGHT = (char) 0xF811;
    /** The title starts here; the page starts at the third slot column. */
    private static final int TITLE_X = 8;

    private static final int PAGE_X = 43;

    private BookGlyphs() {}

    /** True if the server makes every player download its pack, so the pictures show. */
    static boolean packActive(Server server) {
        String url = server.getResourcePack();
        return url != null && !url.isBlank() && server.isResourcePackRequired();
    }

    static String title(Zone zone) {
        return move(PAGE_X - TITLE_X) + (char) (FIRST_PAGE + zone.ordinal());
    }

    /** Characters that move the pen right by {@code pixels}, at most 511. */
    private static String move(int pixels) {
        StringBuilder out = new StringBuilder();
        int left = pixels;
        for (int bit = 0; left > 0; bit++, left >>= 1) {
            if ((left & 1) != 0) {
                out.append((char) (RIGHT + bit));
            }
        }
        return out.toString();
    }
}
