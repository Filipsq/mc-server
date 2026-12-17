package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendMenu.*;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

final class LegendsUi {
    static final int EGG = 0, HATCHERY = 1, DUNGEONS = 2, COLOSSEUM = 3, HOME = 4, COMPANIONS = 5;
    static final int[] EGG_BUTTONS = {29, 31, 33};
    static final int HATCHERY_BUTTON = 29, PORTALS_BUTTON = 33;
    static final int[] STATIONS = {9, 10, 11, 12, 14, 15, 16, 17};
    private static final Key FONT = Key.key("mchosting", "legends_ui");
    private static final Key DEFAULT = Key.key("minecraft", "default");

    private LegendsUi() {}

    static Component glyphs(String value) {
        return Component.text(value, NamedTextColor.WHITE).font(FONT);
    }

    static String move(int distance) {
        StringBuilder chars = new StringBuilder();
        int base = distance < 0 ? 0xF801 : 0xF811;
        for (int bit = 0, pixels = Math.abs(distance); pixels > 0; bit++, pixels >>= 1)
            if ((pixels & 1) != 0) chars.append((char) (base + bit));
        return chars.toString();
    }

    static Component title(Player player, int layout, String label) {
        if (!player.hasResourcePack()) return text(label);
        char first = (char) (0xE200 + layout * 4);
        String panel = move(-8)
                + first
                + move(-1)
                + (char) (first + 1)
                + move(-177)
                + (char) (first + 2)
                + move(-1)
                + (char) (first + 3);
        return glyphs(panel + move(-172)).append(text(label).font(DEFAULT));
    }

    static void button(Player player, Inventory view, int topLeft, ItemStack fallback) {
        ItemStack clickable = fallback.clone();
        if (player.hasResourcePack())
            clickable.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", "legendy/empty")));
        for (int offset : new int[] {0, 1, 9, 10}) view.setItem(topLeft + offset, clickable.clone());
    }

    static boolean hits(int slot, int topLeft) {
        return slot == topLeft || slot == topLeft + 1 || slot == topLeft + 9 || slot == topLeft + 10;
    }

    static int hatchCount(int slot) {
        for (int i = 0; i < EGG_BUTTONS.length; i++) {
            if (slot == EGG_BUTTONS[i])
                return switch (i) {
                    case 0 -> 1;
                    case 1 -> 4;
                    default -> 10;
                };
        }
        return 0;
    }

    static Component currency(Player player, int index, String fallback) {
        return player.hasResourcePack()
                ? Component.empty()
                        .font(DEFAULT)
                        .append(glyphs(Character.toString(0xE300 + index)))
                        .append(Component.space().font(DEFAULT))
                : text(fallback);
    }

    static ItemStack back(String name) {
        return arrow("nav_back", "<gold>" + name);
    }

    static ItemStack previous(String name) {
        return arrow("nav_previous", "<aqua>" + name);
    }

    static ItemStack next(String name) {
        return arrow("nav_next", "<aqua>" + name);
    }

    private static ItemStack arrow(String model, String title) {
        ItemStack arrow = item(Material.ARROW, title);
        arrow.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", "legendy/" + model)));
        return arrow;
    }
}
