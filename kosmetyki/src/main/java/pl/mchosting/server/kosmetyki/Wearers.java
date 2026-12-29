package pl.mchosting.server.kosmetyki;

import com.destroystokyo.paper.event.player.PlayerArmorChangeEvent;
import io.papermc.paper.event.packet.ClientTickEndEvent;
import io.papermc.paper.event.player.PlayerArmSwingEvent;
import io.papermc.paper.event.player.PlayerTrackEntityEvent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;
import org.bukkit.FluidCollisionMode;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Ageable;
import org.bukkit.entity.Bat;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Pose;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityCombustEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityToggleGlideEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerHideEntityEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerShowEntityEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import pl.mchosting.server.api.Cosmetics;
import pl.mchosting.server.api.Outfit;

/**
 * Shows what every online player wears: headwear, armour, gloves, boots and cloaks (real locked items, see
 * {@link WornItems}, and the 3D parts of {@link Gear}), aura particles, a swinging cape and a floating ornament as item
 * displays that fly after the player, a pet walking on the ground and a pet flying beside the player ({@link PetRig}). The cape, the
 * ornament and the 3D parts ride the player in the players' games only ({@link Riders}), so they never fall behind; on
 * the server nothing rides the player, because a player with passengers cannot be teleported to another world. If that
 * does not work, the cape and the ornament follow by moving every tick and the 3D parts stay away. Main thread only.
 */
final class Wearers implements Listener {

    /** Tag on every entity this class spawns, to recognise and clean them up. */
    static final String TAG = "mchosting_kosmetyk";

    private static final int MOVE_TICKS = 2;

    /**
     * Where a cape hangs: its top edge just behind the shoulders. The model is a Minecraft-sized
     * cape (10x16 pixels, one block tall) with its middle at the display's position.
     */
    private static final double CAPE_BEHIND = 0.175;

    private static final double CAPE_TOP = 1.44;
    private static final double CAPE_TOP_SNEAKING = 1.18;
    private static final float CAPE_HALF_HEIGHT = 0.5f;

    /** A tried-on trail runs around its standing player in a circle this wide, turning this much a tick. */
    private static final double SHOW_RADIUS = 0.9;

    private static final double SHOW_TURN = 0.16;

    /** A tried-on teleport effect plays again every this many ticks. */
    private static final int SHOW_EVERY = 50;

    /** A backpack leans with the body of a sneaking player (the game bends the body 0.5 rad). */
    private static final double PACK_SNEAK_TILT = 0.45;

    /** A backpack hangs this much further behind than a cape, so its animal stays out of the wearer's view. */
    private static final double PACK_BEHIND = 0.03;

    /** Riding: how far under the top of the player (where riders sit) the cape's top edge is. */
    private static final double CAPE_UNDER_TOP = 0.36;

    private static final double CAPE_UNDER_TOP_SNEAKING = 0.32;

    /** How often riders are told to every viewer again, in ticks (a viewer may have missed it). */
    private static final int RIDERS_RESEND = 20;

    /** How often what a player wears is hidden again from those who do not see the player, in ticks. */
    private static final int VEIL_AGAIN = 10;

    /**
     * An armour slot of the player that shows what they wear.
     *
     * @param kinds the cosmetics it shows, in the order they lie over each other
     * @param place the piece of a suit it shows without them
     */
    private record Shown(EquipmentSlot slot, List<Slot> kinds, Outfit.Place place) {}

    private static final List<Shown> SHOWN = List.of(
            new Shown(EquipmentSlot.HEAD, List.of(Slot.GLOWA), Outfit.Place.HEAD),
            new Shown(EquipmentSlot.CHEST, List.of(Slot.ZBROJA, Slot.REKAWICE), Outfit.Place.CHEST),
            new Shown(EquipmentSlot.LEGS, List.of(Slot.ZBROJA), Outfit.Place.LEGS),
            new Shown(EquipmentSlot.FEET, List.of(Slot.BUTY), Outfit.Place.FEET));

    /** How tall a player is, standing and sneaking: riders sit that high over the feet. */
    static final float HEIGHT = 1.8f;

    static final float SNEAKING_HEIGHT = 1.5f;

    /** How fast things follow their player: part of the way per tick (1 = glued). */
    private static final double FLOAT_FOLLOW = 0.5;

    /** How much of the way after the body the path of a circling ornament turns in a tick, and how fast that one spins. */
    private static final double FLOAT_TURN = 0.1;

    private static final float FLOAT_SPIN = 2.5f;

    /**
     * How many ticks ahead of the player things are placed. The player sees themselves where they
     * are now, but a cosmetic arrives from the server a moment later and glides there over
     * {@link #MOVE_TICKS}; placing it where the player will be by then keeps it on them.
     */
    private static final double LEAD_TICKS = MOVE_TICKS + 1.5;

    /** A walking pet further than this from its player jumps to it. */
    private static final double PET_SNAP_DISTANCE = 12;

    /** The most a walking pet turns in a tick, in degrees. */
    private static final double PET_TURN = 24;

    /** Further than this from where it should be, a thing jumps there at once (teleports). */
    private static final double SNAP_DISTANCE = 6;

    /** Slower than this (blocks a tick, smoothed) a player leaves no trail: they stand. */
    private static final double TRAIL_SPEED = 0.04;

    /** A teleport shorter than this has no effect: it is a small correction, not a journey. */
    private static final double TELEPORT_DISTANCE = 6;

    /** 3D wings: how far behind the middle of the body their joints are, and how far under the shoulders. */
    private static final double WING_BEHIND = 0.25;

    private static final double WING_DROP = 0.22;

    /** Half of the gap between the joints of the two wings. */
    private static final float WING_APART = 0.05f;

    /** Where on a wing its sparks come off: how far from its joint, for a wing one block wide, and how high over that. */
    private static final double WING_SPARKS = 0.6;

    private static final double WING_SPARKS_HEIGHT = 0.1;

    /** The part of a cape sparks come off, down from the neck, and how far to either side, in blocks. */
    private static final double CAPE_SPARKS_FROM = 0.25;

    private static final double CAPE_SPARKS_TO = 1.1;
    private static final double CAPE_SPARKS_SIDE = 0.28;

    /** How far over the middle of its model a wing's joint is, for a wing one block wide (wings3d.HINGE). */
    private static final float WING_HINGE_HEIGHT = 0.125f;

    private static final class Worn {
        Cosmetic back;
        Cosmetic floating;
        Cosmetic pet;
        Cosmetic flyer;
        /** The pets: 3D ones, or Minecraft animals where the resource pack is off. */
        PetRig petRig;

        PetRig flyerRig;
        LivingEntity petEntity;
        LivingEntity flyerEntity;
        AuraPattern.Offset petAt;
        AuraPattern.Offset flyerAt;
        /** Which way the walking and the flying pet look. */
        float petYaw;

        float flyerYaw;

        ItemDisplay backDisplay;
        /** The second wing of a pair of 3D wings ({@code backDisplay} is the first). */
        ItemDisplay wingDisplay;

