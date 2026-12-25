package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.CitadelFight.AIMS;
import static pl.mchosting.server.legendy.CitadelFight.BALL;
import static pl.mchosting.server.legendy.CitadelFight.BREAKS;
import static pl.mchosting.server.legendy.CitadelFight.BURST;
import static pl.mchosting.server.legendy.CitadelFight.CRACKS;
import static pl.mchosting.server.legendy.CitadelFight.CRASH;
import static pl.mchosting.server.legendy.CitadelFight.GROWS;
import static pl.mchosting.server.legendy.CitadelFight.LOCKS;
import static pl.mchosting.server.legendy.CitadelFight.NEVER;
import static pl.mchosting.server.legendy.CitadelFight.SHUTS;
import static pl.mchosting.server.legendy.CitadelFight.SINGS;
import static pl.mchosting.server.legendy.CitadelFight.THERE;
import static pl.mchosting.server.legendy.CitadelFight.UNFOLDS;
import static pl.mchosting.server.legendy.CitadelMotion.BURSTS;
import static pl.mchosting.server.legendy.CitadelMotion.CLASH;
import static pl.mchosting.server.legendy.CitadelMotion.SHELLS_FALL;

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
import pl.mchosting.server.legendy.CitadelFight.Act;
import pl.mchosting.server.legendy.CitadelFight.Crystal;
import pl.mchosting.server.legendy.CitadelFight.Leg;
import pl.mchosting.server.legendy.CitadelFight.Spike;
import pl.mchosting.server.legendy.CitadelFight.Star;
import pl.mchosting.server.legendy.DuelBody.Solid;
import pl.mchosting.server.legendy.DuelFight.Fall;
import pl.mchosting.server.legendy.DuelFight.Part;
import pl.mchosting.server.legendy.DuelFight.Prey;
import pl.mchosting.server.legendy.rig.Rig;

/**
 * The fight with the guardian of the geode in the hollow of his {@link Lair#CAVERN} as the party lives through it: the
 * boulder that bursts open, the beams, the three crystals that sing, and the tree that grows out of his heart. The
 * models and the table of his bones are made by {@code resourcepack/legendy_citadel.py}.
 */
final class CitadelStage extends DuelStage<Act, CitadelFight, CitadelMotion, CitadelProps> {
    static final String KEY = "citadel";

    private static final DuelBody.Look LOOK = new DuelBody.Look(
            KEY,
            "",
            List.of(),
            Map.of(
                    Part.HEAD, List.of("core", "heart", "helm", "eye", "point"),
                    Part.RIGHT, List.of("fist_r"),
                    Part.LEFT, List.of("fist_l")));

    /** The hour in the cavern: the sun shines through the vault until he has burst open for the second time. */
    private static final long NOON = 6000, NIGHT = 18000;
    /** How fast it gets light when he wakes up, how fast it gets dark, and how fast a new day comes in the end. */
    private static final long WAKES = 160, FALLS = 120, DAWNS = 190;

    /** How far around his middle and around a fist he is hit, and how tall that is. */
    private static final double TRUNK = 2, TALL = 8.4, FIST = 1.3, THICK = 2.4;
    /** While he lies there like a flower, so far from his middle one can hit a leaf, and so far all of them reach. */
    private static final double LEAF = 5, FLOWER = 6.5;
    /** Which way a gate and a wall were drawn from the middle of the ball. */
    private static final double GATE = Math.PI / 4, WALL = 3 * Math.PI / 4;
    /** His four shells, in the order in which they fall off him in the end. */
    private static final List<String> SHELLS = List.of("gate_l", "wall_r", "gate_r", "wall_l");
    /** Somebody's eyes are no higher than this, so what hangs higher is not in his way; and so high he can jump. */
    private static final double EYES = 1.9, JUMP = 1.2;

    /** How much of his health one of the three crystals can take, and how wide and how tall it is for a weapon. */
    private static final double TOUGH = .014, THIN = 1.2, HIGH = 4;
    /** The voices of the three crystals, from the deepest to the highest. */
    private static final double[] NOTES = {.707, 1.059, 1.587};

    /** Ticks of his end in which his fists, his cannons, his towers, his head and his point come down. */
    private static final int[] FISTS_FALL = {13, 18}, TOWERS_FALL = {43, 52};

    private static final int CANNON_FALLS = 27, EACH = 7, HEAD_FALLS = 71, POINT_FALLS = 79;
    /** So long after his heart has burst its first crown opens and its first blossom, and so far apart they come. */
    private static final int CROWNS = 12, CROWN = 3, BLOSSOMS = 30, BLOSSOM = 6;
    /** What lies there of him turns into light, piece by piece, and out of each one a blossom comes. */
    private static final List<List<String>> REMAINS = List.of(
            List.of("gate_l", "cannon1"),
            List.of("fist_r"),
            List.of("wall_r", "cannon4"),
            List.of("tower_l", "cannon2"),
            List.of("gate_r", "cannon5"),
            List.of("fist_l"),
            List.of("wall_l", "cannon3"),
            List.of("tower_r", "cannon6"),
            List.of("helm", "eye"));

    /** Which stretch of his way he rolled on a tick ago, how many salvos were over, and how much of a way was seen. */
    private int leg, shot, traced;
    /** How many of the crystals were broken a tick ago, and how many shots of his cannon were over. */
    private int sung, fired;
    /** Whether he lay open to cool down a tick ago. */
    private boolean open;
    /** What he did before this act. */
    private Act last;

    /** @param first the word of the feat he shows as soon as he has come, or null (tests) */
    CitadelStage(Expedition room, String first) {
        this(room, RigBoss.load(KEY), fight(room.battle, first));
    }

    private CitadelStage(Expedition room, Rig rig, CitadelFight fight) {
        super(room, fight, rig, new CitadelMotion(rig, fight), LOOK, new CitadelProps(room.center(), fight));
        parts(TRUNK, TALL, FIST, THICK);
    }

