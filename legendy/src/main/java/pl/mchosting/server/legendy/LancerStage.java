package pl.mchosting.server.legendy;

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
import org.joml.Vector3f;
import pl.mchosting.server.legendy.DuelBody.Solid;
import pl.mchosting.server.legendy.DuelFight.Part;
import pl.mchosting.server.legendy.LancerFight.Act;
import pl.mchosting.server.legendy.LancerFight.Dash;
import pl.mchosting.server.legendy.LancerFight.Mirror;
import pl.mchosting.server.legendy.LancerFight.Obelisk;
import pl.mchosting.server.legendy.LancerFight.Wall;
import pl.mchosting.server.legendy.rig.Rig;

/**
 * Avar's fight in the {@link Lair#COURT} of the temple of the sun as the party lives through it: the statue that wakes
 * up, his lance and his wings, the storm and the sun that obey him, and the sand to which he falls in the end. The models
 * and the table of his bones are made by {@code resourcepack/legendy_court.py}.
 */
final class LancerStage extends DuelStage<Act, LancerFight, LancerMotion, LancerProps> {
    static final String KEY = "lancer";
    /** What he looks like as a statue; the lance is of gold also then. */
    private static final String STONE = "stone";

    private static final List<String> LANCE = List.of("lance", "point");

    private static final DuelBody.Look LOOK = new DuelBody.Look(
            KEY,
            "",
            List.of(),
            Map.of(
                    Part.HEAD, List.of("head", "chest", "spine", "hips"),
                    Part.RIGHT, List.of(),
                    Part.LEFT, List.of()));

    private static final int DUST = LancerProps.DUST, LIGHT = LancerProps.LIGHT, PLAIN = 0xffffff;
    /** The hours of the storm, of the sun over the one who has wings of light, and of the great ray; and how fast they come. */
    private static final long DUSK = 12900, NOON = 6000, NIGHT = 18000, FAST = 260;
    /** How far around his middle he is hit, and how tall he is. */
    private static final double REACH = 1.7, TALL = 5;
    /** Half the width of his hips, his chest with the wings on his back, his head and his hands, and enough for a pair of eyes. */
    private static final double WIDE = 1.5, BROAD = 1.8, SKULL = 1.3, FIST = .9, ELBOW = 1.2;
    /** From the bone that holds the point of the lance to the very tip. */
    private static final double TIP = 16.5;

    /** In which order he falls to dust. */
    private static final List<List<String>> CRUMBS = List.of(
            List.of("crest", "halo", "wing2_r", "wing2_l"),
            List.of("head", "wing_r", "wing_l"),
            List.of("cape", "cape2", "upper_r", "upper_l"),
            List.of("chest", "lower_r", "lower_l", "paw_r", "paw_l"),
            List.of("spine", "cloth", "tasset_r", "tasset_l"),
            List.of("hips", "thigh_r", "thigh_l"),
            List.of("shin_r", "shin_l", "foot_r", "foot_l"));

    /** How many of the blows of this act have been seen to land. */
    private int landed;

    /** @param first the word of the feat he shows as soon as he has come, or null (tests) */
    LancerStage(Expedition room, String first) {
        this(room, RigBoss.load(KEY), fight(room.battle, first));
    }

    private LancerStage(Expedition room, Rig rig, LancerFight fight) {
        super(room, fight, rig, new LancerMotion(rig, fight), LOOK, new LancerProps(room.center(), fight));
        whole(REACH, TALL);
        body.wears(STONE, LANCE);
    }

    private static LancerFight fight(Battle battle, String first) {
        LancerFight fight = new LancerFight(
                ThreadLocalRandom.current(), (double) battle.threshold() / battle.maxEnemy(), battle.awakened);
        if (first != null) fight.next(first);
        return fight;
    }

    // ---------------------------------------------------------------- his body

