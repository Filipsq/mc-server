package pl.mchosting.server.lowisko;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/** The little Lewiatan of {@link CalfLesson} as its player sees and hears it; nobody else does. See {@link CalfSwim}. */
final class CalfFriend {

    /** Ticks between two poses; the game of the player draws everything between. */
    private static final int BEAT = 2;

    /** Blocks from its head to the lower edge of the cloud. */
    private static final double ABOVE = 0.6;

    /** How many times as big the cloud is as over other animals. */
    private static final float CLOUD = 1.4f;

    /** Sounds from farther away than this seem to come from here: a small voice does not carry over the sea. */
    private static final double NEAR = 9;

    /** Ticks for which its eyes are shut when it blinks. */
    private static final int SHUT = 3;

    /** What the cloud shows over the words. */
    enum Picture {
        SELF("ikona_dzidzius"),
        MOTHER("ikona_wielka_lewiatan"),
        ROD("wedka_patyk"),
        HERRING("ikona_sledz"),
        PERCH("ikona_okon"),
        TROUT("ikona_pstrag"),
        URCHIN("ikona_najezka"),
        SHELL("ikona_skarb_muszla"),
        RAFT("lodka_tratwa"),
        BOAT("lodka_lodz");

        private final String model;

        Picture(String model) {
            this.model = "lowisko/" + model;
        }
    }

    final CalfSwim swim = new CalfSwim();

    private final LowiskoPlugin game;
    private final Player player;
    private final World world;
    private CalfBody body;
    private CalfSwim.Pose shown;
    private boolean there;
    private int ticks;

    /** Ticks until its eyes shut for a moment, and how much longer it is happy whatever it does. */
    private int blinks = 50;

    private int joys;

    private Bubble bubble;
    private Picture picture;
    private List<String> words = List.of();
    private int talks;
    private Location cloud;

    CalfFriend(LowiskoPlugin game, Player player) {
        this.game = game;
        this.player = player;
        this.world = player.getWorld();
    }

    /** Comes up at a place where nobody has looked. */
    void appear(double x, double z, double heading, double down) {
        swim.appear(x, z, heading, down);
        there = true;
        shown = null;
        if (body != null) {
            body.remove();
            body = null;
        }
    }

    /** It is so deep that nobody sees it any more. */
    void hide() {
        there = false;
        if (body != null) {
            body.remove();
            body = null;
        }
    }

    boolean there() {
        return there;
    }

    /** It says one or two short lines; the picture stands over them. */
    void say(Picture about, int length, String... lines) {
        List<String> now = List.of(lines);
        if (bubble != null && !bubble.closes() && about == picture && now.equals(words)) {
            talks = Math.max(talks, length);
            return;
        }
        if (bubble != null) {
            bubble.remove();
        }
        picture = about;
        words = now;
        talks = length;
        cloud = over();
        bubble = new Bubble(game, player, cloud, about.model, slot(about));
        bubble.roomy(CLOUD);
        bubble.say(Arrays.stream(lines)
                .map(line -> new Bubble.Line(
                        Bubble.fits(line), line, line.equals(lines[0]) ? Bubble.INK : Bubble.GREEN, false))
                .toList());
        Sounds.bubble(player);
        chirps(1.6f);
    }

    /** The same with its name over the cloud. */
    void introduce(String name, Picture about, int length, String... lines) {
        say(about, length, lines);
        bubble.title(game, name);
    }

    /** It is happy for so long, whatever it does. */
    void enjoys(int length) {
        joys = length;
    }

    /** How wide a slot with the picture would be, in blocks. */
    private static float slot(Picture about) {
        return switch (about) {
            case HERRING, PERCH, TROUT -> 1.35f;
            case RAFT, ROD -> 0.95f;
            default -> 0.88f;
        };
    }

    boolean talks() {
        return bubble != null && !bubble.closes();
    }

    /** It closes its cloud. */
    void hush() {
        if (bubble != null) {
            bubble.close();
        }
    }

    void tick() {
        ticks++;
        if (there) {
            move();
        }
        talk();
    }

    private void move() {
        CalfSwim.Turn turn = swim.tick();
        if (body != null && body.broken()) {
            body.remove();
            body = null;
        }
        if (body == null) {
            Location at = new Location(world, swim.x(), swim.y(), swim.z());
            if (at.isChunkLoaded()) {
                shown = swim.pose();
                body = new CalfBody(game, player, shown);
            }
        } else if (ticks % BEAT == 0) {
            CalfSwim.Pose pose = swim.pose();
            if (!pose.equals(shown)) {
                shown = pose;
                body.pose(pose, BEAT);
            }
        }
        if (body != null) {
            body.look(eyes());
        }
        switch (turn) {
            case OUT -> comesOut();
            case IN -> fallsIn();
            case NOTHING -> water();
        }
    }

