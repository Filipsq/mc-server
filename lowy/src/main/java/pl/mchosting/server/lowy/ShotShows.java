package pl.mchosting.server.lowy;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.random.RandomGenerator;
import net.kyori.adventure.sound.Sound;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;

/** Which attack each weapon has, and the strings that hunters are pulling now. */
final class ShotShows {

    /** Ticks a string needs to be pulled all the way, as in Minecraft. */
    private static final int BOW_TICKS = 20;

    private static final int CROSSBOW_TICKS = 25;
    /** And so many less for each level of Quick Charge. */
    private static final int QUICK_CHARGE_TICKS = 5;

    private static final int TRIDENT_TICKS = 10;
    /** Where the shot leaves from, seen from the eye: blocks ahead, to the right and down. */
    private static final double HAND_AHEAD = 2.2;

    private static final double HAND_RIGHT = .5;
    private static final double CROSSBOW_RIGHT = .1;
    private static final double HAND_DOWN = .3;
    /** A flying camera is this many ticks ahead of where the server knows it to be. */
    private static final double CAMERA_LEAD_TICKS = 2;
    /** Where the others see the weapon in the hunter's hands, from their feet: ahead, to the right and up. */
    private static final double GRIP_AHEAD = .86;

    private static final double GRIP_RIGHT = .28;
    private static final double GRIP_UP = 1.29;

    /** The other hunters who may see the shots of a hunter. */
    @FunctionalInterface
    interface Crowd {
        List<Player> of(Player hunter);
    }

    private final Plugin plugin;
    private final RandomGenerator random;
    private final Crowd crowd;
    private final Map<UUID, Pull> pulls = new HashMap<>();

    ShotShows(Plugin plugin, RandomGenerator random, Crowd crowd) {
        this.plugin = plugin;
        this.random = random;
        this.crowd = crowd;
    }

    /** One look of a pulled string. */
    private record Picture(ShotAttack attack, ShotScreen screen) {}

    /**
     * A string being pulled: what is heard until it is let go, what the hunter sees before their eyes, and what the
     * others see in the hunter's hands.
     */
    private record Pull(Weapon weapon, List<String> sounds, Picture own, Picture others) {}

    /** The attack of a weapon. */
    static ShotShow of(Weapon weapon, ShotKit.Dice dice) {
        return switch (weapon) {
            case LUK_MYSLIWEGO -> new LassoShot(dice);
            case LUK_CISOWY -> new YewShot(dice);
            case KUSZA_TRAPERSKA -> new TrapShot(dice);
            case LUK_ELFI -> new ElfShot(dice);
            case KUSZA_STRAZNIKA -> new KnightShot(dice);
            case LUK_PLOMIENI -> new FireShot(dice);
            case KUSZA_BURZY -> new StormShot(dice);
            case LUK_MROZU -> new FrostShot(dice);
            case LUK_DUSZ -> new SoulShot(dice);
            case KUSZA_ENDU -> new PortalShot(dice);
            case LUK_GWIAZD -> new StarShot(dice);
            case PISTOLET -> new PistolShot(dice);
            case REWOLWER -> new SheriffShot(dice);
            case KARABIN -> new TrackerShot(dice);
            case SNAJPERKA -> new OrbitShot(dice);
            case STRZELBA_BURZY -> new TeslaShot(dice);
            case LUK_FENIKSA -> new PhoenixShot(dice);
            case KUSZA_OTCHLANI -> new AbyssShot(dice);
            case LUK_SMOKA -> new DragonShot(dice);
            case DZIALO_GWIEZDNE -> new NovaShot(dice);
            case TROJZAB_GLEBIN -> new SharkShot(dice);
            case TROJZAB_SZTORMU -> new CycloneShot(dice);
        };
    }

    /** The attack of a weapon with the extras its hunter wears. */
    static ShotShow of(Weapon weapon, Outfit outfit, ShotKit.Dice dice) {
        ShotShow plain = of(weapon, dice);
        return outfit.worn().isEmpty() ? plain : new DressedShot(plain, weapon, outfit, dice);
    }

    /** How far a string is pulled after {@code ticks}, from 0 to 1. */
    static double drawn(Weapon weapon, int ticks) {
        int whole = switch (weapon.kind()) {
            case BOW -> BOW_TICKS;
            case CROSSBOW ->
                Math.max(
                        1,
                        CROSSBOW_TICKS
                                - QUICK_CHARGE_TICKS * Charm.of(weapon).getOrDefault(Charm.SZYBKIE_LADOWANIE, 0));
            case THROWN -> TRIDENT_TICKS;
            case GUN -> 1;
        };
        return Math.clamp((double) ticks / whole, 0, 1);
    }

