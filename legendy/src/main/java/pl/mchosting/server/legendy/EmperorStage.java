package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.boss.BarColor;
import org.bukkit.util.Vector;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.DuelBody.Solid;
import pl.mchosting.server.legendy.DuelFight.Part;
import pl.mchosting.server.legendy.EmperorFight.Act;
import pl.mchosting.server.legendy.EmperorFight.Dash;
import pl.mchosting.server.legendy.EmperorFight.Rock;
import pl.mchosting.server.legendy.EmperorFight.Wave;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.rig.Rig;

/**
 * The crowned crab's fight on the beach of his {@link Lair#REEF} as the party lives through it: the crown that looks out
 * of the sand, his claws, the waves he throws at them, the geyser that turns him over, and the last wave that takes him
 * away without his crown. The models and the table of his bones are made by {@code resourcepack/legendy_bay.py}.
 */
final class EmperorStage extends DuelStage<Act, EmperorFight, EmperorMotion, EmperorProps> {
    static final String KEY = "emperor";

    private static final DuelBody.Look LOOK = new DuelBody.Look(
            KEY,
            "",
            List.of(),
            Map.of(
                    Part.HEAD, List.of("hips", "eye_r", "eye_l", "jaw_r", "jaw_l"),
                    Part.RIGHT, List.of("claw_r", "pincer_r", "fore_r"),
                    Part.LEFT, List.of("claw_l", "pincer_l", "fore_l")));

    private static final int SAND = EmperorProps.SAND, DEEP = 0x49b8ff, PLAIN = 0xffffff;
    /** The hour in which his corals shine, and how fast it gets dark. */
    private static final long NIGHT = 18000, FALLS = 220;
    /** How far around his middle he is hit, how tall that is, and the same for a claw. */
    private static final double REACH = 3.1, TALL = 4.8, CLAW = 1.5, THICK = 2.2;
    /** Half the width of his shell and of his face, of an arm, of a claw at its joint and at its tip, and of a leg. */
    private static final double SHELL = 3.1, FACE = 2.6, ARM = 1.1, PALM = 2.2, TIP = 1.5, LEG = .8;
    /** The same for the crown that looks out of the sand. */
    private static final double CROWN = 1.9;
    /** How much of their speed whoever stands in the whirlpool has left a tick later; the rest of it comes from the water. */
    private static final double SLIDES = .546, DRAWS = .454;

    /** Where everybody was a tick ago, for the water that pulls them. */
    private final Map<UUID, Vector> last = new HashMap<>();
    /** How many of the blows of this act have been seen to land. */
    private int landed;

    /** @param first the word of the feat he shows as soon as he has come, or null (tests) */
    EmperorStage(Expedition room, String first) {
        this(room, RigBoss.load(KEY), fight(room.battle, first));
    }

    private EmperorStage(Expedition room, Rig rig, EmperorFight fight) {
        super(room, fight, rig, new EmperorMotion(rig, fight), LOOK, new EmperorProps(room.center(), fight));
        parts(REACH, TALL, CLAW, THICK);
    }

    private static EmperorFight fight(Battle battle, String first) {
        EmperorFight fight = new EmperorFight(
                ThreadLocalRandom.current(), (double) battle.threshold() / battle.maxEnemy(), battle.awakened);
        if (first != null) fight.next(first);
        return fight;
    }

    // ---------------------------------------------------------------- his body

    @Override
    Vector3f spot(Part part) {
        return part == Part.HEAD
                ? body.point("hips", 0, 0, 0).sub(0, .4f, 0)
                : body.point(part == Part.RIGHT ? "claw_r" : "claw_l", 0, -3, 11);
    }

