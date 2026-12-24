package pl.mchosting.server.legendy;

import java.util.Map;
import pl.mchosting.server.legendy.Puppet.Limbs;
import pl.mchosting.server.legendy.Puppet.Pose;
import pl.mchosting.server.legendy.rig.Build;

/**
 * The family an enemy model belongs to and how that family moves: its build, gait, attack, cry and death. Every
 * region has its own creature (goblins in the Green Valley, mummies in the Golden Dunes...) and some roles have a
 * creature of their own, so each family has a silhouette and an attack that can be told apart at a glance (a stone
 * guardian slams the ground, a scorpion stings, a wolf pounces).
 *
 * <p>The models are written by {@code resourcepack/legendy_creatures.py}; the table of {@link #of(int)} has to agree
 * with the {@code FAMILIES} table of {@code legendy_foes.py} (a test compares the builds in the joint table).
 */
enum Breed {
    GOBLIN(Build.BIPED, new Gait(.05f, .09f, .20f, 1f, 0, .04f, .70f, .60f), Death.BACKWARD, null, null),
    MUMMY(Build.BIPED, new Gait(.015f, .13f, .06f, .8f, 0, 0, .35f, .08f), Death.SPIN_SINK, null, null),
    YETI(Build.BIPED, new Gait(.06f, .10f, .12f, 1.4f, 0, .07f, .55f, .50f), Death.FORWARD, Act.ROAR, null),
    FISHMAN(Build.BIPED, new Gait(.04f, .07f, .12f, 1.1f, 0, .03f, .60f, .50f), Death.SIDE, null, null),
    MUSHROOM(Build.BIPED, new Gait(.03f, .20f, .03f, .7f, 0, .05f, .50f, .30f), Death.TOPPLE, null, null),
    IMP(Build.BIPED, new Gait(.05f, .08f, .22f, 1f, 0, .04f, .70f, .60f), Death.BURN_UP, null, null),
    FROG(Build.BIPED, new Gait(.28f, .03f, .15f, 1.6f, 0, .12f, .60f, .35f), Death.BACKFLIP, null, null),
    /** Miner of the caves: short legs, quick steps, a wide body that rocks from side to side. */
    MOLE(Build.BIPED, new Gait(.04f, .13f, .10f, .9f, 0, .05f, .60f, .45f), Death.FLIP, null, null),
    GOLEM(Build.BIPED, new Gait(.05f, .08f, .10f, 1.4f, 0, .08f, .55f, .50f), Death.CRUMBLE, Act.ROAR, null),
    /** The harpy's arms are wings: they beat instead of swinging. */
    HARPY(Build.BIPED, new Gait(.09f, .05f, .30f, 1.3f, .35f, 0, .30f, .70f), Death.SPIRAL, null, null),
    WRAITH(Build.FLOATER, new Gait(.05f, .06f, .15f, 1.2f, .25f, 0, 0, .25f), Death.ASCEND, null, null),
    /** Forest shaman: a tall druid in a leafy robe with antlers and a living staff. */
    DRUID(Build.BIPED, new Gait(.02f, .06f, .06f, 1f, 0, .02f, .30f, .15f), Death.FORWARD, null, null),
    /** Mossy stone guardian with huge fists: slow, heavy steps and a slam that shakes the floor. */
    STONE_GUARDIAN(
            Build.BIPED, new Gait(.07f, .12f, .08f, 1.6f, 0, .10f, .45f, .22f), Death.CRUMBLE, Act.ROAR, Strike.SLAM),
    /** Jackal-headed guard of the pharaoh: upright, proud, a spear or a khopesh. */
    ANUBIS(Build.BIPED, new Gait(.04f, .05f, .12f, 1.3f, 0, .03f, .60f, .40f), Death.BACKWARD, null, null),
    SCORPION(Build.SCORPION, new Gait(.02f, .03f, .02f, .6f, 0, .02f, .45f, .15f), Death.FLIP, Act.ROAR, Strike.STING),
    /** Hunter of the fjord: small, quick and round in a fur parka, among yetis three times as broad. */
    FJORD_HUNTER(Build.BIPED, new Gait(.05f, .11f, .14f, .9f, 0, .04f, .65f, .50f), Death.FORWARD, null, null),
    ICE_WOLF(
            Build.QUADRUPED,
            new Gait(.06f, .03f, .10f, 1.6f, 0, .05f, .70f, .70f),
            Death.SIDE,
            Act.HOWL,
            Strike.POUNCE),
    CRYSTAL_WOLF(
            Build.QUADRUPED,
            new Gait(.06f, .03f, .10f, 1.6f, 0, .05f, .70f, .70f),
            Death.CRUMBLE,
            Act.HOWL,
            Strike.POUNCE),
    /** Knight in crystal armour: a shield or a crystal glaive, shatters when it falls. */
    CRYSTAL_KNIGHT(Build.BIPED, new Gait(.04f, .06f, .08f, 1.3f, 0, .04f, .55f, .40f), Death.CRUMBLE, Act.ROAR, null),
    /** Hulking brute of cooling lava with stone fists. */
    MAGMA_BRUTE(
            Build.BIPED, new Gait(.07f, .14f, .12f, 1.5f, 0, .10f, .50f, .50f), Death.FORWARD, Act.ROAR, Strike.SLAM),
    /** Living flame without legs: drifts, flickers and burns out. */
    FIRE_SPIRIT(Build.FLOATER, new Gait(.06f, .05f, .20f, 1.2f, .3f, 0, 0, .30f), Death.FLARE, null, null),
    /** Spectral reaper with two glowing sickles, floating just above the floor. */
    REAPER(Build.BIPED, new Gait(.04f, .05f, .25f, 1.2f, .12f, 0, .25f, .30f), Death.ASCEND, null, Strike.REAP),
    /** Armoured guardian of the abyss: a void knight twice as broad as the wraiths it leads. */
    ABYSS_GUARDIAN(Build.BIPED, new Gait(.05f, .08f, .08f, 1.5f, 0, .08f, .50f, .35f), Death.FORWARD, Act.ROAR, null),
    /** Coral crab: a shell overgrown with coral and one huge claw; built like the scorpion, its head is the eyes. */
    CORAL_CRAB(
            Build.SCORPION, new Gait(.02f, .05f, .02f, .7f, 0, .03f, .50f, .15f), Death.FLIP, Act.ROAR, Strike.PINCH),
    /** Mushroom giant: a thick stalk under a huge spotted cap, slamming spores out of the floor. */
    MUSHROOM_GIANT(
            Build.BIPED, new Gait(.05f, .14f, .06f, 1.3f, 0, .10f, .40f, .30f), Death.TOPPLE, Act.ROAR, Strike.SLAM),
    /** Bamboo warden: a panda monk sweeping a long bamboo staff. */
    BAMBOO_WARDEN(Build.BIPED, new Gait(.05f, .10f, .12f, 1.3f, 0, .06f, .55f, .45f), Death.BACKWARD, Act.ROAR, null),
    /** Storm griffin: an eagle's head and wings on a lion's body. */
    STORM_GRIFFIN(
            Build.QUADRUPED,
            new Gait(.06f, .03f, .10f, 1.6f, 0, .05f, .68f, .68f),
            Death.SIDE,
            Act.HOWL,
            Strike.POUNCE),
    /** Heavy fighters of the reef, a turtle behind its shield and a shark: broad, bent, slow. */
    REEF_BRUTE(Build.BIPED, new Gait(.05f, .13f, .14f, 1.4f, 0, .08f, .50f, .40f), Death.FORWARD, Act.ROAR, null),
    /** Drifts up and down like in water, its ribbons trailing. */
    JELLYFISH(Build.FLOATER, new Gait(.12f, .04f, .12f, 1.3f, .3f, .06f, 0, .20f), Death.TOPPLE, null, null),
    /** An old stump that got up: stiff legs, it rocks more than it walks. */
    STUMP(Build.BIPED, new Gait(.05f, .17f, .05f, 1.2f, 0, .09f, .38f, .35f), Death.FORWARD, Act.ROAR, null),
    MOSS_BOAR(
            Build.QUADRUPED,
            new Gait(.05f, .05f, .14f, 1.3f, 0, .06f, .65f, .65f),
            Death.SIDE,
            Act.ROAR,
            Strike.POUNCE),
    /** Knights of the forge in obsidian plate. */
    OBSIDIAN_KNIGHT(Build.BIPED, new Gait(.04f, .06f, .08f, 1.4f, 0, .05f, .50f, .35f), Death.CRUMBLE, Act.ROAR, null),
    HELL_HOUND(
            Build.QUADRUPED,
            new Gait(.06f, .03f, .12f, 1.6f, 0, .05f, .70f, .70f),
            Death.BURN_UP,
            Act.HOWL,
            Strike.POUNCE),
    /** A frog in lacquered plates: too heavy to hop, it wades. */
    FROG_SAMURAI(Build.BIPED, new Gait(.08f, .11f, .10f, 1.2f, 0, .08f, .55f, .30f), Death.BACKWARD, Act.ROAR, null),
    /** The old sage: every step is thought over. */
    TORTOISE(Build.BIPED, new Gait(.02f, .12f, .10f, .8f, 0, .03f, .35f, .15f), Death.BACKWARD, null, null),
    JADE_TIGER(
            Build.QUADRUPED,
            new Gait(.05f, .04f, .08f, 1.7f, 0, .04f, .66f, .66f),
            Death.SIDE,
            Act.ROAR,
            Strike.POUNCE),
    /** A crystal that hangs in the air and heals. */
    PRISM(Build.FLOATER, new Gait(.08f, .02f, .10f, 1.2f, .3f, 0, 0, .15f), Death.CRUMBLE, null, null),
    /** Built like the scorpion; its arms are the front pair of legs, which stab together. */
    CRYSTAL_SPIDER(
            Build.SCORPION, new Gait(.03f, .03f, .04f, .8f, 0, .02f, .50f, .25f), Death.CRUMBLE, null, Strike.PINCH),
    /** Eagle-headed guards of the storm in bronze. */
    THUNDER_GUARD(Build.BIPED, new Gait(.05f, .05f, .10f, 1.4f, 0, .05f, .55f, .40f), Death.BACKWARD, Act.ROAR, null),
    /** Clouds that came alive. */
    CLOUD(Build.FLOATER, new Gait(.10f, .06f, .10f, 1.2f, .4f, .05f, 0, .20f), Death.FLARE, null, null),
    /** An owl in a long robe: small steps, the head turns more than the body. */
    OWL(Build.BIPED, new Gait(.03f, .11f, .04f, .7f, 0, .03f, .40f, .15f), Death.BACKWARD, null, null),
    STAR_PANTHER(
            Build.QUADRUPED,
            new Gait(.04f, .03f, .08f, 1.8f, 0, .04f, .72f, .72f),
            Death.ASCEND,
            Act.HOWL,
            Strike.POUNCE);

