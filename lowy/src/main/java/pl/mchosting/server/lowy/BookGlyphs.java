package pl.mchosting.server.lowy;

import java.util.Locale;
import net.kyori.adventure.key.Key;
import org.bukkit.NamespacedKey;
import org.bukkit.Server;
import org.bukkit.inventory.ItemStack;

/**
 * The title of the book of catches when players have the server resource pack: one character of
 * the font {@code mchosting:ksiega} draws the coloured page of the chosen zone over the right part
 * of the chest (7 slots wide, 5 rows high). Must match {@code book()} in
 * {@code resourcepack/generator.py}.
 */
final class BookGlyphs {

    static final Key FONT = Key.key("mchosting", "ksiega");
    /** The big pixel figure of an animal in the book, or its black shadow before it is caught. */
    static NamespacedKey figure(Species species, boolean shadow) {
        return new NamespacedKey(
                "mchosting", "lowy/ksiega/" + species.name().toLowerCase(Locale.ROOT) + (shadow ? "_cien" : ""));
    }

    /** Normal-size collection artwork for adjacent inventory slots. */
    static ItemStack collectionIcon(Server server, ItemStack item, String name) {
        if (packActive(server)) {
            item.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", "lowy/kolekcja/" + name)));
        }
        return item;
    }

    static void island(Server server, ItemStack item, Zone zone, boolean unlocked, boolean milestone) {
        String suffix = unlocked ? "" : milestone ? "_cel" : "_blokada";
        collectionIcon(server, item, "krainy/" + zone.name().toLowerCase(Locale.ROOT) + suffix);
    }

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
