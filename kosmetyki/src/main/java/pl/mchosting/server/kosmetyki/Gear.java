package pl.mchosting.server.kosmetyki;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.joml.Vector3f;

/**
 * The 3D armour, gloves, boots, capes and backpacks of the shop on the players who wear them: every {@link GearPart} is a
 * display that rides the player ({@link Rider}). {@link Wearers} calls this for every player on every tick.
 *
 * <p>Armour stays on the trunk all the time and turns with it, its pauldrons go with the arms ({@link Motion}). Gloves
 * and boots are there while the server knows where the limbs are ({@link Stance}); on the others the player's game shows
 * the painted layer alone. What {@link Hands} hangs on an arm for the others is not shown here a second time. A cape hangs
 * in a few boards ({@link CapeFlow}), and an animal looks out of a backpack ({@link PackFriend}).
 */
final class Gear {

    /**
     * What a player does in this tick, as far as the server knows. Ways are in blocks, speeds are smoothed.
     *
     * @param speed sideways, and {@code rising} upwards, blocks a tick
     * @param turning how fast the body turns, degrees a tick
     * @param shaken whether a blow shook them
     * @param motion of their arms and their trunk
     * @param dressed the arms that carry their pauldron and their glove themselves for everybody else
     */
    record Moves(double speed, double rising, double turning, boolean shaken, Motion motion, Set<Hands.Side> dressed) {}

    /** The slots of things with 3D parts. */
    static final List<Slot> SLOTS = List.of(Slot.ZBROJA, Slot.REKAWICE, Slot.BUTY, Slot.PELERYNA);

    /** How long a shell grows out of its limb, and how long it shrinks into it, in ticks. */
    private static final int OPENING = 3;

    private static final int CLOSING = 2;

    /** How far away the parts are drawn (1 is 64 blocks): small ones not as far, where the painted layer looks the same. */
    private static final float BODY_RANGE = 0.7f;

    private static final float LIMB_RANGE = 0.4f;
    private static final float CAPE_RANGE = 1;

    /** How much further from the back a cape hangs over armour, in blocks. */
    static final double OVER_ARMOUR = 0.05;

    private static final class Hung {
        final GearPart part;
        final Rider rider;
        /** Whether a glove or a boot is out, or a skirt hangs all the way down. */
        boolean open;
        /** Ticks until a shell that shrinks is gone. */
        int closing;

        boolean sneaking;
        /** Whether it was sent ahead of a body that is about to bend ({@link Gear#bend}). */
        boolean early;
        /** Whether the arm this one hangs on moves. */
        boolean moves;
        /** Whether the arm of this part carries it itself, so that it is not shown here. */
        boolean dressed;
        /** For a part of a backpack: whether it is in its place, and whether its wearer looks down at it. */
        boolean placed;

        boolean near;

        Hung(GearPart part, Rider.Eyes eyes) {
            this.part = part;
            this.rider = new Rider(eyes);
        }

        /**
         * The wearer's copy leaves out what their eyes would see. Armour has another one for the way they look at it when
         * they sneak, a pauldron one more for an arm that moves, and a backpack is whole as long as it is behind them.
         */
        String model() {
            GearPart.Hold hold = part.hold();
            if (rider.eyes() != Rider.Eyes.WEARER || !part.own() || hold.pack() && !near) {
                return part.model();
            }
            return part.model()
                    + (sneaking && hold.armour() ? "_own_low" : "_own")
                    + (moves && hold.shoulder() ? "_ruch" : "");
        }

        /** Where it is on a player whose arms and trunk are held like this. */
        Transformation pose(Posture posture, float open) {
            GearPart.Hold hold = part.hold();
            if (hold.arm() || hold.shoulder()) {
                return GearPose.arm(part, sneaking, posture, open);
            }
            if (hold == GearPart.Hold.SKIRT) {
                return GearPose.skirt(part, sneaking, open);
            }
            return hold.leg() ? GearPose.leg(part, sneaking, open) : GearPose.body(part, sneaking);
        }

