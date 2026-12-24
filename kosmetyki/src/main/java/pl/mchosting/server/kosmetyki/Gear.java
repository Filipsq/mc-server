package pl.mchosting.server.kosmetyki;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MainHand;
import org.bukkit.inventory.meta.CrossbowMeta;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;

/**
 * The 3D armour, gloves, boots and capes of the shop on the players who wear them: every {@link GearPart} is a display
 * that rides the player ({@link Rider}). {@link Wearers} calls this for every player on every tick.
 *
 * <p>Armour stays on the trunk all the time. Gloves and boots are there while the limbs hang still ({@link Stance}); on
 * a moving limb the player's game shows the painted layer alone. A cape hangs in a few boards ({@link CapeFlow}).
 */
final class Gear {

    /**
     * What a player does in this tick, as far as the server knows. Ways are in blocks, speeds are smoothed.
     *
     * @param moved how far they went sideways
     * @param speed sideways, and {@code rising} upwards, blocks a tick
     * @param turning how fast the body turns, degrees a tick
     * @param shaken whether a blow shook their limbs
     * @param swinging whether they swing an arm
     */
    record Moves(double moved, double speed, double rising, double turning, boolean shaken, boolean swinging) {}

    /** The slots of things with 3D parts. */
    static final List<Slot> SLOTS = List.of(Slot.ZBROJA, Slot.REKAWICE, Slot.BUTY, Slot.PELERYNA);

    /** How long a shell grows out of its limb, shrinks into it, and follows a limb that bends for a sneak, in ticks. */
    private static final int OPENING = 3;

    private static final int CLOSING = 2;
    private static final int BENDING = 2;

    /** How far away the parts are drawn (1 is 64 blocks): small ones not as far, where the painted layer looks the same. */
    private static final float BODY_RANGE = 0.7f;

    private static final float LIMB_RANGE = 0.4f;
    private static final float CAPE_RANGE = 1;

    /** How much further from the back a cape hangs over armour, in blocks. */
    static final double OVER_ARMOUR = 0.05;

    private static final class Hung {
        final GearPart part;
        final Rider rider;
        boolean open;
        /** Ticks until a shell that shrinks is gone. */
        int closing;

        boolean sneaking;
        boolean holding;

        Hung(GearPart part, Rider.Eyes eyes) {
            this.part = part;
            this.rider = new Rider(eyes);
        }

        /** The wearer's copy of armour has another picture for the way they look at it when they sneak. */
        String model() {
            if (rider.eyes() != Rider.Eyes.WEARER) {
                return part.model();
            }
            return part.model() + (sneaking && part.hold() == GearPart.Hold.BODY ? "_own_low" : "_own");
        }

        Transformation pose(float open) {
            return switch (part.hold()) {
                case ARM_P, ARM_L -> GearPose.arm(part, sneaking, holding, open);
                case LEG_P, LEG_L -> GearPose.leg(part, sneaking, open);
                default -> GearPose.body(part, sneaking);
            };
        }
    }

    private static final class Dress {
        final Map<Slot, Cosmetic> worn = new EnumMap<>(Slot.class);
        final Map<Slot, List<Hung>> hung = new EnumMap<>(Slot.class);
        final Stance stance = new Stance();
        CapeFlow cape = new CapeFlow();
        /** Whether the wearer does not see their cape and their boots now, because they look down at them. */
        boolean capeAside;

        boolean bootsAside;
    }

    private final Plugin plugin;
    private final Map<UUID, Dress> dressed = new HashMap<>();

    Gear(Plugin plugin) {
        this.plugin = plugin;
    }

    /** Whether this thing for the back is a cape in a few boards. */
    static boolean flows(Cosmetic back) {
        return GearPart.of(back, GearPart.Hold.CAPE) != null;
    }

