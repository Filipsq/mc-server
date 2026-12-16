package pl.mchosting.server.lowy;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;
import org.joml.Matrix4f;

/** A private backdrop behind the catch, never a world time change. */
final class RevealStage {
    private BlockDisplay backdrop;
    private Vector axis;
    private double initial;

    void frame(
            Plugin plugin, Player player, Entity mob, ItemDisplay camera, int age, int end, Particle.DustOptions dust) {
        Location middle = mob.getLocation().add(0, mob.getHeight() * .5, 0);
        if (age < 12 || age > end + 12 || camera == null || !camera.isValid()) {
            clear();
            return;
        }
        if (axis == null) {
            axis = camera.getLocation().toVector().subtract(middle.toVector()).setY(0);
            initial = Math.max(4, axis.length());
            if (axis.lengthSquared() < .01) axis = new Vector(0, 0, -1);
            axis.normalize();
            camera.setTeleportDuration(2);
        }
        double t = RevealMotion.ease((age - 12.0) / Math.max(1, end - 12));
        Vector outward = axis.clone().rotateAroundY(.28 * Math.sin(t * Math.PI));
        double radius = Math.max(1.05, Math.max(mob.getWidth(), mob.getHeight()) * .7);
        double distance = Math.max(initial * (1 + .27 * t), radius * 3.35);
        Location view = middle.clone().add(outward.clone().multiply(distance)).add(0, 1.15 + .45 * t, 0);
        if (age % 2 == 0) {
            view.setDirection(middle.toVector().subtract(view.toVector()));
            if (view.getBlock().isPassable()) camera.teleport(view);
        }
        Vector right = new Vector(outward.getZ(), 0, -outward.getX());
        Location behind = middle.clone().subtract(outward.clone().multiply(radius + .6));
        if (age < end) {
            if (backdrop == null) {
                backdrop = behind.getWorld().spawn(behind, BlockDisplay.class, d -> {
                    d.setPersistent(false);
                    d.setVisibleByDefault(false);
                    d.setBlock(Material.BLACK_STAINED_GLASS.createBlockData());
                    d.setTeleportDuration(2);
                    d.setInterpolationDuration(2);
                });
                player.showEntity(plugin, backdrop);
            }
            if (age % 2 == 0) {
                behind.setDirection(outward);
                backdrop.teleport(behind);
                float width = (float) (distance * (1.9 + .3 * t));
                backdrop.setInterpolationDelay(0);
                backdrop.setTransformationMatrix(
                        new Matrix4f().translate(-width, -width * .6f, 0).scale(width * 2, width * 1.2f, .02f));
            }
        } else clear();
        if (age % 2 != 0) return;
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6 + age * .035 + t * 2;
            double r = radius * (1.45 + .23 * Math.cos(6 * a + age * .08) + Math.max(0, age - end) * .13);
            Location spark = behind.clone()
                    .add(outward.clone().multiply(.28))
                    .add(right.clone().multiply(r * Math.cos(a)))
                    .add(0, r * Math.sin(a), 0);
            player.spawnParticle(Particle.DUST, spark, 1, 0, 0, 0, 0, dust);
            if (age == end || age == end + 2) player.spawnParticle(Particle.END_ROD, spark, 1, .05, .05, .05, .05);
        }
    }

    void clear() {
        if (backdrop != null) {
            backdrop.remove();
            backdrop = null;
        }
    }
}