        /** How much of a skirt hangs down; everything else is whole while it is seen. */
        float length() {
            return open || part.hold() != GearPart.Hold.SKIRT ? 1 : GearPose.GATHERED;
        }

        /** Whether it turns with the trunk when an arm swings: the pose of what is on an arm says so itself. */
        boolean onTrunk() {
            GearPart.Hold hold = part.hold();
            return !hold.arm() && !hold.shoulder() && !hold.leg();
        }

        /**
         * The body of the player is bent for a sneak now, or upright.
         *
         * @return whether it was not a moment ago
         */
        boolean bends(boolean sneaking) {
            boolean bends = early || this.sneaking != sneaking;
            this.sneaking = sneaking;
            early = false;
            return bends;
        }

        /** The way this one's viewers see the player. */
        Posture posture(Motion motion) {
            return rider.eyes() == Rider.Eyes.WEARER ? motion.own() : motion.seen();
        }
    }

    private static final class Dress {
        final Map<Slot, Cosmetic> worn = new EnumMap<>(Slot.class);
        final Map<Slot, List<Hung>> hung = new EnumMap<>(Slot.class);
        CapeFlow cape = new CapeFlow();
        /** How much further from the back the cape hangs than usual, in pixels. */
        double capeGap;
        /** The animal in the backpack, if there is one. */
        PackFriend friend;
        /** Whether the wearer does not see their cape and their boots now, because they look down at them. */
        boolean capeAside;

        boolean bootsAside;
        /** Whether they look down so far that their backpack could come into view. */
        boolean packNear;
        /** How much further from the back a backpack is now, in pixels, because there is armour under it. */
        float packOut;
    }

    private final Plugin plugin;
    private final Map<UUID, Dress> dressed = new HashMap<>();

    Gear(Plugin plugin) {
        this.plugin = plugin;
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
            if (slot == Slot.PELERYNA) {
                boolean pack = wanted != null && wanted.mount() == BackMount.PACK;
                dress.friend = pack ? new PackFriend(player.getEntityId() * 31L + wanted.ordinal()) : null;
            }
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
        Stance stance = moves.motion().stance;
        boolean seated = player.isInsideVehicle();
        for (List<Hung> hung : dress.hung.values()) {
            for (Hung one : hung) {
                GearPart.Hold hold = one.part.hold();
                boolean own = one.rider.eyes() == Rider.Eyes.WEARER;
                boolean dressed = !own && moves.dressed().contains(Hands.Side.of(hold.side()));
                if (hold.arm()) {
                    limb(one, own ? stance.ownArms() : stance.arms(), dressed, player, moves.motion());
                } else if (hold.leg()) {
                    limb(one, stance.legs() && !seated, false, player, moves.motion());
                } else if (hold == GearPart.Hold.SKIRT) {
                    skirt(one, stance.legs() && !seated, player, moves.motion());
                } else if (hold.armour()) {
                    plate(one, hold.shoulder() && dressed, player, moves.motion());
                }
            }
        }
        cape(dress, player, moves, tick);
        pack(dress, player, moves, turned);
        for (List<Hung> hung : dress.hung.values()) {
            for (Hung one : hung) {
                boolean aside = one.part.hold().cape()
                        ? dress.capeAside
                        : one.part.hold().leg() && dress.bootsAside;
                changed |= one.rider.seenByWearer(plugin, player, aside);
                one.rider.follow(one.onTrunk() ? turned(seat, one.posture(moves.motion())) : seat, tick);
            }
        }
        return changed;
    }

    /** The seat of something that turns with the trunk, which a swing of an arm turns a little. */
    static Location turned(Location seat, Posture posture) {
        if (posture.twist() == 0) {
            return seat;
        }
        Location turned = seat.clone();
        turned.setYaw(seat.getYaw() + (float) Math.toDegrees(posture.twist()));
        return turned;
    }