        /** How the wings move; null for ones that were just put on. */
        WingFlow wings;

        /** Whether they hang like on a sneaking player. */
        boolean wingsLow;

        boolean capeHidden;
        ItemDisplay floatingDisplay;
        /** Where the player left by a teleport: the teleport effect plays there and where they arrive. */
        Location leftFrom;

        AuraPattern.Offset floatingAt;
        /** Which way the path of a circling ornament looks: it follows the body slowly. */
        double around;

        AuraPattern.Offset lastFeet;
        AuraPattern.Offset velocity = new AuraPattern.Offset(0, 0, 0);
        /** Where others, and the player, see the body, while it moves. */
        final Lag lag = new Lag();

        double speed;
        /** Which way the body faces ({@link BodyYaw}), how far it turned in the last tick and how fast it turns, degrees. */
        float body = Float.NaN;

        double bodyTurned;
        double bodySpeed;

        /** How the arms and the trunk move. */
        final Motion motion = new Motion();

        /** Where the player was in the last tick of their own game. */
        Location stepped;

        /** Whether the displays were made for riding (true) or for following (false). */
        boolean rode;

        int[] riders = new int[0];
        boolean resend;

        /** Riders the server itself seated on the player, and for how many ticks more they are news. */
        List<Entity> seated = List.of();

        int news;

        /** What was last hidden from those who do not see the player. */
        List<Entity> veiled = List.of();

        /** The cosmetics the armour slots show now (see {@link #SHOWN}), or the pieces of a suit. */
        final Map<EquipmentSlot, List<Cosmetic>> shown = new EnumMap<>(EquipmentSlot.class);

        final Map<EquipmentSlot, Outfit.Piece> pieces = new EnumMap<>(EquipmentSlot.class);

        /** Whether a blow shook the player since the last tick. */
        boolean shaken;

        /** For the boots: whether the player stood on the ground a tick ago, and how fast they fell. */
        boolean grounded = true;

        double fallSpeed;

        /** The thing of this kind that shows in an armour slot, or null. */
        Cosmetic shown(Slot kind) {
            for (List<Cosmetic> together : shown.values()) {
                for (Cosmetic cosmetic : together) {
                    if (cosmetic.slot() == kind) {
                        return cosmetic;
                    }
                }
            }
            return null;
        }
    }

    private final org.bukkit.plugin.Plugin plugin;
    private final Server server;
    private final Map<UUID, Worn> worn = new HashMap<>();
    private long tick;

    private final TryOns tryOns;
    private final EffectSettings effects;
    private final Riders riders;
    private final WornItems items;
    private final Suits suits;
    private final Gear gear;
    private final Hands hands;
    private final Unseen unseen = new Unseen();

    Wearers(
            org.bukkit.plugin.Plugin plugin,
            TryOns tryOns,
            Riders riders,
            Suits suits,
            Hands hands,
            EffectSettings effects) {
        this.plugin = plugin;
        this.effects = effects;
        this.server = plugin.getServer();
        this.tryOns = tryOns;
        this.riders = riders;
        this.suits = suits;
        this.hands = hands;
        this.items = new WornItems(plugin);
        this.gear = new Gear(plugin);
    }

    /** Who sees the effects of this player at this place (see {@link Viewers}). */
    private Viewers viewers(Player player, Location at) {
        return Viewers.of(player.getUniqueId(), at, effects.hidingOthers(), unseen.from(player.getUniqueId()));
    }

    /** The same for effects on the body of the player: everybody gets them where they see it. */
    private Viewers onBody(Player player, Worn state) {
        return onBody(player, state, 0);
    }

    private Viewers onBody(Player player, Worn state, int early) {
        return viewers(player, player.getLocation())
                .onBody(state.lag, player.getPing(), player.isInsideVehicle(), early);
    }

    private boolean riding() {
        return riders != null && riders.works();
    }

    /** Every tick. */
    void tick() {
        tick++;
        long now = System.currentTimeMillis();
        for (UUID ended : tryOns.expire(now)) {
            Player player = server.getPlayer(ended);
            if (player != null) {
                player.sendMessage(
                        Text.text("<gray>Koniec przymierzania. <yellow>/kosmetyki</yellow>, jeśli chcesz kupić."));
            }
        }
        boolean pack = Pack.active(server);
        for (Player player : server.getOnlinePlayers()) {
            update(player, pack);
        }
        Iterator<Map.Entry<UUID, Worn>> entries = worn.entrySet().iterator();
        while (entries.hasNext()) {
            Map.Entry<UUID, Worn> entry = entries.next();
            if (server.getPlayer(entry.getKey()) == null) {
                clear(entry.getValue());
                entries.remove();
            }
        }
    }

    /** Takes everything off (server stopping). */
    void clearAll() {
        for (Player player : server.getOnlinePlayers()) {
            Worn state = worn.get(player.getUniqueId());
            if (state != null) {
                for (Shown place : SHOWN) {
                    updateShown(player, state, place.slot(), List.of(), null);
                }
                items.sweep(player, true);
            }
        }
        worn.values().forEach(Wearers::clear);
        worn.clear();
        suits.clear();
        gear.clear();
        hands.clear();
    }

    /** Entities left from a crash: they are not saved with the world, but just in case. */
    void removeLeftovers() {
        for (World world : server.getWorlds()) {
            for (Entity entity : world.getEntities()) {
                if (entity.getScoreboardTags().contains(TAG)) {
                    entity.remove();
                }
            }
        }
    }

