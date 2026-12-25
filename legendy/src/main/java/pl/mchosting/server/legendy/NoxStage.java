package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.NoxFight.CLIMBS;
import static pl.mchosting.server.legendy.NoxFight.COLUMN;
import static pl.mchosting.server.legendy.NoxFight.CROUCHES;
import static pl.mchosting.server.legendy.NoxFight.CUTS;
import static pl.mchosting.server.legendy.NoxFight.FALLS;
import static pl.mchosting.server.legendy.NoxFight.FLIES;
import static pl.mchosting.server.legendy.NoxFight.GROWS;
import static pl.mchosting.server.legendy.NoxFight.GUARDS;
import static pl.mchosting.server.legendy.NoxFight.HEATS;
import static pl.mchosting.server.legendy.NoxFight.HIGH;
import static pl.mchosting.server.legendy.NoxFight.LANDS;
import static pl.mchosting.server.legendy.NoxFight.LOWERS;
import static pl.mchosting.server.legendy.NoxFight.OPENS;
import static pl.mchosting.server.legendy.NoxFight.RISES;
import static pl.mchosting.server.legendy.NoxFight.SINKS;
import static pl.mchosting.server.legendy.NoxFight.STANDS_AT;
import static pl.mchosting.server.legendy.NoxFight.TIME;
import static pl.mchosting.server.legendy.NoxFight.WAXES;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.boss.BarColor;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.DuelBody.Solid;
import pl.mchosting.server.legendy.DuelFight.Part;
import pl.mchosting.server.legendy.DuelFight.Prey;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.NoxFight.Act;
import pl.mchosting.server.legendy.NoxFight.Board;
import pl.mchosting.server.legendy.NoxFight.Column;
import pl.mchosting.server.legendy.NoxFight.Cut;
import pl.mchosting.server.legendy.NoxFight.Hearth;
import pl.mchosting.server.legendy.NoxFight.Knife;
import pl.mchosting.server.legendy.NoxFight.Lane;
import pl.mchosting.server.legendy.NoxFight.Sickle;
import pl.mchosting.server.legendy.NoxFight.Star;
import pl.mchosting.server.legendy.rig.Rig;

/**
 * The fight with Nox in the {@link Lair#RUINS} of a temple among the stars as the party lives through it: the moon that
 * covers the sun when he comes, his shadow behind everybody's back, the dark and the one star in it, the eye in the sky,
 * and the small shadow that is left of him in the end. The models and the table of his bones are made by
 * {@code resourcepack/legendy_eclipse.py}.
 */
final class NoxStage extends DuelStage<Act, NoxFight, NoxMotion, NoxProps> {
    static final String KEY = "eclipse";

    private static final DuelBody.Look LOOK = new DuelBody.Look(
            KEY,
            "",
            List.of(),
            Map.of(
                    Part.HEAD,
                            List.of("head", "peak", "chest", "spine", "hips", "front_r", "front_l", "side_r", "side_l"),
                    Part.RIGHT, List.of(),
                    Part.LEFT, List.of()));

    /** The hours of the day before he comes and after he is gone, and how fast it becomes night and day again. */
    private static final long NOON = 6000, NIGHT = 18000, FAST = 300, DAWNS = 210;
    /** The ticks of the entrance in which the shadows leave everybody, and in which the moon sets out and is there. */
    private static final int LEAVE = 16, MOVES = 8, COVERS = 50;
    /** How far around his middle he is hit, and how tall he is. */
    private static final double REACH = 1.6, TALL = 6;
    /** Half the width of his robe and of his chest, and of his fists and elbows. */
    private static final double ROBE = 1.15, BROAD = 1.25, FIST = .7, ELBOW = .8;
    /** How wide the shadow is that he stands in, and that of one who only slides along. */
    private static final double POOL = 4.4, SLIDES = 2.6;
    /** The notes of his star, one for every cut, and of the braziers. */
    private static final double[] NOTES = {.749, .891, 1, 1.122, 1.498};
    /** What the little shadow hears on its way home. */
    private static final double[] HOMEWARD = {1, 1.26, 1.498, 2};

    /** What was there a tick ago: a blow is seen and heard when it lands, and then the fight has already let go of it. */
    private Cut cut;

    private Board board;
    private int closes, cuts, flight, look, lit;
    private Lane leap;
    private final boolean[] bears = new boolean[8];
    /** The star in the dark, and the dashes that were marked. */
    private double[] star = new double[2];

    private List<Lane> dashes = List.of();
    /** Whether everybody is in the dark. */
    private boolean dark;

    /** @param first the word of the feat he shows as soon as he has come, or null (tests) */
    NoxStage(Expedition room, String first) {
        this(room, RigBoss.load(KEY), fight(room.battle, first));
    }