    @Override
    Vector3f spot(Part part) {
        Vector3f hips = body.point("hips", 0, 0, 0);
        return new Vector3f(hips.x, (float) (motion.y + TALL / 2), hips.z);
    }

    @Override
    List<Solid> solids() {
        List<Solid> out = new ArrayList<>();
        // Nobody stays up on what is left of an obelisk.
        for (Obelisk obelisk : fight.obelisks)
            if (!obelisk.stands()) out.add(Solid.round(obelisk.x, obelisk.z, Lair.OBELISK - .1));
        for (Mirror mirror : fight.mirrors)
            out.add(Solid.round(LancerProps.BEHIND * mirror.x, LancerProps.BEHIND * mirror.z, 1.2));
        if (motion.size < .01) return out;
        Vector3f hips = body.point("hips", 0, 0, 0), chest = body.point("chest", 0, 0, -2);
        out.add(new Solid(hips, WIDE, hips, WIDE));
        out.add(new Solid(chest, BROAD, chest, BROAD));
        Vector3f skull = body.point("head", 0, 2, 2).add(0, .3f, 0);
        out.add(new Solid(skull, SKULL, skull, SKULL));
        for (String arm : List.of("lower_r", "lower_l"))
            out.add(new Solid(
                    body.point(arm, 0, -9, 0).add(0, .8f, 0),
                    FIST,
                    body.point(arm, 0, 0, 0).add(0, .8f, 0),
                    ELBOW));
        return out;
    }

    @Override
    boolean quick() {
        int t = fight.at(), impact = fight.impact();
        return motion.hurries()
                || switch (act) {
                    case ENTER -> t > LancerFight.JUMPS - 2 && t < LancerFight.ALIGHTS + 3;
                    case LUNGE ->
                        fight.dash != null
                                && fight.now() >= fight.dash.leaves() - 3
                                && fight.now() < fight.dash.ends() + 12;
                    case WHEEL ->
                        t - fight.wound <= LancerMotion.CARRIES
                                || impact - t <= LancerMotion.SWINGS + 1 && t - impact <= LancerMotion.CARRIES;
                    case FAN -> near(t, impact);
                    case DIVE -> t > LancerFight.LEAPS - 2 && t < LancerFight.HIGH || near(t, impact);
                    case BEAM -> fight.burns();
                    default -> false;
                };
    }

    @Override
    void moved() {
        props.tip = body.point("point", 0, 0, TIP);
        props.heart = body.point("chest", 0, 2, 0);
        props.brow = body.point("head", 0, 3, 1).add(0, 1.6f, 0);
    }

    // ---------------------------------------------------------------- what weapons reach

    @Override
    List<Limb> things() {
        return List.of();
    }

    @Override
    void struck(Limb thing, double share) {}

    @Override
    void glances(Location spot) {
        world.spawnParticle(Particle.ELECTRIC_SPARK, spot, 6, .15, .15, .15, .2);
        world.playSound(spot, Sound.BLOCK_ANVIL_LAND, .5f, 1.9f);
    }

    @Override
    void frozen() {
        world.spawnParticle(Particle.SNOWFLAKE, face().add(0, 3, 0), 24, 1.2, 1.6, 1.2, .02);
    }

    @Override
    Sound hurt() {
        return Sound.ENTITY_PLAYER_HURT;
    }

    @Override
    BarColor color() {
        return act == Act.STUN
                ? BarColor.YELLOW
                : act.feat() ? act == Act.STORM ? BarColor.GREEN : BarColor.YELLOW : null;
    }

    // ---------------------------------------------------------------- what is seen and heard

    /** The cry of a falcon as large as he is. */
    private void cries(double volume, double pitch) {
        head(Sound.ENTITY_PHANTOM_DEATH, volume, pitch - .3);
        head(Sound.ENTITY_ENDER_DRAGON_GROWL, volume * .5, pitch + .5);
        head(Sound.ENTITY_BLAZE_AMBIENT, volume * .7, pitch);
    }

