package pl.mchosting.server.lowisko;

import java.time.Duration;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.ShadowColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.title.Title;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;

/**
 * The short cut of the captain, for the player too: the eyes fly over the bucket, dive into it, everything is water, and out of the
 * bucket at the other end of the pier they come again.
 */
final class CaptainDive {

    private static final Key SHEET = Key.key("mchosting", "legendy_loading");
    private static final int WATER = 0x1C6FA8;

    private static final int DIVES = 17;
    private static final int UNDER = 23;
    private static final int THERE = 27;
    private static final int COMES_UP = 32;
    private static final int LANDS = 42;
    private static final int GLIDE = 14;

    private final Player player;
    private final Location in;
    private final Location out;
    private final Location feet;
    private final Runnable arrived;
    private final Cinema cinema;
    private Location eyes;
    private int now;

    /**
     * @param in the water in the first bucket
     * @param out that in the other one
     * @param feet where the player stands afterwards and looks
     * @param arrived called when everything is water
     */
    CaptainDive(LowiskoPlugin game, Player player, Location in, Location out, Location feet, Runnable arrived) {
        this.player = player;
        this.in = in.clone();
        this.out = out.clone();
        this.feet = feet.clone();
        this.arrived = arrived;
        this.eyes = player.getEyeLocation();
        this.cinema = new Cinema(game, player, eyes);
        player.setCooldown(Material.FISHING_ROD, 200);
    }

    Location eyes() {
        return eyes;
    }

    private Location over(Location bucket, double up, float yaw, float pitch) {
        Location at = bucket.clone().add(0, up, 0);
        at.setYaw(yaw);
        at.setPitch(pitch);
        return at;
    }

    /** False when it is over. */
    boolean tick() {
        float before = eyes.getYaw();
        switch (now) {
            case 4 -> go(over(in, 1.9, before, 86), DIVES - 4);
            case DIVES -> go(over(in, -1.2, before, 89), 9);
            case DIVES + 3 -> {
                Captain.splash(player, in, 2.2);
                water();
            }
            case UNDER -> sound(Sound.AMBIENT_UNDERWATER_ENTER, 0.9f, 1.1f);
            case THERE -> {
                player.teleport(feet);
                arrived.run();
                eyes = over(out, 0.15, feet.getYaw(), -70);
                cinema.cut(eyes);
            }
            case THERE + 3 -> cinema.cut(eyes);
            case COMES_UP -> {
                sound(Sound.AMBIENT_UNDERWATER_EXIT, 0.9f, 1.2f);
                // Up and back at once, so that the two old men come into the picture.
                Location up = over(out, 2.2, feet.getYaw(), 12);
                go(up.add(feet.toVector().subtract(out.toVector()).setY(0).multiply(0.45)), LANDS - COMES_UP + 4);
            }
            case COMES_UP + 5 -> {
                // Not before the eyes are out of it: drops as big as the picture are only blue squares.
                Captain.splash(player, out, 2);
                player.spawnParticle(Particle.CLOUD, out, 6, 0.25, 0.1, 0.25, 0.07, null, true);
            }
            case LANDS -> {
                eyes = player.getEyeLocation();
                cinema.back(GLIDE);
            }
            default -> {}
        }
        now++;
        if (cinema.tick()) {
            return true;
        }
        remove();
        return false;
    }

    private void go(Location to, int length) {
        eyes = to;
        cinema.look(to, length);
    }

    /** Everything is blue until the eyes are at the other bucket. */
    private void water() {
        Component sheet = player.hasResourcePack()
                ? Component.text("\uE000", TextColor.color(WATER)).font(SHEET).shadowColor(ShadowColor.none())
                : Component.empty();
        player.showTitle(Title.title(
                sheet,
                Component.empty(),
                Title.Times.times(Duration.ofMillis(150), Duration.ofMillis(450), Duration.ofMillis(300))));
    }

    private void sound(Sound sound, float volume, float pitch) {
        player.playSound(player.getEyeLocation(), sound, SoundCategory.VOICE, volume, pitch);
    }

    void remove() {
        cinema.remove();
        player.setCooldown(Material.FISHING_ROD, 0);
    }
}