    @Override
    List<Solid> solids() {
        List<Solid> out = new ArrayList<>();
        // Nobody gets into a rock that is still growing.
        for (Rock rock : fight.rocks)
            if (!rock.stands(fight.now())) out.add(Solid.round(rock.x, rock.z, EmperorFight.SPREADS));
        if (fight.buried()) {
            // Nothing of him is over the sand but his crown.
            if (motion.y > -EmperorMotion.SUNK - .6) out.add(Solid.round(motion.x, motion.z, CROWN));
            return out;
        }
        out.add(new Solid(body.point("hips", -9, 0, -1), SHELL, body.point("hips", 9, 0, -1), SHELL));
        out.add(new Solid(body.point("hips", -6, 0, 8), FACE, body.point("hips", 6, 0, 8), FACE));
        for (String side : List.of("_r", "_l")) {
            Vector3f elbow = body.point("fore" + side, 0, 0, 0), wrist = body.point("claw" + side, 0, -2, 0);
            out.add(new Solid(elbow, ARM, wrist, ARM));
            out.add(new Solid(wrist, PALM, body.point("claw" + side, 0, -3, 21), TIP));
            // His feet, up to where nobody reaches with his head.
            for (String shin : List.of("shin", "midshin", "lower"))
                out.add(new Solid(body.point(shin + side, 0, -20, 0), LEG, body.point(shin + side, 0, -4, 0), LEG));
        }
        return out;
    }

    @Override
    boolean quick() {
        int t = fight.at(), impact = fight.impact();
        return motion.hurries()
                || switch (act) {
                    case ENTER -> t > EmperorFight.BREAKS - 2 && t < EmperorFight.BREAKS + 16;
                    case CLOSE, SLAM -> t >= impact - 8 && t <= impact + 2;
                    case DASH -> fight.dash != null && fight.now() >= fight.dash.leaves() - 2;
                    case BURROW -> t < EmperorFight.DIGS || t >= impact - 2 && t < impact + 14;
                    case TIDE -> t < EmperorFight.GETS_OUT + 4;
                    case SHELL -> t < EmperorFight.CLOSES || near(t, impact) || fight.lifted != EmperorFight.NEVER;
                    case WHIRL -> t < EmperorFight.GETS_THERE + 4;
                    case STUN -> fight.flipped && (t < EmperorMotion.TURNED + 4 || t > fight.length() - 20);
                    default -> false;
                };
    }

    @Override
    void moved() {
        props.brow = body.point("hips", 0, 0, 3).add(0, 2.7f, 0);
    }

    /** Companions stand on the rocks, and not in them. */
    @Override
    public double surface(double x, double z) {
        return fight.ground(x, z);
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
        world.playSound(spot, Sound.ENTITY_SHULKER_HURT_CLOSED, .7f, .6f);
    }

    @Override
    void frozen() {
        world.spawnParticle(Particle.SNOWFLAKE, face().add(0, 3, 0), 40, 2.4, 1.6, 2.4, .02);
    }

    @Override
    Sound hurt() {
        return act == Act.TIDE || act == Act.WHIRL ? Sound.ENTITY_PLAYER_HURT_DROWN : Sound.ENTITY_PLAYER_HURT;
    }

    @Override
    BarColor color() {
        return switch (act) {
            case SHELL, STUN -> BarColor.YELLOW;
            case TIDE, WHIRL -> BarColor.BLUE;
            default -> null;
        };
    }

    // ---------------------------------------------------------------- what is seen and heard

    /** The voice of somebody very old from very far below. */
    private void moans(double volume, double pitch) {
        head(Sound.ENTITY_ELDER_GUARDIAN_AMBIENT_LAND, volume, pitch);
        head(Sound.ENTITY_ELDER_GUARDIAN_DEATH, volume * .7, pitch + .1);
        head(Sound.ENTITY_RAVAGER_ROAR, volume * .7, pitch - .1);
    }

    /** A claw shuts. */
    private void snaps(double x, double y, double z, double volume, double pitch) {
        noise(x, y, z, Sound.ENTITY_EVOKER_FANGS_ATTACK, volume, pitch);
        noise(x, y, z, Sound.BLOCK_BONE_BLOCK_BREAK, volume, pitch);
    }

    private void snaps(double volume, double pitch) {
        for (Part part : List.of(Part.RIGHT, Part.LEFT)) {
            Vector3f at = spot(part);
            snaps(at.x, at.y, at.z, volume, pitch + (part == Part.RIGHT ? 0 : .15));
        }
    }