    /** One stroke of his wings. */
    private void flaps(double volume, double pitch) {
        head(Sound.ENTITY_ENDER_DRAGON_FLAP, volume, pitch);
        head(Sound.ENTITY_BREEZE_JUMP, volume * .6, pitch * .8);
    }

    /** The lance cuts through the air. */
    private void cuts(double volume, double pitch) {
        head(Sound.ENTITY_PLAYER_ATTACK_SWEEP, volume, pitch);
        head(Sound.ITEM_TRIDENT_THROW, volume, pitch);
    }

    /** He comes down on the floor, or his lance does. */
    private void thump(double x, double z, double size, int stays) {
        props.splash("shock", x, z, size * 1.6, 5, 11, LIGHT);
        props.splash("tytan_rysy", x, z, size, 2, stays, PLAIN);
        props.rubble(x, .3, z, Material.SMOOTH_SANDSTONE, (int) (10 * size), size * .22);
        for (int i = 0; i < 4; i++) {
            double angle = i * Math.PI / 2 + Math.random();
            props.dust(x + size * .35 * Math.sin(angle), z + size * .35 * Math.cos(angle), size * .5);
        }
        noise(x, 0, z, Sound.ITEM_MACE_SMASH_GROUND, 2.4, .7);
        noise(x, 0, z, Sound.BLOCK_DEEPSLATE_BREAK, 2, .7);
    }

    /** Light bursts out of a spot. */
    private void bursts(double x, double y, double z, double size) {
        props.puff(props.at(x, y, z), "swiatlo_slonce", PLAIN, size, size, 3, 10, false);
        world.spawnParticle(Particle.FLASH, props.at(x, y, z), 1, 0, 0, 0, 0, Color.fromRGB(LIGHT));
    }

    @Override
    void ends(Act before) {
        landed = 0;
    }

    @Override
    void begins() {
        switch (act) {
            case WHEEL -> cries(1.2, 1.2);
            case DIVE -> cries(1.6, 1);
            case STORM, MIRRORS, BEAM -> cries(3, .8);
            default -> {}
        }
    }

    @Override
    void cues() {
        acts();
        steps();
        boolean night = act == Act.BEAM && fight.at() > LancerFight.GETS_THERE && fight.at() < LancerFight.OVER;
        turns(night ? NIGHT : act == Act.STORM ? DUSK : fight.awakened() ? NOON : day, FAST);
    }

    private void acts() {
        int t = fight.at();
        switch (act) {
            case ENTER -> enters(t);
            case LUNGE -> lunges(t);
            case WHEEL -> wheels(t);
            case FAN -> fans(t);
            case DIVE -> dives(t);
            case RAIN -> rains(t);
            case STORM -> storms(t);
            case MIRRORS -> mirrors(t);
            case BEAM -> beams(t);
            case RAGE -> rages(t);
            case STUN -> stunned(t);
            default -> {}
        }
    }

    /** One hears where he is as long as he goes on foot. */
    private void steps() {
        int foot = motion.trod();
        if (foot == 0) {
            if (fight.awakened() && clock % 37 == 0 && act == Act.WATCH) flaps(1, 1.2);
            return;
        }
        if (motion.y > .3) return;
        Vector3f at = body.point(foot > 0 ? "foot_r" : "foot_l", 0, 0, 2);
        props.rubble(at.x, .15, at.z, Material.SAND, 5, .25);
        noise(at.x, 0, at.z, Sound.BLOCK_COPPER_STEP, 1.2, .8);
        noise(at.x, 0, at.z, Sound.ITEM_ARMOR_EQUIP_GOLD, .7, .8);
    }

    // ---------------------------------------------------------------- how he comes