    private static CitadelFight fight(Battle battle, String first) {
        CitadelFight fight = new CitadelFight(
                ThreadLocalRandom.current(), (double) battle.threshold() / battle.maxEnemy(), battle.awakened);
        if (first != null) fight.next(first);
        return fight;
    }

    // ---------------------------------------------------------------- his body

    @Override
    Vector3f spot(Part part) {
        // The cylinder round all of him stands on the floor, unless he is under the ceiling.
        if (part == Part.HEAD)
            return new Vector3f((float) motion.x, (float) (motion.y < 8 ? TALL / 2 : motion.y), (float) motion.z);
        boolean right = part == Part.RIGHT;
        if (flower() && !fight.party.isEmpty()) {
            // His leaves are all that is within reach: one of them is always before whoever fights him.
            Prey prey = right ? fight.party.getFirst() : fight.party.getLast();
            double way = Math.atan2(prey.x() - motion.x, prey.z() - motion.z);
            if (!right && fight.party.size() == 1) way += Math.PI / 2;
            return new Vector3f(
                    (float) (motion.x + LEAF * Math.sin(way)), 1.2f, (float) (motion.z + LEAF * Math.cos(way)));
        }
        return body.point(right ? "fist_r" : "fist_l", 0, 0, 0);
    }

    /** Whether he lies there with his four shells spread like the leaves of a flower. */
    private boolean flower() {
        return act == Act.CROSS && fight.at() >= THERE && fight.at() < fight.weary();
    }

    /** Whether he is a ball, or will be one in a moment. */
    private boolean ball() {
        int t = fight.at();
        return switch (act) {
            case ENTER -> t < UNFOLDS;
            case ROLL -> t >= SHUTS / 2 && t < fight.weary();
            case GEODE -> t >= THERE - 4;
            case RAGE -> t < BURST;
            default -> false;
        };
    }

    @Override
    List<Solid> solids() {
        List<Solid> out = new ArrayList<>();
        for (Spike spike : fight.spikes) if (spike.stands()) out.add(Solid.round(spike.x, spike.z, 1.35));
        for (Crystal crystal : fight.crystals) if (crystal.whole()) out.add(Solid.round(crystal.x, crystal.z, 1.25));
        if (motion.dying()) {
            lies(out);
            return out;
        }
        if (ball()) {
            out.add(Solid.round(motion.x, motion.z, BALL + .3));
            return out;
        }
        int opens = fight.at() - THERE + 10;
        if (act == Act.CROSS && opens > 2 && fight.at() < fight.weary()) {
            out.add(Solid.round(motion.x, motion.z, FLOWER * Math.min(1, opens / 11.0)));
            return out;
        }
        if (motion.y > 9) return out;
        // His eye goes round him close to the floor, and nobody may stand between the two.
        out.add(Solid.round(motion.x, motion.z, act == Act.EYE ? 2.3 : 1.35));
        for (int side = 0; side < 2; side++) {
            String to = side == 0 ? "_r" : "_l";
            int s = side == 0 ? 1 : -1;
            hangs(out, body.point("fist" + to, 0, 0, 0), 1.75);
            shell(out, "gate" + to, GATE * s);
            shell(out, "wall" + to, WALL * s);
        }
        if (act == Act.VOLLEY || act == Act.COLLAPSE)
            for (int i = 1; i <= CitadelMotion.CANNONS; i++) {
                Vector3f from = body.point("cannon" + i, 0, -9, 0), to = body.point("cannon" + i, 0, 9, 0);
                if (Math.max(from.y, to.y) < EYES + .6) out.add(new Solid(from, .8, to, .7));
            }
        return out;
    }

    /** Something round that hangs in the air is in the way as far as it reaches down to somebody's eyes. */
    private void hangs(List<Solid> out, Vector3f at, double radius) {
        double over = Math.max(0, at.y - EYES - (fight.rings.isEmpty() ? 0 : JUMP));
        if (over < radius) out.add(Solid.round(at.x, at.z, Math.sqrt(radius * radius - over * over)));
    }

    /** A shell is in the way where its lowest end is, and all of it when it lies on the floor. */
    private void shell(List<Solid> out, String bone, double drawn) {
        Vector3f low = null;
        for (int i = 0; i < 6; i++) {
            double way = drawn + .62 * (i % 3 - 1), up = i < 3 ? -8.5 : 8.5;
            Vector3f at = body.point(bone, 13 * Math.sin(way), up, 13 * Math.cos(way));
            if (low == null || at.y < low.y) low = at;
        }
        hangs(out, low, 1.3);
    }

    /** Where the middle of a piece of him is: the shells are drawn around the middle of the ball. */
    private Vector3f middle(String bone) {
        if (!SHELLS.contains(bone)) return body.point(bone, 0, 0, 0);
        double way = (bone.startsWith("gate") ? GATE : WALL) * (bone.endsWith("_r") ? 1 : -1);
        return body.point(bone, 9 * Math.sin(way), 0, 9 * Math.cos(way));
    }

    /** Whether a piece of him has become a blossom already. */
    private boolean light(String bone) {
        for (int i = 0; i < REMAINS.size(); i++)
            if (REMAINS.get(i).contains(bone)) return dead >= BURSTS + BLOSSOMS + BLOSSOM * i;
        return false;
    }

    /** What has fallen off him lies there. */
    private void lies(List<Solid> out) {
        for (int i = 0; i < SHELLS.size(); i++) {
            if (light(SHELLS.get(i))) continue;
            Vector3f at = middle(SHELLS.get(i));
            if (dead > SHELLS_FALL[i] - 5) out.add(Solid.round(at.x, at.z, 3.1));
            else hangs(out, at, 2.4);
        }
        for (String side : List.of("_r", "_l")) {
            if (!light("fist" + side)) hangs(out, body.point("fist" + side, 0, 0, 0), 1.75);
            Vector3f from = body.point("tower" + side, 0, -13, 0), to = body.point("tower" + side, 0, 13, 0);
            if (!light("tower" + side) && Math.max(from.y, to.y) < EYES + 1) out.add(new Solid(from, 1.2, to, 1.2));
        }
        if (!light("helm")) hangs(out, body.point("helm", 0, 3, 0), 2.2);
        out.add(Solid.round(motion.x, motion.z, dead < BURSTS ? 1.5 : 1.1));
    }