    /** Something as heavy as he is comes down on the beach. */
    private void thump(double x, double z, double size, int stays) {
        props.splash("shock", x, z, size * 1.6, 5, 11, SAND);
        props.splash("wydmy_krag", x, z, size * 1.3, 6, 13, PLAIN);
        props.splash("tytan_rysy", x, z, size, 2, stays, PLAIN);
        props.rubble(x, .3, z, Material.SAND, (int) (14 * size), size * .22);
        for (int i = 0; i < 5; i++) {
            double angle = i * 2 * Math.PI / 5 + Math.random();
            props.dust(x + size * .4 * Math.sin(angle), z + size * .4 * Math.cos(angle), size * .42);
        }
        noise(x, 0, z, Sound.ITEM_MACE_SMASH_GROUND_HEAVY, 2.6, .6);
        noise(x, 0, z, Sound.BLOCK_SAND_BREAK, 3, .5);
        noise(x, 0, z, Sound.ENTITY_GENERIC_EXPLODE, .8, .6);
    }

    /** The beach bursts open. */
    private void bursts(double x, double z, double size) {
        thump(x, z, size, 50);
        props.puff(props.at(x, .4 * size, z), "tytan_pyl", SAND, size * 1.3, size * 1.1, 3, 15, false);
        props.rubble(x, 1, z, Material.SAND, 260, size * .3);
        props.rubble(x, 1, z, Material.SANDSTONE, 120, size * .3);
        noise(x, 1, z, Sound.ENTITY_GENERIC_EXPLODE, 3, .6);
        noise(x, 1, z, Sound.BLOCK_SAND_BREAK, 4, .5);
    }

    @Override
    void ends(Act before) {
        landed = 0;
        last.clear();
    }

    @Override
    void begins() {
        switch (act) {
            case CLOSE, SLAM -> {
                head(Sound.ENTITY_ELDER_GUARDIAN_HURT_LAND, 2, .6);
                snaps(1.4, .6);
            }
            case TIDE, SHELL, WHIRL -> moans(4, .8);
            default -> {}
        }
    }

    @Override
    void cues() {
        acts();
        steps();
        draws();
        turns(fight.awakened() ? NIGHT : day, FALLS);
    }

    private void acts() {
        int t = fight.at();
        switch (act) {
            case ENTER -> enters(t);
            case CLOSE -> closes(t);
            case SLAM -> slams(t);
            case DASH -> dashes();
            case BURROW -> burrows(t);
            case BUBBLES -> blows(t);
            case TIDE -> tide(t);
            case SHELL -> shell(t);
            case WHIRL -> whirls(t);
            case RAGE -> rages(t);
            case STUN -> stunned(t);
            default -> {}
        }
    }

    /** Six feet, one after the other. */
    private void steps() {
        boolean runs = motion.hurries();
        for (double[] at : motion.trod()) {
            double floor = EmperorMotion.floor(at[1]);
            if (floor < -.5) {
                world.spawnParticle(Particle.SPLASH, props.at(at[0], 0, at[1]), 20, .4, .1, .4, .1);
                noise(at[0], 0, at[1], Sound.ENTITY_GENERIC_SPLASH, .7, .7);
                continue;
            }
            props.rubble(at[0], .1, at[1], Material.SAND, runs ? 12 : 5, .3);
            noise(at[0], 0, at[1], Sound.BLOCK_CORAL_BLOCK_STEP, runs ? 1.8 : 1, .6 + .2 * Math.random());
            if (runs) noise(at[0], 0, at[1], Sound.ENTITY_IRON_GOLEM_STEP, 1.4, .7);
        }
        if (act == Act.WATCH && clock % 53 == 0) snaps(.7, 1);
    }

    // ---------------------------------------------------------------- how he comes