    private void update(Player player, boolean pack) {
        List<Cosmetic> tried = tryOns.current(player.getUniqueId(), System.currentTimeMillis());
        Cosmetics cosmetics = suits.shown(player.getUniqueId(), tried);
        boolean hidden = player.getGameMode() == GameMode.SPECTATOR || player.isInvisible() || player.isDead();
        Worn state = worn.computeIfAbsent(player.getUniqueId(), id -> new Worn());
        Location at = player.getLocation();
        AuraPattern.Offset feet = new AuraPattern.Offset(at.getX(), at.getY(), at.getZ());
        double moved =
                state.lastFeet == null ? 0 : Math.hypot(feet.x() - state.lastFeet.x(), feet.z() - state.lastFeet.z());
        state.speed = moved > 2 ? 0 : state.speed * 0.7 + moved * 0.3;
        state.velocity = state.lastFeet == null || moved > 2
                ? new AuraPattern.Offset(0, 0, 0)
                : AuraPattern.towards(
                        state.velocity,
                        new AuraPattern.Offset(
                                feet.x() - state.lastFeet.x(),
                                feet.y() - state.lastFeet.y(),
                                feet.z() - state.lastFeet.z()),
                        0.6);
        float head = at.getYaw();
        float bodyBefore = Float.isNaN(state.body) ? head : state.body;
        boolean jumped = state.lastFeet == null || moved > 2;
        long clock = System.nanoTime();
        boolean seated = player.isInsideVehicle();
        boolean shaken = state.shaken;
        state.shaken = false;
        if (seated) {
            state.motion.stop();
        }
        state.motion.tick(shaken, clock);
        state.body = BodyYaw.next(
                bodyBefore,
                head,
                jumped ? 0 : feet.x() - state.lastFeet.x(),
                jumped ? 0 : feet.z() - state.lastFeet.z(),
                state.motion.swinging());
        double turned = AuraPattern.turnBetween(bodyBefore, state.body);
        // Over two ticks: when the player's packets come unevenly, one tick knows of no turn and the next one of two.
        state.bodySpeed = jumped ? 0 : (state.bodyTurned + turned) / 2;
        state.bodyTurned = jumped ? 0 : turned;
        if (jumped) {
            state.lag.jump();
        } else {
            state.lag.tick(new AuraPattern.Offset(
                    feet.x() - state.lastFeet.x(), feet.y() - state.lastFeet.y(), feet.z() - state.lastFeet.z()));
        }
        state.lastFeet = feet;
        double headYaw = AuraPattern.turnBetween(state.body, head);
        state.motion.hold(
                Limbs.doing(player, headYaw, state.motion.swinging()),
                seated || jumped ? 0 : moved,
                shaken,
                player.getPing(),
                clock);

        boolean ride = riding();
        if (state.rode != ride) {
            // Riding stopped working: make the displays again, placed for following.
            removeBack(state);
            state.back = null;
            remove(state.floatingDisplay);
            state.floatingDisplay = null;
            state.floating = null;
            state.rode = ride;
        }

        Optional<Cosmetic> aura = hidden ? Optional.empty() : wearing(cosmetics, Slot.AURA);
        if (aura.isPresent() && tick % 2 == 0) {
            CosmeticLook.aura(aura.get(), onBody(player, state, Lag.AROUND), at, tick);
        }
        Optional<Cosmetic> trail = hidden ? Optional.empty() : wearing(cosmetics, Slot.SLAD);
        if (trail.isPresent() && tick % 2 == 0 && state.speed > TRAIL_SPEED && !player.isInsideVehicle()) {
            CosmeticLook.footprints(trail.get(), onBody(player, state), at, tick);
        }
        // In the fitting room a trail and a teleport effect show themselves, without walking or teleporting.
        for (Cosmetic cosmetic : hidden ? List.<Cosmetic>of() : tried) {
            if (cosmetic.slot() == Slot.SLAD && state.speed <= TRAIL_SPEED && tick % 2 == 0) {
                double angle = tick * SHOW_TURN;
                Location step = at.clone().add(Math.cos(angle) * SHOW_RADIUS, 0, Math.sin(angle) * SHOW_RADIUS);
                CosmeticLook.footprints(cosmetic, viewers(player, at), step, tick);
            }
            if (cosmetic.slot() == Slot.TELEPORT && tick % SHOW_EVERY == 0) {
                CosmeticLook.teleport(cosmetic, viewers(player, at), at);
            }
        }
        Location left = state.leftFrom;
        state.leftFrom = null;
        if (left != null && !hidden) {
            wearing(cosmetics, Slot.TELEPORT).ifPresent(effect -> {
                if (left.isWorldLoaded()) {
                    CosmeticLook.teleport(effect, viewers(player, left), left);
                }
                CosmeticLook.teleport(effect, viewers(player, at), at);
            });
        }

        boolean lying = player.isGliding() || player.isSwimming() || player.isSleeping();
        Cosmetic back =
                hidden || !pack ? null : wearing(cosmetics, Slot.PELERYNA).orElse(null);
        // Capes and backpacks are made of parts that ride the player (Gear); in one piece they are for the others.
        boolean parted = ride && !GearPart.of(back).isEmpty();
        updateBack(player, state, lying || parted ? null : back);
        Cosmetic floating =
                hidden || !pack ? null : wearing(cosmetics, Slot.NAKRYCIE).orElse(null);
        updateFloating(player, state, floating);

        updateWalker(player, state, pet(cosmetics, Slot.PET, hidden, pack), pack);
        updateFlyer(player, state, pet(cosmetics, Slot.LATAJACY, hidden, pack), pack);
        Outfit outfit = hidden || !pack ? Outfit.NONE : suits.outfit(player.getUniqueId());
        for (Shown place : SHOWN) {
            List<Cosmetic> together = new ArrayList<>();
            if (!hidden && pack) {
                place.kinds().forEach(kind -> wearing(cosmetics, kind).ifPresent(together::add));
            }
            updateShown(player, state, place.slot(), together, outfit.worn().get(place.place()));
        }
        Cosmetic boots = state.shown(Slot.BUTY);
        bootSparks(player, state, boots);
        limbEffects(player, state);
        Set<Hands.Side> dressed = hands.wear(player, state.shown(Slot.ZBROJA), state.shown(Slot.REKAWICE));
        // A suit and 3D gear are made to ride: following the player from tick to tick they would lag behind the body.
        boolean upright = ride && pack && !hidden && !lying;
        float yaw = AuraPattern.capeYaw(state.body, state.bodySpeed);
        if (suits.update(player, upright, back != null, state.shown(Slot.ZBROJA) != null, yaw, tick)) {
            state.resend = true;
        }
        Map<Slot, Cosmetic> parts = new EnumMap<>(Slot.class);
        if (upright) {
            for (Slot slot : Gear.SLOTS) {
                Cosmetic cosmetic = slot == Slot.PELERYNA ? back : state.shown(slot);
                if (!GearPart.of(cosmetic).isEmpty()) {
                    parts.put(slot, cosmetic);
                }
            }
        }
        Gear.Moves moves =
                new Gear.Moves(state.speed, state.velocity.y(), state.bodySpeed, shaken, state.motion, dressed);
        if (gear.update(player, parts, moves, yaw, tick)) {
            state.resend = true;
        }
        if (parts.containsKey(Slot.PELERYNA) && tick % 5 == 0) {
            capeSparks(player, state, back);
        }
        veil(player, state);
        if (ride) {
            showRiders(player, state);
        }
    }

    /**
     * Hides what a player wears from those who do not see the player: at once when something new is put on, and again
     * now and then, because the server forgets what it hid when the chunk is away for a moment.
     */
    private void veil(Player player, Worn state) {
        Set<UUID> blind = unseen.from(player.getUniqueId());
        if (blind.isEmpty()) {
            return;
        }
        List<Entity> things = things(player, state);
        if (things.equals(state.veiled) && tick % VEIL_AGAIN != 0) {
            return;
        }
        state.veiled = things;
        for (UUID id : blind) {
            Player viewer = server.getPlayer(id);
            if (viewer != null && !viewer.canSee(player)) {
                things.stream().filter(viewer::canSee).forEach(thing -> viewer.hideEntity(plugin, thing));
            }
        }
    }

    /** Every entity that shows what a player wears, and their pets. */
    private List<Entity> things(Player player, Worn state) {
        List<Entity> things = new ArrayList<>();
        for (Entity thing : new Entity[] {
            state.backDisplay, state.wingDisplay, state.floatingDisplay, state.petEntity, state.flyerEntity
        }) {
            if (thing != null) {
                things.add(thing);
            }
        }
        for (PetRig pet : new PetRig[] {state.petRig, state.flyerRig}) {
            if (pet != null) {
                things.addAll(pet.displays());
            }
        }
        things.addAll(suits.riders(player.getUniqueId()));
        things.addAll(gear.riders(player.getUniqueId()));
        return things;
    }

