package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Lair.SUMMIT;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.DuelFight.Fall;
import pl.mchosting.server.legendy.VeyraFight.Act;
import pl.mchosting.server.legendy.VeyraFight.Chain;
import pl.mchosting.server.legendy.VeyraFight.Gust;
import pl.mchosting.server.legendy.VeyraFight.Lane;
import pl.mchosting.server.legendy.VeyraFight.Mast;
import pl.mchosting.server.legendy.VeyraFight.Orb;
import pl.mchosting.server.legendy.VeyraFight.Quill;
import pl.mchosting.server.legendy.VeyraFight.Rock;

/**
 * What there is on the summit besides Veyra herself: her lightning in the air and on the floor, the feathers that stick
 * there, the rocks one hides behind from the storm, the ball of lightning and the masts it has to be led to. The models
 * are made by {@code resourcepack/legendy_summit.py}.
 */
final class VeyraProps extends DuelProps {
    /** What the models are called after {@code summit_}. */
    static final List<String> MODELS = List.of("rock", "stone", "mast", "mast_on", "quill");

    /** The light of her lightning. */
    static final int SPARK = 0x9feaff;

    private static final int PLAIN = 0xffffff, GOLD = RigBoss.OPEN, SAFE = 0x58ff7a;
    /** Blocks to a side of a model that is one block large. */
    private static final float ROCK = 1.2f, MAST = 2.4f, QUILL = 1.3f;
    /** How far behind its rock the middle of a shade is. */
    private static final double LEE = 2.7;

    private final VeyraFight fight;
    /** Where her hands are, for the feathers that fly out of her wings. */
    Vector3f right = new Vector3f(), left = new Vector3f();

    private final Map<Fall, Flight> falls = new IdentityHashMap<>();
    private final Map<Rock, Boulder> rocks = new IdentityHashMap<>();
    private final Map<Quill, ItemDisplay> quills = new IdentityHashMap<>();
    private final Map<Mast, Tower> masts = new IdentityHashMap<>();
    private final Map<Orb, Ball> orbs = new IdentityHashMap<>();
    private final Map<Lane, List<ItemDisplay>> lanes = new IdentityHashMap<>();
    /** What glides away on its own, and the tick in which it is gone. */
    private final Map<ItemDisplay, Integer> leaving = new IdentityHashMap<>();

    private final List<ItemDisplay> fence = new ArrayList<>(), shades = new ArrayList<>();
    /** The lights over the shades. */
    private final Map<Rock, ItemDisplay> beams = new IdentityHashMap<>();

    private Chain chain;
    private Gust gust;

    /** @param middle the middle of the arena, on the floor */
    VeyraProps(Location middle, VeyraFight fight) {
        super(middle, fight);
        this.fight = fight;
    }

    @Override
    void follow() {
        falls();
        quills();
        rocks();
        gust();
        fence();
        masts();
        orbs();
        lanes();
        leaving.entrySet().removeIf(entry -> {
            if (clock < entry.getValue()) return false;
            entry.getKey().remove();
            return true;
        });
    }

    // ---------------------------------------------------------------- lightning

    /** Lightning out of the sky, about so many blocks wide. */
    void bolt(double x, double z, double size) {
        puff(at(x, 0, z), "klasyka_grom", PLAIN, size, size * 2.6, 1, 8, true);
        splash("crackle", x, z, size * .9, 2, 12, SPARK);
        splash("piorun_osmalenie", x, z, size * .5, 1, 40, PLAIN);
        world.spawnParticle(Particle.ELECTRIC_SPARK, at(x, .4, z), 24, size * .16, .4, size * .16, .4);
        world.playSound(at(x, 0, z), Sound.ENTITY_LIGHTNING_BOLT_IMPACT, 1.6f, 1.2f);
    }

    /** Lightning that jumps from one spot to another, wherever they are. */
    void arc(Vector3f from, Vector3f to, double wide, int stays) {
        leaving.put(link(from, to, wide, wide, "klasyka_prad"), clock + stays);
    }