    private NoxStage(Expedition room, Rig rig, NoxFight fight) {
        super(room, fight, rig, new NoxMotion(rig, fight), LOOK, new NoxProps(room.center(), fight));
        whole(REACH, TALL);
        turns(NOON, Long.MAX_VALUE / 2);
        props.sky.covers(0);
    }

    private static NoxFight fight(Battle battle, String first) {
        NoxFight fight = new NoxFight(
                ThreadLocalRandom.current(), (double) battle.threshold() / battle.maxEnemy(), battle.awakened);
        if (first != null) fight.next(first);
        return fight;
    }

    // ---------------------------------------------------------------- his body

    @Override
    boolean gone() {
        return fight.hidden() || motion.size < .1;
    }

    @Override
    Vector3f spot(Part part) {
        Vector3f hips = body.point("hips", 0, 0, 0);
        return new Vector3f(hips.x, (float) (motion.y + TALL / 2), hips.z);
    }

    @Override
    List<Solid> solids() {
        List<Solid> out = new ArrayList<>();
        for (Column column : fight.columns)
            if (column.stands(fight.now())) out.add(Solid.round(column.x, column.z, COLUMN + .15));
        props.faces.solids(out);
        if (gone() || motion.y < -2.5 || motion.y > 3) return out;
        Vector3f robe = body.point("hips", 0, -8, 0), chest = body.point("chest", 0, 0, 0);
        out.add(new Solid(robe, ROBE, chest, BROAD));
        if (motion.hurries()) return out;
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
        int t = fight.at(), now = fight.now();
        return motion.hurries()
                || switch (act) {
                    case BACKSTAB, KNIVES, BOARD, DARKNESS -> near(t, fight.impact());
                    case SICKLES ->
                        fight.sickles.stream().anyMatch(sickle -> sickle.who == 0 && near(now, sickle.born));
                    case STAR ->
                        near(t, fight.impact())
                                || fight.star != null && now >= fight.star.first() - 3 && now <= fight.star.ends();
                    case BRAZIERS -> fight.crouches() >= CROUCHES - 5 || near(t, fight.impact());
                    case EYE -> t < CLIMBS + 2;
                    case RAGE -> near(t, NoxFight.BURST + 4);
                    case STUN -> t < 14;
                    default -> false;
                };
    }

    @Override
    void moved() {
        props.pool(motion.x, motion.z, pooled());
        props.faces.follow(motion);
        if (act == Act.BRAZIERS && fight.at() >= GUARDS && fight.at() < TIME) wakes();
    }

    /** How wide the shadow under him is now. */
    private double pooled() {
        int t = fight.at();
        if (motion.aloft()) return 0;
        return switch (act) {
            case ENTER -> t < LEAVE + 20 ? 0 : POOL + 1.6 * Math.clamp((STANDS_AT - t) / 20.0, 0, 1);
            case BACKSTAB -> fight.cuts > 0 ? 0 : fight.hidden() && fight.cut == null ? SLIDES : POOL;
            case STAR -> {
                Star drawn = fight.star;
                if (fight.hidden()) yield t >= fight.back() - GROWS - 4 ? POOL : 0;
                // He flies along the cuts.
                yield drawn != null && fight.now() >= drawn.first() && fight.now() < drawn.ends() - 3 ? 0 : POOL;
            }
            case BRAZIERS -> t < TIME ? POOL : POOL + 5 * Math.clamp((t - TIME) / 26.0, 0, 1);
            default -> fight.hidden() && t < fight.back() - GROWS - 4 ? 0 : POOL;
        };
    }

    /** What looks out of the floor leaves a wake behind it. */
    private void wakes() {
        double sin = Math.sin(motion.yaw), cos = Math.cos(motion.yaw);
        if (clock % 2 == 0)
            world.spawnParticle(
                    Particle.REVERSE_PORTAL,
                    props.at(motion.x - 1.2 * sin, .3, motion.z - 1.2 * cos),
                    5,
                    .7,
                    .15,
                    .7,
                    .02);
        if (clock % 5 == 0)
            world.spawnParticle(
                    Particle.LARGE_SMOKE, props.at(motion.x - 1.6 * sin, .2, motion.z - 1.6 * cos), 2, .5, .05, .5, 0);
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
        world.spawnParticle(Particle.REVERSE_PORTAL, spot, 14, .3, .3, .3, .05);
        world.playSound(spot, Sound.ENTITY_VEX_HURT, 1, .5f);
    }

    @Override
    void frozen() {
        world.spawnParticle(Particle.SNOWFLAKE, face().add(0, 3, 0), 24, 1.2, 1.6, 1.2, .02);
    }

