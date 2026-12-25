package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.VixenFight.ALIGHTS;
import static pl.mchosting.server.legendy.VixenFight.COMES;
import static pl.mchosting.server.legendy.VixenFight.CROSSES;
import static pl.mchosting.server.legendy.VixenFight.DESCENDS;
import static pl.mchosting.server.legendy.VixenFight.FADES;
import static pl.mchosting.server.legendy.VixenFight.FOLLOWS;
import static pl.mchosting.server.legendy.VixenFight.GATHERS;
import static pl.mchosting.server.legendy.VixenFight.GUARDS;
import static pl.mchosting.server.legendy.VixenFight.HITS;
import static pl.mchosting.server.legendy.VixenFight.HOT;
import static pl.mchosting.server.legendy.VixenFight.JUMPS;
import static pl.mchosting.server.legendy.VixenFight.LEAPS;
import static pl.mchosting.server.legendy.VixenFight.NINE;
import static pl.mchosting.server.legendy.VixenFight.OPENS;
import static pl.mchosting.server.legendy.VixenFight.TIME;
import static pl.mchosting.server.legendy.VixenFight.WHIRL;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.boss.BarColor;
import org.bukkit.entity.Entity;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.DuelBody.Solid;
import pl.mchosting.server.legendy.DuelFight.Part;
import pl.mchosting.server.legendy.DuelFight.Ring;
import pl.mchosting.server.legendy.VixenFight.Act;
import pl.mchosting.server.legendy.VixenFight.Cage;
import pl.mchosting.server.legendy.VixenFight.Flame;
import pl.mchosting.server.legendy.VixenFight.Fox;
import pl.mchosting.server.legendy.VixenFight.Lane;
import pl.mchosting.server.legendy.VixenFight.Lantern;
import pl.mchosting.server.legendy.rig.Rig;

/**
 * The fight with the jade kitsune in the shrine of her {@link Lair#SHRINE} as the party lives through it: the night that
 * falls when she comes, the moon that tells which of nine foxes she is, the flames and the lanterns, and the little fox
 * that is left of her. The models and the table of her bones are made by {@code resourcepack/legendy_shrine.py}.
 */
final class VixenStage extends DuelStage<Act, VixenFight, VixenMotion, VixenProps> {
    static final String KEY = "vixen";

    private static final DuelBody.Look LOOK = new DuelBody.Look(
            KEY,
            "",
            List.of(),
            Map.of(
                    Part.HEAD, List.of("head", "jaw", "mask", "ear_r", "ear_l", "neck"),
                    Part.RIGHT, List.of("chest", "upper_r", "upper_l", "lower_r", "lower_l"),
                    Part.LEFT, List.of("hips", "thigh_r", "thigh_l", "shin_r", "shin_l")));

    /** So many days later there is no moon in the sky of the game: the one over the shrine is ours. */
    private static final long MOONLESS = 4 * 24000;
    /** The hours of her night: while the moon shines and while it does not, and the same when it is red. */
    private static final long NIGHT = 13200, DARK = 14100, RED = 14300, BLACK = 15200;
    /** How fast it becomes night when she comes, how fast the light changes later, and how fast a new day comes. */
    private static final long FALLS = 340, CHANGES = 90, DAWNS = 120;

    /** How far around her head she is hit, and how tall that is; the same for her chest and for her hips. */
    private static final double SNOUT = 1.5, FACE = 3, TRUNK = 1.8, TALL = 5;
    /** Half her width at her hips, at her chest and at her neck, and that of a tail at its root and further out. */
    private static final double RUMP = 1.05, CHEST = 1.65, NECK = .85, ROOT = .6, BRUSH = .8;
    /** How much less far a tail reaches down from its middle than a body does, and how low it is no more than a step. */
    private static final float SLIM = 1.1f, STEP = .6f;
    /**
     * A reflection sits: half her width, and how far to both sides and how far behind her the roots of her tails are.
     * The tails themselves are turned up, so there is a way between two of them.
     */
    private static final double SEATED = 1.75, SPREAD = 2, BACK = 1.25;
    /** How wide and how tall a reflection is for a weapon. */
    private static final double SHADE = 1.7, SITS = 5.4;

    /** The notes of the seven lanterns: a scale of five notes as old as the shrine. */
    private static final double[] NOTES = {.667, .749, .794, 1, 1.059, 1.335, 1.498};

    /** Whether nothing was to be seen of her a tick ago, and whether some of her tails have no flame now. */
    private boolean unseen, dark;
    /** Whether the moon shone a tick ago. */
    private boolean shone = true;
    /** How many flames were out a tick ago, how many reflections were left, and in how many rounds nobody found her. */
    private int out, left, failed;
    /** Where she was a tick ago while only the prints of her paws were to be seen. */
    private double trailX, trailZ;
    /** The charms that hang around somebody. */
    private Cage cage;