    /** A picture of lightning between two spots; {@code wide} and {@code high} are what it measures across its way. */
    private ItemDisplay link(Vector3f from, Vector3f to, double wide, double high, String shape) {
        Vector3f way = new Vector3f(to).sub(from);
        // The picture lies along z, and its two sheets cross at an angle.
        double yaw = Math.atan2(way.x, way.z), nose = -Math.atan2(way.y, Math.hypot(way.x, way.z));
        Transformation how = new Transformation(
                new Vector3f(),
                new Quaternionf().rotateY((float) yaw).rotateX((float) nose),
                new Vector3f((float) (wide / .38), (float) (high / .32), way.length()),
                new Quaternionf());
        return paint(shape, PLAIN, (from.x + to.x) / 2, (from.y + to.y) / 2, (from.z + to.z) / 2, how);
    }

    private ItemDisplay paint(String shape, int color, double x, double y, double z, Transformation how) {
        return world.spawn(at(x, y, z), ItemDisplay.class, e -> {
            e.setPersistent(false);
            e.setItemStack(WeaponItems.shape(shape, color));
            e.setBrightness(new Display.Brightness(15, 15));
            e.setTransformation(how);
        });
    }

    /** Dust and splinters of the floor. */
    void rubble(double x, double z, int count, double wide) {
        world.spawnParticle(
                Particle.BLOCK, at(x, .3, z), count, wide, wide * .3, wide, Material.CALCITE.createBlockData());
        world.spawnParticle(Particle.CLOUD, at(x, .3, z), count / 5, wide, .1, wide, .08);
    }

    // ---------------------------------------------------------------- what comes down

    /** Something on its way to the floor: a rock, a feather, or nothing but the sign for lightning. */
    private final class Flight {
        private static final int STEP = 3;
        /** Ticks a rock is seen to fall. */
        private static final int DROPS = 15;

        final Fall fall;
        final DangerMarks.Circle circle;
        final boolean feather;
        private final Vector3f from;
        private final int start;
        private ItemDisplay body;

        Flight(Fall fall, int now) {
            this.fall = fall;
            circle = new DangerMarks.Circle(at(fall.x(), 0, fall.z()), fall.radius(), now);
            feather = fight.act() == Act.QUILLS;
            start = fall.big() ? Math.max(now, fall.hit() - DROPS) : now;
            Vector3f hand = Math.hypot(right.x - fall.x(), right.z - fall.z())
                            < Math.hypot(left.x - fall.x(), left.z - fall.z())
                    ? right
                    : left;
            from = feather
                    ? new Vector3f(hand)
                    : new Vector3f((float) (fall.x() - 9 * fight.windX()), 44, (float) (fall.z() - 9 * fight.windZ()));
        }

        private Vector3f where(int now) {
            float k = Math.clamp((now - start) / (float) Math.max(1, fall.hit() - start), 0, 1);
            // The feathers go up before they come down.
            return new Vector3f(from)
                    .lerp(new Vector3f((float) fall.x(), 0, (float) fall.z()), k)
                    .add(0, feather ? 46 * k * (1 - k) : 0, 0);
        }

        private Transformation held(int now) {
            if (!feather)
                return new Transformation(
                        where(now).add(0, ROCK, 0),
                        new Quaternionf().rotateY(now * .1f).rotateX((fall.hit() - now) * .09f),
                        new Vector3f(ROCK),
                        new Quaternionf());
            Vector3f way = where(now + 1).sub(where(now - 1));
            if (way.length() < .01) way.set(0, -1, 0);
            return new Transformation(
                    where(now),
                    new Quaternionf().rotationTo(new Vector3f(0, -1, 0), way.normalize()),
                    new Vector3f(QUILL),
                    new Quaternionf());
        }

        void step(int now) {
            int left = fall.hit() - now;
            if (left % 5 == 0 && left > 0) circle.grow(1 - (left - 5) / (float) (fall.hit() - fall.born()), 5);
            if (!feather && !fall.big()) {
                // The air crackles where lightning is about to strike.
                if (now % 3 == 0)
                    world.spawnParticle(Particle.ELECTRIC_SPARK, at(fall.x(), .3, fall.z()), 2, .5, .5, .5);
                return;
            }
            if (now < start) return;
            if (body == null) {
                body = world.spawn(middle, ItemDisplay.class, e -> {
                    e.setPersistent(false);
                    e.setItemStack(item(feather ? "summit_quill" : "summit_rock"));
                    e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
                    e.setBrightness(new Display.Brightness(15, 15));
                    e.setTransformation(held(now));
                });
                return;
            }
            if ((now - start) % STEP == 1) glide(body, held(now + STEP), STEP);
            Vector3f at = where(now);
            if (now % 2 == 0)
                world.spawnParticle(
                        feather ? Particle.ELECTRIC_SPARK : Particle.CLOUD, at(at.x, at.y, at.z), 2, .2, .2, .2, .02);
        }

