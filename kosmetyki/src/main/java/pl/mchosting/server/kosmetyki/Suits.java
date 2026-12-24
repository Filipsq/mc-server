package pl.mchosting.server.kosmetyki;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import pl.mchosting.server.api.Cosmetics;
import pl.mchosting.server.api.Outfit;
import pl.mchosting.server.api.Outfits;
import pl.mchosting.server.api.PlayerProfile;
import pl.mchosting.server.api.ProfileService;

/**
 * The suits games put on players ({@link Outfits}): the parts that hang on the body are item displays which ride the
 * player like a cape does. {@link Wearers} calls this for every player on every tick, seats the parts next to the
 * cosmetics, and puts on the pieces worn in the armour slots.
 */
final class Suits implements Outfits {

    /** A rider that shows one part of a suit. */
    private record Hung(int part, String model, Rider rider) {}

    private static final class Suit {
        final Outfit outfit;
        final List<Hung> hung = new ArrayList<>();
        final Outfit.Pose[] poses;
        /** Whether the parts are drawn for a sneaking player. */
        boolean sneaking;
        /** Whether the wearer does not see their back now (see {@link AuraPattern#hideSuitBack}). */
        boolean aside;

        Suit(Outfit outfit) {
            this.outfit = outfit;
            poses = new Outfit.Pose[outfit.parts().size()];
            for (int i = 0; i < poses.length; i++) {
                Outfit.Part part = outfit.parts().get(i);
                if (part.own() == null) {
                    hung.add(new Hung(i, part.model(), new Rider(Rider.Eyes.ALL)));
                } else {
                    hung.add(new Hung(i, part.model(), new Rider(Rider.Eyes.OTHERS)));
                    hung.add(new Hung(i, part.own(), new Rider(Rider.Eyes.WEARER)));
                }
            }
        }

        Outfit.Part part(Hung one) {
            return outfit.parts().get(one.part);
        }
    }

    private final Plugin plugin;
    private final ProfileService profiles;
    private final TryOns tryOns;
    private final Map<UUID, Suit> suits = new HashMap<>();
    /** The players whose bought cosmetics a game hides, and what they wore then. */
    private final Map<UUID, Map<String, String>> hidden = new HashMap<>();

    Suits(Plugin plugin, ProfileService profiles, TryOns tryOns) {
        this.plugin = plugin;
        this.profiles = profiles;
        this.tryOns = tryOns;
    }

    @Override
    public void wear(UUID player, Outfit outfit) {
        if (outfit.equals(outfit(player))) {
            return;
        }
        takeOff(player);
        if (!outfit.equals(Outfit.NONE)) {
            suits.put(player, new Suit(outfit));
        }
    }

    @Override
    public void move(UUID player, int part, Outfit.Pose pose) {
        Suit suit = suits.get(player);
        if (suit == null || part >= suit.poses.length) {
            return;
        }
        suit.poses[part] = pose;
        for (Hung one : suit.hung) {
            if (one.part == part && one.rider.there()) {
                place(suit, one, pose.ticks());
            }
        }
    }

    @Override
    public Optional<String> gloves(UUID player) {
        return shown(player, Slot.REKAWICE).map(Cosmetic::model);
    }

    @Override
    public boolean armour(UUID player) {
        return shown(player, Slot.ZBROJA).isPresent();
    }

    private Optional<Cosmetic> shown(UUID player, Slot slot) {
        return Wearers.wearing(shown(player, tryOns.current(player, System.currentTimeMillis())), slot);
    }

    @Override
    public void hideBought(UUID player, boolean hide) {
        if (hide) hidden.put(player, bought(player).equipped());
        else hidden.remove(player);
    }

    @Override
    public boolean boughtHidden(UUID player) {
        Map<String, String> then = hidden.get(player);
        if (then == null) return false;
        if (then.equals(bought(player).equipped())) return true;
        // Whoever puts on something new in the shop wants to see it.
        hidden.remove(player);
        return false;
    }

    @Override
    public boolean wearsBought(UUID player) {
        Cosmetics bought = bought(player);
        return Arrays.stream(Slot.values())
                .anyMatch(slot -> Wearers.wearing(bought, slot).isPresent());
    }

