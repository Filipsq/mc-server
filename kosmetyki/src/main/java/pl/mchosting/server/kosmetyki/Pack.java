package pl.mchosting.server.kosmetyki;

import java.util.Locale;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Server;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;

/**
 * The server resource pack ({@code resourcepack/} in the repository). Its pictures are used only
 * when every player must have the pack, otherwise they would show missing textures.
 */
final class Pack {

    static final String NAMESPACE = "mchosting";

    private Pack() {}

    static boolean active(Server server) {
        String url = server.getResourcePack();
        return url != null && !url.isBlank() && server.isResourcePackRequired();
    }

    /** Window numbers in the font: the first five sections in the order of {@link Slot}, then the saved sets. */
    static final int FIRST_SECTION_WINDOW = 11;

    static final int SETS_WINDOW = 16;

    /** Sections added later have their pictures at the end of the font. */
    static final int HEAD_WINDOW = 28;

    static final int GLOVES_WINDOW = 29;
    static final int BOOTS_WINDOW = 30;

    /** The page with the shops of the game the player is in. */
    static final int GAME_SHOPS_WINDOW = 31;

    /** Window number of a shop section. */
    static int sectionWindow(Slot slot) {
        return switch (slot) {
            case GLOWA -> HEAD_WINDOW;
            case REKAWICE -> GLOVES_WINDOW;
            case BUTY -> BOOTS_WINDOW;
            default -> FIRST_SECTION_WINDOW + slot.ordinal();
        };
    }

    /** A shown-only armour piece whose look is the equipment layer {@code kosmetyki/<name>} of the pack. */
    static ItemStack withLayer(ItemStack stack, String path) {
        stack.editMeta(meta -> {
            var equipment = meta.getEquippable();
            equipment.setModel(new NamespacedKey(NAMESPACE, path));
            meta.setEquippable(equipment);
        });
        return stack;
    }

    /**
     * A shown-only chest item that the game draws as wings on the back: the "wings" layer of the
     * equipment {@code path}. It is an elytra on its last point of durability: the game draws
     * such wings but does not let anyone glide with them, so the wearer's game never tries to.
     */
    static ItemStack withWings(String path) {
        ItemStack stack = ItemStack.of(Material.ELYTRA);
        stack.editMeta(Damageable.class, meta -> {
            meta.setMaxDamage(2);
            meta.setDamage(1);
            var equipment = meta.getEquippable();
            equipment.setSlot(EquipmentSlot.CHEST);
            equipment.setModel(new NamespacedKey(NAMESPACE, path));
            meta.setEquippable(equipment);
        });
        return stack;
    }

    /** The equipment that shows these gloves and these wings together. */
    static String glovesWithWings(Cosmetic gloves, Cosmetic wings) {
        return "kosmetyki/zestaw/" + gloves.name().toLowerCase(Locale.ROOT) + "__"
                + wings.name().toLowerCase(Locale.ROOT);
    }

    /** The menu's title: the window picture with the pack, else the plain {@code fallback}. */
    static Component title(Server server, int window, Component fallback) {
        return active(server)
                ? Component.text(window(window), NamedTextColor.WHITE).font(Key.key(NAMESPACE, "okna"))
                : fallback;
    }

    /**
     * Four characters of the font {@code mchosting:okna} that draw window {@code index} ({@code
     * windows()} in the resource pack generator) over a 6 row chest. The title starts at x=8; each
     * quarter is 88 pixels wide and moves the pen by 89.
     */
    static String window(int index) {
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

    static ItemStack withModel(ItemStack stack, String path) {
        stack.editMeta(meta -> meta.setItemModel(new NamespacedKey(NAMESPACE, path)));
        return stack;
    }
}
