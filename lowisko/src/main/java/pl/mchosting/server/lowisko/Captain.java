package pl.mchosting.server.lowisko;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import pl.mchosting.server.api.Figures;

/**
 * The old captain in his rubber boots, for the one player he teaches. He is the fisherman of the hub, who fishes in his own
 * bucket, and it is through this bucket that he goes from place to place.
 */
final class Captain {

    /** Ticks of his movement, which he repeats, and the one in which the fish leaps out of the bucket. */
    private static final int BEAT = 140;

    static final int LEAP = 78;

    /** The bucket stands at his right hand, in blocks. */
    private static final double BUCKET_ASIDE = 0.79;

    private static final double BUCKET_AHEAD = 0.94;

    /** Where the water in the bucket is, over his feet. */
    private static final double BRIM = 0.5;

    /** From his feet to the top of the hat, and from the ground to the air over the bucket. */
    private static final double HAT = 2.62;

    private static final double OVER_BUCKET = 1.05;

    /** Too small to be seen. */
    private static final float NOTHING = 0.001f;

    private static final int GROWS = 8;
    private static final int SHRINKS = 7;

    private static final String[] BODY = {"nogi", "tulow", "glowa", "reka_p", "reka_l", "zylka", "splawik", "ryba"};

    private final LowiskoPlugin game;
    private final Player player;
    private Location feet;
    private Figures.Actor body;
    private Figures.Actor bucket;
    private CaptainBubble bubble;
    private CaptainBubble before;
    private int beat;
    private int age;

    /** Ticks since he began to go; -1 as long as he is here. */
    private int going = -1;

    /** Only his bucket is left. */
    private boolean inside;

    private int nods = -1;

    Captain(LowiskoPlugin game, Player player) {
        this.game = game;
        this.player = player;
    }

    /** Whether he is somewhere. */
    boolean here() {
        return feet != null && going < 0 && !inside;
    }

    double away(double x, double z) {
        return feet == null ? Double.MAX_VALUE : Math.hypot(feet.getX() - x, feet.getZ() - z);
    }

    /**
     * Comes up somewhere.
     *
     * @param swims he stands in the water up to his belt and has left the bucket behind
     */
    void appear(Location where, boolean swims) {
        hush();
        clear();
        feet = where.clone();
        going = -1;
        inside = false;
        age = 0;
        beat = 0;
        nods = -1;
        body = swims ? act("wiadro", "zylka", "splawik", "ryba") : act("wiadro");
        bucket = swims ? null : act(BODY);
        if (body == null) {
            return;
        }
        body.grow(NOTHING, 0);
        body.play();
        body.grow(1, GROWS);
        if (bucket != null) {
            bucket.play();
        }
        splash(swims ? 1.6 : 0.8);
        player.playSound(feet, Sound.ENTITY_ITEM_PICKUP, SoundCategory.VOICE, 0.7f, 0.6f);
    }

    private Figures.Actor act(String... without) {
        Figures figures = game.getServer().getServicesManager().load(Figures.class);
        if (figures == null) {
            return null;
        }
        Set<UUID> audience = Set.of(player.getUniqueId());
        return figures.act(
                        "hub/rybak",
                        new Figures.Place(
                                feet.getWorld().getUID(), feet.getX(), feet.getY(), feet.getZ(), feet.getYaw()),
                        Figures.Style.of(1).leaving(without).shadowless(),
                        () -> audience)
                .orElse(null);
    }

    /** Begins his movement anew: the fish leaps in {@link #LEAP} ticks. */
    void begins() {
        beat = 0;
        if (body != null) {
            body.play();
        }
        if (bucket != null) {
            bucket.play();
        }
    }

    /** Says one sentence in one or two lines; the one before is gone. */
    void say(Location eyes, String... lines) {
        speak(eyes, Arrays.stream(lines).map(CaptainBubble.Row::of).toList());
    }

    /** The same with small lines, like his name. */
    void speak(Location eyes, List<CaptainBubble.Row> rows) {
        hush();
        if (feet == null) {
            return;
        }
        bubble = new CaptainBubble(game, player, hat(), eyes, rows);
        // From inside of the bucket it sounds like that.
        player.playSound(
                feet, Sound.ENTITY_VILLAGER_AMBIENT, SoundCategory.VOICE, inside ? 0.5f : 0.8f, inside ? 0.55f : 0.75f);
        nods = 0;
    }

    /** Is glad. */
    void cheers() {
        player.playSound(player.getEyeLocation(), Sound.ENTITY_VILLAGER_YES, SoundCategory.VOICE, 0.7f, 0.75f);
        nods = 0;
    }