    /**
     * Shows, moves and hides the 3D parts of what a player wears.
     *
     * @param worn by slot, only the ones of {@link #SLOTS}; empty for a player whose body is not seen or not upright
     * @param yaw which way the body faces
     * @return true when other parts ride the player than a tick ago, or the wearer sees others
     */
    boolean update(Player player, Map<Slot, Cosmetic> worn, Moves moves, float yaw, long tick) {
        Dress dress = dressed.get(player.getUniqueId());
        if (dress == null) {
            if (worn.isEmpty()) {
                return false;
            }
            dress = new Dress();
            dressed.put(player.getUniqueId(), dress);
        }
        boolean changed = false;
        Location seat = Wearers.seat(player, yaw);
        for (Slot slot : SLOTS) {
            Cosmetic wanted = worn.get(slot);
            List<Hung> hung = dress.hung.getOrDefault(slot, List.of());
            if (wanted == dress.worn.get(slot) && hung.stream().noneMatch(one -> one.rider.lost(seat))) {
                continue;
            }
            hung.forEach(one -> one.rider.remove());
            dress.worn.remove(slot);
            dress.hung.remove(slot);
            changed = true;
            if (wanted != null) {
                dress.worn.put(slot, wanted);
                dress.hung.put(slot, hang(player, wanted, seat));
            }
        }
        if (dress.worn.isEmpty()) {
            dressed.remove(player.getUniqueId());
            return changed;
        }
        double turned = AuraPattern.turnBetween(yaw, player.getYaw());
        dress.capeAside = AuraPattern.hideCape(dress.capeAside, player.getPitch(), turned);
        dress.bootsAside = AuraPattern.hideBoots(dress.bootsAside, player.getPitch(), turned);
        boolean seated = player.isInsideVehicle();
        dress.stance.tick(moves.moved(), moves.shaken() || seated, moves.swinging() || busy(player));
        for (List<Hung> hung : dress.hung.values()) {
            for (Hung one : hung) {
                GearPart.Hold hold = one.part.hold();
                if (hold.arm()) {
                    limb(one, dress.stance.arms(), player);
                } else if (hold.leg()) {
                    limb(one, dress.stance.legs(), player);
                } else if (hold == GearPart.Hold.BODY && one.sneaking != Wearers.sneaking(player)) {
                    one.sneaking = Wearers.sneaking(player);
                    if (one.rider.eyes() == Rider.Eyes.WEARER) {
                        one.rider.show(one.model());
                    }
                    one.rider.pose(one.pose(1), BENDING);
                }
            }
        }
        cape(dress, player, moves, tick);
        for (List<Hung> hung : dress.hung.values()) {
            for (Hung one : hung) {
                boolean aside = one.part.hold() == GearPart.Hold.CAPE
                        ? dress.capeAside
                        : one.part.hold().leg() && dress.bootsAside;
                changed |= one.rider.seenByWearer(plugin, player, aside);
                one.rider.follow(seat, tick);
            }
        }
        return changed;
    }

    private static List<Hung> hang(Player player, Cosmetic cosmetic, Location seat) {
        List<Hung> hung = new ArrayList<>();
        for (GearPart part : GearPart.of(cosmetic)) {
            if (part.own()) {
                hung.add(new Hung(part, Rider.Eyes.OTHERS));
                hung.add(new Hung(part, Rider.Eyes.WEARER));
            } else {
                hung.add(new Hung(part, Rider.Eyes.ALL));
            }
        }
        for (Hung one : hung) {
            GearPart.Hold hold = one.part.hold();
            boolean limb = hold.arm() || hold.leg();
            one.sneaking = Wearers.sneaking(player);
            one.open = !limb;
            one.rider.spawn(seat, limb ? null : one.model());
            one.rider.range(limb ? LIMB_RANGE : hold == GearPart.Hold.CAPE ? CAPE_RANGE : BODY_RANGE);
            if (hold != GearPart.Hold.CAPE) {
                one.rider.pose(one.pose(limb ? GearPose.CLOSED : 1), 0);
            }
        }
        return hung;
    }