    private void enters(int t) {
        double x = fight.x, z = fight.z;
        if (t == EmperorFight.PEEKS) {
            noise(x, 1, z, Sound.BLOCK_SAND_BREAK, 2, .7);
            noise(x, 1, z, Sound.ENTITY_PUFFER_FISH_BLOW_UP, 2, .6);
        }
        // His eyes find somebody.
        if (t == 22 || t == 31) noise(x, 1, z, Sound.BLOCK_WET_SPONGE_STEP, 3, .5);
        if (t == 41) noise(x, 1, z, Sound.ENTITY_ELDER_GUARDIAN_AMBIENT_LAND, 3, .7);
        if (t >= 48 && t < EmperorFight.BREAKS) {
            props.rubble(x, .2, z, Material.SAND, 10 + (t - 48) * 2, 2.4);
            if (t % 4 == 0) {
                noise(x, 0, z, Sound.BLOCK_SAND_BREAK, 3, .5);
                noise(x, 0, z, Sound.ENTITY_WARDEN_DIG, 2, .5 + .02 * (t - 48));
            }
        }
        int k = t - EmperorFight.BREAKS;
        if (k == 0) bursts(x, z, 11);
        if (k == 13) thump(x, z, 9, 60);
        if (k == 16) {
            moans(5, .7);
            head(Sound.ENTITY_ELDER_GUARDIAN_CURSE, 2, .8);
        }
        if (k == 24 || k == 33) snaps(4, .6);
    }

    // ---------------------------------------------------------------- his claws

    private void closes(int t) {
        int left = fight.impact() - t;
        boolean within = fight.awakened() && landed > 0;
        if (!within && left == 7) {
            head(Sound.ENTITY_PLAYER_ATTACK_SWEEP, 4, .5);
            head(Sound.ITEM_TRIDENT_THROW, 3, .5);
        }
        if (!within && left < 7 && left >= 0)
            for (Part part : List.of(Part.RIGHT, Part.LEFT)) {
                Vector3f at = spot(part);
                props.rubble(at.x, .3, at.z, Material.SAND, 16, .8);
            }
        // With two blows the second one is already on its way when the first has just landed.
        boolean first = fight.awakened() ? fight.drags == 0 && landed == 0 && t < fight.impact() : left == 0;
        if (first) {
            landed++;
            double far = (EmperorFight.NEAR + EmperorFight.FAR) / 2;
            double x = fight.x + far * Math.sin(fight.faces), z = fight.z + far * Math.cos(fight.faces);
            thump(x, z, 5, 40);
            snaps(x, 1, z, 4, .5);
            noise(x, 1, z, Sound.BLOCK_ANVIL_LAND, 1.4, .5);
            for (int i = -4; i <= 4; i++) {
                double way = fight.faces + i * EmperorFight.WIDE / 4;
                props.dust(fight.x + far * Math.sin(way), fight.z + far * Math.cos(way), 2.6);
            }
            if (fight.awakened()) head(Sound.ENTITY_FISHING_BOBBER_RETRIEVE, 3, .5);
            return;
        }
        if (within && left == 0) {
            landed++;
            double x = fight.x + 3 * Math.sin(fight.faces), z = fight.z + 3 * Math.cos(fight.faces);
            thump(x, z, 5, 40);
            snaps(x, 1, z, 4, .6);
        }
        tugs(t);
    }

    private void slams(int t) {
        if (t == fight.impact() - 6) head(Sound.ENTITY_PLAYER_ATTACK_SWEEP, 4, .5);
        if (t == fight.impact())
            for (int claw = -1; claw <= 1; claw += 2) {
                double x = fight.landsX(claw), z = fight.landsZ(claw);
                thump(x, z, 2 * EmperorFight.CRUSHES, fight.open() + 10);
                props.sprays(x, 0, z, 5);
                noise(x, 0, z, Sound.ENTITY_PLAYER_SPLASH_HIGH_SPEED, 2, .6);
            }
        tugs(t);
    }

    /** He pulls at what is stuck in the sand, and in the end it comes out. */
    private void tugs(int t) {
        int since = t - fight.impact(), open = fight.open();
        if (since == open) {
            for (Part part : List.of(Part.RIGHT, Part.LEFT)) {
                Vector3f at = spot(part);
                props.rubble(at.x, .4, at.z, Material.SAND, 40, .8);
            }
            head(Sound.BLOCK_SAND_BREAK, 2, .7);
        } else if (since > open * .3 && since < open && since % 11 == 0) {
            head(Sound.BLOCK_CORAL_BLOCK_HIT, 2, .5);
            head(Sound.ENTITY_ELDER_GUARDIAN_HURT_LAND, 1, .7);
        }
    }