    /** Hops with surprise. */
    void hops() {
        nods = 0;
    }

    void hush() {
        if (before != null) {
            before.remove();
            before = null;
        }
        if (bubble != null) {
            bubble.close();
            before = bubble;
            bubble = null;
        }
    }

    boolean speaks() {
        return bubble != null;
    }

    /** Goes off through his bucket, which stays, or under the water. */
    void leave() {
        if (!here()) {
            return;
        }
        hush();
        going = 0;
        if (body != null) {
            body.grow(NOTHING, SHRINKS);
        }
    }

    /** One tick; {@code eyes} is from where the player looks. */
    void tick(Location eyes) {
        if (before != null) {
            before.tick(hat(), eyes);
            if (before.gone()) {
                before.remove();
                before = null;
            }
        }
        if (feet == null) {
            return;
        }
        age++;
        if (++beat >= BEAT) {
            begins();
        }
        if (bubble != null && bubble.tick(hat(), eyes)) {
            player.playSound(feet, Sound.BLOCK_NOTE_BLOCK_XYLOPHONE, SoundCategory.VOICE, 0.3f, 0.62f);
        }
        nod();
        if (going >= 0) {
            going();
        }
        if (inside && age % 12 == 0) {
            // He is still down there.
            at(Particle.BUBBLE_POP, bucket(), 2, 0.12, 0.01);
        }
    }

    /** He is as lively as his words: he stretches a little when he begins to speak. */
    private void nod() {
        Figures.Actor who = inside ? bucket : body;
        if (nods < 0 || who == null || age <= GROWS || going >= 0) {
            return;
        }
        if (nods == 0) {
            who.grow(1.07f, 2);
        } else if (nods == 2) {
            who.grow(0.98f, 3);
        } else if (nods == 5) {
            who.grow(1, 2);
            nods = -2;
        }
        nods++;
    }

    private void going() {
        going++;
        if (going == SHRINKS - 2) {
            splash(1.4);
        }
        if (going < SHRINKS) {
            return;
        }
        going = -1;
        if (body != null) {
            body.remove();
            body = null;
        }
        if (bucket == null) {
            clear();
        } else {
            inside = true;
        }
    }

    private Location hat() {
        if (feet == null) {
            return player.getEyeLocation();
        }
        return inside ? bucket().add(0, OVER_BUCKET - BRIM, 0) : feet.clone().add(0, HAT, 0);
    }

    /** Where the water is that he goes through. */
    Location bucket() {
        if (bucket == null) {
            return new Location(feet.getWorld(), feet.getX(), Vessel.WATER + 0.1, feet.getZ());
        }
        return bucket(feet);
    }

    /** Where the water in his bucket is when he stands somewhere. */
    static Location bucket(Location feet) {
        double yaw = Math.toRadians(feet.getYaw());
        double cos = Math.cos(yaw);
        double sin = Math.sin(yaw);
        return new Location(
                feet.getWorld(),
                feet.getX() - cos * BUCKET_ASIDE - sin * BUCKET_AHEAD,
                feet.getY() + BRIM,
                feet.getZ() - sin * BUCKET_ASIDE + cos * BUCKET_AHEAD);
    }

    /** Water flies. */
    void splash(double power) {
        splash(player, bucket(), power);
    }

    static void splash(Player player, Location at, double power) {
        at(player, Particle.SPLASH, at, (int) (70 * power), 0.18 * power, 0.12);
        at(player, Particle.BUBBLE_POP, at.clone().add(0, 0.2, 0), (int) (8 * power), 0.2 * power, 0.04);
        player.playSound(at, Sound.ENTITY_PLAYER_SPLASH, SoundCategory.VOICE, (float) Math.min(1, 0.5 * power), 1.2f);
        player.playSound(at, Sound.BLOCK_BUBBLE_COLUMN_UPWARDS_INSIDE, SoundCategory.VOICE, 0.6f, 1.4f);
    }

    private void at(Particle particle, Location place, int count, double wide, double speed) {
        at(player, particle, place, count, wide, speed);
    }

    private static void at(Player player, Particle particle, Location place, int count, double wide, double speed) {
        player.spawnParticle(particle, place, count, wide, wide * 0.6, wide, speed, null, true);
    }

    private void clear() {
        if (body != null) {
            body.remove();
            body = null;
        }
        if (bucket != null) {
            bucket.remove();
            bucket = null;
        }
        feet = null;
        going = -1;
        inside = false;
    }

    /** All of it at once. */
    void remove() {
        for (CaptainBubble one : new CaptainBubble[] {bubble, before}) {
            if (one != null) {
                one.remove();
            }
        }
        bubble = null;
        before = null;
        clear();
    }
}