    /** @param first the word of the feat she shows as soon as she has come, or null (tests) */
    VixenStage(Expedition room, String first) {
        this(room, RigBoss.load(KEY), fight(room.battle, first));
    }

    private VixenStage(Expedition room, Rig rig, VixenFight fight) {
        super(room, fight, rig, new VixenMotion(rig, fight), LOOK, new VixenProps(room.center(), fight));
        parts(SNOUT, FACE, TRUNK, TALL);
        turns(day + MOONLESS, Long.MAX_VALUE / 2);
    }

    private static VixenFight fight(Battle battle, String first) {
        VixenFight fight = new VixenFight(
                ThreadLocalRandom.current(), (double) battle.threshold() / battle.maxEnemy(), battle.awakened);
        if (first != null) fight.next(first);
        return fight;
    }

    // ---------------------------------------------------------------- her body

    @Override
    boolean gone() {
        return fight.hidden();
    }

    @Override
    Vector3f spot(Part part) {
        // Nobody may hear or see where she is while there are nine of her.
        if (fight.hidden()) return new Vector3f((float) motion.x, 1.5f, (float) motion.z);
        return switch (part) {
            case HEAD -> body.point("head", 0, 1, 2);
            case RIGHT -> body.point("chest", 0, 0, 2);
            case LEFT -> body.point("hips", 0, 0, 0);
        };
    }

    @Override
    List<Solid> solids() {
        List<Solid> out = new ArrayList<>();
        for (Fox fox : fight.foxes) if (fox.whole()) seated(out, fox.x, fox.z);
        if (fight.hidden() || motion.size < .5) return out;
        Vector3f chest = body.point("chest", 0, 0, 5);
        out.add(new Solid(body.point("hips", 0, 0, -3), RUMP, chest, CHEST));
        out.add(new Solid(chest, CHEST, body.point("head", 0, 0, 4), NECK));
        if (motion.hurries()) return out;
        for (int i = 1; i <= VixenMotion.TAILS; i++) {
            Vector3f middle = body.point("mid" + i, 0, 0, 0), end = body.point("tip" + i, 0, 0, 0);
            hangs(out, body.point("tail" + i, 0, -3, 0), ROOT, middle, BRUSH);
            hangs(out, middle, BRUSH, end, BRUSH);
            hangs(out, end, BRUSH, body.point("tip" + i, 0, -17, 0), BRUSH);
        }
        return out;
    }

    /** One of nine who sit around the middle and look there. Whoever is where one of them leaps to makes way early. */
    private static void seated(List<Solid> out, double x, double z) {
        double far = Math.hypot(x, z), toX = x / far, toZ = z / far;
        out.add(Solid.round(x, z, SEATED));
        Vector3f back = new Vector3f((float) (x + toX * BACK), 1, (float) (z + toZ * BACK));
        Vector3f side = new Vector3f((float) (toZ * SPREAD), 0, (float) (-toX * SPREAD));
        out.add(new Solid(new Vector3f(back).sub(side), ROOT, back.add(side), ROOT));
    }

    /**
     * A piece of a tail. It is thinner than what a solid is meant for: whoever is a little lower goes under it, and
     * where it lies on the floor it is not in anybody's way.
     */
    private static void hangs(List<Solid> out, Vector3f from, double wide, Vector3f to, double thin) {
        if (from.y < to.y) {
            hangs(out, to, thin, from, wide);
            return;
        }
        if (from.y <= STEP) return;
        float k = to.y >= STEP ? 1 : (from.y - STEP) / (from.y - to.y);
        out.add(new Solid(
                new Vector3f(from).add(0, SLIM, 0),
                wide,
                new Vector3f(from).lerp(to, k).add(0, SLIM, 0),
                wide + (thin - wide) * k));
    }

    @Override
    boolean quick() {
        int t = fight.at();
        return motion.hurries()
                || switch (act) {
                    case ENTER -> t >= JUMPS - 1 && t < ALIGHTS + 12;
                    case STALK, GATES -> t >= fight.shows() - 1 && t < fight.shows() + CROSSES + 6;
                    case FAN, SWIRL, CHARMS -> near(t, fight.impact());
                    case RAGE -> t >= VixenFight.BURST - 1 && t < VixenFight.BURST + 8;
                    case STUN -> t < 10;
                    default -> false;
                };
    }

    @Override
    void moved() {
        if (fight.hidden() != unseen) {
            unseen = !unseen;
            if (unseen) body.vanish();
            else body.wears(null, List.of());
        }
        if (unseen) return;
        // Wherever she treads a print of light stays behind for a moment.
        for (double[] at : motion.trod()) {
            props.treads(at[0], at[1], motion.yaw, 1.1, 26);
            noise(at[0], 0, at[1], Sound.BLOCK_GRAVEL_STEP, .7, .7);
        }
    }

