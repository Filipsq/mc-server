package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.SoundCategory;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.joml.Matrix4f;

/**
 * The show around a legendary or rarer catch, right where it was caught in the tunnel: a pillar
 * of light, a shock wave on every new rarity, a double spiral of sparks and a ring of gem blocks
 * that gets one more block with each rarity. At the end the gems fall into the animal and burst.
 * Everything is real blocks and particles, so it needs no resource pack. The blocks are shown only
 * to the hunter.
 */
final class RevealShow {
    private static final float GEM_SIZE = .34f;

    private Plugin plugin;
    private Player player;
    private Rarity tier;
    private int waveAt = Integer.MIN_VALUE;
    private final List<BlockDisplay> gems = new ArrayList<>();
    private final List<Integer> gemBorn = new ArrayList<>();
    private boolean burst;

    boolean active() {
        return tier != null;
    }

    /** A new rarity step: from legendary on, a flash, a sound, a shock wave and one more gem. */
    void change(Plugin owner, Player viewer, Location middle, Rarity rarity, int age) {
        if (rarity.ordinal() < Rarity.LEGENDARNY.ordinal()) return;
        plugin = owner;
        player = viewer;
        tier = rarity;
        waveAt = age;
        sound(cue(rarity), .5f, 1f);
        player.spawnParticle(Particle.FLASH, middle, 1, 0, 0, 0, 0, color(rarity), true);
        player.spawnParticle(Particle.END_ROD, middle, 40, .2, .2, .2, .35, null, true);
        if (rarity.ordinal() >= Rarity.BOSKI.ordinal()) {
            middle.getWorld().strikeLightningEffect(middle.clone().add(2.5, -1, 2.5));
        }
        BlockDisplay gem = middle.getWorld().spawn(middle, BlockDisplay.class, d -> {
            d.setPersistent(false);
            d.setVisibleByDefault(false);
            d.setBlock(gem(rarity).createBlockData());
            d.setBrightness(new Display.Brightness(15, 15));
            d.setGlowColorOverride(color(rarity));
            d.setGlowing(true);
            d.setTeleportDuration(2);
            d.setInterpolationDuration(2);
            d.setTransformationMatrix(new Matrix4f().scale(.001f));
        });
        player.showEntity(plugin, gem);
        gems.add(gem);
        gemBorn.add(age);
    }

    /** Every tick while the animal is shown: {@code end} is when its final rarity is revealed. */
    void frame(Location middle, double radius, int age, int end, Particle.DustOptions dust) {
        if (tier == null) return;
        int sinceEnd = age - end;
        if (sinceEnd < RevealMotion.GEM_FALL_TICKS) {
            pillar(middle, age, dust);
            spiral(middle, radius, age, dust);
        }
        wave(middle, radius, age, dust);
        gems(middle, radius, age, sinceEnd);
        if (sinceEnd == RevealMotion.GEM_FALL_TICKS && !burst) {
            burst = true;
            gems.forEach(BlockDisplay::remove);
            gems.clear();
            player.spawnParticle(Particle.FLASH, middle, 1, 0, 0, 0, 0, color(tier), true);
            player.spawnParticle(Particle.FIREWORK, middle, 90, .2, .2, .2, .32, null, true);
            player.spawnParticle(Particle.END_ROD, middle, 50, .3, .3, .3, .22, null, true);
            player.spawnParticle(Particle.DUST, middle, 60, radius, radius, radius, 0, dust, true);
            sound("entity.firework_rocket.large_blast", .7f, 1f);
            sound("entity.firework_rocket.twinkle", .6f, 1.1f);
        }
    }

    /** A column of light in the rarity colour, from the tunnel floor up through the animal. */
    private void pillar(Location middle, int age, Particle.DustOptions dust) {
        if (age % 2 != 0) return;
        for (int i = -4; i < 14; i++) {
            Location at = middle.clone().add(0, i * .9, 0);
            player.spawnParticle(Particle.DUST, at, 2, .12, .3, .12, 0, dust, true);
        }
        player.spawnParticle(Particle.END_ROD, middle.clone().add(0, -2, 0), 2, .25, 0, .25, .12, null, true);
    }

