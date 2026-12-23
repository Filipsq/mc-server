package pl.mchosting.server.smecz;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.NamespacedKey;
import org.bukkit.Server;
import org.bukkit.inventory.ItemStack;

/**
 * Pictures of the server resource pack for Smecz!: the shop window (font {@code mchosting:okna},
 * entry {@code smecz_sklep} of {@code WINDOWS} in {@code resourcepack/generator.py}) and item
 * models. Without the pack everything stays plain Minecraft.
 */
final class ShopWindow {

    /** Place of {@code smecz_sklep} in {@code WINDOWS} of the generator. */
    private static final int SHOP_INDEX = 23;

    private static final int MATCH_INDEX = 27;

    private static final Key FONT = Key.key("mchosting", "okna");
    private static final char FIRST = (char) 0xE200;
    private static final char LEFT = (char) 0xF801;
    private static final int TITLE_X = 8;
    /** Each quarter is 88 pixels wide and moves the pen by 89; two side by side. */
    private static final int ROW_ADVANCE = 2 * 89 - 1;

    private ShopWindow() {}

    /** Is the server resource pack required, so its pictures show for everyone? */
    static boolean packActive(Server server) {
        String url = server.getResourcePack();
        return url != null && !url.isBlank() && server.isResourcePackRequired();
    }

    /** The shop's title: the window picture with the pack, else {@code fallback} (MiniMessage). */
    static Component title(Server server, String fallback) {
        return title(server, fallback, SHOP_INDEX);
    }

    static Component matchTitle(Server server) {
        return title(server, "<dark_gray>Smecz! • wybierz mecz", MATCH_INDEX);
    }

    private static Component title(Server server, String fallback, int index) {
        if (!packActive(server)) {
            return Text.text(fallback);
        }
        char first = (char) (FIRST + 4 * index);
        String glyphs = left(TITLE_X)
                + first
                + left(1)
                + (char) (first + 1)
                + left(ROW_ADVANCE)
                + (char) (first + 2)
                + left(1)
                + (char) (first + 3);
        return Component.text(glyphs, NamedTextColor.WHITE).font(FONT);
    }

    /** Gives {@code item} our picture {@code mchosting:<model>} when the pack is on. */
    static ItemStack withModel(Server server, ItemStack item, String model) {
        if (packActive(server)) {
            item.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", model)));
        }
        return item;
    }

    /** The open door of every button that goes back or leaves; a cross only closes a window. */
    static ItemStack door(Server server, ItemStack item) {
        return withModel(server, item, "gui/back");
    }

    /** Characters that move the pen left by {@code pixels}, at most 511. */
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
}