    private Vector3f tip(int tail) {
        Vector3f at = VixenMotion.TIP;
        return body.point("tip" + (tail + 1), at.x, at.y, at.z);
    }

    // ---------------------------------------------------------------- what weapons reach

    /** One of nine foxes who all look like her. */
    private final class Shade implements Limb {
        private final Fox fox;
        private final VixenProps.Mirror mirror;

        Shade(Fox fox) {
            this.fox = fox;
            mirror = props.mirror(fox);
        }

        @Override
        public Entity mark() {
            return mirror.stand;
        }

        @Override
        public Entity bearer() {
            return mirror.stand;
        }

        @Override
        public boolean flesh() {
            return false;
        }

        @Override
        public Location feet() {
            return props.at(fox.x(fight.now()), 0, fox.z(fight.now()));
        }

        @Override
        public double radius() {
            return SHADE;
        }

        @Override
        public double height() {
            return SITS;
        }

        @Override
        public double share() {
            return fox.whole() && fight.searching() ? 1 : 0;
        }

        @Override
        public boolean riddle() {
            return true;
        }
    }

    @Override
    List<Limb> things() {
        List<Limb> out = new ArrayList<>();
        if (!fight.searching()) return out;
        for (Fox fox : fight.foxes) if (fox.whole() && props.mirror(fox) != null) out.add(new Shade(fox));
        return out;
    }

    @Override
    void struck(Limb thing, double share) {
        if (thing instanceof Shade shade) fight.strikes(fight.foxes.indexOf(shade.fox));
    }

    @Override
    void glances(Location spot) {
        world.spawnParticle(Particle.ENCHANTED_HIT, spot, 10, .2, .2, .2, .1);
        world.playSound(spot, Sound.BLOCK_AMETHYST_BLOCK_HIT, 1.6f, .8f);
    }

    @Override
    void frozen() {
        world.spawnParticle(Particle.SNOWFLAKE, face().add(0, 1, 0), 40, 2, 1.6, 2, .02);
    }

    @Override
    Sound hurt() {
        return switch (act) {
            case SWIRL, GATES, FLAMES -> Sound.ENTITY_PLAYER_HURT_ON_FIRE;
            default -> Sound.ENTITY_PLAYER_HURT;
        };
    }

    @Override
    BarColor color() {
        return switch (act) {
            case MIRRORS -> BarColor.WHITE;
            case FLAMES -> BarColor.GREEN;
            case LANTERNS -> BarColor.PINK;
            case STUN -> BarColor.YELLOW;
            default -> null;
        };
    }

    // ---------------------------------------------------------------- what is seen and heard

    /** The voice of a fox as large as a house. */
    private void screams(double volume, double pitch) {
        head(Sound.ENTITY_FOX_SCREECH, volume, .62 * pitch);
        head(Sound.ENTITY_FOX_AGGRO, volume, .5 * pitch);
        head(Sound.ENTITY_RAVAGER_ROAR, volume * .4, 1.5 * pitch);
    }

    private void barks(double volume) {
        head(Sound.ENTITY_FOX_AGGRO, volume, .55);
        head(Sound.ENTITY_FOX_AMBIENT, volume, .6);
    }

    /** She laughs at whoever has let himself be fooled. */
    private void laughs(double x, double z) {
        noise(x, 2, z, Sound.ENTITY_FOX_AMBIENT, 3, .8);
        noise(x, 2, z, Sound.ENTITY_ALLAY_AMBIENT_WITH_ITEM, 3, .5);
    }

    /** She falls apart into leaves, or comes out of them. */
    private void rustles(double x, double z) {
        noise(x, 1, z, Sound.BLOCK_CHERRY_LEAVES_BREAK, 3, .6);
        noise(x, 1, z, Sound.BLOCK_AZALEA_LEAVES_BREAK, 3, .5);
        noise(x, 1, z, Sound.ENTITY_ILLUSIONER_MIRROR_MOVE, 2, .8);
        if (fight.awakened()) noise(x, 1, z, Sound.ITEM_FIRECHARGE_USE, 2, .7);
    }

    private void thump(double x, double z, double size, int stays) {
        props.lands(x, z, size, stays);
        noise(x, 0, z, Sound.ITEM_MACE_SMASH_GROUND, 2.6, .7);
        noise(x, 0, z, Sound.BLOCK_GRAVEL_BREAK, 3, .5);
    }

    private void chimes(double x, double y, double z, double volume, double pitch) {
        noise(x, y, z, Sound.BLOCK_NOTE_BLOCK_CHIME, volume, pitch);
        noise(x, y, z, Sound.BLOCK_NOTE_BLOCK_BELL, volume * .6, pitch);
    }

    @Override
    void ends(Act before) {
        cage = null;
        props.stars(false, null);
    }

