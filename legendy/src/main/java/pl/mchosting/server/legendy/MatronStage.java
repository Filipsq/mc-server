package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.MatronFight.CLOUDS;
import static pl.mchosting.server.legendy.MatronFight.CRACKS;
import static pl.mchosting.server.legendy.MatronFight.EACH;
import static pl.mchosting.server.legendy.MatronFight.FIST;
import static pl.mchosting.server.legendy.MatronFight.FOLDS;
import static pl.mchosting.server.legendy.MatronFight.SHOOTS;
import static pl.mchosting.server.legendy.MatronFight.SHOWER;
import static pl.mchosting.server.legendy.MatronFight.SPRINGS;
import static pl.mchosting.server.legendy.MatronFight.STALK;
import static pl.mchosting.server.legendy.MatronFight.TIME;
import static pl.mchosting.server.legendy.MatronFight.TURNS;
import static pl.mchosting.server.legendy.MatronFight.UNFOLDS;
import static pl.mchosting.server.legendy.MatronFight.WARNS;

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
import org.bukkit.util.Vector;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.DuelBody.Solid;
import pl.mchosting.server.legendy.DuelFight.Part;
import pl.mchosting.server.legendy.DuelFight.Prey;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.MatronFight.Act;
import pl.mchosting.server.legendy.MatronFight.Daughter;
import pl.mchosting.server.legendy.MatronFight.Lash;
import pl.mchosting.server.legendy.MatronFight.Root;
import pl.mchosting.server.legendy.MatronFight.Spring;
import pl.mchosting.server.legendy.rig.Rig;

/**
 * The fight with the mother of spores in the glade of her {@link Lair#GLADE} as the party lives through it: the egg she
 * bursts out of, her two vines, the daughters who hop off her cap, the rain, the roots and the plague, and the flowers
 * that are left of her. The models and the table of her bones are made by {@code resourcepack/legendy_glade.py}.
 */
final class MatronStage extends DuelStage<Act, MatronFight, MatronMotion, MatronProps> {
    static final String KEY = "matron";

    private static final DuelBody.Look LOOK = new DuelBody.Look(
            KEY,
            "",
            List.of(),
            Map.of(
                    Part.HEAD, List.of("trunk", "jaw", "stem", "cap", "cap2"),
                    // Her fists are no bones: MatronProps lets them shine.
                    Part.RIGHT, List.of(),
                    Part.LEFT, List.of()));

    private static final int PLAIN = 0xffffff;
    /** The hours in which it rains and in which the plague is in bloom, and how fast it gets dark. */
    private static final long DUSK = 13000, NIGHT = 18000, FALLS = 220;
    /** How far around her middle she is hit, how tall that is, and the same for a fist. */
    private static final double REACH = 3.2, TALL = 8, HAND = 1.6, THICK = 3.2;
    /** Half the width of a fist that is down, and of a vine that hangs as low as somebody's head. */
    private static final double KNUCKLES = 1.7, VINE = .9;
    /** The share of her health that a daughter stands, and a knot in one of her roots. */
    private static final double CHILD = .006, KNOT = .022;
    /** How far the gust reaches with which she opens for the second phase. */
    private static final double GUST = 10;

    /** How many blows of this act have been seen to land, and how many of her patients nobody has healed. */
    private int landed, failed;
    /** Whether somebody was ill a tick ago, and where. */
    private Prey ill;
    /** How many of her roots were cut a tick ago. */
    private long cut;

    /** @param first the word of the feat she shows as soon as she has come, or null (tests) */
    MatronStage(Expedition room, String first) {
        this(room, RigBoss.load(KEY), fight(room.battle, first));
    }

    private MatronStage(Expedition room, Rig rig, MatronFight fight) {
        super(room, fight, rig, new MatronMotion(rig, fight), LOOK, new MatronProps(room.center(), fight));
        parts(REACH, TALL, HAND, THICK);
        props.grows(motion.vines, motion.size);
    }

    private static MatronFight fight(Battle battle, String first) {
        MatronFight fight = new MatronFight(
                ThreadLocalRandom.current(), (double) battle.threshold() / battle.maxEnemy(), battle.awakened);
        if (first != null) fight.next(first);
        return fight;
    }

    // ---------------------------------------------------------------- her body