    private CalfBody.Eyes eyes() {
        if (--joys > 0 || swim.looks() && swim.mood() == CalfSwim.Mood.GLAD) {
            return CalfBody.Eyes.HAPPY;
        }
        if (--blinks <= 0) {
            // Now and then twice.
            blinks = ThreadLocalRandom.current().nextInt(5) == 0
                    ? 9
                    : ThreadLocalRandom.current().nextInt(45, 95);
        }
        return blinks <= SHUT ? CalfBody.Eyes.SHUT : CalfBody.Eyes.OPEN;
    }

    private void comesOut() {
        Location at = surface(swim.x(), swim.z());
        boolean leaps = swim.flies();
        player.spawnParticle(Particle.SPLASH, at, leaps ? 40 : 18, 0.5, 0.05, 0.5, 0.1);
        player.spawnParticle(Particle.BUBBLE_POP, at, 8, 0.5, 0.02, 0.5, 0.02);
        if (leaps) {
            plays(Sound.ENTITY_DOLPHIN_JUMP, 0.8f, 1.3f);
        } else {
            plays(Sound.ENTITY_DOLPHIN_SPLASH, 0.3f, 1.6f);
        }
    }

    private void fallsIn() {
        Location at = surface(swim.x(), swim.z());
        player.spawnParticle(Particle.SPLASH, at, 90, 0.7, 0.1, 0.7, 0.25);
        player.spawnParticle(Particle.FISHING, at, 26, 0.3, 0, 0.3, 0.12);
        player.spawnParticle(Particle.BUBBLE_POP, at, 14, 0.8, 0.02, 0.8, 0.02);
        plays(Sound.ENTITY_DOLPHIN_SPLASH, 0.9f, 1.2f);
    }

    /** What it does to the water while it swims, and what runs off it in the air. */
    private void water() {
        if (swim.flies()) {
            if (ticks % 2 == 0) {
                Location at = new Location(world, swim.x(), swim.y(), swim.z());
                player.spawnParticle(Particle.FALLING_WATER, at, 6, 0.5, 0.2, 0.5, 0);
                player.spawnParticle(Particle.SPLASH, at, 5, 0.4, 0.2, 0.4, 0);
            }
            return;
        }
        double deep = CalfSwim.SWIMS - swim.y();
        if (deep > 1.4 || ticks % 2 != 0) {
            return;
        }
        if (swim.looks()) {
            if (ticks % 14 == 0) {
                player.spawnParticle(Particle.FISHING, surface(swim.x(), swim.z()), 4, 0.35, 0, 0.35, 0.03);
            }
        } else if (swim.pace() > 0.12) {
            // Two little waves from its neck, and foam behind it when it hurries.
            player.spawnParticle(Particle.FISHING, surface(swim.headX(), swim.headZ()), 3, 0.25, 0, 0.25, 0.05);
            if (swim.pace() > 0.27) {
                Location back = surface(2 * swim.x() - swim.headX(), 2 * swim.z() - swim.headZ());
                player.spawnParticle(Particle.SPLASH, back, 5, 0.3, 0.05, 0.3, 0.05);
                player.spawnParticle(Particle.SPLASH, surface(swim.headX(), swim.headZ()), 3, 0.25, 0.05, 0.25, 0);
            }
        }
    }

    private Location surface(double x, double z) {
        return new Location(world, x, Vessel.WATER + 0.1, z);
    }

    private void talk() {
        if (bubble == null) {
            return;
        }
        if (--talks <= 0 || !there) {
            bubble.close();
        }
        Location goal = over();
        // Softer than its head, so that the words can be read while it hops.
        double soft = goal.distanceSquared(cloud) > 9 ? 0.5 : 0.18;
        cloud = cloud.clone().add(goal.toVector().subtract(cloud.toVector()).multiply(soft));
        if (!bubble.tick(cloud)) {
            bubble = null;
        }
    }

    private Location over() {
        double top = Math.clamp(swim.headY() + 0.45, Beast.SURFACE + 0.5, Beast.SURFACE + 4);
        return new Location(world, swim.headX(), top + ABOVE, swim.headZ());
    }

    /** Its own voice. */
    void chirps(float pitch) {
        plays(Sound.ENTITY_DOLPHIN_PLAY, 0.9f, pitch);
    }

    void plays(Sound sound, float volume, float pitch) {
        Location ear = player.getEyeLocation();
        Location from = new Location(world, swim.x(), swim.y(), swim.z());
        Vector way = from.toVector().subtract(ear.toVector());
        double far = way.length();
        player.playSound(
                far <= NEAR ? from : ear.add(way.multiply(NEAR / far)), sound, SoundCategory.NEUTRAL, volume, pitch);
    }

    void remove() {
        hide();
        if (bubble != null) {
            bubble.remove();
            bubble = null;
        }
    }
}