    /** Each region's own creature, for every role without a family of its own. */
    private static final Breed[] REGIONS = {GOBLIN, MUMMY, YETI, FISHMAN, MUSHROOM, IMP, FROG, MOLE, HARPY, WRAITH};

    /** Roles with a creature of their own, by enemy id (10 × region + role, see {@code Pack.NAMES}). */
    private static final Map<Integer, Breed> FAMILIES = Map.ofEntries(
            Map.entry(2, DRUID),
            Map.entry(9, STONE_GUARDIAN),
            Map.entry(10, ANUBIS),
            Map.entry(13, SCORPION),
            Map.entry(18, ANUBIS),
            Map.entry(19, ANUBIS),
            Map.entry(21, FJORD_HUNTER),
            Map.entry(22, FJORD_HUNTER),
            Map.entry(23, FJORD_HUNTER),
            Map.entry(24, FJORD_HUNTER),
            Map.entry(26, FJORD_HUNTER),
            Map.entry(27, FJORD_HUNTER),
            Map.entry(28, ICE_WOLF),
            Map.entry(30, REEF_BRUTE),
            Map.entry(32, JELLYFISH),
            Map.entry(35, REEF_BRUTE),
            Map.entry(39, CORAL_CRAB),
            Map.entry(45, STUMP),
            Map.entry(48, MOSS_BOAR),
            Map.entry(49, MUSHROOM_GIANT),
            Map.entry(50, OBSIDIAN_KNIGHT),
            Map.entry(52, FIRE_SPIRIT),
            Map.entry(55, MAGMA_BRUTE),
            Map.entry(57, FIRE_SPIRIT),
            Map.entry(58, HELL_HOUND),
            Map.entry(59, OBSIDIAN_KNIGHT),
            Map.entry(60, FROG_SAMURAI),
            Map.entry(62, TORTOISE),
            Map.entry(65, BAMBOO_WARDEN),
            Map.entry(68, JADE_TIGER),
            Map.entry(69, BAMBOO_WARDEN),
            Map.entry(70, CRYSTAL_KNIGHT),
            Map.entry(72, PRISM),
            Map.entry(73, CRYSTAL_SPIDER),
            Map.entry(75, GOLEM),
            Map.entry(78, CRYSTAL_WOLF),
            Map.entry(79, CRYSTAL_KNIGHT),
            Map.entry(80, THUNDER_GUARD),
            Map.entry(82, CLOUD),
            Map.entry(84, CLOUD),
            Map.entry(85, THUNDER_GUARD),
            Map.entry(87, OWL),
            Map.entry(88, STORM_GRIFFIN),
            Map.entry(89, THUNDER_GUARD),
            Map.entry(90, ABYSS_GUARDIAN),
            Map.entry(93, REAPER),
            Map.entry(95, ABYSS_GUARDIAN),
            Map.entry(98, STAR_PANTHER),
            Map.entry(99, ABYSS_GUARDIAN));