    /**
     * Tells the player and everyone who sees them what rides the player: the cape, the ornament and the suit. The
     * list replaces the one before, so riders another plugin seated on the player have to be in it too, or the games
     * would drop them where they are.
     */
    private void showRiders(Player player, Worn state) {
        List<Entity> seated = player.getPassengers();
        List<Entity> all = new ArrayList<>(seated);
        for (Entity part : new Entity[] {state.backDisplay, state.wingDisplay, state.floatingDisplay}) {
            if (part != null) {
                all.add(part);
            }
        }
        all.addAll(suits.riders(player.getUniqueId()));
        all.addAll(gear.riders(player.getUniqueId()));
        if (!seated.equals(state.seated)) {
            // The server is about to send its own list, without ours: ours has to come after it.
            state.seated = seated;
            state.news = 2;
        }
        int[] ids = all.size() == seated.size() ? new int[0] : ids(all);
        if (ids.length == 0 && state.riders.length == 0) {
            // Nothing of ours rides this player and every viewer was told so: no packets every second.
            state.resend = false;
            return;
        }
        boolean news = state.news > 0;
        state.news = Math.max(0, state.news - 1);
        if (Arrays.equals(ids, state.riders) && !state.resend && !news && tick % RIDERS_RESEND != 0) {
            return;
        }
        state.riders = ids;
        state.resend = false;
        // Nobody is told of what they do not see now (their own cape while they look down): it rides again once shown.
        for (Player viewer : player.getTrackedBy()) {
            tell(viewer, player, all);
        }
        tell(player, player, all);
    }

    private void tell(Player viewer, Player vehicle, List<Entity> all) {
        riders.show(
                viewer,
                vehicle.getEntityId(),
                ids(all.stream().filter(viewer::canSee).toList()));
    }

    private static int[] ids(List<Entity> entities) {
        return entities.stream().mapToInt(Entity::getEntityId).toArray();
    }

    /**
     * Headwear, armour, gloves, boots, cloaks and the pieces of a suit are real items in the armour slots (see
     * {@link WornItems}), so the game draws them on the body and moves them with the head, the
     * arms, the legs and the back, for the wearer and for everyone else. A slot that holds
     * anything that is not ours is left alone: real armour, or a game's shirt, always wins. A suit
     * shows only where the player wears no cosmetic.
     */
    private void updateShown(
            Player player, Worn state, EquipmentSlot slot, List<Cosmetic> wanted, Outfit.Piece suited) {
        ItemStack real = player.getInventory().getItem(slot);
        boolean ours = items.is(real);
        boolean free = ours || real.isEmpty();
        List<Cosmetic> shown = free ? wanted : List.of();
        Outfit.Piece piece = free && shown.isEmpty() ? suited : null;
        if (!shown.isEmpty()) {
            if (!ours || !shown.equals(state.shown.get(slot))) {
                player.getInventory().setItem(slot, items.item(shown, slot));
            }
        } else if (piece != null) {
            if (!ours || !piece.equals(state.pieces.get(slot))) {
                player.getInventory().setItem(slot, items.item(piece, slot));
            }
        } else if (ours) {
            player.getInventory().setItem(slot, null);
        }
        state.shown.put(slot, shown);
        state.pieces.put(slot, piece);
    }

    /** Sparks off the boots: a few at every other step on the ground, a ring on landing. */
    private void bootSparks(Player player, Worn state, Cosmetic boots) {
        Entity body = player;
        boolean grounded = body.isOnGround();
        Particle spark = boots == null ? null : CosmeticLook.spark(boots);
        if (spark != null && grounded) {
            Location at = player.getLocation();
            if (!state.grounded && state.fallSpeed > 0.35) {
                Viewers viewers = onBody(player, state);
                for (AuraPattern.Offset point : AuraPattern.ring(tick, 10, 0.55, 0.05, 0)) {
                    viewers.spawnParticle(
                            spark,
                            at.getX() + point.x(),
                            at.getY() + point.y(),
                            at.getZ() + point.z(),
                            1,
                            0,
                            0,
                            0,
                            0,
                            null,
                            false);
                }
            } else if (state.speed > 0.08 && tick % 4 == 0) {
                onBody(player, state)
                        .spawnParticle(
                                spark, at.getX(), at.getY() + 0.08, at.getZ(), 2, 0.12, 0.02, 0.12, 0, null, false);
            }
        }
        state.fallSpeed = grounded ? 0 : Math.max(0, -state.velocity.y());
        state.grounded = grounded;
    }

    /** The living effects of the gloves and the boots at the hands and the feet (see {@link LimbFx}). */
    private void limbEffects(Player player, Worn state) {
        Cosmetic gloves = state.shown(Slot.REKAWICE);
        Cosmetic boots = state.shown(Slot.BUTY);
        if (gloves == null && boots == null) {
            return;
        }
        Location at = player.getLocation();
        Viewers viewers = onBody(player, state);
        float body = Float.isNaN(state.body) ? at.getYaw() : state.body;
        if (boots != null) {
            CosmeticLook.limbs(boots, viewers, at, LimbFx.feet(body), tick, 0);
        }
        if (gloves != null) {
            for (boolean own : new boolean[] {false, true}) {
                handEffects(player, state, gloves, viewers.only(own), own ? state.motion.own() : state.motion.seen());
            }
        }
    }

    /** The effects of the gloves for those who see the arms held like this. */
    private void handEffects(Player player, Worn state, Cosmetic gloves, Viewers viewers, Posture posture) {
        Location at = player.getLocation();
        float body = Float.isNaN(state.body) ? at.getYaw() : state.body;
        boolean sneaking = sneaking(player);
        List<AuraPattern.Offset> hands = List.of(
                LimbFx.place(GearPose.hand(1, sneaking, posture), body),
                LimbFx.place(GearPose.hand(-1, sneaking, posture), body));
        CosmeticLook.limbs(gloves, viewers, at, hands, tick, 2);
        Particle spark = CosmeticLook.spark(gloves);
        if (spark != null && state.motion.struck()) {
            AuraPattern.Offset fist = hands.get(state.motion.rightSwings() ? 0 : 1);
            viewers.spawnParticle(
                    spark,
                    at.getX() + fist.x(),
                    at.getY() + fist.y(),
                    at.getZ() + fist.z(),
                    spark == Particle.POOF ? 3 : 6, // puffs are big, and rise past the face
                    0.08,
                    0.08,
                    0.08,
                    0.02,
                    null,
                    false);
        }
    }

    /** Whether the game holds the player's body bent. Flying, the same key only brings them down. */
    static boolean sneaking(Player player) {
        return player.getPose() == Pose.SNEAKING;
    }

