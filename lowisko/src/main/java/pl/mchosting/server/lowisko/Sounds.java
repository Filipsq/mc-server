package pl.mchosting.server.lowisko;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.SoundGroup;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/**
 * Everything the angler hears. With the resource pack these are our own sounds (resourcepack/lowisko_sfx.py,
 * docs/lowisko-dzwieki.md); a player without it hears the sounds of the game that were here before.
 *
 * <p>Sounds with a tune are never played higher or lower: they are in the key of the music. Only noises (water, the
 * reel) get a little chance in their pitch, so that they do not sound like a machine.
 */
final class Sounds {

    /** Our events in sounds.json; the nine catches are in {@link #catchKey}. */
    enum Cue {
        CAST("rzut"),
        LAND("plusk"),
        TRAIL("podplywa"),
        BITE("branie"),
        HOOK("zaciecie"),
        QUICK("szybkie"),
        CLICK("kolowrotek"),
        SLACK("luz"),
        AWAY("ucieka"),
        BACK("wraca"),
        WARN("skok"),
        LOST("zerwana"),
        LEAP("wyskok"),
        MUTATION("mutacja"),
        FIRST("nowa"),
        PERFECT("idealny"),
        SEA("morze"),
        MUSIC("muzyka"),
        MUSIC_DAY("muzyka_dzien"),
        MUSIC_NIGHT("muzyka_noc"),
        /** A part of a boat is nailed on. */
        BUILT("budowa"),
        GOLD("zloto"),
        /** The fjord, the volcano, and the sunken city with the Abyss, heard now and then. */
        ICE("lod"),
        LAVA("lawa"),
        DEEP("glebia"),
        /** What drives the boats, see {@link Engine}, and the water along their hulls. */
        DINGHY("lodka_ponton"),
        SCOOTER("lodka_skuter"),
        SPEEDBOAT("lodka_motorowka"),
        DIESEL("lodka_diesel"),
        STEAM("lodka_para"),
        SCREW("lodka_sruba"),
        SAILS("lodka_zagle"),
        HULL("lodka_kadlub");

        final String key;

        Cue(String name) {
            key = "mchosting:lowisko." + name;
        }
    }

    /**
     * After this many seconds the sea and the music are started again. Their files are 3 s longer: the end of one
     * run fades under the start of the next, so nobody hears where it repeats.
     */
    static final int SEA_SECONDS = 48;

    static final int MUSIC_SECONDS = 72;

    /** Between two runs of the music only the sea is heard, for so many seconds at least and at most. */
    static final int MUSIC_RESTS = 120;

    static final int MUSIC_RESTS_MOST = 240;

    /** The music comes in a moment after the sea. */
    private static final int MUSIC_WAITS = 4;

    private static final float SEA_VOLUME = 0.3f;
    private static final float MUSIC_VOLUME = 0.2f;
    private static final float FAR_VOLUME = 0.28f;

    /** A sound at the float is played at most this far from the ear: 16 blocks away the game plays nothing at all. */
    private static final double NEAR = 4;

    /** When the sea and the music of a player start next, by System.nanoTime. */
    private static final Map<UUID, long[]> NEXT = new HashMap<>();

    private Sounds() {}

    /** The game plays its own throw for everybody, so a player without the pack needs nothing here. */
    static void cast(Player player) {
        if (ours(player)) {
            own(player, Cue.CAST, 0.5f, about(0.06));
        }
    }

    /** The float falls into the water. */
    static void land(Player player, Location water) {
        if (ours(player)) {
            at(player, water, Cue.LAND, 0.55f, about(0.08));
        }
    }

    /** A fish comes to the float. */
    static void trail(Player player, Location water) {
        if (ours(player)) {
            at(player, water, Cue.TRAIL, 0.4f, about(0.08));
        } else {
            vanilla(player, Sound.ENTITY_FISH_SWIM, 0.5f, 1.4f);
        }
    }

    /** At the player and not at the float: nobody may miss it, however far the cast was. */
    static void bite(Player player) {
        if (ours(player)) {
            own(player, Cue.BITE, 0.9f, 1);
        } else {
            vanilla(player, Sound.ENTITY_FISHING_BOBBER_SPLASH, 0.7f, 1.1f);
            vanilla(player, Sound.BLOCK_NOTE_BLOCK_BELL, 0.8f, 1.5f);
        }
    }