    private static List<Hung> hang(Player player, Cosmetic cosmetic, Location seat) {
        List<Hung> hung = new ArrayList<>();
        for (GearPart part : GearPart.of(cosmetic)) {
            // The wearer's game is ahead of everybody else's, so what bends with the body is there twice.
            hung.add(new Hung(part, Rider.Eyes.OTHERS));
            hung.add(new Hung(part, Rider.Eyes.WEARER));
        }
        for (Hung one : hung) {
            GearPart.Hold hold = one.part.hold();
            boolean limb = hold.arm() || hold.leg();
            one.sneaking = Wearers.sneaking(player);
            one.open = !limb;
            one.rider.spawn(seat, limb ? null : one.model());
            one.rider.range(limb ? LIMB_RANGE : hold.cape() ? CAPE_RANGE : BODY_RANGE);
            if (!hold.cape() && !hold.pack()) {
                one.rider.pose(one.pose(Posture.REST, limb ? GearPose.CLOSED : 1), 0);
            }
        }
        return hung;
    }

    /** A plate of an armour turns with the trunk or goes with an arm. One that the arm carries itself is not shown. */
    private static void plate(Hung one, boolean dressed, Player player, Motion motion) {
        boolean back = one.dressed && !dressed;
        one.bends(Wearers.sneaking(player));
        one.moves = !motion.ownRests();
        one.dressed = dressed;
        one.rider.show(dressed ? null : one.model());
        if (!dressed) {
            one.rider.pose(one.pose(one.posture(motion), 1), back ? 0 : 1);
        }
    }

    /** A skirt gathers up when the legs begin to move, which would go through it, and falls again once they are still. */
    private static void skirt(Hung one, boolean still, Player player, Motion motion) {
        boolean bends = one.bends(Wearers.sneaking(player));
        if (bends || one.open != still) {
            one.open = still;
            one.rider.show(one.model());
            one.rider.pose(one.pose(one.posture(motion), one.length()), bends ? 1 : OPENING);
        }
    }

    /**
     * A glove or a boot grows out of a limb the server knows about, goes with it, and shrinks into one that moves by itself.
     *
     * @param dressed whether the arm carries its glove itself now
     */
    private static void limb(Hung one, boolean open, boolean dressed, Player player, Motion motion) {
        one.bends(Wearers.sneaking(player));
        Posture posture = one.posture(motion);
        if (dressed != one.dressed) {
            // From one moment to the next, so that there is one glove at any time.
            one.dressed = dressed;
            one.open = open && !dressed;
            one.closing = 0;
            one.rider.show(one.open ? one.model() : null);
            one.rider.pose(one.pose(posture, one.open ? 1 : GearPose.CLOSED), 0);
            return;
        }
        if (dressed) {
            return;
        }
        if (open && !one.open) {
            one.rider.show(one.model());
            one.rider.pose(one.pose(posture, 1), OPENING);
            one.closing = 0;
        } else if (open) {
            one.rider.pose(one.pose(posture, 1), 1);
        } else if (one.open) {
            one.rider.pose(one.pose(posture, GearPose.CLOSED), CLOSING);
            one.closing = CLOSING;
        } else if (one.closing > 0 && --one.closing == 0) {
            one.rider.show(null);
        }
        one.open = open;
    }

    private static void cape(Dress dress, Player player, Moves moves, long tick) {
        Cosmetic cape = dress.worn.get(Slot.PELERYNA);
        if (cape == null || cape.mount() != BackMount.CAPE) {
            return;
        }
        dress.cape.tick(
                AuraPattern.capeSwing(moves.speed(), tick, false, moves.rising()),
                AuraPattern.capeSway(moves.speed(), tick));
        dress.capeGap =
                (AuraPattern.capeTurnGap(moves.turning()) + (dress.worn.containsKey(Slot.ZBROJA) ? OVER_ARMOUR : 0))
                        / GearPose.PIXEL;
        boolean sneaking = Wearers.sneaking(player);
        List<Hung> boards = dress.hung.get(Slot.PELERYNA);
        boolean bends = false;
        for (Hung board : boards) {
            bends |= board.bends(sneaking);
        }
        if (tick % CapeFlow.STEP == 0 || bends) {
            Map<GearPart, Transformation> poses = dress.cape.pose(GearPart.of(cape), sneaking, dress.capeGap);
            for (Hung board : boards) {
                board.rider.pose(poses.get(board.part), bends ? 1 : CapeFlow.STEP);
            }
        }
    }