    private void enters(int t) {
        double z = LancerFight.PLINTH, high = CourtLair.PLINTH;
        if (t == LancerMotion.SHINES) {
            // The first ray of the sun falls on the statue.
            props.shines(0, high - 1, z + 1.8, 9, 10);
            noise(0, high, z, Sound.BLOCK_BEACON_ACTIVATE, 4, .8);
            noise(0, high, z, Sound.BLOCK_BELL_RESONATE, 4, .7);
        }
        if (t >= LancerMotion.CRACKS && t < LancerMotion.WAKES && t % 3 == 0) {
            // It cracks, and there is light in it.
            double y = high + 1 + 4 * Math.random(), x = 1.8 * Math.random() - .9;
            props.puff(props.at(x, y, z + 1.4), "swiatlo_blysk", PLAIN, 2.4, 2.4, 1, 5, false);
            props.rubble(x, y, z + .9, Material.SMOOTH_SANDSTONE, 14, .5);
            noise(0, high, z, Sound.BLOCK_DEEPSLATE_BREAK, 3, .6 + .02 * t);
            noise(0, high, z, Sound.ENTITY_IRON_GOLEM_DAMAGE, 2, .5);
        }
        if (t == LancerMotion.WAKES) {
            body.wears(null, LANCE);
            props.sheds(new Vector3f(0, (float) high + 3, (float) z + .5f));
            bursts(0, high + 3, z + 1.6, 13);
            noise(0, high, z, Sound.ENTITY_GENERIC_EXPLODE, 3, .8);
            noise(0, high, z, Sound.BLOCK_DEEPSLATE_BREAK, 4, .5);
            cries(4, .9);
        }
        if (t == LancerFight.JUMPS) {
            props.shines(0, 0, 0, 0, 12);
            flaps(4, .7);
        }
        if (t == (LancerFight.JUMPS + LancerFight.ALIGHTS) / 2) flaps(3, .9);
        if (t == LancerFight.ALIGHTS) {
            thump(fight.x, fight.z, 8, 60);
            noise(fight.x, 1, fight.z, Sound.ITEM_TRIDENT_HIT_GROUND, 2, .6);
        }
        if (t == LancerFight.SALUTES + 4) {
            head(Sound.ITEM_TRIDENT_RETURN, 3, .7);
            head(Sound.BLOCK_BELL_USE, 2, 1.5);
            bursts(props.tip.x, props.tip.y, props.tip.z, 3);
        }
    }

    // ---------------------------------------------------------------- the lance

    private void lunges(int t) {
        Dash dash = fight.dash;
        if (t == fight.aimed + 2) head(Sound.ITEM_ARMOR_EQUIP_GOLD, 1.6, .7);
        if (dash == null) return;
        int now = fight.now();
        double wayX = dash.lane().wayX(), wayZ = dash.lane().wayZ();
        if (t == fight.fixes) {
            // From here on it is settled where he goes, and the point shows it.
            bursts(props.tip.x, props.tip.y, props.tip.z, 2.4);
            head(Sound.BLOCK_AMETHYST_BLOCK_CHIME, 3, .8);
        }
        if (now == dash.leaves() + 1) {
            cuts(3, .7);
            head(Sound.ITEM_TRIDENT_RIPTIDE_2, 2, 1);
            props.dust(dash.lane().x(), dash.lane().z(), 3.4);
        }
        if (now == dash.ends()) {
            double far = dash.lane().length(), middle = far / 2;
            props.streak(
                    "swiatlo_promien",
                    dash.lane().x() + middle * wayX,
                    dash.lane().z() + middle * wayZ,
                    8,
                    far,
                    Math.atan2(wayX, wayZ),
                    1,
                    10,
                    PLAIN);
            double x = dash.lane().x() + far * wayX, z = dash.lane().z() + far * wayZ;
            if (dash.lane().into() != null) {
                props.puff(props.at(x, 2.4, z), "klasyka_wybuch", PLAIN, 5, 5, 2, 8, false);
                noise(x, 2, z, Sound.BLOCK_ANVIL_LAND, 3, .6);
                noise(x, 2, z, Sound.ITEM_MACE_SMASH_GROUND, 3, .8);
                head(Sound.ENTITY_BLAZE_HURT, 2, .7);
            } else if (fight.thrusts == 0) {
                props.splash("tytan_rysy", x, z, 4, 2, fight.open() + 10, PLAIN);
                props.rubble(x, .3, z, Material.SMOOTH_SANDSTONE, 40, .5);
                noise(x, 0, z, Sound.ITEM_TRIDENT_HIT_GROUND, 3, .5);
                noise(x, 0, z, Sound.BLOCK_DEEPSLATE_BREAK, 2, .7);
            }
        }
        tugs(now - dash.ends());
    }

