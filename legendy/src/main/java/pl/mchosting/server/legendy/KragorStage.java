package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Lair.CRATER;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Stream;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.boss.BarColor;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.DuelBody.Solid;
import pl.mchosting.server.legendy.DuelFight.Part;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.KragorFight.Act;
import pl.mchosting.server.legendy.KragorFight.Column;
import pl.mchosting.server.legendy.rig.Rig;

/**
 * Kragor's fight in his {@link Lair#CRATER} as the party lives through it: the fists on the rock, the volcano on his back,
 * the shell that bursts piece by piece and all the noise he makes. The models and the table of his bones are made by
 * {@code resourcepack/legendy_crater.py}.
 */
final class KragorStage extends DuelStage<Act, KragorFight, KragorMotion, KragorProps> {
    static final String KEY = "krag";
    /** The three pieces of his shell: one round each arm, one over the rest of him. */
    private static final List<String> SLEEVE_R = List.of("upper_r", "lower_r", "paw_r"),
            SLEEVE_L = List.of("upper_l", "lower_l", "paw_l"),
            TRUNK = List.of("chest", "head", "jaw", "cone", "peak");

    private static final DuelBody.Look LOOK = new DuelBody.Look(
            KEY,
            "shell",
            Stream.of(SLEEVE_R, SLEEVE_L, TRUNK).flatMap(List::stream).toList(),
            Map.of(
                    Part.HEAD, List.of("head", "jaw"),
                    Part.RIGHT, List.of("paw_r", "lower_r"),
                    Part.LEFT, List.of("paw_l", "lower_l")));

    private static final int EMBER = 0xffa24a, DUST = 0xd8d2dc;
    /** Where his fists rest on the edge. */
    private static final double REST = 9.4, REST_Z = -5;

    /** How many cracks have burst under his fist. */
    private int burst;

    /** @param first the word of the feat he shows as soon as he has come, or null (tests) */
    KragorStage(Expedition room, String first) {
        this(room, RigBoss.load(KEY), fight(room.battle, first));
    }

    private KragorStage(Expedition room, Rig rig, KragorFight fight) {
        super(room, fight, rig, new KragorMotion(rig, fight), LOOK, new KragorProps(room.center(), fight));
        parts(2.9, 8, 3, 5);
    }

    private static KragorFight fight(Battle battle, String first) {
        KragorFight fight = new KragorFight(
                ThreadLocalRandom.current(), (double) battle.threshold() / battle.maxEnemy(), battle.awakened);
        if (first != null) fight.next(first);
        return fight;
    }

    // ---------------------------------------------------------------- his body

    @Override
    Vector3f spot(Part part) {
        return switch (part) {
            case HEAD -> body.point("head", 0, 4, 2);
            case RIGHT -> body.point("paw_r", 0, -6, 1);
            case LEFT -> body.point("paw_l", 0, -6, 1);
        };
    }

    /** From where to where his head reaches, in the units of its model, and half its width there in blocks. */
    private static final double NAPE = -5, BROW = 8, NAPE_WIDE = 3.5, BROW_WIDE = 3;
    /** The same of the beard of basalt under his jaw, down to its tip. */
    private static final double TIP = -17, CHIN = -5, BEARD = 3.1;

    /** Half the thickness of an arm, and how much lower than the middle of a thin limb an arm still touches somebody. */
    private static final double ARM = 3.5, THICK = 1.5;

    @Override
    List<Solid> solids() {
        // Whoever stands on a column stays there, or his fist would throw them off it into the lava.
        if (act == Act.FLOOD && fight.at() >= KragorFight.GROWS) return List.of();
        boolean collapses = collapses();
        Vector3f tip = body.point("jaw", 0, TIP, 3);
        List<Solid> out = new ArrayList<>(List.of(
                new Solid(
                        collapses ? lying(NAPE) : body.point("head", 0, 0, NAPE),
                        NAPE_WIDE,
                        collapses ? lying(BROW) : body.point("head", 0, 0, BROW),
                        BROW_WIDE),
                new Solid(tip, BEARD, tip, BEARD),
                new Solid(tip, BEARD, body.point("jaw", 0, CHIN, 3), BEARD),
                new Solid(low("chest", -10, 5, 4, 2), 5, low("chest", 10, 5, 4, 2), 5)));
        for (String side : List.of("_r", "_l")) {
            out.add(new Solid(body.point("paw" + side, -4, -7, 1), ARM, body.point("paw" + side, 4, -7, 1), ARM));
            out.add(arm("lower" + side, -21, 2));
            out.add(arm("upper" + side, -20, 0));
        }
        return out;
    }