    @Override
    boolean quick() {
        if (motion.dying()) return dead < POINT_FALLS + 4;
        int t = fight.at();
        return switch (act) {
            case ENTER -> t >= UNFOLDS - 1 && t < UNFOLDS + 12 || t >= CLASH - 7 && t < CLASH + 4;
            case ROLL -> t >= 2 && t < fight.weary() + 6;
            case EYE -> t >= 4 && t < fight.weary() + 2;
            case CROSS -> fight.beams() > 0;
            case VOLLEY -> t >= 4 && t < AIMS + 4 || t >= AIMS && fight.impact() - t > 12 || near(t, fight.impact());
            case STARS -> near(t, fight.impact());
            case MAZE -> fight.round >= fight.rounds && near(t, fight.impact() - 4);
            case GEODE -> t < THERE + 2;
            case COLLAPSE -> t >= fight.charges - 6;
            case RAGE -> t >= BURST - 1 && t < BURST + 12;
            case STUN -> t < 10;
            default -> false;
        };
    }

    @Override
    void moved() {
        props.eye = body.point("eye", 0, 0, 5);
    }

    // ---------------------------------------------------------------- what weapons reach

    /** One of the crystals that sing. */
    private final class Singer implements Limb {
        private final Crystal crystal;
        private final CitadelProps.Voice voice;

        Singer(Crystal crystal) {
            this.crystal = crystal;
            voice = props.voice(crystal);
        }

        @Override
        public Entity mark() {
            return voice.body;
        }

        @Override
        public Entity bearer() {
            return voice.body;
        }

        @Override
        public boolean flesh() {
            return false;
        }

        @Override
        public Location feet() {
            return props.at(crystal.x, 0, crystal.z);
        }

        @Override
        public double radius() {
            return THIN;
        }

        @Override
        public double height() {
            return HIGH;
        }

        @Override
        public double share() {
            return crystal.whole() ? 1 : 0;
        }

        @Override
        public boolean riddle() {
            return true;
        }
    }

    @Override
    List<Limb> things() {
        List<Limb> out = new ArrayList<>();
        if (fight.due() == null || fight.at() >= fight.time) return out;
        for (Crystal crystal : fight.crystals)
            if (crystal.whole() && props.voice(crystal) != null) out.add(new Singer(crystal));
        return out;
    }

    @Override
    void struck(Limb thing, double share) {
        if (!(thing instanceof Singer singer)) return;
        Crystal crystal = singer.crystal;
        fight.smashes(crystal, share / TOUGH);
        // What comes of a wrong one shows in the next tick.
        if (crystal.struck != fight.now()) return;
        singer.voice.rings(true);
        noise(crystal.x, 2, crystal.z, Sound.BLOCK_AMETHYST_BLOCK_HIT, 2, NOTES[crystal.voice]);
        if (!crystal.whole()) sings(crystal, 3);
    }

    @Override
    void glances(Location spot) {
        if (ball()) {
            // The spot is in the boulder, so the sparks fly off its outside.
            Vector3f at = new Vector3f(
                    (float) (spot.getX() - middle.getX() - motion.x),
                    (float) (spot.getY() - middle.getY() - motion.y),
                    (float) (spot.getZ() - middle.getZ() - motion.z));
            if (at.length() > .1) at.normalize((float) BALL + .15f);
            spot = props.at(motion.x + at.x, motion.y + at.y, motion.z + at.z);
        }
        world.spawnParticle(Particle.BLOCK, spot, 14, .2, .2, .2, Material.TUFF.createBlockData());
        world.spawnParticle(Particle.CRIT, spot, 8, .2, .2, .2, .3);
        world.playSound(spot, Sound.BLOCK_DEEPSLATE_BRICKS_HIT, 1.6f, .7f);
    }

    @Override
    void frozen() {
        world.spawnParticle(Particle.SNOWFLAKE, face().add(0, 4, 0), 40, 2, 2, 2, .02);
    }

    @Override
    Sound hurt() {
        return switch (act) {
            case EYE, CROSS, VOLLEY, MAZE -> Sound.ENTITY_PLAYER_HURT_ON_FIRE;
            default -> Sound.ENTITY_PLAYER_HURT;
        };
    }

    @Override
    BarColor color() {
        return switch (act) {
            case MAZE -> BarColor.PINK;
            case GEODE -> BarColor.PURPLE;
            case COLLAPSE -> BarColor.WHITE;
            case STUN -> BarColor.YELLOW;
            default -> null;
        };
    }

    // ---------------------------------------------------------------- what is seen and heard

    /** The voice of a fortress that lives: stone that grinds on stone, and crystals that ring with it. */
    private void roars(double volume, double pitch) {
        head(Sound.ENTITY_WARDEN_ROAR, volume, .7 * pitch);
        head(Sound.ENTITY_RAVAGER_ROAR, volume * .7, .5 * pitch);
        head(Sound.BLOCK_AMETHYST_BLOCK_RESONATE, volume, .6 * pitch);
    }

    private void grinds(double volume, double pitch) {
        head(Sound.BLOCK_DEEPSLATE_BREAK, volume, .5 * pitch);
        head(Sound.BLOCK_GRINDSTONE_USE, volume * .4, .5 * pitch);
    }

    /** His shells fall shut or spring open. */
    private void bangs(double volume, double pitch) {
        head(Sound.BLOCK_HEAVY_CORE_PLACE, volume, .5 * pitch);
        head(Sound.BLOCK_DEEPSLATE_BREAK, volume, .6 * pitch);
        head(Sound.BLOCK_AMETHYST_CLUSTER_BREAK, volume, .6 * pitch);
    }

    private void thump(double x, double z, double volume) {
        noise(x, 0, z, Sound.ITEM_MACE_SMASH_GROUND_HEAVY, volume, .6);
        noise(x, 0, z, Sound.BLOCK_DEEPSLATE_BREAK, volume, .5);
    }

