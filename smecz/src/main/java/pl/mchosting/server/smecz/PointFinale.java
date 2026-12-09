package pl.mchosting.server.smecz;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The show when a player with a bought point effect wins a point: the ball hits the floor and the
 * court explodes, shakes, darkens under a lightning strike, or bursts into fireworks or confetti.
 * Only looks: nothing changes in the game and no block is touched.
 */
final class PointFinale {

    /** Ticks the show lasts. */
    static final int LENGTH = 30;

    private static final Sound BOOM = Sound.sound(Key.key("entity.generic.explode"), Sound.Source.MASTER, 1f, 0.7f);
    private static final Sound RUMBLE =
            Sound.sound(Key.key("entity.warden.sonic_boom"), Sound.Source.MASTER, 0.6f, 0.6f);
    private static final Sound THUNDER =
            Sound.sound(Key.key("entity.lightning_bolt.thunder"), Sound.Source.MASTER, 1f, 0.9f);
    private static final Sound WIND = Sound.sound(Key.key("item.elytra.flying"), Sound.Source.MASTER, 0.5f, 0.6f);
    private static final Sound PARTY = Sound.sound(Key.key("entity.player.levelup"), Sound.Source.MASTER, 0.8f, 1.4f);

    private static final Color[] PARTY_COLORS = {
        Color.fromRGB(0xff4d6d),
        Color.fromRGB(0xffd23f),
        Color.fromRGB(0x3fd2ff),
        Color.fromRGB(0x7cff6b),
        Color.fromRGB(0xc86bff),
        Color.fromRGB(0xff8a2b)
    };

    private final BallEffect effect;
    private final Location at;
    private final Supplier<List<Player>> viewers;
    private final BlockData floor;
    private final List<BlockDisplay> bumps = new ArrayList<>();
    /** The tick each bump went up, in the same order as {@link #bumps}. */
    private final List<Integer> bumpSince = new ArrayList<>();

    private int tick;

    PointFinale(BallEffect effect, Location at, Supplier<List<Player>> viewers) {
        this.effect = effect;
        this.at = at;
        this.viewers = viewers;
        Material below = at.clone().subtract(0, 1, 0).getBlock().getType();
        this.floor = (below.isAir() ? Material.BIRCH_PLANKS : below).createBlockData();
    }

    /** One tick of the show; false once it is over and everything it spawned is gone. */
    boolean tick() {
        switch (effect) {
            case SPIKE_BLAST -> blast();
            case SPIKE_LIGHTNING -> lightning();
            case SPIKE_FIREWORK -> fireworks();
            case SPIKE_CONFETTI -> confetti();
            default -> {}
        }
        lowerBumps();
        tick++;
        if (tick > LENGTH) {
            stop();
            return false;
        }
        return true;
    }

    /** Removes what is still standing (the match ended early). */
    void stop() {
        for (BlockDisplay bump : bumps) {
            bump.remove();
        }
        bumps.clear();
        bumpSince.clear();
    }

    // ---- the shows ------------------------------------------------------

