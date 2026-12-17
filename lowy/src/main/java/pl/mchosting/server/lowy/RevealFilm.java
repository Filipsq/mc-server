package pl.mchosting.server.lowy;

import java.util.HashMap;
import java.util.Map;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;
import org.joml.Matrix4f;

/** Private camera-relative sets. Positions use fractions of the distance to the subject. */
final class RevealFilm {
    private static final class Layer {
        final ItemDisplay display;
        final int born;
        int seen;
        double x, y, z, size, roll, yaw;

        Layer(ItemDisplay display, int born) {
            this.display = display;
            this.born = born;
        }
    }

    private int frameAge;
    private final Map<String, Layer> actors = new HashMap<>();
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
        String cue = switch (tier) {
            case LEGENDARNY -> "block.beacon.activate";
            case RELIKTOWY -> "block.respawn_anchor.charge";
            case MITYCZNY -> "block.amethyst_block.chime";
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
        Layer layer = actors.computeIfAbsent(id + ":" + model, k -> {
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
                a.setTransformationMatrix(new Matrix4f().scale(.001f));
            });
            player.showEntity(plugin, d);
            return new Layer(d, frameAge);
        });
        layer.seen = frameAge;
        layer.x = x;
        layer.y = y;
        layer.z = z;
        layer.roll = roll;
        layer.yaw = yaw;
        layer.size = size * (id.equals("nebula") ? 1 : RevealMotion.ease((frameAge - layer.born + 1) / 8.0));
        render(layer, 1);
    }

    private void render(Layer layer, double factor) {
        ItemDisplay actor = layer.display;
        double roll = layer.roll;
        double yaw = layer.yaw;
        double size = layer.size * factor;
        Location at = pos(layer.x * factor, layer.y * factor, layer.z);
        at.setYaw(0);
        at.setPitch(0);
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
        frameAge = age;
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
        double a = age * .026;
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
                comets(age - RevealMotion.cue(Rarity.MITYCZNY.ordinal() - 1), tier == Rarity.NIEBIANSKI);
                if (tier == Rarity.NIEBIANSKI) draw("veil", "aurora", 0, 0, -.25, 1.67 * kick, a * .63, 0);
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
                if (tier == Rarity.WIECZNY || tier == Rarity.PIERWOTNY) comets(elapsed, true);
                if (tier == Rarity.NIESKONCZONY) bolt(.54 * Math.cos(a * 4), .42 * Math.sin(a * 4));
            }
        }
        // Keep shared layers alive across tiers. Retire only the outgoing layers.
        actors.values().removeIf(layer -> {
            if (layer.seen == age) return false;
            double remaining = RevealMotion.release(age - layer.seen);
            if (remaining <= 0) {
                layer.display.remove();
                return true;
            }
            render(layer, remaining);
            return false;
        });
        if (age == end || age == end + 1) strike();
        if (age >= end && age < end + 14) {
            double r = .16 + (age - end) * .05;
            for (int i = 0; i < 16; i++) {
                double b = i * Math.PI / 8 + a;
                player.spawnParticle(Particle.END_ROD, pos(r * Math.cos(b), r * Math.sin(b), .04), 1, 0, 0, 0, .01);
            }
        }
    }

    private void comets(int time, boolean bright) {
        double inward = RevealMotion.ease((time - 4) / 28.0);
        double radius = .72 - .44 * inward + .04 * Math.sin(time * .12);
        double angle = time * .065 + inward * 1.35;
        for (int i = 0; i < 3; i++) {
            double b = angle + i * 2 * Math.PI / 3;
            double x = radius * Math.cos(b), y = .75 * radius * Math.sin(b);
            draw("comet" + i, "comet", x, y, -.15 + .065 * Math.sin(b), .31, b + Math.PI * .5, 0);
            if (bright || time % 4 == 0) player.spawnParticle(Particle.END_ROD, pos(x, y, -.14), 1, 0, 0, 0, .002);
        }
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
        actors.values().forEach(layer -> layer.display.remove());
        actors.clear();
    }
}