    /** The attack of every role, unless the family has its own. */
    private static final Strike[] ROLE_STRIKES = {
        Strike.BASH,
        Strike.BOW,
        Strike.CAST,
        Strike.STAB,
        Strike.FUSE,
        Strike.CLEAVE,
        Strike.NONE,
        Strike.POINT,
        Strike.THRUST,
        Strike.SWEEP
    };

    final Build build;
    final Gait gait;
    final Death death;
    /** What it does when it spots the party: a roar, a howl, or (null) a hop of surprise. */
    final Act cry;

    private final Strike strike;

    Breed(Build build, Gait gait, Death death, Act cry, Strike strike) {
        this.build = build;
        this.gait = gait;
        this.death = death;
        this.cry = cry;
        this.strike = strike;
    }

    static Breed of(int id) {
        Breed own = FAMILIES.get(id);
        return own != null ? own : REGIONS[Math.floorMod(id / 10, REGIONS.length)];
    }

    /** The attack of a role in this family. */
    Strike strike(int role) {
        if (role == 6) return Strike.NONE;
        if (role == 4) return Strike.FUSE;
        return strike != null ? strike : ROLE_STRIKES[Math.floorMod(role, ROLE_STRIKES.length)];
    }

    /**
     * How a creature carries itself: the lift of each step, the roll from side to side, the forward lean at full
     * speed, the blocks one full step cycle covers (for a creature of normal size), the height it floats at, how much
     * it squashes when a foot lands and the largest swing of its legs and arms, in radians.
     */
    record Gait(float bob, float sway, float lean, float stride, float hover, float squash, float legs, float arms) {}

