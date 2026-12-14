package pl.mchosting.server.las;

import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

final class Hunt {
    private final Map<UUID, Integer> charges = new HashMap<>();
    private ItemDisplay guardian;
    private int retreat;

    void clear() {
        dismiss();
        charges.clear();
    }

    private void dismiss() {
        if (guardian != null) guardian.remove();
        guardian = null;
        retreat = 0;
    }

    int remaining(UUID id) {
        return charges.getOrDefault(id, 3);
    }

    void craft(Player player, Camp camp) {
        UUID id = player.getUniqueId();
        if (camp.night) {
            player.sendMessage("Warsztat jest czynny za dnia.");
        } else if (player.isSneaking()) {
            if (!camp.tend(true)) player.sendMessage("Potrzebujesz 4 drewna. Maksymalny poziom to 3.");
            else player.sendMessage("Wzmocniono obóz do poziomu " + camp.level);
        } else if (remaining(id) >= 6 || camp.wood < 2) {
            player.sendMessage("Bateria kosztuje 2 drewna. Limit to 6 błysków.");
        } else {
            camp.wood -= 2;
            charges.put(id, Math.min(6, remaining(id) + 3));
            player.sendMessage("Bateria gotowa • błyski: " + remaining(id));
        }
    }

    void flash(Player player, Particle beam) {
        UUID id = player.getUniqueId();
        if (remaining(id) == 0 || guardian == null || !guardian.isValid()) {
            player.sendMessage("Latarka wymaga baterii i obecności Rogatego Strażnika.");
            return;
        }
        Location eye = player.getEyeLocation();
        Vector direction = eye.getDirection();
        Vector offset = guardian.getLocation().toVector().subtract(eye.toVector());
        charges.put(id, remaining(id) - 1);
        World world = player.getWorld();
        world.playSound(eye, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1, 2);
        for (int i = 1; i <= 18; i++) {
            Location point = eye.clone().add(direction.clone().multiply(i));
            world.spawnParticle(beam, point, 3, i * 0.04, i * 0.04, i * 0.04, 0);
        }
        if (offset.lengthSquared() <= 324 && direction.dot(offset.normalize()) >= 0.87) {
            retreat = 5;
            player.sendMessage("Światło odpędza Strażnika na 5 sekund!");
        }
    }

    void tick(World world, Set<UUID> members, Camp camp, int origin, java.util.function.Consumer<Player> caught) {
        if (!camp.night) {
            dismiss();
            return;
        }
        Location center = new Location(world, origin + 0.5, 66.8, 0.5);
        if (guardian == null || !guardian.isValid()) {
            guardian = world.spawn(center.clone().add(0, 0, 14), ItemDisplay.class, e -> {
                ItemStack icon = new ItemStack(Material.CARVED_PUMPKIN);
                if (Bukkit.getServer().isResourcePackRequired())
                    icon.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", "las/rogaty")));
                e.setItemStack(icon);
                e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
                e.setPersistent(false);
                e.setGlowing(true);
                e.setTeleportDuration(18);
                var transform = e.getTransformation();
                transform.getScale().set(3.2f);
                e.setTransformation(transform);
            });
        }
        Location at = guardian.getLocation();
        Player prey = world.getPlayers().stream()
                .filter(p ->
                        members.contains(p.getUniqueId()) && p.getLocation().getY() >= 65)
                .filter(p -> p.getLocation().distanceSquared(center) > 49)
                .min(Comparator.comparingDouble(p -> p.getLocation().distanceSquared(at)))
                .orElse(null);
        double angle = camp.seconds * 0.24;
        Location goal = center.clone().add(12 * Math.cos(angle), 0, 12 * Math.sin(angle));
        if (retreat > 0) {
            retreat--;
            goal = center.clone().add(0, 0, 22);
        } else if (prey != null) {
            goal = prey.getEyeLocation();
            if (at.distanceSquared(goal) < 6.25) {
                caught.accept(prey);
                retreat = 5;
            }
        }
        Vector step = goal.toVector().subtract(at.toVector());
        if (step.lengthSquared() < 0.01) return;
        at.setDirection(step);
        at.setYaw(at.getYaw() + 180);
        at.setPitch(0);
        if (step.lengthSquared() > 16) step.normalize().multiply(4);
        guardian.teleport(at.add(step));
    }
}
