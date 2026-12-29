package pl.mchosting.server.lowisko;

import java.util.concurrent.ThreadLocalRandom;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/**
 * The end: the captain comes out of the water before the raft and says what this is all about, and behind him somebody with a boat on
 * the head looks out of the sea. The eyes glide over the bow for it: from the seat the mast stands in the way.
 */
final class CaptainFarewell {

    static final int LASTS = 214;
    static final int PRESENT = 100;

    /** How high his feet are when he stands in the water. */
    static final double STANDS = Vessel.WATER - 0.95;

    private static final int PEEPS = 84;
    private static final int DIVES = 168;
    private static final int BACK = 194;
    private static final int GLIDE = 15;

    /** How long the words about the key are there: then nothing covers the picture. */
    private static final int SAYS_HOW = 50;

    /** The eyes: before the seat, and over the water. */
    private static final double BOW = 3.1;

    private static final double OVER = 2.15;

    private static final double SIZE = 2.1;

    /** How high the head comes, and how far under that it waits. */
    private static final double PEEP = Vessel.WATER + 4.4;

    private static final double DEEP = 14;

    private final LowiskoPlugin game;
    private final Player player;
    private final Captain captain;
    private final Cinema cinema;
    private final Location from;
    private final Vector ahead;
    private final Vector right;
    private Location eyes;
    private CaptainBeast beast;
    private int now;
    private boolean seen;

    /** @param yaw where the bow of the raft points */
    CaptainFarewell(LowiskoPlugin game, Player player, Captain captain, float yaw) {
        this.game = game;
        this.player = player;
        this.captain = captain;
        this.from = player.getLocation();
        from.setYaw(yaw);
        double turned = Math.toRadians(yaw);
        this.ahead = new Vector(-Math.sin(turned), 0, Math.cos(turned));
        this.right = new Vector(-ahead.getZ(), 0, ahead.getX());
        this.eyes = player.getEyeLocation();
        this.cinema = new Cinema(game, player, eyes);
    }

    Location eyes() {
        return eyes;
    }

    private Location sea(double forward, double aside, double y) {
        Location at = from.clone()
                .add(ahead.clone().multiply(forward))
                .add(right.clone().multiply(aside));
        at.setY(y);
        at.setPitch(0);
        return at;
    }

    private void look(double forward, double aside, double over, float turn, float pitch, int length) {
        eyes = sea(forward, aside, Vessel.WATER + over);
        eyes.setYaw(from.getYaw() + turn);
        eyes.setPitch(pitch);
        cinema.look(eyes, length);
    }

    /** False when it is over. */
    boolean tick() {
        now++;
        if (cinema.skips() && now < BACK) {
            captain.leave();
            gone();
            now = BACK;
        }
        if (now < BACK) {
            play();
            if (now % 20 == 1 && now < SAYS_HOW) {
                player.sendActionBar(Texts.text("<#dfe8f5>Naciśnij <yellow>Shift</yellow>, żeby pominąć"));
            }
        } else if (now == BACK) {
            player.sendActionBar(Component.empty());
            eyes = player.getEyeLocation();
            cinema.back(GLIDE);
        }
        seen |= !cinema.tick();
        return now < LASTS || !seen;
    }

    private void play() {
        switch (now) {
            case 1 -> {
                look(BOW, 0, OVER, 0, 2, 20);
                Location at = sea(BOW + 5.4, -2.4, STANDS);
                at.setDirection(eyes.toVector().subtract(at.toVector()).setY(0));
                captain.appear(at, true);
                sound(Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.35f, 1);
            }
            case 14 -> captain.say(eyes, "Brawo! Teraz", "złap Lewiatana");
            case 54 -> captain.say(eyes, "i oddaj mi łódź!");
            case 74 -> look(BOW - 0.6, 0.15, OVER + 0.2, 1, -1, 70);
            case PEEPS, PEEPS + 20 -> Sounds.deep(player, 0.6);
            case 98 -> captain.say(eyes, "Ciekawe,", "gdzie on jest...");
            case DIVES + 7 -> {
                captain.hush();
                captain.hops();
                captain.splash(2);
                splash();
            }
            case DIVES + 16 -> captain.leave();
            default -> {}
        }
        if (now >= PEEPS) {
            peep();
        }
    }

    private void peep() {
        if (beast == null && now < DIVES) {
            beast = new CaptainBeast(game, player, pose(now), SIZE, true);
        }
        if (beast == null) {
            return;
        }
        if (now % 2 == 0) {
            beast.pose(pose(now + 2), 2);
        }
        if (now > PEEPS + 8 && now < DIVES + 8 && now % 2 == 0) {
            Location at = beast.head(pose(now));
            at.setY(Vessel.WATER + 0.1);
            boolean rises = now < PEEPS + 34;
            player.spawnParticle(Particle.SPLASH, at, rises ? 60 : 24, 2.6, 0.1, 2.6, 0.1, null, true);
            beast.drips(pose(now), rises ? 24 : 8);
        }
        if (now == DIVES + 18) {
            gone();
        }
    }

    /** White water where the head goes under. */
    private void splash() {
        Location place = beast == null ? sea(20, 5, 0) : beast.head(pose(now));
        place.setY(Vessel.WATER + 0.1);
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int i = 0; i < 90; i++) {
            double angle = random.nextDouble(Math.PI * 2);
            double far = random.nextDouble(0.6, 4.5);
            player.spawnParticle(
                    i % 3 == 0 ? Particle.POOF : Particle.CLOUD,
                    place.clone().add(Math.sin(angle) * far, 0, Math.cos(angle) * far),
                    0,
                    Math.sin(angle) * 0.1,
                    random.nextDouble(0.2, 0.75),
                    Math.cos(angle) * 0.1,
                    1,
                    null,
                    true);
        }
        player.spawnParticle(Particle.SPLASH, place, 300, 3, 0.3, 3, 0.2, null, true);
        sound(Sound.ENTITY_PLAYER_SPLASH_HIGH_SPEED, 0.9f, 0.6f);
        sound(Sound.ENTITY_GENERIC_SPLASH, 0.8f, 0.6f);
    }

    private void sound(Sound sound, float volume, float pitch) {
        player.playSound(player.getEyeLocation(), sound, SoundCategory.VOICE, volume, pitch);
    }

    private GiantRig.Pose pose(int at) {
        double up = 1 - Math.pow(1 - Math.clamp((at - PEEPS) / 38.0, 0, 1), 3);
        double down = Math.clamp((at - DIVES) / 14.0, 0, 1);
        double looks = Math.sin((at - PEEPS) * 0.085);
        Location place = sea(BOW + 18, 5.2, PEEP - DEEP * (1 - up + down * down) + 0.2 * Math.sin(at * 0.1));
        // It looks at the player.
        double heading = Math.atan2(from.getX() - place.getX(), from.getZ() - place.getZ());
        return CaptainBeast.rears(
                place.getX(), place.getY(), place.getZ(), heading + 0.2 * looks * up, 0.1 * looks, at * 0.12, SIZE);
    }

    private void gone() {
        if (beast != null) {
            beast.remove();
            beast = null;
        }
    }

    void remove() {
        gone();
        cinema.remove();
    }
}