        void lands() {
            if (fall.big()) {
                splash("shock", fall.x(), fall.z(), 7, 5, 10, PLAIN);
                rubble(fall.x(), fall.z(), 60, 1.2);
                world.playSound(at(fall.x(), 0, fall.z()), Sound.ITEM_MACE_SMASH_GROUND_HEAVY, 1.6f, .6f);
                world.playSound(at(fall.x(), 0, fall.z()), Sound.BLOCK_STONE_BREAK, 1.6f, .5f);
            } else if (feather) {
                rubble(fall.x(), fall.z(), 18, .4);
                splash("crackle", fall.x(), fall.z(), 3, 2, 10, SPARK);
                world.playSound(at(fall.x(), 0, fall.z()), Sound.ITEM_TRIDENT_HIT_GROUND, 1.5f, .7f);
            } else bolt(fall.x(), fall.z(), 5);
        }

        void remove() {
            circle.remove();
            if (body != null) body.remove();
        }
    }

    private void falls() {
        int now = fight.now();
        for (Fall fall : fight.falls)
            if (now < fall.hit() && !falls.containsKey(fall)) falls.put(fall, new Flight(fall, now));
        for (Iterator<Map.Entry<Fall, Flight>> it = falls.entrySet().iterator(); it.hasNext(); ) {
            var entry = it.next();
            Fall fall = entry.getKey();
            Flight flight = entry.getValue();
            boolean flies = fall.hit() > now;
            if (flies) flight.step(now);
            if (flies && fight.falls.contains(fall)) continue;
            it.remove();
            flight.remove();
            if (!flies) flight.lands();
        }
    }

    // ---------------------------------------------------------------- her feathers

    private void quills() {
        for (Quill quill : fight.quills) quills.computeIfAbsent(quill, this::sticks);
        quills.entrySet().removeIf(entry -> {
            if (fight.quills.contains(entry.getKey())) {
                if (Math.random() < .08) {
                    Quill quill = entry.getKey();
                    world.spawnParticle(Particle.ELECTRIC_SPARK, at(quill.x(), 1.6, quill.z()), 3, .2, .8, .2, .1);
                }
                return false;
            }
            // Dug up by the lightning, they fly apart.
            ItemDisplay body = entry.getValue();
            world.spawnParticle(
                    Particle.ELECTRIC_SPARK,
                    at(entry.getKey().x(), 1, entry.getKey().z()),
                    16,
                    .3,
                    .8,
                    .3,
                    .4);
            body.remove();
            return true;
        });
        if (chain != fight.chain) {
            // When it has struck it is gone the very same tick.
            if (chain != null && fight.now() >= chain.hit()) strikes();
            chain = fight.chain;
            if (chain != null) world.playSound(middle, Sound.BLOCK_BEACON_POWER_SELECT, 3, 1.6f);
        }
        if (chain == null) return;
        // The first sign of the way the lightning will take: thin threads from feather to feather.
        int left = chain.hit() - fight.now();
        if (left % 6 == 0 && left <= 24) chain(.3, 4);
    }

    private void strikes() {
        chain(2.4, 7);
        for (Quill quill : chain.quills()) {
            splash("crackle", quill.x(), quill.z(), 4.4, 2, 10, SPARK);
            world.playSound(at(quill.x(), 0, quill.z()), Sound.ENTITY_LIGHTNING_BOLT_IMPACT, 1.2f, 1.5f);
        }
    }

