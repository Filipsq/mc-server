package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Display;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import org.joml.Matrix4f;

/**
 * What the captain tells while the first fish is on its way: Lewiatan has taken his boat, and while he says that nobody has seen the
 * beast for a long time, it stands behind his back and wears the boat as a hat. The player sees it before he does, and sees themselves
 * at the edge of the pier with the rod. The wave it makes takes the float down, and that is the bite.
 */
final class CaptainScene {

    /** Where the player stands, and the captain, with his back to the sea. */
    static final double PLAYER_X = -35.6;

    static final double PLAYER_Z = -0.4;
    static final float PLAYER_YAW = 76;
    static final double CAPTAIN_X = -39.3;
    static final double CAPTAIN_Z = 2.6;
    static final float CAPTAIN_YAW = -120;

    /** Where the beast holds its head, how high at last, and how deep it is before and after. */
    private static final double BEAST_X = -57;

    private static final double BEAST_Z = -6;
    private static final double HIGH = 72.3;
    private static final double DEEP = 49;

    private static final int RISES = 28;
    private static final int STANDS = 72;
    private static final int DIVES = 126;
    private static final int GONE = 144;

    /** When its head meets the water, and when the wave is at the pier. */
    private static final int CRASH = 134;

    private static final int HITS = CRASH + 9;
    private static final int BACK = 160;

    /** How long the words about the key are there: then nothing covers the picture. */
    private static final int SAYS_HOW = 50;

    /** Ticks in which the eyes glide back into the head, and when the fish bites. */
    private static final int GLIDE = 14;

    private static final int BITES = BACK + GLIDE + 7;

    /** The double of the player is there as long as the eyes are not in its head. */
    private static final int DOUBLE_FROM = 24;

    private static final int DOUBLE_TO = BACK + 7;

    private final LowiskoPlugin game;
    private final Player player;
    private final Captain captain;
    private final Cinema cinema;
    private final List<Player> others = new ArrayList<>();
    private final FishHook hook;
    private final Location stand;
    private Location eyes;
    private Location before;
    private int set;
    private int lasts = 1;
    private CaptainBeast beast;
    private Twin twin;
    private ItemDisplay buoy;
    private int now;

    CaptainScene(LowiskoPlugin game, Player player, Captain captain) {
        this.game = game;
        this.player = player;
        this.captain = captain;
        this.hook = player.getFishHook();
        this.eyes = player.getEyeLocation();
        this.before = eyes;
        this.stand = player.getLocation();
        this.cinema = new Cinema(game, player, eyes);
        player.setCooldown(Material.FISHING_ROD, 600);
        for (Player other : player.getWorld().getPlayers()) {
            if (other != player && player.canSee(other)) {
                others.add(other);
                player.hideEntity(game, other);
            }
        }
    }

    private void look(double x, double y, double z, float yaw, float pitch, int length) {
        go(new Location(player.getWorld(), x, y, z, yaw, pitch), length);
        cinema.look(eyes, length);
    }

    private void go(Location to, int length) {
        before = eyes();
        eyes = to;
        set = now;
        lasts = length;
    }

    /** From where the player looks now, on the way from one place to the next. */
    Location eyes() {
        double way = Math.clamp((now - set) / (double) lasts, 0, 1);
        double eased = way * way * (3 - 2 * way);
        return before.clone().add(eyes.toVector().subtract(before.toVector()).multiply(eased));
    }

    /** False when it is over. */
    boolean tick() {
        if (cinema.skips() && now < BACK) {
            player.sendActionBar(Component.empty());
            captain.hush();
            gone();
            now = BACK;
            game.angler(player).ifPresent(angler -> angler.bitesIn(40));
            home(8);
        } else if (now < BACK) {
            play();
        } else if (now == BACK) {
            home(GLIDE);
        }
        if (now < BACK) {
            // The fish waits for the end of the story.
            game.angler(player).ifPresent(angler -> angler.bitesIn(BITES - now));
        }
        twin();
        now++;
        if (cinema.tick()) {
            return true;
        }
        remove();
        return false;
    }

    private void home(int length) {
        go(player.getEyeLocation(), length);
        // What he says shrinks before the eyes are near.
        set -= 4;
        cinema.back(length);
    }