    private void dashes() {
        Dash dash = fight.dash;
        if (dash == null) {
            // Between two runs it is not known yet where the next one goes, but the last one has just ended.
            if (fight.at() == fight.aimed + 1 && landed > 0) stops(false);
            return;
        }
        int now = fight.now();
        if (fight.at() == fight.fixes) {
            head(Sound.BLOCK_SAND_BREAK, 3, .6);
            snaps(1.6, .8);
        }
        if (now == dash.leaves() + 1) {
            landed++;
            head(Sound.ENTITY_RAVAGER_ATTACK, 3, .6);
            head(Sound.ITEM_TRIDENT_RIPTIDE_1, 2, .6);
            props.dust(dash.x(), dash.z(), 4.4);
        }
        if (now > dash.leaves() && now < dash.ends()) {
            double back = 2.6;
            props.rubble(fight.x - back * dash.wayX(), .3, fight.z - back * dash.wayZ(), Material.SAND, 26, 1.4);
            if (now % 3 == 0) props.dust(fight.x - back * dash.wayX(), fight.z - back * dash.wayZ(), 3.2);
        }
        if (now == dash.ends()) stops(true);
        if (now > dash.ends()) tugs(fight.at());
    }

    private void stops(boolean sticks) {
        Vector3f at = spot(DuelFight.arm(fight.side()));
        if (sticks) thump(at.x, at.z, 6, fight.open() + 10);
        else props.dust(at.x, at.z, 4);
        noise(at.x, 0, at.z, Sound.BLOCK_SAND_BREAK, 3, .5);
    }

    // ---------------------------------------------------------------- under the sand

    private void burrows(int t) {
        double x = fight.x, z = fight.z;
        if (t < EmperorFight.DIGS) {
            props.rubble(x, .4, z, Material.SAND, 30, 2.4);
            if (t % 5 == 1) {
                props.dust(x + EmperorProps.some(3), z + EmperorProps.some(3), 4);
                noise(x, 0, z, Sound.BLOCK_SAND_BREAK, 3, .5);
                noise(x, 0, z, Sound.ENTITY_WARDEN_DIG, 2, .7);
            }
            return;
        }
        int left = fight.impact() - t;
        if (left > 0 && left < 26 && left % 6 == 0) {
            noise(x, 0, z, Sound.ENTITY_WARDEN_DIG, 3, 1.2 - .03 * left);
            props.rubble(x, .2, z, Material.SAND, 40, EmperorFight.BURSTS * .6);
        }
        if (left == 0) {
            bursts(x, z, 2 * EmperorFight.BURSTS + 1);
            moans(3, .9);
        }
        if (left == -12) thump(x, z, 7, 40);
        if (left < -20 && t < fight.impact() + fight.open() && t % 16 == 0) head(Sound.ENTITY_RAVAGER_STUNNED, 2, .6);
    }

    private void blows(int t) {
        int k = t - EmperorFight.FIRST;
        if (t == 4) head(Sound.ENTITY_PUFFER_FISH_BLOW_UP, 4, .5);
        if (k < 0 || k % EmperorFight.EACH != 0 || k / EmperorFight.EACH >= EmperorFight.MANY) return;
        head(Sound.ENTITY_LLAMA_SPIT, 3, .5);
        Vector3f mouth = body.point("hips", 0, -4, 16);
        world.spawnParticle(Particle.SPLASH, props.at(mouth.x, mouth.y, mouth.z), 30, .5, .5, .5, .1);
    }

    // ---------------------------------------------------------------- the tide