    /** Where a riding display sits on the server: on top of the player, like the game seats it. */
    static Location seat(Player player, float yaw) {
        Location at = player.getLocation();
        return new Location(at.getWorld(), at.getX(), at.getY() + player.getHeight(), at.getZ(), yaw, 0);
    }

    /** The pet a player has out, or null: one of our models needs the resource pack, unless an animal stands for it. */
    private static Cosmetic pet(Cosmetics cosmetics, Slot slot, boolean hidden, boolean pack) {
        return hidden
                ? null
                : wearing(cosmetics, slot)
                        .filter(pet -> pack || CosmeticLook.pet(pet).isPresent())
                        .orElse(null);
    }

    /** A walking pet walks on the ground after the player, and stops when it is close. */
    private void updateWalker(Player player, Worn state, Cosmetic pet, boolean pack) {
        Location at = player.getLocation();
        if (pet != state.pet || !fits(state.petEntity, at) || state.petRig != null && state.petRig.lost(at)) {
            removeWalker(state);
            state.pet = pet;
            state.petAt = null;
        }
        if (pet == null) {
            return;
        }
        World world = at.getWorld();
        AuraPattern.Offset offset = AuraPattern.walkTarget(state.body);
        AuraPattern.Offset target = new AuraPattern.Offset(at.getX() + offset.x(), at.getY(), at.getZ() + offset.z());
        AuraPattern.Offset now = state.petAt;
        boolean jumps = now == null
                || Math.hypot(now.x() - target.x(), now.z() - target.z()) > PET_SNAP_DISTANCE
                || Math.abs(now.y() - at.getY()) > PET_SNAP_DISTANCE;
        if (jumps) {
            now = new AuraPattern.Offset(target.x(), ground(world, target.x(), target.z(), at.getY()), target.z());
        }
        AuraPattern.Offset next = AuraPattern.walk(now, target);
        double groundY = ground(world, next.x(), next.z(), at.getY());
        double y = Math.abs(groundY - now.y()) > 1.2 ? groundY : now.y() + (groundY - now.y()) * 0.5;
        next = new AuraPattern.Offset(next.x(), y, next.z());
        double dx = next.x() - now.x();
        double dz = next.z() - now.z();
        double moved = Math.hypot(dx, dz);
        float towards =
                moved > 0.01 ? AuraPattern.yaw(dx, dz) : AuraPattern.yaw(at.getX() - next.x(), at.getZ() - next.z());
        double turn = AuraPattern.turnBetween(state.petYaw, towards);
        state.petYaw = jumps ? towards : (float) (state.petYaw + Math.clamp(turn * 0.5, -PET_TURN, PET_TURN));
        state.petAt = next;
        Location place = new Location(world, next.x(), next.y(), next.z(), state.petYaw, 0);
        if (state.petRig == null && state.petEntity == null) {
            if (pack) state.petRig = new PetRig(pet, place);
            else state.petEntity = animal(place, pet);
        }
        if (state.petRig != null) state.petRig.tick(place, moved);
        else if (state.petEntity != null) state.petEntity.teleport(place);
    }

    private static void removeWalker(Worn state) {
        remove(state.petEntity);
        state.petEntity = null;
        if (state.petRig != null) {
            state.petRig.remove();
            state.petRig = null;
        }
    }

    /** Height of the ground under (x, z), looking down from a little over the player's feet. */
    private static double ground(World world, double x, double z, double feetY) {
        RayTraceResult hit = world.rayTraceBlocks(
                new Location(world, x, feetY + 1.2, z), new Vector(0, -1, 0), 5, FluidCollisionMode.NEVER, true);
        return hit == null ? feetY : hit.getHitPosition().getY();
    }

    /** A flying pet flies beside the player, a little late, and looks where they look. */
    private void updateFlyer(Player player, Worn state, Cosmetic flyer, boolean pack) {
        Location at = player.getLocation();
        if (flyer != state.flyer || !fits(state.flyerEntity, at) || state.flyerRig != null && state.flyerRig.lost(at)) {
            removeFlyer(state);
            state.flyer = flyer;
            state.flyerAt = null;
        }
        if (flyer == null) {
            return;
        }
        AuraPattern.Offset before = state.flyerAt;
        state.flyerYaw = before == null ? at.getYaw() : AuraPattern.petYaw(state.flyerYaw, at.getYaw());
        AuraPattern.Offset offset = CosmeticLook.bigPet(flyer)
                ? AuraPattern.bigPet(state.flyerYaw, tick)
                : AuraPattern.pet(state.flyerYaw, tick);
        AuraPattern.Offset lead = ahead(state);
        AuraPattern.Offset target = new AuraPattern.Offset(
                at.getX() + offset.x() + lead.x(),
                at.getY() + offset.y() + lead.y(),
                at.getZ() + offset.z() + lead.z());
        state.flyerAt = follow(before, target, FLOAT_FOLLOW);
        AuraPattern.Offset now = state.flyerAt;
        Location place = new Location(at.getWorld(), now.x(), now.y(), now.z(), state.flyerYaw, 0);
        if (state.flyerRig == null && state.flyerEntity == null) {
            if (pack) state.flyerRig = new PetRig(flyer, place);
            else state.flyerEntity = animal(place, flyer);
        }
        if (state.flyerEntity != null) {
            state.flyerEntity.teleport(place);
        }
        if (state.flyerRig == null) {
            return;
        }
        state.flyerRig.tick(place, before == null ? 0 : Math.max(0, AuraPattern.ahead(before, now, state.flyerYaw)));
        Particle falls = CosmeticLook.petParticle(flyer);
        if (falls != null && tick % 9 == 0) {
            viewers(player, at).spawnParticle(falls, now.x(), now.y(), now.z(), 1, 0.2, 0.1, 0.2, 0, null, true);
        }
    }

    private static void removeFlyer(Worn state) {
        remove(state.flyerEntity);
        state.flyerEntity = null;
        if (state.flyerRig != null) {
            state.flyerRig.remove();
            state.flyerRig = null;
        }
    }

