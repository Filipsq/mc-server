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
    private ItemDisplay sky;
    private int level = -1;
    private int cue;
    private int tick;
    private double angle;

    private void backdrop(Plugin plugin, Player player, Entity mob, Rarity rarity) {
        int next = rarity.ordinal() >= Rarity.ASTRALNY.ordinal()
                ? 2
                : rarity.ordinal() >= Rarity.MITYCZNY.ordinal()
                        ? 1
                        : rarity.ordinal() >= Rarity.LEGENDARNY.ordinal() ? 0 : -1;
        if (next == level || !player.hasResourcePack()) return;
        level = next;
        cue = tick;
        if (sky == null) {
            sky = mob.getWorld().spawn(mob.getLocation(), ItemDisplay.class, d -> {
                d.setVisibleByDefault(false);
                d.setPersistent(false);
                d.setBrightness(new Display.Brightness(15, 15));
                d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
                d.setTeleportDuration(2);
                d.setInterpolationDuration(2);
                d.setTransformationMatrix(new org.joml.Matrix4f().scale(.01f));
            });
            player.showEntity(plugin, sky);
        }
        var item = new org.bukkit.inventory.ItemStack(org.bukkit.Material.PAPER);
        item.editMeta(meta -> meta.setItemModel(new org.bukkit.NamespacedKey("mchosting", "lowy/sky_" + level)));
        sky.setItemStack(item);
        player.playSound(player, "block.beacon.activate", org.bukkit.SoundCategory.PLAYERS, .42f, 1.3f - level * .3f);
    }

    private void spin(Player player, Location center, Location eye, int age, int end, double radius) {
        Vector normal = eye.toVector().subtract(center.toVector());
        if (normal.lengthSquared() < .01) return;
        double distance = normal.length();
        normal.normalize();
        Location at = center.clone().subtract(normal.clone().multiply(radius + .35));
        at.setYaw(0);
        at.setPitch(0);
        sky.teleport(at);
        double enter = RevealMotion.ease((age - cue) / 7.0);
        double fade = 1 - RevealMotion.ease((age - end - 10) / 14.0);
        double pulse = age < end ? 1 + .045 * Math.sin(age * .5) : 1 + .25 * RevealMotion.ease((age - end) / 6.0);
        double scale = (distance + radius + .35) * (level == 0 ? 1.12 : 1.75) * enter * fade * pulse;
        if (age < end - 4 || age > end) angle += (level == 1 ? -.09 : .06);
        sky.setInterpolationDelay(0);
        sky.setTransformationMatrix(new org.joml.Matrix4f()
                .rotateY((float) Math.atan2(normal.getX(), normal.getZ()))
                .rotateX((float) -Math.atan2(normal.getY(), Math.hypot(normal.getX(), normal.getZ())))
                .rotateZ((float) angle)
                .scale((float) Math.max(.01, scale)));
        if (level > 0 && age < end + 10) {
            Vector right = new Vector(normal.getZ(), 0, -normal.getX());
            for (int i = 0; i < 3; i++) {
                double a = angle * 2 + i * 2 * Math.PI / 3;
                Location star = center.clone()
                        .add(right.clone().multiply(1.65 * radius * Math.cos(a)))
                        .add(0, radius * Math.sin(a), 0);
                player.spawnParticle(org.bukkit.Particle.END_ROD, star, 1, 0, 0, 0, .005);
            }
        }
    }

    void stage(Plugin plugin, Player player, Entity mob, Rarity rarity) {
        backdrop(plugin, player, mob, rarity);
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
                d.setTransformationMatrix(new org.joml.Matrix4f().scale(.44f));
            });
            player.showEntity(plugin, label);
        }
        label.text(Text.text(Text.paint(rarity.color(), "<b>" + rarity.displayName() + "</b>") + "\n<white>1 na "
                + Text.number(rarity.minOdds())));
    }

    void result(net.kyori.adventure.text.Component name, net.kyori.adventure.text.Component details) {
        if (label == null) return;
        label.setTransformationMatrix(new org.joml.Matrix4f().scale(.34f));
        label.text(name.append(net.kyori.adventure.text.Component.newline()).append(details));
    }

    private Vector axis;
    private double initial;

    void frame(Player player, Entity mob, ItemDisplay camera, int age, int end, Particle.DustOptions dust) {
        tick = age;
        Location middle = mob.getLocation().add(0, mob.getHeight() * .5, 0);

        if (label != null) {
            Location eye = camera != null && camera.isValid() ? camera.getLocation() : player.getEyeLocation();
            Vector forward = eye.getDirection();
            Location tilt = eye.clone();
            tilt.setPitch(eye.getPitch() - 90);
            Vector up = tilt.getDirection();
            label.teleport(eye.clone().add(forward.multiply(2.6)).add(up.multiply(.45)));
        }
        if (sky != null && age % 2 == 0) {
            Location eye = camera != null && camera.isValid() ? camera.getLocation() : player.getEyeLocation();
            spin(player, middle, eye, age, end, Math.max(1.05, Math.max(mob.getWidth(), mob.getHeight()) * .7));
        }
        if (age < 12 || age > end + 12 || camera == null || !camera.isValid()) {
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
        if (sky != null) sky.remove();
        sky = null;
        if (label != null) label.remove();
        label = null;
    }
}
