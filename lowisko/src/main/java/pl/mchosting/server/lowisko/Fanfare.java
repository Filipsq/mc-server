package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;
import org.joml.Matrix4f;

/**
 * What a very rare fish brings out of the water with it: a column of light, rings that run over the water and, for the
 * rarest kinds, a wheel of light that turns behind the fish while it is shown; from a mythic one on there are two of them.
 * Everyone around sees the light and the rings. The wheel is only there for the angler: it is made for the place from which
 * they look, and somebody who stands behind it would see nothing else.
 *
 * <p>The models are made by resourcepack/lowisko.py. The game itself draws everything between two poses, so each of
 * them is only told where to go.
 */
final class Fanfare {

    /** The models: the column of light, a ring on the water and the wheel behind the fish. */
    private static final String BEAM = "blask";

    private static final String RING = "krag";
    private static final String WHEEL = "aureola";
    static final List<String> PARTS = List.of(BEAM, RING, WHEEL);

    /** A ring runs over the water for this long, and the next one starts so much later. */
    private static final int RIPPLE = 26;

    private static final int NEXT_RIPPLE = 6;

    /** The rarest fish of all has as many rings as a mythic one and one more. */
    private static final int MOST = 6;

    /** The column opens and closes so fast. */
    private static final int OPEN = 7;

    private static final int CLOSE = 12;

    /** The model of the column is three blocks high; it is stretched so many times. */
    private static final float TALL = 2.5f;

    /** Blocks from the middle of the fish to the wheel, so that no fish pokes through it. */
    private static final double BEHIND = 1.5;

    /** A wheel is told where to turn this often. */
    private static final int BEAT = 4;

    private final Plugin plugin;
    private final Player player;
    private final Rarity rarity;
    private final int rings;
    private final Location water;
    private final Location stage;
    private final Location behind;
    private final int jump;
    private final int end;
    private final boolean models;
    private final List<Entity> all = new ArrayList<>();
    private final List<ItemDisplay> ripples = new ArrayList<>();
    private final List<ItemDisplay> wheels = new ArrayList<>();
    private ItemDisplay beam;

    /**
     * @param stage where the fish is shown
     * @param eye the eye of the angler: the wheel turns behind the fish as they see it
     * @param jump the tick in which the fish reaches its place
     * @param end the tick in which it goes away
     * @param models false when players do not have to use the pack: then there are only particles
     */
    Fanfare(
            Plugin plugin,
            Player player,
            Rarity rarity,
            Location water,
            Location stage,
            Location eye,
            int jump,
            int end,
            boolean models) {
        this.plugin = plugin;
        this.player = player;
        this.rarity = rarity;
        this.rings = Math.min(MOST, 3 + rarity.ordinal() - Rarity.EPICKA.ordinal());
        this.water = water.clone();
        this.water.setPitch(0);
        this.stage = stage.clone();
        Vector sight = stage.toVector().subtract(eye.toVector()).normalize();
        this.behind = stage.clone().add(sight.multiply(BEHIND));
        this.jump = jump;
        this.end = end;
        this.models = models;
    }

    /** The model of a part in the colours of a rarity. */
    static String model(String part, Rarity rarity) {
        return "lowisko/" + part + "_" + rarity.name().toLowerCase(Locale.ROOT);
    }

    static boolean worth(Rarity rarity) {
        return rarity.ordinal() >= Rarity.EPICKA.ordinal();
    }

    void tick(int now) {
        if (now < jump) {
            sparks(now);
        } else if (now == jump) {
            // From behind the fish: a spark right before the eyes would be a white square over everything.
            stage.getWorld().spawnParticle(Particle.FIREWORK, behind, 10 * rings, 0.4, 0.4, 0.4, 0.12);
        }
        if (!models) {
            return;
        }
        shine(now);
        ripple(now);
        if (rarity.ordinal() >= Rarity.LEGENDARNA.ordinal()) {
            turn(now);
        }
    }