    /** He pulls at the lance that is stuck, and in the end it comes out. */
    private void tugs(int since) {
        if (!fight.sticks() && since != fight.open()) return;
        if (since == fight.open()) {
            head(Sound.ITEM_TRIDENT_RETURN, 2, .8);
            props.rubble(props.tip.x, .6, props.tip.z, Material.SMOOTH_SANDSTONE, 24, .4);
        } else if (since > 14 && since % 11 == 0) head(Sound.BLOCK_GRINDSTONE_USE, 1.2, .5);
    }

    private void wheels(int t) {
        if (t == fight.wound + 3) head(Sound.ITEM_TRIDENT_RIPTIDE_1, 1.4, .7);
        if (fight.strokes == landed) return;
        landed = fight.strokes;
        if (landed % 2 == 0) {
            // The shaft on the floor: light runs away from it as far as it hurts.
            props.splash("swiatlo_halo", fight.x, fight.z, 2 * LancerFight.HILT + .6, 3, 10, PLAIN);
            thump(fight.x + 1.6 * Math.sin(fight.faces), fight.z + 1.6 * Math.cos(fight.faces), 5, 30);
            head(Sound.BLOCK_BELL_USE, 2, .6);
            return;
        }
        double wide = 2 * LancerFight.OUTER + .8;
        props.slash(props.at(fight.x, 1.5, fight.z), "swiatlo_wachlarz", wide, motion.yaw + .4, 8, PLAIN);
        props.slash(props.at(fight.x, 1.3, fight.z), "swiatlo_smuga", wide, motion.yaw + Math.PI, 9, PLAIN);
        cuts(4, .6);
        head(Sound.ITEM_TRIDENT_RIPTIDE_3, 1.6, .9);
    }

    // ---------------------------------------------------------------- light

    /** All of his rays leave him. */
    private void shoots() {
        head(Sound.ENTITY_BLAZE_SHOOT, 3, .6);
        head(Sound.BLOCK_BEACON_DEACTIVATE, 3, 1.6);
        head(Sound.ENTITY_FIREWORK_ROCKET_BLAST, 2.4, .7);
    }

    private void fans(int t) {
        if (t == 2) flaps(2.4, 1);
        if (t == LancerFight.LANDS) props.dust(fight.x, fight.z, 4);
        int left = fight.shot - fight.now();
        if (t > LancerFight.AIMS && left == 16) head(Sound.BLOCK_BEACON_POWER_SELECT, 3, 1.2);
        if (left != 0) return;
        shoots();
        Vector3f heart = props.heart;
        bursts(heart.x, heart.y, heart.z, 8);
    }

