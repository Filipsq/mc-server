package pl.mchosting.server.kosmetyki;

import io.papermc.paper.event.player.PlayerArmSwingEvent;
import io.papermc.paper.event.player.PlayerTrackEntityEvent;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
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
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityCombustEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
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
import pl.mchosting.server.api.PlayerProfile;
import pl.mchosting.server.api.ProfileService;

/**
 * Shows what every online player wears: headwear, gloves and boots (shown only, see {@link
 * #updateShown}), aura particles, a swinging cape and a floating ornament as item displays that fly after the player, a pet walking on the ground
 * and a pet flying beside the player. The cape and the ornament ride the player in the players'
 * games only ({@link Riders}), so they never fall behind; on the server nothing rides the player,
 * because a player with passengers cannot be teleported to another world. If that does not work,
 * they follow by moving every tick. Main thread only.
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

    /** A backpack leans with the body of a sneaking player (the game bends the body 0.5 rad). */
    private static final double PACK_SNEAK_TILT = 0.45;

    /** Riding: how far under the top of the player (where riders sit) the cape's top edge is. */
    private static final double CAPE_UNDER_TOP = 0.36;

    private static final double CAPE_UNDER_TOP_SNEAKING = 0.32;

    /** How often riders are told to every viewer again, in ticks (a viewer may have missed it). */
    private static final int RIDERS_RESEND = 20;

    /** How long the game's arm swing lasts. */
    private static final int SWING_TICKS = 6;

    /** Shown-only things are told again this often: the game forgets them when it refreshes the inventory. */
    private static final int SHOWN_RESEND = 20;

    /** How often the wearer alone is shown their things again, in ticks (their inventory may have been re-sent). */
    private static final int SELF_RESEND = 5;

    /** Where headwear, gloves and boots are shown, and which kind of cosmetic goes there. */
    private static final EquipmentSlot[] SHOWN_SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.FEET};

    private static final Slot[] SHOWN_KINDS = {Slot.GLOWA, Slot.REKAWICE, Slot.BUTY};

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

    /** The dragon and the fish bowl (models in the resource pack, see resourcepack/generator.py). */
    private static final float DRAGON_SCALE = 0.8f;

    /** Where a dragon wing joins the body, in blocks from the middle of the model (3 and 2.7 pixels). */
    private static final float WING_HINGE_X = 3 / 16f;

    private static final float WING_HINGE_Y = 2.7f / 16f;
    private static final float BOWL_SCALE = 0.8f;
    private static final float FISH_SCALE = 0.45f;
    private static final double FISH_ORBIT = 0.08;
    private static final double FISH_HEIGHT = -0.07;

    /** Further than this from where it should be, a thing jumps there at once (teleports). */
    private static final double SNAP_DISTANCE = 6;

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
        boolean capeHidden;
        ItemDisplay floatingDisplay;
        LivingEntity petEntity;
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

        /**
         * What is shown in the helmet, chest and boots slots now (see {@link #SHOWN_SLOTS}), whether
         * the player sees it too, and whether to tell everyone again.
         */
        Cosmetic[] shown = new Cosmetic[3];

        /** The wings shown in the chest slot now, with or without gloves. */
        Cosmetic shownWings;

        /**
         * The server may just have sent the wearer their real inventory (it does after a click
         * in a menu or a cancelled click in the world), which wipes the shown things from their
         * own game: show them to the wearer again at once.
         */
        boolean selfResend;

        /** The glove shown to the wearer in their empty hand (first person), and in which hotbar slot. */
        Cosmetic hand;

        int handSlot;

        boolean[] shownSelf = new boolean[3];
        boolean shownResend;

        /** For the boots: whether the player stood on the ground a tick ago, and how fast they fell. */
        boolean grounded = true;

        double fallSpeed;
    }

    private final org.bukkit.plugin.Plugin plugin;
    private final Server server;
    private final ProfileService profiles;
    private final Map<UUID, Worn> worn = new HashMap<>();
    private long tick;

    private final TryOns tryOns;
    private final Riders riders;

    Wearers(org.bukkit.plugin.Plugin plugin, ProfileService profiles, TryOns tryOns, Riders riders) {
        this.plugin = plugin;
        this.server = plugin.getServer();
        this.profiles = profiles;
        this.tryOns = tryOns;
        this.riders = riders;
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
                for (int i = 0; i < SHOWN_SLOTS.length; i++) {
                    updateShown(player, state, i, null, null);
                }
                releaseHand(player, state, null);
            }
        }
        worn.values().forEach(Wearers::clear);
        worn.clear();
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
        Cosmetics cosmetics = TryOns.apply(
                profiles.profile(player.getUniqueId())
                        .map(PlayerProfile::cosmetics)
                        .orElse(Cosmetics.NONE),
                tryOns.current(player.getUniqueId(), System.currentTimeMillis()));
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
            state.back = null;
            remove(state.floatingDisplay);
            state.floatingDisplay = null;
            state.floating = null;
            state.rode = ride;
        }

        Optional<Cosmetic> aura = hidden ? Optional.empty() : wearing(cosmetics, Slot.AURA);
        if (aura.isPresent() && tick % 2 == 0) {
            CosmeticLook.aura(aura.get(), player.getWorld(), at, tick);
        }

        boolean lying = player.isGliding() || player.isSwimming() || player.isSleeping();
        Cosmetic back =
                hidden || !pack ? null : wearing(cosmetics, Slot.PELERYNA).orElse(null);
        Cosmetic wings = back != null && back.mount() == BackMount.WINGS ? back : null;
        updateBack(player, state, lying || wings != null ? null : back);
        Cosmetic floating = hidden
                ? null
                : wearing(cosmetics, Slot.NAKRYCIE)
                        .filter(c -> pack || !CosmeticLook.hasModel(c))
                        .orElse(null);
        updateFloating(player, state, floating);

        updateWalker(player, state, hidden ? null : wearing(cosmetics, Slot.PET).orElse(null));
        Cosmetic flyer = hidden
                ? null
                : wearing(cosmetics, Slot.LATAJACY)
                        .filter(c -> pack || !CosmeticLook.hasModel(c))
                        .orElse(null);
        updateFlyer(player, state, flyer);
        Cosmetic handGlove = hidden || !pack ? null : firstPersonGlove(player, cosmetics);
        releaseHand(player, state, handGlove);
        for (int i = 0; i < SHOWN_SLOTS.length; i++) {
            updateShown(
                    player,
                    state,
                    i,
                    hidden || !pack ? null : wearing(cosmetics, SHOWN_KINDS[i]).orElse(null),
                    SHOWN_SLOTS[i] == EquipmentSlot.CHEST ? wings : null);
        }
        showHand(player, state, handGlove);
        state.shownResend = false;
        state.selfResend = false;
        bootSparks(player, state, state.shown[2]);
        if (ride) {
            showRiders(player, state);
        }
    }

    /** Tells the player and everyone who sees them that the cape and the ornament ride them. */
    private void showRiders(Player player, Worn state) {
        int[] ids = Arrays.stream(new Entity[] {state.backDisplay, state.floatingDisplay})
                .filter(e -> e != null)
                .mapToInt(Entity::getEntityId)
                .toArray();
        if (Arrays.equals(ids, state.riders) && !state.resend && tick % RIDERS_RESEND != 0) {
            return;
        }
        state.riders = ids;
        state.resend = false;
        int vehicle = player.getEntityId();
        int[] ownIds = state.capeHidden && state.backDisplay != null ? Arrays.copyOfRange(ids, 1, ids.length) : ids;
        riders.show(player, vehicle, ownIds);
        for (Player viewer : player.getTrackedBy()) {
            riders.show(viewer, vehicle, ids);
        }
    }

    /**
     * Headwear, gloves and boots are only shown: everyone who sees the player is told that the
     * thing is in the helmet, chest or boots slot, and the game draws it on the body and moves it
     * with the head, the arms or the legs. The real inventory is never touched, so games that
     * clear or fill it are not disturbed, and real armour in that slot always wins. The wearer is
     * told too (to see it in F5), except in creative mode, where the game would turn the shown
     * item into a real one.
     */
    private void updateShown(Player player, Worn state, int index, Cosmetic wanted, Cosmetic wantedWings) {
        EquipmentSlot slot = SHOWN_SLOTS[index];
        ItemStack real = player.getInventory().getItem(slot);
        boolean bare = real.isEmpty();
        Cosmetic shown = bare ? wanted : null;
        Cosmetic wings = bare ? wantedWings : null;
        boolean any = shown != null || wings != null;
        boolean self = any && player.getGameMode() != GameMode.CREATIVE;
        boolean chest = slot == EquipmentSlot.CHEST;
        boolean changed = shown != state.shown[index] || (chest && wings != state.shownWings);
        boolean again = any && state.shownResend;
        boolean toViewers = changed || again || (any && tick % SHOWN_RESEND == 0);
        boolean toSelf = self && (changed || again || state.selfResend || tick % SELF_RESEND == 0);
        if (toViewers || toSelf) {
            ItemStack stack = any ? shownItem(shown, wings) : real;
            if (toViewers) {
                for (Player viewer : player.getTrackedBy()) {
                    viewer.sendEquipmentChange(player, slot, stack);
                }
            }
            if (toSelf) {
                player.sendEquipmentChange(player, slot, stack);
            }
        }
        if (state.shownSelf[index] && !self) {
            player.sendEquipmentChange(player, slot, real);
        }
        state.shown[index] = shown;
        state.shownSelf[index] = self;
        if (chest) {
            state.shownWings = wings;
        }
    }

    /**
     * The glove the player should see on their own hand in first person, or null. The game does
     * not draw armour on the first-person arm, so the wearer alone is shown a glove-shaped item in
     * their empty main hand (invisible in third person, where the arm layer is seen instead).
     * Only with an empty hand, outside creative mode and with no menu open.
     */
    private static Cosmetic firstPersonGlove(Player player, Cosmetics cosmetics) {
        if (player.getGameMode() == GameMode.CREATIVE
                || !player.getInventory().getItem(EquipmentSlot.CHEST).isEmpty()
                || !player.getInventory().getItemInMainHand().isEmpty()
                || player.getOpenInventory().getType() != InventoryType.CRAFTING) {
            return null;
        }
        return wearing(cosmetics, Slot.REKAWICE).orElse(null);
    }

    /**
     * Takes the shown glove out of the hand when it should not be there any more, or when the
     * player chose another hotbar slot (their game keeps it in the old one): the real inventory
     * is sent again, and the worn things are shown again right after it.
     */
    private void releaseHand(Player player, Worn state, Cosmetic wanted) {
        if (state.hand == null) {
            return;
        }
        if (wanted != state.hand || player.getInventory().getHeldItemSlot() != state.handSlot) {
            player.updateInventory();
            state.hand = null;
            state.shownResend = true;
        }
    }

    private void showHand(Player player, Worn state, Cosmetic wanted) {
        if (wanted != null && (state.hand == null || state.selfResend || tick % SELF_RESEND == 0)) {
            ItemStack glove = Pack.withModel(ItemStack.of(Material.PAPER), wanted.model() + "_dlon");
            glove.editMeta(meta -> meta.customName(Text.item(wanted.fancyName())));
            player.sendEquipmentChange(player, EquipmentSlot.HAND, glove);
            state.hand = wanted;
            state.handSlot = player.getInventory().getHeldItemSlot();
        }
    }

    /** The item to show; with wings it is one chest item for the wings and the gloves (if any). */
    private static ItemStack shownItem(Cosmetic cosmetic, Cosmetic wings) {
        if (wings != null) {
            ItemStack stack = Pack.withWings(cosmetic == null ? wings.model() : Pack.glovesWithWings(cosmetic, wings));
            stack.editMeta(meta -> meta.customName(Text.item(wings.fancyName())));
            return stack;
        }
        ItemStack stack = switch (cosmetic.slot()) {
            case REKAWICE -> Pack.withLayer(ItemStack.of(Material.LEATHER_CHESTPLATE), cosmetic.model());
            case BUTY -> Pack.withLayer(ItemStack.of(Material.LEATHER_BOOTS), cosmetic.model());
            default -> model(cosmetic.model());
        };
        stack.editMeta(meta -> meta.customName(Text.item(cosmetic.fancyName())));
        return stack;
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
                    at.getWorld()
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
                at.getWorld()
                        .spawnParticle(
                                spark, at.getX(), at.getY() + 0.08, at.getZ(), 2, 0.12, 0.02, 0.12, 0, null, false);
            }
        }
        state.fallSpeed = grounded ? 0 : Math.max(0, -state.velocity.y());
        state.grounded = grounded;
    }

    /** A burst at the hand that hits, for the gloves that have one. */
    private void gloveSparks(Player player, Worn state) {
        Cosmetic gloves = state.shown[1];
        Particle spark = gloves == null ? null : CosmeticLook.spark(gloves);
        if (spark == null) {
            return;
        }
        Location at = player.getLocation();
        double rad = Math.toRadians(at.getYaw());
        double side = player.getMainHand() == MainHand.LEFT ? -0.36 : 0.36;
        double x = at.getX() - Math.sin(rad) * 0.55 - Math.cos(rad) * side;
        double z = at.getZ() + Math.cos(rad) * 0.55 - Math.sin(rad) * side;
        at.getWorld().spawnParticle(spark, x, at.getY() + 1.15, z, 6, 0.08, 0.08, 0.08, 0.02, null, false);
    }

    /** Where a riding display sits on the server: on top of the player, like the game seats it. */
    private static Location seat(Player player, float yaw) {
        Location at = player.getLocation();
        return new Location(at.getWorld(), at.getX(), at.getY() + player.getHeight(), at.getZ(), yaw, 0);
    }

    /** A walking pet walks on the ground after the player, and stops when it is close. */
    private void updateWalker(Player player, Worn state, Cosmetic pet) {
        Location at = player.getLocation();
        if (pet != state.pet || !fits(state.petEntity, at)) {
            remove(state.petEntity);
            state.petEntity = pet == null ? null : pet(at, pet);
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
        state.petEntity.teleport(new Location(world, next.x(), next.y(), next.z(), yaw, 0));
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
            } else if (flyer == Cosmetic.LATAJACY_SMOK) {
                state.flyerParts[0] = display(at, model(flyer.model()), DRAGON_SCALE);
                state.flyerParts[1] = display(at, model(flyer.model() + "_skrzydlo_l"), DRAGON_SCALE);
                state.flyerParts[2] = display(at, model(flyer.model() + "_skrzydlo_p"), DRAGON_SCALE);
                state.flyerParts[1].setInterpolationDuration(2);
                state.flyerParts[2].setInterpolationDuration(2);
            } else if (flyer == Cosmetic.LATAJACY_AKWARIUM) {
                state.flyerParts[0] = display(at, model(flyer.model()), BOWL_SCALE);
                state.flyerParts[1] = display(at, model(flyer.model() + "_rybka"), FISH_SCALE);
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
        } else if (flyer == Cosmetic.LATAJACY_SMOK) {
            Location body = new Location(world, now.x(), now.y(), now.z(), yaw, 0);
            for (ItemDisplay part : state.flyerParts) {
                if (part != null) {
                    part.teleport(body);
                }
            }
            if (tick % 2 == 0) {
                float flap = (float) (Math.sin(tick * 0.25) * 0.55 + 0.15);
                // The wing drawn on the model's left (-x) shows on the display's +x side: the item
                // display turns its item around (180 degrees), so the sides swap.
                wing(state.flyerParts[1], 1, flap);
                wing(state.flyerParts[2], -1, flap);
            }
            if (tick % 8 == 0) {
                world.spawnParticle(Particle.PORTAL, now.x(), now.y(), now.z(), 1, 0.2, 0.1, 0.2, 0, null, true);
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
                world.spawnParticle(
                        Particle.BUBBLE_POP, now.x(), now.y() + 0.12, now.z(), 1, 0.04, 0.02, 0.04, 0, null, true);
            }
        }
    }

    /** Turns a dragon wing up or down around where it joins the body. */
    private static void wing(ItemDisplay wing, int side, float flap) {
        Quaternionf turn = new Quaternionf().rotateZ(side * flap);
        Vector3f hinge = new Vector3f(side * WING_HINGE_X * DRAGON_SCALE, WING_HINGE_Y * DRAGON_SCALE, 0);
        Vector3f shift = new Vector3f(hinge).sub(turn.transform(new Vector3f(hinge)));
        wing.setInterpolationDelay(0);
        wing.setTransformation(new Transformation(
                shift, turn, new Vector3f(DRAGON_SCALE, DRAGON_SCALE, DRAGON_SCALE), new Quaternionf()));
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
                state.backDisplay = display(at, model(back.model()), 1);
                state.backDisplay.setInterpolationDuration(2);
                if (state.rode) {
                    state.backDisplay.setTeleportDuration(1);
                }
            }
            state.back = back;
        }
        if (state.backDisplay == null) {
            return;
        }
        float yaw = state.body;
        boolean hide = AuraPattern.hideCape(state.capeHidden, at.getPitch(), AuraPattern.turnBetween(yaw, at.getYaw()))
                || player.isSwimming()
                || player.isGliding();
        if (state.capeHidden != hide) {
            state.capeHidden = hide;
            state.resend = true;
            if (hide) player.hideEntity(plugin, state.backDisplay);
            else player.showEntity(plugin, state.backDisplay);
        }
        double rad = Math.toRadians(yaw);
        double backX = Math.sin(rad);
        double backZ = -Math.cos(rad);
        boolean sneaking = player.isSneaking();
        if (state.rode) {
            rideBack(player, state, back, AuraPattern.capeYaw(yaw, state.bodySpeed), sneaking, backX, backZ);
            return;
        }
        double top = sneaking ? CAPE_TOP_SNEAKING : CAPE_TOP;
        double behind = sneaking ? CAPE_BEHIND + 0.12 : CAPE_BEHIND;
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
            CosmeticLook.capeParticle(back, at.getWorld(), hook.clone().add(backX * 0.15, -0.6, backZ * 0.15));
        }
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
            double behind = (sneaking ? CAPE_BEHIND + 0.12 : CAPE_BEHIND) + AuraPattern.capeTurnGap(state.bodySpeed);
            double under = sneaking ? CAPE_UNDER_TOP_SNEAKING : CAPE_UNDER_TOP;
            Vector3f shift = new Vector3f(0, (float) -under, (float) -behind).sub(topEdge);
            state.backDisplay.setInterpolationDelay(0);
            state.backDisplay.setTransformation(
                    new Transformation(shift, turn, new Vector3f(1, 1, 1), new Quaternionf()));
        }
        if (tick % 5 == 0) {
            Location at = player.getLocation();
            double top = sneaking ? CAPE_TOP_SNEAKING : CAPE_TOP;
            CosmeticLook.capeParticle(
                    back,
                    at.getWorld(),
                    at.clone().add(backX * (CAPE_BEHIND + 0.15), top - 0.6, backZ * (CAPE_BEHIND + 0.15)));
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
        boolean hovers = CosmeticLook.hovers(floating);
        boolean sneaking = player.isSneaking();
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
                hovers ? AuraPattern.hover(tick, player.isSneaking()) : AuraPattern.orbit(tick, player.isSneaking());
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
    }

    private static Optional<Cosmetic> wearing(Cosmetics cosmetics, Slot slot) {
        return cosmetics.worn(slot.id()).flatMap(Cosmetic::byId).filter(c -> c.slot() == slot);
    }

    /** False if the entity is gone or in another world than the player (it is spawned again). */
    private static boolean fits(Entity entity, Location at) {
        return entity == null || (entity.isValid() && entity.getWorld().equals(at.getWorld()));
    }

    private static ItemDisplay display(Location at, ItemStack stack, float scale) {
        Consumer<ItemDisplay> setup = display -> {
            display.setPersistent(false);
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

    @EventHandler(priority = EventPriority.MONITOR)
    void onQuit(PlayerQuitEvent event) {
        Worn state = worn.remove(event.getPlayer().getUniqueId());
        if (state != null) {
            clear(state);
        }
    }

    private void showSelfAgain(Entity who) {
        Worn state = worn.get(who.getUniqueId());
        if (state != null) {
            state.selfResend = true;
        }
    }

    // After these the server often sends the player their real inventory again (always when the
    // event was cancelled, as the hub and the games do), and the shown things vanish from the
    // wearer's own game until they are shown again.

    @EventHandler(priority = EventPriority.MONITOR)
    void onInteractResync(PlayerInteractEvent event) {
        showSelfAgain(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    void onClickResync(InventoryClickEvent event) {
        showSelfAgain(event.getWhoClicked());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    void onDragResync(InventoryDragEvent event) {
        showSelfAgain(event.getWhoClicked());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    void onCloseResync(InventoryCloseEvent event) {
        showSelfAgain(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    void onDropResync(PlayerDropItemEvent event) {
        showSelfAgain(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    void onSwapResync(PlayerSwapHandItemsEvent event) {
        showSelfAgain(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    void onBreakResync(BlockBreakEvent event) {
        showSelfAgain(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    void onPlaceResync(BlockPlaceEvent event) {
        showSelfAgain(event.getPlayer());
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

    /** Someone starts seeing a player or their cosmetic: tell them again what rides whom. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    void onTrack(PlayerTrackEntityEvent event) {
        Entity seen = event.getEntity();
        if (seen instanceof Player player) {
            Worn state = worn.get(player.getUniqueId());
            if (state != null) {
                state.resend = true;
                state.shownResend = true;
            }
        } else if (ours(seen)) {
            worn.values().forEach(state -> state.resend = true);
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