    @Override
    Vector3f spot(Part part) {
        return switch (part) {
            case HEAD -> new Vector3f(0, (float) (TALL / 2), 0);
            case RIGHT -> motion.fist(1);
            case LEFT -> motion.fist(-1);
        };
    }

    @Override
    List<Solid> solids() {
        List<Solid> out = new ArrayList<>();
        // In the end there is less and less of her.
        out.add(Solid.round(0, 0, STALK * Math.max(.3, Math.min(1, motion.size))));
        for (Vine vine : motion.vines) {
            if (vine.grown < 1) continue;
            out.add(new Solid(vine.fist, KNUCKLES, vine.fist, KNUCKLES));
            // One can step over a vine on the floor, but nobody wants to look at the inside of one.
            for (int i = 0; i < Vine.LINKS; i++)
                if (vine.at[i].y > 1.1 && vine.at[i].y < 3) out.add(new Solid(vine.at[i], VINE, vine.at[i], VINE));
        }
        return out;
    }

    @Override
    boolean quick() {
        int t = fight.at(), impact = fight.impact();
        return motion.hurries()
                || switch (act) {
                    case ENTER -> t >= SHOOTS - 1 && t < UNFOLDS + 14;
                    case SPIKES, BREATH -> near(t, impact);
                    case FAIRY -> t >= impact - 3 && t < impact + 4;
                    case ROOTS -> near(t, impact);
                    case PLAGUE -> fight.ill >= 0 && fight.now() < fight.infected + 6;
                    case RAGE -> t >= MatronFight.BURST - 1 && t < MatronFight.BURST + 8;
                    case STUN -> t < 10;
                    default -> false;
                };
    }

    /** Where the air goes in and out. */
    private Vector3f mouth() {
        return body.point("jaw", 0, 0, 5);
    }

    @Override
    void moved() {
        for (int side = -1; side <= 1; side += 2) props.sticks(side, fight.sticks(DuelFight.arm(side)));
        shows();
    }

    private void shows() {
        if (quick()) props.holds(motion.size, EVERY);
        else if (clock % EVERY == 0) props.holds(motion.size, EVERY + 1);
    }

    @Override
    void bruised(Part part) {
        if (part != Part.HEAD) props.bruises(part == Part.RIGHT ? 1 : -1);
    }

    // ---------------------------------------------------------------- what weapons reach

    /** One of her daughters as something that can be hit. */
    private final class Child implements Limb {
        private final Daughter daughter;
        private final MatronProps.Kid kid;

        Child(Daughter daughter) {
            this.daughter = daughter;
            kid = props.kid(daughter);
        }

        @Override
        public Entity mark() {
            return kid.body;
        }

        @Override
        public Entity bearer() {
            return kid.body;
        }

        @Override
        public boolean flesh() {
            return false;
        }

        @Override
        public Location feet() {
            return props.at(kid.x(), kid.high(), kid.z());
        }

        @Override
        public double radius() {
            return 1.1;
        }

        @Override
        public double height() {
            return 2.2;
        }

        @Override
        public double share() {
            return daughter.whole() ? 1 : 0;
        }
    }

    /** The knot in one of the roots she drinks through. */
    private final class Knot implements Limb {
        private final Root root;
        private final MatronProps.Conduit conduit;

        Knot(Root root, MatronProps.Conduit conduit) {
            this.root = root;
            this.conduit = conduit;
        }

        @Override
        public Entity mark() {
            return conduit.knot;
        }

        @Override
        public Entity bearer() {
            return conduit.knot;
        }

        @Override
        public boolean flesh() {
            return false;
        }

        @Override
        public Location feet() {
            return props.at(root.x, 0, root.z);
        }

        @Override
        public double radius() {
            return MatronFight.KNOT;
        }

        @Override
        public double height() {
            return 2.4;
        }

        @Override
        public double share() {
            return root.whole() && fight.roots.contains(root) ? 1 : 0;
        }
    }

    @Override
    List<Limb> things() {
        List<Limb> out = new ArrayList<>();
        // They can be reached as soon as they have let go of her cap.
        for (Daughter daughter : fight.daughters)
            if (daughter.whole() && fight.now() > daughter.born + 6) out.add(new Child(daughter));
        for (Root root : fight.roots) {
            MatronProps.Conduit conduit = props.conduit(root);
            if (root.whole() && conduit != null) out.add(new Knot(root, conduit));
        }
        return out;
    }