    @Override
    void begins() {
        out = 0;
        left = NINE;
        failed = 0;
        if (dark && act != Act.STUN && act != Act.RAGE) {
            // Her tails are alight again.
            dark = false;
            body.wears(null, List.of());
        }
        switch (act) {
            case STALK -> head(Sound.ENTITY_FOX_SNIFF, 3, .5);
            case FAN, SWIRL -> barks(2);
            case CHARMS -> head(Sound.ENTITY_EVOKER_PREPARE_SUMMON, 1.4, 1.3);
            case GATES, MIRRORS, FLAMES, LANTERNS -> screams(4, .9);
            default -> {}
        }
    }

    @Override
    void cues() {
        acts();
        sky();
        // Nobody is alone in a garden like this one.
        if (clock % 5 == 0) world.spawnParticle(Particle.CHERRY_LEAVES, props.at(0, 9, 0), 3, 13, 2, 13, 0);
    }

    /** Night falls as she comes; whenever the moon hides, and when it is red, it is darker still. */
    private void sky() {
        boolean shines = fight.moonlit(), red = fight.awakened();
        if (act == Act.ENTER && fight.at() < 40) turns(MOONLESS + NIGHT, FALLS);
        else turns(MOONLESS + (red ? shines ? RED : BLACK : shines ? NIGHT : DARK), CHANGES);
        double risen = act == Act.ENTER ? Math.min(1, fight.at() / 34.0) : 1;
        props.moon(1 - (1 - risen) * (1 - risen), shines);
        if (shines == shone) return;
        shone = shines;
        noise(0, 20, -20, shines ? Sound.BLOCK_BEACON_ACTIVATE : Sound.BLOCK_BEACON_DEACTIVATE, 3, shines ? 1.4 : .6);
    }

    private void acts() {
        int t = fight.at();
        switch (act) {
            case ENTER -> enters(t);
            case WATCH -> {
                if (clock % 53 == 0) head(Sound.ENTITY_FOX_AMBIENT, 1.6, .55);
            }
            case STALK -> stalks(t);
            case FAN -> fans(t);
            case SWIRL -> swirls(t);
            case CHARMS -> charms();
            case GATES -> gates(t);
            case MIRRORS -> mirrors(t);
            case FLAMES -> flames(t);
            case LANTERNS -> dances(t);
            case RAGE -> rages(t);
            case STUN -> stunned(t);
        }
    }

    // ---------------------------------------------------------------- how she comes

    /** The song of the shrine, a note for every tail: ticks after the first one and its place in the scale. */
    private static final int[] SONG = {3, 4, 6, 5, 4, 3, 1, 2, 0};

    private void enters(int t) {
        if (t == 1) {
            noise(0, 4, -12, Sound.BLOCK_BELL_RESONATE, 3, .5);
            noise(0, 4, -12, Sound.BLOCK_BELL_USE, 3, .5);
        }
        int tail = (t - OPENS) / VixenMotion.UNFOLDS;
        if (t >= OPENS && (t - OPENS) % VixenMotion.UNFOLDS == 0 && tail < NINE) {
            noise(0, 8, -14, Sound.BLOCK_NOTE_BLOCK_FLUTE, 3, NOTES[SONG[tail]]);
            chimes(0, 8, -14, 1.6, NOTES[SONG[tail]]);
            noise(0, 8, -14, Sound.ITEM_FIRECHARGE_USE, .7, 1.5);
        }
        if (t == JUMPS) {
            noise(0, 10, -14, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 4, .5);
            noise(0, 10, -14, Sound.ENTITY_BREEZE_JUMP, 3, .6);
        }
        if (t == ALIGHTS) {
            thump(fight.x, fight.z, 6, 80);
            props.leaves(fight.x, 2, fight.z, 9);
        }
        if (t == ALIGHTS + 9) screams(5, 1);
    }

    // ---------------------------------------------------------------- her blows

    private void stalks(int t) {
        int since = t - fight.hid;
        Lane lane = fight.lane;
        if (since == FADES - 1) {
            props.leaves(fight.x, 2.6, fight.z, 7);
            rustles(fight.x, fight.z);
        }
        if (lane == null) {
            if (since > FADES && since % 2 == 0) {
                // The prints of her paws are all that tells where she is.
                double way = Math.atan2(fight.x - trailX, fight.z - trailZ), side = since % 4 == 0 ? .42 : -.42;
                props.treads(fight.x + side * Math.cos(way), fight.z - side * Math.sin(way), way, 1.7, 34);
                noise(fight.x, 0, fight.z, Sound.BLOCK_GRAVEL_STEP, 2, .8);
                noise(fight.x, 0, fight.z, Sound.BLOCK_AMETHYST_BLOCK_STEP, 2, 1.2);
            }
            trailX = fight.x;
            trailZ = fight.z;
            return;
        }
        int until = fight.shows() - t;
        if (until == 18) noise(lane.x(), 2, lane.z(), Sound.ENTITY_FOX_AGGRO, 4, .5);
        if (until == 0) {
            props.leaves(lane.x(), 2.4, lane.z(), 7);
            rustles(lane.x(), lane.z());
            noise(lane.x(), 1, lane.z(), Sound.ENTITY_PLAYER_ATTACK_SWEEP, 4, .5);
        }
        if (until == -LEAPS) {
            thump(fight.x, fight.z, 5, fight.tired() ? 70 : 30);
            head(Sound.ENTITY_FOX_BITE, 3, .5);
        }
        if (fight.tired()) tugs(t);
    }

