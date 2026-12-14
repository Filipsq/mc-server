package pl.mchosting.server.smecz;

import java.util.List;
import java.util.Locale;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.Player;

/** Timed paths relative to the athlete. No world entities or changes to match physics. */
enum CourtShow {
    VORTEX("Ognisty wir", Material.BLAZE_POWDER, 100, 0xff6026),
    WAVE("Morska fala", Material.PRISMARINE_CRYSTALS, 90, 0x34dfff),
    PORTAL("Portal wymiarów", Material.ENDER_PEARL, 140, 0xb36bff),
    PETALS("Kwiat wiśni", Material.CHERRY_SAPLING, 90, 0xff98c8),
    ORBITS("Orbity", Material.END_CRYSTAL, 130, 0x7affda),
    LIGHTNING("Burza", Material.LIGHTNING_ROD, 150, 0x88baff),
    WINGS("Złote skrzydła", Material.FEATHER, 180, 0xffcd43),
    FROST("Lodowe kolce", Material.BLUE_ICE, 110, 0x9defff),
    PULSE("Neonowy puls", Material.ECHO_SHARD, 100, 0x48ff84),
    COMETS("Deszcz komet", Material.FIRE_CHARGE, 150, 0xff8990),
    CROWN("Korona mistrza", Material.GOLDEN_HELMET, 190, 0xffdb44, true),
    BLOOM("Rozkwit", Material.PINK_TULIP, 110, 0xff85c4, true),
    FOUNTAIN("Fontanna gwiazd", Material.NETHER_STAR, 160, 0x75edff, true),
    HEART("Serce kibiców", Material.RED_DYE, 120, 0xff405d, true),
    TROPHY("Puchar ligi", Material.GOLD_INGOT, 200, 0xffba24, true),
    RAINBOW("Tęczowa fala", Material.AMETHYST_SHARD, 170, 0xa284ff, true);

    final String name;
    final Material icon;
    final int price;
    final boolean victory;
    private final int rgb;

    CourtShow(String name, Material icon, int price, int rgb) {
        this(name, icon, price, rgb, false);
    }

    CourtShow(String name, Material icon, int price, int rgb, boolean victory) {
        this.name = name;
        this.icon = icon;
        this.price = price;
        this.rgb = rgb;
        this.victory = victory;
    }

    static String slot(boolean victory) {
        return victory ? "smecz_wygrana" : "smecz_wejscie";
    }

    String id() {
        return slot(victory) + "." + name().toLowerCase(Locale.ROOT);
    }

    int duration() {
        return victory ? 100 : 56;
    }

    void frame(Location origin, List<Player> viewers, int tick) {
        if (tick < 0 || tick >= duration() || tick % 2 != 0) return;
        double t = (double) tick / duration(), turn = t * 2 * Math.PI;
        double yaw = Math.toRadians(origin.getYaw());
        double scale = Math.min(1, Math.min(t * 6, (1 - t) * 8));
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
            }
            Location at = origin.clone()
                    .add(
                            scale * (x * Math.cos(yaw) - z * Math.sin(yaw)),
                            .08 + y * scale,
                            scale * (x * Math.sin(yaw) + z * Math.cos(yaw)));
            var dust = new Particle.DustOptions(Color.fromRGB(color), 1.25f);
            for (Player viewer : viewers) viewer.spawnParticle(Particle.DUST, at, 1, 0, 0, 0, 0, dust);
        }
    }
}