    @Override
    void struck(Limb thing, double share) {
        if (thing instanceof Child child) {
            fight.cracks(child.daughter, share / CHILD);
            child.kid.bruised();
        } else if (thing instanceof Knot knot) {
            fight.cuts(knot.root, share / KNOT);
            knot.conduit.bruised();
        }
    }

    @Override
    void glances(Location spot) {
        world.spawnParticle(Particle.BLOCK, spot, 8, .2, .2, .2, Material.MUSHROOM_STEM.createBlockData());
        world.playSound(spot, Sound.BLOCK_SLIME_BLOCK_HIT, 1.4f, .6f);
    }

    @Override
    void frozen() {
        world.spawnParticle(Particle.SNOWFLAKE, face().add(0, 5, 0), 40, 2.4, 2.4, 2.4, .02);
    }

    @Override
    Sound hurt() {
        return act == Act.RAIN || act == Act.PLAGUE
                ? Sound.ENTITY_PLAYER_HURT_SWEET_BERRY_BUSH
                : Sound.ENTITY_PLAYER_HURT;
    }

    @Override
    BarColor color() {
        return switch (act) {
            case RAIN -> BarColor.PINK;
            case ROOTS, STUN -> BarColor.YELLOW;
            case PLAGUE -> BarColor.GREEN;
            default -> null;
        };
    }

    // ---------------------------------------------------------------- what is seen and heard

    /** The voice of a very old witch who has a whole forest for a throat. */
    private void screams(double volume, double pitch) {
        head(Sound.ENTITY_WITCH_HURT, volume, pitch * .7);
        head(Sound.ENTITY_RAVAGER_ROAR, volume * .7, pitch);
        head(Sound.ENTITY_HOGLIN_ANGRY, volume * .8, pitch * .7);
    }

    private void laughs(double volume) {
        head(Sound.ENTITY_WITCH_CELEBRATE, volume, .5);
        head(Sound.ENTITY_WITCH_AMBIENT, volume * .7, .6);
    }

    private void coughs(double volume) {
        head(Sound.ENTITY_PANDA_SNEEZE, volume, .5 + .1 * Math.random());
        head(Sound.ENTITY_PUFFER_FISH_BLOW_OUT, volume, .5);
        Vector3f mouth = mouth();
        props.cloud(mouth.x, mouth.y, mouth.z, 2.6, 11);
        props.dusts(mouth.x, mouth.y, mouth.z, 10, .7);
    }

    /** One of her fists comes down. */
    private void thump(double x, double z, double size, int stays) {
        props.thump(x, z, size, stays);
        noise(x, 0, z, Sound.ITEM_MACE_SMASH_GROUND_HEAVY, 2.6, .6);
        noise(x, 0, z, Sound.BLOCK_MOSS_BREAK, 3, .5);
        noise(x, 0, z, Sound.BLOCK_SLIME_BLOCK_FALL, 2.6, .5);
        noise(x, 0, z, Sound.ENTITY_GENERIC_EXPLODE, .7, .7);
    }

    @Override
    void ends(Act before) {
        landed = 0;
        ill = null;
        cut = 0;
        props.stars(false, null, 0);
    }

    @Override
    void begins() {
        switch (act) {
            case WHIP, SPIKES -> head(Sound.ENTITY_WITCH_AMBIENT, 3, .5);
            case FAIRY -> laughs(2);
            case SWARM -> head(Sound.ENTITY_SNIFFER_HAPPY, 4, .5);
            case RAIN, ROOTS, PLAGUE -> screams(4, .7);
            default -> {}
        }
        failed = fight.failed;
    }

    @Override
    void cues() {
        acts();
        sends();
        turns(fight.awakened() ? NIGHT : act == Act.RAIN ? DUSK : day, FALLS);
    }

    private void acts() {
        int t = fight.at();
        switch (act) {
            case ENTER -> enters(t);
            case WATCH -> {
                if (clock % 61 == 0) head(Sound.ENTITY_WITCH_AMBIENT, 1.4, .5);
            }
            case WHIP -> whips();
            case SPIKES -> spikes(t);
            case FAIRY -> dances(t);
            case BREATH -> breathes(t);
            case SWARM -> {
                if (t % 7 == 3 && t < 40) head(Sound.BLOCK_AZALEA_LEAVES_BREAK, 3, .5);
            }
            case RAIN -> rains(t);
            case ROOTS -> roots(t);
            case PLAGUE -> plagues(t);
            case RAGE -> rages(t);
            case STUN -> stunned(t);
        }
    }