    private void play() {
        switch (now) {
            case 1 -> look(-36.5, 65.6, 0.8, 71, -5, 22);
            case 4 -> captain.say(eyes(), "Lewiatan zabrał", "mi łódź!");
            case 24 -> look(-32.9, 66.5, 1.5, 100, -3, 52);
            case RISES, 50 -> Sounds.deep(player, 0.6);
            case 44, 90, 130 -> captain.hush();
            case 48 -> captain.say(eyes(), "Nosi ją", "jak czapkę!");
            case HITS - Captain.LEAP -> captain.begins();
            case STANDS -> sound(Sound.ENTITY_ELDER_GUARDIAN_AMBIENT, 0.5f, 0.6f);
            case 78 -> look(-33.4, 66.0, 1.4, 101, -5, 54);
            case 94 -> captain.say(eyes(), "Dawno go tu", "nie było...");
            case HITS -> {
                look(-33.3, 66.2, 1.4, 102, -3, 2);
                captain.say(eyes(), "Skąd ta fala?!");
            }
            case HITS + 2 -> look(-33.45, 65.9, 1.4, 100, -5.5f, 2);
            case HITS + 4 -> look(-33.4, 66.0, 1.4, 101, -4.5f, 3);
            default -> {}
        }
        if (now % 20 == 0 && now < SAYS_HOW) {
            player.sendActionBar(Texts.text("<#dfe8f5>Naciśnij <yellow>Shift</yellow>, żeby pominąć"));
        }
        if (now >= RISES && now <= GONE + 4) {
            beast(now);
        }
        if (now > CRASH && now <= HITS) {
            wave((now - CRASH) / (double) (HITS - CRASH));
        }
    }

    /** The player themselves, whom their own game does not draw while they look through other eyes. */
    private void twin() {
        if (hook == null || hook.isDead()) {
            return;
        }
        Location water = hook.getLocation();
        water.setY(Vessel.WATER + 0.05);
        if (now == DOUBLE_FROM && player.hasResourcePack()) {
            Location feet = stand.clone();
            feet.setDirection(water.toVector().subtract(stand.toVector()).setY(0));
            twin = new Twin(game, player, game.skins().of(player), Rod.PATYK, false, feet);
            twin.stance().take(new Stance.Pose(4, 0, 0, 0.5, 0, 5, 0, 38, 6, 0, 8));
            player.hideEntity(game, hook);
            buoy = player.getWorld().spawn(water, ItemDisplay.class, display -> {
                display.setPersistent(false);
                display.setVisibleByDefault(false);
                display.setItemStack(Twin.item("postac/hub/rybak/splawik"));
                display.setBrightness(new Display.Brightness(15, 15));
                display.setTeleportDuration(2);
                display.setTransformationMatrix(new Matrix4f().scale(1.6f));
            });
            player.showEntity(game, buoy);
        }
        if (twin == null) {
            return;
        }
        // The wave takes the float along, and then under.
        double lifts = now >= HITS - 5 && now < HITS ? 0.5 : now >= HITS ? -1.2 : 0.06 * Math.sin(now * 0.2);
        water.add(0, lifts, 0);
        if (now % 2 == 0) {
            buoy.teleport(water);
        }
        if (now == HITS) {
            twin.stance().jolt(9, 0, 10, 18);
        }
        twin.tick(now, water, new Vector(), false);
        if (now >= DOUBLE_TO) {
            single();
        }
    }

    private void single() {
        if (twin != null) {
            twin.remove();
            twin = null;
            buoy.remove();
            if (!hook.isDead()) {
                player.showEntity(game, hook);
            }
        }
    }

    private void beast(int at) {
        GiantRig.Pose pose = pose(at);
        if (beast == null) {
            beast = new CaptainBeast(game, player, pose, CaptainBeast.SIZE, true);
            sound(Sound.ENTITY_GENERIC_SPLASH, 0.6f, 0.5f);
        } else if (at % 2 == 0) {
            beast.pose(pose(at + 2), 2);
        }
        if (at > RISES + 10 && at < STANDS + 30 && at % 2 == 0) {
            foam(at < STANDS ? 1.5 : 0.6);
            beast.drips(pose, at < STANDS ? 30 : 12);
        }
        if (at == CRASH) {
            sound(Sound.ENTITY_PLAYER_SPLASH_HIGH_SPEED, 1, 0.6f);
            sound(Sound.ENTITY_GENERIC_SPLASH, 1, 0.5f);
            crash();
        }
        if (at == GONE + 4) {
            gone();
        }
    }