    private void breaks(double x, double y, double z, double volume, double pitch) {
        noise(x, y, z, Sound.BLOCK_AMETHYST_CLUSTER_BREAK, volume, pitch);
        noise(x, y, z, Sound.BLOCK_GLASS_BREAK, volume * .7, .8 * pitch);
    }

    /** The voice of one of the three crystals. */
    private void sings(Crystal crystal, double volume) {
        double note = NOTES[crystal.voice];
        noise(crystal.x, 2, crystal.z, Sound.BLOCK_NOTE_BLOCK_CHIME, volume, note);
        noise(crystal.x, 2, crystal.z, Sound.BLOCK_NOTE_BLOCK_HARP, volume, note);
        noise(crystal.x, 2, crystal.z, Sound.BLOCK_AMETHYST_BLOCK_RESONATE, volume, note);
    }

    private void flash(double x, double y, double z) {
        world.spawnParticle(Particle.FLASH, props.at(x, y, z), 1, 0, 0, 0, 0, Color.fromRGB(props.color()));
    }

    /** Small stones come down from the ceiling. */
    private void crumbs(int count) {
        for (int i = 0; i < count; i++) {
            double way = 2 * Math.PI * Math.random(), far = 18 * Math.sqrt(Math.random());
            double x = far * Math.sin(way), z = far * Math.cos(way);
            world.spawnParticle(
                    Particle.FALLING_DUST,
                    props.at(x, CavernLair.ceiling(x, z) * (.4 + .5 * Math.random()), z),
                    1,
                    Material.CALCITE.createBlockData());
        }
    }

    @Override
    void ends(Act before) {
        last = before;
        props.stars(false, null);
        props.gathers(null, 0);
    }

    @Override
    void begins() {
        leg = traced = sung = fired = 0;
        shot = fight.shot;
        open = false;
        switch (act) {
            case EYE, VOLLEY -> head(Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 3, .7);
            case STARS -> roars(1.6, 1.3);
            case CROSS -> grinds(3, .8);
            case MAZE, GEODE, COLLAPSE -> roars(4, 1);
            case STUN -> falls();
            default -> {}
        }
    }

    @Override
    void cues() {
        acts();
        turns(fight.awakened() ? NIGHT : NOON, act == Act.ENTER ? WAKES : FALLS);
        // Light plays on the crystals of the vault wherever one looks.
        if (clock % 4 == 0) {
            double way = 2 * Math.PI * Math.random(), far = 5 + 16 * Math.sqrt(Math.random());
            double x = far * Math.sin(way), z = far * Math.cos(way);
            world.spawnParticle(
                    Particle.END_ROD,
                    props.at(x, CavernLair.ceiling(x, z) * (.3 + .6 * Math.random()), z),
                    1,
                    .5,
                    .5,
                    .5,
                    0);
        }
    }

    private void acts() {
        int t = fight.at();
        switch (act) {
            case ENTER -> enters(t);
            case WATCH -> {
                if (clock % 47 == 0) head(Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 1.6, .6);
            }
            case ROLL -> rolls(t);
            case EYE -> looks(t);
            case VOLLEY -> shoots(t);
            case STARS -> slams(t);
            case CROSS -> crosses(t);
            case MAZE -> maze(t);
            case GEODE -> geode(t);
            case COLLAPSE -> collapses(t);
            case RAGE -> rages(t);
            case STUN -> stunned(t);
        }
        if (fight.tired() && !open) cools();
        open = fight.tired();
    }

    /** His light goes out, and he sinks. */
    private void cools() {
        head(Sound.BLOCK_BEACON_DEACTIVATE, 4, .8);
        head(Sound.BLOCK_FIRE_EXTINGUISH, 2, .5);
        head(Sound.ENTITY_WARDEN_TENDRIL_CLICKS, 3, .5);
        props.puff(props.at(motion.x, 4, motion.z), "bestia_kurz", 0xd9d2e4, 6, 5, 4, 16, false);
    }

    // ---------------------------------------------------------------- how he comes

    private void enters(int t) {
        double x = motion.x, z = motion.z;
        if (t < UNFOLDS) {
            if (t % 12 == 2) head(Sound.ENTITY_WARDEN_HEARTBEAT, 4, .6 + .006 * t);
            if (t % 3 == 0) crumbs(3);
            if (t >= CRACKS && (t - CRACKS) % 7 == 0) {
                double way = 2.4 * t;
                Vector3f at = new Vector3f((float) (x + BALL * Math.sin(way)), 3, (float) (z + BALL * Math.cos(way)));
                props.sparks(at, 8, .2, .12);
                props.rubble(at.x, at.y, at.z, Material.TUFF, 24, .5);
                props.splash("cracks", x, z, 6 + .2 * (t - CRACKS), 2, 90, 0x2b2338);
                head(Sound.BLOCK_DEEPSLATE_BREAK, 4, .5);
                breaks(x, 3, z, 2, .7);
            }
            if (t >= CRACKS) props.gathers(new Vector3f((float) x, 3, (float) z), 6 + .35 * (t - CRACKS));
            return;
        }
        if (t == UNFOLDS) {
            props.gathers(null, 0);
            bursts(x, z);
            head(Sound.BLOCK_BEACON_ACTIVATE, 4, .6);
        }
        if (t == CitadelFight.RISES - 8) roars(5, 1);
        if (t == CLASH) {
            Vector3f fist = body.point("fist_r", 0, 0, 0);
            Vector3f both = fist.lerp(body.point("fist_l", 0, 0, 0), .5f);
            flash(both.x, both.y, both.z);
            props.sparks(both, 24, .4, .3);
            props.splash("shock", x, z, 22, 6, 12, props.color());
            head(Sound.BLOCK_ANVIL_LAND, 3, .5);
            head(Sound.ENTITY_IRON_GOLEM_ATTACK, 4, .5);
            crumbs(24);
        }
    }

