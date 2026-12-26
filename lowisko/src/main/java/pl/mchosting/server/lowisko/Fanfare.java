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
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;
import org.joml.Matrix4f;

/**
 * What a very rare fish brings out of the water with it: a column of light, rings that run over the water and, for the
 * two rarest kinds, a wheel of light that turns behind the fish while it is shown. Everyone around sees it.
 *
 * <p>The models are made by resourcepack/lowisko.py. The game itself draws everything between two poses, so each of
 * them is only told where to go.
 */
final class Fanfare {

    /** A ring runs over the water for this long, and the next one starts so much later. */
    private static final int RIPPLE = 26;

    private static final int NEXT_RIPPLE = 6;

    /** The column opens and closes so fast. */
    private static final int OPEN = 7;

    private static final int CLOSE = 12;

    /** The model of the column is three blocks high; it is stretched so many times. */
    private static final float TALL = 3.4f;

    /** The wheel is told where to turn this often. */
    private static final int BEAT = 4;

    private final Rarity rarity;
    private final int rings;
    private final Location water;
    private final Location behind;
    private final int jump;
    private final int end;
    private final boolean models;
    private final List<Entity> all = new ArrayList<>();
    private final List<ItemDisplay> ripples = new ArrayList<>();
    private ItemDisplay beam;
    private ItemDisplay wheel;

    /**
     * @param jump the tick in which the fish reaches its place
     * @param end the tick in which it goes away
     * @param models false when players do not have to use the pack: then there are only particles
     */
    Fanfare(Rarity rarity, Location water, Location stage, int jump, int end, boolean models) {
        this.rarity = rarity;
        this.rings = 3 + rarity.ordinal() - Rarity.EPICKA.ordinal();
        this.water = water.clone();
        this.water.setPitch(0);
        double yaw = Math.toRadians(stage.getYaw());
        this.behind = stage.clone().add(new Vector(-Math.sin(yaw), 0, Math.cos(yaw)).multiply(1.35));
        this.jump = jump;
        this.end = end;
        this.models = models;
    }

    static boolean worth(Rarity rarity) {
        return rarity.ordinal() >= Rarity.EPICKA.ordinal();
    }

    void tick(int now) {
        if (now < jump) {
            sparks(now);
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
            beam = spawn("blask", water, column(0.05f));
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
            ripples.add(spawn("krag", water, new Matrix4f().scale(0.12f, 0.5f, 0.12f)));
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

    private void turn(int now) {
        if (now == jump - 8) {
            wheel = spawn("aureola", behind, wheel(now, 0.05f));
        } else if (wheel != null && now > jump - 8 && now % BEAT == 0) {
            float size = now < jump ? 0.7f : now >= end ? 0.02f : 1.3f + 0.05f * (float) Math.sin(now * 0.15);
            glide(wheel, wheel(now + BEAT, size), BEAT);
        }
    }

    private static Matrix4f wheel(int now, float size) {
        return new Matrix4f().rotateZ(now * 0.035f).scale(size);
    }

    private ItemDisplay spawn(String model, Location at, Matrix4f pose) {
        // Not a block: the game draws glass only for items, or for blocks that are glass themselves.
        ItemStack item = new ItemStack(Material.COD);
        String name = "lowisko/" + model + "_" + rarity.name().toLowerCase(Locale.ROOT);
        item.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", name)));
        ItemDisplay display = at.getWorld().spawn(at, ItemDisplay.class, made -> {
            made.setPersistent(false);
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
