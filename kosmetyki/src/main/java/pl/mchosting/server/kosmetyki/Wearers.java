package pl.mchosting.server.kosmetyki;

import com.destroystokyo.paper.event.player.PlayerArmorChangeEvent;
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
import java.util.UUID;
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
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MainHand;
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
 * displays that fly after the player, a pet walking on the ground and a pet flying beside the player. The cape, the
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

    /** How long the game's arm swing lasts. */
    private static final int SWING_TICKS = 6;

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

    /**
     * How many ticks ahead of the player things are placed. The player sees themselves where they
     * are now, but a cosmetic arrives from the server a moment later and glides there over
     * {@link #MOVE_TICKS}; placing it where the player will be by then keeps it on them.
     */
    private static final double LEAD_TICKS = MOVE_TICKS + 1.5;

    /** A walking pet further than this from its player jumps to it. */
    private static final double PET_SNAP_DISTANCE = 12;

    /** The fish bowl (models in the resource pack, see resourcepack/generator.py). */
    private static final float BOWL_SCALE = 0.8f;

    private static final float FISH_SCALE = 0.45f;
    private static final double FISH_ORBIT = 0.08;
    private static final double FISH_HEIGHT = -0.07;

    /** Further than this from where it should be, a thing jumps there at once (teleports). */
    private static final double SNAP_DISTANCE = 6;

    /** Slower than this (blocks a tick, smoothed) a player leaves no trail: they stand. */
    private static final double TRAIL_SPEED = 0.04;

    /** A teleport shorter than this has no effect: it is a small correction, not a journey. */
    private static final double TELEPORT_DISTANCE = 6;

    private static final float MODEL_PET_SCALE = 0.8f;

    /** 3D wings: how far behind the middle of the body their joints are, and how far under the shoulders. */
    private static final double WING_BEHIND = 0.2;

    private static final double WING_DROP = 0.22;

    /** Half of the gap between the joints of the two wings. */
    private static final float WING_APART = 0.05f;

    /** How far over the middle of its model a wing's joint is, for a wing one block wide (wings3d.HINGE). */
    private static final float WING_HINGE_HEIGHT = 0.125f;

    private static final int WING_MOVE_TICKS = 3;

    private static final class Worn {
        Cosmetic back;
        Cosmetic floating;
        Cosmetic pet;
        Cosmetic flyer;
        LivingEntity flyerEntity;
        ItemDisplay[] flyerParts = new ItemDisplay[3];
        AuraPattern.Offset flyerAt;
        AuraPattern.Offset petAt;
        ItemDisplay backDisplay;
        /** The second wing of a pair of 3D wings ({@code backDisplay} is the first). */
        ItemDisplay wingDisplay;

        /** The 3D ornaments of the boots at the right and the left ankle, and the boots they belong to. */
        ItemDisplay[] ankles = new ItemDisplay[2];

        Cosmetic ankleBoots;

        boolean capeHidden;
        ItemDisplay floatingDisplay;
        Entity petEntity;
        /** Where the player left by a teleport: the teleport effect plays there and where they arrive. */
        Location leftFrom;

        AuraPattern.Offset floatingAt;
        AuraPattern.Offset lastFeet;
        AuraPattern.Offset velocity = new AuraPattern.Offset(0, 0, 0);
        double speed;
        /** Which way the body faces ({@link BodyYaw}) and how fast it turns, degrees per tick (smoothed). */
        float body = Float.NaN;

        double bodySpeed;

        /** Ticks left of an arm swing: the body faces where the player looks meanwhile. */
        int swing;
        /** Whether the displays were made for riding (true) or for following (false). */
        boolean rode;

        int[] riders = new int[0];
        boolean resend;

        /** Riders the server itself seated on the player, and for how many ticks more they are news. */
        List<Entity> seated = List.of();

        int news;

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

    Wearers(org.bukkit.plugin.Plugin plugin, TryOns tryOns, Riders riders, Suits suits, EffectSettings effects) {
        this.plugin = plugin;
        this.effects = effects;
        this.server = plugin.getServer();
        this.tryOns = tryOns;
        this.riders = riders;
        this.suits = suits;
        this.items = new WornItems(plugin);
        this.gear = new Gear(plugin);
    }

    /** Who sees the effects of this player at this place (see {@link Viewers}). */
    private Viewers viewers(Player player, Location at) {
        return Viewers.of(player.getUniqueId(), at, effects.hidingOthers());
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
        Optional<Cosmetic> tried = tryOns.current(player.getUniqueId(), System.currentTimeMillis());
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
        state.body = BodyYaw.next(
                bodyBefore,
                head,
                jumped ? 0 : feet.x() - state.lastFeet.x(),
                jumped ? 0 : feet.z() - state.lastFeet.z(),
                state.swing > 0);
        double turned = AuraPattern.turnBetween(bodyBefore, state.body);
        state.bodySpeed = jumped ? 0 : state.bodySpeed * 0.4 + turned * 0.6;
        if (state.swing > 0) {
            state.swing--;
        }
        state.lastFeet = feet;

        boolean ride = riding();
        if (state.rode != ride) {
            // Riding stopped working: make the displays again, placed for following.
            removeBack(state);
            removeAnkles(state);
            state.back = null;
            remove(state.floatingDisplay);
            state.floatingDisplay = null;
            state.floating = null;
            state.rode = ride;
        }

        Optional<Cosmetic> aura = hidden ? Optional.empty() : wearing(cosmetics, Slot.AURA);
        if (aura.isPresent() && tick % 2 == 0) {
            CosmeticLook.aura(aura.get(), viewers(player, at), at, tick);
        }
        Optional<Cosmetic> trail = hidden ? Optional.empty() : wearing(cosmetics, Slot.SLAD);
        if (trail.isPresent() && tick % 2 == 0 && state.speed > TRAIL_SPEED && !player.isInsideVehicle()) {
            CosmeticLook.footprints(trail.get(), viewers(player, at), at, tick);
        }
        // In the fitting room a trail and a teleport effect show themselves, without walking or teleporting.
        if (!hidden && tried.isPresent() && tried.get().slot() == Slot.SLAD && state.speed <= TRAIL_SPEED) {
            if (tick % 2 == 0) {
                double angle = tick * SHOW_TURN;
                Location step = at.clone().add(Math.cos(angle) * SHOW_RADIUS, 0, Math.sin(angle) * SHOW_RADIUS);
                CosmeticLook.footprints(tried.get(), viewers(player, at), step, tick);
            }
        }
        if (!hidden && tried.isPresent() && tried.get().slot() == Slot.TELEPORT && tick % SHOW_EVERY == 0) {
            CosmeticLook.teleport(tried.get(), viewers(player, at), at);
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
        Cosmetic wings = back != null && back.mount() == BackMount.WINGS ? back : null;
        boolean flows = ride && Gear.flows(back);
        updateBack(player, state, lying || wings != null || flows ? null : back);
        Cosmetic floating = hidden
                ? null
                : wearing(cosmetics, Slot.NAKRYCIE)
                        .filter(c -> pack || !CosmeticLook.hasModel(c))
                        .orElse(null);
        updateFloating(player, state, floating);

        Cosmetic walker = hidden
                ? null
                : wearing(cosmetics, Slot.PET)
                        .filter(c -> pack || !CosmeticLook.hasModel(c))
                        .orElse(null);
        updateWalker(player, state, walker);
        Cosmetic flyer = hidden
                ? null
                : wearing(cosmetics, Slot.LATAJACY)
                        .filter(c -> pack || !CosmeticLook.hasModel(c))
                        .orElse(null);
        updateFlyer(player, state, flyer);
        Outfit outfit = hidden || !pack ? Outfit.NONE : suits.outfit(player.getUniqueId());
        for (Shown place : SHOWN) {
            List<Cosmetic> together = new ArrayList<>();
            if (!hidden && pack) {
                place.kinds().forEach(kind -> wearing(cosmetics, kind).ifPresent(together::add));
            }
            if (place.slot() == EquipmentSlot.CHEST && wings != null) {
                together.add(wings);
            }
            updateShown(player, state, place.slot(), together, outfit.worn().get(place.place()));
        }
        Cosmetic boots = state.shown(Slot.BUTY);
        bootSparks(player, state, boots);
        limbEffects(player, state);
        updateAnkles(player, state, lying ? null : boots);
        // A suit and 3D gear are made to ride: following the player from tick to tick they would lag behind the body.
        boolean upright = ride && pack && !hidden && !lying;
        float yaw = AuraPattern.capeYaw(state.body, state.bodySpeed);
        if (suits.update(player, upright, back != null, state.shown(Slot.ZBROJA) != null, yaw, tick)) {
            state.resend = true;
        }
        Map<Slot, Cosmetic> parts = new EnumMap<>(Slot.class);
        if (upright) {
            for (Slot slot : Gear.SLOTS) {
                Cosmetic cosmetic = slot == Slot.PELERYNA ? (flows ? back : null) : state.shown(slot);
                if (!GearPart.of(cosmetic).isEmpty()) {
                    parts.put(slot, cosmetic);
                }
            }
        }
        Gear.Moves moves =
                new Gear.Moves(moved, state.speed, state.velocity.y(), state.bodySpeed, state.shaken, state.swing > 0);
        state.shaken = false;
        if (gear.update(player, parts, moves, yaw, tick)) {
            state.resend = true;
        }
        if (parts.containsKey(Slot.PELERYNA) && tick % 5 == 0) {
            double rad = Math.toRadians(state.body);
            capeSparks(player, back, Math.sin(rad), -Math.cos(rad));
        }
        if (ride) {
            showRiders(player, state);
        }
    }

    /**
     * Tells the player and everyone who sees them what rides the player: the cape, the ornament and the suit. The
     * list replaces the one before, so riders another plugin seated on the player have to be in it too, or the games
     * would drop them where they are.
     */
    private void showRiders(Player player, Worn state) {
        List<Entity> seated = player.getPassengers();
        List<Entity> all = new ArrayList<>(seated);
        for (Entity part : new Entity[] {
            state.backDisplay, state.wingDisplay, state.floatingDisplay, state.ankles[0], state.ankles[1]
        }) {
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
                for (AuraPattern.Offset point : AuraPattern.ring(tick, 10, 0.55, 0.05, 0)) {
                    viewers(player, at)
                            .spawnParticle(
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
                viewers(player, at)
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
        Viewers viewers = viewers(player, at);
        float body = Float.isNaN(state.body) ? at.getYaw() : state.body;
        if (boots != null) {
            CosmeticLook.limbs(boots, viewers, at, LimbFx.points(true, body, false), tick, 0);
        }
        if (gloves != null) {
            CosmeticLook.limbs(gloves, viewers, at, LimbFx.points(false, body, sneaking(player)), tick, 2);
        }
    }

    private static final float ANKLE_SCALE = 0.6f;

    /**
     * The 3D ornaments of boots that have them (a trial: the small wings of the Niebios boots): two
     * displays that ride the player and are held at the ankles, see {@link LimbFx#ankleWing}. Only
     * when riding works, because a display that follows by teleporting would lag behind the feet.
     */
    private void updateAnkles(Player player, Worn state, Cosmetic boots) {
        String model = boots == null || !state.rode ? null : CosmeticLook.ankleModel(boots);
        Location at = player.getLocation();
        if (model == null) {
            boots = null;
        }
        if (boots != state.ankleBoots || !fits(state.ankles[0], at) || !fits(state.ankles[1], at)) {
            removeAnkles(state);
            if (boots != null) {
                for (int i = 0; i < 2; i++) {
                    state.ankles[i] = display(at, model(model), ANKLE_SCALE);
                    state.ankles[i].setTeleportDuration(1);
                    state.ankles[i].setInterpolationDuration(2);
                }
            }
            state.ankleBoots = boots;
            state.resend = true;
        }
        if (boots == null) {
            return;
        }
        boolean sneaking = sneaking(player);
        Location seat = seat(player, state.body);
        for (int i = 0; i < 2; i++) {
            state.ankles[i].teleport(seat);
            if (tick % 2 != 0) {
                continue;
            }
            // In the display's own space +x is the player's left, +z is ahead; foot 0 is the right one.
            int side = i == 0 ? -1 : 1;
            LimbFx.AnkleWing pose = LimbFx.ankleWing(tick, state.speed, i);
            Quaternionf turn = new Quaternionf().rotateX((float) -pose.sweep()).rotateY((float) (-side * pose.splay()));
            Vector3f shift = new Vector3f(
                    (float) (side * (LimbFx.HIP_SIDE + LimbFx.ANKLE_OUT)),
                    (float) (LimbFx.ANKLE_HEIGHT - player.getHeight()),
                    (float) (sneaking ? -LimbFx.SNEAK_BACK : 0));
            state.ankles[i].setInterpolationDelay(0);
            state.ankles[i].setTransformation(new Transformation(
                    shift, turn, new Vector3f(ANKLE_SCALE, ANKLE_SCALE, ANKLE_SCALE), new Quaternionf()));
        }
    }

    private static void removeAnkles(Worn state) {
        for (int i = 0; i < state.ankles.length; i++) {
            remove(state.ankles[i]);
            state.ankles[i] = null;
        }
        state.ankleBoots = null;
    }

    /** A burst at the hand that hits, for the gloves that have one. */
    private void gloveSparks(Player player, Worn state) {
        Cosmetic gloves = state.shown(Slot.REKAWICE);
        Particle spark = gloves == null ? null : CosmeticLook.spark(gloves);
        if (spark == null) {
            return;
        }
        Location at = player.getLocation();
        double rad = Math.toRadians(at.getYaw());
        double side = player.getMainHand() == MainHand.LEFT ? -0.36 : 0.36;
        double x = at.getX() - Math.sin(rad) * 0.55 - Math.cos(rad) * side;
        double z = at.getZ() + Math.cos(rad) * 0.55 - Math.sin(rad) * side;
        viewers(player, at).spawnParticle(spark, x, at.getY() + 1.15, z, 6, 0.08, 0.08, 0.08, 0.02, null, false);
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

    /** A walking pet walks on the ground after the player, and stops when it is close. */
    private void updateWalker(Player player, Worn state, Cosmetic pet) {
        Location at = player.getLocation();
        if (pet != state.pet || !fits(state.petEntity, at)) {
            remove(state.petEntity);
            state.petEntity = pet == null
                    ? null
                    : CosmeticLook.pet(pet).isPresent()
                            ? pet(at, pet)
                            : display(at, model(pet.model()), MODEL_PET_SCALE);
            state.pet = pet;
            state.petAt = null;
        }
        if (state.petEntity == null) {
            return;
        }
        World world = at.getWorld();
        AuraPattern.Offset offset = AuraPattern.walkTarget(player.getBodyYaw());
        AuraPattern.Offset target = new AuraPattern.Offset(at.getX() + offset.x(), at.getY(), at.getZ() + offset.z());
        AuraPattern.Offset now = state.petAt;
        if (now == null
                || Math.hypot(now.x() - target.x(), now.z() - target.z()) > PET_SNAP_DISTANCE
                || Math.abs(now.y() - at.getY()) > PET_SNAP_DISTANCE) {
            now = new AuraPattern.Offset(target.x(), ground(world, target.x(), target.z(), at.getY()), target.z());
        }
        AuraPattern.Offset next = AuraPattern.walk(now, target);
        double groundY = ground(world, next.x(), next.z(), at.getY());
        double y = Math.abs(groundY - now.y()) > 1.2 ? groundY : now.y() + (groundY - now.y()) * 0.5;
        next = new AuraPattern.Offset(next.x(), y, next.z());
        double dx = next.x() - now.x();
        double dz = next.z() - now.z();
        float yaw = Math.hypot(dx, dz) > 0.01
                ? AuraPattern.yaw(dx, dz)
                : AuraPattern.yaw(at.getX() - next.x(), at.getZ() - next.z());
        state.petAt = next;
        // A model of ours is centred on its display: lift it so that its feet stand on the ground.
        double lift = state.petEntity instanceof ItemDisplay ? MODEL_PET_SCALE / 2 : 0;
        state.petEntity.teleport(new Location(world, next.x(), next.y() + lift, next.z(), yaw, 0));
    }

    /** Height of the ground under (x, z), looking down from a little over the player's feet. */
    private static double ground(World world, double x, double z, double feetY) {
        RayTraceResult hit = world.rayTraceBlocks(
                new Location(world, x, feetY + 1.2, z), new Vector(0, -1, 0), 5, FluidCollisionMode.NEVER, true);
        return hit == null ? feetY : hit.getHitPosition().getY();
    }

    /**
     * A flying pet flies beside the player, a little late. Minecraft animals fly by themselves; the
     * dragon flaps its wings and the fish swims around its bowl.
     */
    private void updateFlyer(Player player, Worn state, Cosmetic flyer) {
        Location at = player.getLocation();
        boolean model = flyer != null && CosmeticLook.pet(flyer).isEmpty();
        if (flyer != state.flyer || !fits(state.flyerEntity, at) || !fits(state.flyerParts[0], at)) {
            removeFlyer(state);
            if (flyer != null && !model) {
                state.flyerEntity = pet(at, flyer);
            } else if (CosmeticLook.winged(flyer)) {
                List<GearPart> parts = CosmeticLook.wingedParts(flyer);
                for (int i = 0; i < parts.size(); i++) {
                    state.flyerParts[i] = display(at, model(parts.get(i).model()), 1);
                    state.flyerParts[i].setInterpolationDuration(2);
                    state.flyerParts[i].setTransformation(GearPose.pet(parts.get(i), 0));
                }
            } else if (flyer == Cosmetic.LATAJACY_AKWARIUM) {
                state.flyerParts[0] = display(at, model(flyer.model()), BOWL_SCALE);
                state.flyerParts[1] = display(at, model(flyer.model() + "_rybka"), FISH_SCALE);
            } else if (flyer != null) {
                state.flyerParts[0] = display(at, model(flyer.model()), MODEL_PET_SCALE);
            }
            state.flyer = flyer;
            state.flyerAt = null;
        }
        if (flyer == null) {
            return;
        }
        float yaw = player.getBodyYaw();
        AuraPattern.Offset offset = model ? AuraPattern.bigPet(yaw, tick) : AuraPattern.pet(yaw, tick);
        AuraPattern.Offset lead = ahead(state);
        AuraPattern.Offset target = new AuraPattern.Offset(
                at.getX() + offset.x() + lead.x(),
                at.getY() + offset.y() + lead.y(),
                at.getZ() + offset.z() + lead.z());
        state.flyerAt = follow(state.flyerAt, target, FLOAT_FOLLOW);
        AuraPattern.Offset now = state.flyerAt;
        World world = at.getWorld();
        if (state.flyerEntity != null) {
            state.flyerEntity.teleport(new Location(world, now.x(), now.y(), now.z(), yaw, 0));
        } else if (CosmeticLook.winged(flyer)) {
            Location body = new Location(world, now.x(), now.y(), now.z(), yaw, 0);
            for (ItemDisplay part : state.flyerParts) {
                if (part != null) {
                    part.teleport(body);
                }
            }
            if (tick % 2 == 0) {
                float flap = (float) (Math.sin(tick * 0.25) * 0.55 + 0.15);
                List<GearPart> parts = CosmeticLook.wingedParts(flyer);
                for (int i = 1; i < parts.size(); i++) {
                    state.flyerParts[i].setInterpolationDelay(0);
                    state.flyerParts[i].setTransformation(GearPose.pet(parts.get(i), flap));
                }
            }
            if (tick % 8 == 0) {
                viewers(player, player.getLocation())
                        .spawnParticle(
                                CosmeticLook.petParticle(flyer),
                                now.x(),
                                now.y(),
                                now.z(),
                                1,
                                0.2,
                                0.1,
                                0.2,
                                0,
                                null,
                                true);
            }
        } else if (flyer == Cosmetic.LATAJACY_AKWARIUM) {
            state.flyerParts[0].teleport(new Location(world, now.x(), now.y(), now.z(), yaw, 0));
            double angle = tick * 0.09;
            double fishY = now.y() + FISH_HEIGHT + Math.sin(tick * 0.07) * 0.025;
            state.flyerParts[1].teleport(new Location(
                    world,
                    now.x() + Math.cos(angle) * FISH_ORBIT,
                    fishY,
                    now.z() + Math.sin(angle) * FISH_ORBIT,
                    (float) Math.toDegrees(angle),
                    0));
            if (tick % 12 == 0) {
                viewers(player, player.getLocation())
                        .spawnParticle(
                                Particle.BUBBLE_POP,
                                now.x(),
                                now.y() + 0.12,
                                now.z(),
                                1,
                                0.04,
                                0.02,
                                0.04,
                                0,
                                null,
                                true);
            }
        } else {
            state.flyerParts[0].teleport(new Location(world, now.x(), now.y(), now.z(), yaw, 0));
            if (tick % 10 == 0 && CosmeticLook.petParticle(flyer) != null) {
                viewers(player, player.getLocation())
                        .spawnParticle(
                                CosmeticLook.petParticle(flyer),
                                now.x(),
                                now.y(),
                                now.z(),
                                1,
                                0.15,
                                0.1,
                                0.15,
                                0,
                                null,
                                true);
            }
        }
    }

    private static void removeFlyer(Worn state) {
        remove(state.flyerEntity);
        state.flyerEntity = null;
        for (int i = 0; i < state.flyerParts.length; i++) {
            remove(state.flyerParts[i]);
            state.flyerParts[i] = null;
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
                    state.wingDisplay.setInterpolationDuration(WING_MOVE_TICKS);
                    state.backDisplay.setInterpolationDuration(WING_MOVE_TICKS);
                } else {
                    state.backDisplay = display(at, model(back.model()), 1);
                    state.backDisplay.setInterpolationDuration(2);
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
        if (state.rode) {
            rideBack(player, state, back, AuraPattern.capeYaw(yaw, state.bodySpeed), sneaking, backX, backZ);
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
            state.backDisplay.setInterpolationDelay(0);
            state.backDisplay.setTransformation(
                    new Transformation(topEdge.negate(), turn, new Vector3f(1, 1, 1), new Quaternionf()));
        }
        if (tick % 5 == 0) {
            CosmeticLook.capeParticle(back, viewers(player, at), hook.clone().add(backX * 0.15, -0.6, backZ * 0.15));
        }
    }

    /**
     * 3D wings: both wings sit at the same place (on top of the player when riding, else at the
     * shoulder blades) and each is turned around its joint with the body by {@link WingPose}.
     */
    private void updateWings(
            Player player, Worn state, Cosmetic wings, float yaw, boolean sneaking, double backX, double backZ) {
        Location at = player.getLocation();
        double top = sneaking ? CAPE_TOP_SNEAKING : CAPE_TOP;
        double behind = WING_BEHIND + (sneaking ? 0.12 : 0);
        Vector3f base;
        if (state.rode) {
            Location seat = seat(player, AuraPattern.capeYaw(yaw, state.bodySpeed));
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
        if (tick % 2 == 0) {
            WingPose pose = WingPose.of(state.speed, state.velocity.y(), sneaking, player.isSprinting(), tick);
            float scale = CosmeticLook.wingScale(wings);
            poseWing(state.backDisplay, 1, pose, base, scale);
            poseWing(state.wingDisplay, -1, pose, base, scale);
        }
        if (tick % 6 == 0) {
            double reach = CosmeticLook.wingScale(wings) * 0.6 * (tick % 12 == 0 ? 1 : -1);
            CosmeticLook.capeParticle(
                    wings,
                    viewers(player, at),
                    at.clone().add(backX * 0.3 - backZ * reach, top - 0.3, backZ * 0.3 + backX * reach));
        }
    }

    /**
     * Turns one wing around its joint with the body. The wing with {@code side} 1 reaches towards the
     * display's +x and its joint is the model's edge at -x; the other one is its mirror image.
     */
    private static void poseWing(ItemDisplay wing, int side, WingPose pose, Vector3f base, float scale) {
        Quaternionf turn = new Quaternionf().rotateY(side * pose.fold()).rotateZ(side * pose.lift());
        Vector3f joint = new Vector3f(-side * 0.5f * scale, WING_HINGE_HEIGHT * scale, 0);
        Vector3f shift = new Vector3f(base).add(side * WING_APART, 0, 0).sub(turn.transform(joint));
        wing.setInterpolationDelay(0);
        wing.setTransformation(new Transformation(shift, turn, new Vector3f(scale, scale, scale), new Quaternionf()));
    }

    /**
     * Riding cape: the display sits on top of the player turned like their body (see
     * {@link AuraPattern#capeYaw}), and the cape is
     * moved down and back from there in the display's own (turned) space: -z is behind.
     */
    private void rideBack(
            Player player, Worn state, Cosmetic back, float yaw, boolean sneaking, double backX, double backZ) {
        Location seat = seat(player, yaw);
        state.backDisplay.teleport(seat);
        if (tick % 2 == 0) {
            boolean stiff = back.mount() == BackMount.PACK;
            double swing = stiff
                    ? (sneaking ? PACK_SNEAK_TILT : 0)
                    : AuraPattern.capeSwing(state.speed, tick, sneaking, state.velocity.y());
            double sway = stiff ? 0 : AuraPattern.capeSway(state.speed, tick);
            Quaternionf turn = new Quaternionf().rotateZ((float) sway).rotateX((float) swing);
            Vector3f topEdge = turn.transform(new Vector3f(0, CAPE_HALF_HEIGHT, 0));
            double behind = (sneaking ? CAPE_BEHIND + 0.12 : CAPE_BEHIND)
                    + AuraPattern.capeTurnGap(state.bodySpeed)
                    + (stiff ? PACK_BEHIND : 0)
                    + (state.shown(Slot.ZBROJA) == null ? 0 : Gear.OVER_ARMOUR);
            double under = sneaking ? CAPE_UNDER_TOP_SNEAKING : CAPE_UNDER_TOP;
            Vector3f shift = new Vector3f(0, (float) -under, (float) -behind).sub(topEdge);
            state.backDisplay.setInterpolationDelay(0);
            state.backDisplay.setTransformation(
                    new Transformation(shift, turn, new Vector3f(1, 1, 1), new Quaternionf()));
        }
        if (tick % 5 == 0) {
            capeSparks(player, back, backX, backZ);
        }
    }

    private void capeSparks(Player player, Cosmetic back, double backX, double backZ) {
        Location at = player.getLocation();
        double top = sneaking(player) ? CAPE_TOP_SNEAKING : CAPE_TOP;
        CosmeticLook.capeParticle(
                back,
                viewers(player, at),
                at.clone().add(backX * (CAPE_BEHIND + 0.15), top - 0.6, backZ * (CAPE_BEHIND + 0.15)));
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
        boolean hovers = CosmeticLook.hovers(floating);
        boolean sneaking = sneaking(player);
        AuraPattern.Offset offset = hovers ? AuraPattern.hover(tick, sneaking) : AuraPattern.orbit(tick, sneaking);
        float spin = hovers ? player.getLocation().getYaw() : (tick * 4) % 360;
        float scale = hovers ? 0.8f : 0.5f;
        Vector3f shift =
                new Vector3f((float) offset.x(), (float) (offset.y() - player.getHeight()), (float) offset.z());
        state.floatingDisplay.setInterpolationDelay(0);
        state.floatingDisplay.setTransformation(new Transformation(
                shift,
                new Quaternionf().rotateY((float) Math.toRadians(-spin)),
                new Vector3f(scale, scale, scale),
                new Quaternionf()));
    }

    /** A floating ornament flies after the player: over the head, or circling around it. */
    private void updateFloating(Player player, Worn state, Cosmetic floating) {
        Location at = player.getLocation();
        if (floating != state.floating || !fits(state.floatingDisplay, at)) {
            remove(state.floatingDisplay);
            state.floatingDisplay = null;
            if (floating != null) {
                ItemStack stack = model(floating.model());
                state.floatingDisplay = display(at, stack, CosmeticLook.hovers(floating) ? 0.8f : 0.5f);
                if (state.rode) {
                    state.floatingDisplay.setInterpolationDuration(2);
                    state.floatingDisplay.setTeleportDuration(1);
                }
            }
            state.floating = floating;
            state.floatingAt = null;
        }
        if (state.floatingDisplay == null) {
            return;
        }
        if (state.rode) {
            rideFloating(player, state, floating);
            return;
        }
        boolean hovers = CosmeticLook.hovers(floating);
        AuraPattern.Offset offset =
                hovers ? AuraPattern.hover(tick, sneaking(player)) : AuraPattern.orbit(tick, sneaking(player));
        AuraPattern.Offset lead = ahead(state);
        AuraPattern.Offset target = new AuraPattern.Offset(
                at.getX() + offset.x() + lead.x(),
                at.getY() + offset.y() + lead.y(),
                at.getZ() + offset.z() + lead.z());
        state.floatingAt = follow(state.floatingAt, target, FLOAT_FOLLOW);
        AuraPattern.Offset now = state.floatingAt;
        float spin = hovers ? at.getYaw() : (tick * 4) % 360;
        state.floatingDisplay.teleport(new Location(at.getWorld(), now.x(), now.y(), now.z(), spin, 0));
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

    private static LivingEntity pet(Location at, Cosmetic pet) {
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
        removeAnkles(state);
        removeBack(state);
        remove(state.floatingDisplay);
        remove(state.petEntity);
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
        if (state != null
                && (!from.getWorld().equals(to.getWorld())
                        || from.distanceSquared(to) > TELEPORT_DISTANCE * TELEPORT_DISTANCE)) {
            state.leftFrom = from.clone();
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    void onQuit(PlayerQuitEvent event) {
        items.sweep(event.getPlayer(), true);
        suits.forget(event.getPlayer().getUniqueId());
        gear.forget(event.getPlayer().getUniqueId());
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

    /** An arm swing turns the body to where the player looks, like in the game. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    void onSwing(PlayerArmSwingEvent event) {
        Worn state = worn.get(event.getPlayer().getUniqueId());
        if (state != null) {
            state.swing = SWING_TICKS;
            gloveSparks(event.getPlayer(), state);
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
