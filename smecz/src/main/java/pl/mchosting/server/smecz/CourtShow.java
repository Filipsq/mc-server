package pl.mchosting.server.smecz;

import java.util.List;
import java.util.Locale;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.Player;

/**
 * Shows bought in the Smecz! shop: entrances (during the countdown), victories (on the end screen)
 * and exits (the last moment before the court is left). Each one has a start sound, a timed path
 * of light around the player that builds up and fades, and a finale burst with its own sound.
 * Only particles and sounds relative to the player: no entities, nothing to clean up, no effect on
 * the game. Ids of the first sixteen never change, players own them.
 */
enum CourtShow {
    VORTEX(
            "Ognisty wir",
            Material.BLAZE_POWDER,
            100,
            0xff6026,
            Stage.ENTRY,
            "item.firecharge.use",
            "entity.blaze.shoot",
            Particle.FLAME),
    WAVE(
            "Morska fala",
            Material.PRISMARINE_CRYSTALS,
            90,
            0x34dfff,
            Stage.ENTRY,
            "entity.player.splash",
            "entity.dolphin.splash",
            Particle.SPLASH),
    PORTAL(
            "Portal wymiarów",
            Material.ENDER_PEARL,
            140,
            0xb36bff,
            Stage.ENTRY,
            "block.respawn_anchor.charge",
            "entity.enderman.teleport",
            Particle.PORTAL),
    PETALS(
            "Kwiat wiśni",
            Material.CHERRY_SAPLING,
            90,
            0xff98c8,
            Stage.ENTRY,
            "block.cherry_leaves.place",
            "block.amethyst_block.chime",
            Particle.CHERRY_LEAVES),
    ORBITS(
            "Orbity",
            Material.END_CRYSTAL,
            130,
            0x7affda,
            Stage.ENTRY,
            "block.beacon.activate",
            "block.beacon.power_select",
            Particle.END_ROD),
    LIGHTNING(
            "Burza",
            Material.LIGHTNING_ROD,
            150,
            0x88baff,
            Stage.ENTRY,
            "block.respawn_anchor.charge",
            "entity.lightning_bolt.thunder",
            Particle.ELECTRIC_SPARK),
    WINGS(
            "Złote skrzydła",
            Material.FEATHER,
            180,
            0xffcd43,
            Stage.ENTRY,
            "entity.phantom.flap",
            "entity.player.levelup",
            Particle.WAX_ON),
    FROST(
            "Lodowe kolce",
            Material.BLUE_ICE,
            110,
            0x9defff,
            Stage.ENTRY,
            "block.amethyst_cluster.place",
            "block.glass.break",
            Particle.SNOWFLAKE),
    PULSE(
            "Neonowy puls",
            Material.ECHO_SHARD,
            100,
            0x48ff84,
            Stage.ENTRY,
            "block.beacon.ambient",
            "block.note_block.bit",
            Particle.GLOW),
    COMETS(
            "Deszcz komet",
            Material.FIRE_CHARGE,
            150,
            0xff8990,
            Stage.ENTRY,
            "entity.firework_rocket.launch",
            "entity.generic.explode",
            Particle.LAVA),
    CROWN(
            "Korona mistrza",
            Material.GOLDEN_HELMET,
            190,
            0xffdb44,
            Stage.VICTORY,
            "block.bell.use",
            "entity.player.levelup",
            Particle.WAX_ON),
    BLOOM(
            "Rozkwit",
            Material.PINK_TULIP,
            110,
            0xff85c4,
            Stage.VICTORY,
            "block.azalea.place",
            "block.amethyst_block.chime",
            Particle.CHERRY_LEAVES),
    FOUNTAIN(
            "Fontanna gwiazd",
            Material.NETHER_STAR,
            160,
            0x75edff,
            Stage.VICTORY,
            "block.bubble_column.upwards_inside",
            "entity.firework_rocket.twinkle",
            Particle.FIREWORK),
    HEART(
            "Serce kibiców",
            Material.RED_DYE,
            120,
            0xff405d,
            Stage.VICTORY,
            "entity.villager.celebrate",
            "entity.experience_orb.pickup",
            Particle.HEART),
    TROPHY(
            "Puchar ligi",
            Material.GOLD_INGOT,
            200,
            0xffba24,
            Stage.VICTORY,
            "block.bell.use",
            "ui.toast.challenge_complete",
            Particle.TOTEM_OF_UNDYING),
    RAINBOW(
            "Tęczowa fala",
            Material.AMETHYST_SHARD,
            170,
            0xa284ff,
            Stage.VICTORY,
            "block.amethyst_block.chime",
            "entity.firework_rocket.twinkle_far",
            Particle.FIREWORK),
    // Added in the night shift of 20.12: four more victories and the new exits.
    THUNDER_RING(
            "Krąg piorunów",
            Material.TRIDENT,
            160,
            0x9fd0ff,
            Stage.VICTORY,
            "block.respawn_anchor.charge",
            "entity.lightning_bolt.thunder",
            Particle.ELECTRIC_SPARK),
    ICE_THRONE(
            "Lodowy tron",
            Material.PACKED_ICE,
            150,
            0xbff4ff,
            Stage.VICTORY,
            "block.amethyst_cluster.break",
            "block.glass.break",
            Particle.SNOWFLAKE),
    GALAXY_BURST(
            "Gwiezdna eksplozja",
            Material.END_CRYSTAL,
            190,
            0x9b6bff,
            Stage.VICTORY,
            "block.beacon.activate",
            "entity.firework_rocket.large_blast",
            Particle.END_ROD),
    MVP_SPOTLIGHT(
            "Reflektor MVP",
            Material.BEACON,
            250,
            0xffe27a,
            Stage.VICTORY,
            "block.beacon.power_select",
            "ui.toast.challenge_complete",
            Particle.TOTEM_OF_UNDYING),
    PIXELS(
            "Świetlne piksele",
            Material.PRISMARINE_SHARD,
            80,
            0x7ff6ff,
            Stage.EXIT,
            "block.beacon.deactivate",
            "entity.enderman.teleport",
            Particle.END_ROD),
    SMOKE(
            "Zasłona dymu",
            Material.GRAY_DYE,
            80,
            0x8a8a8a,
            Stage.EXIT,
            "block.fire.extinguish",
            "entity.generic.extinguish_fire",
            Particle.LARGE_SMOKE),
    RIFT(
            "Szczelina wymiarów",
            Material.ENDER_EYE,
            130,
            0xa45cff,
            Stage.EXIT,
            "block.respawn_anchor.set_spawn",
            "entity.enderman.teleport",
            Particle.REVERSE_PORTAL),
    FLARE(
            "Ognisty błysk",
            Material.FIRE_CHARGE,
            100,
            0xff7a1f,
            Stage.EXIT,
            "item.firecharge.use",
            "entity.blaze.shoot",
            Particle.FLAME),
    SHATTER(
            "Lodowe odłamki",
            Material.ICE,
            100,
            0xc8f6ff,
            Stage.EXIT,
            "block.amethyst_block.break",
            "block.glass.break",
            Particle.SNOWFLAKE),
    GUST(
            "Wir wiatru",
            Material.WIND_CHARGE,
            110,
            0xf0f6ff,
            Stage.EXIT,
            "entity.breeze.charge",
            "entity.breeze.wind_burst",
            Particle.GUST),
    SAKURA_FALL(
            "Płatki sakury",
            Material.PINK_PETALS,
            110,
            0xff9fd0,
            Stage.EXIT,
            "block.cherry_leaves.break",
            "block.amethyst_block.chime",
            Particle.CHERRY_LEAVES),
    DEREZ(
            "Cyfrowy rozpad",
            Material.REDSTONE,
            130,
            0x52ff9a,
            Stage.EXIT,
            "block.beacon.deactivate",
            "block.note_block.bit",
            Particle.ELECTRIC_SPARK),
    BEAM(
            "Strzał energii",
            Material.LIGHT_BLUE_DYE,
            140,
            0x4fd8ff,
            Stage.EXIT,
            "block.beacon.activate",
            "entity.firework_rocket.launch",
            Particle.END_ROD),
    STARBURST(
            "Złote gwiazdy",
            Material.GLOWSTONE_DUST,
            150,
            0xffd23a,
            Stage.EXIT,
            "entity.firework_rocket.twinkle",
            "entity.firework_rocket.blast",
            Particle.WAX_ON);