    /** Her daughters let go of her cap. */
    private void sends() {
        for (Daughter daughter : fight.daughters) {
            if (daughter.born != fight.now()) continue;
            noise(.8 * daughter.fromX, 6, .8 * daughter.fromZ, Sound.BLOCK_SPORE_BLOSSOM_BREAK, 3, .8);
            noise(.8 * daughter.fromX, 6, .8 * daughter.fromZ, Sound.ENTITY_SLIME_JUMP_SMALL, 2, 1.3);
            props.scatters(.8 * daughter.fromX, 6.4, .8 * daughter.fromZ, 3);
        }
    }

    // ---------------------------------------------------------------- how she wakes up

    private void enters(int t) {
        if (t < SHOOTS) {
            props.sleeps(t);
            if (t % 16 == 1) noise(0, 2, 0, Sound.BLOCK_CREAKING_HEART_IDLE, 3, .5);
            if (t == CRACKS || t == CRACKS + 7 || t == CRACKS + 13 || t == CRACKS + 17) {
                noise(0, 3, 0, Sound.BLOCK_SNIFFER_EGG_CRACK, 5, .5 + .01 * (t - CRACKS));
                noise(0, 3, 0, Sound.BLOCK_ROOTS_BREAK, 3, .5);
                props.dusts(0, 3.4, 0, 30, 1.8);
            }
            return;
        }
        if (t == SHOOTS) {
            props.hatches();
            thump(0, 0, 9, 90);
            noise(0, 3, 0, Sound.BLOCK_SNIFFER_EGG_HATCH, 5, .5);
            noise(0, 3, 0, Sound.ENTITY_GENERIC_EXPLODE, 2.4, .7);
            noise(0, 3, 0, Sound.BLOCK_BIG_DRIPLEAF_BREAK, 4, .5);
        }
        if (t == UNFOLDS + 2) {
            // Her cap snaps open.
            head(Sound.ITEM_ARMOR_EQUIP_ELYTRA, 5, .5);
            head(Sound.BLOCK_BIG_DRIPLEAF_TILT_UP, 5, .5);
            opens(9);
        }
        if (t == UNFOLDS + 6) head(Sound.ENTITY_SNIFFER_IDLE, 6, .5);
        if (t == UNFOLDS + 26) {
            screams(5, .7);
            motion.thuds(.12);
        }
    }

    /** All that was under her cap flies out. */
    private void opens(double wide) {
        for (int i = 0; i < 9; i++) {
            double angle = i * 2 * Math.PI / 9;
            props.scatters(5.4 * Math.sin(angle), 7.5, 5.4 * Math.cos(angle), 4.4);
        }
        props.scatters(0, 10, 0, wide * 1.6);
        props.splash("shock", 0, 0, 2.4 * wide, 6, 13, props.spores());
    }

    // ---------------------------------------------------------------- her blows

    private void whips() {
        Lash lash = fight.lash;
        if (lash == null) return;
        int left = lash.hit() - fight.now();
        if (left == MatronMotion.COMES) {
            head(Sound.ENTITY_PLAYER_ATTACK_SWEEP, 4, .5);
            head(Sound.ENTITY_BREEZE_JUMP, 3, .5);
        }
        // With another blow to come that one is already on its way when the last one has just landed.
        if (fight.lashed > landed) {
            landed = fight.lashed;
            Vector3f fist = motion.fist(landed < fight.lashes ? -lash.side() : lash.side());
            thump(fist.x, fist.z, 2 * FIST + .6, landed < fight.lashes ? 40 : fight.open() + 12);
            double far = Math.max(.1, Math.hypot(fist.x, fist.z));
            props.slaps(fist.x / far, fist.z / far, far);
            motion.thuds(.10);
        }
        if (landed == fight.lashes) tugs(-left, lash.side());
    }

    /** She pulls at the fist that is stuck, and in the end it comes out. */
    private void tugs(int since, int side) {
        int open = fight.open();
        Vector3f fist = motion.fist(side);
        if (since == open) {
            props.rubble(fist.x, .4, fist.z, Material.ROOTED_DIRT, 50, .9);
            noise(fist.x, 0, fist.z, Sound.BLOCK_ROOTED_DIRT_BREAK, 3, .6);
            noise(fist.x, 0, fist.z, Sound.ENTITY_SLIME_SQUISH, 2, .5);
        } else if (since > open * .3 && since < open && since % 11 == 0) {
            noise(fist.x, 0, fist.z, Sound.BLOCK_HANGING_ROOTS_BREAK, 2, .5);
            head(Sound.ENTITY_WITCH_HURT, 1.4, .5);
        }
    }