    /** She pulls at whatever is stuck, and in the end it comes out. */
    private void tugs(int t) {
        int over = fight.length() - t;
        if (over == 9) {
            props.rubble(fight.x, .4, fight.z, Material.GRAVEL, 40, 1);
            head(Sound.BLOCK_GRAVEL_BREAK, 3, .6);
        } else if (over > 12 && t % 12 == 0) {
            head(Sound.BLOCK_GRAVEL_HIT, 3, .5);
            head(Sound.ENTITY_FOX_HURT, 1.2, .6);
        }
    }

    private void fans(int t) {
        int until = fight.impact() - t;
        if (t == COMES) thump(fight.x, fight.z, 3, 20);
        if (until == 24) {
            head(Sound.ITEM_ARMOR_EQUIP_ELYTRA, 4, .5);
            head(Sound.ENTITY_BLAZE_AMBIENT, 3, .6);
        }
        if (until > 4 && until < 26 && t % 3 == 0)
            for (int i = 0; i < NINE; i++) {
                Vector3f tip = tip(i);
                props.sparks(tip.x, tip.y, tip.z, 1, .1);
            }
        if (until == 6) head(Sound.ENTITY_PLAYER_ATTACK_SWEEP, 4, .5);
        // The next stroke is announced in the tick of the last one.
        if (t == first() || t == first() + VixenFight.NEXT && fight.awakened()) {
            props.lashes(t > first());
            head(Sound.ITEM_MACE_SMASH_GROUND_HEAVY, 3, .7);
            head(Sound.ENTITY_BLAZE_SHOOT, 3, .6);
            head(Sound.ITEM_FIRECHARGE_USE, 3, .5);
        }
        if (fight.tired()) tugs(t);
    }

    /** The tick in which her tails strike for the first time. */
    private static int first() {
        return COMES + VixenFight.RAISES;
    }

    private void swirls(int t) {
        int until = COMES + VixenFight.CURLS - t;
        if (t == COMES) thump(fight.x, fight.z, 3, 20);
        if (until == 24) {
            head(Sound.ENTITY_BREEZE_INHALE, 4, .6);
            head(Sound.ITEM_FIRECHARGE_USE, 2, .8);
        }
        if (until == 5 || fight.awakened() && until == 5 - VixenFight.WAVES) {
            head(Sound.ENTITY_PLAYER_ATTACK_SWEEP, 4, .5);
            head(Sound.ENTITY_BREEZE_WHIRL, 3, .7);
        }
        if (until == 0) {
            props.whirls(fight.x, fight.z, WHIRL);
            head(Sound.ENTITY_BREEZE_WIND_BURST, 4, .6);
            head(Sound.ENTITY_BLAZE_SHOOT, 3, .7);
        }
        if (until == 0 || fight.awakened() && until == -VixenFight.WAVES) head(Sound.PARTICLE_SOUL_ESCAPE, 4, .7);
        if (!fight.tired()) return;
        boolean dazed = fight.length() - t > 12;
        props.stars(dazed, dazed ? body.point("head", 0, 9, 0) : null, 2);
        if (t % 19 == 0) head(Sound.ENTITY_FOX_SLEEP, 2, .6);
    }

    private void charms() {
        if (fight.cage != null) cage = fight.now() < fight.cage.cast() + VixenProps.BURSTS + 1 ? fight.cage : null;
        if (cage == null) return;
        int t = fight.now() - cage.cast();
        if (t == 0) {
            head(Sound.ENTITY_EVOKER_CAST_SPELL, 3, 1.2);
            head(Sound.ITEM_BOOK_PAGE_TURN, 4, .6);
        }
        if (t > 0 && t < FOLLOWS && t % 2 == 0) noise(cage.x(), 1, cage.z(), Sound.ITEM_BOOK_PAGE_TURN, 2, 1.1);
        if (t == FOLLOWS + 2) {
            noise(cage.x(), 0, cage.z(), Sound.ITEM_TRIDENT_HIT_GROUND, 3, 1.2);
            noise(cage.x(), 0, cage.z(), Sound.BLOCK_CHAIN_PLACE, 3, .7);
        }
        if (t == HOT) {
            noise(cage.x(), 0, cage.z(), Sound.BLOCK_BEACON_POWER_SELECT, 3, 1.4);
            noise(cage.x(), 0, cage.z(), Sound.ITEM_FIRECHARGE_USE, 2, 1);
        }
        int until = VixenProps.BURSTS - t;
        if (until > 0 && until <= 40 && until % (until > 20 ? 10 : 5) == 0)
            noise(cage.x(), 1, cage.z(), Sound.BLOCK_NOTE_BLOCK_BASEDRUM, 3, 1.5 - .02 * until);
        if (until != 0) return;
        noise(cage.x(), 1, cage.z(), Sound.ENTITY_GENERIC_EXPLODE, 3, .8);
        noise(cage.x(), 1, cage.z(), Sound.ENTITY_ILLUSIONER_CAST_SPELL, 3, .6);
    }

