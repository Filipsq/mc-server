package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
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
 * The aura around a catch while its rarity is rolled, right where it was caught in the tunnel.
 * Every rarity below legendary has its own particles. From legendary on each rarity adds a layer
 * on top of the earlier ones (a pillar of light, gems, stones, fire, a halo, planets...), and
 * before each of those steps the aura charges up: sparks run in to the animal and a note climbs.
 * At the end the gems fall into the animal and burst. Everything is real blocks and particles,
 * so it needs no resource pack. The blocks and particles are shown only to the hunter.
 */
final class RevealShow {
    private enum Kind {
        /** The ring of gems, one for each rarity from legendary on. */
        GEM(.34f),
        /** Stones torn off the floor from the relic rarity on. */
        STONE(.42f),
        PLANET(.5f),
        /** The core of the black hole above the animal. */
        HOLE(.8f),
        /** The second, wider ring turning the other way. */
        OUTER_GEM(.3f);

        final float size;

        Kind(float size) {
            this.size = size;
        }
    }

    private record Orbiter(BlockDisplay display, Kind kind, int index, int of, int born) {}

    private Plugin plugin;
    private Player player;
    private Rarity tier;
    private int waveAt = Integer.MIN_VALUE;
    private final List<Orbiter> orbiters = new ArrayList<>();
    private int gemCount;
    private boolean burst;

    /** True from the legendary step on: the camera then swings around the animal. */
    boolean epic() {
        return reached(Rarity.LEGENDARNY);
    }

    private boolean reached(Rarity rarity) {
        return tier != null && tier.ordinal() >= rarity.ordinal();
    }

    /** A new rarity step. From legendary on: a flash, a sound, a shock wave and a new layer. */
    void change(Plugin owner, Player viewer, Location middle, Rarity rarity, int age) {
        if (rarity == Rarity.POSPOLITY) return;
        plugin = owner;
        player = viewer;
        tier = rarity;
        if (rarity.ordinal() < Rarity.LEGENDARNY.ordinal()) return;
        waveAt = age;
        sound(cue(rarity), .5f, 1f);
        player.spawnParticle(Particle.FLASH, middle, 1, 0, 0, 0, 0, color(rarity), true);
        show(Particle.END_ROD, middle, 40, .2, .35);
        if (reached(Rarity.BOSKI)) {
            middle.getWorld().strikeLightningEffect(middle.clone().add(2.5, -1, 2.5));
        }
        add(middle, Kind.GEM, gem(rarity), gemCount++, 0, age, color(rarity));
        switch (rarity) {
            case RELIKTOWY -> {
                Material[] stones = {Material.COBBLED_DEEPSLATE, Material.TUFF, Material.ANDESITE, Material.STONE};
                for (int i = 0; i < stones.length; i++) add(middle, Kind.STONE, stones[i], i, stones.length, age, null);
            }
            case ASTRALNY -> {
                Material[] planets = {Material.LAPIS_BLOCK, Material.MAGMA_BLOCK, Material.BLUE_ICE};
                for (int i = 0; i < planets.length; i++) {
                    add(middle, Kind.PLANET, planets[i], i, planets.length, age, null);
                }
            }
            case KOSMICZNY -> add(middle, Kind.HOLE, Material.BLACK_CONCRETE, 0, 1, age, Color.fromRGB(0x7a3cff));
            case WIECZNY -> {
                Material[] lights = {
                    Material.OCHRE_FROGLIGHT, Material.VERDANT_FROGLIGHT, Material.PEARLESCENT_FROGLIGHT
                };
                for (int i = 0; i < 6; i++) add(middle, Kind.OUTER_GEM, lights[i % 3], i, 6, age, null);
            }
            default -> {}
        }
    }

    private void add(Location at, Kind kind, Material block, int index, int of, int age, Color glow) {
        BlockDisplay display = at.getWorld().spawn(at, BlockDisplay.class, d -> {
            d.setPersistent(false);
            d.setVisibleByDefault(false);
            d.setBlock(block.createBlockData());
            d.setBrightness(new Display.Brightness(15, 15));
            if (glow != null) {
                d.setGlowColorOverride(glow);
                d.setGlowing(true);
            }
            d.setTeleportDuration(2);
            d.setInterpolationDuration(2);
            d.setTransformationMatrix(new Matrix4f().scale(.001f));
        });
        player.showEntity(plugin, display);
        orbiters.add(new Orbiter(display, kind, index, of, age));
    }

