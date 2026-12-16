package pl.mchosting.server.lowy;

import java.util.HashMap;
import java.util.Map;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;
import org.joml.Matrix4f;

/** Private camera-relative sets. Positions use fractions of the distance to the subject. */
final class RevealFilm {
    private final Map<String, ItemDisplay> actors = new HashMap<>();
    private Plugin plugin;
    private Player player;
    private Rarity tier;
    private int began;
    private Location center;
    private Vector right, up, normal;
    private double distance;
    private int elapsed;
    private static final float[] NOTES = {.75f, 1.12f, 1.5f, 1.78f, 1.5f, 1.12f, 1.33f, 2f};

    void change(Plugin owner, Player viewer, Rarity rarity, int age) {
        if (rarity.ordinal() < Rarity.LEGENDARNY.ordinal() || !viewer.hasResourcePack()) return;
        plugin = owner;
        player = viewer;
        tier = rarity;
        began = age;
        actors.entrySet().removeIf(entry -> {
            if (entry.getKey().equals("nebula")) return false;
            entry.getValue().remove();
            return true;
        });
        String cue = switch (tier) {
            case LEGENDARNY -> "block.beacon.activate";
            case RELIKTOWY -> "block.respawn_anchor.charge";
            case MITYCZNY -> "entity.ender_dragon.flap";
            case NIEBIANSKI -> "block.amethyst_block.resonate";
            case BOSKI -> "entity.lightning_bolt.thunder";
            case ASTRALNY -> "block.end_portal.spawn";
            case KOSMICZNY -> "entity.warden.sonic_boom";
            case WYMIAROWY -> "entity.enderman.teleport";
            case WIECZNY -> "block.beacon.power_select";
            case NIESKONCZONY -> "entity.evoker.prepare_summon";
            default -> "ui.toast.challenge_complete";
        };
        sound(cue, .38f, 1f);
    }

    private void sound(String key, float volume, float pitch) {
        player.playSound(player, key, SoundCategory.PLAYERS, volume, pitch);
    }

    private Location pos(double x, double y, double z) {
        return center.clone()
                .add(right.clone().multiply(distance * x))
                .add(up.clone().multiply(distance * y))
                .add(normal.clone().multiply(distance * z));
    }

    private void draw(String id, String model, double x, double y, double z, double size, double roll, double yaw) {
        Location at = pos(x, y, z);
        at.setYaw(0);
        at.setPitch(0);
        ItemDisplay actor = actors.computeIfAbsent(id, k -> {
            var item = new ItemStack(Material.PAPER);
            item.editMeta(m -> m.setItemModel(new NamespacedKey("mchosting", "lowy/" + model)));
            ItemDisplay d = at.getWorld().spawn(at, ItemDisplay.class, a -> {
                a.setVisibleByDefault(false);
                a.setPersistent(false);
                a.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
                a.setBrightness(new Display.Brightness(15, 15));
                a.setItemStack(item);
                a.setTeleportDuration(2);
                a.setInterpolationDuration(2);
            });
            player.showEntity(plugin, d);
            return d;
        });
        actor.teleport(at);
        actor.setInterpolationDelay(0);
        actor.setTransformationMatrix(new Matrix4f()
                .rotateY((float) Math.atan2(normal.getX(), normal.getZ()))
                .rotateX((float) -Math.atan2(normal.getY(), Math.hypot(normal.getX(), normal.getZ())))
                .rotateZ((float) roll)
                .rotateY((float) yaw)
                .scale((float) Math.max(.001, distance * size)));
    }