    /** What a creature does apart from walking and fighting. */
    enum Act {
        /** Chest out, arms wide, head thrown back: big creatures spotting the party. */
        ROAR,
        /** A wolf lifts its muzzle to the sky. */
        HOWL,
        /** A healer lifts the staff and glows. */
        HEAL,
        /** An assassin or a beast flies at its prey. */
        LEAP
    }

    /**
     * How a creature falls: three frames of falling in its own way, a frame lying there and a last one shrinking away
     * (see {@link Puppet#death(int)}).
     */
    enum Death {
        /** Falls on its back. */
        BACKWARD,
        /** Spins and sinks into the ground. */
        SPIN_SINK,
        /** Crashes forward on its face. */
        FORWARD,
        /** Flops on its side and twitches. */
        SIDE,
        /** Sways and tips over. */
        TOPPLE,
        /** Burns down to an ember that rises. */
        BURN_UP,
        /** A backflip that lands on its back. */
        BACKFLIP,
        /** Swells and breaks apart. */
        CRUMBLE,
        /** Spirals down. */
        SPIRAL,
        /** Turns upwards and fades into the distance. */
        ASCEND,
        /** Rolls over on its back, legs curling. */
        FLIP,
        /** Flares up once and goes out. */
        FLARE
    }

    /**
     * An attack: how far the creature is wound up just before the blow and how it looks the moment the blow lands
     * (the frame the damage is dealt in), as a whole-body pose and as limbs. Poses are given without the creature's
     * hover, which {@link Puppet} adds.
     */
    enum Strike {
        /** Shield bearer: sword up, shield pulled in, then a shove with the shield and a chop. */
        BASH(
                new Pose(0, 0, -.08f, -.18f, -.25f, 0, .98f, 1.05f, .98f),
                new Limbs(-.15f, 0, -2.5f, -.55f, .25f, -.15f, .2f, -.25f),
                new Pose(0, 0, .22f, .32f, .2f, 0, 1.03f, .94f, 1.03f),
                new Limbs(.2f, 0, -.7f, -1.45f, .05f, -.05f, -.35f, .25f),
                true,
                2),
        /** Archer: turns side-on, bow arm out, draws to the cheek; the string hand flies back on release. */
        BOW(
                new Pose(0, 0, -.05f, -.06f, .45f, 0, 1, 1, 1),
                new Limbs(0, .3f, -1.45f, -1.35f, -.35f, -.55f, .1f, -.1f),
                new Pose(0, 0, -.1f, -.04f, .35f, 0, 1, 1, 1),
                new Limbs(0, .3f, -1.57f, -.75f, -.1f, .55f, .1f, -.1f),
                false,
                2),
        /** Caster: lifts the staff high in both hands and brings it down. */
        CAST(
                new Pose(0, .1f, 0, -.18f, 0, 0, .97f, 1.08f, .97f),
                Limbs.of(-.3f, -2.7f, .15f, 0),
                new Pose(0, 0, 0, .25f, 0, 0, 1.06f, .9f, 1.06f),
                Limbs.of(.3f, -1.1f, .1f, 0),
                false,
                2),
        /** Assassin: crouches with both daggers drawn back, then lunges. */
        STAB(
                new Pose(0, 0, -.1f, .18f, 0, 0, 1.06f, .86f, 1.06f),
                Limbs.of(.25f, .8f, .35f, -.45f),
                new Pose(0, 0, .5f, .3f, 0, 0, 1, .95f, 1),
                new Limbs(.2f, 0, -1.6f, -1.6f, -.15f, -.15f, -.6f, .4f),
                true,
                2),
        /** Bomber: lifts the bomb overhead, swells up and bursts. */
        FUSE(
                new Pose(0, 0, 0, 0, 0, 0, 1.3f, 1.18f, 1.3f),
                Limbs.of(-.2f, -2.8f, .2f, 0),
                new Pose(0, 0, 0, 0, 0, 0, 1.45f, 1.3f, 1.45f),
                Limbs.of(-.4f, -.5f, 1.4f, 0),
                false,
                2),
        /** Berserker: rises on its toes with both axes overhead and chops down. */
        CLEAVE(
                new Pose(0, .12f, 0, -.32f, 0, 0, .97f, 1.08f, .97f),
                Limbs.of(-.35f, -2.9f, .3f, .1f),
                new Pose(0, 0, .3f, .5f, 0, 0, 1.08f, .85f, 1.08f),
                Limbs.of(.35f, -.6f, .1f, -.3f),
                true,
                2),
        /** Treasurer: never attacks. */
        NONE(Pose.REST, Limbs.REST, Pose.REST, Limbs.REST, false, 2),
        /** Enchanter: points the wand, holds the book up, and the spell leaves the wand. */
        POINT(
                new Pose(0, .05f, 0, -.12f, -.25f, 0, 1, 1, 1),
                new Limbs(0, -.25f, -1.65f, -.9f, 0, .1f, 0, 0),
                new Pose(0, 0, .08f, .12f, .1f, 0, 1, 1, 1),
                new Limbs(0, 0, -1.8f, -.8f, 0, .1f, 0, 0),
                false,
                2),
        /** Tracker: pulls the spear back and thrusts. */
        THRUST(
                new Pose(0, 0, -.18f, -.1f, .2f, 0, 1, 1, 1),
                new Limbs(0, .2f, .8f, -.6f, .2f, .1f, .25f, -.2f),
                new Pose(0, 0, .45f, .2f, 0, 0, 1, 1, 1),
                new Limbs(.1f, 0, -1.75f, -.4f, 0, .1f, -.5f, .4f),
                true,
                2),
        /** Guard: swings the halberd out wide to one side and sweeps it across. */
        SWEEP(
                new Pose(0, 0, 0, -.08f, -.6f, 0, 1, 1, 1),
                new Limbs(0, -.3f, -1f, -.6f, 1.1f, .2f, 0, 0),
                new Pose(0, 0, .1f, .1f, .7f, 0, 1, 1, 1),
                new Limbs(0, .3f, -1.2f, -.7f, -.7f, .2f, 0, 0),
                true,
                2),
        /** Golems and brutes: both fists high overhead, then down into the floor. */
        SLAM(
                new Pose(0, .1f, -.06f, -.22f, 0, 0, .96f, 1.08f, .96f),
                new Limbs(-.35f, 0, -2.85f, -2.85f, .35f, .35f, .05f, -.05f),
                new Pose(0, -.04f, .18f, .42f, 0, 0, 1.12f, .86f, 1.12f),
                new Limbs(.35f, 0, -1.05f, -1.05f, -.05f, -.05f, -.3f, .3f),
                true,
                3),
        /** Scorpion: rears up with the claws open and the tail cocked, then the sting snaps over its head. */
        STING(
                new Pose(0, .04f, -.06f, -.14f, 0, 0, 1, 1, 1),
                new Limbs(-.45f, 0, -.55f, -.55f, .55f, .55f, .1f, .1f),
                new Pose(0, 0, .16f, .18f, 0, 0, 1.04f, .94f, 1.04f),
                new Limbs(.95f, 0, -.15f, -.15f, -.1f, -.1f, -.1f, -.1f),
                true,
                2),
        /**
         * Wolf: crouches with the hind legs gathered under it, then flies at the prey with the front legs reaching out
         * (arms are the front legs, legs the hind legs).
         */
        POUNCE(
                new Pose(0, -.05f, -.06f, .14f, 0, 0, 1.04f, .88f, 1.04f),
                new Limbs(.3f, 0, .45f, .45f, 0, 0, -.55f, -.55f),
                new Pose(0, .22f, .55f, -.18f, 0, 0, .97f, 1.03f, 1.1f),
                new Limbs(-.25f, 0, -1.15f, -1.15f, 0, 0, .85f, .85f),
                true,
                2),
        /** Crab: rears up with both claws open wide, then snaps them shut in front of it. */
        PINCH(
                new Pose(0, .05f, -.05f, -.12f, 0, 0, 1, 1.02f, 1),
                new Limbs(-.2f, 0, -.75f, -.75f, .75f, .75f, .1f, -.1f),
                new Pose(0, 0, .18f, .14f, 0, 0, 1.04f, .95f, 1.04f),
                new Limbs(.1f, 0, -.3f, -.3f, -.35f, -.35f, -.1f, .1f),
                true,
                2),
        /** Reaper: spreads both sickles wide behind it, then crosses them in front. */
        REAP(
                new Pose(0, .1f, -.08f, -.12f, 0, 0, 1, 1.05f, 1),
                new Limbs(-.2f, 0, .45f, .45f, 1.25f, 1.25f, .2f, .2f),
                new Pose(0, 0, .42f, .26f, 0, 0, 1, .97f, 1),
                new Limbs(.25f, 0, -1.4f, -1.4f, -.55f, -.55f, -.3f, -.3f),
                true,
                2);
        private final Pose windup, blow;
        private final Limbs windupLimbs, blowLimbs;
        /** Whether the blow reaches the prey in person, so the lunge goes as far as the prey stood. */
        final boolean melee;
        /** Frames the creature takes to come back to rest after the blow. */
        final int recovery;