    @Override
    Sound hurt() {
        return act == Act.EYE ? Sound.ENTITY_PLAYER_HURT_ON_FIRE : Sound.ENTITY_PLAYER_HURT;
    }

    @Override
    BarColor color() {
        return switch (act) {
            case DARKNESS -> BarColor.WHITE;
            case BRAZIERS, STUN -> BarColor.YELLOW;
            case EYE -> BarColor.PURPLE;
            default -> null;
        };
    }

    // ---------------------------------------------------------------- what is seen and heard

    /** A voice that is nowhere: a whisper, or a cry when it is loud. */
    private void whispers(double volume, double pitch) {
        head(Sound.ENTITY_VEX_AMBIENT, volume, .5 * pitch);
        head(Sound.ENTITY_ILLUSIONER_AMBIENT, volume, .6 * pitch);
    }

    private void cries(double volume, double pitch) {
        head(Sound.ENTITY_PHANTOM_DEATH, volume, .6 * pitch);
        head(Sound.ENTITY_VEX_CHARGE, volume, .5 * pitch);
        head(Sound.ENTITY_ENDERMAN_SCREAM, volume * .6, .5 * pitch);
    }

    private void laughs(double x, double z, double volume) {
        noise(x, 2, z, Sound.ENTITY_WITCH_CELEBRATE, volume, .5);
        noise(x, 2, z, Sound.ENTITY_ILLUSIONER_AMBIENT, volume, .5);
    }

    /** He goes into the floor, or comes out of it. */
    private void sinks(double x, double z, boolean out) {
        props.smokes(x, .6, z, 26, .9);
        props.splash("cien_krag", x, z, 6, 6, 13, NoxProps.PLAIN);
        noise(x, .5, z, Sound.ENTITY_ENDERMAN_TELEPORT, 1.6, out ? .75 : .5);
        noise(x, .5, z, Sound.PARTICLE_SOUL_ESCAPE, 4, out ? .9 : .6);
    }

    private void sweeps(double x, double z, double volume, double pitch) {
        noise(x, 2, z, Sound.ENTITY_PLAYER_ATTACK_SWEEP, volume, pitch);
        noise(x, 2, z, Sound.ITEM_TRIDENT_THROW, volume * .7, pitch * 1.1);
    }

    private void chimes(double x, double y, double z, double volume, double pitch) {
        noise(x, y, z, Sound.BLOCK_NOTE_BLOCK_CHIME, volume, pitch);
        noise(x, y, z, Sound.BLOCK_AMETHYST_BLOCK_CHIME, volume, pitch);
    }

    private void thump(double x, double z) {
        noise(x, 0, z, Sound.ITEM_MACE_SMASH_GROUND_HEAVY, 3, .7);
        noise(x, 0, z, Sound.BLOCK_DEEPSLATE_BREAK, 3, .6);
    }

    @Override
    void ends(Act before) {
        props.stars(false, null);
        if (before == Act.DARKNESS) lights();
    }

    @Override
    void begins() {
        cuts = 0;
        look = 0;
        flight = -1;
        leap = null;
        board = null;
        dashes = List.of();
        Arrays.fill(bears, false);
        switch (act) {
            case BACKSTAB, STAR -> whispers(1.6, 1);
            case KNIVES, SICKLES -> head(Sound.ITEM_TRIDENT_RETURN, 1.6, .6);
            case BOARD -> whispers(3, .8);
            case DARKNESS, EYE -> cries(3, .9);
            case BRAZIERS -> laughs(motion.x, motion.z, 4);
            default -> {}
        }
    }

    @Override
    void cues() {
        int t = fight.at();
        double moon = act == Act.ENTER ? (t - MOVES) / (double) (COVERS - MOVES) : 1;
        props.sky.covers(Math.clamp(moon, 0, 1));
        if (act != Act.ENTER || t > MOVES) turns(NIGHT, FAST);
        acts(t);
    }

    private void acts(int t) {
        // His last blow may still be on its way when he does something else already.
        blades();
        switch (act) {
            case ENTER -> enters(t);
            case WATCH -> {
                if (clock % 61 == 0) whispers(1, .9);
            }
            case BACKSTAB -> stabs(t);
            case KNIVES -> juggles(t);
            case SICKLES -> {}
            case STAR -> draws(t);
            case BOARD -> plays(t);
            case DARKNESS -> darkens(t);
            case BRAZIERS -> prowls(t);
            case EYE -> stares(t);
            case RAGE -> rages(t);
            case STUN -> stunned(t);
        }
    }

    // ---------------------------------------------------------------- how he comes

