package pl.mchosting.server.kosmetyki;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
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

    /** Blocks in one pixel of a player's skin. */
    static final float PIXEL = 0.9375f / 16;

    /** Height of the neck in pixels; a sneaking player's body leans forward around it and sinks. */
    private static final float NECK = 24;

    private static final float LEAN = 0.5f;
    private static final float SINK = 3.2f;
    private static final float SINK_ALL = 0.125f;

    /** Further than this from its player, or this long after the last time, a part's own place is brought up to date. */
    private static final double STRAY = 2;

    private static final int REFRESH = 20;

    /** Degrees the body has to turn before the parts are turned after it. */
    private static final float TURN = 0.4f;

    /** Who sees a display. */
    private enum Eyes {
        ALL,
        /** Everybody but the wearer, who has a display of their own. */
        OTHERS,
        WEARER
    }

    private static final class Hung {
        final int part;
        final String model;
        final Eyes eyes;
        ItemDisplay display;

        Hung(int part, String model, Eyes eyes) {
            this.part = part;
            this.model = model;
            this.eyes = eyes;
        }
    }

    private static final class Suit {
        final Outfit outfit;
        final List<Hung> hung = new ArrayList<>();
        final Outfit.Pose[] poses;
        /** Whether the parts are drawn for a sneaking player. */
        boolean sneaking;
        /** Whether the wearer does not see their back now (see {@link AuraPattern#hideSuitBack}). */
        boolean aside;

        float yaw;
        Location at;

        Suit(Outfit outfit) {
            this.outfit = outfit;
            poses = new Outfit.Pose[outfit.parts().size()];
            for (int i = 0; i < poses.length; i++) {
                Outfit.Part part = outfit.parts().get(i);
                if (part.own() == null) {
                    hung.add(new Hung(i, part.model(), Eyes.ALL));
                } else {
                    hung.add(new Hung(i, part.model(), Eyes.OTHERS));
                    hung.add(new Hung(i, part.own(), Eyes.WEARER));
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
            if (one.part == part && one.display != null) {
                place(suit, one, pose.ticks());
            }
        }
    }

    @Override
    public Optional<String> gloves(UUID player) {
        Cosmetics cosmetics = shown(player, tryOns.current(player, System.currentTimeMillis()));
        return Wearers.wearing(cosmetics, Slot.REKAWICE).map(Cosmetic::model);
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
     * @param yaw which way the body faces
     * @return true when other parts ride the player than a tick ago, or the wearer sees others
     */
    boolean update(Player player, boolean shown, boolean backTaken, float yaw, long tick) {
        Suit suit = suits.get(player.getUniqueId());
        if (suit == null) {
            return false;
        }
        boolean changed = false;
        Location seat = Wearers.seat(player, yaw);
        boolean bent = player.isSneaking() != suit.sneaking;
        suit.sneaking = player.isSneaking();
        suit.aside =
                AuraPattern.hideSuitBack(suit.aside, player.getPitch(), AuraPattern.turnBetween(yaw, player.getYaw()));
        for (Hung one : suit.hung) {
            boolean wanted =
                    shown && suit.poses[one.part] != null && !(suit.part(one).back() && backTaken);
            if (one.display != null && (!wanted || !Wearers.fits(one.display, seat))) {
                one.display.remove();
                one.display = null;
                changed = true;
            }
            if (wanted && one.display == null) {
                one.display = spawn(seat, one, suit.part(one).facing());
                place(suit, one, 0);
                changed = true;
            } else if (wanted && bent) {
                place(suit, one, 2);
            }
            // Asked on every tick, because the server forgets it once the chunk around the player was away for a
            // moment.
            if (one.display != null) {
                boolean seen = one.eyes != Eyes.OTHERS && !(suit.part(one).back() && suit.aside);
                if (seen != player.canSee(one.display)) {
                    if (seen) player.showEntity(plugin, one.display);
                    else player.hideEntity(plugin, one.display);
                    changed = true;
                }
            }
        }
        // The player's own game moves what rides them: the server only has to keep the parts near and turned.
        boolean stray = suit.at == null
                || !suit.at.getWorld().equals(seat.getWorld())
                || suit.at.distanceSquared(seat) > STRAY * STRAY
                || tick % REFRESH == 0 && suit.at.distanceSquared(seat) > 0;
        boolean turned = Math.abs(AuraPattern.turnBetween(suit.yaw, yaw)) > TURN;
        if (stray || turned) {
            suit.yaw = yaw;
            if (stray) {
                suit.at = seat;
            }
            for (Hung one : suit.hung) {
                if (one.display == null) {
                    continue;
                }
                if (stray) one.display.teleport(seat);
                else one.display.setRotation(yaw, 0);
            }
        }
        return changed;
    }

    /** The parts that ride a player now, for everybody who may see them. */
    List<Entity> riders(UUID player) {
        Suit suit = suits.get(player);
        List<Entity> riders = new ArrayList<>();
        if (suit != null) {
            for (Hung one : suit.hung) {
                if (one.display != null) {
                    riders.add(one.display);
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
        for (Hung one : suit.hung) {
            if (one.display != null) {
                one.display.remove();
                one.display = null;
            }
        }
    }

    private static ItemDisplay spawn(Location seat, Hung one, boolean facing) {
        ItemDisplay display = Wearers.display(
                seat, Pack.withModel(ItemStack.of(Material.PAPER), one.model), 1, one.eyes != Eyes.WEARER);
        display.setTeleportDuration(1);
        if (facing) {
            display.setBillboard(Display.Billboard.VERTICAL);
        }
        return display;
    }

    private static void place(Suit suit, Hung one, int ticks) {
        one.display.setInterpolationDelay(0);
        one.display.setInterpolationDuration(ticks);
        one.display.setTransformation(transformation(
                suit.poses[one.part], suit.sneaking, suit.part(one).facing()));
    }

    /**
     * The pose of a part as seen from the top of the player, where riders sit. In the space of a display +z is ahead
     * and +x to the left, and an item is drawn turned half a circle, so the player's right and back become minus.
     */
    static Transformation transformation(Outfit.Pose pose, boolean sneaking, boolean facing) {
        Quaternionf turn = new Quaternionf()
                .rotateX((float) -pose.turnX())
                .rotateY((float) pose.turnY())
                .rotateZ((float) -pose.turnZ());
        Vector3f at = new Vector3f((float) -pose.x(), (float) pose.y(), (float) -pose.z());
        if (sneaking && !facing) {
            Quaternionf lean = new Quaternionf().rotateX(LEAN);
            at.sub(0, NECK, 0).rotate(lean).add(0, NECK, 0);
            turn.premul(lean);
        }
        if (sneaking) {
            at.sub(0, SINK, 0);
        }
        at.mul(PIXEL).sub(0, sneaking ? Wearers.SNEAKING_HEIGHT + SINK_ALL : Wearers.HEIGHT, 0);
        float size = (float) pose.size();
        return new Transformation(at, turn, new Vector3f(size, size, size), new Quaternionf());
    }
}