    /**
     * Every tick while the animal is shown. {@code end} is when its final rarity is revealed and
     * {@code charge} runs from 0 to 1 while the next legendary or rarer step charges up.
     */
    void frame(Location middle, double radius, int age, int end, Particle.DustOptions dust, double charge) {
        if (tier == null) return;
        int sinceEnd = age - end;
        if (sinceEnd < RevealMotion.GEM_FALL_TICKS) {
            if (epic()) {
                pillar(middle, age, dust);
                spiral(middle, radius, age, dust);
                layers(middle, radius, age);
            } else {
                signature(middle, radius, age);
            }
            if (charge > 0) charge(middle, radius, age, charge, dust);
        }
        wave(middle, radius, age, dust);
        orbit(middle, radius, age, sinceEnd);
        if (sinceEnd == RevealMotion.GEM_FALL_TICKS && epic() && !burst) {
            burst = true;
            removeOrbiters();
            burst(middle, radius, dust);
        }
        if (sinceEnd == RevealMotion.GEM_FALL_TICKS + 8 && reached(Rarity.PIERWOTNY)) burst(middle, radius * 2, dust);
    }

    private void burst(Location middle, double radius, Particle.DustOptions dust) {
        player.spawnParticle(Particle.FLASH, middle, 1, 0, 0, 0, 0, color(tier), true);
        show(Particle.FIREWORK, middle, 90, .2, .32);
        show(Particle.END_ROD, middle, 50, .3, .22);
        player.spawnParticle(Particle.DUST, middle, 60, radius, radius, radius, 0, dust, true);
        sound("entity.firework_rocket.large_blast", .7f, 1f);
        sound("entity.firework_rocket.twinkle", .6f, 1.1f);
    }

    /** The own particles of each rarity below legendary. */
    private void signature(Location middle, double radius, int age) {
        double ring = radius * 1.4 + .3;
        switch (tier) {
            case RZADKI -> {
                // Blue drops and bubbles drifting around the animal.
                if (age % 2 == 0) show(Particle.BUBBLE_POP, middle, 3, ring * .7, .02);
                if (age % 3 == 0) show(Particle.FALLING_WATER, middle.clone().add(0, radius + .4, 0), 2, ring * .6, 0);
            }
            case SUPER_RZADKI -> {
                // Purple sparks running around on one ring.
                for (int side = 0; side < 2; side++) {
                    double angle = age * .3 + side * Math.PI;
                    show(Particle.WITCH, around(middle, ring, angle, .2 * Math.sin(age * .2)), 2, .04, 0);
                }
            }
            case UNIKATOWY -> {
                // Green sparkles and falling petals.
                if (age % 2 == 0) show(Particle.HAPPY_VILLAGER, middle, 3, ring * .7, 0);
                if (age % 3 == 0) {
                    show(Particle.FALLING_SPORE_BLOSSOM, middle.clone().add(0, radius + .8, 0), 2, ring * .7, 0);
                }
            }
            case EPICKI -> {
                // Portal dust pulled into the animal.
                show(Particle.PORTAL, middle, 7, .15, 1.3);
                if (age % 4 == 0) show(Particle.WITCH, middle, 2, ring * .6, 0);
            }
            case MAGICZNY -> {
                // Pink petals and the flying letters of an enchanting table.
                show(Particle.ENCHANT, middle, 6, .2, 1.6);
                if (age % 2 == 0) show(Particle.CHERRY_LEAVES, middle.clone().add(0, radius + .8, 0), 2, ring * .7, 0);
            }
            default -> {}
        }
    }