    private void enters(int t) {
        props.gathers(NoxProps.soft((t - LEAVE) / 30.0), NoxProps.soft(t / 14.0));
        if (t == MOVES) noise(0, 12, -20, Sound.BLOCK_BELL_RESONATE, 5, .5);
        if (t == LEAVE) {
            whispers(3, .8);
            noise(0, 1, 0, Sound.PARTICLE_SOUL_ESCAPE, 5, .5);
        }
        if (t == COVERS) {
            // The last light of the sun looks out beside the moon.
            props.sky.flashes();
            noise(0, 14, -20, Sound.BLOCK_BEACON_DEACTIVATE, 5, .5);
            noise(0, 14, -20, Sound.ENTITY_WARDEN_SONIC_CHARGE, 5, .5);
        }
        if (t > LEAVE + 20 && t < STANDS_AT && t % 4 == 0) props.smokes(motion.x, .3, motion.z, 5, 1.4);
        if (t >= RISES - 20 && t < STANDS_AT && (t - RISES) % 12 == 0) head(Sound.ENTITY_WARDEN_HEARTBEAT, 4, .7);
        if (t == RISES + 6) whispers(4, .7);
        if (t != STANDS_AT + 3) return;
        sweeps(motion.x, motion.z, 4, .6);
        head(Sound.ITEM_TRIDENT_RETURN, 3, .7);
        cries(4, .8);
        props.bursts(motion.x, motion.z, 6);
        props.splash("shock", motion.x, motion.z, 20, 7, 12, NoxProps.VIOLET);
    }

    // ---------------------------------------------------------------- his blades

    private void stabs(int t) {
        if (t == SINKS - 2) sinks(motion.x, motion.z, false);
        if (fight.stalker() >= 0 && t >= fight.slides() && t % 4 == 0) {
            // One hears where it slides to: behind one's own back.
            noise(fight.shadeX, .2, fight.shadeZ, Sound.PARTICLE_SOUL_ESCAPE, 3, .6);
            noise(fight.shadeX, .2, fight.shadeZ, Sound.BLOCK_SCULK_STEP, 1.6, .6);
        }
    }

    /** The cuts, the sickles and all that lands: what he has thrown goes on also when he is busy with the next thing. */
    private void blades() {
        int now = fight.now();
        if (fight.cut != null && fight.cut != cut) {
            cut = fight.cut;
            noise(cut.x(), 1, cut.z(), Sound.ENTITY_ILLUSIONER_MIRROR_MOVE, 3, .6);
            noise(cut.x(), 1, cut.z(), Sound.ITEM_TRIDENT_RETURN, 2, .8);
            props.smokes(cut.x(), .4, cut.z(), 12, .6);
        }
        if (cut != null && now == cut.hit() - 3) sweeps(cut.x(), cut.z(), 4, .6);
        if (cut != null && now == cut.hit()) {
            props.cuts(cut);
            double x = cut.x() + 3 * Math.sin(cut.way()), z = cut.z() + 3 * Math.cos(cut.way());
            noise(x, 0, z, Sound.ITEM_MACE_SMASH_GROUND, 3, .8);
            noise(x, 1, z, Sound.ENTITY_EVOKER_FANGS_ATTACK, 3, .5);
        }
        for (Sickle sickle : fight.sickles) {
            double along = sickle.along(now), x = sickle.x + along * Math.sin(sickle.way);
            double z = sickle.z + along * Math.cos(sickle.way);
            if (now == sickle.born - WAXES + 1) noise(x, 1, z, Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 4, .8);
            if (now == sickle.born) {
                sweeps(x, z, 4, .5);
                noise(x, 1, z, Sound.ITEM_TRIDENT_RIPTIDE_1, 2, .8);
            }
            if (now > sickle.born && now % 5 == 0 && Lair.RUINS.inside(x, z))
                noise(x, .5, z, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 2, .7);
        }
    }

    private void juggles(int t) {
        if (fight.knives.isEmpty()) return;
        int into = t - fight.impact();
        if (flight != fight.flight && fight.impact() > t) {
            flight = fight.flight;
            // They come out of his sleeves, or tremble because he calls them.
            head(flight == 1 ? Sound.ITEM_TRIDENT_RETURN : Sound.ITEM_ARMOR_EQUIP_CHAIN, 3, flight == 1 ? .5 : 1.4);
            if (flight == 1)
                for (Knife knife : fight.knives)
                    noise(knife.lane().x(), .5, knife.lane().z(), Sound.BLOCK_CHAIN_STEP, 2, 1.6);
        }
        if (into == -3) sweeps(motion.x, motion.z, 4, flight == 1 ? .8 : 1.1);
        if (into == FLIES - 3)
            for (int i = 0; i < fight.knives.size(); i += 2) {
                Lane lane = fight.knives.get(i).lane();
                noise(lane.x(lane.reach()), .5, lane.z(lane.reach()), Sound.ITEM_TRIDENT_HIT_GROUND, 2, 1.2);
            }
        if (fight.flight == 1 && t == fight.throwing() - 8) sinks(motion.x, motion.z, false);
        if (fight.flight == 1 && t == fight.throwing() + 6) sinks(motion.x, motion.z, true);
    }