    private void sparks(int now) {
        World world = water.getWorld();
        if (now == 0) {
            world.spawnParticle(Particle.SPLASH, water, 60, 0.7, 0.1, 0.7, 0.2);
            world.spawnParticle(Particle.BUBBLE_POP, water, 24, 0.6, 0.05, 0.6, 0.02);
        }
        if (now % 2 == 0) {
            world.spawnParticle(
                    Particle.DUST,
                    water.clone().add(0, 0.4 + now * 0.16, 0),
                    3 + rings,
                    0.35,
                    0.5,
                    0.35,
                    0,
                    new Particle.DustOptions(Color.fromRGB(rarity.colour), 1.3f));
            world.spawnParticle(Particle.END_ROD, water, 1, 0.3, 0.1, 0.3, 0.08);
        }
    }

    /** The column grows out of the water, stands until the fish has arrived and closes again. */
    private void shine(int now) {
        if (now == 0) {
            beam = spawn(BEAM, water, column(0.05f), true);
        } else if (now == 2) {
            glide(beam, column(1), OPEN);
        } else if (now == jump) {
            glide(beam, column(0.02f), CLOSE);
        } else if (now == jump + CLOSE) {
            beam.remove();
        }
    }

    private static Matrix4f column(float wide) {
        return new Matrix4f().translation(0, 1.5f * TALL, 0).scale(wide, TALL, wide);
    }

    private void ripple(int now) {
        if (now % NEXT_RIPPLE == 0 && now / NEXT_RIPPLE < rings) {
            ripples.add(spawn(RING, water, new Matrix4f().scale(0.12f, 0.5f, 0.12f), true));
        }
        for (int i = 0; i < ripples.size(); i++) {
            int age = now - i * NEXT_RIPPLE;
            if (age == 2) {
                float wide = 1.7f + 0.35f * i;
                // At its end it sinks into the water.
                glide(ripples.get(i), new Matrix4f().translation(0, -0.12f, 0).scale(wide, 0.5f, wide), RIPPLE);
            } else if (age == 2 + RIPPLE) {
                ripples.get(i).remove();
            }
        }
    }

    /** The wheels burst open when the fish arrives, breathe behind it and close when it goes. */
    private void turn(int now) {
        if (now == jump - 2) {
            for (int i = 0; i < (rarity.compareTo(Rarity.MITYCZNA) >= 0 ? 2 : 1); i++) {
                ItemDisplay wheel = spawn(WHEEL, behind, wheel(i, now, 0.05f), false);
                player.showEntity(plugin, wheel);
                wheels.add(wheel);
            }
        } else if (now % BEAT == 0) {
            float size = now >= end ? 0.02f : 1.85f + 0.08f * (float) Math.sin(now * 0.15);
            for (int i = 0; i < wheels.size(); i++) {
                glide(wheels.get(i), wheel(i, now + BEAT, size), BEAT);
            }
        }
    }

    /** The second wheel is smaller and turns the other way, a little behind the first. */
    private static Matrix4f wheel(int which, int now, float size) {
        return new Matrix4f()
                .translation(0, 0, 0.12f * which)
                .rotateZ(now * (which == 0 ? 0.035f : -0.05f))
                .scale(which == 0 ? size : size * 0.7f);
    }

    private ItemDisplay spawn(String part, Location at, Matrix4f pose, boolean everybody) {
        // Not a block: the game draws glass only for items, or for blocks that are glass themselves.
        ItemStack item = new ItemStack(Material.COD);
        String name = model(part, rarity);
        item.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", name)));
        ItemDisplay display = at.getWorld().spawn(at, ItemDisplay.class, made -> {
            made.setPersistent(false);
            made.setVisibleByDefault(everybody);
            made.setItemStack(item);
            made.setBrightness(new Display.Brightness(15, 15));
            made.setTransformationMatrix(pose);
        });
        all.add(display);
        return display;
    }

    private static void glide(ItemDisplay display, Matrix4f pose, int ticks) {
        display.setInterpolationDelay(0);
        display.setInterpolationDuration(ticks);
        display.setTransformationMatrix(pose);
    }

    void remove() {
        all.forEach(Entity::remove);
    }
}