    /** The layers that pile up above legendary: each rarity keeps everything from the ones before. */
    private void layers(Location middle, double radius, int age) {
        if (reached(Rarity.MITYCZNY)) {
            // A ring of fire on the floor.
            double ring = radius * 2.2 + .5;
            for (int i = 0; i < 4; i++) {
                double angle = age * .17 + i * Math.PI / 2;
                show(Particle.FLAME, around(middle, ring, angle, -radius * .85), 1, .03, .005);
            }
        }
        if (reached(Rarity.NIEBIANSKI)) {
            // A halo over the animal and falling snow.
            Particle.DustOptions pale = new Particle.DustOptions(Color.fromRGB(0xcffcff), 1.1f);
            for (int i = 0; i < 5; i++) {
                double angle = age * .21 + i * Math.PI * .4;
                Location at = around(middle, radius * .75, angle, radius + .9);
                player.spawnParticle(Particle.DUST, at, 1, 0, 0, 0, 0, pale, true);
            }
            show(Particle.SNOWFLAKE, middle.clone().add(0, radius + 2.5, 0), 2, radius + 1.2, 0);
        }
        if (reached(Rarity.BOSKI) && age % 9 == 0) {
            // A bolt of sparks striking the animal from a random side.
            ThreadLocalRandom random = ThreadLocalRandom.current();
            double angle = random.nextDouble(Math.PI * 2);
            Location from = around(middle, radius * 2 + 2, angle, radius + 2.5);
            for (int i = 0; i <= 12; i++) {
                double u = i / 12.0;
                Location at = from.clone()
                        .add(middle.toVector().subtract(from.toVector()).multiply(u))
                        .add(random.nextDouble(-.15, .15), random.nextDouble(-.15, .15), random.nextDouble(-.15, .15));
                show(Particle.ELECTRIC_SPARK, at, 1, 0, 0);
            }
        }
        if (reached(Rarity.KOSMICZNY)) {
            // The black hole over the animal pulls sparks in and wears a purple ring.
            Location hole = middle.clone().add(0, radius * 2 + 2.6, 0);
            show(Particle.PORTAL, hole, 5, .1, 1.1);
            if (age % 2 == 0) show(Particle.SQUID_INK, hole, 2, .12, .01);
            Particle.DustOptions violet = new Particle.DustOptions(Color.fromRGB(0x9a5cff), 1.2f);
            for (int i = 0; i < 3; i++) {
                double angle = -age * .3 + i * Math.PI * 2 / 3;
                player.spawnParticle(Particle.DUST, around(hole, 1.3, angle, 0), 1, 0, 0, 0, 0, violet, true);
            }
        }
        if (reached(Rarity.WYMIAROWY)) {
            // Three tall portal rifts standing around the animal.
            double ring = radius * 3 + 1.5;
            for (int rift = 0; rift < 3; rift++) {
                double angle = age * .012 + rift * Math.PI * 2 / 3;
                double u = age * .45 + rift;
                Location at = around(middle, ring + .35 * Math.cos(u), angle, 1.6 * Math.sin(u));
                show(Particle.REVERSE_PORTAL, at, 2, .05, .01);
            }
        }
        if (reached(Rarity.NIESKONCZONY)) {
            // The ∞ sign drawn with sparks over the animal.
            double width = radius * 2.4 + 1;
            Particle.DustOptions gold = new Particle.DustOptions(Color.fromRGB(0xffd458), 1.3f);
            for (int i = 0; i < 6; i++) {
                double[] point = RevealMotion.infinity(age * .14 + i * Math.PI / 3);
                Location at = middle.clone().add(point[0] * width, radius + 1.5, point[1] * width);
                player.spawnParticle(Particle.DUST, at, 1, 0, 0, 0, 0, gold, true);
                if (i % 3 == 0) show(Particle.END_ROD, at, 1, 0, 0);
            }
        }
        if (reached(Rarity.PIERWOTNY)) {
            // A great dome of rainbow sparks over everything.
            double size = radius * 4 + 2.5;
            for (int i = 0; i < 12; i++) {
                int n = age * 12 + i;
                double[] point = RevealMotion.dome(n);
                Location at = middle.clone().add(point[0] * size, point[1] * size - radius, point[2] * size);
                Color rgb = Color.fromRGB(java.awt.Color.HSBtoRGB((n % 90) / 90f, .75f, 1f) & 0xFFFFFF);
                player.spawnParticle(Particle.DUST, at, 1, 0, 0, 0, 0, new Particle.DustOptions(rgb, 1.4f), true);
            }
        }
    }

    /** Sparks running in to the animal while a note climbs: the next aura is charging. */
    private void charge(Location middle, double radius, int age, double charge, Particle.DustOptions dust) {
        double ring = radius * .6 + (radius * 3 + 2.5) * (1 - charge);
        for (int i = 0; i < 8; i++) {
            double angle = age * .45 + i * Math.PI / 4;
            Location at = around(middle, ring, angle, Math.sin(age * .3 + i) * radius * (1 - charge));
            player.spawnParticle(Particle.DUST, at, 1, 0, 0, 0, 0, dust, true);
        }
        show(Particle.END_ROD, middle, 1, ring * .5, .01);
        if (age % 3 == 0) sound("block.note_block.chime", .45f, (float) (.6 + 1.3 * charge));
    }

