package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;
import org.joml.Matrix4f;

/** Private, cosmetic dice. The catch and its odds are already settled before this runs. */
final class CatchDice {
    private final List<ItemDisplay> dice = new ArrayList<>(2);
    private Vector right;

    void spawn(Plugin plugin, Player player, Entity target) {
        Location at = target.getLocation();
        Vector look = at.toVector().subtract(player.getLocation().toVector()).setY(0);
        right = look.lengthSquared() < 0.001
                ? new Vector(1, 0, 0)
                : new Vector(-look.getZ(), 0, look.getX()).normalize();
        ItemStack item = new ItemStack(Material.QUARTZ_BLOCK);
        if (player.hasResourcePack())
            item.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", "lowy/kostka")));
        for (int i = 0; i < 2; i++) {
            ItemDisplay die = at.getWorld().spawn(at, ItemDisplay.class, d -> {
                d.setPersistent(false);
                d.setVisibleByDefault(false);
                d.setItemStack(item);
                d.setBrightness(new Display.Brightness(15, 15));
                d.setTeleportDuration(1);
                d.setInterpolationDuration(1);
                d.setTransformationMatrix(new Matrix4f().scale(0.05f));
            });
            dice.add(die);
            player.showEntity(plugin, die);
        }
    }

    void frame(Entity target, int age, int end) {
        double phase = (double) age / end;
        double launch = Math.min(1, age / 8.0);
        double arc = Math.sin(phase * Math.PI);
        float size = (float) (0.85 * launch * Math.min(1, (end - age) / 5.0));
        for (int i = 0; i < dice.size(); i++) {
            int side = i == 0 ? -1 : 1;
            ItemDisplay die = dice.get(i);
            Location at = target.getLocation()
                    .add(
                            0,
                            0.65 + target.getHeight() * 0.5 + arc * 0.9 + side * 0.22 * Math.sin(phase * 4 * Math.PI),
                            0);
            at.add(right.clone().multiply(side * (0.8 + target.getWidth() * 0.55 + arc * 0.5) * launch));
            float turn = (float) (age * (0.64 - 0.28 * phase));
            at.setYaw(0);
            at.setPitch(0);
            die.teleport(at);
            die.setInterpolationDelay(0);
            die.setTransformationMatrix(new Matrix4f()
                    .rotateXYZ(turn * side, turn * 0.7f + i, turn * 0.4f)
                    .scale(size));
        }
    }

    void remove() {
        dice.forEach(Entity::remove);
        dice.clear();
    }
}