    /** When a show plays. The slot names are the cosmetic slots on the player's account. */
    enum Stage {
        ENTRY("smecz_wejscie", 56, "Animacje wejścia"),
        VICTORY("smecz_wygrana", 100, "Animacje zwycięstwa"),
        EXIT("smecz_wyjscie", 30, "Animacje wyjścia");

        final String slot;
        final int duration;
        final String title;

        Stage(String slot, int duration, String title) {
            this.slot = slot;
            this.duration = duration;
            this.title = title;
        }
    }

    final String name;
    final Material icon;
    final int price;
    final Stage stage;
    private final int rgb;
    private final Sound start;
    private final Sound finale;
    private final Particle burst;

    CourtShow(
            String name, Material icon, int price, int rgb, Stage stage, String start, String finale, Particle burst) {
        this.name = name;
        this.icon = icon;
        this.price = price;
        this.rgb = rgb;
        this.stage = stage;
        this.start = Sound.sound(Key.key(start), Sound.Source.PLAYER, 0.7f, 1f);
        this.finale = Sound.sound(Key.key(finale), Sound.Source.PLAYER, 0.8f, 1f);
        this.burst = burst;
    }

    static String slot(Stage stage) {
        return stage.slot;
    }

    String id() {
        return stage.slot + "." + name().toLowerCase(Locale.ROOT);
    }