    private void gates(int t) {
        if (t < VixenFight.LEAVES && t % 5 == 2) head(Sound.BLOCK_GRAVEL_STEP, 3, .6);
        if (t == VixenFight.LEAVES - 1) {
            props.leaves(fight.x, 2.6, fight.z, 7);
            head(Sound.ENTITY_ENDERMAN_TELEPORT, 3, .6);
        }
        int until = fight.impact() - HITS - t;
        if (until > 0 && until < 27 && until % 9 == 0) {
            // She and her reflections growl, one after another.
            Lane lane = fight.dashes.get(until / 9 % fight.dashes.size());
            noise(lane.x(), 2, lane.z(), Sound.ENTITY_FOX_AGGRO, 3, .5);
        }
        if (until == 0) {
            rustles(fight.x, fight.z);
            head(Sound.ENTITY_BLAZE_SHOOT, 4, .5);
            head(Sound.ENTITY_PLAYER_ATTACK_SWEEP, 4, .5);
        }
        if (until < 0 && until > -CROSSES && until % 4 == 0) head(Sound.BLOCK_GRAVEL_STEP, 4, .5);
        if (fight.tired() && t % 17 == 0) head(Sound.ENTITY_FOX_SNIFF, 3, .5);
    }

    // ---------------------------------------------------------------- nine of her

    private void mirrors(int t) {
        if (t == GATHERS - 1) {
            props.leaves(0, 3, 0, 10);
            rustles(0, 0);
            noise(0, 2, 0, Sound.ENTITY_ILLUSIONER_PREPARE_MIRROR, 4, .7);
        }
        if (t < GATHERS || fight.foxes.isEmpty()) return;
        int since = fight.since(), decided = fight.decided();
        if (since == 0) {
            failed = fight.failed;
            left = NINE;
            noise(0, 3, 0, Sound.BLOCK_BELL_USE, 3, .6);
            noise(0, 3, 0, Sound.ENTITY_ILLUSIONER_MIRROR_MOVE, 4, .6);
            noise(0, 2, 0, Sound.BLOCK_CHERRY_LEAVES_BREAK, 4, .5);
        }
        for (Fox fox : fight.foxes) {
            if (fox.leapt == fight.now()) {
                noise(fox.fromX, 1, fox.fromZ, Sound.ENTITY_BREEZE_JUMP, 2, .8);
                noise(fox.fromX, 1, fox.fromZ, Sound.BLOCK_AZALEA_LEAVES_BREAK, 2, .7);
            } else if (fox.leapt + VixenFight.SWAPS == fight.now())
                noise(fox.x, 0, fox.z, Sound.BLOCK_GRAVEL_FALL, 2.6, .6);
            if (fox.gone != fight.now()) continue;
            noise(fox.x, 1, fox.z, Sound.ENTITY_GENERIC_EXPLODE, 2, 1);
            noise(fox.x, 1, fox.z, Sound.ENTITY_BLAZE_SHOOT, 3, .7);
            laughs(fox.x, fox.z);
        }
        if (decided < 0) {
            int until = fight.impact() - t;
            if (until == VixenFight.POUNCES) screams(4, .8);
            if (until == 9) noise(0, 3, 0, Sound.ENTITY_BREEZE_JUMP, 4, .5);
            return;
        }
        if (decided > 0) return;
        if (fight.seen) {
            Fox her = fight.foxes.get(fight.real);
            chimes(her.x, 2, her.z, 4, 1.335);
            noise(her.x, 2, her.z, Sound.BLOCK_BELL_USE, 4, 1.4);
            noise(her.x, 2, her.z, Sound.ENTITY_FOX_HURT, 4, .6);
            noise(her.x, 2, her.z, Sound.ENTITY_PLAYER_LEVELUP, 1, 1.4);
            return;
        }
        thump(0, 0, 14, 40);
        noise(0, 1, 0, Sound.ENTITY_GENERIC_EXPLODE, 4, .7);
        laughs(0, 0);
    }

    // ---------------------------------------------------------------- the flames that guard her

