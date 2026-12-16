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

final class CatchDice {
    private final List<DiceRoll.Pair> rounds;

    CatchDice(List<DiceRoll.Pair> rounds) {
        this.rounds = rounds;
    }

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
                d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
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

    void frame(Entity target, int age, int step, ItemDisplay camera) {
        int index = Math.min(step, rounds.size() - 1);
        int start = index == 0 ? 0 : RevealMotion.beat(index - 1);
        int end = RevealMotion.beat(index);
        var pair = rounds.get(index);
        double phase = Math.clamp((age - start) / (double) (end - start - 5), 0, 1);
        float size = (float) (.8 * Math.min(1, age / 7.0));
        Location center = target.getLocation().add(0, target.getHeight() * .5, 0);
        Location eye = camera != null && camera.isValid() ? camera.getLocation() : null;
        if (eye != null) {
            Vector look = center.toVector().subtract(eye.toVector()).setY(0);
            if (look.lengthSquared() > .001) right = new Vector(-look.getZ(), 0, look.getX()).normalize();
        }
        for (int i = 0; i < dice.size(); i++) {
            int side = i == 0 ? -1 : 1;
            ItemDisplay die = dice.get(i);
            Location at = center.clone()
                    .add(right.clone().multiply(side * (.85 + target.getWidth() * .55)))
                    .add(0, .25 + .45 * Math.sin(phase * Math.PI), 0);
            at.setYaw(0);
            at.setPitch(0);
            die.teleport(at);
            Matrix4f m = new Matrix4f();
            if (eye != null) {
                Vector v = eye.toVector().subtract(at.toVector());
                m.rotateY((float) Math.atan2(v.getX(), v.getZ()))
                        .rotateX((float) -Math.atan2(v.getY(), Math.hypot(v.getX(), v.getZ())));
            }
            float q = (float) Math.PI / 2;
            int face = i == 0 ? pair.left() : pair.right();
            switch (face) {
                case 2 -> m.rotateX(q);
                case 3 -> m.rotateY(-q);
                case 4 -> m.rotateY(q);
                case 5 -> m.rotateX(-q);
                case 6 -> m.rotateY(2 * q);
                default -> {}
            }
            float turn = (float) (2 * Math.PI * (phase * phase - 1));
            die.setInterpolationDelay(0);
            die.setTransformationMatrix(m.rotateXYZ(turn * side, turn, 0).scale(size));
        }
    }

    void remove() {
        dice.forEach(Entity::remove);
        dice.clear();
    }
}