    /** The bag stays on the back; its animal, a tail and wings are sent on their way when it is time. */
    private static void pack(Dress dress, Player player, Moves moves, double turned) {
        if (dress.friend == null) {
            return;
        }
        boolean sneaking = Wearers.sneaking(player);
        float out = dress.worn.containsKey(Slot.ZBROJA) ? (float) OVER_ARMOUR / GearPose.PIXEL : 0;
        boolean near = AuraPattern.nearPack(dress.packNear, player.getPitch(), turned);
        dress.friend.tick(moves.speed(), moves.rising(), moves.shaken(), player.getPitch());
        for (Hung one : dress.hung.get(Slot.PELERYNA)) {
            if (one.near != near) {
                one.near = near;
                if (one.rider.eyes() == Rider.Eyes.WEARER) {
                    one.rider.show(one.model());
                }
            }
            boolean moved = one.bends(sneaking) || out != dress.packOut;
            int ticks = moved ? 1 : dress.friend.due(one.part.hold());
            if (ticks > 0 || !one.placed) {
                one.rider.pose(bag(dress, one.part, sneaking, out), one.placed ? ticks : 0);
            }
            one.placed = true;
        }
        dress.packNear = near;
        dress.packOut = out;
    }

    private static Transformation bag(Dress dress, GearPart part, boolean sneaking, float out) {
        return GearPose.pack(part, dress.friend.turn(part), dress.friend.down(part), out, sneaking);
    }

    /**
     * A player is about to bend for a sneak, or to stand up again. Everybody else's game does that to the body the moment
     * it hears of it, in the next tick, but moves a display only in the tick after it heard: what they wear goes ahead.
     * Until then it sits as high as before. The wearer's own game has done all that already.
     */
    void bend(Player player, boolean sneaking, Motion motion) {
        Dress dress = dressed.get(player.getUniqueId());
        if (dress == null) {
            return;
        }
        Cosmetic back = dress.worn.get(Slot.PELERYNA);
        Map<GearPart, Transformation> cape =
                dress.friend == null ? dress.cape.pose(GearPart.of(back), sneaking, dress.capeGap) : Map.of();
        for (List<Hung> hung : dress.hung.values()) {
            for (Hung one : hung) {
                GearPart.Hold hold = one.part.hold();
                one.sneaking = sneaking;
                one.early = true;
                if (one.dressed || !one.open && hold != GearPart.Hold.SKIRT) {
                    continue;
                }
                Transformation pose = hold.cape()
                        ? cape.get(one.part)
                        : hold.pack()
                                ? bag(dress, one.part, sneaking, dress.packOut)
                                : one.pose(one.posture(motion), one.length());
                one.rider.show(one.model());
                one.rider.pose(one.rider.eyes() == Rider.Eyes.WEARER ? pose : ahead(pose, sneaking), 1);
            }
        }
    }

    /** The pose of somebody who sneaks, or stands, for displays that still sit where they did before. */
    static Transformation ahead(Transformation pose, boolean sneaking) {
        float sinks = Wearers.HEIGHT - Wearers.SNEAKING_HEIGHT;
        return new Transformation(
                pose.getTranslation().add(0, sneaking ? -sinks : sinks, 0),
                pose.getLeftRotation(),
                pose.getScale(),
                pose.getRightRotation());
    }

    /** A place on the cape a player wears (see {@link CapeFlow#spot}), or null without one. */
    Vector3f onCape(Player player, double down, double side) {
        Dress dress = dressed.get(player.getUniqueId());
        Cosmetic back = dress == null ? null : dress.worn.get(Slot.PELERYNA);
        return back == null || back.mount() != BackMount.CAPE
                ? null
                : dress.cape.spot(down, side, Wearers.sneaking(player), dress.capeGap);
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