    private Solid arm(String bone, double from, double to) {
        return new Solid(low(bone, 0, from, -2, THICK), ARM, low(bone, 0, to, -2, THICK), ARM);
    }

    /** A point of a bone that is so much thicker than others that it reaches farther down. */
    private Vector3f low(String bone, double x, double y, double z, double thick) {
        return body.point(bone, x, y, z).sub(0, (float) thick, 0);
    }

    /** Whether his head comes down in a moment: too fast to push anybody then, so it begins before. */
    private boolean collapses() {
        return !motion.dying() && act == Act.STUN && fight.at() < 10;
    }

    /** Where a point of the middle of his head is when it lies there. */
    private Vector3f lying(double z) {
        double far = z * body.unit();
        double x = KragorMotion.LIES_X + Math.sin(KragorMotion.LIES_YAW) * far;
        double south = KragorMotion.LIES_Z + Math.cos(KragorMotion.LIES_YAW) * far;
        return new Vector3f((float) x, 0, (float) south);
    }

    @Override
    boolean quick() {
        int t = fight.at(), impact = fight.impact();
        return switch (act) {
            case ENTER -> near(t, KragorMotion.FIRST) || near(t, KragorMotion.SECOND);
            case PUNCH, POUND -> near(t, impact);
            case CLAP -> t >= impact - 3 && t <= impact + KragorFight.ACROSS + 2;
            case SHELL -> near(t - fight.blow(), KragorFight.STRIKES);
            case FLOOD -> near(t, KragorMotion.POUNDS) || near(smash(t), KragorFight.WARNS);
            default -> false;
        };
    }

    /** Ticks since the blow at a column under way began, or -1 before the first one and after the last. */
    private int smash(int t) {
        return t < KragorFight.SMASHES || fight.flooded >= 0 ? -99 : (t - KragorFight.SMASHES) % KragorFight.NEXT;
    }

    @Override
    void moved() {
        props.peak = body.point("peak", 0, 14, 0);
        if (act == Act.FLOOD) carries();
    }

    @Override
    public double surface(double x, double z) {
        return act == Act.FLOOD ? Math.max(0, fight.lava(z)) : 0;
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
        world.spawnParticle(Particle.BLOCK, spot, 8, .2, .2, .2, Material.TUFF.createBlockData());
        world.playSound(spot, Sound.BLOCK_BASALT_HIT, 1.4f, .7f);
    }

    @Override
    void frozen() {
        world.spawnParticle(Particle.SNOWFLAKE, face().add(0, 2, 0), 30, 2, 1.5, 2, .02);
    }

    @Override
    Sound hurt() {
        return Sound.ENTITY_PLAYER_HURT_ON_FIRE;
    }

    @Override
    BarColor color() {
        return act.feat() ? BarColor.BLUE : act == Act.STUN ? BarColor.YELLOW : null;
    }

    // ---------------------------------------------------------------- what is seen and heard

    private void growl() {
        head(Sound.ENTITY_RAVAGER_ROAR, 2, .5);
    }

    private void roar() {
        head(Sound.ENTITY_WARDEN_ROAR, 4, .5);
        head(Sound.ENTITY_ENDER_DRAGON_GROWL, 3, .5);
    }