    private void flames(int t) {
        if (t == GUARDS - 8) thump(0, 0, 5, 50);
        if (t >= GUARDS && t < GUARDS + 1) for (int i = 0; i < 3; i++) head(Sound.ITEM_FIRECHARGE_USE, 3, .5 + .2 * i);
        if (t < GUARDS) return;
        int now = fight.out();
        for (int i = 0; i < fight.flames.size(); i++) {
            Flame flame = fight.flames.get(i);
            if (flame.out == fight.now()) {
                body.changes("tip" + (i + 1), "dark");
                dark = true;
                Vector3f tip = tip(i);
                props.puff(props.at(tip.x, tip.y, tip.z), "jadeit_dym", 0xdfffee, 2.4, 2.4, 4, 12, false);
                double x = flame.x(fight.now()), z = flame.z(fight.now());
                noise(x, 1, z, Sound.BLOCK_FIRE_EXTINGUISH, 2, 1.1);
                chimes(x, 1, z, 3, Math.pow(2, (now - 5) / 12.0));
                head(Sound.ENTITY_FOX_HURT, 2, .6);
            } else if (flame.burns() && (clock + 2 * i) % 18 == 0) {
                // Every flame out there belongs to one of her tails.
                Vector3f from = new Vector3f((float) flame.x(fight.now()), 1.6f, (float) flame.z(fight.now()));
                props.streams(from, tip(i), props.glow(), 2, 13);
            }
        }
        for (Ring ring : fight.rings) {
            if (fight.now() == ring.born - 13) {
                head(Sound.ENTITY_BREEZE_INHALE, 4, .5);
                head(Sound.ENTITY_BLAZE_AMBIENT, 4, .5);
            }
            if (fight.now() == ring.born) {
                head(Sound.ENTITY_BLAZE_SHOOT, 4, .5);
                head(Sound.ITEM_FIRECHARGE_USE, 4, .5);
            }
        }
        if (now == NINE && out < NINE) screams(4, 1.2);
        out = now;
        dooms(t);
    }

    /** Nobody has put them all out. */
    private void dooms(int t) {
        if (t == TIME) {
            screams(5, .8);
            head(Sound.ENTITY_WARDEN_SONIC_CHARGE, 4, .8);
        }
        if (t < TIME || t != fight.impact()) return;
        for (int i = 0; i < 40; i++) {
            double angle = i * 2.4, far = 3 + .38 * i;
            props.fire(far * Math.sin(angle), far * Math.cos(angle), 1.9, i / 6);
        }
        props.splash("shock", 0, 0, 40, 7, 13, props.glow());
        world.spawnParticle(Particle.FLASH, props.at(0, 6, 0), 1, 0, 0, 0, 0, Color.fromRGB(props.glow()));
        noise(0, 3, 0, Sound.ENTITY_GENERIC_EXPLODE, 5, .5);
        noise(0, 3, 0, Sound.ENTITY_BLAZE_SHOOT, 5, .5);
    }

    // ---------------------------------------------------------------- the dance of the lanterns

    private void dances(int t) {
        if (t == 2) noise(0, 8, 0, Sound.BLOCK_CHAIN_PLACE, 4, .6);
        if (t == DESCENDS - 4) noise(0, 5, 0, Sound.BLOCK_LANTERN_PLACE, 4, .6);
        for (int i = 0; i < fight.lanterns.size(); i++) {
            Lantern lantern = fight.lanterns.get(i);
            if (lantern.lit == fight.now()) {
                chimes(lantern.x, 3, lantern.z, 4, NOTES[i]);
                noise(lantern.x, 3, lantern.z, Sound.BLOCK_NOTE_BLOCK_FLUTE, 3, NOTES[i]);
                // Whoever has it right hears that too.
                if (fight.asks() || fight.danced == fight.dance.length)
                    noise(lantern.x, 1, lantern.z, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1, 1.2);
                else noise(lantern.x, 0, lantern.z, Sound.BLOCK_GRAVEL_FALL, 2, .7);
            }
            if (lantern.burst == fight.now()) {
                noise(lantern.x, 2, lantern.z, Sound.BLOCK_GLASS_BREAK, 3, .7);
                noise(lantern.x, 2, lantern.z, Sound.ENTITY_GENERIC_EXPLODE, 2, 1.1);
            }
        }
        if (t == fight.hop) {
            head(Sound.ENTITY_BREEZE_JUMP, 3, .6);
            head(Sound.ENTITY_PLAYER_ATTACK_SWEEP, 3, .5);
        }
        if (t == fight.hop + VixenFight.HOPS) {
            if (fight.perched) head(Sound.BLOCK_CHERRY_WOOD_HIT, 4, .5);
            else thump(0, 0, 4, 30);
        }
        if (fight.dance == null) return;
        if (fight.asks() && fight.asked() == t) {
            barks(3);
            noise(0, 2, 0, Sound.BLOCK_BELL_USE, 3, .8);
        }
        if (fight.failed > failed) {
            thump(0, 0, 14, 40);
            laughs(0, 0);
        } else if (fight.danced == fight.dance.length && fight.danced > out)
            for (int i = 0; i < 4; i++) chimes(0, 3, 0, 2.4, NOTES[2 * i]);
        failed = fight.failed;
        out = fight.danced;
    }

