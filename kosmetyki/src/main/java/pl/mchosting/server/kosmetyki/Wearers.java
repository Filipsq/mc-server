package pl.mchosting.server.kosmetyki;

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
import org.bukkit.event.entity.EntityCombustEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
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
 * Shows what every online player wears: aura particles, a back piece with two swinging ribbons
 * and a floating ornament as item displays that fly after the player, a pet walking on the ground
 * and a pet flying beside the player. They follow by moving every tick instead of riding the player,
 * because a player with passengers cannot be teleported by other plugins. Main thread only.
 */
final class Wearers implements Listener {

    /** Tag on every entity this class spawns, to recognise and clean them up. */
    static final String TAG = "mchosting_kosmetyk";

    private static final int MOVE_TICKS = 2;

    /** Size of a back piece in blocks, and where it sits: behind the back, at the shoulders. */
    private static final float BACK_SCALE = 1.5f;

    private static final double BACK_DISTANCE = 0.32;
    private static final double BACK_HEIGHT = 1.32;
    private static final double BACK_HEIGHT_SNEAKING = 1.08;

    /**
     * The hooks the ribbons hang from, in blocks from the middle of the back piece; must match
     * BACK_HOOK in resourcepack/generator.py (25 and 38 pixels of a 64 pixel picture).
     */
    private static final double RIBBON_X = 25 / 64.0 * BACK_SCALE;

    private static final double RIBBON_Y = (32 - 38) / 64.0 * BACK_SCALE;
    private static final Vector3f RIBBON_SCALE = new Vector3f(1.5f, 1.25f, 1.5f);

    /** How fast things follow their player: part of the way per tick (1 = glued). */
    private static final double BACK_FOLLOW = 0.6;