    private ItemDisplay sticks(Quill quill) {
        float lean = .16f, way = (float) (quill.x() * 2.1 + quill.z());
        return world.spawn(at(quill.x(), 0, quill.z()), ItemDisplay.class, e -> {
            e.setPersistent(false);
            e.setItemStack(item("summit_quill"));
            e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            e.setBrightness(new Display.Brightness(15, 15));
            e.setTransformation(new Transformation(
                    new Vector3f(0, QUILL * 1.25f, 0),
                    new Quaternionf().rotateY(way).rotateX(lean),
                    new Vector3f(QUILL),
                    new Quaternionf()));
        });
    }

    private void chain(double wide, int stays) {
        for (int i = 1; i < chain.quills().size(); i++) {
            Quill a = chain.quills().get(i - 1), b = chain.quills().get(i);
            arc(
                    new Vector3f((float) a.x(), 1.1f, (float) a.z()),
                    new Vector3f((float) b.x(), 1.1f, (float) b.z()),
                    wide,
                    stays);
        }
    }

    // ---------------------------------------------------------------- the storm

    /** A rock to hide behind. */
    private final class Boulder {
        final ItemDisplay body;
        private final Rock rock;
        private final float yaw;

        Boulder(Rock rock) {
            this.rock = rock;
            yaw = (float) (rock.x * 1.7 + rock.z);
            body = prop(rocks.size() % 2 == 0 ? "summit_rock" : "summit_stone", rock.x, -.05, rock.z, yaw, ROCK);
        }

        /** The storm takes it along. */
        void goes() {
            rubble(rock.x, rock.z, 70, 1);
            world.playSound(at(rock.x, 0, rock.z), Sound.BLOCK_STONE_BREAK, 2, .5f);
            shape(
                    body,
                    (float) (22 * fight.windX()),
                    -9,
                    (float) (22 * fight.windZ()),
                    yaw + 2.6f,
                    ROCK,
                    ROCK,
                    ROCK,
                    22);
            leaving.put(body, clock + 22);
        }
    }

    private void rocks() {
        for (Rock rock : fight.rocks) rocks.computeIfAbsent(rock, Boulder::new);
        rocks.entrySet().removeIf(entry -> {
            if (fight.rocks.contains(entry.getKey())) return false;
            entry.getValue().goes();
            return true;
        });
    }

    private void gust() {
        if (gust != fight.gust) {
            shades.forEach(ItemDisplay::remove);
            shades.clear();
            beams.clear();
            gust = fight.gust;
            if (gust != null) fight.rocks.forEach(this::shade);
        }
        if (gust == null) return;
        int left = gust.hit() - fight.now();
        if (left == 3) front();
        // Whoever is there already knows, and a light in one's face only hides her.
        beams.forEach((rock, beam) ->
                beam.setViewRange(near(rock.x + LEE * fight.windX(), rock.z + LEE * fight.windZ(), 3.6) ? 0 : 1));
    }

    private boolean near(double x, double z, double far) {
        return fight.party.stream().anyMatch(prey -> Math.hypot(prey.x() - x, prey.z() - z) < far);
    }

    /** Where the storm does not reach: a green light behind the rock, high enough for whoever looks up at her. */
    private void shade(Rock rock) {
        double x = rock.x + LEE * fight.windX(), z = rock.z + LEE * fight.windZ();
        double yaw = Math.atan2(fight.windX(), fight.windZ());
        double wide = 2 * Rock.HALF + .3, deep = Rock.LEE;
        shades.add(paint("shock", SAFE, x, .11, z, sized(wide * 1.1, 1, deep * 1.05, yaw)));
        shades.add(paint("ring", SAFE, x, .13, z, sized(wide, 1, deep, yaw)));
        ItemDisplay beam = paint("pillar", SAFE, x, .05, z, sized(.7, 5, .7, yaw + .4));
        beams.put(rock, beam);
        shades.add(beam);
    }

