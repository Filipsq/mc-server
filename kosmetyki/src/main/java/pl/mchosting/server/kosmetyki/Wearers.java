package pl.mchosting.server.kosmetyki;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Ageable;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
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
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;
import pl.mchosting.server.api.Cosmetics;
import pl.mchosting.server.api.PlayerProfile;
import pl.mchosting.server.api.ProfileService;

/**
 * Shows what every online player wears: aura particles, wings and headwear as item displays that
 * follow the player, and a pet. They follow by moving every tick instead of riding the player,
 * because a player with passengers cannot be teleported by other plugins. Main thread only.
 */
final class Wearers implements Listener {

    /** Tag on every entity this class spawns, to recognise and clean them up. */
    static final String TAG = "mchosting_kosmetyk";

    private static final int MOVE_TICKS = 2;

    private static final class Worn {
        Cosmetic wings;
        Cosmetic head;
        Cosmetic pet;
        ItemDisplay wingsDisplay;
        ItemDisplay headDisplay;
        LivingEntity petEntity;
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

        Optional<Cosmetic> aura = hidden ? Optional.empty() : wearing(cosmetics, Slot.AURA);
        if (aura.isPresent() && tick % 2 == 0) {
            CosmeticLook.aura(aura.get(), player.getWorld(), at, tick);
        }

        Cosmetic wings =
                hidden || !pack ? null : wearing(cosmetics, Slot.SKRZYDLA).orElse(null);
        if (wings != state.wings || !fits(state.wingsDisplay, at)) {
            remove(state.wingsDisplay);
            state.wingsDisplay = wings == null ? null : display(at, wings, 1.8f);
            state.wings = wings;
        }
        if (state.wingsDisplay != null) {
            float yaw = player.getBodyYaw();
            double rad = Math.toRadians(yaw);
            // A little behind the back, at chest height.
            double backX = Math.sin(rad) * 0.28;
            double backZ = -Math.cos(rad) * 0.28;
            double height = player.isSneaking() ? 1.05 : 1.3;
            state.wingsDisplay.teleport(
                    new Location(at.getWorld(), at.getX() + backX, at.getY() + height, at.getZ() + backZ, yaw, 0));
        }

        Cosmetic head =
                hidden || !pack ? null : wearing(cosmetics, Slot.NAKRYCIE).orElse(null);
        if (head != state.head || !fits(state.headDisplay, at)) {
            remove(state.headDisplay);
            state.headDisplay = head == null ? null : display(at, head, 0.8f);
            state.head = head;
        }
        if (state.headDisplay != null) {
            double height = player.isSneaking() ? 1.48 : 1.78;
            state.headDisplay.teleport(
                    new Location(at.getWorld(), at.getX(), at.getY() + height, at.getZ(), at.getYaw(), 0));
        }

        Cosmetic pet = hidden ? null : wearing(cosmetics, Slot.PET).orElse(null);
        if (pet != state.pet || !fits(state.petEntity, at)) {
            remove(state.petEntity);
            state.petEntity = pet == null ? null : pet(at, pet);
            state.pet = pet;
        }
        if (state.petEntity != null) {
            AuraPattern.Offset offset = AuraPattern.pet(player.getBodyYaw(), tick);
            state.petEntity.teleport(new Location(
                    at.getWorld(),
                    at.getX() + offset.x(),
                    at.getY() + offset.y(),
                    at.getZ() + offset.z(),
                    player.getBodyYaw(),
                    0));
        }
    }

    private static Optional<Cosmetic> wearing(Cosmetics cosmetics, Slot slot) {
        return cosmetics.worn(slot.id()).flatMap(Cosmetic::byId).filter(c -> c.slot() == slot);
    }

    /** False if the entity is gone or in another world than the player (it is spawned again). */
    private static boolean fits(Entity entity, Location at) {
        return entity == null || (entity.isValid() && entity.getWorld().equals(at.getWorld()));
    }

    private static ItemDisplay display(Location at, Cosmetic cosmetic, float scale) {
        ItemStack stack = ItemStack.of(Material.PAPER);
        Pack.withModel(stack, cosmetic.model());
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
        Class<? extends Entity> type = CosmeticLook.pet(pet).getEntityClass();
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
                living.setRemoveWhenFarAway(false);
                AttributeInstance scale = living.getAttribute(Attribute.SCALE);
                if (scale != null) {
                    scale.setBaseValue(0.6);
                }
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
        remove(state.wingsDisplay);
        remove(state.headDisplay);
        remove(state.petEntity);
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
