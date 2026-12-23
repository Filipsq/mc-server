package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;

/**
 * What flies about when enemies break into a room: the ground heaves over a burrow, bursts into clods of the region's
 * own soil and leaves rubble behind for a moment. Only shows; where and when is up to {@link Entrance}.
 */
final class Breach {
    /** Loose ground of a region, the brighter chunk in it and the particle that comes out with the enemy. */
    private record Soil(Material loose, Material chunk, Particle breath) {}

    // Looked up in a method: enemies are also loaded in tests, without a server.
    private static Soil soil(int region) {
        return switch (region) {
            case 1 -> new Soil(Material.SAND, Material.RED_SAND, Particle.WHITE_ASH);
            case 2 -> new Soil(Material.SNOW_BLOCK, Material.BLUE_ICE, Particle.SNOWFLAKE);
            case 3 -> new Soil(Material.SAND, Material.PRISMARINE, Particle.SPLASH);
            case 4 -> new Soil(Material.MYCELIUM, Material.RED_MUSHROOM_BLOCK, Particle.SPORE_BLOSSOM_AIR);
            case 5 -> new Soil(Material.NETHERRACK, Material.MAGMA_BLOCK, Particle.LAVA);
            case 6 -> new Soil(Material.ROOTED_DIRT, Material.MOSS_BLOCK, Particle.CHERRY_LEAVES);
            case 7 -> new Soil(Material.SMOOTH_BASALT, Material.AMETHYST_BLOCK, Particle.END_ROD);
            case 8 -> new Soil(Material.WHITE_WOOL, Material.LIGHT_BLUE_WOOL, Particle.ELECTRIC_SPARK);
            case 9 -> new Soil(Material.OBSIDIAN, Material.CRYING_OBSIDIAN, Particle.REVERSE_PORTAL);
            default -> new Soil(Material.ROOTED_DIRT, Material.MOSS_BLOCK, Particle.COMPOSTER);
        };
    }

    private static Sound crack(int region) {
        return switch (region) {
            case 1, 3 -> Sound.BLOCK_SAND_BREAK;
            case 2 -> Sound.BLOCK_GLASS_BREAK;
            case 4 -> Sound.BLOCK_ROOTED_DIRT_BREAK;
            case 5 -> Sound.BLOCK_NETHERRACK_BREAK;
            case 7 -> Sound.BLOCK_AMETHYST_BLOCK_BREAK;
            case 8 -> Sound.ENTITY_BREEZE_WIND_BURST;
            case 9 -> Sound.BLOCK_RESPAWN_ANCHOR_CHARGE;
            default -> Sound.BLOCK_GRAVEL_BREAK;
        };
    }

    /** A clod in the air or on the ground, and the frame it goes. */
    private static final class Clod {
        final BlockDisplay model;
        final double x, z;
        final float size, spin;
        final int until;

        Clod(BlockDisplay model, double x, double z, float size, float spin, int until) {
            this.model = model;
            this.x = x;
            this.z = z;
            this.size = size;
            this.spin = spin;
            this.until = until;
        }
    }

    /** Frames clods fly and then lie before they sink away. */
    private static final int LIE = 9;
    /** Most clods at once in a room; beyond that a burst is particles only. */
    private static final int MOST = 110;

    private final World world;
    private final int region;
    private final List<Clod> clods = new ArrayList<>();
    private int quake = Integer.MIN_VALUE;

    Breach(World world, int region) {
        this.world = world;
        this.region = region;
    }

    /** One frame of the ground heaving over something that is about to come out. */
    void tremble(Location at, int now) {
        Soil soil = soil(region);
        world.spawnParticle(Particle.BLOCK, at.clone().add(0, .15, 0), 10, .5, .1, .5, 0, soil.loose.createBlockData());
        world.spawnParticle(soil.breath, at.clone().add(0, .2, 0), 2, .4, .05, .4, 0);
        // One rumble for the whole wave, however many are under the floor.
        if (now == quake) return;
        quake = now;
        world.playSound(at, crack(region), .5f, .6f);
    }