    /** His shell flies apart in a cloud of stone and crystal. */
    private void bursts(double x, double z) {
        flash(x, 3, z);
        props.bursts(x, 3, z, 9, 12, 8);
        props.dust(x, z, 9);
        props.splash("shock", x, z, 26, 6, 12, props.color());
        props.puff(props.at(x, 3, z), "geoda_olsnienie", props.color(), 13, 13, 2, 9, false);
        head(Sound.ENTITY_GENERIC_EXPLODE, 4, .6);
        breaks(x, 3, z, 5, .6);
    }

    // ---------------------------------------------------------------- his blows

    private void rolls(int t) {
        if (t == SHUTS - 1) bangs(4, 1);
        int until = fight.leaves - t;
        if (t > SHUTS && until > 0) {
            // He spins on the spot, faster and faster.
            if (until % 4 == 0) head(Sound.BLOCK_GRINDSTONE_USE, 3, .5 + .9 * (1 - until / 32.0));
            if (t % 5 == 0) {
                Leg first = fight.legs.getFirst();
                props.dust(motion.x - 2 * Math.sin(first.way()), motion.z - 2 * Math.cos(first.way()), 3.4);
            }
        }
        if (until == 0) {
            head(Sound.ENTITY_BREEZE_JUMP, 4, .5);
            roars(3, 1.2);
        }
        if (until >= 0 || fight.legs.isEmpty()) {
            dazes(t);
            return;
        }
        if (fight.leg != leg) {
            // Off the wall like a ball, and what he hits breaks.
            leg = fight.leg;
            Leg on = fight.legs.get(leg);
            double x = on.x(0), z = on.z(0), far = Math.max(1, Math.hypot(x, z)), k = 1 + BALL / far;
            thump(x, z, 4);
            breaks(x * k, 3, z * k, 4, .8);
            props.bursts(x * k, 3, z * k, 6, 6, 6);
            props.dust(x * k, z * k, 7);
            props.splash("cracks", x, z, 7, 2, 60, 0x2b2338);
            flash(x * k, 3, z * k);
            crumbs(10);
        } else if (t < fight.weary()) {
            if (t % 3 == 0) {
                head(Sound.ENTITY_RAVAGER_STEP, 3, .5);
                head(Sound.BLOCK_DEEPSLATE_BREAK, 1.6, .5);
            }
            if (t % 4 == 0) props.dust(motion.x, motion.z, 4.4);
            props.rubble(motion.x, .2, motion.z, Material.TUFF, 8, .8);
        }
        dazes(t);
    }

    /** Stars go round his head as long as he does not know where he is. */
    private void dazes(int t) {
        boolean dazed = fight.tired() && fight.length() - t > 14;
        props.stars(dazed, dazed ? body.point("helm", 0, 10, 0) : null, 2);
        if (dazed && t % 15 == 0) head(Sound.ENTITY_WARDEN_TENDRIL_CLICKS, 3, .6);
    }

    private void looks(int t) {
        if (t == 4) head(Sound.ENTITY_ENDER_EYE_LAUNCH, 4, .5);
        if (t == AIMS) head(Sound.BLOCK_BEACON_POWER_SELECT, 4, 1.4);
        hums(t, 1.7);
    }

    /** Beams that turn hum all the time, and louder once they burn. */
    private void hums(int t, double pitch) {
        int until = fight.sets() - t;
        if (fight.beams() == 0) return;
        if (until > 0 && until % 6 == 0) head(Sound.BLOCK_NOTE_BLOCK_BIT, 2, 1.6 - .02 * until);
        if (until == 0) {
            head(Sound.ENTITY_WARDEN_SONIC_BOOM, 1.6, 1.7);
            head(Sound.BLOCK_BEACON_ACTIVATE, 4, 1.6);
        }
        if (until <= 0 && until % 7 == 0) head(Sound.ENTITY_BEE_LOOP_AGGRESSIVE, 3, .5);
        if (until <= 0 && until % 20 == 0) head(Sound.BLOCK_BEACON_AMBIENT, 4, pitch);
    }

    private void shoots(int t) {
        if (t == AIMS - 6) {
            head(Sound.BLOCK_HEAVY_CORE_PLACE, 3, .8);
            head(Sound.ITEM_CROSSBOW_LOADING_END, 3, .5);
        }
        if (t == AIMS) shot = 0;
        if (fight.shot > shot) {
            shot = fight.shot;
            head(Sound.ENTITY_WARDEN_SONIC_BOOM, 2, 1.8);
            head(Sound.ENTITY_FIREWORK_ROCKET_LARGE_BLAST, 3, .6);
            head(Sound.BLOCK_AMETHYST_CLUSTER_BREAK, 4, .8);
        }
        int until = fight.impact() - t;
        if (t < AIMS || until <= 0 || t >= fight.weary()) return;
        if (until % 4 == 0) head(Sound.BLOCK_NOTE_BLOCK_BIT, 2, Math.max(.5, 1.5 - .04 * until));
    }