    /** The gust itself: a wall of cloud that runs over the summit and away. */
    private void front() {
        double yaw = Math.atan2(fight.windX(), fight.windZ());
        for (int i = -3; i <= 3; i++) {
            double aside = 6.4 * i, near = Math.sqrt(Math.max(0, 22 * 22 - aside * aside));
            double x = VeyraFight.east(fight.perch, aside, VeyraFight.RIM - near);
            double z = VeyraFight.south(fight.perch, aside, VeyraFight.RIM - near);
            float far = (float) (2 * near + 6);
            ItemDisplay wall = paint("pioruny_sciana", PLAIN, x, 0, z, standing(0, 0, 0, 7, 4.4f, yaw));
            wall.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            later(() -> glide(
                    wall, standing((float) (far * fight.windX()), 0, (float) (far * fight.windZ()), 7, 5.6f, yaw), 12));
            leaving.put(wall, clock + 13);
        }
        world.playSound(middle, Sound.ENTITY_BREEZE_SHOOT, 5, .5f);
        world.playSound(middle, Sound.ENTITY_ENDER_DRAGON_FLAP, 5, .5f);
        world.playSound(middle, Sound.ITEM_ELYTRA_FLYING, 1.4f, 1.6f);
    }

    /** A picture that stands on the floor and looks the way of {@code yaw}. */
    private static Transformation standing(float x, float y, float z, float wide, float high, double yaw) {
        return new Transformation(
                new Vector3f(x, y, z),
                new Quaternionf().rotateY((float) yaw),
                new Vector3f(wide, high, 1),
                new Quaternionf());
    }

    /** Streaks of the storm that fly past; none right before somebody's eyes. */
    void blows(int count) {
        double yaw = Math.atan2(fight.windX(), fight.windZ()) + Math.PI / 2;
        for (int i = 0; i < count; i++) {
            double aside = 40 * Math.random() - 20, ahead = 26 * Math.random() - 4, high = 1 + 7 * Math.random();
            double x = VeyraFight.east(fight.perch, aside, ahead), z = VeyraFight.south(fight.perch, aside, ahead);
            boolean close = fight.party.stream()
                    .anyMatch(prey -> Math.abs(VeyraFight.aside(fight.perch, prey.x(), prey.z()) - aside) < 3.5);
            if (close && high < 5) continue;
            float size = (float) (3 + 3 * Math.random());
            Transformation first = standing(0, 0, 0, size, size * .66f, yaw);
            ItemDisplay streak = paint("pioruny_wichura", PLAIN, x, high, z, first);
            streak.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            Transformation last = standing(
                    (float) (18 * fight.windX()), 0, (float) (18 * fight.windZ()), size * 1.2f, size * .7f, yaw);
            later(() -> glide(streak, last, 15));
            leaving.put(streak, clock + 16);
        }
    }

    /** Lightning runs along the rim to which the storm blows everybody. */
    private void fence() {
        if (!fight.fenced()) {
            fence.forEach(ItemDisplay::remove);
            fence.clear();
            return;
        }
        if (!fence.isEmpty()) return;
        double far = SUMMIT.side - .9, step = 3.6 / far;
        for (int i = -7; i <= 7; i++) {
            double angle = fight.perch + Math.PI + i * step;
            double x = far * Math.sin(angle), z = far * Math.cos(angle);
            if (!fight.fenced(x, z)) continue;
            ItemDisplay sheet = paint("klasyka_plot", PLAIN, x, 0, z, standing(0, 0, 0, 3.8f, 3.2f, angle));
            sheet.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            fence.add(sheet);
        }
        world.playSound(middle, Sound.BLOCK_BEACON_ACTIVATE, 3, 1.4f);
    }

    // ---------------------------------------------------------------- the masts and what is led to them

    /** A mast, and the golden ring into which the lightning has to come. */
    private final class Tower {
        private final Mast mast;
        final ItemDisplay body;
        private final List<ItemDisplay> signs = new ArrayList<>();
        private boolean lit;

        Tower(Mast mast) {
            this.mast = mast;
            body = prop("summit_mast", mast.x, -7, mast.z, 0, MAST);
            later(() -> move(body, 0, 0, 0, 0, MAST, VeyraFight.RISE - 10));
            rubble(mast.x, mast.z, 50, 1);
            world.playSound(at(mast.x, 0, mast.z), Sound.BLOCK_COPPER_PLACE, 3, .5f);
            world.playSound(at(mast.x, 0, mast.z), Sound.ENTITY_WARDEN_DIG, 2, .6f);
        }

        /** The spot between the claws at its top. */
        Vector3f top() {
            return new Vector3f((float) mast.x, 7, (float) mast.z);
        }