    private static final double FLOAT_FOLLOW = 0.3;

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
        ItemDisplay[] ribbons = new ItemDisplay[2];
        ItemDisplay floatingDisplay;
        LivingEntity petEntity;
        AuraPattern.Offset backAt;
        AuraPattern.Offset floatingAt;
        AuraPattern.Offset lastFeet;
        double speed;
    }

    private final Server server;
    private final ProfileService profiles;
    private final Map<UUID, Worn> worn = new HashMap<>();
    private long tick;

    Wearers(Server server, ProfileService profiles) {
        this.server = server;
        this.profiles = profiles;
    }

    /** Every tick. */
    void tick() {
        tick++;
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
        Cosmetics cosmetics = profiles.profile(player.getUniqueId())
                .map(PlayerProfile::cosmetics)
                .orElse(Cosmetics.NONE);
        boolean hidden = player.getGameMode() == GameMode.SPECTATOR || player.isInvisible() || player.isDead();
        Worn state = worn.computeIfAbsent(player.getUniqueId(), id -> new Worn());
        Location at = player.getLocation();
        AuraPattern.Offset feet = new AuraPattern.Offset(at.getX(), at.getY(), at.getZ());
        double moved =
                state.lastFeet == null ? 0 : Math.hypot(feet.x() - state.lastFeet.x(), feet.z() - state.lastFeet.z());
        state.speed = moved > 2 ? 0 : state.speed * 0.7 + moved * 0.3;
        state.lastFeet = feet;

        Optional<Cosmetic> aura = hidden ? Optional.empty() : wearing(cosmetics, Slot.AURA);
        if (aura.isPresent() && tick % 2 == 0) {
            CosmeticLook.aura(aura.get(), player.getWorld(), at, tick);
        }

        updateBack(
                player,
                state,
                hidden || !pack ? null : wearing(cosmetics, Slot.SZARFA).orElse(null));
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
        AuraPattern.Offset target =
                new AuraPattern.Offset(at.getX() + offset.x(), at.getY() + offset.y(), at.getZ() + offset.z());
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

    /** The back piece follows the back a little late; its ribbons swing with the player's speed. */
    private void updateBack(Player player, Worn state, Cosmetic back) {
        Location at = player.getLocation();
        if (back != state.back || !fits(state.backDisplay, at) || !fits(state.ribbons[0], at)) {
            removeBack(state);
            if (back != null) {
                state.backDisplay = display(at, model(back.model()), BACK_SCALE);
                for (int i = 0; i < 2; i++) {
                    state.ribbons[i] = display(at, model(back.model() + "_wstega"), 1);
                    state.ribbons[i].setInterpolationDuration(3);
                }
            }
            state.back = back;
            state.backAt = null;
        }
        if (state.backDisplay == null) {
            return;
        }
        float yaw = player.getBodyYaw();
        double rad = Math.toRadians(yaw);
        double backX = Math.sin(rad);
        double backZ = -Math.cos(rad);
        double height = player.isSneaking() ? BACK_HEIGHT_SNEAKING : BACK_HEIGHT;
        AuraPattern.Offset target = new AuraPattern.Offset(
                at.getX() + backX * BACK_DISTANCE, at.getY() + height, at.getZ() + backZ * BACK_DISTANCE);
        state.backAt = follow(state.backAt, target, BACK_FOLLOW);
        AuraPattern.Offset piece = state.backAt;
        state.backDisplay.teleport(new Location(at.getWorld(), piece.x(), piece.y(), piece.z(), yaw, 0));
        if (tick % 6 == 0) {
            CosmeticLook.backSparkle(back, at.getWorld(), new Location(at.getWorld(), piece.x(), piece.y(), piece.z()));
        }
        // The player's right side, for the hooks.
        double rightX = -Math.cos(rad);
        double rightZ = -Math.sin(rad);
        for (int i = 0; i < 2; i++) {
            int side = i == 0 ? -1 : 1;
            ItemDisplay ribbon = state.ribbons[i];
            ribbon.teleport(new Location(
                    at.getWorld(),
                    piece.x() + rightX * RIBBON_X * side,
                    piece.y() + RIBBON_Y,
                    piece.z() + rightZ * RIBBON_X * side,
                    yaw,
                    0));
            if (tick % 2 == 0) {
                double swing = AuraPattern.ribbonSwing(state.speed, tick, side);
                double sway = AuraPattern.ribbonSway(state.speed, tick, side);
                Quaternionf turn = new Quaternionf().rotateZ((float) sway).rotateX((float) swing);
                // Hang from the top edge: move the turned model so its top stays on the hook.
                Vector3f top = turn.transform(new Vector3f(0, 0.5f * RIBBON_SCALE.y, 0));
                ribbon.setInterpolationDelay(0);
                ribbon.setTransformation(
                        new Transformation(top.negate(), turn, new Vector3f(RIBBON_SCALE), new Quaternionf()));
            }
        }
    }

    /** A floating ornament flies after the player: over the head, or circling around it. */
    private void updateFloating(Player player, Worn state, Cosmetic floating) {
        Location at = player.getLocation();
        if (floating != state.floating || !fits(state.floatingDisplay, at)) {
            remove(state.floatingDisplay);
            state.floatingDisplay = null;
            if (floating != null) {
                ItemStack stack =
                        CosmeticLook.floatingItem(floating).map(ItemStack::of).orElseGet(() -> model(floating.model()));
                state.floatingDisplay = display(at, stack, CosmeticLook.hovers(floating) ? 0.8f : 0.5f);
            }
            state.floating = floating;
            state.floatingAt = null;
        }
        if (state.floatingDisplay == null) {
            return;
        }
        boolean hovers = CosmeticLook.hovers(floating);
        AuraPattern.Offset offset =
                hovers ? AuraPattern.hover(tick, player.isSneaking()) : AuraPattern.orbit(tick, player.isSneaking());
        AuraPattern.Offset target =
                new AuraPattern.Offset(at.getX() + offset.x(), at.getY() + offset.y(), at.getZ() + offset.z());
        state.floatingAt = follow(state.floatingAt, target, FLOAT_FOLLOW);
        AuraPattern.Offset now = state.floatingAt;
        float spin = hovers ? at.getYaw() : (tick * 4) % 360;
        state.floatingDisplay.teleport(new Location(at.getWorld(), now.x(), now.y(), now.z(), spin, 0));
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
        for (int i = 0; i < 2; i++) {
            remove(state.ribbons[i]);
            state.ribbons[i] = null;
        }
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
