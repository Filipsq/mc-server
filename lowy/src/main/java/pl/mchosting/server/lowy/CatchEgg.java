package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;
import org.joml.Matrix4f;

/** Two halves of a private shell and a radial burst behind the prize. */
final class CatchEgg {
    private final List<ItemDisplay> halves = new ArrayList<>(2);
    private TextDisplay caption;
    private Player viewer;
    private Vector right;
    private Location center;
    private float scale;
    private boolean packed;

    void spawn(Plugin plugin, Player player, Entity target) {
        viewer = player;
        packed = player.hasResourcePack();
        scale = (float) Math.clamp(1.25 + target.getHeight() * .36, 1.4, 2.4);
        center = target.getLocation().add(0, 1.2 + target.getHeight() * .35, 0);
        center.setPitch(0);
        center.setYaw(0);
        right = new Vector(1, 0, 0);
        for (int side : new int[] {-1, 1}) {
            if (!packed && side == 1) break;
            var item = new ItemStack(Material.DRAGON_EGG);
            if (packed)
                item.editMeta(meta -> meta.setItemModel(
                        new NamespacedKey("mchosting", "lowy/jajo_" + (side < 0 ? "lewe" : "prawe"))));
            halves.add(center.getWorld().spawn(center, ItemDisplay.class, d -> {
                setup(d);
                d.setItemStack(item);
                d.setTransformationMatrix(new Matrix4f().scale(.01f));
            }));
        }
        caption = center.getWorld().spawn(center.clone().add(0, scale, 0), TextDisplay.class, d -> {
            setup(d);
            d.setBillboard(Display.Billboard.CENTER);
            d.setShadowed(true);
            d.setBackgroundColor(Color.fromARGB(100, 16, 6, 40));
            d.setTransformationMatrix(new Matrix4f().scale(1.45f));
        });
        for (var part : halves) player.showEntity(plugin, part);
        player.showEntity(plugin, caption);
        player.hideEntity(plugin, target);
    }

    private static void setup(Display d) {
        d.setVisibleByDefault(false);
        d.setPersistent(false);
        d.setBrightness(new Display.Brightness(15, 15));
        d.setTeleportDuration(1);
        d.setInterpolationDuration(1);
    }

    void stage(Rarity rarity) {
        if (caption != null)
            caption.text(Text.text(Text.paint(rarity.color(), "<b>" + rarity.displayName() + "</b>") + " <white>1 na "
                    + Text.number(rarity.minOdds())));
    }

    void frame(int age, int end, Location camera, String color) {
        if (halves.isEmpty()) return;
        int dt = age - end;
        if (dt >= HatchMotion.OPEN) {
            remove();
            return;
        }
        if (dt <= 0) {
            Vector look = center.toVector().subtract(camera.toVector()).setY(0);
            if (look.lengthSquared() > .01) right = new Vector(-look.getZ(), 0, look.getX()).normalize();
        }
        HatchMotion motion = HatchMotion.frame(age, end);
        double angle = Math.atan2(right.getZ(), -right.getX());
        for (int i = 0; i < halves.size(); i++) {
            int side = i == 0 ? -1 : 1;
            var piece = halves.get(i);
            piece.teleport(center.clone()
                    .add(right.clone().multiply(-side * motion.separation() * scale * 1.65))
                    .add(0, motion.rise() * scale, 0));
            piece.setInterpolationDelay(0);
            piece.setTransformationMatrix(new Matrix4f()
                    .rotateY((float) angle + motion.spin())
                    .rotateZ(motion.tilt() - side * motion.separation())
                    .scale(scale * motion.scale()));
        }
        if (dt == 0) {
            caption.remove();
            caption = null;
            viewer.playSound(center, "block.amethyst_block.break", .85f, .85f);
            viewer.spawnParticle(Particle.END_ROD, center, 24, .12, .12, .12, .18);
            if (!packed) {
                remove();
                return;
            }
        } else if (dt == -6 || dt == -12 || dt == -17) {
            viewer.playSound(center, "block.amethyst_block.hit", .65f, 1.65f + dt * .045f);
        }
        if (dt >= 0 || age % 2 == 0) {
            int n = dt >= 0 ? 20 : 10;
            int rgb = Colors.RAINBOW.equals(color) ? 0xff78e6 : Integer.parseInt(color.substring(1), 16);
            var dust = new Particle.DustOptions(Color.fromRGB(rgb), dt >= 0 ? 1.35f : .85f);
            for (int i = 0; i < n; i++) {
                double a = i * 2 * Math.PI / n + (dt < 0 ? age * .11 : 0);
                double r = scale * (dt >= 0 ? .4 + dt * .15 : .84 + .12 * Math.cos(3 * a + age * .25));
                Location point = center.clone()
                        .add(right.clone().multiply(Math.cos(a) * r))
                        .add(0, Math.sin(a) * r, 0);
                viewer.spawnParticle(Particle.DUST, point, 1, 0, 0, 0, 0, dust);
            }
        }
    }

    void remove() {
        halves.forEach(Entity::remove);
        halves.clear();
        if (caption != null) {
            caption.remove();
            caption = null;
        }
    }
}
