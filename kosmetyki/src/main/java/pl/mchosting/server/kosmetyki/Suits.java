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

/**
 * The suits games put on players ({@link Outfits}): the parts that hang on the body are item displays which ride the
 * player like a cape does. {@link Wearers} calls this for every player on every tick, seats the parts next to the
 * cosmetics, and puts on the pieces worn in the armour slots.
 */
final class Suits implements Outfits {

    /** A part of a suit and the rider that shows it. */
    private static final class Hung {
        final Outfit.Part part;
        final Rider rider;
        /** Null for a part that was never moved. */
        Outfit.Pose pose;

        Hung(Outfit.Part part) {
            this.part = part;
            rider = new Rider(
                    switch (part.seen()) {
                        case EVERYBODY -> Rider.Eyes.ALL;
                        case OTHERS -> Rider.Eyes.OTHERS;
                        case WEARER -> Rider.Eyes.WEARER;
                    });
        }

        void place(boolean sneaking, int ticks) {
            rider.pose(transformation(pose, sneaking, part.facing()), ticks);
        }
    }

    private static final class Suit {
        final Outfit outfit;
        final List<Hung> hung;
        /** Whether the parts are drawn for a sneaking player. */
        boolean sneaking;

        Suit(Outfit outfit) {
            this.outfit = outfit;
            hung = outfit.parts().stream().map(Hung::new).toList();
        }
    }

    private final Plugin plugin;
    private final Accounts accounts;
    private final TryOns tryOns;
    private final Map<UUID, Suit> suits = new HashMap<>();
    /** The players whose bought cosmetics a game hides, and what they wore then. */
    private final Map<UUID, Map<String, String>> hidden = new HashMap<>();

    Suits(Plugin plugin, Accounts accounts, TryOns tryOns) {
        this.plugin = plugin;
        this.accounts = accounts;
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
        if (suit == null || part >= suit.hung.size()) {
            return;
        }
        Hung one = suit.hung.get(part);
        one.pose = pose;
        if (one.rider.there()) {
            one.place(suit.sneaking, pose.ticks());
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
        if (hide) hidden.put(player, accounts.of(player).equipped());
        else hidden.remove(player);
    }

    @Override
    public boolean boughtHidden(UUID player) {
        Map<String, String> then = hidden.get(player);
        if (then == null) return false;
        if (then.equals(accounts.of(player).equipped())) return true;
        // Whoever puts on something new in the shop wants to see it.
        hidden.remove(player);
        return false;
    }

    @Override
    public boolean wearsBought(UUID player) {
        Cosmetics bought = accounts.of(player);
        return Arrays.stream(Slot.values())
                .anyMatch(slot -> Wearers.wearing(bought, slot).isPresent());
    }

    /** What shows on a player: what they bought and wear, unless a game hides it, and what they are trying on. */
    Cosmetics shown(UUID player, List<Cosmetic> tried) {
        return TryOns.apply(boughtHidden(player) ? Cosmetics.NONE : accounts.of(player), tried);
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
        for (Hung one : suit.hung) {
            Rider rider = one.rider;
            boolean wanted = shown && one.pose != null && !bodyTaken && !(one.part.back() && backTaken);
            if (!wanted || rider.lost(seat)) {
                changed |= rider.remove();
            }
            if (!wanted) {
                continue;
            }
            if (!rider.there()) {
                rider.spawn(seat, one.part.model());
                if (one.part.facing()) {
                    rider.faceEverybody();
                }
                one.place(suit.sneaking, 0);
                changed = true;
            } else if (bent) {
                one.place(suit.sneaking, 2);
            }
            changed |= rider.seenByWearer(plugin, player, false);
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