    /** The cape hangs from the shoulders and swings back with the player's speed. */
    private void updateBack(Player player, Worn state, Cosmetic back) {
        Location at = player.getLocation();
        if (back != state.back || !fits(state.backDisplay, at)) {
            removeBack(state);
            if (back != null) {
                state.capeHidden = false;
                if (back.mount() == BackMount.WINGS3D) {
                    float scale = CosmeticLook.wingScale(back);
                    state.backDisplay = display(at, model(back.model() + "_l"), scale);
                    state.wingDisplay = display(at, model(back.model() + "_p"), scale);
                    state.wings = null;
                } else {
                    state.backDisplay = display(at, model(back.model()), 1);
                }
                if (state.rode) {
                    state.backDisplay.setTeleportDuration(1);
                    if (state.wingDisplay != null) {
                        state.wingDisplay.setTeleportDuration(1);
                    }
                }
            }
            state.back = back;
        }
        if (state.backDisplay == null) {
            return;
        }
        float yaw = state.body;
        double headTurn = AuraPattern.turnBetween(yaw, at.getYaw());
        boolean hide = (back.mount() == BackMount.PACK
                        ? AuraPattern.hidePack(state.capeHidden, at.getPitch(), headTurn)
                        : AuraPattern.hideCape(state.capeHidden, at.getPitch(), headTurn))
                || player.isSwimming()
                || player.isGliding();
        if (state.capeHidden != hide) {
            state.capeHidden = hide;
            state.resend = true;
            for (ItemDisplay part : new ItemDisplay[] {state.backDisplay, state.wingDisplay}) {
                if (part == null) {
                    continue;
                }
                if (hide) player.hideEntity(plugin, part);
                else player.showEntity(plugin, part);
            }
        }
        double rad = Math.toRadians(yaw);
        double backX = Math.sin(rad);
        double backZ = -Math.cos(rad);
        boolean sneaking = sneaking(player);
        if (back.mount() == BackMount.WINGS3D) {
            updateWings(player, state, back, yaw, sneaking, backX, backZ);
            return;
        }
        double top = sneaking ? CAPE_TOP_SNEAKING : CAPE_TOP;
        double behind =
                (sneaking ? CAPE_BEHIND + 0.12 : CAPE_BEHIND) + (back.mount() == BackMount.PACK ? PACK_BEHIND : 0);
        AuraPattern.Offset lead = ahead(state);
        Location hook = new Location(
                at.getWorld(),
                at.getX() + backX * behind + lead.x(),
                at.getY() + top + lead.y(),
                at.getZ() + backZ * behind + lead.z(),
                yaw,
                0);
        state.backDisplay.teleport(hook);
        if (tick % 2 == 0) {
            boolean stiff = back.mount() == BackMount.PACK;
            double swing = stiff
                    ? (sneaking ? PACK_SNEAK_TILT : 0)
                    : AuraPattern.capeSwing(state.speed, tick, sneaking, state.velocity.y());
            double sway = stiff ? 0 : AuraPattern.capeSway(state.speed, tick);
            Quaternionf turn = new Quaternionf().rotateZ((float) sway).rotateX((float) swing);
            // Hang from the top edge: move the turned model so its top stays at the shoulders.
            Vector3f topEdge = turn.transform(new Vector3f(0, CAPE_HALF_HEIGHT, 0));
            Glide.to(
                    state.backDisplay,
                    new Transformation(topEdge.negate(), turn, new Vector3f(1, 1, 1), new Quaternionf()),
                    2);
        }
        if (tick % 5 == 0) {
            CosmeticLook.capeParticle(back, viewers(player, at), hook.clone().add(backX * 0.15, -0.6, backZ * 0.15));
        }
    }

    /**
     * 3D wings: both wings sit at the same place (on top of the player when riding, else at the
     * shoulder blades) and each is turned around its joint with the body by {@link WingFlow}.
     */
    private void updateWings(
            Player player, Worn state, Cosmetic wings, float yaw, boolean sneaking, double backX, double backZ) {
        Location at = player.getLocation();
        double top = sneaking ? CAPE_TOP_SNEAKING : CAPE_TOP;
        double behind = WING_BEHIND + (sneaking ? 0.12 : 0);
        Vector3f base;
        if (state.rode) {
            Location seat = Gear.turned(seat(player, AuraPattern.capeYaw(yaw, state.bodySpeed)), state.motion.seen());
            state.backDisplay.teleport(seat);
            state.wingDisplay.teleport(seat);
            double under = (sneaking ? CAPE_UNDER_TOP_SNEAKING : CAPE_UNDER_TOP) + WING_DROP;
            base = new Vector3f(0, (float) -under, (float) -(behind + AuraPattern.capeTurnGap(state.bodySpeed)));
        } else {
            AuraPattern.Offset lead = ahead(state);
            Location hook = new Location(
                    at.getWorld(),
                    at.getX() + backX * behind + lead.x(),
                    at.getY() + top - WING_DROP + lead.y(),
                    at.getZ() + backZ * behind + lead.z(),
                    yaw,
                    0);
            state.backDisplay.teleport(hook);
            state.wingDisplay.teleport(hook);
            base = new Vector3f();
        }
        boolean fresh = state.wings == null;
        if (fresh) {
            state.wings = new WingFlow();
        }
        WingPose pose = state.wings.tick(state.speed, state.velocity.y(), sneaking, player.isSprinting());
        // The body of somebody who begins to sneak bends in a moment.
        boolean bends = state.wingsLow != sneaking;
        state.wingsLow = sneaking;
        if (fresh || bends || tick % WingFlow.STEP == 0) {
            float scale = CosmeticLook.wingScale(wings);
            int ticks = fresh ? 0 : bends ? 1 : WingFlow.GLIDE;
            poseWing(state.backDisplay, 1, pose, base, scale, ticks);
            poseWing(state.wingDisplay, -1, pose, base, scale, ticks);
        }
        if (tick % 6 == 0) {
            // From the middle of one wing or the other, wherever it is folded to.
            double along = WING_SPARKS * CosmeticLook.wingScale(wings);
            double out = WING_APART + along * Math.cos(pose.fold());
            Vector3f spot = new Vector3f(
                    (float) (tick % 12 == 0 ? out : -out),
                    (float) (top - WING_DROP + WING_SPARKS_HEIGHT + along * Math.sin(pose.lift())),
                    (float) (behind + along * Math.sin(pose.fold())));
            AuraPattern.Offset place = LimbFx.place(spot, yaw);
            CosmeticLook.capeParticle(wings, onBody(player, state), at.clone().add(place.x(), place.y(), place.z()));
        }
    }

    /**
     * Turns one wing around its joint with the body, in this many ticks. The wing with {@code side} 1 reaches towards
     * the display's +x and its joint is the model's edge at -x; the other one is its mirror image.
     */
    private static void poseWing(ItemDisplay wing, int side, WingPose pose, Vector3f base, float scale, int ticks) {
        Quaternionf turn = new Quaternionf().rotateY(side * pose.fold()).rotateZ(side * pose.lift());
        Vector3f joint = new Vector3f(-side * 0.5f * scale, WING_HINGE_HEIGHT * scale, 0);
        Vector3f shift = new Vector3f(base).add(side * WING_APART, 0, 0).sub(turn.transform(joint));
        Glide.to(wing, new Transformation(shift, turn, new Vector3f(scale, scale, scale), new Quaternionf()), ticks);
    }