    private void draws(int t) {
        if (t == SINKS - 2) sinks(motion.x, motion.z, false);
        Star drawn = fight.star;
        if (drawn == null) return;
        int now = fight.now(), done = now - drawn.first();
        if (drawn.who() == 0 && done == -14) sinks(motion.x, motion.z, true);
        if (done == -26) noise(drawn.x(), 1, drawn.z(), Sound.ENTITY_ILLUSIONER_PREPARE_MIRROR, 3, .8);
        if (done >= 0 && done % drawn.every() == 0 && done / drawn.every() < CUTS) {
            Lane lane = drawn.lane(done / drawn.every());
            double x = lane.x(lane.reach() / 2), z = lane.z(lane.reach() / 2);
            sweeps(x, z, 4, .7 + .1 * done / drawn.every());
            chimes(x, 1, z, 3, NOTES[done / drawn.every()]);
        }
        if (now == drawn.ends()) noise(drawn.x(), 1, drawn.z(), Sound.BLOCK_BELL_RESONATE, 3, .8);
        if (t == fight.impact() - 7) sweeps(motion.x, motion.z, 4, .5);
        if (t != fight.impact()) return;
        props.drops(drawn.x(), drawn.z());
        thump(drawn.x(), drawn.z());
        noise(drawn.x(), 1, drawn.z(), Sound.ENTITY_GENERIC_EXPLODE, 2.4, .8);
    }

    private void plays(int t) {
        if (board != null && t == closes) {
            props.closes(board);
            noise(0, 0, 0, Sound.BLOCK_RESPAWN_ANCHOR_DEPLETE, 4, .6);
            noise(0, 0, 0, Sound.ENTITY_EVOKER_FANGS_ATTACK, 4, .5);
            noise(0, 0, 0, Sound.ENTITY_ENDER_EYE_DEATH, 4, .5);
        }
        if (fight.board != board) {
            board = fight.board;
            if (board != null) noise(0, 1, 0, Sound.BLOCK_PISTON_CONTRACT, 3, .5);
        }
        closes = fight.impact();
        if (board != null && t == closes - 4) sweeps(motion.x, motion.z, 3, .5);
        if (fight.weary() == t) whispers(2, .7);
    }

    // ---------------------------------------------------------------- the darkness

    private void darkens(int t) {
        if (t == 15) {
            head(Sound.BLOCK_BEACON_DEACTIVATE, 5, .5);
            head(Sound.BLOCK_CANDLE_EXTINGUISH, 5, .5);
            props.bursts(motion.x, motion.z, 5);
        }
        if (t < 15) return;
        if (t > fight.ends()) {
            lights();
            return;
        }
        for (int i = 0; i < room.party.size(); i++) {
            Player player = room.party.get(i).player;
            if (!dark || t % 20 == 0)
                player.addPotionEffect(new PotionEffect(PotionEffectType.DARKNESS, 60, 0, false, false, false));
            // Whoever is out of the light hears his own heart.
            Prey prey = fight.party.get(i);
            if (fight.bites() && !fight.shines(prey.x(), prey.z()) && t % 9 == 0)
                player.playSound(player.getLocation(), Sound.ENTITY_WARDEN_HEARTBEAT, 2, 1.2f);
            if (fight.bitten[i] != fight.now()) continue;
            props.bites(prey);
            noise(prey.x(), 1, prey.z(), Sound.ENTITY_PHANTOM_BITE, 2, .6);
            noise(prey.x(), 1, prey.z(), Sound.ENTITY_PLAYER_ATTACK_SWEEP, 2, .6);
        }
        dark = true;
        star = fight.shine(0);
        if (t == FALLS) noise(star[0], 14, star[1], Sound.ENTITY_FIREWORK_ROCKET_LAUNCH, 3, .6);
        if (t == LOWERS) {
            noise(star[0], 3, star[1], Sound.BLOCK_BELL_USE, 4, 1.5);
            noise(star[0], 3, star[1], Sound.BLOCK_BEACON_ACTIVATE, 3, 1.6);
        }
        if (t > LOWERS && t % 22 == 0) chimes(star[0], 3, star[1], 1.6, NOTES[t / 22 % CUTS]);
        rushes(t);
        if (t != fight.ends()) return;
        // Nobody has kept it alive.
        props.flashes(star[0], star[1], false);
        noise(star[0], 3, star[1], Sound.BLOCK_BEACON_DEACTIVATE, 5, .6);
        noise(star[0], 2, star[1], Sound.ENTITY_GENERIC_EXPLODE, 4, .5);
        laughs(star[0], star[1], 4);
    }