    /** Two strands of sparks spiralling up around the animal. */
    private void spiral(Location middle, double radius, int age, Particle.DustOptions dust) {
        double ring = radius * 1.35 + .4;
        for (int strand = 0; strand < 2; strand++) {
            for (int k = 0; k < 4; k++) {
                double angle = RevealMotion.spiralAngle(age, k) + strand * Math.PI;
                double height = RevealMotion.spiralHeight(age, k) * (radius * 2 + 1.5);
                Location at = middle.clone().add(Math.cos(angle) * ring, height - radius - .75, Math.sin(angle) * ring);
                player.spawnParticle(Particle.DUST, at, 1, 0, 0, 0, 0, dust, true);
            }
        }
    }

    /** A ring that runs out along the floor from the animal at every new rarity. */
    private void wave(Location middle, double radius, int age, Particle.DustOptions dust) {
        int since = age - waveAt;
        if (since < 0 || since > RevealMotion.WAVE_TICKS) return;
        double r = radius + RevealMotion.waveRadius(since);
        int points = 28;
        for (int i = 0; i < points; i++) {
            double angle = Math.PI * 2 * i / points;
            Location at = middle.clone().add(Math.cos(angle) * r, -radius * .8, Math.sin(angle) * r);
            player.spawnParticle(Particle.DUST, at, 1, 0, 0, 0, 0, dust, true);
            if (since < 3) player.spawnParticle(Particle.END_ROD, at, 1, 0, .05, 0, .02, null, true);
        }
    }

    /** The gems circle on a tilted ring, then fall into the animal after the final reveal. */
    private void gems(Location middle, double radius, int age, int sinceEnd) {
        int count = gems.size();
        double ring = (radius * 1.9 + .6) * RevealMotion.gemFall(sinceEnd);
        for (int i = 0; i < count; i++) {
            BlockDisplay gem = gems.get(i);
            double angle = age * .09 + i * Math.PI * 2 / count;
            Location at =
                    middle.clone().add(Math.cos(angle) * ring, Math.sin(angle) * ring * .3, Math.sin(angle) * ring);
            at.setYaw(0);
            at.setPitch(0);
            gem.teleport(at);
            double grow = RevealMotion.ease((age - gemBorn.get(i)) / 8.0);
            float size = (float) (GEM_SIZE * grow * Math.max(.25, RevealMotion.gemFall(sinceEnd)));
            gem.setInterpolationDelay(0);
            gem.setTransformationMatrix(new Matrix4f()
                    .rotateY(age * .2f + i)
                    .rotateX(age * .13f)
                    .scale(Math.max(.001f, size))
                    .translate(-.5f, -.5f, -.5f));
        }
    }

    private void sound(String key, float volume, float pitch) {
        player.playSound(player, key, SoundCategory.PLAYERS, volume, pitch);
    }

    private static String cue(Rarity rarity) {
        return switch (rarity) {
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
    }

    /** Each rarity from legendary on adds its own block to the ring. */
    private static Material gem(Rarity rarity) {
        return switch (rarity) {
            case LEGENDARNY -> Material.GOLD_BLOCK;
            case RELIKTOWY -> Material.COPPER_BLOCK;
            case MITYCZNY -> Material.REDSTONE_BLOCK;
            case NIEBIANSKI -> Material.DIAMOND_BLOCK;
            case BOSKI -> Material.BEACON;
            case ASTRALNY -> Material.SEA_LANTERN;
            case KOSMICZNY -> Material.CRYING_OBSIDIAN;
            case WYMIAROWY -> Material.AMETHYST_BLOCK;
            case WIECZNY -> Material.OCHRE_FROGLIGHT;
            case NIESKONCZONY -> Material.SHROOMLIGHT;
            default -> Material.PEARLESCENT_FROGLIGHT;
        };
    }

    private static Color color(Rarity rarity) {
        String hex = Colors.RAINBOW.equals(rarity.color()) ? "#ffffff" : rarity.color();
        return Color.fromRGB(Integer.parseInt(hex.substring(1), 16));
    }

    void clear() {
        gems.forEach(BlockDisplay::remove);
        gems.clear();
        gemBorn.clear();
        tier = null;
    }
}