    int duration() {
        return stage.duration;
    }

    /** The tick of the finale burst: the last drawn frame. */
    int finaleTick() {
        return duration() - 2;
    }

    /** One tick of the show around {@code origin} (the player's feet, facing their yaw). */
    void frame(Location origin, List<Player> viewers, int tick) {
        if (tick < 0 || tick >= duration() || tick % 2 != 0) return;
        if (tick == 0) {
            for (Player viewer : viewers) viewer.playSound(start, origin.getX(), origin.getY(), origin.getZ());
        }
        double t = (double) tick / duration(), turn = t * 2 * Math.PI;
        double yaw = Math.toRadians(origin.getYaw());
        // Builds up, holds and fades; an exit stays at full size to the very end, then bursts.
        double scale = stage == Stage.EXIT ? Math.min(1, t * 5) : Math.min(1, Math.min(t * 6, (1 - t) * 8));
        for (int i = 0; i < 16; i++) {
            double u = i / 16.0, a = u * 2 * Math.PI, s = Math.sin(a), c = Math.cos(a);
            double x = 0, y = 0, z = 0;
            int color = i % 4 == 0 ? 0xfff5dc : rgb;
            switch (this) {
                case VORTEX -> {
                    x = Math.cos(a + turn * 3);
                    z = Math.sin(a + turn * 3);
                    y = u * 2.7;
                }
                case WAVE -> {
                    x = 3 * u - 1.5;
                    y = .9 + .65 * Math.sin(a + turn * 3);
                    z = Math.cos(turn) * .7;
                }
                case PORTAL -> {
                    x = 1.35 * Math.cos(a + turn);
                    y = 1.5 + 1.35 * Math.sin(a + turn);
                    z = .45;
                }
                case PETALS -> {
                    x = Math.cos(a + turn) * 1.3;
                    z = Math.sin(a + turn) * 1.3;
                    y = 3 * ((u * 7 + 1 - t) % 1);
                }
                case ORBITS -> {
                    x = c * 1.35;
                    y = 1.2 + s * Math.sin(turn * 2);
                    z = s * Math.cos(turn * 2) * 1.35;
                }
                case LIGHTNING -> {
                    x = (i % 2 == 0 ? 1 : -1) * (.9 + .28 * Math.sin(i * 7 + tick));
                    y = 3.6 * (1 - u);
                    z = .3 * Math.cos(tick + i);
                }
                case WINGS -> {
                    double f = (i / 2 + 1) / 8.0;
                    x = (i % 2 == 0 ? 1 : -1) * (.3 + f * 1.4);
                    y = 1 + f * (1 + .55 * Math.sin(turn * 3));
                    z = -.4 - f * .4;
                }
                case FROST -> {
                    x = c;
                    z = s;
                    y = .12 + (i % 2 == 0 ? 1.6 : .8) * ((t * 3) % 1);
                }
                case PULSE -> {
                    double r = .4 + 1.5 * ((t * 3) % 1);
                    x = c * r;
                    z = s * r;
                    y = .1;
                }
                case COMETS -> {
                    double f = (u * 5 + 2 * t) % 1;
                    x = 1.3 * c + .7 - f;
                    z = s;
                    y = 4 * (1 - f);
                }
                case CROWN -> {
                    x = c * .72;
                    z = s * .72;
                    y = 2.35 + (i % 2) * .38 + .12 * Math.sin(turn * 3);
                }
                case BLOOM -> {
                    double r = 1 + .48 * Math.cos(a * 5 + turn);
                    x = c * r;
                    z = s * r;
                    y = .2 + .55 * (1 - Math.cos(turn));
                }
                case FOUNTAIN -> {
                    double f = (u * 3 + 2 * t) % 1;
                    x = c * f * 2;
                    z = s * f * 2;
                    y = 1 + 8 * f * (1 - f);
                }
                case HEART -> {
                    x = 1.1 * s * s * s;
                    y = 3 + .075 * (13 * c - 5 * Math.cos(2 * a) - 2 * Math.cos(3 * a) - Math.cos(4 * a));
                }
                case TROPHY -> {
                    double f = (i / 2) / 7.0;
                    x = (i % 2 == 0 ? 1 : -1) * (f == 0 ? .45 : f < .4 ? .1 : f * .75);
                    y = 2.25 + f * 1.45 + .12 * Math.sin(turn * 3);
                }
                case RAINBOW -> {
                    x = c * 1.6;
                    z = s * 1.6;
                    y = 1.3 + Math.sin(a + turn * 3);
                    color = java.awt.Color.HSBtoRGB((float) (u + t), .85f, 1) & 0xffffff;
                }
                case THUNDER_RING -> {
                    // Four bolts standing around the winner, flickering as they turn.
                    double bolt = (i % 4) * Math.PI / 2 + turn;
                    double h = (i / 4) / 3.0;
                    double r = 1.5 + ((i / 4) % 2 == 0 ? .25 : -.25);
                    x = Math.cos(bolt) * r;
                    z = Math.sin(bolt) * r;
                    y = 3.2 * (1 - h);
                }
                case ICE_THRONE -> {
                    // Ice spikes of a throne back behind the winner, and the seat around the legs.
                    x = (u - .5) * 1.8;
                    z = -.75;
                    y = i % 2 == 0 ? 1.5 + .9 * Math.abs(Math.sin(a * 2)) : .5 + .1 * Math.sin(turn * 2);
                }
                case GALAXY_BURST -> {
                    double r = .3 + 2.4 * t;
                    double arm = a + turn * 2 + u * 3;
                    x = Math.cos(arm) * r;
                    z = Math.sin(arm) * r;
                    y = 1.2 + .2 * Math.sin(arm * 2);
                    color = i % 2 == 0 ? rgb : 0x6fe7ff;
                }
                case MVP_SPOTLIGHT -> {
                    // A cone of light from above, narrowing to the winner's head.
                    double f = (u * 4 + t * 3) % 1;
                    double r = 1.3 * (.3 + f * .7);
                    x = Math.cos(a * 4 + turn) * r;
                    z = Math.sin(a * 4 + turn) * r;
                    y = 2.2 + f * 2.6;
                }
                case PIXELS -> {
                    x = ((i * 7) % 5 - 2) * .15;
                    z = ((i * 3) % 5 - 2) * .15;
                    y = .1 + 1.9 * ((u + t * 2.5) % 1);
                    color = i % 3 == 0 ? 0xffffff : rgb;
                }
                case SMOKE -> {
                    double r = 1.2 * (1 - t * .7);
                    x = Math.cos(a + turn) * r;
                    z = Math.sin(a + turn) * r;
                    y = .2 + 1.6 * t + .3 * Math.sin(a * 3);
                }
                case RIFT -> {
                    double w = .9 * (1 - t * .7);
                    x = Math.cos(a) * w;
                    y = 1 + 1.3 * Math.sin(a);
                    z = .6;
                }
                case FLARE -> {
                    x = Math.cos(a + turn * 4) * (.7 - .3 * u);
                    z = Math.sin(a + turn * 4) * (.7 - .3 * u);
                    y = u * 2.4 + t;
                }
                case SHATTER -> {
                    double r = .3 + 1.8 * t;
                    x = c * r;
                    z = s * r;
                    y = .2 + 1.6 * ((i * 5 % 16) / 16.0);
                }
                case GUST -> {
                    double r = .3 + .8 * u;
                    x = Math.cos(a * 2 + turn * 6) * r;
                    z = Math.sin(a * 2 + turn * 6) * r;
                    y = 2.6 * u;
                }
                case SAKURA_FALL -> {
                    double r = .5 + 1.5 * t;
                    x = Math.cos(a + turn * 2) * r;
                    z = Math.sin(a + turn * 2) * r;
                    y = 1 + .6 * Math.sin(a * 2 + turn * 3);
                }
                case DEREZ -> {
                    // Scan lines running down the body.
                    x = (u * 2 % 1 - .5) * 1.2;
                    z = i < 8 ? .35 : -.35;
                    y = 2 * (1 - (t * 1.5 + (i % 2) * .1) % 1);
                }
                case BEAM -> {
                    x = c * .3;
                    z = s * .3;
                    y = t * 6 + u * 1.5;
                }
                case STARBURST -> {
                    double r = 2.2 * t;
                    x = c * r;
                    z = s * r;
                    y = 1 + 1.5 * Math.sin(a * 3) * t;
                }
            }
            Location at = origin.clone()
                    .add(
                            scale * (x * Math.cos(yaw) - z * Math.sin(yaw)),
                            .08 + y * scale,
                            scale * (x * Math.sin(yaw) + z * Math.cos(yaw)));
            var dust = new Particle.DustOptions(Color.fromRGB(color), 1.25f);
            for (Player viewer : viewers) viewer.spawnParticle(Particle.DUST, at, 1, 0, 0, 0, 0, dust);
        }
        if (tick == finaleTick()) {
            finale(origin, viewers);
        }
    }

    /** The closing burst with its sound; also on its own when a player leaves in the middle of a match. */
    void finale(Location origin, List<Player> viewers) {
        Location chest = origin.clone().add(0, 1.1, 0);
        var dust = new Particle.DustOptions(Color.fromRGB(rgb), 1.6f);
        for (Player viewer : viewers) {
            viewer.playSound(finale, origin.getX(), origin.getY(), origin.getZ());
            viewer.spawnParticle(burst, chest, 24, .45, .7, .45, .06);
            viewer.spawnParticle(Particle.DUST, chest, 20, .5, .8, .5, 0, dust);
        }
    }
}