    static void hook(Player player, boolean quick) {
        if (!ours(player)) {
            vanilla(player, Sound.ITEM_TRIDENT_HIT, 0.5f, 1.6f);
            return;
        }
        own(player, Cue.HOOK, 0.7f, 1);
        if (quick) {
            own(player, Cue.QUICK, 0.5f, 1);
        }
    }

    /** One click of the reel while the fish is in the field; it climbs with the progress of the fight, 0 to 1. */
    static void click(Player player, double progress) {
        float pitch = (float) (0.9 + progress);
        if (ours(player)) {
            own(player, Cue.CLICK, 0.5f, pitch * about(0.015));
        } else {
            vanilla(player, Sound.BLOCK_TRIPWIRE_CLICK_ON, 0.25f, pitch);
        }
    }

    /** The line hangs loose while the fish is outside the field. */
    static void slack(Player player) {
        if (ours(player)) {
            own(player, Cue.SLACK, 0.38f, about(0.06));
        } else {
            vanilla(player, Sound.BLOCK_WOODEN_BUTTON_CLICK_OFF, 0.35f, 0.6f);
        }
    }

    /** The fish has just left the field. */
    static void away(Player player) {
        if (ours(player)) {
            own(player, Cue.AWAY, 0.45f, 1);
        } else {
            vanilla(player, Sound.BLOCK_NOTE_BLOCK_BASS, 0.4f, 0.7f);
        }
    }

    /** The fish is in the field again. */
    static void back(Player player) {
        if (ours(player)) {
            own(player, Cue.BACK, 0.45f, 1);
        } else {
            vanilla(player, Sound.BLOCK_NOTE_BLOCK_PLING, 0.4f, 1.6f);
        }
    }

    /** The fish is about to dash. */
    static void warn(Player player) {
        if (ours(player)) {
            own(player, Cue.WARN, 0.55f, about(0.04));
        } else {
            vanilla(player, Sound.ENTITY_FISH_SWIM, 0.6f, 1.7f);
        }
    }

    /** The fish pulls the float through the water during the fight: the bubbles of the trail, quiet and higher. */
    static void struggle(Player player, Location water) {
        if (ours(player)) {
            at(player, water, Cue.TRAIL, 0.22f, 1.2f * about(0.08));
        } else {
            vanilla(player, Sound.ENTITY_FISH_SWIM, 0.8f, 1);
        }
    }

    /** Something big comes nearer, 0 to 1: a slow heart under the water. */
    static void deep(Player player, double near) {
        vanilla(player, Sound.ENTITY_WARDEN_HEARTBEAT, (float) (0.6 + 0.4 * near), (float) (0.7 + 0.5 * near));
        if (near == 0) {
            vanilla(player, Sound.AMBIENT_UNDERWATER_LOOP_ADDITIONS_ULTRA_RARE, 0.9f, 0.8f);
        }
    }

    /** A big fish has the hook in its mouth. */
    static void bigBite(Player player) {
        bite(player);
        vanilla(player, Sound.ENTITY_GENERIC_SPLASH, 0.9f, 0.5f);
        vanilla(player, Sound.BLOCK_BELL_RESONATE, 0.7f, 0.8f);
    }

    /** From here on everybody near hears it: the bigger the fish, the deeper and the farther. */
    static void hooked(World world, Location at, double length) {
        big(world, at, Sound.ENTITY_GENERIC_SPLASH, length, 0.7f);
        big(world, at, Sound.ENTITY_ELDER_GUARDIAN_AMBIENT, length, 0.9f);
    }

    static void thrash(World world, Location at, double length) {
        big(world, at, Sound.ENTITY_DOLPHIN_SPLASH, length, 0.8f);
    }

    static void blow(World world, Location at, double length) {
        big(world, at, Sound.ENTITY_BREEZE_INHALE, length, 0.7f);
        big(world, at, Sound.AMBIENT_UNDERWATER_LOOP_ADDITIONS_RARE, length, 1.1f);
    }

    static void leap(World world, Location at, double length) {
        big(world, at, Sound.ENTITY_DOLPHIN_JUMP, length, 0.8f);
        big(world, at, Sound.ENTITY_PLAYER_SPLASH_HIGH_SPEED, length, 0.9f);
    }