    /** What shows on a player: what they bought and wear, unless a game hides it, and what they are trying on. */
    Cosmetics shown(UUID player, Optional<Cosmetic> tried) {
        return TryOns.apply(boughtHidden(player) ? Cosmetics.NONE : bought(player), tried);
    }

    private Cosmetics bought(UUID player) {
        return profiles.profile(player).map(PlayerProfile::cosmetics).orElse(Cosmetics.NONE);
    }

    /** What a player wears, {@link Outfit#NONE} when no game dressed them. */
    Outfit outfit(UUID player) {
        Suit suit = suits.get(player);
        return suit == null ? Outfit.NONE : suit.outfit;
    }

    /**
     * Shows, turns and hides the parts of a player's suit.
     *
     * @param shown false for a player whose body is not seen or not upright
     * @param backTaken whether a cosmetic hangs on the back
     * @param bodyTaken whether bought armour covers the body
     * @param yaw which way the body faces
     * @return true when other parts ride the player than a tick ago, or the wearer sees others
     */
    boolean update(Player player, boolean shown, boolean backTaken, boolean bodyTaken, float yaw, long tick) {
        Suit suit = suits.get(player.getUniqueId());
        if (suit == null) {
            return false;
        }
        boolean changed = false;
        Location seat = Wearers.seat(player, yaw);
        boolean bent = Wearers.sneaking(player) != suit.sneaking;
        suit.sneaking = Wearers.sneaking(player);
        suit.aside =
                AuraPattern.hideSuitBack(suit.aside, player.getPitch(), AuraPattern.turnBetween(yaw, player.getYaw()));
        for (Hung one : suit.hung) {
            Rider rider = one.rider;
            boolean back = suit.part(one).back();
            boolean wanted = shown && suit.poses[one.part] != null && !bodyTaken && !(back && backTaken);
            if (!wanted || rider.lost(seat)) {
                changed |= rider.remove();
            }
            if (!wanted) {
                continue;
            }
            if (!rider.there()) {
                rider.spawn(seat, one.model);
                if (suit.part(one).facing()) {
                    rider.faceEverybody();
                }
                place(suit, one, 0);
                changed = true;
            } else if (bent) {
                place(suit, one, 2);
            }
            changed |= rider.seenByWearer(plugin, player, back && suit.aside);
            rider.follow(seat, tick);
        }
        return changed;
    }

    /** The parts that ride a player now, for everybody who may see them. */
    List<Entity> riders(UUID player) {
        Suit suit = suits.get(player);
        List<Entity> riders = new ArrayList<>();
        if (suit != null) {
            for (Hung one : suit.hung) {
                if (one.rider.there()) {
                    riders.add(one.rider.display());
                }
            }
        }
        return riders;
    }

    /** The game that dressed the player will dress them again when they are back. */
    void forget(UUID player) {
        takeOff(player);
        hidden.remove(player);
    }

    void clear() {
        suits.values().forEach(Suits::remove);
        suits.clear();
        hidden.clear();
    }

    private void takeOff(UUID player) {
        Suit suit = suits.remove(player);
        if (suit != null) {
            remove(suit);
        }
    }

    private static void remove(Suit suit) {
        suit.hung.forEach(one -> one.rider.remove());
    }

    private static void place(Suit suit, Hung one, int ticks) {
        one.rider.pose(
                transformation(
                        suit.poses[one.part], suit.sneaking, suit.part(one).facing()),
                ticks);
    }

    /** The pose of a part as a display on top of the player has it. */
    static Transformation transformation(Outfit.Pose pose, boolean sneaking, boolean facing) {
        Quaternionf turn = new Quaternionf()
                .rotateX((float) pose.turnX())
                .rotateY((float) pose.turnY())
                .rotateZ((float) pose.turnZ());
        Vector3f at = new Vector3f((float) pose.x(), (float) pose.y(), (float) pose.z());
        return GearPose.place(
                turn, at, (float) pose.size(), sneaking, facing ? GearPose.Sneak.SINKS : GearPose.Sneak.LEANS);
    }
}
