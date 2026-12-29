package pl.mchosting.server.lowisko;

import java.util.List;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;

/** How far the hands of a player go. */
final class Hands {

    private Hands() {}

    /**
     * Without reach every click is one into the air: no boat, animal or chest between the eyes and the fish takes it.
     *
     * @param why who asks for it, so that nobody gives back what somebody else has taken away
     */
    static void off(Player player, NamespacedKey why) {
        for (AttributeInstance range : ranges(player)) {
            range.removeModifier(why);
            range.addTransientModifier(new AttributeModifier(why, -1, AttributeModifier.Operation.MULTIPLY_SCALAR_1));
        }
    }

    /** The hands reach as far as before. */
    static void on(Player player, NamespacedKey why) {
        ranges(player).forEach(range -> range.removeModifier(why));
    }

    private static List<AttributeInstance> ranges(Player player) {
        return List.of(
                player.getAttribute(Attribute.BLOCK_INTERACTION_RANGE),
                player.getAttribute(Attribute.ENTITY_INTERACTION_RANGE));
    }
}