    static void crash(World world, Location at, double length) {
        big(world, at, Sound.ENTITY_PLAYER_SPLASH_HIGH_SPEED, length, 0.6f);
        big(world, at, Sound.ENTITY_GENERIC_SPLASH, length, 0.5f);
        big(world, at, Sound.ENTITY_GENERIC_EXPLODE, length * 0.3, 0.5f);
    }

    /** Something that long is angry, see {@link Drowning}. */
    static void roars(World world, Location at, double length) {
        big(world, at, Sound.ENTITY_RAVAGER_ROAR, length * 0.4, 0.8f);
        big(world, at, Sound.ENTITY_ELDER_GUARDIAN_AMBIENT, length, 0.7f);
    }

    /** The bell of a ship, twice: there is something ahead. */
    static void beware(Player player) {
        vanilla(player, Sound.BLOCK_BELL_USE, 0.9f, 0.7f);
        vanilla(player, Sound.BLOCK_NOTE_BLOCK_DIDGERIDOO, 0.6f, 0.6f);
    }

    private static void big(World world, Location at, Sound sound, double length, float pitch) {
        float lower = (float) Math.clamp(1.15 - length * 0.03, 0.6, 1.1);
        world.playSound(at, sound, SoundCategory.PLAYERS, (float) (0.8 + length * 0.12), pitch * lower * about(0.05));
    }

    /** A big fish says something: what sounds like a grumpy neighbour, the bigger the deeper. */
    static void speaks(World world, Location at, double length) {
        big(world, at, Sound.ENTITY_VILLAGER_YES, length, 0.75f);
        big(world, at, Sound.ENTITY_DOLPHIN_PLAY, length, 0.75f);
    }

    /** A round with a big fish is won. */
    static void round(Player player) {
        if (ours(player)) {
            own(player, Cue.PERFECT, 0.7f, 1);
        } else {
            vanilla(player, Sound.ENTITY_PLAYER_LEVELUP, 0.7f, 1.3f);
        }
    }

    /** The camera, and the tune for a catch one tells everybody about. */
    static void photo(Player player, boolean first) {
        vanilla(player, Sound.BLOCK_WOODEN_TRAPDOOR_CLOSE, 0.8f, 2);
        vanilla(player, Sound.ITEM_SPYGLASS_USE, 1, 1.6f);
        if (ours(player)) {
            player.playSound(
                    player, catchKey(first ? Rarity.MITYCZNA : Rarity.LEGENDARNA), SoundCategory.PLAYERS, 0.9f, 1);
        } else {
            vanilla(player, Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1);
        }
    }

    /** Lewiatan is near or on its way: a horn over the sea. */
    static void horn(Player player) {
        vanilla(player, Sound.ITEM_GOAT_HORN_SOUND_3, 0.7f, 0.8f);
    }

    /** Groundbait leaves the hand, the sling or the tube, or its boat is put into the water. */
    static void toss(Player player, Thrower thrower) {
        switch (thrower) {
            case REKA -> around(player.getLocation(), Sound.ENTITY_SNOWBALL_THROW, 0.7f, 0.8f);
            case PROCA -> {
                around(player.getLocation(), Sound.ITEM_CROSSBOW_SHOOT, 0.6f, 1.5f);
                around(player.getLocation(), Sound.ENTITY_SNOWBALL_THROW, 0.5f, 0.6f);
            }
            case RAKIETA -> around(player.getLocation(), Sound.ENTITY_FIREWORK_ROCKET_LAUNCH, 1, 1.1f);
            case LODKA -> {
                around(player.getLocation(), Sound.ENTITY_GENERIC_SPLASH, 0.5f, 1.5f);
                around(player.getLocation(), Sound.BLOCK_PISTON_EXTEND, 0.35f, 1.8f);
            }
        }
    }

    /** Groundbait falls into the water. */
    static void spread(Location at, Thrower thrower) {
        around(at, Sound.ENTITY_GENERIC_SPLASH, 0.7f, 1.3f);
        around(at, Sound.BLOCK_SAND_PLACE, 0.8f, 1.3f);
        if (thrower == Thrower.RAKIETA) {
            around(at, Sound.ENTITY_FIREWORK_ROCKET_BLAST, 1.4f, 1.2f);
            around(at, Sound.ENTITY_FIREWORK_ROCKET_TWINKLE, 1.2f, 1.2f);
        }
    }