    /** A glove or a boot grows out of a limb that stands still, and shrinks into one that moves. */
    private static void limb(Hung one, boolean open, Player player) {
        boolean sneaking = Wearers.sneaking(player);
        boolean holding = one.part.hold().arm()
                && !player.getInventory().getItem(hand(player, one.part.hold())).isEmpty();
        boolean bent = sneaking != one.sneaking || holding != one.holding;
        one.sneaking = sneaking;
        one.holding = holding;
        if (open && !one.open) {
            one.rider.show(one.model());
            one.rider.pose(one.pose(1), OPENING);
            one.closing = 0;
        } else if (open && bent) {
            one.rider.pose(one.pose(1), BENDING);
        } else if (!open && one.open) {
            one.rider.pose(one.pose(GearPose.CLOSED), CLOSING);
            one.closing = CLOSING;
        } else if (one.closing > 0 && --one.closing == 0) {
            one.rider.show(null);
        }
        one.open = open;
    }

    private static EquipmentSlot hand(Player player, GearPart.Hold arm) {
        boolean right = arm == GearPart.Hold.ARM_P;
        return right == (player.getMainHand() == MainHand.RIGHT) ? EquipmentSlot.HAND : EquipmentSlot.OFF_HAND;
    }

    /** Whether the arms are held up for something: a drawn bow, a raised shield, a loaded crossbow, a spear. */
    private static boolean busy(Player player) {
        if (player.isHandRaised()) {
            return true;
        }
        for (EquipmentSlot hand : new EquipmentSlot[] {EquipmentSlot.HAND, EquipmentSlot.OFF_HAND}) {
            ItemStack held = player.getInventory().getItem(hand);
            if (held.getType() == Material.CROSSBOW
                            && held.getItemMeta() instanceof CrossbowMeta crossbow
                            && crossbow.hasChargedProjectiles()
                    || held.getType().name().endsWith("_SPEAR")) {
                return true;
            }
        }
        return false;
    }

    private static void cape(Dress dress, Player player, Moves moves, long tick) {
        Cosmetic cape = dress.worn.get(Slot.PELERYNA);
        if (cape == null) {
            return;
        }
        boolean sneaking = Wearers.sneaking(player);
        dress.cape.tick(
                AuraPattern.capeSwing(moves.speed(), tick, false, moves.rising()),
                AuraPattern.capeSway(moves.speed(), tick),
                sneaking);
        if (tick % CapeFlow.STEP != 0) {
            return;
        }
        List<Hung> boards = dress.hung.get(Slot.PELERYNA);
        List<Transformation> poses = dress.cape.pose(
                GearPart.of(cape),
                sneaking,
                (AuraPattern.capeTurnGap(moves.turning()) + (dress.worn.containsKey(Slot.ZBROJA) ? OVER_ARMOUR : 0))
                        / GearPose.PIXEL);
        for (int i = 0; i < boards.size(); i++) {
            boards.get(i).rider.pose(poses.get(i), CapeFlow.STEP);
        }
    }

    /** The parts that ride a player now, for everybody who may see them. */
    List<Entity> riders(UUID player) {
        List<Entity> riders = new ArrayList<>();
        Dress dress = dressed.get(player);
        if (dress != null) {
            for (Slot slot : SLOTS) {
                for (Hung one : dress.hung.getOrDefault(slot, List.of())) {
                    if (one.rider.there()) {
                        riders.add(one.rider.display());
                    }
                }
            }
        }
        return riders;
    }

    void forget(UUID player) {
        Dress dress = dressed.remove(player);
        if (dress != null) {
            remove(dress);
        }
    }

    void clear() {
        dressed.values().forEach(Gear::remove);
        dressed.clear();
    }

    private static void remove(Dress dress) {
        dress.hung.values().forEach(hung -> hung.forEach(one -> one.rider.remove()));
    }
}