    /** The attacks are models of the resource pack: without it hunters see plain arrows with particles. */
    private boolean available() {
        return CrateShow.available(plugin.getServer());
    }

    private Picture picture(ShotScreen screen, Weapon weapon, Outfit outfit) {
        return new Picture(new ShotAttack(of(weapon, outfit, random::nextDouble), screen), screen);
    }

    /** A tick in which the hunter holds the string of the weapon pulled for {@code ticks}. */
    void pull(Player player, Weapon weapon, Outfit outfit, int ticks) {
        if (weapon.gun() || !available()) {
            return;
        }
        UUID id = player.getUniqueId();
        Pull pull = pulls.get(id);
        if (pull != null && pull.weapon() != weapon) {
            letGo(player);
            pull = null;
        }
        if (pull == null) {
            pull = new Pull(
                    weapon,
                    pullSounds(weapon, outfit),
                    picture(ShotScreen.forHunter(plugin, player), weapon, outfit),
                    picture(ShotScreen.forOthers(plugin, player, crowd), weapon, outfit));
            pulls.put(id, pull);
        }
        double drawn = drawn(weapon, ticks);
        Location eye = player.getEyeLocation();
        Vector ahead = eye.getDirection();
        Vector right = new Vector(-ahead.getZ(), 0, ahead.getX());
        right = right.lengthSquared() < 1e-6 ? new Vector(1, 0, 0) : right.normalize();
        Location hand = eye.add(ahead.clone().multiply(HAND_AHEAD))
                .add(right.clone().multiply(weapon.crossbow() ? CROSSBOW_RIGHT : HAND_RIGHT))
                .add(0, -HAND_DOWN, 0)
                .add(player.getVelocity().multiply(player.isFlying() ? CAMERA_LEAD_TICKS : 0));
        pull.own().attack().pull(hand, ahead, drawn);
        if (player.isInvisible()) {
            // A hunter who aims is a camera over the tunnel: there are no hands to see.
            pull.others().attack().clear();
            return;
        }
        Location grip = player.getLocation()
                .add(0, GRIP_UP, 0)
                .add(ahead.clone().multiply(GRIP_AHEAD))
                .add(right.multiply(GRIP_RIGHT));
        pull.others().attack().pull(grip, ahead, drawn);
    }

    /** The hunter does not pull a string (any more). */
    void letGo(Player player) {
        Pull pull = pulls.remove(player.getUniqueId());
        if (pull == null) {
            return;
        }
        for (Picture picture : List.of(pull.own(), pull.others())) {
            picture.attack().clear();
            if (!pull.weapon().crossbow()) {
                pull.sounds().forEach(picture.screen()::hush);
            }
        }
    }

    /** The sound of a weapon while its string is pulled. */
    static String drawSound(Weapon weapon) {
        return name(weapon) + ".naciag";
    }

    /** The same with the sound of the sparks that gather around the arrow, for a hunter who wears them. */
    private static List<String> pullSounds(Weapon weapon, Outfit outfit) {
        return outfit.wears(ShotExtra.ISKIERKI)
                ? List.of(drawSound(weapon), SparkExtra.sound(ExtraLook.of(outfit.style(), weapon)))
                : List.of(drawSound(weapon));
    }

    /** The sound of a weapon's shot. */
    static String shotSound(Weapon weapon) {
        return name(weapon) + ".strzal";
    }

    /** What a weapon sounds like, for a hunter who has just bought it. */
    Sound voice(Weapon weapon) {
        return available() ? ShotScreen.ofPack(shotSound(weapon), 1, 1) : WeaponLook.shotSound(weapon);
    }

    private static String name(Weapon weapon) {
        return weapon.name().toLowerCase(Locale.ROOT);
    }

    /** The attack of a shot that leaves the weapon now; empty when the hunters play without the pack. */
    Optional<ShotAttack> fired(Player player, Weapon weapon, Outfit outfit) {
        letGo(player);
        return available()
                ? Optional.of(picture(ShotScreen.forAll(plugin, player, crowd), weapon, outfit)
                        .attack())
                : Optional.empty();
    }
}