        Strike(Pose windup, Limbs windupLimbs, Pose blow, Limbs blowLimbs, boolean melee, int recovery) {
            this.windup = windup;
            this.windupLimbs = windupLimbs;
            this.blow = blow;
            this.blowLimbs = blowLimbs;
            this.melee = melee;
            this.recovery = recovery;
        }

        /** Fully wound up, floating {@code hover} high; a bomber also shakes with frame {@code now}. */
        Pose windup(float hover, int now) {
            float roll = this == FUSE ? .07f * (float) Math.sin(now * 2.7f) : windup.roll();
            return new Pose(
                    windup.x(),
                    windup.y() + hover,
                    windup.z(),
                    windup.pitch(),
                    windup.yaw(),
                    roll,
                    windup.sx(),
                    windup.sy(),
                    windup.sz());
        }

        /**
         * The blow, floating {@code hover} high. A melee blow lunges at least {@code reach} model heights forward, so it
         * ends where the prey stood (at most 1.5 times its own lunge).
         */
        Pose blow(float hover, float reach) {
            float z = melee ? Math.clamp(reach, blow.z(), blow.z() * 1.5f) : blow.z();
            return new Pose(
                    blow.x(),
                    blow.y() + hover,
                    z,
                    blow.pitch(),
                    blow.yaw(),
                    blow.roll(),
                    blow.sx(),
                    blow.sy(),
                    blow.sz());
        }