    private void tide(int t) {
        if (t == 3) {
            thump(fight.x, fight.z, 8, 30);
            head(Sound.ENTITY_BREEZE_JUMP, 4, .5);
        }
        if (t == EmperorFight.GETS_OUT) {
            // The lagoon goes up like a wall.
            for (int i = -1; i <= 1; i++) props.sprays(7 * i, 0, EmperorFight.SEA + 2, 12);
            noise(0, 0, EmperorFight.SEA, Sound.ENTITY_PLAYER_SPLASH_HIGH_SPEED, 5, .5);
            noise(0, 0, EmperorFight.SEA, Sound.ENTITY_GENERIC_EXPLODE, 3, .5);
        }
        for (Wave wave : fight.waves) {
            if (fight.now() == wave.born) moans(3, .7);
            if (fight.now() == wave.leaves) {
                snaps(3, .5);
                props.sprays(0, 0, EmperorFight.SEA + 3, 14);
                noise(0, 1, EmperorFight.SEA, Sound.ITEM_TRIDENT_RIPTIDE_3, 5, .5);
                noise(0, 1, EmperorFight.SEA, Sound.ENTITY_PLAYER_SPLASH_HIGH_SPEED, 5, .5);
            }
        }
        if (fight.going() && t % 12 == 0) noise(motion.x, 0, motion.z, Sound.ENTITY_GENERIC_SPLASH, 2, .5);
    }

    // ---------------------------------------------------------------- the shell

    private void shell(int t) {
        double x = motion.x, z = motion.z;
        if (t == 22) {
            // The lid is on.
            thump(x, z, 8, 60);
            head(Sound.ENTITY_SHULKER_CLOSE, 5, .5);
            head(Sound.BLOCK_ANVIL_LAND, 3, .5);
        }
        if (t == EmperorFight.CLOSES) head(Sound.BLOCK_BELL_RESONATE, 4, .6);
        if (t == fight.covered + 1) {
            noise(x, 0, z, Sound.BLOCK_BUBBLE_COLUMN_UPWARDS_INSIDE, 4, .5);
            head(Sound.ENTITY_ELDER_GUARDIAN_HURT_LAND, 3, 1);
        }
        if (fight.tossed > landed) {
            landed = fight.tossed;
            head(Sound.ENTITY_ELDER_GUARDIAN_HURT_LAND, 4, .8);
            world.spawnParticle(Particle.FLASH, props.at(x, 1, z), 1, 0, 0, 0, 0, Color.fromRGB(DEEP));
        }
        if (fight.lifted != EmperorFight.NEVER && t == fight.lifted + EmperorFight.FLIES) thump(x, z, 9, 40);
        if (fight.covered == EmperorFight.NEVER && t == fight.bumps) thump(x, z, 2 * EmperorFight.BUMPS, 30);
        if (t > EmperorFight.CLOSES && t % 15 == 0 && fight.lifted == EmperorFight.NEVER) {
            noise(x, 0, z, Sound.BLOCK_SAND_STEP, 3, .5);
            noise(x, 0, z, Sound.BLOCK_CORAL_BLOCK_STEP, 2, .5);
        }
        if (t == EmperorFight.TIME) moans(5, .6);
        if (t != fight.impact() || t <= EmperorFight.TIME) return;
        // Nobody has turned him over: everything he has.
        bursts(x, z, 14);
        props.splash("shock", 0, 0, 52, 8, 15, DEEP);
        props.splash("woda_krag", 0, 0, 46, 8, 15, PLAIN);
        snaps(5, .5);
        head(Sound.ENTITY_GENERIC_EXPLODE, 4, .5);
        head(Sound.ENTITY_WARDEN_SONIC_BOOM, 3, .6);
    }

    // ---------------------------------------------------------------- the whirlpool

