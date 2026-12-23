package pl.mchosting.server.lowy;

import java.util.Locale;
import net.kyori.adventure.key.Key;
import org.bukkit.NamespacedKey;
import org.bukkit.Server;
import org.bukkit.inventory.ItemStack;

/** Two 88-pixel halves per page, followed by the index. See generator.py. */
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

    /** The open door of every button that goes back or leaves; a cross only closes a window. */
    static ItemStack door(Server server, ItemStack item) {
        if (packActive(server)) {
            item.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", "gui/back")));
        }
        return item;
    }

    static void island(Server server, ItemStack item, Zone zone, boolean unlocked, boolean milestone) {
        String suffix = unlocked ? "" : milestone ? "_cel" : "_blokada";
        collectionIcon(server, item, "krainy/" + zone.name().toLowerCase(Locale.ROOT) + suffix);
    }

    private static final char FIRST_PAGE = (char) 0xE100;
    private static final char LEFT = (char) 0xF801;

    private BookGlyphs() {}

    /** True if the server makes every player download its pack, so the pictures show. */
    static boolean packActive(Server server) {
        String url = server.getResourcePack();
        return url != null && !url.isBlank() && server.isResourcePackRequired();
    }

    static String title(int page) {
        char first = (char) (FIRST_PAGE + 2 * page);
        // Chest title begins at x=8. Undo the one-pixel advance between halves.
        return "" + (char) (LEFT + 3) + first + LEFT + (char) (first + 1);
    }
}