    private void slams(int t) {
        int until = fight.impact() - t;
        if (until == 14) head(Sound.ITEM_ARMOR_EQUIP_NETHERITE, 4, .5);
        if (until == 5) head(Sound.ENTITY_PLAYER_ATTACK_SWEEP, 4, .5);
        if (until == 0) {
            for (int side = -1; side < 2; side += 2) props.strikes(fight.fistX(side), fight.fistZ(side));
            thump(motion.x, motion.z, 4);
            crumbs(12);
        }
        for (Star star : fight.stars) {
            int left = star.hit() - fight.now();
            if (star.born() == fight.now()) noise(star.x(), 0, star.z(), Sound.BLOCK_AMETHYST_CLUSTER_PLACE, 3, .7);
            if (left > 0 && left < 25 && left % 6 == 0)
                noise(star.x(), 1, star.z(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 2, 1.8 - .04 * left);
            if (left != 0) continue;
            breaks(star.x(), 1, star.z(), 3, 1.1);
            noise(star.x(), 1, star.z(), Sound.ENTITY_FIREWORK_ROCKET_LARGE_BLAST, 2, .8);
        }
        if (fight.sticks() && t % 11 == 0) {
            // He pulls, but they do not come out.
            head(Sound.BLOCK_DEEPSLATE_HIT, 3, .5);
            head(Sound.ENTITY_WARDEN_TENDRIL_CLICKS, 2, .6);
        }
        if (until < 0 && t == fight.length() - 16) {
            for (int side = -1; side < 2; side += 2)
                props.rubble(fight.fistX(side), .3, fight.fistZ(side), Material.TUFF, 40, .8);
            head(Sound.BLOCK_DEEPSLATE_BREAK, 4, .6);
        }
    }

    private void crosses(int t) {
        if (t == THERE - 4) bangs(3, .8);
        if (t == THERE + 6) {
            props.splash("cracks", 0, 0, 13, 4, 160, 0x2b2338);
            thump(0, 0, 3);
        }
        hums(t, 1.3);
        if (fight.halts() && t % 5 == 0) head(Sound.BLOCK_BELL_RESONATE, 3, 1.4);
    }

    // ---------------------------------------------------------------- the labyrinth of light

    private void maze(int t) {
        if (t == THERE - 6) {
            head(Sound.ENTITY_BREEZE_JUMP, 4, .5);
            head(Sound.BLOCK_BEACON_ACTIVATE, 4, .7);
            props.dust(0, 0, 8);
        }
        int seen = fight.traced(), left = fight.impact() - t;
        if (seen > traced) {
            // The light runs from crystal to crystal, and each of them rings a little higher.
            CitadelFight.Chord chord = fight.path.get(seen - 1);
            double x = chord.x(1), z = chord.z(1), note = .75 * Math.pow(2, 2 * (seen - 1) / 12.0);
            noise(x, 2, z, Sound.BLOCK_NOTE_BLOCK_CHIME, 5, note);
            noise(x, 2, z, Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 5, note);
            props.sparks(new Vector3f((float) x, 1.6f, (float) z), 8, .3, .06);
        }
        traced = seen;
        if (seen > 0 && left == 14) head(Sound.ENTITY_WARDEN_SONIC_CHARGE, 5, 1.7);
        if (t == fight.blazes - CitadelFight.BLAZES) {
            noise(0, 2, 0, Sound.ENTITY_WARDEN_SONIC_BOOM, 5, 1.1);
            noise(0, 2, 0, Sound.ENTITY_LIGHTNING_BOLT_IMPACT, 4, 1.4);
            noise(0, 2, 0, Sound.ENTITY_GENERIC_EXPLODE, 2, 1.3);
            for (CitadelFight.Chord chord : fight.burning) {
                double x = chord.x(1), z = chord.z(1);
                flash(x, 1.6, z);
                for (int i = 1; i < 6; i++)
                    props.sparks(new Vector3f((float) chord.x(i / 6.0), .5f, (float) chord.z(i / 6.0)), 2, .3, .05);
            }
        }
        if (t < fight.blazes && t % 7 == 0) noise(0, 2, 0, Sound.ENTITY_BEE_LOOP_AGGRESSIVE, 3, .5);
        if (fight.round < fight.rounds) return;
        if (left == 26) roars(4, .8);
        if (left == 10) {
            head(Sound.ENTITY_PLAYER_ATTACK_SWEEP, 5, .5);
            head(Sound.ITEM_TRIDENT_RIPTIDE_3, 3, .5);
        }
    }

    // ---------------------------------------------------------------- the shell and the song of the crystals

    private void geode(int t) {
        if (t == THERE - 2) {
            bangs(5, .8);
            props.dust(0, 0, 8);
            thump(0, 0, 3);
        }
        if (t == GROWS)
            for (Crystal crystal : fight.crystals) {
                noise(crystal.x, 0, crystal.z, Sound.BLOCK_AMETHYST_CLUSTER_PLACE, 4, .6);
                noise(crystal.x, 0, crystal.z, Sound.BLOCK_DEEPSLATE_BREAK, 4, .6);
            }
        if (t <= SINGS) return;
        if (fight.sounds() != null && fight.sounding() == 0) sings(fight.sounds(), 5);
        if (fight.sings == fight.now() + 24) spoils();
        if (fight.sung > sung) {
            for (Crystal crystal : fight.crystals)
                if (crystal.broke >= fight.now() - 1) {
                    breaks(crystal.x, 2, crystal.z, 4, 1);
                    noise(crystal.x, 1, crystal.z, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.4, .8 + .2 * fight.sung);
                    // The light that was in it goes back to him, and his shell cracks.
                    Vector3f from = new Vector3f((float) crystal.x, 2, (float) crystal.z);
                    props.streams(from, new Vector3f(0, (float) BALL, 0), props.color(), 24, 14);
                }
            grinds(4, 1.2);
            if (fight.sung == CitadelFight.VOICES)
                for (double note : NOTES) head(Sound.BLOCK_NOTE_BLOCK_CHIME, 4, note);
        }
        sung = fight.sung;
        if (sung == CitadelFight.VOICES) {
            int left = fight.length() - t;
            props.gathers(new Vector3f(0, (float) BALL, 0), 13 - left * .4);
            if (t % 3 == 0) breaks(0, 3, 0, 3, .6 + .03 * (12 - left));
            return;
        }
        int until = fight.impact() - t;
        if (fight.impact() == NEVER || until < 0) return;
        if (t >= fight.time) dooms(t, until);
        else if (until % 7 == 0 && until > 0) head(Sound.BLOCK_NOTE_BLOCK_BIT, 1.6, 1.3 - .02 * until);
        if (until == 1 && t < fight.time) {
            head(Sound.ENTITY_WARDEN_SONIC_BOOM, 1.6, 1.8);
            head(Sound.ENTITY_FIREWORK_ROCKET_LARGE_BLAST, 2, .7);
        }
    }

    /** One of the crystals was hit out of turn, and all of them are whole again. */
    private void spoils() {
        for (Crystal crystal : fight.crystals) {
            CitadelProps.Voice voice = props.voice(crystal);
            if (crystal.struck != fight.now() || voice == null) continue;
            voice.rings(false);
            flash(crystal.x, 2, crystal.z);
            props.splash("shock", crystal.x, crystal.z, 9, 4, 9, 0xff3b30);
            noise(crystal.x, 1, crystal.z, Sound.BLOCK_NOTE_BLOCK_DIDGERIDOO, 4, .5);
            noise(crystal.x, 1, crystal.z, Sound.ENTITY_GENERIC_EXPLODE, 2, 1.4);
        }
        sung = 0;
        noise(0, 1, 0, Sound.BLOCK_AMETHYST_CLUSTER_PLACE, 4, .6);
    }

    /** Nobody has opened his shell in time. */
    private void dooms(int t, int until) {
        if (t == fight.time) {
            roars(5, .8);
            head(Sound.ENTITY_WARDEN_SONIC_CHARGE, 5, .8);
        }
        props.gathers(until == 0 ? null : new Vector3f(0, (float) BALL, 0), until == 0 ? 0 : 15 - .25 * until);
        if (until != 0) return;
        props.splash("shock", 0, 0, 44, 7, 13, props.color());
        props.puff(props.at(0, 4, 0), "geoda_olsnienie", props.color(), 26, 26, 3, 10, false);
        flash(0, 5, 0);
        head(Sound.ENTITY_WARDEN_SONIC_BOOM, 5, .6);
        head(Sound.ENTITY_GENERIC_EXPLODE, 5, .5);
        crumbs(40);
    }

    // ---------------------------------------------------------------- the cave-in and the cannon

    private void collapses(int t) {
        if (t == THERE) head(Sound.ENTITY_WARDEN_SONIC_CHARGE, 4, 1.4);
        if (t == BREAKS) {
            // All his cannons shoot at the ceiling at once.
            for (int i = 1; i <= CitadelMotion.CANNONS; i++) {
                Vector3f from = body.point("cannon" + i, 0, 9, 0);
                double x = 2.2 * from.x, z = 2.2 * from.z;
                props.fires(from, new Vector3f((float) x, (float) CavernLair.ceiling(x, z), (float) z));
            }
            head(Sound.ENTITY_WARDEN_SONIC_BOOM, 5, .8);
            head(Sound.ENTITY_GENERIC_EXPLODE, 5, .5);
            noise(0, 24, 0, Sound.BLOCK_DEEPSLATE_BREAK, 6, .5);
            crumbs(60);
        }
        for (Fall fall : fight.falls) {
            int left = fall.hit() - fight.now();
            if (left == 16) noise(fall.x(), 8, fall.z(), Sound.BLOCK_POINTED_DRIPSTONE_FALL, 3, .6);
            else if (left == 8) noise(fall.x(), 4, fall.z(), Sound.ENTITY_PLAYER_ATTACK_SWEEP, 2, .6);
        }
        for (Fall fall : props.down) {
            noise(fall.x(), 0, fall.z(), Sound.ITEM_TRIDENT_HIT_GROUND, 3, .6);
            noise(fall.x(), 0, fall.z(), Sound.BLOCK_DEEPSLATE_BREAK, 3, .6);
            if (!fall.big()) breaks(fall.x(), 1, fall.z(), 1.6, 1.2);
        }
        int until = fight.impact() - t;
        if (fight.round > fired) {
            fired = fight.round;
            props.gathers(null, 0);
            Vector3f mouth = mouth();
            flash(mouth.x, mouth.y, mouth.z);
            props.splash("shock", 0, 0, 16, 5, 11, props.color());
            head(Sound.ENTITY_WARDEN_SONIC_BOOM, 5, .8);
            head(Sound.ENTITY_GENERIC_EXPLODE, 4, .7);
            for (Spike spike : fight.spikes) if (spike.broke == fight.now()) breaks(spike.x, 2, spike.z, 4, .6);
            crumbs(20);
        }
        if (t < fight.charges || until <= 0) return;
        // The light in his cannon grows, and the noise with it.
        props.gathers(mouth(), 1 + 4 * Math.max(0, 1 - until / 60.0));
        if (t == fight.charges) head(Sound.ENTITY_WARDEN_SONIC_CHARGE, 5, .7);
        if (until % 5 == 0) head(Sound.BLOCK_NOTE_BLOCK_BIT, 3, .5 + 1.2 * Math.max(0, 1 - until / 64.0));
        if (until == LOCKS) {
            head(Sound.BLOCK_BEACON_POWER_SELECT, 5, 1.8);
            head(Sound.ITEM_CROSSBOW_LOADING_END, 4, .5);
        }
    }

    /** Where the light of his cannon gathers. */
    private Vector3f mouth() {
        double way = motion.yaw;
        return new Vector3f((float) (motion.x + 4 * Math.sin(way)), (float) CitadelProps.MUZZLE, (float)
                (motion.z + 4 * Math.cos(way)));
    }

    // ---------------------------------------------------------------- his rage, and when he is dazed

    private void rages(int t) {
        if (t < BURST) {
            if (t % 5 == 0) {
                head(Sound.ENTITY_WARDEN_HEARTBEAT, 5, .6 + .03 * t);
                breaks(motion.x, 3, motion.z, 3, .5 + .02 * t);
                crumbs(6);
            }
            props.gathers(new Vector3f((float) motion.x, (float) motion.y, (float) motion.z), 5 + .45 * t);
        }
        if (t != BURST) return;
        props.gathers(null, 0);
        body.rage();
        props.rages();
        room.secondPhase();
        bursts(motion.x, motion.z);
        props.splash("shock", motion.x, motion.z, 40, 9, 15, props.color());
        for (int i = 0; i < 18; i++) {
            double way = i * Math.PI / 9;
            props.thorn(motion.x + 6 * Math.sin(way), motion.z + 6 * Math.cos(way), 1.5, i % 3);
        }
        crumbs(50);
        roars(5, .8);
        head(Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 3, .7);
    }

    /** He can do no more after one of his feats. */
    private void falls() {
        switch (last) {
            case MAZE -> {
                // He comes down from the ceiling like a stone.
                props.crashes(0, 0, CRASH);
                flash(0, 2, 0);
                thump(0, 0, 5);
                head(Sound.ENTITY_GENERIC_EXPLODE, 5, .5);
                breaks(0, 1, 0, 4, .7);
                crumbs(40);
            }
            case GEODE -> {
                bursts(motion.x, motion.z);
                roars(3, 1.4);
            }
            default -> cools();
        }
    }

    private void stunned(int t) {
        boolean dazed = t > 8 && t < fight.length() - 16;
        props.stars(dazed, dazed ? body.point("helm", 0, 10, 0) : null, 2);
        if (!dazed) return;
        if (t % 14 == 0) head(Sound.ENTITY_WARDEN_TENDRIL_CLICKS, 3, .5);
        if (t % 10 == 0) {
            // Something in him is broken: sparks jump out of his heart.
            props.sparks(new Vector3f((float) motion.x, (float) motion.y, (float) motion.z), 6, .5, .1);
            head(Sound.BLOCK_AMETHYST_BLOCK_CHIME, 3, .6);
        }
    }

    // ---------------------------------------------------------------- his end

    @Override
    void dies() {
        roars(5, .6);
        head(Sound.ENTITY_WARDEN_DEATH, 4, .6);
        flash(motion.x, motion.y, motion.z);
    }

    @Override
    void dying() {
        props.flies();
        for (int i = 0; i < SHELLS.size(); i++) if (dead == SHELLS_FALL[i]) drops(middle(SHELLS.get(i)), 5.4, 4);
        for (int side = 0; side < 2; side++) {
            String to = side == 0 ? "_r" : "_l";
            if (dead == FISTS_FALL[side]) drops(body.point("fist" + to, 0, 0, 0), 3.4, 1);
            if (dead == TOWERS_FALL[side]) drops(body.point("tower" + to, 0, 0, 0), 3.8, 2);
        }
        for (int i = 0; i < CitadelMotion.CANNONS; i++) {
            if (dead != CANNON_FALLS + EACH * i) continue;
            Vector3f at = body.point("cannon" + (i + 1), 0, 0, 0);
            noise(at.x, 0, at.z, Sound.BLOCK_AMETHYST_BLOCK_FALL, 4, .6);
            noise(at.x, 0, at.z, Sound.BLOCK_NOTE_BLOCK_CHIME, 2, NOTES[i % 3] * (i < 3 ? 1 : .5));
            props.sparks(new Vector3f(at.x, .4f, at.z), 6, .5, .05);
        }
        if (dead == HEAD_FALLS) drops(body.point("helm", 0, 0, 0), 3.8, 2);
        heart();
        if (dead > BURSTS) turns(NOON, DAWNS);
    }

    /** One of his parts hits the floor. */
    private void drops(Vector3f at, double wide, int chips) {
        props.dust(at.x, at.z, wide);
        props.splash("cracks", at.x, at.z, 1.2 * wide, 2, 100, 0x2b2338);
        props.bursts(at.x, .8, at.z, chips, chips, .8 * wide);
        noise(at.x, 0, at.z, Sound.ITEM_MACE_SMASH_GROUND_HEAVY, Math.min(4, .8 * wide), .6);
        noise(at.x, 0, at.z, Sound.BLOCK_DEEPSLATE_BREAK, 4, .5);
    }

    /** Only his heart still hangs there. It beats faster and faster, bursts, and a tree of crystal grows out of it. */
    private void heart() {
        double x = motion.x, z = motion.z;
        Vector3f at = new Vector3f((float) x, (float) motion.y, (float) z);
        int left = BURSTS - dead;
        if (left > 0 && dead >= HEAD_FALLS) {
            props.gathers(at, 4 + .35 * (BURSTS - left - HEAD_FALLS));
            if (left % (left > 12 ? 8 : 4) == 0) {
                head(Sound.ENTITY_WARDEN_HEARTBEAT, 5, 1.6 - .03 * left);
                props.sparks(at, 5, .4, .08);
            }
        }
        if (left == 0) {
            props.gathers(null, 0);
            body.hide("heart");
            body.hide("core");
            flash(x, motion.y, z);
            props.puff(props.at(x, motion.y, z), "geoda_olsnienie", props.color(), 20, 20, 3, 10, false);
            props.splash("shock", x, z, 34, 7, 14, props.color());
            props.bursts(x, motion.y, z, 12, 0, 9);
            props.grows(x, z);
            breaks(x, 3, z, 5, .7);
            head(Sound.ENTITY_GENERIC_EXPLODE, 4, .7);
            for (double note : NOTES) head(Sound.BLOCK_NOTE_BLOCK_CHIME, 4, note);
        }
        if (left < 0) tree(x, z, -left);
    }

    /** @param grown so many ticks ago his heart has burst */
    private void tree(double x, double z, int grown) {
        if (grown < CROWNS + 10 && grown % 4 == 0) head(Sound.BLOCK_AMETHYST_CLUSTER_PLACE, 4, .6 + .02 * grown);
        int crown = (grown - CROWNS) / CROWN;
        if (grown >= CROWNS && (grown - CROWNS) % CROWN == 0 && crown < 5) {
            props.crowns(x, z, crown);
            head(Sound.BLOCK_AMETHYST_CLUSTER_BREAK, 4, .7 + .1 * crown);
        }
        int i = (grown - BLOSSOMS) / BLOSSOM;
        if (grown < BLOSSOMS || (grown - BLOSSOMS) % BLOSSOM != 0 || i >= REMAINS.size()) return;
        Vector3f to = props.blossom(x, z, i);
        for (String bone : REMAINS.get(i)) {
            Vector3f from = middle(bone);
            body.hide(bone);
            props.sparks(from, 14, 1, .08);
            props.streams(from, to, props.color(), 16, 14);
        }
        props.blooms(to, i);
        head(Sound.BLOCK_NOTE_BLOCK_CHIME, 3, NOTES[i % 3] * (i < 3 ? .5 : i < 6 ? 1 : 1.189));
        head(Sound.BLOCK_AMETHYST_BLOCK_CHIME, 3, .8 + .1 * i);
    }

    /** All models of this fight, for the check of the resource pack. */
    static List<String> models() {
        List<String> out = new ArrayList<>(LOOK.models());
        out.addAll(CitadelProps.models());
        return out;
    }
}