    /** What dashes through the light, and the eyes that tell from where. */
    private void rushes(int t) {
        if (!dashes.equals(fight.dashes)) {
            dashes = List.copyOf(fight.dashes);
            for (Lane dash : dashes) {
                noise(dash.x(), 2, dash.z(), Sound.ENTITY_VEX_CHARGE, 3, .5);
                noise(dash.x(), 2, dash.z(), Sound.ENTITY_ENDERMAN_STARE, 1.4, .6);
            }
        }
        if (dashes.isEmpty() || t != fight.impact() - 4) return;
        for (Lane dash : dashes) {
            sweeps(dash.x(), dash.z(), 4, .6);
            noise(dash.x(), 2, dash.z(), Sound.ENTITY_PHANTOM_SWOOP, 4, .7);
            props.streaks(dash);
        }
    }

    /** One can see again. */
    private void lights() {
        if (!dark) return;
        dark = false;
        for (Member m : room.party) m.player.removePotionEffect(PotionEffectType.DARKNESS);
    }

    // ---------------------------------------------------------------- the braziers

    private void prowls(int t) {
        if (t == GUARDS - 14) sinks(motion.x, motion.z, false);
        if (t == GUARDS - 12) {
            noise(0, 1, 0, Sound.ITEM_FIRECHARGE_USE, 4, .7);
            noise(0, 1, 0, Sound.BLOCK_BEACON_ACTIVATE, 3, 1.4);
            for (Hearth hearth : fight.hearths) noise(hearth.x, 3, hearth.z, Sound.BLOCK_CANDLE_EXTINGUISH, 3, .6);
        }
        if (t < GUARDS) return;
        flames();
        if (t >= TIME) {
            dooms(t);
            return;
        }
        if (fight.lane != null && fight.lane != leap) {
            cries(2, 1.2);
            noise(motion.x, 0, motion.z, Sound.ENTITY_PHANTOM_FLAP, 3, .6);
        }
        leap = fight.lane;
        if (fight.crouches() == CROUCHES - 3) {
            sweeps(motion.x, motion.z, 4, .6);
            noise(motion.x, 1, motion.z, Sound.ENTITY_PHANTOM_SWOOP, 4, .8);
            props.smokes(motion.x, .6, motion.z, 20, .8);
        }
        // The nearer it is, the faster beats the heart.
        double near = fight.party.stream()
                .filter(Prey::up)
                .mapToDouble(prey -> Math.hypot(prey.x() - motion.x, prey.z() - motion.z))
                .min()
                .orElse(20);
        int beats = near < 5 ? 9 : near < 10 ? 15 : 24;
        if (t % beats == 0) noise(motion.x, 1, motion.z, Sound.ENTITY_WARDEN_HEARTBEAT, 2.4, .9);
        if (t % 47 == 0) noise(motion.x, 1, motion.z, Sound.ENTITY_VEX_AMBIENT, 2, .5);
    }

    /** Somebody takes a flame, brings it to a brazier or loses it. */
    private void flames() {
        int now = fight.lit();
        for (Hearth hearth : fight.hearths) {
            if (hearth.lit != fight.now()) continue;
            noise(hearth.x, 3, hearth.z, Sound.ITEM_FIRECHARGE_USE, 4, .6);
            noise(hearth.x, 3, hearth.z, Sound.BLOCK_RESPAWN_ANCHOR_CHARGE, 3, .8);
            for (int i = 0; i <= now; i++) chimes(hearth.x, 3, hearth.z, 2.4, NOTES[i]);
            noise(motion.x, 1, motion.z, Sound.ENTITY_PHANTOM_HURT, 4, .5);
        }
        for (int i = 0; i < room.party.size(); i++) {
            boolean had = bears[i];
            bears[i] = fight.bears[i];
            if (had == bears[i]) continue;
            Prey prey = fight.party.get(i);
            if (bears[i]) {
                noise(prey.x(), 2, prey.z(), Sound.ITEM_FIRECHARGE_USE, 1.6, 1.3);
                chimes(prey.x(), 2, prey.z(), 1.6, 1.498);
            } else if (now == lit) {
                props.snuffs(prey);
                noise(prey.x(), 2, prey.z(), Sound.BLOCK_FIRE_EXTINGUISH, 2, .8);
                laughs(motion.x, motion.z, 3);
            }
        }
        lit = now;
    }