    private void spikes(int t) {
        int left = fight.impact() - t;
        if (left == MatronMotion.COMES) head(Sound.ENTITY_PLAYER_ATTACK_SWEEP, 4, .5);
        if (left == 0)
            for (int side = -1; side <= 1; side += 2) {
                Vector3f fist = motion.fist(side);
                thump(fist.x, fist.z, 3.6, 40);
                motion.thuds(.08);
            }
        int rings = fight.awakened() ? 3 : 1;
        for (int ring = 0; ring < rings; ring++) {
            if (left != -EACH * ring) continue;
            double from = ring == 0 ? STALK + .6 : fight.rim(ring - 1), to = fight.rim(ring);
            props.stabs(from, to, rings == 1 ? 11 : 8 + 6 * ring);
            noise(0, 0, 0, Sound.ENTITY_EVOKER_FANGS_ATTACK, 4, .5 + .1 * ring);
            noise(0, 0, 0, Sound.BLOCK_MANGROVE_ROOTS_BREAK, 5, .5);
            noise(0, 0, 0, Sound.ENTITY_CREAKING_ATTACK, 4, .6);
        }
    }

    private void dances(int t) {
        double x = fight.circleX, z = fight.circleZ;
        int left = fight.impact() - t;
        if (left > 0 && t % 8 == 1) {
            noise(x, 0, z, Sound.BLOCK_FUNGUS_PLACE, 2, .6 + .02 * t);
            noise(x, 0, z, Sound.BLOCK_NOTE_BLOCK_CHIME, 2, .5 + .03 * t);
        }
        if (left != 0 && left != -TURNS) return;
        if (left < 0 && !fight.awakened()) return;
        props.bursts(x, z, left < 0);
        noise(x, 0, z, Sound.ENTITY_GENERIC_EXPLODE, 2, .8);
        noise(x, 0, z, Sound.ENTITY_PUFFER_FISH_BLOW_OUT, 4, .5);
        noise(x, 0, z, Sound.BLOCK_SPORE_BLOSSOM_BREAK, 4, .6);
        if (left == 0) motion.thuds(.06);
    }

    private void breathes(int t) {
        int left = fight.impact() - t, since = -left;
        if (t == fight.inhaled + 2) {
            head(Sound.ENTITY_BREEZE_INHALE, 5, .5);
            head(Sound.ENTITY_SNIFFER_SCENTING, 4, .5);
        }
        if (left > 7) props.inhales(mouth(), fight.faces);
        if (left == 5) {
            head(Sound.ENTITY_BREEZE_SHOOT, 5, .5);
            screams(3, .8);
        }
        // It runs over the floor and has reached the end of the glade when it counts.
        if (left <= 5 && left > 0)
            for (int i = 0; i < 2; i++) props.exhales(fight.faces, 3.6 + 1.9 * (2 * (5 - left) + i));
        if (left == 0) {
            noise(0, 2, 0, Sound.ENTITY_BREEZE_WIND_BURST, 5, .5);
            motion.thuds(-.10);
        }
        if (fight.breaths == 0 && since >= 12 && since < fight.open() && (since - 12) % 13 == 3) coughs(3);
    }

    // ---------------------------------------------------------------- the rain

    private void rains(int t) {
        if (t < CLOUDS && t % 6 == 2) {
            // Her cap pumps them out.
            head(Sound.ENTITY_PUFFER_FISH_BLOW_UP, 4, .5);
            motion.thuds(.05);
        }
        if (t < CLOUDS || fight.shower >= fight.showers) return;
        int since = fight.since();
        if (since == 0) {
            if (fight.last()) laughs(4);
            else head(Sound.ENTITY_WITCH_AMBIENT, 4, .5);
        }
        if (since == WARNS - 14) head(Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 1.4, .5);
        if (since >= WARNS && since < SHOWER - 4 && since % 8 == 0) {
            noise(0, 8, 0, Sound.WEATHER_RAIN, 4, .6);
            noise(0, 2, 0, Sound.BLOCK_HONEY_BLOCK_SLIDE, 3, .6);
        }
    }