    /** A spark off the cape, from anywhere on the cloth as it flies now. */
    private void capeSparks(Player player, Worn state, Cosmetic back) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        Vector3f spot = gear.onCape(
                player,
                random.nextDouble(CAPE_SPARKS_FROM, CAPE_SPARKS_TO),
                random.nextDouble(-CAPE_SPARKS_SIDE, CAPE_SPARKS_SIDE));
        if (spot != null) {
            AuraPattern.Offset place = LimbFx.place(spot, state.body);
            CosmeticLook.capeParticle(
                    back, onBody(player, state), player.getLocation().add(place.x(), place.y(), place.z()));
        }
    }

    /**
     * Riding ornament: the display sits on top of the player facing south, and the ornament is
     * moved from there (in world directions) and turned in its transformation.
     */
    private void rideFloating(Player player, Worn state, Cosmetic floating) {
        state.floatingDisplay.teleport(seat(player, 0));
        if (tick % 2 != 0) {
            return;
        }
        AuraPattern.Offset offset = floatingPlace(player, state, floating);
        Vector3f shift =
                new Vector3f((float) offset.x(), (float) (offset.y() - player.getHeight()), (float) offset.z());
        Transformation pose = new Transformation(
                shift,
                new Quaternionf().rotateY((float) Math.toRadians(-floatingYaw(player, floating))),
                new Vector3f(1, 1, 1),
                new Quaternionf());
        Glide.to(state.floatingDisplay, pose, 2);
    }

    /** Where an ornament is now, from the feet of its player. */
    private AuraPattern.Offset floatingPlace(Player player, Worn state, Cosmetic floating) {
        return CosmeticLook.hovers(floating)
                ? AuraPattern.hover(tick, sneaking(player))
                : AuraPattern.orbit(tick, sneaking(player), state.around);
    }

    /** One over the head is turned like the head, one that circles spins. */
    private float floatingYaw(Player player, Cosmetic floating) {
        return CosmeticLook.hovers(floating) ? player.getLocation().getYaw() : tick * FLOAT_SPIN % 360;
    }

    /** A floating ornament flies after the player: over the head, or circling around it. */
    private void updateFloating(Player player, Worn state, Cosmetic floating) {
        Location at = player.getLocation();
        if (floating != state.floating || !fits(state.floatingDisplay, at)) {
            remove(state.floatingDisplay);
            state.floatingDisplay = null;
            if (floating != null) {
                state.floatingDisplay = display(at, model(floating.model()), 1);
                if (state.rode) {
                    state.floatingDisplay.setTeleportDuration(1);
                }
            }
            state.floating = floating;
            state.floatingAt = null;
            state.around = state.body;
        }
        if (state.floatingDisplay == null) {
            return;
        }
        state.around += AuraPattern.turnBetween(state.around, state.body) * FLOAT_TURN;
        if (state.rode) {
            rideFloating(player, state, floating);
            return;
        }
        AuraPattern.Offset offset = floatingPlace(player, state, floating);
        AuraPattern.Offset lead = ahead(state);
        AuraPattern.Offset target = new AuraPattern.Offset(
                at.getX() + offset.x() + lead.x(),
                at.getY() + offset.y() + lead.y(),
                at.getZ() + offset.z() + lead.z());
        state.floatingAt = follow(state.floatingAt, target, FLOAT_FOLLOW);
        AuraPattern.Offset now = state.floatingAt;
        state.floatingDisplay.teleport(
                new Location(at.getWorld(), now.x(), now.y(), now.z(), floatingYaw(player, floating), 0));
    }

    /** How far the player moves in {@link #LEAD_TICKS}, going on as they move now. */
    private static AuraPattern.Offset ahead(Worn state) {
        AuraPattern.Offset v = state.velocity;
        return new AuraPattern.Offset(v.x() * LEAD_TICKS, v.y() * LEAD_TICKS, v.z() * LEAD_TICKS);
    }

    private static AuraPattern.Offset follow(AuraPattern.Offset current, AuraPattern.Offset target, double factor) {
        if (current == null
                || Math.abs(current.x() - target.x())
                                + Math.abs(current.y() - target.y())
                                + Math.abs(current.z() - target.z())
                        > SNAP_DISTANCE) {
            return target;
        }
        return AuraPattern.towards(current, target, factor);
    }

    private static ItemStack model(String path) {
        return Pack.withModel(ItemStack.of(Material.PAPER), path);
    }

    private static void removeBack(Worn state) {
        remove(state.backDisplay);
        state.backDisplay = null;
        remove(state.wingDisplay);
        state.wingDisplay = null;
    }

    static Optional<Cosmetic> wearing(Cosmetics cosmetics, Slot slot) {
        return cosmetics.worn(slot.id()).flatMap(Cosmetic::byId).filter(c -> c.slot() == slot);
    }

    /** False if the entity is gone or in another world than the player (it is spawned again). */
    static boolean fits(Entity entity, Location at) {
        return entity == null || (entity.isValid() && entity.getWorld().equals(at.getWorld()));
    }

    private static ItemDisplay display(Location at, ItemStack stack, float scale) {
        return display(at, stack, scale, true);
    }

    /** @param visible false for a display that nobody sees until it is shown to them */
    static ItemDisplay display(Location at, ItemStack stack, float scale, boolean visible) {
        Consumer<ItemDisplay> setup = display -> {
            display.setPersistent(false);
            display.setVisibleByDefault(visible);
            display.addScoreboardTag(TAG);
            display.setItemStack(stack);
            display.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            display.setBillboard(Display.Billboard.FIXED);
            display.setTeleportDuration(MOVE_TICKS);
            display.setTransformation(new Transformation(
                    new Vector3f(), new AxisAngle4f(), new Vector3f(scale, scale, scale), new AxisAngle4f()));
        };
        return at.getWorld().spawn(at, ItemDisplay.class, setup);
    }

    /** The Minecraft animal of a pet. */
    private static LivingEntity animal(Location at, Cosmetic pet) {
        Class<? extends Entity> type =
                CosmeticLook.pet(pet).map(EntityType::getEntityClass).orElse(null);
        if (type == null) {
            return null;
        }
        Consumer<Entity> setup = entity -> {
            entity.setPersistent(false);
            entity.addScoreboardTag(TAG);
            entity.setSilent(true);
            entity.setInvulnerable(true);
            entity.setGravity(false);
            if (entity instanceof LivingEntity living) {
                living.setAI(false);
                living.setCollidable(false);
                AttributeInstance scale = living.getAttribute(Attribute.SCALE);
                if (scale != null) {
                    scale.setBaseValue(CosmeticLook.petScale(pet));
                }
            }
            if (entity instanceof Bat bat) {
                bat.setAwake(true);
            }
            if (entity instanceof Ageable ageable) {
                ageable.setBaby();
                ageable.setAgeLock(true);
            }
        };
        Entity spawned = at.getWorld().spawn(at, type, setup::accept);
        return spawned instanceof LivingEntity living ? living : null;
    }

    private static void clear(Worn state) {
        removeBack(state);
        remove(state.floatingDisplay);
        removeWalker(state);
        removeFlyer(state);
    }

    private static void remove(Entity entity) {
        if (entity != null) {
            entity.remove();
        }
    }

    private static boolean ours(Entity entity) {
        return entity.getScoreboardTags().contains(TAG);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    void onTeleport(PlayerTeleportEvent event) {
        Location from = event.getFrom();
        Location to = event.getTo();
        Worn state = worn.get(event.getPlayer().getUniqueId());
        if (state != null) {
            state.stepped = to.clone();
            state.motion.jump(event.getPlayer().getPing());
        }
        if (state != null
                && (!from.getWorld().equals(to.getWorld())
                        || from.distanceSquared(to) > TELEPORT_DISTANCE * TELEPORT_DISTANCE)) {
            state.leftFrom = from.clone();
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    void onQuit(PlayerQuitEvent event) {
        items.sweep(event.getPlayer(), true);
        unseen.forget(event.getPlayer().getUniqueId());
        suits.forget(event.getPlayer().getUniqueId());
        gear.forget(event.getPlayer().getUniqueId());
        hands.forget(event.getPlayer().getUniqueId());
        Worn state = worn.remove(event.getPlayer().getUniqueId());
        if (state != null) {
            clear(state);
        }
    }

    // Our items stay where they are put: they cannot be moved, dropped or lost, and they do not
    // stay in a saved inventory.

    @EventHandler(priority = EventPriority.LOWEST)
    void onWornClick(InventoryClickEvent event) {
        int button = event.getHotbarButton();
        if (items.is(event.getCurrentItem())
                || items.is(event.getCursor())
                || (button >= 0 && items.is(event.getWhoClicked().getInventory().getItem(button)))) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    void onWornDrop(PlayerDropItemEvent event) {
        if (items.is(event.getItemDrop().getItemStack())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    void onWornDeath(PlayerDeathEvent event) {
        event.getDrops().removeIf(items::is);
    }

    /** Wings are looks only: nobody glides with them. */
    @EventHandler(priority = EventPriority.LOWEST)
    void onWornGlide(EntityToggleGlideEvent event) {
        if (event.isGliding()
                && event.getEntity() instanceof Player player
                && items.is(player.getInventory().getItem(EquipmentSlot.CHEST))) {
            event.setCancelled(true);
        }
    }

    /** Real armour was put on over ours (the game swaps them into the hand): take ours away. */
    @EventHandler(priority = EventPriority.MONITOR)
    void onWornSwap(PlayerArmorChangeEvent event) {
        if (items.is(event.getOldItem()) && !items.is(event.getNewItem())) {
            Player player = event.getPlayer();
            server.getScheduler().runTask(plugin, () -> {
                if (player.isOnline()) {
                    items.sweep(player, false);
                }
            });
        }
    }

    /** Left in the saved inventory by a crash: gone before anyone sees it. */
    @EventHandler(priority = EventPriority.LOWEST)
    void onWornJoin(PlayerJoinEvent event) {
        items.sweep(event.getPlayer(), true);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    void onSwing(PlayerArmSwingEvent event) {
        Worn state = worn.get(event.getPlayer().getUniqueId());
        if (state != null) {
            Limbs.swing(state.motion, event.getPlayer(), event.getHand(), System.nanoTime());
        }
    }

    /** The game of a player ended one of its ticks: it has told of where they went in it. */
    @EventHandler(priority = EventPriority.MONITOR)
    void onStep(ClientTickEndEvent event) {
        Worn state = worn.get(event.getPlayer().getUniqueId());
        if (state != null) {
            Location now = event.getPlayer().getLocation();
            Location last = state.stepped == null ? now : state.stepped;
            state.stepped = now;
            state.motion.step(Math.hypot(now.getX() - last.getX(), now.getZ() - last.getZ()), System.nanoTime());
        }
    }

    /** What a player wears bends with them: it is sent on its way before their body is (see {@link Gear#bend}). */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    void onSneak(PlayerToggleSneakEvent event) {
        Player player = event.getPlayer();
        Worn state = worn.get(player.getUniqueId());
        if (state == null
                || !state.rode
                || sneaking(player) == event.isSneaking()
                || !bends(player, event.isSneaking())) {
            return;
        }
        state.motion.bend(event.isSneaking());
        gear.bend(player, event.isSneaking(), state.motion);
    }

    /** Whether the game bends the body of a player who presses the key, or lets a bent one stand up. */
    private static boolean bends(Player player, boolean sneaking) {
        if (sneaking) {
            return player.getPose() == Pose.STANDING && !player.isFlying() && !player.isInsideVehicle();
        }
        BoundingBox upright = player.getBoundingBox();
        return !player.wouldCollideUsing(upright.expand(0, 0, 0, 0, HEIGHT - upright.getHeight(), 0));
    }

    /** In another world, and after a death, the game of a player makes them anew. */
    @EventHandler(priority = EventPriority.MONITOR)
    void onWorld(PlayerChangedWorldEvent event) {
        Worn state = worn.get(event.getPlayer().getUniqueId());
        if (state != null) {
            state.motion.stop();
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    void onRespawn(PlayerRespawnEvent event) {
        Worn state = worn.get(event.getPlayer().getUniqueId());
        if (state != null) {
            state.motion.stop();
        }
    }

    /** A blow shakes the arms and the legs of whom it hits, like in the game. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    void onHurt(EntityDamageEvent event) {
        Worn state = worn.get(event.getEntity().getUniqueId());
        if (state != null) {
            state.shaken = true;
        }
    }

    /** The hub or a game hides a player from somebody: with the next tick what they wear is hidden too. */
    @EventHandler(priority = EventPriority.MONITOR)
    void onHide(PlayerHideEntityEvent event) {
        if (event.getEntity() instanceof Player owner) {
            unseen.hide(event.getPlayer().getUniqueId(), owner.getUniqueId());
            Worn state = worn.get(owner.getUniqueId());
            if (state != null) {
                state.veiled = List.of();
            }
        }
    }

    /** The player is back in sight, and so is what they wear, but for what only they see themselves. */
    @EventHandler(priority = EventPriority.MONITOR)
    void onShow(PlayerShowEntityEvent event) {
        if (!(event.getEntity() instanceof Player owner)) {
            return;
        }
        Player viewer = event.getPlayer();
        unseen.show(viewer.getUniqueId(), owner.getUniqueId());
        Worn state = worn.get(owner.getUniqueId());
        if (state != null) {
            things(owner, state).stream()
                    .filter(Entity::isVisibleByDefault)
                    .forEach(thing -> viewer.showEntity(plugin, thing));
            state.resend = true;
        }
    }

    /** Someone starts seeing a player or their cosmetic: tell them again what rides whom. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    void onTrack(PlayerTrackEntityEvent event) {
        Entity seen = event.getEntity();
        if (seen instanceof Player player) {
            Worn state = worn.get(player.getUniqueId());
            if (state != null) {
                state.resend = true;
            }
        } else if (ours(seen)) {
            // Only the player this cosmetic rides needs telling again, not everyone online.
            int id = seen.getEntityId();
            for (Worn state : worn.values()) {
                if (Arrays.stream(state.riders).anyMatch(rider -> rider == id)) {
                    state.resend = true;
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    void onDamage(EntityDamageEvent event) {
        if (ours(event.getEntity())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    void onBurn(EntityCombustEvent event) {
        if (ours(event.getEntity())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    void onInteract(PlayerInteractEntityEvent event) {
        if (ours(event.getRightClicked())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    void onInteractAt(PlayerInteractAtEntityEvent event) {
        if (ours(event.getRightClicked())) {
            event.setCancelled(true);
        }
    }
}