    /** One run of what a boat sounds like for somebody aboard, see {@link Engine}: the sound goes with them. */
    static void aboard(Player player, Cue cue, double volume, double pitch) {
        if (ours(player)) {
            own(player, cue, (float) volume, (float) pitch);
        }
    }

    /** The same for somebody who sees the boat sail by. */
    static void passes(Player player, Location boat, Cue cue, double volume, double pitch) {
        if (ours(player)) {
            at(player, boat, cue, (float) volume, (float) pitch);
        }
    }

    /** One pull at the oars of a rowing boat, or one beat of the drum on the long one. */
    static void stroke(Location at, boolean drum) {
        around(at, Sound.ENTITY_BOAT_PADDLE_WATER, 0.6f, 1);
        if (drum) {
            around(at, Sound.BLOCK_NOTE_BLOCK_BASEDRUM, 0.5f, 0.6f);
        }
    }

    /** The motor of the small boat, tick by tick. */
    static void motor(Location at, int age) {
        if (age % 3 == 0) {
            around(at, Sound.BLOCK_NOTE_BLOCK_HAT, 0.22f, 0.55f);
        }
    }

    /** It throws a handful to its sides. */
    static void sprinkle(Location at) {
        around(at, Sound.BLOCK_SAND_PLACE, 0.5f, 1.6f);
    }

    /** For everybody near. */
    private static void around(Location at, Sound sound, float volume, float pitch) {
        at.getWorld().playSound(at, sound, SoundCategory.PLAYERS, volume, pitch * about(0.05));
    }

    /** The power of a rod did something: a small bright sound that lies well over the music. */
    static void power(Player player) {
        vanilla(player, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1, 1.2f);
        vanilla(player, Sound.BLOCK_ENCHANTMENT_TABLE_USE, 0.5f, 1.6f);
    }

    /** Steps of the scale of the music, D major, for the steps of a fight; as notes of the note block. */
    private static final int[] STEPS = {8, 10, 12, 15, 17, 20, 24};

    private static float note(int note) {
        return (float) Math.pow(2, (note - 12) / 12.0);
    }

    /** The fight with a better fish begins: the camera flies behind the angler. */
    static void flies(Player player) {
        vanilla(player, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 0.35f, 0.6f);
        vanilla(player, Sound.ENTITY_DOLPHIN_SPLASH, 0.8f, 0.8f);
    }

    /**
     * And the angler runs into the picture.
     *
     * @param ground on what
     * @param stops with both heels in it
     */
    static void steps(Player player, BlockData ground, boolean stops) {
        SoundGroup sounds = ground.getSoundGroup();
        vanilla(player, sounds.getStepSound(), stops ? 0.8f : 0.4f, stops ? 0.6f : about(0.08));
        if (stops) {
            vanilla(player, sounds.getHitSound(), 0.7f, 0.7f);
        }
    }

    /** The fish jerks at the line, and keys wait for the angler. */
    static void jerks(Player player, Order order, boolean chest) {
        vanilla(player, Sound.BLOCK_NOTE_BLOCK_BIT, 0.5f, note(20));
        vanilla(player, Sound.ENTITY_FISHING_BOBBER_THROW, 0.8f, 0.7f);
        if (order.way() == Order.UP) {
            vanilla(player, Sound.ENTITY_GENERIC_SPLASH, 0.5f, 0.7f);
        }
        if (chest) {
            vanilla(player, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1, 1.5f);
        }
    }

    /** The right key, and one more has to follow: every one is higher than the one before. */
    static void key(Player player, int count) {
        vanilla(player, Sound.BLOCK_NOTE_BLOCK_BIT, 0.5f, note(STEPS[Math.min(count + 1, STEPS.length - 1)]));
        vanilla(player, Sound.ENTITY_FISHING_BOBBER_RETRIEVE, 0.6f, 1.2f);
    }

    /** A wrong one. */
    static void wrong(Player player) {
        vanilla(player, Sound.BLOCK_NOTE_BLOCK_BASS, 0.7f, note(5));
    }