    // ---------------------------------------------------------------- her rage, and when she is dazed

    private void rages(int t) {
        int burst = VixenFight.BURST;
        if (t < burst && t % 5 == 0) {
            head(Sound.ENTITY_WARDEN_HEARTBEAT, 4, .7 + .02 * t);
            Vector3f mask = body.point("mask", 0, 1, 1);
            props.rubble(mask.x, mask.y, mask.z, Material.EMERALD_BLOCK, 4, .4);
            if (t % 10 == 0) head(Sound.BLOCK_AMETHYST_BLOCK_BREAK, 4, .6 + .02 * t);
        }
        if (t != burst) return;
        props.breaks(body.point("mask", -1, 1, 1), motion.yaw);
        dark = false;
        body.rage();
        props.rages();
        room.secondPhase();
        props.leaves(motion.x, 3, motion.z, 13);
        props.splash("shock", motion.x, motion.z, 34, 8, 14, VixenProps.FIRE);
        for (int i = 0; i < 18; i++) {
            double angle = i * Math.PI / 9;
            props.fire(motion.x + 5.2 * Math.sin(angle), motion.z + 5.2 * Math.cos(angle), 2, i % 3);
        }
        world.spawnParticle(
                Particle.FLASH, props.at(motion.x, 4, motion.z), 1, 0, 0, 0, 0, Color.fromRGB(VixenProps.FIRE));
        head(Sound.BLOCK_GLASS_BREAK, 5, .5);
        head(Sound.ENTITY_GENERIC_EXPLODE, 3, .7);
        head(Sound.ITEM_FIRECHARGE_USE, 5, .5);
        screams(5, .8);
    }

    private void stunned(int t) {
        if (t == 1) {
            head(Sound.ENTITY_FOX_HURT, 4, .5);
            thump(motion.x, motion.z, 4, 40);
        }
        boolean dazed = t > 8 && t < fight.length() - 14;
        props.stars(dazed, dazed ? body.point("head", 0, 9, 0) : null, 2);
        if (dazed && t % 22 == 0) head(Sound.ENTITY_FOX_SLEEP, 3, .5);
    }

    // ---------------------------------------------------------------- her end

    @Override
    void dies() {
        props.beaten();
        if (unseen) body.wears(null, List.of());
        unseen = false;
        screams(5, .8);
        head(Sound.ENTITY_FOX_DEATH, 4, .5);
    }

    @Override
    void dying() {
        for (int i = 0; i < VixenMotion.TAILS; i++) {
            if (dead != VixenMotion.leaves(i)) continue;
            Vector3f tip = tip(i);
            props.soars(tip);
            body.changes("tip" + (i + 1), "dark");
            noise(tip.x, tip.y, tip.z, Sound.PARTICLE_SOUL_ESCAPE, 4, .8);
            chimes(
                    tip.x,
                    tip.y,
                    tip.z,
                    2.4,
                    NOTES[SONG[Math.min(8, (dead - VixenMotion.FLAMES_LEAVE) / VixenMotion.EACH)]]);
        }
        if (dead == VixenMotion.LIES) head(Sound.BLOCK_GRAVEL_FALL, 3, .5);
        if (dead > VixenMotion.LIES && dead % 7 == 0 && dead < VixenMotion.LIES + 7 * 14)
            props.rises((dead - VixenMotion.LIES) / 7);
        int since = dead - VixenMotion.GONE;
        if (since == 0) {
            body.vanish();
            props.leaves(motion.x, 1.4, motion.z, 6);
            rustles(motion.x, motion.z);
            chimes(motion.x, 1, motion.z, 3, 1.498);
        }
        if (since >= 0)
            props.kit(since, motion.x, motion.z, Math.atan2(motion.lookX - motion.x, motion.lookZ - motion.z));
        if (since == 6 || since == 40) noise(motion.x, 0, motion.z, Sound.ENTITY_FOX_AMBIENT, 2, 1.3);
        // A new day comes over the shrine, and the moon goes.
        if (dead > VixenMotion.LIES) turns(MOONLESS + day, DAWNS);
        props.moon(Math.clamp(1 - (dead - VixenMotion.LIES) / 90.0, 0, 1), true);
        props.mourns();
    }

    /** All models of this fight, for the check of the resource pack. */
    static List<String> models() {
        List<String> out = new ArrayList<>(LOOK.models());
        for (int i = 1; i <= VixenMotion.TAILS; i++) out.add("legendy/" + KEY + "_dark_tip" + i);
        out.addAll(VixenProps.models());
        return out;
    }
}