    /** The ground gives way: clods fly out all around. {@code power} 1 for an ordinary enemy, more for a boss. */
    void burst(Location at, double power, int now) {
        Soil soil = soil(region);
        BlockData loose = soil.loose.createBlockData(), chunk = soil.chunk.createBlockData();
        world.spawnParticle(
                Particle.BLOCK, at.clone().add(0, .4, 0), (int) (35 * power), .5 * power, .4, .5 * power, .1, loose);
        world.spawnParticle(soil.breath, at.clone().add(0, .6, 0), (int) (10 * power), .4 * power, .5, .4 * power, .05);
        world.playSound(at, crack(region), .9f, .7f + .2f * (float) Math.random());
        if (power > 1) {
            world.playSound(at, Sound.ENTITY_GENERIC_EXPLODE, .8f, .6f);
            world.spawnParticle(Particle.FLASH, at.clone().add(0, 1, 0), 1, 0, 0, 0, 0, Color.WHITE);
        }
        var random = ThreadLocalRandom.current();
        int count = (int) (6 * power);
        for (int i = 0; i < count && clods.size() < MOST; i++) {
            double angle = (i + random.nextDouble()) * 2 * Math.PI / count;
            double far = (.9 + random.nextDouble() * .7) * power;
            float size = (float) ((.22 + random.nextDouble() * .2) * Math.sqrt(power));
            float spin = random.nextFloat() * 6;
            BlockDisplay model = world.spawn(at, BlockDisplay.class, e -> {
                e.setPersistent(false);
                e.setBlock(random.nextInt(3) == 0 ? chunk : loose);
                e.setInterpolationDuration(4);
                // Already on its way up: the next frame brings it down.
                e.setTransformation(clod(Math.cos(angle) * .3, .3, Math.sin(angle) * .3, size, 0));
            });
            clods.add(new Clod(
                    model, Math.cos(angle) * far, Math.sin(angle) * far, size, spin, now + LIE + random.nextInt(4)));
        }
    }

    /** Dust under something heavy that lands. */
    void land(Location at) {
        world.spawnParticle(
                Particle.BLOCK,
                at.clone().add(0, .1, 0),
                16,
                .5,
                .05,
                .5,
                0,
                soil(region).loose.createBlockData());
        world.playSound(at, Sound.ENTITY_GENERIC_BIG_FALL, .5f, 1.1f);
    }

    /** Glowing breath in the mouth of a cave something is about to run out of. */
    void breathe(Location at) {
        world.spawnParticle(Particle.CLOUD, at.clone().add(0, .8, 0), 4, .7, .5, .7, .01);
        world.spawnParticle(soil(region).breath, at.clone().add(0, 1.2, 0), 4, .8, .7, .8, .01);
    }

    /** Moves the clods on: up, down to the ground, and at last into it. Runs every frame. */
    void step(int now) {
        clods.removeIf(clod -> {
            int left = clod.until - now;
            if (left < 0 || !clod.model.isValid()) {
                clod.model.remove();
                return true;
            }
            int age = clod.model.getTicksLived();
            if (age < 5) morph(clod.model, clod(clod.x * .7, .95, clod.z * .7, clod.size, clod.spin * .5f));
            else if (age < 10) morph(clod.model, clod(clod.x, 0, clod.z, clod.size, clod.spin));
            else if (left == 1) morph(clod.model, clod(clod.x, -.1, clod.z, .01f, clod.spin));
            return false;
        });
    }

    private static void morph(Display display, Transformation shape) {
        display.setInterpolationDelay(0);
        display.setTransformation(shape);
    }

    private static Transformation clod(double x, double y, double z, float size, float spin) {
        Quaternionf turn = new Quaternionf().rotateY(spin).rotateX(spin * .7f);
        return Solid.at((float) x, (float) y + size / 2, (float) z, turn, size, size, size);
    }

    void clear() {
        clods.forEach(clod -> clod.model.remove());
        clods.clear();
    }
}