    /** Where it is in a tick: it comes up slower and slower, looks at the captain and at the player, and falls back. */
    private static GiantRig.Pose pose(int at) {
        double up = ease((at - RISES) / (double) (STANDS - RISES));
        double down = Math.clamp((at - DIVES) / (double) (GONE - DIVES), 0, 1);
        double breath = 0.35 * Math.sin((at - STANDS) * 0.09) * up;
        double looks = Math.sin((at - STANDS) * 0.07);
        return CaptainBeast.rears(
                BEAST_X,
                DEEP + (HIGH - DEEP) * (up - down * down) + breath,
                BEAST_Z,
                // From there it looks at the pier.
                Math.PI / 2 - 0.12 + 0.09 * looks,
                0.13 * looks * up,
                at * 0.12,
                CaptainBeast.SIZE);
    }

    private static double ease(double part) {
        double left = 1 - Math.clamp(part, 0, 1);
        return 1 - left * left * left;
    }

    private Location sea(double x, double z) {
        return new Location(player.getWorld(), x, Vessel.WATER + 0.1, z);
    }

    private void foam(double power) {
        Location at = sea(BEAST_X - 4, BEAST_Z);
        player.spawnParticle(Particle.SPLASH, at, (int) (60 * power), 3.2, 0.1, 3.2, 0.2, null, true);
        player.spawnParticle(Particle.CLOUD, at, (int) (6 * power), 3, 0.05, 3, 0.03, null, true);
    }

    /** It falls back into the sea: a wall of water stands up where it was. */
    private void crash() {
        foam(5);
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int i = 0; i < 170; i++) {
            double angle = random.nextDouble(Math.PI * 2);
            double far = random.nextDouble(1, 6.5);
            double up = random.nextDouble(0.35, 1.25) * (1.15 - far / 9);
            player.spawnParticle(
                    i % 3 == 0 ? Particle.POOF : Particle.CLOUD,
                    sea(BEAST_X - 1 + Math.sin(angle) * far, BEAST_Z + Math.cos(angle) * far),
                    0,
                    Math.sin(angle) * 0.14,
                    up,
                    Math.cos(angle) * 0.14,
                    1,
                    null,
                    true);
        }
        for (Material colour : List.of(Material.WHITE_CONCRETE_POWDER, Material.LIGHT_BLUE_CONCRETE_POWDER)) {
            player.spawnParticle(
                    Particle.DUST_PILLAR,
                    sea(BEAST_X - 1, BEAST_Z),
                    220,
                    4,
                    0.2,
                    4,
                    0.3,
                    colour.createBlockData(),
                    true);
        }
    }

    /** White water runs from there to the pier, from 0 to 1, and hits the captain. */
    private void wave(double part) {
        double x = BEAST_X + 6 + (CAPTAIN_X - 2 - BEAST_X - 6) * part;
        double z = BEAST_Z + 1 + (CAPTAIN_Z - BEAST_Z - 1) * part;
        for (int i = -9; i <= 9; i++) {
            player.spawnParticle(Particle.CLOUD, sea(x - i * i * 0.03, z + i * 0.55), 0, 0.22, 0.13, 0, 1, null, true);
        }
        player.spawnParticle(Particle.SPLASH, sea(x, z), 90, 0.8, 0.5, 3.2, 0.2, null, true);
        if (part >= 1) {
            captain.hops();
            captain.splash(2.4);
            Location at = new Location(player.getWorld(), CAPTAIN_X - 1.2, 65, CAPTAIN_Z - 0.4);
            for (int i = 0; i < 40; i++) {
                ThreadLocalRandom random = ThreadLocalRandom.current();
                player.spawnParticle(
                        Particle.CLOUD,
                        at.clone().add(0, random.nextDouble(-1, 0.6), random.nextDouble(-1.6, 1.6)),
                        0,
                        random.nextDouble(0.05, 0.2),
                        random.nextDouble(0.1, 0.45),
                        random.nextDouble(-0.1, 0.1),
                        1,
                        null,
                        true);
            }
            player.spawnParticle(Particle.SPLASH, at, 220, 0.7, 0.9, 1.2, 0.3, null, true);
            sound(Sound.ENTITY_PLAYER_SPLASH, 1, 0.8f);
        }
    }

    private void sound(Sound sound, float volume, float pitch) {
        player.playSound(player.getEyeLocation(), sound, SoundCategory.VOICE, volume, pitch);
    }

    private void gone() {
        if (beast != null) {
            beast.remove();
            beast = null;
        }
    }

    /** Everything as it was before. */
    void remove() {
        gone();
        single();
        cinema.remove();
        player.setCooldown(Material.FISHING_ROD, 0);
        others.forEach(other -> player.showEntity(game, other));
        others.clear();
    }
}