    private void whirls(int t) {
        if (t == EmperorFight.GETS_THERE) thump(0, EmperorFight.EYE, 9, 60);
        if (t == EmperorFight.SWIRLS - 6) {
            noise(0, 0, EmperorFight.EYE, Sound.ENTITY_PLAYER_SPLASH_HIGH_SPEED, 5, .5);
            noise(0, 0, EmperorFight.EYE, Sound.ITEM_TRIDENT_RIPTIDE_3, 4, .5);
        }
        if (t < EmperorFight.SWIRLS || t >= EmperorFight.OVER) return;
        if (t % 26 == 0) {
            noise(0, 1, EmperorFight.EYE, Sound.BLOCK_BUBBLE_COLUMN_WHIRLPOOL_INSIDE, 5, .6);
            noise(0, 1, EmperorFight.EYE, Sound.ITEM_ELYTRA_FLYING, 1, .5);
        }
        if (t % 31 == 0) snaps(2, .7);
        // His claws plough through the water.
        for (Part part : List.of(Part.RIGHT, Part.LEFT)) {
            Vector3f at = spot(part);
            world.spawnParticle(Particle.SPLASH, props.at(at.x, .4, at.z), 10, .9, .2, .9, .1);
        }
    }

    /** The water draws everybody along who stands in it; whoever runs against it stays where they are. */
    private void draws() {
        boolean flows = fight.current() > 0;
        for (Member m : room.party) {
            Vector here = m.player.getLocation().toVector(), was = last.put(m.player.getUniqueId(), here);
            // Not in a leap: what the water gave somebody in the air would add up.
            if (!flows || was == null || m.fallen != null || clock % 2 != 0 || here.getY() != was.getY()) continue;
            double x = here.getX() - middle.getX(), z = here.getZ() - middle.getZ();
            // Whoever walks goes on walking: only what the water adds to it is new.
            Vector goes = here.subtract(was).setY(0);
            if (goes.length() > .4) goes.normalize().multiply(.4);
            goes.multiply(SLIDES).add(new Vector(fight.flowsX(x, z), 0, fight.flowsZ(x, z)).multiply(DRAWS));
            m.player.setVelocity(goes.setY(m.player.getVelocity().getY()));
        }
    }

    // ---------------------------------------------------------------- when he is beaten for a while, and when he is
    // not