        void step() {
            if (signs.isEmpty() && !mast.charged && fight.at() == VeyraFight.RISE) {
                double wide = 2 * Mast.REACH;
                signs.add(paint("ring", GOLD, mast.x, .12, mast.z, sized(wide, 1, wide, 0)));
                signs.add(paint("shock", GOLD, mast.x, .10, mast.z, sized(wide, 1, wide, 0)));
                signs.add(paint("pillar", GOLD, mast.x, 7.4, mast.z, sized(1.4, 9, 1.4, .4)));
                world.playSound(at(mast.x, 3, mast.z), Sound.BLOCK_BEACON_ACTIVATE, 2, 1.5f);
            }
            // Too late: nothing can be led to it any more.
            if (fight.at() == VeyraFight.TIME) clean();
            if (mast.charged && !lit) {
                lit = true;
                body.setItemStack(item("summit_mast_on"));
                clean();
                bolt(mast.x, mast.z, 9);
                splash("shock", mast.x, mast.z, 12, 6, 12, SPARK);
                world.spawnParticle(Particle.FLASH, at(mast.x, 6, mast.z), 1, 0, 0, 0, 0, Color.fromRGB(SPARK));
                world.playSound(at(mast.x, 3, mast.z), Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 3, 1.3f);
                world.playSound(at(mast.x, 3, mast.z), Sound.BLOCK_BEACON_POWER_SELECT, 3, 1.8f);
            }
            if (lit && clock % 5 == 0) {
                Vector3f top = top();
                double turn = 2 * Math.PI * Math.random();
                Vector3f to = new Vector3f(top)
                        .add((float) (1.6 * Math.sin(turn)), (float) (2 * Math.random() - 5), (float)
                                (1.6 * Math.cos(turn)));
                arc(top, to, .5, 4);
            }
        }

        private void clean() {
            signs.forEach(ItemDisplay::remove);
            signs.clear();
        }

        void remove() {
            clean();
            body.remove();
        }

        /** It sinks into the floor again. */
        void sinks() {
            clean();
            rubble(mast.x, mast.z, 30, 1);
            move(body, 0, -7.5f, 0, 0, MAST, 16);
            leaving.put(body, clock + 17);
        }
    }

    private void masts() {
        for (Mast mast : fight.masts) masts.computeIfAbsent(mast, Tower::new);
        masts.entrySet().removeIf(entry -> {
            if (!fight.masts.contains(entry.getKey())) {
                entry.getValue().sinks();
                return true;
            }
            entry.getValue().step();
            return false;
        });
    }

    /** The masts strike back: lightning from each of them to her. */
    void answers(Vector3f her) {
        for (Tower tower : masts.values()) {
            arc(tower.top(), her, 2.6, 9);
            arc(tower.top(), new Vector3f(her).add(1, 2, 1), 1.2, 14);
        }
        Location spot = at(her.x, her.y, her.z);
        puff(spot, "piorun_blysk", PLAIN, 16, 16, 2, 10, false);
        world.spawnParticle(Particle.FLASH, spot, 2, 1, 1, 1, 0, Color.WHITE);
    }

    /** The ball of lightning: a core, a light round it, and sparks that jump to the floor. */
    private final class Ball {
        private static final float SIZE = 2.1f;
        private final Orb orb;
        private ItemDisplay core, halo;

        Ball(Orb orb) {
            this.orb = orb;
        }

        void step() {
            if (!orb.there()) {
                if (core != null) bursts();
                if (orb.away == VeyraFight.COMES - 1) {
                    puff(
                            at(orb.x, 1.2, orb.z),
                            "piorun_blysk",
                            PLAIN,
                            3.4,
                            3.4,
                            VeyraFight.COMES - 2,
                            VeyraFight.COMES,
                            false);
                    splash("crackle", orb.x, orb.z, 4, VeyraFight.COMES - 3, VeyraFight.COMES, SPARK);
                    world.playSound(at(orb.x, 1, orb.z), Sound.ENTITY_BREEZE_CHARGE, 2, 1.4f);
                }
                return;
            }
            Location spot = at(orb.x, 1.25, orb.z);
            if (core == null) {
                core = floats(spot, "pioruny_plazma", PLAIN, SIZE);
                halo = floats(spot, "glow", 0x6fc8ff, 2.2f * SIZE);
                bolt(orb.x, orb.z, 6);
            }
            core.teleport(spot);
            halo.teleport(spot);
            if (clock % 4 == 0) {
                double turn = 2 * Math.PI * Math.random();
                arc(
                        new Vector3f((float) orb.x, 1.25f, (float) orb.z),
                        new Vector3f(
                                (float) (orb.x + 1.7 * Math.sin(turn)), .1f, (float) (orb.z + 1.7 * Math.cos(turn))),
                        .4,
                        3);
            }
            if (clock % 12 == 0) world.playSound(spot, Sound.BLOCK_BEACON_AMBIENT, 2.4f, 2);
        }