    /** A column of light from the tunnel floor up through the animal; a rainbow from Boski on. */
    private void pillar(Location middle, int age, Particle.DustOptions dust) {
        if (age % 2 != 0) return;
        boolean rainbow = reached(Rarity.BOSKI);
        for (int i = -4; i < 14; i++) {
            Particle.DustOptions paint = rainbow
                    ? new Particle.DustOptions(
                            Color.fromRGB(java.awt.Color.HSBtoRGB(((i + 4) * 5 + age) % 90 / 90f, .8f, 1f) & 0xFFFFFF),
                            1.6f)
                    : dust;
            Location at = middle.clone().add(0, i * .9, 0);
            player.spawnParticle(Particle.DUST, at, 2, .12, .3, .12, 0, paint, true);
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
                Location at = around(middle, ring, angle, height - radius - .75);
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
            Location at = around(middle, r, Math.PI * 2 * i / points, -radius * .8);
            player.spawnParticle(Particle.DUST, at, 1, 0, 0, 0, 0, dust, true);
            if (since < 3) player.spawnParticle(Particle.END_ROD, at, 1, 0, .05, 0, .02, null, true);
        }
    }

    /** Moves the gems, stones and planets; after the final reveal they all fall into the animal. */
    private void orbit(Location middle, double radius, int age, int sinceEnd) {
        double fall = RevealMotion.gemFall(sinceEnd);
        for (Orbiter orbiter : orbiters) {
            int i = orbiter.index();
            Location at = switch (orbiter.kind()) {
                case GEM -> {
                    double ring = (radius * 1.9 + .6) * fall;
                    double angle = age * .09 + i * Math.PI * 2 / Math.max(1, gemCount);
                    yield around(middle, ring, angle, Math.sin(angle) * ring * .3);
                }
                case STONE -> {
                    double ring = (radius * 2.6 + .9) * fall;
                    double angle = -age * .05 + i * Math.PI * 2 / orbiter.of();
                    double rise = RevealMotion.ease((age - orbiter.born()) / 25.0);
                    yield around(
                            middle,
                            ring,
                            angle,
                            (-radius + rise * radius * .9 + .25 * Math.sin(age * .08 + i * 2)) * fall);
                }
                case PLANET -> {
                    double ring = (radius * 3.2 + 1.6 + i * .7) * fall;
                    double angle = age * (.05 - i * .011) + i * 2.1;
                    yield around(middle, ring, angle, -Math.sin(angle) * ring * .22 + radius * .4);
                }
                case HOLE -> middle.clone().add(0, (radius * 2 + 2.6) * fall, 0);
                case OUTER_GEM -> {
                    double ring = (radius * 2.9 + 1.4) * fall;
                    double angle = -age * .07 + i * Math.PI * 2 / orbiter.of();
                    yield around(middle, ring, angle, -Math.sin(angle) * ring * .35);
                }
            };
            at.setYaw(0);
            at.setPitch(0);
            BlockDisplay display = orbiter.display();
            display.teleport(at);
            double grow = RevealMotion.ease((age - orbiter.born()) / 8.0);
            float size = (float) (orbiter.kind().size * grow * Math.max(.25, fall));
            display.setInterpolationDelay(0);
            display.setTransformationMatrix(new Matrix4f()
                    .rotateY(age * .2f + i)
                    .rotateX(age * .13f)
                    .scale(Math.max(.001f, size))
                    .translate(-.5f, -.5f, -.5f));
        }
    }

    private static Location around(Location middle, double ring, double angle, double height) {
        return middle.clone().add(Math.cos(angle) * ring, height, Math.sin(angle) * ring);
    }

    private void show(Particle particle, Location at, int count, double spread, double speed) {
        player.spawnParticle(particle, at, count, spread, spread, spread, speed, null, true);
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

    private void removeOrbiters() {
        orbiters.forEach(orbiter -> orbiter.display().remove());
        orbiters.clear();
    }

    void clear() {
        removeOrbiters();
        gemCount = 0;
        tier = null;
    }
}