    private void rages(int t) {
        int burst = EmperorFight.BURST;
        if (t < burst && t % 5 == 0) {
            head(Sound.ENTITY_WARDEN_HEARTBEAT, 4, .6 + .02 * t);
            props.rubble(fight.x, .3, fight.z, Material.SAND, 30, 2.4);
            Vector3f heart = spot(Part.HEAD);
            props.puff(
                    props.at(heart.x, heart.y + 1, heart.z), "woda_blask", PLAIN, 4 + t * .2, 4 + t * .2, 2, 7, false);
        }
        if (t != burst) return;
        body.rage();
        room.secondPhase();
        Vector3f heart = spot(Part.HEAD);
        props.puff(props.at(heart.x, heart.y + 1, heart.z), "woda_blask", PLAIN, 18, 18, 3, 11, false);
        world.spawnParticle(Particle.FLASH, props.at(heart.x, 3, heart.z), 1, 0, 0, 0, 0, Color.fromRGB(DEEP));
        props.splash("shock", fight.x, fight.z, 36, 8, 14, DEEP);
        props.splash("woda_krag", fight.x, fight.z, 28, 7, 14, PLAIN);
        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4, far = 6;
            props.puff(
                    props.at(fight.x + far * Math.sin(angle), 0, fight.z + far * Math.cos(angle)),
                    "glebiny_nur",
                    PLAIN,
                    3,
                    5,
                    3,
                    12 + i % 3,
                    true);
        }
        moans(5, .6);
        head(Sound.ENTITY_ELDER_GUARDIAN_CURSE, 3, .6);
        head(Sound.ENTITY_GENERIC_EXPLODE, 3, .7);
        snaps(4, .5);
    }

    private void stunned(int t) {
        if (fight.flipped) {
            if (t == 1) moans(4, 1.1);
            if (t == EmperorMotion.TURNED) thump(fight.x, fight.z, 11, 80);
            if (t > EmperorMotion.TURNED && t < fight.length() - 20 && t % 13 == 0) {
                head(Sound.BLOCK_CORAL_BLOCK_STEP, 3, .6);
                head(Sound.ENTITY_RAVAGER_STUNNED, 1.6, .8);
            }
            if (t == fight.length() - 4) thump(fight.x, fight.z, 7, 40);
            return;
        }
        if (t == 1) head(Sound.ENTITY_RAVAGER_STUNNED, 4, .6);
        if (t == 9) thump(fight.x, fight.z, 6, 50);
        if (t > 20 && t % 28 == 0) head(Sound.ENTITY_ELDER_GUARDIAN_AMBIENT_LAND, 2, .6);
    }

    // ---------------------------------------------------------------- his end

    @Override
    void dies() {
        moans(5, .6);
        head(Sound.ENTITY_ELDER_GUARDIAN_CURSE, 2, .5);
    }

    @Override
    void dying() {
        double x = motion.x, z = motion.z;
        if (dead == EmperorMotion.DROPS + 2) {
            thump(x, z, 11, 90);
            noise(x, 1, z, Sound.ENTITY_RAVAGER_DEATH, 3, .5);
        }
        double[] crown = motion.stays();
        int rolls = dead - EmperorMotion.DROPS - 4;
        if (rolls == 6 || rolls == 11 || rolls == 15)
            noise(crown[0], 0, crown[1], Sound.BLOCK_ANVIL_LAND, 1.4 - .06 * rolls, 1.2 + .02 * rolls);
        fetched();
        // Only the crown is left, and in the end not even that.
        int left = EmperorMotion.ENDS - dead;
        if (dead > motion.washed() + 6 && left > 6 && dead % 5 == 0) {
            world.spawnParticle(Particle.WAX_ON, props.at(crown[0], 1.4, crown[1]), 6, .8, .8, .8, 0);
            noise(crown[0], 1, crown[1], Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1.4, 1.2 + .02 * (dead % 30));
        }
        if (left == 6) {
            body.hide("crown");
            props.puff(props.at(crown[0], 1.2, crown[1]), "swiatlo_blysk", PLAIN, 5, 5, 2, 8, false);
            world.spawnParticle(
                    Particle.FLASH, props.at(crown[0], 1.2, crown[1]), 1, 0, 0, 0, 0, Color.fromRGB(RigBoss.OPEN));
            noise(crown[0], 1, crown[1], Sound.ENTITY_PLAYER_LEVELUP, 1.4, 1.4);
            noise(crown[0], 1, crown[1], Sound.BLOCK_AMETHYST_CLUSTER_BREAK, 3, 1);
        }
        turns(day, FALLS);
        props.mourns();
    }

    /** The last wave comes for him, and it does not come back. */
    private void fetched() {
        int since = dead - EmperorMotion.FETCHED;
        if (since < 0) return;
        double along = EmperorMotion.FROM + EmperorMotion.FAST * since;
        double goal = EmperorMotion.FROM + EmperorMotion.FAST * (motion.washed() - EmperorMotion.FETCHED) + 5;
        if (since == 0) noise(0, 1, EmperorFight.SEA, Sound.ITEM_TRIDENT_RIPTIDE_3, 5, .5);
        if (along < goal + EmperorMotion.FAST)
            props.fetches(along, along + 4 * EmperorMotion.FAST, since == 0, along >= goal);
        int washed = dead - (int) motion.washed();
        if (washed == 0) {
            for (int i = -1; i <= 1; i++) props.sprays(motion.x + 4 * i, 0, motion.z, 9);
            noise(motion.x, 1, motion.z, Sound.ENTITY_PLAYER_SPLASH_HIGH_SPEED, 5, .5);
        }
        if (washed > 0 && motion.y > -6 && washed % 2 == 0) {
            // The water that carries him out.
            props.splash("woda_mokro", motion.x + EmperorProps.some(4), motion.z + 2, 7, 2, 26, PLAIN);
            world.spawnParticle(Particle.SPLASH, props.at(motion.x, .6, motion.z), 60, 3.4, .3, 2.4, .1);
            if (washed % 12 == 0) noise(motion.x, 0, motion.z, Sound.ENTITY_GENERIC_SPLASH, 3, .5);
        }
    }

    /** All models of this fight, for the check of the resource pack. */
    static List<String> models() {
        List<String> out = new ArrayList<>(LOOK.models());
        for (String prop : EmperorProps.MODELS) out.add("legendy/bay_" + prop);
        return out;
    }
}