    /** Nobody has lit them all: all of the night is his. */
    private void dooms(int t) {
        if (t == TIME) {
            cries(5, .7);
            noise(0, 2, 0, Sound.ENTITY_WARDEN_SONIC_CHARGE, 5, .6);
        }
        if (t < fight.impact() && t % 3 == 0) props.smokes(motion.x, 1, motion.z, 14, 2);
        if (t != fight.impact()) return;
        for (int i = 0; i < 19; i++) {
            double way = i * 2.4, far = 4.2 * Math.sqrt(i);
            props.puff(
                    props.at(far * Math.sin(way), 0, far * Math.cos(way)),
                    "cien_zaslona",
                    NoxProps.PLAIN,
                    5,
                    5.5,
                    4,
                    14,
                    true);
        }
        props.splash("shock", motion.x, motion.z, 42, 8, 13, NoxProps.VIOLET);
        noise(0, 2, 0, Sound.ENTITY_GENERIC_EXPLODE, 5, .5);
        laughs(0, 0, 5);
    }

    // ---------------------------------------------------------------- the eye of the night

    private void stares(int t) {
        if (t == 5) {
            sweeps(motion.x, motion.z, 4, .5);
            noise(motion.x, 2, motion.z, Sound.ENTITY_BREEZE_JUMP, 3, .5);
            props.bursts(motion.x, motion.z, 5);
        }
        if (t == CLIMBS) {
            props.sky.flashes();
            noise(0, HIGH, -20, Sound.BLOCK_END_PORTAL_FRAME_FILL, 5, .5);
        }
        if (t == LANDS) for (Column column : fight.columns) thump(column.x, column.z);
        if (t > LANDS) pillars();
        if (fight.stares()) {
            glares(t);
            return;
        }
        int since = fight.since();
        double x = .6 * fight.eyeX(), z = .6 * fight.eyeZ();
        if (since == 1) {
            noise(x, 14, z, Sound.ENTITY_ELDER_GUARDIAN_AMBIENT, 5, .5);
            noise(x, 14, z, Sound.BLOCK_END_PORTAL_FRAME_FILL, 5, .6);
        }
        if (since == OPENS) noise(fight.aimX, 1, fight.aimZ, Sound.ENTITY_GUARDIAN_ATTACK, 3, .9);
        if (since == HEATS) {
            noise(fight.aimX, 1, fight.aimZ, Sound.BLOCK_BEACON_POWER_SELECT, 3, .7);
            noise(fight.aimX, 1, fight.aimZ, Sound.ITEM_FIRECHARGE_USE, 3, .5);
        }
        if (fight.hot() && since % 7 == 0) noise(fight.aimX, .5, fight.aimZ, Sound.BLOCK_FIRE_EXTINGUISH, .7, .5);
        if (fight.hot() && since % 24 == 0) noise(fight.aimX, 1, fight.aimZ, Sound.BLOCK_BEACON_AMBIENT, 3, 1.6);
    }

    private void pillars() {
        int now = fight.now();
        for (Column column : fight.columns) {
            if (column.split == now) {
                noise(column.x, 2, column.z, Sound.BLOCK_DEEPSLATE_BREAK, 4, .5);
                noise(column.x, 2, column.z, Sound.ITEM_FIRECHARGE_USE, 3, .6);
            }
            int since = now - column.split;
            if (column.split >= 0 && now < column.bursts && since % 4 == 2)
                noise(column.x, 2, column.z, Sound.BLOCK_DEEPSLATE_HIT, 4, .6 + .03 * since);
            if (column.bursts != now) continue;
            noise(column.x, 2, column.z, Sound.ENTITY_GENERIC_EXPLODE, 4, .8);
            noise(column.x, 2, column.z, Sound.BLOCK_GLASS_BREAK, 4, .6);
            noise(.6 * fight.eyeX(), 14, .6 * fight.eyeZ(), Sound.ENTITY_ELDER_GUARDIAN_HURT, 5, .6);
        }
    }

    /** It has not been blinded often enough, and burns everything. */
    private void glares(int t) {
        if (look == 0) {
            look = t;
            cries(5, .7);
            noise(0, 14, -16, Sound.ENTITY_WARDEN_SONIC_CHARGE, 5, .6);
        }
        if (t != fight.impact()) return;
        props.sky.burst();
        world.spawnParticle(Particle.FLASH, props.at(0, 6, 0), 1, 0, 0, 0, 0, Color.fromRGB(NoxProps.VIOLET));
        props.splash("shock", 0, 0, 42, 7, 13, NoxProps.VIOLET);
        noise(0, 3, 0, Sound.ENTITY_GENERIC_EXPLODE, 5, .5);
        noise(0, 3, 0, Sound.BLOCK_BEACON_POWER_SELECT, 5, .5);
    }