    /** The fish is worth more now. */
    static void climbs(Player player, int step) {
        vanilla(player, Sound.BLOCK_NOTE_BLOCK_CHIME, 0.5f, note(STEPS[step]));
    }

    /** It is tired out, and one last pull is missing. */
    static void tired(Player player) {
        vanilla(player, Sound.BLOCK_NOTE_BLOCK_BELL, 0.8f, note(12));
        vanilla(player, Sound.ITEM_CROSSBOW_LOADING_START, 0.7f, 0.7f);
    }

    /** One of the golden arrows of a lesson goes out under the feet; {@code near} is how much of the way is done. */
    static void arrow(Player player, double near) {
        vanilla(
                player,
                Sound.BLOCK_NOTE_BLOCK_CHIME,
                0.35f,
                note(STEPS[(int) Math.min(STEPS.length - 1, near * STEPS.length)]));
    }

    /** Done perfectly: the higher the fish is worth by now, the higher the note. */
    static void perfect(Player player, int step) {
        vanilla(player, Sound.BLOCK_NOTE_BLOCK_CHIME, 0.9f, note(STEPS[step]));
        vanilla(player, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.9f, 1.3f);
        vanilla(player, Sound.ENTITY_FISHING_BOBBER_RETRIEVE, 0.8f, 0.8f);
    }

    static void good(Player player) {
        vanilla(player, Sound.BLOCK_NOTE_BLOCK_HAT, 0.5f, 1.2f);
        vanilla(player, Sound.ENTITY_FISHING_BOBBER_RETRIEVE, 0.7f, 1.1f);
    }

    /** One second of waiting for the way home or to the port is over; {@code done} is how much of all, from 0 to 1. */
    static void returns(Player player, boolean bell, double done) {
        if (bell) {
            vanilla(player, Sound.BLOCK_BELL_USE, 0.5f, (float) (0.9 + 0.3 * done));
        }
        vanilla(player, Sound.BLOCK_NOTE_BLOCK_CHIME, 0.6f, note((int) Math.round(12 * done)));
    }

    /** The bell has brought somebody to the port. */
    static void rang(Player player) {
        vanilla(player, Sound.BLOCK_BELL_USE, 0.9f, 1);
        vanilla(player, Sound.BLOCK_BELL_RESONATE, 0.6f, 1);
    }

    static void missed(Player player) {
        vanilla(player, Sound.ITEM_CROSSBOW_SHOOT, 0.6f, 0.6f);
        vanilla(player, Sound.BLOCK_NOTE_BLOCK_BASS, 0.8f, note(3));
    }

    /** A fish rushes up from the deep and turns right below the top of the water. */
    static void rushes(Location at) {
        around(at, Sound.ENTITY_DOLPHIN_SPLASH, 0.7f, 0.8f);
    }

    /** One hard pull at the rod. */
    static void yank(Player player) {
        vanilla(player, Sound.ITEM_CROSSBOW_SHOOT, 0.7f, 0.8f);
        vanilla(player, Sound.ENTITY_FISHING_BOBBER_RETRIEVE, 0.9f, 0.7f);
        vanilla(player, Sound.ENTITY_DOLPHIN_SPLASH, 0.6f, 1.3f);
    }

    /** A float hooks on to somebody in another boat, see {@link Theft}. */
    static void snags(Player player) {
        vanilla(player, Sound.ITEM_TRIDENT_HIT, 0.5f, 1.4f);
        vanilla(player, Sound.BLOCK_NOTE_BLOCK_CHIME, 0.7f, 1.2f);
    }

    /** The bell of a ship for whoever hangs on the line of another. */
    static void alarm(Player player) {
        vanilla(player, Sound.BLOCK_BELL_USE, 0.6f, 1.5f);
        vanilla(player, Sound.ITEM_TRIDENT_HIT, 0.5f, 1.1f);
    }

    /** A fish falls out of a bag. */
    static void spills(Location at) {
        around(at, Sound.ITEM_BUNDLE_DROP_CONTENTS, 1, 1);
        around(at, Sound.ENTITY_GUARDIAN_FLOP, 0.8f, 1.2f);
    }