    // ---------------------------------------------------------------- the roots

    private void roots(int t) {
        if (t == 6) {
            head(Sound.ITEM_ARMOR_EQUIP_ELYTRA, 5, .5);
            head(Sound.BLOCK_BIG_DRIPLEAF_TILT_DOWN, 5, .5);
        }
        if (t > 6 && t < FOLDS) {
            // Something moves under the moss.
            double far = 3 + 13.0 * (t - 6) / (FOLDS - 6);
            for (Spring spring : SPRINGS) {
                if (spring.x() == 0) continue;
                double way = MatronFight.drinks(spring);
                props.rubble(far * Math.sin(way), .2, far * Math.cos(way), Material.MOSS_BLOCK, 12, .5);
            }
            if (t % 5 == 0) noise(0, 0, 0, Sound.ENTITY_CREAKING_SWAY, 4, .5);
        }
        if (t == FOLDS) {
            motion.jolts(-.1);
            head(Sound.BLOCK_BEACON_DEACTIVATE, 4, .6);
        }
        long now = fight.roots.stream().filter(root -> !root.whole()).count();
        if (now > cut) {
            motion.jolts(.14);
            head(Sound.ENTITY_WITCH_HURT, 4, .5 + .06 * now);
        }
        cut = now;
        if (t > FOLDS && t < TIME && t % 18 == 0) head(Sound.ENTITY_WITCH_DRINK, 2.4, .5);
        if (t == TIME) {
            head(Sound.ENTITY_WARDEN_SONIC_CHARGE, 4, .7);
            screams(4, .6);
        }
        if (t > TIME && t < fight.impact() && t % 6 == 0) {
            head(Sound.ENTITY_PUFFER_FISH_BLOW_UP, 4, .5 + .01 * (t - TIME));
            props.dusts(0, 6, 0, 40, 4);
        }
        if (t != fight.impact() || t <= TIME) return;
        // Nobody has stopped her: the whole glade is one cloud.
        opens(22);
        for (int i = 0; i < 26; i++) {
            double angle = i * 2.4, far = 4.5 + .55 * i;
            props.cloud(far * Math.sin(angle), 1.6, far * Math.cos(angle), 4.4, 14 + i % 5);
        }
        world.spawnParticle(Particle.FLASH, props.at(0, 8, 0), 1, 0, 0, 0, 0, Color.fromRGB(props.spores()));
        noise(0, 4, 0, Sound.ENTITY_GENERIC_EXPLODE, 5, .5);
        noise(0, 4, 0, Sound.ENTITY_BREEZE_WIND_BURST, 5, .5);
        noise(0, 4, 0, Sound.ENTITY_WARDEN_SONIC_BOOM, 3, .6);
    }

    // ---------------------------------------------------------------- the plague

    private void plagues(int t) {
        if (fight.ill >= 0) {
            ill = fight.party.get(fight.ill);
            if (fight.now() == fight.infected) {
                head(Sound.ENTITY_LLAMA_SPIT, 5, .5);
                props.spits(mouth(), ill);
                noise(ill.x(), 1, ill.z(), Sound.ENTITY_ZOMBIE_INFECT, 2, .8);
            } else if (fight.now() == fight.infected + 14) laughs(4);
            return;
        }
        if (ill != null) {
            double x = ill.x(), z = ill.z();
            ill = null;
            if (fight.failed > failed) {
                props.ripens(x, z);
                noise(x, 2, z, Sound.ENTITY_GENERIC_EXPLODE, 3, .8);
                noise(x, 2, z, Sound.ENTITY_PUFFER_FISH_BLOW_OUT, 4, .5);
                laughs(3);
            } else {
                props.washes(x, z);
                noise(x, 1, z, Sound.ENTITY_PLAYER_SPLASH_HIGH_SPEED, 3, 1);
                noise(x, 1, z, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 4, 1.2);
                head(Sound.ENTITY_WITCH_HURT, 3, .5);
            }
            failed = fight.failed;
        }
        if (fight.round == 0 && t % 13 == 4) coughs(4);
    }

    // ---------------------------------------------------------------- her rage, and when she is dazed