    /** A fist as large as a hut comes down on the rock. */
    private void thump(double x, double z, double size, int stays) {
        props.splash("shock", x, z, size * 1.5, 6, 12, EMBER);
        props.splash("bazalt_rysy", x, z, size, 3, stays, 0xffffff);
        Location spot = props.at(x, .3, z);
        props.rubble(spot, 90, size * .2);
        for (int i = 0; i < 24; i++) {
            double angle = i * 2 * Math.PI / 24;
            world.spawnParticle(Particle.LARGE_SMOKE, spot, 0, Math.cos(angle), .05, Math.sin(angle), .4);
        }
        noise(x, 0, z, Sound.ITEM_MACE_SMASH_GROUND_HEAVY, 2.6, .5);
        noise(x, 0, z, Sound.BLOCK_DEEPSLATE_BREAK, 2, .5);
        noise(x, 0, z, Sound.ENTITY_GENERIC_EXPLODE, .9, .5);
    }

    private void both(double x, double z, double size, int stays) {
        thump(x, z, size, stays);
        thump(-x, z, size, stays);
    }

    /** The volcano on his back throws something up. */
    private void erupts(double size) {
        props.erupts(size);
        noise(0, 10, motion.home, Sound.ENTITY_GENERIC_EXPLODE, 3, .6);
        noise(0, 10, motion.home, Sound.ENTITY_BLAZE_SHOOT, 3, .5);
    }

    @Override
    void ends(Act before) {
        if (before == Act.SHELL) {
            sheds(body.plated());
            body.rage();
            room.secondPhase();
            Vector3f chest = body.point("chest", 0, 6, 12);
            Location spot = props.at(chest.x, chest.y, chest.z);
            world.spawnParticle(Particle.FLASH, spot, 2, 1, 1, 1, 0, Color.fromRGB(EMBER));
            props.boom(chest.x, chest.y, chest.z, 12);
            erupts(12);
            roar();
            if (act != Act.STUN) nova();
        }
        // Whoever lay on a column lies on the floor again.
        if (before == Act.FLOOD) for (Member m : room.party) if (m.fallen != null) m.fallen.setY(middle.getY());
    }

    /** Pieces of his shell burst off him. */
    private void sheds(List<String> bones) {
        if (bones.isEmpty()) return;
        for (String bone : bones) {
            Vector3f at = body.point(bone, 0, bone.startsWith("paw") ? -6 : bone.equals("cone") ? 6 : -2, 2);
            Location spot = props.at(at.x, at.y, at.z);
            world.spawnParticle(Particle.BLOCK, spot, 70, 1.6, 1.6, 1.6, Material.TUFF.createBlockData());
            world.spawnParticle(Particle.LAVA, spot, 6, 1.4, 1, 1.4);
        }
        body.shed(List.copyOf(bones));
        head(Sound.BLOCK_DEEPSLATE_BREAK, 4, .5);
        head(Sound.ENTITY_ITEM_BREAK, 2, .5);
    }

    @Override
    void begins() {
        switch (act) {
            case PUNCH, POUND, CLAP -> growl();
            case SHELL -> {
                burst = 0;
                body.grow();
                head(Sound.BLOCK_LAVA_EXTINGUISH, 4, .5);
                head(Sound.BLOCK_BASALT_PLACE, 4, .5);
            }
            default -> {}
        }
    }

    @Override
    void cues() {
        int t = fight.at(), impact = fight.impact();
        switch (act) {
            case ENTER -> enters(t);
            case PUNCH -> {
                if (t == impact) {
                    thump(fight.goalX(), fight.goalZ(), 8, fight.open() + 12);
                    if (fight.awakened()) props.fissure(fight.goalX(), fight.goalZ(), false);
                }
                if (fight.awakened() && t == impact + KragorFight.SPLITS)
                    props.fissure(fight.goalX(), fight.goalZ(), true);
            }
            case POUND -> pounds(t - impact);
            case CLAP -> claps(t - impact);
            case SPIT -> {
                int since = t - KragorFight.SPITS;
                if (since >= 0 && since % 16 == 0 && since / 16 < fight.volleys()) erupts(7);
            }
            case RAIN -> rains(t);
            case SHELL -> shelled(t);
            case FLOOD -> floods(t);
            case STUN -> {
                if (t == 9) thump(KragorMotion.LIES_X, KragorMotion.LIES_Z, 10, 60);
            }
            default -> {}
        }
        smokes();
    }

