package pl.mchosting.server.kosmetyki;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ChargedProjectiles;
import io.papermc.paper.datacomponent.item.SwingAnimation;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/** Reads from the server what a player does with their arms, for {@link Motion}. */
final class Limbs {

    private Limbs() {}

    /** An arm swings the way the thing in its hand is swung, faster with haste and slower when tired. */
    static void swing(Motion motion, Player player, EquipmentSlot hand, long now) {
        SwingAnimation animation = player.getInventory().getItem(hand).getData(DataComponentTypes.ATTACK_ANIMATION);
        boolean strikes = animation == null || animation.type() == SwingAnimation.Animation.WHACK;
        int duration = animation == null ? Swing.TICKS : animation.duration();
        int haste =
                Math.max(strength(player, PotionEffectType.HASTE), strength(player, PotionEffectType.CONDUIT_POWER));
        int fatigue = strength(player, PotionEffectType.MINING_FATIGUE);
        motion.swing(
                Hands.side(player, hand) == Hands.Side.RIGHT,
                strikes,
                haste > 0 ? duration - haste : duration + fatigue * 2,
                now);
    }

    /** 0 for a player without this effect. */
    private static int strength(Player player, PotionEffectType type) {
        PotionEffect effect = player.getPotionEffect(type);
        return effect == null ? 0 : effect.getAmplifier() + 1;
    }

    /**
     * What a player does.
     *
     * @param headYaw how far the head is turned from the body to the right
     * @param swinging whether an arm swings
     */
    static Posture.Doing doing(Player player, double headYaw, boolean swinging) {
        boolean mainIsRight = Hands.side(player, EquipmentSlot.HAND) == Hands.Side.RIGHT;
        Posture.Grip main = grip(player, EquipmentSlot.HAND, swinging);
        Posture.Grip other = grip(player, EquipmentSlot.OFF_HAND, swinging);
        return new Posture.Doing(
                Wearers.sneaking(player),
                player.isInsideVehicle(),
                mainIsRight ? main : other,
                mainIsRight ? other : main,
                player.isHandRaised() && raised(player.getActiveItem().getType()),
                headYaw,
                player.getPitch());
    }

    private static Posture.Grip grip(Player player, EquipmentSlot hand, boolean swinging) {
        ItemStack held = player.getInventory().getItem(hand);
        if (held.isEmpty()) {
            return Posture.Grip.EMPTY;
        }
        if (held.getType() == Material.CROSSBOW && !swinging && loaded(held)) {
            return Posture.Grip.AIMS;
        }
        if (!player.isHandRaised() || player.getHandRaised() != hand) {
            return Posture.Grip.HOLDS;
        }
        return switch (held.getType()) {
            case BOW -> Posture.Grip.DRAWS;
            case TRIDENT -> Posture.Grip.THROWS;
            case SPYGLASS -> Posture.Grip.LOOKS_THROUGH;
            default -> Posture.Grip.HOLDS;
        };
    }

    private static boolean loaded(ItemStack crossbow) {
        ChargedProjectiles charge = crossbow.getData(DataComponentTypes.CHARGED_PROJECTILES);
        return charge != null && !charge.projectiles().isEmpty();
    }

    /** Whether the game holds the arms up in a way of their own while such a thing is used. */
    private static boolean raised(Material used) {
        return switch (used) {
            case SHIELD, CROSSBOW, GOAT_HORN, BRUSH -> true;
            default -> false;
        };
    }
}