    /** A black flag goes up the mast. */
    static void flag(Player player) {
        vanilla(player, Sound.ENTITY_ENDER_DRAGON_FLAP, 0.35f, 1.5f);
        vanilla(player, Sound.BLOCK_WOOL_PLACE, 0.9f, 0.8f);
    }

    static void frost(Player player) {
        vanilla(player, Sound.BLOCK_GLASS_BREAK, 0.45f, 1.7f);
        vanilla(player, Sound.BLOCK_POWDER_SNOW_BREAK, 0.9f, 1.2f);
    }

    /** The line of obsidian holds. */
    static void holds(Player player) {
        vanilla(player, Sound.ITEM_SHIELD_BLOCK, 0.8f, 0.8f);
        vanilla(player, Sound.BLOCK_RESPAWN_ANCHOR_CHARGE, 0.6f, 1.4f);
    }

    static void siren(Player player) {
        vanilla(player, Sound.BLOCK_NOTE_BLOCK_HARP, 0.8f, 1.2f);
        vanilla(player, Sound.BLOCK_NOTE_BLOCK_FLUTE, 0.6f, 1.8f);
    }

    /** Something knocks in the chest. */
    static void knock(Player player) {
        vanilla(player, Sound.BLOCK_CHEST_LOCKED, 0.7f, 1.2f);
    }

    static void treasure(Player player) {
        vanilla(player, Sound.BLOCK_CHEST_OPEN, 0.9f, 1.1f);
        vanilla(player, Sound.ENTITY_PLAYER_LEVELUP, 0.7f, 1.4f);
        vanilla(player, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1, 0.9f);
    }

    /** The map is folded or opened. */
    static void page(Player player) {
        vanilla(player, Sound.ITEM_BOOK_PAGE_TURN, 0.7f, 1.1f);
    }

    /** Another rod is in the hand. */
    static void rod(Player player) {
        vanilla(player, Sound.ITEM_ARMOR_EQUIP_CHAIN, 0.7f, 1.4f);
    }

    /** The price of a caught fish is counted: one line after another, and then the sum. */
    static void counts(Player player, int line, boolean sum) {
        if (sum) {
            vanilla(player, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.35f, 0.9f);
        } else {
            vanilla(player, Sound.BLOCK_NOTE_BLOCK_HAT, 0.35f, 0.9f + 0.15f * line);
        }
    }

    /** The line broke or came back empty. */
    static void lost(Player player) {
        if (ours(player)) {
            own(player, Cue.LOST, 0.7f, 1);
        } else {
            vanilla(player, Sound.ENTITY_ITEM_BREAK, 0.5f, 1.3f);
        }
    }

    /**
     * The fish jumps out of the water and its tune plays: longer, richer and louder the rarer it is. What is special
     * about this catch is heard when it is seen: {@link #glitters} and {@link #told}. All of it is in one key.
     */
    static void caught(Player player, Location water, Rarity rarity) {
        if (!ours(player)) {
            vanilla(player, Sound.ENTITY_PLAYER_SPLASH, 0.6f, 1.2f);
            vanilla(
                    player,
                    rarity.ordinal() >= Rarity.LEGENDARNA.ordinal()
                            ? Sound.UI_TOAST_CHALLENGE_COMPLETE
                            : rarity == Rarity.ZWYKLA
                                    ? Sound.ENTITY_EXPERIENCE_ORB_PICKUP
                                    : Sound.ENTITY_PLAYER_LEVELUP,
                    0.7f,
                    1.2f);
            return;
        }
        at(player, water, Cue.LEAP, 0.6f, about(0.06));
        float loud = Math.min(1, 0.55f + 0.07f * rarity.ordinal());
        player.playSound(player, catchKey(rarity), SoundCategory.PLAYERS, loud, 1);
    }

    /** A fish with a mutation has come near enough to see its colours. */
    static void glitters(Player player) {
        if (ours(player)) {
            own(player, Cue.MUTATION, 0.6f, 1);
        }
    }

    /** The last lines of the card are there: a new fish, a fight without a mistake. */
    static void told(Player player, boolean first, boolean perfect) {
        if (!ours(player)) {
            if (perfect) {
                vanilla(player, Sound.BLOCK_NOTE_BLOCK_CHIME, 0.8f, 1.8f);
            }
            return;
        }
        if (first) {
            own(player, Cue.FIRST, 0.6f, 1);
        }
        if (perfect) {
            own(player, Cue.PERFECT, 0.6f, 1);
        }
    }