    private void dives(int t) {
        double x = fight.goalX(), z = fight.goalZ();
        if (t == LancerFight.LEAPS) {
            flaps(4, .7);
            head(Sound.ITEM_TRIDENT_RIPTIDE_3, 2, .7);
            thump(fight.x, fight.z, 4, 20);
        }
        if (t == LancerFight.HIGH) {
            // He is gone in the sun, and for a moment it is brighter than before.
            noise(0, 20, 0, Sound.ENTITY_FIREWORK_ROCKET_LARGE_BLAST_FAR, 5, .6);
            noise(0, 20, 0, Sound.BLOCK_BELL_RESONATE, 4, .8);
        }
        if (t == LancerFight.SEEN) {
            props.shines(x, 0, z, 7, fight.impact() - t - 4);
            noise(x, 3, z, Sound.BLOCK_BEACON_ACTIVATE, 2.4, 1.6);
        }
        int k = t - fight.impact();
        if (k == -8) noise(x, 8, z, Sound.ENTITY_PHANTOM_SWOOP, 4, .5);
        if (k == 0) {
            props.shines(0, 0, 0, 0, 4);
            props.crosses(x, z, fight.aim);
            thump(x, z, 9, fight.open() + 10);
            bursts(x, 2, z, 10);
            noise(x, 0, z, Sound.ENTITY_GENERIC_EXPLODE, 2.4, .8);
            shoots();
        }
        if (fight.awakened() && k == LancerFight.SECOND) {
            props.crosses(x, z, fight.aim + Math.PI / 4);
            shoots();
        }
        if (k > 0) tugs(k);
    }

    private void rains(int t) {
        int k = t - LancerFight.FIRST;
        if (k < 0 || k >= 3 * LancerFight.EACH) return;
        if (k % LancerFight.EACH == 2) {
            flaps(3, .8);
            head(Sound.ENTITY_ARROW_SHOOT, 2, .5);
        }
        if (k % LancerFight.EACH == 14) noise(0, 12, 0, Sound.ENTITY_PHANTOM_SWOOP, 2, 1.2);
    }

    // ---------------------------------------------------------------- the storm

    private void storms(int t) {
        if (t == 2) flaps(3, .8);
        if (t == LancerFight.GETS_THERE + 4) head(Sound.ITEM_TRIDENT_RIPTIDE_3, 3, .5);
        if (t < LancerFight.RISES) return;
        if (t % 40 == 0) head(Sound.ITEM_ELYTRA_FLYING, 1, .5);
        for (Wall wall : fight.walls) {
            // He points where the next one comes from, and then he lets it go.
            if (fight.now() == wall.leaves) {
                cries(2.4, 1);
                noise(-18 * wall.wayX, 2, -18 * wall.wayZ, Sound.ENTITY_BREEZE_WIND_BURST, 4, .5);
                noise(-18 * wall.wayX, 2, -18 * wall.wayZ, Sound.BLOCK_SAND_BREAK, 4, .5);
            }
        }
        if (fight.walls.isEmpty() || t % 3 != 0) return;
        Wall last = fight.walls.getLast();
        props.blows(last.wayX, last.wayZ);
    }

    // ---------------------------------------------------------------- the mirrors

    private void mirrors(int t) {
        if (t == LancerFight.GETS_THERE) {
            head(Sound.BLOCK_BEACON_ACTIVATE, 3, .6);
            head(Sound.BLOCK_BELL_RESONATE, 3, 1);
        }
        if (t < LancerFight.WAKES) return;
        int left = fight.shot - fight.now();
        if (t < LancerFight.TIME && left == 18 && !fight.rays.isEmpty()) head(Sound.BLOCK_BEACON_POWER_SELECT, 2, 1.4);
        if (left == 0 && !fight.rays.isEmpty()) {
            shoots();
            bursts(props.tip.x, props.tip.y, props.tip.z, 3);
        }
        if (fight.shining() > landed) {
            landed = fight.shining();
            head(Sound.ENTITY_BLAZE_HURT, 3, .6);
            if (landed == 3) {
                bursts(props.heart.x, props.heart.y, props.heart.z, 14);
                cries(4, .7);
            }
        }
        if (t == LancerFight.TIME) {
            head(Sound.BLOCK_BEACON_POWER_SELECT, 5, .6);
            head(Sound.ENTITY_WARDEN_SONIC_CHARGE, 4, .9);
            cries(4, .7);
        }
        if (t != fight.impact() || t <= LancerFight.TIME) return;
        // All of his light at once.
        bursts(0, 3, 0, 26);
        props.splash("shock", 0, 0, 54, 7, 14, LIGHT);
        props.splash("swiatlo_halo", 0, 0, 46, 7, 13, PLAIN);
        head(Sound.ENTITY_GENERIC_EXPLODE, 4, .6);
        head(Sound.ENTITY_WARDEN_SONIC_BOOM, 4, .8);
        shoots();
    }