        /** Whether it keeps what it holds in front of it while it walks. */
        boolean steady() {
            return switch (this) {
                case BASH, THRUST, POINT, FUSE, NONE, CAST, SWEEP -> true;
                default -> false;
            };
        }

        /** Elbows and knees while it stands ready: a spear, a shield or a wand is held out by the bent forearm. */
        Puppet.Bends carry() {
            return switch (this) {
                case BASH -> new Puppet.Bends(.7f, 1.3f, .15f, .15f);
                case BOW -> new Puppet.Bends(.6f, .5f, .12f, .12f);
                case STAB -> new Puppet.Bends(1.1f, 1.1f, .25f, .25f);
                case FUSE -> new Puppet.Bends(1.35f, .9f, .12f, .12f);
                case CLEAVE -> new Puppet.Bends(.55f, .55f, .15f, .15f);
                case NONE -> new Puppet.Bends(1.4f, .5f, .12f, .12f);
                case POINT -> new Puppet.Bends(1.45f, 1.5f, .1f, .1f);
                case THRUST, SWEEP -> new Puppet.Bends(1.4f, .6f, .2f, .2f);
                case CAST -> new Puppet.Bends(1.3f, .6f, .1f, .1f);
                default -> Puppet.Bends.REST;
            };
        }

        /** Elbows and knees at the end of the windup. */
        Puppet.Bends windupBends() {
            return switch (this) {
                case BASH -> new Puppet.Bends(.9f, 1.2f, .35f, .35f);
                case BOW -> new Puppet.Bends(.05f, 1.9f, .15f, .15f);
                case STAB -> new Puppet.Bends(1.6f, 1.6f, .8f, .8f);
                case FUSE -> new Puppet.Bends(.3f, .3f, .3f, .3f);
                case CLEAVE -> new Puppet.Bends(.8f, .8f, .1f, .1f);
                case POINT -> new Puppet.Bends(.6f, .7f, .1f, .1f);
                case THRUST -> new Puppet.Bends(2f, .9f, .4f, .3f);
                default -> new Puppet.Bends(.9f, .9f, .25f, .25f);
            };
        }

        /** Elbows and knees in the blow: the striking arm is stretched out. */
        Puppet.Bends blowBends() {
            return switch (this) {
                case BASH -> new Puppet.Bends(.15f, .1f, .5f, .1f);
                case BOW -> new Puppet.Bends(.05f, 1.2f, .1f, .1f);
                case POINT -> new Puppet.Bends(.05f, .7f, .1f, .1f);
                case STAB, THRUST -> new Puppet.Bends(.05f, .1f, .7f, .1f);
                default -> new Puppet.Bends(.1f, .1f, .4f, .2f);
            };
        }

        Limbs windupLimbs() {
            return windupLimbs;
        }

        Limbs blowLimbs() {
            return blowLimbs;
        }
    }
}