        private ItemDisplay floats(Location spot, String shape, int color, float size) {
            return world.spawn(spot, ItemDisplay.class, e -> {
                e.setPersistent(false);
                e.setItemStack(WeaponItems.shape(shape, color));
                e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
                e.setBillboard(Display.Billboard.CENTER);
                e.setBrightness(new Display.Brightness(15, 15));
                e.setTeleportDuration(2);
                e.setTransformation(sized(size, size, 1, 0));
            });
        }

        private void bursts() {
            Location spot = core.getLocation();
            puff(spot, "piorun_blysk", PLAIN, 5, 5, 2, 8, false);
            world.spawnParticle(Particle.ELECTRIC_SPARK, spot, 40, .5, .5, .5, .8);
            world.playSound(spot, Sound.ENTITY_LIGHTNING_BOLT_IMPACT, 2, 1.4f);
            remove();
        }

        void remove() {
            if (core == null) return;
            core.remove();
            halo.remove();
            core = halo = null;
        }
    }

    private void orbs() {
        for (Orb orb : fight.orbs) orbs.computeIfAbsent(orb, Ball::new);
        orbs.entrySet().removeIf(entry -> {
            if (fight.orbs.contains(entry.getKey())) {
                entry.getValue().step();
                return false;
            }
            if (entry.getValue().core != null) entry.getValue().bursts();
            return true;
        });
    }

    // ---------------------------------------------------------------- the lanes

    /** The floor of a lane stays charged after she has flown along it, or after the lightning has. */
    private void lanes() {
        int now = fight.now();
        for (Lane lane : fight.lanes) {
            if (now < lane.hit() || lanes.containsKey(lane)) continue;
            List<ItemDisplay> sheets = new ArrayList<>();
            lanes.put(lane, sheets);
            double step = 4;
            for (double far = -SUMMIT.side - 2; far < SUMMIT.side + 2; far += step) {
                double x = lane.x() + (far + step / 2) * lane.wayX(), z = lane.z() + (far + step / 2) * lane.wayZ();
                if (!SUMMIT.inside(x, z)) continue;
                Vector3f from = new Vector3f(
                        (float) (lane.x() + far * lane.wayX()), .3f, (float) (lane.z() + far * lane.wayZ()));
                Vector3f to = new Vector3f(from).add((float) (step * lane.wayX()), 0, (float) (step * lane.wayZ()));
                sheets.add(link(from, to, 2 * Lane.CHARGED, .5, "klasyka_prad"));
                if (!lane.flown()) bolt(x, z, 6);
            }
        }
        lanes.entrySet().removeIf(entry -> {
            if (fight.lanes.contains(entry.getKey())) return false;
            entry.getValue().forEach(ItemDisplay::remove);
            return true;
        });
    }

    // ---------------------------------------------------------------- the end

    @Override
    void clear() {
        super.clear();
        falls.values().forEach(Flight::remove);
        falls.clear();
        rocks.values().forEach(boulder -> boulder.body.remove());
        rocks.clear();
        quills.values().forEach(ItemDisplay::remove);
        quills.clear();
        masts.values().forEach(Tower::remove);
        masts.clear();
        orbs.values().forEach(Ball::remove);
        orbs.clear();
        lanes.values().forEach(sheets -> sheets.forEach(ItemDisplay::remove));
        lanes.clear();
        leaving.keySet().forEach(ItemDisplay::remove);
        leaving.clear();
        for (List<ItemDisplay> some : List.of(fence, shades)) {
            some.forEach(ItemDisplay::remove);
            some.clear();
        }
        beams.clear();
        chain = null;
        gust = null;
    }
}