    // ---------------------------------------------------------------- the great ray

    private void beams(int t) {
        if (t == LancerFight.GETS_THERE) {
            // He takes the sun out of the sky.
            head(Sound.BLOCK_BEACON_DEACTIVATE, 5, .5);
            head(Sound.BLOCK_BELL_RESONATE, 4, .5);
        }
        if (t > LancerFight.GETS_THERE && t < LancerFight.CHARGES && t % 7 == 0) {
            // All of its light comes to the point of his lance.
            double size = 1.5 + 4 * (t - LancerFight.GETS_THERE) / (double) LancerFight.CHARGES;
            props.puff(
                    props.at(props.tip.x, props.tip.y, props.tip.z), "swiatlo_slonce", PLAIN, size, size, 4, 9, false);
            head(Sound.BLOCK_BEACON_POWER_SELECT, 3, .5 + .02 * t);
        }
        if (t == LancerFight.CHARGES) {
            bursts(props.tip.x, props.tip.y, props.tip.z, 9);
            head(Sound.ENTITY_WARDEN_SONIC_BOOM, 5, .6);
            head(Sound.ENTITY_GENERIC_EXPLODE, 3, .7);
            cries(4, .7);
        }
        if (fight.burns() && t % 20 == 0) {
            head(Sound.ENTITY_GUARDIAN_ATTACK, 3, .6);
            head(Sound.BLOCK_BEACON_AMBIENT, 4, 1.8);
        }
        if (fight.burns() && t % 9 == 0) head(Sound.ENTITY_BLAZE_BURN, 3, .6);
        for (Obelisk obelisk : fight.obelisks)
            if (!obelisk.stands() && fight.now() == obelisk.fell + 12)
                noise(obelisk.x, 3, obelisk.z, Sound.ENTITY_ZOMBIE_ATTACK_IRON_DOOR, 2.4, .5);
        if (t == LancerFight.OVER) {
            head(Sound.BLOCK_BEACON_DEACTIVATE, 4, .8);
            head(Sound.BLOCK_FIRE_EXTINGUISH, 3, .6);
        }
    }

    // ---------------------------------------------------------------- when he is beaten for a while, and when he is
    // not

    private void rages(int t) {
        int burst = LancerFight.BURST;
        if (t == 3) {
            thump(fight.x, fight.z, 4, 30);
            head(Sound.ENTITY_BLAZE_HURT, 3, .5);
            props.shines(fight.x, 0, fight.z, 8, burst - 6);
        }
        if (t < burst && t % 6 == 4) {
            Vector3f heart = props.heart;
            props.puff(
                    props.at(heart.x, heart.y, heart.z), "swiatlo_blysk", PLAIN, 3 + t * .2, 3 + t * .2, 2, 7, false);
            head(Sound.BLOCK_BEACON_POWER_SELECT, 3, .5 + .03 * t);
        }
        if (t != burst) return;
        body.rage();
        room.secondPhase();
        props.shines(0, 0, 0, 0, 14);
        Vector3f heart = props.heart;
        bursts(heart.x, heart.y, heart.z, 18);
        props.splash("shock", fight.x, fight.z, 34, 8, 14, LIGHT);
        props.splash("swiatlo_halo", fight.x, fight.z, 26, 7, 14, PLAIN);
        for (int i = 0; i < 9; i++) {
            double angle = i * 2 * Math.PI / 9, far = 3.4;
            props.puff(
                    props.at(fight.x + far * Math.sin(angle), .1, fight.z + far * Math.cos(angle)),
                    "feniks_plomien",
                    PLAIN,
                    3,
                    4.4,
                    3,
                    11 + i % 3,
                    true);
        }
        cries(5, .8);
        flaps(5, .6);
        head(Sound.ENTITY_GENERIC_EXPLODE, 3, .8);
        head(Sound.ENTITY_BLAZE_SHOOT, 4, .5);
    }

