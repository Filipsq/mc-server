package pl.mchosting.server.kosmetyki;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.components.EquippableComponent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import pl.mchosting.server.api.Outfit;
import pl.mchosting.server.api.Outfits;

/**
 * The items that carry worn headwear, gloves, boots and wings, and the pieces of suits: real items in the player's
 * armour slots, marked as ours and locked there by {@link Wearers}.
 *
 * <p>They are real on purpose. Items only shown with packets make the player's game disagree with
 * the server about the inventory, and anything that compares the two (an anticheat does, twice a
 * second) sends the real inventory again and wipes them. With real items both sides agree, and
 * the game shows them to everyone by itself.
 *
 * <p>They are paper, so they give no armour, and only look like something through the resource
 * pack: an item model on the head, an equipment layer on the arms, the feet or the back.
 */
final class WornItems {

    private final NamespacedKey mark;

    WornItems(Plugin plugin) {
        this.mark = new NamespacedKey(plugin, "worn");
    }

    /** Whether the stack is one of ours. */
    boolean is(ItemStack stack) {
        return stack != null
                && !stack.isEmpty()
                && stack.getPersistentDataContainer().has(mark, PersistentDataType.BYTE);
    }

    /**
     * The item for a slot: headwear, gloves or boots, or (in the chest slot) wings with or without
     * gloves. Wings are drawn by the game where an elytra would be, which needs the glider
     * component; the item sits on its last point of durability, and such an item cannot glide.
     */
    ItemStack item(Cosmetic cosmetic, Cosmetic wings) {
        Cosmetic named = wings != null ? wings : cosmetic;
        ItemStack stack = ItemStack.of(Material.PAPER);
        stack.editMeta(Damageable.class, meta -> {
            meta.setItemModel(new NamespacedKey(Pack.NAMESPACE, named.model()));
            meta.customName(Text.item(named.fancyName()));
            meta.getPersistentDataContainer().set(mark, PersistentDataType.BYTE, (byte) 1);
            meta.setMaxStackSize(1);
            if (named.slot() != Slot.GLOWA) {
                String layer =
                        wings == null || cosmetic == null ? named.model() : Pack.glovesWithWings(cosmetic, wings);
                EquipmentSlot slot = named.slot() == Slot.BUTY ? EquipmentSlot.FEET : EquipmentSlot.CHEST;
                meta.setEquippable(worn(meta.getEquippable(), slot, layer));
            }
            if (wings != null) {
                meta.setGlider(true);
                meta.setMaxDamage(2);
                meta.setDamage(1);
            }
        });
        return stack;
    }

    /** The item for a piece of a suit ({@link Outfits}); with a layer the game wraps it around the body. */
    ItemStack item(Outfit.Piece piece, EquipmentSlot slot) {
        ItemStack stack = ItemStack.of(Material.PAPER);
        stack.editMeta(meta -> {
            meta.setItemModel(new NamespacedKey(Pack.NAMESPACE, piece.model()));
            meta.customName(Text.item(piece.name()));
            meta.lore(piece.lines().stream().map(Text::item).toList());
            meta.getPersistentDataContainer().set(mark, PersistentDataType.BYTE, (byte) 1);
            meta.setMaxStackSize(1);
            if (piece.layer() != null) {
                meta.setEquippable(worn(meta.getEquippable(), slot, piece.layer()));
            }
        });
        return stack;
    }

    private static EquippableComponent worn(EquippableComponent equipment, EquipmentSlot slot, String layer) {
        equipment.setSlot(slot);
        equipment.setModel(new NamespacedKey(Pack.NAMESPACE, layer));
        equipment.setDamageOnHurt(false);
        equipment.setSwappable(false);
        equipment.setDispensable(false);
        return equipment;
    }

    /**
     * Takes our items out of everywhere they do not belong: the hotbar, the backpack, the off
     * hand and the cursor, and with {@code armour} also the armour slots (when the player leaves).
     */
    void sweep(Player player, boolean armour) {
        PlayerInventory inventory = player.getInventory();
        ItemStack[] storage = inventory.getStorageContents();
        for (int i = 0; i < storage.length; i++) {
            if (is(storage[i])) {
                inventory.setItem(i, null);
            }
        }
        if (is(inventory.getItemInOffHand())) {
            inventory.setItemInOffHand(null);
        }
        if (is(player.getItemOnCursor())) {
            player.setItemOnCursor(null);
        }
        if (armour) {
            for (EquipmentSlot slot :
                    new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
                    }) {
                if (is(inventory.getItem(slot))) {
                    inventory.setItem(slot, null);
                }
            }
        }
    }
}