    // ---------------------------------------------------------------- his rage, and when he is dazed

    private void rages(int t) {
        int burst = NoxFight.BURST;
        if (t < burst && t % 6 == 0) {
            head(Sound.ENTITY_WARDEN_HEARTBEAT, 4, .7 + .015 * t);
            Vector3f mask = body.point("mask", 0, 0, 1);
            props.rubble(mask.x, mask.y, mask.z, Material.QUARTZ_BLOCK, 5, .3);
            if (t % 12 == 0) head(Sound.BLOCK_AMETHYST_BLOCK_BREAK, 4, .6 + .02 * t);
        }
        if (t != burst) return;
        body.rage();
        room.secondPhase();
        props.bursts(motion.x, motion.z, 9);
        props.splash("shock", motion.x, motion.z, 34, 8, 14, NoxProps.VIOLET);
        world.spawnParticle(
                Particle.FLASH, props.at(motion.x, 4, motion.z), 1, 0, 0, 0, 0, Color.fromRGB(NoxProps.VIOLET));
        head(Sound.BLOCK_GLASS_BREAK, 5, .5);
        head(Sound.ENTITY_GENERIC_EXPLODE, 3, .7);
        cries(5, .7);
        // One of them laughs, one of them weeps.
        head(Sound.ENTITY_WITCH_CELEBRATE, 4, .7);
        head(Sound.ENTITY_GHAST_SCREAM, 2, .5);
    }

    private void stunned(int t) {
        if (t == 1) head(Sound.ENTITY_PHANTOM_HURT, 4, .5);
        if (t == 10) {
            props.splash("cracks", motion.x, motion.z, 6, 2, 50, 0x2a1f45);
            props.smokes(motion.x, .4, motion.z, 30, 1.2);
            noise(motion.x, 0, motion.z, Sound.ITEM_MACE_SMASH_GROUND, 3, .7);
        }
        boolean dazed = t > 8 && t < fight.length() - 14;
        props.stars(dazed, dazed ? body.point("head", 0, 13, -1) : null, 1.7);
        if (dazed && t % 23 == 0) head(Sound.ENTITY_VEX_HURT, 2, .5);
    }

    // ---------------------------------------------------------------- his end

    @Override
    void dies() {
        lights();
        props.faces.dies();
        cries(5, .6);
        head(Sound.ENTITY_PHANTOM_DEATH, 5, .5);
    }

    @Override
    void dying() {
        // The moon goes on its way, and the light that he has always hidden from falls on him.
        double left = 1 - NoxProps.soft((dead - 4) / 46.0);
        props.sky.covers(dead < 5 ? 1 : Math.min(.999, left));
        if (dead > 4) turns(NOON, DAWNS);
        if (dead == 5) {
            props.sky.flashes();
            noise(0, 14, -20, Sound.BLOCK_BEACON_ACTIVATE, 5, .7);
        }
        if (dead == 12) {
            props.blazes();
            for (Hearth hearth : fight.hearths) noise(hearth.x, 3, hearth.z, Sound.ITEM_FIRECHARGE_USE, 4, .6);
            for (double note : NOTES) chimes(0, 4, 0, 2, note);
        }
        int melts = dead - NoxMotion.MELTS, home = dead - NoxMotion.FADED + 10;
        if (dead < NoxMotion.FADED && dead % 3 == 0) props.smokes(motion.x, 2 * Math.random(), motion.z, 7, 1);
        if (dead > 10 && dead < NoxMotion.MELTS && dead % 9 == 0) head(Sound.BLOCK_FIRE_EXTINGUISH, 1.6, .5);
        if (melts == 0) {
            whispers(4, .6);
            noise(motion.x, 1, motion.z, Sound.PARTICLE_SOUL_ESCAPE, 5, .5);
        }
        props.pool(motion.x, motion.z, home > 0 ? 0 : POOL);
        if (home < 0) {
            props.mourns();
            return;
        }
        // What is left is no longer his: it takes its hat and goes home.
        double[] at = props.leaves(home, motion.x, motion.z);
        int walks = home - NoxProps.GOES;
        if (walks >= 0 && walks % 16 == 0 && walks / 16 < HOMEWARD.length)
            chimes(at[0], 1, at[1], 2, HOMEWARD[walks / 16]);
        props.mourns();
    }

    @Override
    public void remove() {
        lights();
        super.remove();
    }

    /** All models of this fight, for the check of the resource pack. */
    static List<String> models() {
        List<String> out = new ArrayList<>(LOOK.models());
        out.addAll(NoxProps.models());
        return out;
    }
}