    private void stunned(int t) {
        if (t == 1) head(Sound.ENTITY_BLAZE_HURT, 4, .6);
        if (t == 9) {
            thump(fight.x, fight.z, 7, 60);
            head(Sound.ITEM_ARMOR_EQUIP_NETHERITE, 3, .5);
            head(Sound.ENTITY_BLAZE_DEATH, 2, .7);
        }
        if (t > 20 && t % 28 == 0) head(Sound.ENTITY_BLAZE_AMBIENT, 1.6, .5);
    }

    // ---------------------------------------------------------------- his end

    @Override
    void dies() {
        cries(4, .6);
        head(Sound.ENTITY_BLAZE_DEATH, 4, .5);
    }

    @Override
    void dying() {
        double x = motion.x, z = motion.z;
        if (dead == LancerMotion.KNEELS) {
            thump(x, z, 5, 90);
            noise(x, 0, z, Sound.ITEM_TRIDENT_HIT_GROUND, 2, .5);
        }
        if (dead == LancerMotion.STONE) {
            // The sun lets go of him.
            body.wears(STONE, LANCE);
            Vector3f heart = body.point("chest", 0, 2, 0);
            bursts(heart.x, heart.y, heart.z, 7);
            props.rubble(heart.x, heart.y, heart.z, Material.SMOOTH_SANDSTONE, 90, 1.2);
            noise(x, 2, z, Sound.BLOCK_BEACON_DEACTIVATE, 4, .6);
            noise(x, 2, z, Sound.BLOCK_DEEPSLATE_BREAK, 3, .6);
        }
        int crumbs = dead - LancerMotion.CRUMBLES;
        if (crumbs >= 0 && crumbs % 4 == 0 && crumbs / 4 < CRUMBS.size())
            for (String bone : CRUMBS.get(crumbs / 4)) {
                Vector3f at = body.point(bone, 0, -3, 0);
                body.hide(bone);
                props.rubble(at.x, at.y, at.z, Material.SAND, 26, .5);
                props.rubble(at.x, at.y, at.z, Material.SMOOTH_SANDSTONE, 12, .4);
            }
        if (crumbs >= 0 && crumbs < 30 && crumbs % 3 == 0) {
            props.dust(x + Math.random() - .5, z + Math.random() - .5, 3 + .06 * crumbs);
            noise(x, 1, z, Sound.BLOCK_SAND_BREAK, 2.4, .5 + .01 * crumbs);
        }
        // The lance is the last of him; then it is light again.
        if (dead == LancerMotion.ENDS - 6) {
            Vector3f lance = body.point("lance", 0, 0, 8);
            bursts(lance.x, lance.y, lance.z, 6);
            LANCE.forEach(body::hide);
            noise(x, 2, z, Sound.ITEM_TRIDENT_RETURN, 3, 1.2);
            noise(x, 2, z, Sound.BLOCK_AMETHYST_CLUSTER_BREAK, 3, .8);
        }
        turns(day, FAST);
        props.mourns();
    }

    /** All models of this fight, for the check of the resource pack. */
    static List<String> models() {
        List<String> out = new ArrayList<>(LOOK.models());
        for (var bone : RigBoss.load(KEY).bones())
            if (!LANCE.contains(bone.name())) out.add("legendy/" + KEY + "_" + STONE + "_" + bone.name());
        for (String prop : LancerProps.MODELS) out.add("legendy/court_" + prop);
        return out;
    }
}