    private void rages(int t) {
        int burst = MatronFight.BURST;
        if (t < burst && t % 5 == 0) {
            head(Sound.ENTITY_WARDEN_HEARTBEAT, 4, .6 + .02 * t);
            props.dusts(0, 6, 0, 30, 3.4);
        }
        if (t != burst) return;
        body.rage();
        props.rages();
        room.secondPhase();
        opens(15);
        for (int i = 0; i < 12; i++) {
            double angle = i * Math.PI / 6;
            props.cloud(6 * Math.sin(angle), 1.2 + i % 2, 6 * Math.cos(angle), 4, 14 + i % 4);
        }
        world.spawnParticle(Particle.FLASH, props.at(0, 8, 0), 1, 0, 0, 0, 0, Color.fromRGB(MatronProps.PLAGUE));
        props.splash("shock", 0, 0, 40, 8, 14, MatronProps.PLAGUE);
        motion.thuds(-.2);
        screams(5, .6);
        head(Sound.ENTITY_GENERIC_EXPLODE, 3, .6);
        head(Sound.BLOCK_BIG_DRIPLEAF_TILT_UP, 5, .5);
        head(Sound.BLOCK_EYEBLOSSOM_OPEN_LONG, 5, .5);
        gust();
    }

    /** She opens with a gust that takes whoever stands right in front of her a few steps back, to see what she is now. */
    private void gust() {
        for (Member m : room.party) {
            Location at = m.player.getLocation();
            double x = at.getX() - middle.getX(), z = at.getZ() - middle.getZ(), far = Math.hypot(x, z);
            if (m.fallen != null || far > GUST || far < .1) continue;
            double fast = .75 * (1 - .4 * far / GUST);
            m.player.setVelocity(new Vector(x / far * fast, .36, z / far * fast));
        }
    }

    private void stunned(int t) {
        if (t == 1) {
            head(Sound.ENTITY_WITCH_DEATH, 4, .5);
            head(Sound.BLOCK_BIG_DRIPLEAF_TILT_DOWN, 5, .5);
        }
        if (t == 8)
            for (int side = -1; side <= 1; side += 2) {
                Vector3f fist = motion.fist(side);
                props.thump(fist.x, fist.z, 3, 40);
                noise(fist.x, 0, fist.z, Sound.BLOCK_SLIME_BLOCK_FALL, 2.6, .5);
            }
        boolean dazed = t > 8 && t < fight.length() - 14;
        props.stars(dazed, dazed ? body.point("trunk", 0, 12, 0) : null, 3.6);
        if (dazed && t % 26 == 0) head(Sound.ENTITY_SNIFFER_IDLE, 3, .5);
    }

    // ---------------------------------------------------------------- her end

    @Override
    void dies() {
        props.beaten();
        screams(5, .6);
        head(Sound.ENTITY_WITCH_DEATH, 5, .5);
        opens(12);
    }

    @Override
    void dying() {
        shows();
        if (dead == MatronMotion.SCREAMS + 8) {
            head(Sound.BLOCK_BIG_DRIPLEAF_TILT_DOWN, 5, .5);
            head(Sound.ENTITY_SNIFFER_DEATH, 3, .5);
        }
        int sinks = dead - MatronMotion.SHRINKS;
        if (sinks >= 0 && dead < MatronMotion.VANISHES && sinks % 6 == 0) {
            double wide = 3 * motion.size;
            props.cloud(LooseProps.some(wide), .8, LooseProps.some(wide), 3.6, 14);
            props.rubble(0, .3, 0, Material.ROOTED_DIRT, 40, 1.6);
            noise(0, 0, 0, Sound.BLOCK_ROOTED_DIRT_BREAK, 3, .5);
            noise(0, 1, 0, Sound.BLOCK_FLOWERING_AZALEA_PLACE, 3, .7 + .02 * sinks);
        }
        if (dead == MatronMotion.VANISHES) {
            props.puff(props.at(0, 1, 0), "swiatlo_blysk", PLAIN, 5, 5, 2, 8, false);
            noise(0, 1, 0, Sound.ENTITY_SLIME_JUMP_SMALL, 3, 1.4);
            noise(0, 1, 0, Sound.BLOCK_AMETHYST_CLUSTER_BREAK, 3, 1);
            noise(0, 1, 0, Sound.ENTITY_PLAYER_LEVELUP, 1.4, 1.4);
        }
        turns(day, FALLS);
        props.mourns(dead);
    }

    /** All models of this fight, for the check of the resource pack. */
    static List<String> models() {
        List<String> out = new ArrayList<>(LOOK.models());
        out.addAll(MatronProps.models());
        return out;
    }
}