    /** Shells are counted after a sale: a little higher with every number, and a bell at the sum. */
    static void tallies(Player player, int step, int steps) {
        if (step >= steps) {
            vanilla(player, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.45f, 0.9f);
        } else {
            vanilla(player, Sound.BLOCK_NOTE_BLOCK_HAT, 0.3f, 0.8f + 0.8f * step / steps);
        }
    }

    /** The event with the tune of a caught fish of this rarity. */
    static String catchKey(Rarity rarity) {
        return "mchosting:lowisko.zlowiona." + rarity.name().toLowerCase(Locale.ROOT);
    }

    /**
     * Call every tick while the player is at the lake: starts the sea, a moment later the music, and each of them
     * again when its time is over, the music after a rest. By the clock and not by ticks, so a slow server leaves no hole.
     */
    static void ambience(Player player) {
        if (!ours(player)) {
            return;
        }
        long now = System.nanoTime();
        long[] next = NEXT.get(player.getUniqueId());
        if (next == null) {
            next = new long[] {now, now + TimeUnit.SECONDS.toNanos(MUSIC_WAITS)};
            NEXT.put(player.getUniqueId(), next);
            // Music that came along from the hub or that the game began itself must not play under ours.
            player.stopSound(SoundCategory.MUSIC);
        }
        if (now - next[0] >= 0) {
            next[0] = now + TimeUnit.SECONDS.toNanos(SEA_SECONDS);
            player.playSound(player, Cue.SEA.key, SoundCategory.AMBIENT, SEA_VOLUME, 1);
        }
        if (now - next[1] >= 0) {
            next[1] = now
                    + TimeUnit.SECONDS.toNanos(
                            MUSIC_SECONDS + ThreadLocalRandom.current().nextInt(MUSIC_RESTS, MUSIC_RESTS_MOST + 1));
            Location here = player.getLocation();
            player.playSound(player, music(here.getX(), here.getZ()).key, SoundCategory.MUSIC, MUSIC_VOLUME, 1);
        }
    }

    /**
     * The waltz belongs to the port; the bay and the settlement have noon, all other waters night. None is longer than
     * {@link #MUSIC_SECONDS}.
     */
    static Cue music(double x, double z) {
        return switch (Climate.of(x, z)) {
            case WIECZOR -> Cue.MUSIC;
            case POLUDNIE -> Cue.MUSIC_DAY;
            default -> Cue.MUSIC_NIGHT;
        };
    }

    /** What is heard from the waters far from the port, if they have a sound of their own. */
    static Optional<Cue> water(Climate climate) {
        return switch (climate) {
            case ZORZA -> Optional.of(Cue.ICE);
            case POZOGA -> Optional.of(Cue.LAVA);
            case SZTORM, OTCHLAN -> Optional.of(Cue.DEEP);
            default -> Optional.empty();
        };
    }

    /**
     * The water itself, from somewhere around: as loud as the sea and never louder. In the key of the music, so always as high
     * as it was made.
     *
     * @return false if this player or this water has none
     */
    static boolean far(Player player, Climate climate) {
        Optional<Cue> cue = ours(player) ? water(climate) : Optional.empty();
        cue.ifPresent(one -> {
            double angle = ThreadLocalRandom.current().nextDouble(Math.PI * 2);
            Location from = player.getEyeLocation().add(Math.cos(angle) * NEAR, 0, Math.sin(angle) * NEAR);
            player.playSound(from, one.key, SoundCategory.AMBIENT, FAR_VOLUME, 1);
        });
        return cue.isPresent();
    }

    /** The player leaves the lake: the sea and the music stop at once, and the next visit starts them anew. */
    static void silence(Player player) {
        if (NEXT.remove(player.getUniqueId()) != null) {
            player.stopSound(Cue.SEA.key, SoundCategory.AMBIENT);
            for (Cue one : new Cue[] {Cue.MUSIC, Cue.MUSIC_DAY, Cue.MUSIC_NIGHT}) {
                player.stopSound(one.key, SoundCategory.MUSIC);
            }
            for (Cue one : new Cue[] {Cue.ICE, Cue.LAVA, Cue.DEEP}) {
                player.stopSound(one.key, SoundCategory.AMBIENT);
            }
        }
    }