    /** Smoke rises from the mountain on his back, unless a lid of cold rock lies on it. */
    private void smokes() {
        if (clock % 4 != 0 || act == Act.SHELL || act == Act.ENTER && fight.at() < 12) return;
        Vector3f peak = props.peak;
        world.spawnParticle(
                Particle.CAMPFIRE_SIGNAL_SMOKE,
                props.at(peak.x + Math.random() - .5, peak.y, peak.z + Math.random() - .5),
                0,
                .1,
                1,
                -.2,
                .09);
        if (fight.awakened())
            world.spawnParticle(Particle.FLAME, props.at(peak.x, peak.y + 1, peak.z), 3, 1, 1, 1, .02);
    }

    /** The lava of the bay is stirred up. */
    private void bubbles(int count) {
        for (int i = 0; i < count; i++) {
            double angle = 2 * Math.PI * Math.random(), far = 3 + 4 * Math.random();
            world.spawnParticle(
                    Particle.LAVA, props.at(far * Math.sin(angle), -1.8, motion.home + far * Math.cos(angle)), 1);
        }
    }

    private void enters(int t) {
        if (t == 2) {
            noise(0, -2, motion.home, Sound.ENTITY_WARDEN_DIG, 4, .5);
            noise(0, -2, motion.home, Sound.BLOCK_LAVA_AMBIENT, 4, .5);
        }
        if (t < 50) bubbles(3);
        if (t % 9 == 4 && t < 50) noise(0, -2, motion.home, Sound.BLOCK_LAVA_POP, 3, .5);
        if (t == KragorMotion.FIRST) thump(REST, REST_Z, 9, 60);
        if (t == KragorMotion.SECOND) thump(-REST, REST_Z, 9, 60);
        if (t != KragorFight.ROAR) return;
        roar();
        erupts(10);
    }

    private void pounds(int k) {
        if (k == 0) both(KragorFight.POUND_X, KragorFight.POUND_Z, 9, fight.open() + 12);
        if (k != 0 && (k != KragorFight.AGAIN || !fight.awakened())) return;
        props.puff(props.at(0, 0, KragorFight.RING_Z), "bazalt_wytrysk", 0xffffff, 4, 5, 3, 14, true);
        noise(0, 0, KragorFight.RING_Z, Sound.ITEM_FIRECHARGE_USE, 3, .5);
        noise(0, 0, KragorFight.RING_Z, Sound.ENTITY_BLAZE_SHOOT, 2, .5);
    }

    private void claps(int k) {
        if (k == 0) {
            noise(0, 1, 0, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 3, .5);
            noise(0, 1, 0, Sound.BLOCK_DEEPSLATE_BREAK, 3, .5);
        }
        if (k < 0 || k > KragorFight.ACROSS) return;
        double way = fight.sweeping(k), z = KragorFight.HOME + fight.goalX() * Math.cos(way);
        for (int side = -1; side <= 1; side += 2) {
            Location spot = props.at(side * fight.goalX() * Math.sin(way), .3, z);
            props.rubble(spot, 24, 1);
            world.spawnParticle(Particle.LARGE_SMOKE, spot, 5, 1, .2, 1, .06);
        }
        if (k < KragorFight.ACROSS) return;
        thump(0, z, 9, fight.open() + 12);
        props.boom(0, 2.4, z, 6);
    }

    // ---------------------------------------------------------------- the feats

    private void rains(int t) {
        if (t == 20) roar();
        if (t == KragorFight.ERUPTS) {
            erupts(14);
            props.hurls(16);
        }
        if (fight.salvo != null && t > KragorFight.ERUPTS && fight.now() == fight.salvo.born()) {
            erupts(9);
            props.hurls(10);
        }
    }

