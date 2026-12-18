package pl.mchosting.server.lowy;

import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;

final class RevealStage {
    private TextDisplay label;
    private final RevealShow show = new RevealShow();
    private int tick;

    private int start;
    private boolean result;

    void stage(Plugin plugin, Player player, Entity mob, Rarity rarity) {

        start = tick + 1;
        show.change(plugin, player, mob.getLocation().add(0, mob.getHeight() * .5, 0), rarity, start);
        if (label == null) {
            label = player.getWorld().spawn(mob.getLocation(), TextDisplay.class, d -> {
                d.setPersistent(false);
                d.setVisibleByDefault(false);
                d.setBillboard(Display.Billboard.CENTER);
                d.setShadowed(true);
                d.setSeeThrough(true);
                d.setBackgroundColor(org.bukkit.Color.fromARGB(0));
                d.setTeleportDuration(1);
                d.setLineWidth(220);
                d.setTransformationMatrix(new org.joml.Matrix4f().scale(.76f));
            });
            player.showEntity(plugin, label);
        }
        label.text(Text.text(Text.paint(rarity.color(), "<b>" + rarity.displayName() + "</b>") + "\n<white>1 na "
                + Text.number(rarity.minOdds())));
    }

    void result(net.kyori.adventure.text.Component name, net.kyori.adventure.text.Component details) {
        if (label == null) return;
        label.setTransformationMatrix(new org.joml.Matrix4f().scale(.5f));
        result = true;
        label.text(name.append(net.kyori.adventure.text.Component.newline()).append(details));
    }

    private Vector axis;
    private double initial;
    private int epicSince = -1;

    void frame(
            Player player, Entity mob, ItemDisplay camera, int age, int end, Particle.DustOptions dust, double charge) {
        tick = age;
        Location middle = mob.getLocation().add(0, mob.getHeight() * .5, 0);

        Location eye = camera != null && camera.isValid() ? camera.getLocation() : player.getEyeLocation();
        double radius = Math.max(1.05, Math.max(mob.getWidth(), mob.getHeight()) * .7);
        if (age < 12 || camera == null || !camera.isValid()) {
            caption(eye);
            show.frame(middle, radius, age, end, dust, charge);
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
        double distance = Math.max(initial * (1 + .27 * t), radius * 3.35);
        double lift = 1.15 + .45 * t;
        if (show.epic()) {
            // From legendary on, the camera slowly swings around the animal and comes a little closer.
            if (epicSince < 0) epicSince = age;
            int epic = age - epicSince;
            double weight = RevealMotion.ease(epic / 20.0);
            outward.rotateAroundY(weight * RevealMotion.swing(epic));
            distance *= 1 - .12 * weight;
            lift += weight * .6 * Math.sin(epic * .03);
        }
        Location view = middle.clone().add(outward.clone().multiply(distance)).add(0, lift, 0);
        if (show.epic() || age % 2 == 0) {
            view.setDirection(middle.toVector().subtract(view.toVector()));
            if (view.getBlock().isPassable() && camera.teleport(view)) eye = view;
        }
        caption(eye);
        show.frame(middle, radius, age, end, dust, charge);
        if (age > end + 12) return;
        Vector right = new Vector(outward.getZ(), 0, -outward.getX());
        Location behind = middle.clone().subtract(outward.clone().multiply(radius + .6));
        if (age % 2 != 0) return;
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6 + age * .035 + t * 2;
            double r = radius * (1.45 + .23 * Math.cos(6 * a + age * .08) + Math.max(0, age - end) * .13);
            Location spark = behind.clone()
                    .add(outward.clone().multiply(.28))
                    .add(right.clone().multiply(r * Math.cos(a)))
                    .add(0, r * Math.sin(a), 0);
            if (spark.getY() < mob.getY() - 1.35) continue;
            player.spawnParticle(Particle.DUST, spark, 1, 0, 0, 0, 0, dust);
            if (age == end || age == end + 2) player.spawnParticle(Particle.END_ROD, spark, 1, .05, .05, .05, .05);
        }
    }

    private void caption(Location eye) {
        if (label == null) return;
        Location tilt = eye.clone();
        tilt.setPitch(eye.getPitch() - 90);
        label.teleport(eye.clone()
                .add(eye.getDirection().multiply(3))
                .add(tilt.getDirection().multiply(result ? .52 : .6)));
    }

    void clear() {
        show.clear();
        if (label != null) label.remove();
        label = null;
    }
}