    /** The voice of an animal in the game, and how high it is; those that the game does not have borrow one of a relative. */
    private record Voice(Sound sound, float pitch) {}

    private static Voice voice(Animal animal) {
        return switch (animal) {
            case KOTEK -> new Voice(Sound.ENTITY_BABY_CAT_AMBIENT, 1);
            case PAPUGA -> new Voice(Sound.ENTITY_PARROT_AMBIENT, 1.1f);
            case FOKA -> new Voice(Sound.ENTITY_DOLPHIN_AMBIENT_WATER, 1.2f);
            case LISEK -> new Voice(Sound.ENTITY_FOX_AMBIENT, 1.2f);
            case KRUK -> new Voice(Sound.ENTITY_PARROT_AMBIENT, 0.55f);
            case WYDRA -> new Voice(Sound.ENTITY_DOLPHIN_PLAY, 1.4f);
            case KAPIBARA -> new Voice(Sound.ENTITY_SNIFFER_IDLE, 1.5f);
            case MIS -> new Voice(Sound.ENTITY_POLAR_BEAR_AMBIENT_BABY, 1);
            case SZOP -> new Voice(Sound.ENTITY_FOX_SNIFF, 0.9f);
            case PELIKAN -> new Voice(Sound.ENTITY_CHICKEN_AMBIENT, 0.6f);
            case PIESEK -> new Voice(Sound.ENTITY_BABY_WOLF_AMBIENT, 1);
        };
    }

    /** An animal calls; whoever is near hears from where. */
    static void calls(Location at, Animal animal, float volume) {
        Voice voice = voice(animal);
        around(at, voice.sound, volume, voice.pitch);
    }

    /** The same for a player who is far away: from its direction, but near the ear. */
    static void hears(Player player, Location at, Animal animal) {
        Voice voice = voice(animal);
        Location ear = player.getEyeLocation();
        Vector way = at.toVector().subtract(ear.toVector());
        double far = way.length();
        player.playSound(
                far <= NEAR ? at : ear.add(way.multiply(NEAR / far)),
                voice.sound,
                SoundCategory.PLAYERS,
                1,
                voice.pitch);
    }

    /** One bite of its fish. */
    static void eats(Location at, Animal animal) {
        around(at, Sound.ENTITY_GENERIC_EAT, 0.8f, animal.rare() ? 1 : 1.35f);
    }

    /** It leaps to its place on a boat, and it is there. */
    static void leaps(Location at) {
        around(at, Sound.ENTITY_GOAT_LONG_JUMP, 0.5f, 1.5f);
    }

    static void lands(Location at) {
        around(at, Sound.BLOCK_WOOD_STEP, 1, 1.2f);
        around(at, Sound.ENTITY_PLAYER_LEVELUP, 0.7f, 1.6f);
    }

    /** The cloud over an animal opens. */
    static void bubble(Player player) {
        vanilla(player, Sound.ENTITY_CHICKEN_EGG, 0.6f, 1.5f);
    }

    private static boolean ours(Player player) {
        return player.hasResourcePack();
    }

    private static void own(Player player, Cue cue, float volume, float pitch) {
        player.playSound(player, cue.key, SoundCategory.PLAYERS, volume, pitch);
    }

    /** From the direction of the float, but near: the ear still tells where it is and a far cast is not silent. */
    private static void at(Player player, Location water, Cue cue, float volume, float pitch) {
        Location ear = player.getEyeLocation();
        Vector way = water.toVector().subtract(ear.toVector());
        double far = way.length();
        Location from = far <= NEAR ? water : ear.add(way.multiply(NEAR / far));
        player.playSound(from, cue.key, SoundCategory.PLAYERS, volume, pitch);
    }

    private static void vanilla(Player player, Sound sound, float volume, float pitch) {
        player.playSound(player, sound, SoundCategory.PLAYERS, volume, pitch);
    }

    /** A pitch of 1, give or take the given part. */
    private static float about(double part) {
        return (float) (1 + (ThreadLocalRandom.current().nextDouble() * 2 - 1) * part);
    }
}