    private void shelled(int t) {
        if (t < 30) steams(6);
        int left = KragorFight.SHELL - t;
        if (left <= 0) {
            if (left == 0) {
                head(Sound.ENTITY_WARDEN_SONIC_CHARGE, 4, .5);
                growl();
            }
            return;
        }
        int blow = t - fight.blow();
        if (blow == 2 && fight.blow() + KragorFight.EACH <= KragorFight.SHELL && t >= KragorFight.HIDES)
            head(Sound.BLOCK_BASALT_BREAK, 3, .5);
        if (blow == KragorFight.STRIKES) {
            thump(fight.goalX(), fight.goalZ(), 8, 40);
            int now = (int) fight.cracks.stream().filter(crack -> crack.burst).count();
            if (now > burst) breaks();
            burst = now;
        }
        // The closer the end, the faster it creaks.
        if (t % (left < 100 ? 10 : 22) == 0) head(Sound.BLOCK_DEEPSLATE_BRICKS_HIT, 3, left < 100 ? .8 : .5);
    }

    /** A crack has burst under his fist, and the piece of the shell round that arm with it. */
    private void breaks() {
        List<String> plated = body.plated();
        List<String> arm = fight.side() > 0 ? SLEEVE_R : SLEEVE_L, other = fight.side() > 0 ? SLEEVE_L : SLEEVE_R;
        sheds(plated.containsAll(arm) ? arm : plated.containsAll(other) ? other : TRUNK);
        head(Sound.ENTITY_RAVAGER_HURT, 3, .5);
        head(Sound.ENTITY_GENERIC_EXPLODE, 2, .7);
    }

    /** Hot rock goes cold. */
    private void steams(int count) {
        for (int i = 0; i < count; i++) {
            Vector3f at = body.point(i % 2 == 0 ? "chest" : i % 3 == 0 ? "paw_r" : "paw_l", 0, 0, 0);
            world.spawnParticle(Particle.CLOUD, props.at(at.x, at.y, at.z), 3, 3, 2.4, 3, .05);
        }
        if (clock % 5 == 0) head(Sound.BLOCK_FIRE_EXTINGUISH, 2, .5);
    }

    /** Nobody has broken the shell in time: it bursts over the whole crater. */
    private void nova() {
        props.splash("feniks_wybuch", 0, motion.home + 4, 60, 9, 14, 0xffffff);
        props.splash("shock", 0, motion.home + 2, 60, 10, 15, EMBER);
        for (int i = 0; i < 90; i++) {
            double x = CRATER.side * (2 * Math.random() - 1);
            double z = CRATER.north + (CRATER.south - CRATER.north) * Math.random();
            if (CRATER.inside(x, z)) world.spawnParticle(Particle.FLAME, props.at(x, .4, z), 3, .4, .6, .4, .1);
        }
        world.spawnParticle(Particle.FLASH, props.at(0, 3, -2), 3, 6, 1, 4, 0, Color.fromRGB(EMBER));
        noise(0, 2, 0, Sound.ENTITY_GENERIC_EXPLODE, 4, .5);
        noise(0, 2, 0, Sound.ENTITY_WARDEN_SONIC_BOOM, 2, .5);
    }

    private void floods(int t) {
        if (t == KragorMotion.POUNDS) both(REST, REST_Z, 10, 40);
        if (t == KragorFight.GROWS) {
            noise(0, 0, 2, Sound.ENTITY_WARDEN_DIG, 4, .5);
            noise(0, 0, 2, Sound.BLOCK_BASALT_BREAK, 4, .5);
        }
        if (t == KragorFight.RISES - 4) roar();
        if (t > KragorFight.GROWS && t % 14 == 0) noise(0, 0, 2, Sound.BLOCK_LAVA_AMBIENT, 3, .5 + .2 * Math.random());
        if (t > KragorFight.GROWS && t % 7 == 0)
            noise(20 * Math.random() - 10, 0, 16 * Math.random() - 4, Sound.BLOCK_LAVA_POP, 1.6, .7);
        int each = smash(t);
        if (each < 0 || fight.smashed == null) return;
        double far = KragorFight.far(fight.goalX(), fight.goalZ());
        if (each == 0) growl();
        if (each % 6 == 0 && each < KragorFight.WARNS) crumbles(each);
        if (far > KragorFight.LONGEST && each == KragorFight.WARNS - KragorFight.FLIES) {
            erupts(9);
            props.hurl(fight.goalX(), fight.goalZ(), KragorFight.FLIES);
        }
        if (each != KragorFight.WARNS) return;
        noise(fight.goalX(), 1, fight.goalZ(), Sound.ITEM_MACE_SMASH_GROUND_HEAVY, 3, .5);
        noise(fight.goalX(), 1, fight.goalZ(), Sound.BLOCK_BASALT_BREAK, 3, .5);
        noise(fight.goalX(), 1, fight.goalZ(), Sound.ENTITY_GENERIC_EXPLODE, 1.6, .6);
    }