    /** TNT: a big explosion, then a wave runs over the floor and lifts it ring after ring. */
    private void blast() {
        if (tick == 0) {
            for (Player player : viewers.get()) {
                player.spawnParticle(Particle.EXPLOSION_EMITTER, at, 1, 0, 0, 0, 0);
                player.spawnParticle(Particle.LAVA, at, 20, 0.6, 0.3, 0.6, 0);
                player.playSound(BOOM, at.getX(), at.getY(), at.getZ());
                player.playSound(RUMBLE, at.getX(), at.getY(), at.getZ());
            }
        }
        if (tick >= 2 && tick <= 16 && tick % 2 == 0) {
            double radius = (tick - 1) * 0.6;
            int points = (int) Math.max(8, radius * 7);
            for (int i = 0; i < points; i++) {
                double angle = Math.PI * 2 * i / points;
                Location spot = at.clone().add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius);
                for (Player player : viewers.get()) {
                    player.spawnParticle(Particle.DUST_PILLAR, spot, 3, 0.1, 0.1, 0.1, 0, floor);
                }
                if (i % 2 == 0) {
                    bump(spot);
                }
            }
        }
    }

    /** Lightning: the sky goes dark, clouds gather, the bolt hits the ball's spot. */
    private void lightning() {
        if (tick == 0) {
            for (Player player : viewers.get()) {
                player.addPotionEffect(new PotionEffect(PotionEffectType.DARKNESS, 50, 0, false, false, false));
                player.playSound(WIND, at.getX(), at.getY(), at.getZ());
            }
        }
        if (tick < 12) {
            Location sky = at.clone().add(0, 9, 0);
            for (Player player : viewers.get()) {
                player.spawnParticle(Particle.LARGE_SMOKE, sky, 25, 3.5, 0.6, 3.5, 0.01);
                player.spawnParticle(Particle.CAMPFIRE_COSY_SMOKE, sky, 4, 3, 0.3, 3, 0.005);
            }
        }
        if (tick == 12 || tick == 18) {
            World world = at.getWorld();
            if (world != null) {
                world.strikeLightningEffect(at);
            }
            for (Player player : viewers.get()) {
                player.spawnParticle(Particle.ELECTRIC_SPARK, at, 80, 1.5, 0.3, 1.5, 0.4);
                player.spawnParticle(Particle.END_ROD, at, 40, 0.2, 4, 0.2, 0.05);
                player.playSound(THUNDER, at.getX(), at.getY(), at.getZ());
            }
        }
    }

    /** Fireworks: three volleys of rockets bursting right over the spot. */
    private void fireworks() {
        if (tick != 0 && tick != 7 && tick != 14) {
            return;
        }
        World world = at.getWorld();
        if (world == null) {
            return;
        }
        for (int n = 0; n < 3; n++) {
            final int i = n;
            Location up = at.clone().add((i - 1) * 2.0, 3 + tick * 0.2, (tick % 2) * 1.5 - 0.75);
            Firework rocket = world.spawn(up, Firework.class, firework -> {
                FireworkMeta meta = firework.getFireworkMeta();
                meta.addEffect(FireworkEffect.builder()
                        .with(i % 2 == 0 ? FireworkEffect.Type.BALL_LARGE : FireworkEffect.Type.STAR)
                        .withColor(PARTY_COLORS[(tick + i) % PARTY_COLORS.length])
                        .withFade(PARTY_COLORS[(tick + i + 3) % PARTY_COLORS.length])
                        .flicker(true)
                        .trail(true)
                        .build());
                firework.setFireworkMeta(meta);
                firework.setPersistent(false);
            });
            rocket.detonate();
        }
    }

    /** Confetti: a fountain of colours from the floor that rains down around the spot. */
    private void confetti() {
        if (tick == 0) {
            for (Player player : viewers.get()) {
                player.playSound(PARTY, at.getX(), at.getY(), at.getZ());
            }
        }
        if (tick > 20) {
            return;
        }
        for (Player player : viewers.get()) {
            player.spawnParticle(Particle.TOTEM_OF_UNDYING, at, 25, 0.3, 0.2, 0.3, 0.7);
            for (Color color : PARTY_COLORS) {
                player.spawnParticle(
                        Particle.DUST,
                        at.clone().add(0, 5, 0),
                        3,
                        3.5,
                        1.5,
                        3.5,
                        0,
                        new Particle.DustOptions(color, 1.6f));
            }
        }
    }

    // ---- the moving floor -------------------------------------------------

    /** A slice of the floor jumps up and falls back: no real block moves. */
    private void bump(Location spot) {
        World world = spot.getWorld();
        if (world == null) {
            return;
        }
        Location base = spot.clone();
        base.setX(Math.floor(base.getX()));
        base.setZ(Math.floor(base.getZ()));
        base.setY(Math.floor(at.getY()) - 0.98);
        BlockDisplay bump = world.spawn(base, BlockDisplay.class, display -> {
            display.setBlock(floor);
            display.setPersistent(false);
            display.setInterpolationDuration(3);
        });
        bump.setInterpolationDelay(0);
        bump.setTransformation(
                new Transformation(new Vector3f(0, 0.45f, 0), new Quaternionf(), new Vector3f(1f), new Quaternionf()));
        bumps.add(bump);
        bumpSince.add(tick);
    }

    private void lowerBumps() {
        for (int i = bumps.size() - 1; i >= 0; i--) {
            int age = tick - bumpSince.get(i);
            BlockDisplay bump = bumps.get(i);
            if (age == 3) {
                bump.setInterpolationDelay(0);
                bump.setTransformation(
                        new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(1f), new Quaternionf()));
            } else if (age >= 7) {
                bump.remove();
                bumps.remove(i);
                bumpSince.remove(i);
            }
        }
    }
}
