package pl.mchosting.server.smecz;

import java.util.Optional;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

/**
 * Puts the gloves of a player into both of their hands. What a player holds is drawn on the arm by the game itself, in
 * every move of it: a hit, a run, a dive. So the glove and its aura are one model in the hand, and the server never has
 * to guess where a hand is.
 *
 * <p>The other hand always holds the gloves, bought or plain: only then does the game send right clicks into the air.
 * Bought ones also fill every slot of the hotbar that would be empty, so they stay on whichever slot is chosen; only
 * the first one shows its picture there.
 */
final class GloveHands {

    private static final int HOTBAR = 9;

    /**
     * The other hand as a slot of the inventory. Not {@code setItemInOffHand}: clearing an inventory tells the client at
     * once that this slot is empty, and the same gloves put back in the same tick look unchanged to the server, so the
     * client would never hear of them. Setting a slot by its number always tells the client.
     */
    private static final int OTHER_HAND = 40;

    private GloveHands() {}

    /** Dresses the hands; without bought gloves the main hand stays the player's own. */
    static void wear(Server server, Player player, Optional<BallEffect> bought) {
        PlayerInventory inventory = player.getInventory();
        inventory.setItem(OTHER_HAND, otherHand(server, bought));
        // Without the resource pack the player would only hold a piece of leather.
        boolean shown = bought.isPresent() && ShopWindow.packActive(server);
        for (int slot = 0; slot < HOTBAR; slot++) {
            ItemStack there = inventory.getItem(slot);
            if (there != null && !there.isEmpty() && !SmeczItems.is(there, SmeczItems.GLOVES)) {
                continue;
            }
            inventory.setItem(slot, shown ? mainHand(server, bought.get(), slot == 0) : null);
        }
    }

    static ItemStack otherHand(Server server, Optional<BallEffect> bought) {
        String model = bought.map(BallEffect::otherHandModel).orElse(SmeczShop.PLAIN_GLOVES);
        return ShopWindow.withModel(server, SmeczItems.gloves(), model);
    }

    /** @param picture whether the slot shows a picture of the gloves or looks empty */
    static ItemStack mainHand(Server server, BallEffect gloves, boolean picture) {
        ItemStack item = ShopWindow.withModel(server, SmeczItems.gloves(), gloves.mainHandModel(picture));
        if (!picture) {
            item.editMeta(meta -> meta.setHideTooltip(true));
        }
        return item;
    }
}