    void frame(Location middle, Location eye, int age, int end) {
        if (tier == null) return;
        // Continue the eight-second intro with a rising arpeggio, then leave room for the drop.
        if (age >= 160 && age < end - 6) {
            int beat = age - 160;
            if (beat % 20 == 0) sound("block.note_block.bass", .46f, beat % 40 == 0 ? .75f : .56f);
            if (beat % 5 == 0) sound("block.note_block.chime", .23f, NOTES[(beat / 5) % NOTES.length]);
            if (beat % 10 == 5) sound("block.note_block.hat", .18f, 1.32f);
        }
        if (age % 2 != 0 && age != began) return;
        center = middle;
        normal = eye.toVector().subtract(center.toVector());
        if (normal.lengthSquared() < .1) return;
        distance = normal.length();
        normal.normalize();
        right = new Vector(normal.getZ(), 0, -normal.getX());
        if (right.lengthSquared() < .001) return;
        right.normalize();
        up = normal.clone().crossProduct(right);
        elapsed = age - began;
        double a = age * .037;
        double t = RevealMotion.ease(elapsed / 12.0);
        double kick = age >= end ? 1 + .24 * Math.sin(Math.PI * RevealMotion.ease((age - end) / 14.0)) : 1;
        draw("nebula", "nebula", 0, 0, -.8, 8.5, a * .14, 0);
        switch (tier) {
            case LEGENDARNY -> draw("sun", "sky_0", 0, 0, -.25, 1.42 * t * kick, a, 0);
            case RELIKTOWY -> {
                draw("seal", "orbit", 0, 0, -.32, 1.37 * t, -a, 0);
                draw("inner", "orbit", 0, 0, -.26, .94 * t, a * 1.6, 0);
                double radius = .56 - .36 * RevealMotion.ease((elapsed - 10) / 14.0);
                for (int i = 0; i < 6; i++) {
                    double b = i * Math.PI / 3 + a;
                    draw("gem" + i, "shard", radius * Math.cos(b), radius * Math.sin(b), -.14, .19 * t, b, 2 * a);
                }
                if (elapsed == 24 || elapsed == 25) strike();
            }
            case MITYCZNY, NIEBIANSKI -> {
                draw("spiral", "sky_1", 0, 0, -.36, 1.6 * kick, -a * .7, 0);
                fly(age - RevealMotion.cue(Rarity.MITYCZNY.ordinal() - 1));
            }
            case BOSKI -> {
                draw("eclipse", "eclipse", 0, 0, -.31, 1.55 * t, .15 * Math.sin(a), 0);
                for (int side : new int[] {-1, 1}) {
                    double x = side * (.68 - .38 * t);
                    draw("tower" + side, "shard", x, .16, -.16, .52, side * .44, a);
                    if (elapsed > 8 && elapsed < 26) bolt(x, .16);
                }
                if (elapsed == 20 || elapsed == 21) strike();
            }
            case ASTRALNY, KOSMICZNY -> {
                draw("vortex", "sky_1", 0, 0, -.55, 2.1, -a, 0);
                for (int i = 0; i < 3; i++) {
                    double b = a * 1.45 + i * Math.PI * 2 / 3;
                    draw(
                            "planet" + i,
                            "planet",
                            .58 * Math.cos(b),
                            .34 * Math.sin(b),
                            -.21 + .19 * Math.sin(b),
                            .21 + i * .032,
                            b * .3,
                            a + i);
                }
                if (tier == Rarity.KOSMICZNY)
                    draw("warp", "streaks", 0, 0, -.1, 1.8 + .55 * Math.sin(elapsed * .28), a * .22, 0);
            }
            default -> {
                draw("core", tier == Rarity.WYMIAROWY ? "eclipse" : "sky_2", 0, 0, -.35, 1.8 * kick, -a, 0);
                draw("warp", "streaks", 0, 0, -.19, 1.7 + .42 * Math.sin(elapsed * .35), a * .5, 0);
                draw("halo", "orbit", 0, 0, -.14, 1.14, a * 2, 0);
                if (tier == Rarity.WIECZNY || tier == Rarity.PIERWOTNY) fly(elapsed);
                if (tier == Rarity.NIESKONCZONY) bolt(.54 * Math.cos(a * 4), .42 * Math.sin(a * 4));
            }
        }
        if (age == end || age == end + 1) strike();
        if (age >= end && age < end + 14) {
            double r = .16 + (age - end) * .05;
            for (int i = 0; i < 16; i++) {
                double b = i * Math.PI / 8 + a;
                player.spawnParticle(Particle.END_ROD, pos(r * Math.cos(b), r * Math.sin(b), .04), 1, 0, 0, 0, .01);
            }
        }
    }

    private void fly(int time) {
        double x = 1.2 - time * .056;
        for (int i = 0; i < 9; i++) {
            double b = time * .19 - i * .58;
            double y = .15 + .19 * Math.sin(b);
            double z = -.34 + .16 * Math.cos(b);
            double s = .31 - i * .022;
            draw("body" + i, i == 0 ? "wyrm" : "scale", x + i * .135, y, z, s, .24 * Math.cos(b), 1.04);
            if (i == 2)
                for (int side : new int[] {-1, 1}) {
                    draw(
                            "wing" + side,
                            "wing",
                            x + i * .135,
                            y,
                            z,
                            .35,
                            side * (.6 + .52 * Math.sin(time * .49)),
                            side < 0 ? Math.PI : 0);
                }
        }
        if (time == 20 || time == 21) sound("entity.ender_dragon.growl", .29f, 1.35f);
    }

    private void bolt(double x, double y) {
        for (int i = 0; i < 14; i++) {
            double u = i / 14.0;
            player.spawnParticle(
                    Particle.ELECTRIC_SPARK, pos(x * u, y * u + .035 * Math.sin(i * 7 + elapsed), .025), 1, 0, 0, 0, 0);
        }
    }

    private void strike() {
        player.spawnParticle(Particle.ELECTRIC_SPARK, center, 26, .36, .36, .36, .25);
        sound("entity.firework_rocket.blast", .43f, 1.28f);
    }

    void clear() {
        actors.values().forEach(Entity::remove);
        actors.clear();
    }
}