    /** The column he strikes next crumbles, up to the eyes of whoever stands on it and looks at him and not at their feet. */
    private void crumbles(int each) {
        double x = fight.goalX(), z = fight.goalZ();
        for (int i = 0; i < 16; i++) {
            double angle = i * 2 * Math.PI / 16;
            world.spawnParticle(
                    Particle.DUST_PILLAR,
                    props.at(x + 1.6 * Math.cos(angle), 1.1, z + 1.6 * Math.sin(angle)),
                    1,
                    Material.BASALT.createBlockData());
        }
        noise(x, 1, z, Sound.BLOCK_BASALT_BREAK, 2, .6 + .025 * each);
    }

    /** Whoever waits for help does not lie under the lava, but on the nearest column that stays. */
    private void carries() {
        for (Member m : room.party) {
            if (m.fallen == null) continue;
            double x = m.fallen.getX() - middle.getX(), z = m.fallen.getZ() - middle.getZ();
            Column on = fight.column(x, z);
            if (on != null ? on != fight.smashed : fight.lava(z) < 0) continue;
            fight.columns.stream()
                    .filter(column -> !column.sunk && column != fight.smashed)
                    .min(Comparator.comparingDouble(column -> column.far(x, z)))
                    .ifPresent(column -> {
                        Location to = props.at(column.x, 1, column.z);
                        to.setYaw(m.fallen.getYaw());
                        to.setPitch(m.fallen.getPitch());
                        m.fallen = to;
                        m.player.teleport(to);
                    });
        }
    }

    // ---------------------------------------------------------------- his end

    @Override
    void dies() {
        body.grow();
        body.hide("fire");
        roar();
    }

    @Override
    void dying() {
        if (dead < 40) steams(4);
        if (dead == 3) head(Sound.ENTITY_RAVAGER_DEATH, 4, .5);
        if (dead == KragorMotion.HOLDS) thump(-REST, REST_Z, 10, 60);
        if (dead > 24 && dead < 66) {
            bubbles(5);
            if (dead % 6 == 0) noise(0, -2, motion.home, Sound.BLOCK_LAVA_EXTINGUISH, 3, .5);
            if (dead % 9 == 0) noise(0, -2, motion.home, Sound.BLOCK_LAVA_POP, 3, .5);
        }
        if (dead != 64) return;
        Location spot = props.at(0, -1.6, motion.home);
        world.spawnParticle(Particle.CAMPFIRE_COSY_SMOKE, spot, 60, 4, .5, 3, .04);
        world.spawnParticle(Particle.DUST, spot, 40, 5, 1, 3, new Particle.DustOptions(Color.fromRGB(DUST), 3));
        noise(0, -2, motion.home, Sound.BLOCK_LAVA_EXTINGUISH, 4, .5);
        noise(0, -2, motion.home, Sound.ENTITY_GENERIC_EXPLODE, 2, .5);
    }

    /** All models of this fight, for the check of the resource pack. */
    static List<String> models() {
        List<String> out = new ArrayList<>(LOOK.models());
        for (String prop : KragorProps.MODELS) out.add("legendy/crater_" + prop);
        return out;
    }
}
