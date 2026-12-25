package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Lair.SHRINE;
import static pl.mchosting.server.legendy.VixenFight.BURNS;
import static pl.mchosting.server.legendy.VixenFight.CROSSES;
import static pl.mchosting.server.legendy.VixenFight.FOLLOWS;
import static pl.mchosting.server.legendy.VixenFight.GATEWAYS;
import static pl.mchosting.server.legendy.VixenFight.HITS;
import static pl.mchosting.server.legendy.VixenFight.HOT;
import static pl.mchosting.server.legendy.VixenFight.LAMPS;
import static pl.mchosting.server.legendy.VixenFight.NINE;
import static pl.mchosting.server.legendy.VixenFight.NINTH;
import static pl.mchosting.server.legendy.VixenFight.PLATE;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.FoxShade.Shape;
import pl.mchosting.server.legendy.VixenFight.Act;
import pl.mchosting.server.legendy.VixenFight.Cage;
import pl.mchosting.server.legendy.VixenFight.Flame;
import pl.mchosting.server.legendy.VixenFight.Fox;
import pl.mchosting.server.legendy.VixenFight.Lane;
import pl.mchosting.server.legendy.VixenFight.Lantern;
import pl.mchosting.server.legendy.VixenFight.Wisp;

/**
 * Everything in the shrine of the jade kitsune that is not her own body: the moon and its clouds, the prints of her paws,
 * her fire, her reflections, the charms, the light in the gates, the flames that guard her and the lanterns she dances
 * on. The models are made by {@code resourcepack/legendy_shrine.py}.
 */
final class VixenProps extends LooseProps {
    static final int SAFE = 0x58ff7a, PLAIN = 0xffffff;
    /** The colour of her fire, and what becomes of it in the second phase. */
    static final int JADE = 0x5dffc0, FIRE = 0xff8a3c;

    private static final int RED = 0xff3b30;
    /** The colours of her seven lanterns. */
    static final int[] TONES = {0xff4a3d, 0xff9a2e, 0xffe14a, 0x5dff6a, 0x4ad8ff, 0x5a78ff, 0xd66bff};

    /** The models that change their look with her, and those that do not. */
    private static final List<String> HERS = List.of("wisp", "flame", "wave"),
            OTHERS = List.of("charm", "cloud", "film", "lantern", "moon", "paw", "plate", "shadow", "shard");

    private final VixenFight fight;
    /** Whether the second phase shows on everything here. */
    private boolean furious;

    VixenProps(Location middle, VixenFight fight) {
        super(middle, fight);
        this.fight = fight;
        furious = fight.awakened();
    }

    /** All models of the shrine, for the check of the resource pack. */
    static List<String> models() {
        return Stream.concat(
                        Stream.concat(HERS.stream().flatMap(name -> Stream.of(name, "fury_" + name)), OTHERS.stream())
                                .map(name -> "legendy/shrine_" + name),
                        FoxShade.models().stream())
                .toList();
    }

    private String look(String name) {
        return (furious ? "shrine_fury_" : "shrine_") + name;
    }

    int glow() {
        return furious ? FIRE : JADE;
    }

    /** Her fire is red from now on. */
    void rages() {
        furious = true;
    }

    private static Vector3f spot(double x, double y, double z) {
        return new Vector3f((float) x, (float) y, (float) z);
    }

    // ---------------------------------------------------------------- every tick

    @Override
    void follow() {
        flies();
        burns();
        rings(look("wave"), 1.15f, furious ? Particle.FLAME : Particle.SOUL_FIRE_FLAME);
        wisps();
        spell();
        films();
        mirrors();
        embers();
        lamps();
    }

    // ---------------------------------------------------------------- how things are put here

    /** A thing that gets its colour from here, held any way. */
    private ItemDisplay tinted(String name, int color, double x, double y, double z, Transformation how) {
        return world.spawn(at(x, y, z), ItemDisplay.class, e -> {
            e.setPersistent(false);
            e.setItemStack(dye(name, color));
            e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            e.setBrightness(new Display.Brightness(15, 15));
            e.setTransformation(how);
        });
    }

    private static ItemStack dye(String name, int color) {
        return WeaponItems.dyed("legendy/shrine_" + name, color);
    }

    /** So much of one colour, and the rest of another. */
    static int mixed(int from, int to, double k) {
        int out = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            int a = from >> shift & 255, b = to >> shift & 255;
            out |= (int) Math.round(a + (b - a) * Math.clamp(k, 0, 1)) << shift;
        }
        return out;
    }

    /** It gets smaller where it is until nothing is left. */
    private void vanishes(ItemDisplay display, int ticks) {
        Transformation was = display.getTransformation();
        glide(
                display,
                new Transformation(
                        was.getTranslation(),
                        was.getLeftRotation(),
                        was.getScale().mul(.02f),
                        was.getRightRotation()),
                ticks);
        leaving.put(display, clock + ticks + 1);
    }

    /** A picture that stays upright, stands on its lower edge and only turns to whoever looks. */
    private ItemDisplay stands(String shape, int color, double x, double z, double wide, double high) {
        return world.spawn(at(x, 0, z), ItemDisplay.class, e -> {
            e.setPersistent(false);
            e.setItemStack(WeaponItems.shape(shape, color));
            e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            e.setBillboard(Display.Billboard.VERTICAL);
            e.setBrightness(new Display.Brightness(15, 15));
            e.setTransformation(sized(wide, high, 1, 0));
        });
    }

    /** A thread of light between two spots: the picture begins at the first one and is a block long. */
    private static Transformation thread(Vector3f from, Vector3f to, double wide) {
        Quaternionf way = new Quaternionf()
                .rotationTo(new Vector3f(0, 0, 1), new Vector3f(to).sub(from).normalize());
        return new Transformation(new Vector3f(from), way, spot(wide, wide, from.distance(to)), new Quaternionf());
    }

    /** Grains of light that fly from one place to another. */
    void streams(Vector3f from, Vector3f to, int color, int count, int ticks) {
        world.spawnParticle(
                Particle.TRAIL,
                at(from.x, from.y, from.z),
                count,
                .2,
                .2,
                .2,
                0,
                new Particle.Trail(at(to.x, to.y, to.z), Color.fromRGB(color), ticks));
    }

    void sparks(double x, double y, double z, int count, double wide) {
        world.spawnParticle(
                furious ? Particle.FLAME : Particle.SOUL_FIRE_FLAME, at(x, y, z), count, wide, wide * .6, wide, .02);
    }

    // ---------------------------------------------------------------- leaves

    /** What she falls apart into, and what she comes out of again: leaves in the first phase, fire in the second. */
    void leaves(double x, double y, double z, double wide) {
        if (furious) {
            puff(at(x, y, z), "feniks_wybuch", PLAIN, wide, wide, 3, 10, false);
            sparks(x, y, z, 40, wide * .3);
            world.spawnParticle(Particle.LAVA, at(x, y, z), 6, wide * .2, .4, wide * .2);
            return;
        }
        puff(at(x, y, z), "jadeit_wir_lisci", JADE, wide, wide, 3, 11, false);
        double some = wide * .28;
        world.spawnParticle(
                Particle.TINTED_LEAVES,
                at(x, y + .6, z),
                (int) (5 * wide),
                some,
                some,
                some,
                0,
                Color.fromRGB(0x4fd39a));
        world.spawnParticle(Particle.CHERRY_LEAVES, at(x, y + 1, z), (int) (3 * wide), some, some, some, 0);
    }

    // ---------------------------------------------------------------- the prints of her paws

    /** One of her paws has trodden here. */
    void treads(double x, double z, double way, double size, int stays) {
        ItemDisplay print = tinted("paw", glow(), x, .07, z, sized(size, 1, size, way + Math.PI));
        lying.put(within(print, 2, .5f), clock + stays);
    }

    // ---------------------------------------------------------------- fire out of the floor

    /** Flames that have yet to come out of the floor, and the tick in which each of them does. */
    private record Fire(double x, double z, double size, int due) {}

    private final List<Fire> fires = new ArrayList<>();

    void fire(double x, double z, double size, int later) {
        if (SHRINE.inside(x, z)) fires.add(new Fire(x, z, size, clock + later));
    }

    private void burns() {
        fires.removeIf(fire -> {
            if (clock < fire.due) return false;
            float size = (float) fire.size, yaw = (float) (Math.PI * Math.random());
            ItemDisplay flame = prop(look("flame"), fire.x, 0, fire.z, yaw, .1f);
            later(() -> move(flame, 0, 0, 0, yaw, size, 3));
            lying.put(flame, clock + 9);
            return true;
        });
    }

    /** Fire runs from her along every tail that has struck. */
    void lashes(boolean second) {
        for (int i = 0; i < VixenFight.rays(second); i++) {
            double way = fight.fan + VixenFight.ray(second, i), sin = Math.sin(way), cos = Math.cos(way);
            for (int k = 0; k < 6; k++) {
                double far = 3.4 + (BURNS - 4) * k / 5;
                fire(fight.x + far * sin, fight.z + far * cos, 1.25 - .08 * k, k);
            }
            double mid = BURNS / 2 + 1.2;
            if (SHRINE.inside(fight.x + mid * sin, fight.z + mid * cos))
                streak(
                        furious ? "smok_rysa" : "jadeit_kreska",
                        fight.x + mid * sin,
                        fight.z + mid * cos,
                        1.8,
                        BURNS - 2,
                        way,
                        3,
                        16,
                        furious ? PLAIN : glow());
        }
    }

    /** She has whirled about: everything around her burns. */
    void whirls(double x, double z, double wide) {
        for (int i = 0; i < 2; i++)
            slash(
                    at(x, 1.1 + 1.1 * i, z),
                    furious ? "feniks_smuga" : "jadeit_zamach",
                    2 * wide,
                    fight.faces + Math.PI * i,
                    9,
                    furious ? PLAIN : glow());
        splash("shock", x, z, 2 * wide + .6, 5, 13, glow());
        for (int i = 0; i < NINE; i++)
            fire(x + (wide - .7) * Math.sin(i * NINTH), z + (wide - .7) * Math.cos(i * NINTH), 1.1, i % 3);
    }

    /** She comes down so hard that the gravel flies. */
    void lands(double x, double z, double size, int stays) {
        splash("cracks", x, z, size, 2, stays, 0x3a3348);
        splash("shock", x, z, size * 1.5, 5, 9, glow());
        rubble(x, .3, z, Material.GRAVEL, (int) (12 * size), size * .28);
        sparks(x, .5, z, (int) (4 * size), size * .3);
    }

    // ---------------------------------------------------------------- flames that fly off her

    private final Map<Wisp, ItemDisplay> wisps = new IdentityHashMap<>();

    private void wisps() {
        int now = fight.now();
        for (Wisp wisp : fight.wisps)
            wisps.computeIfAbsent(wisp, w -> {
                ItemDisplay flame = prop(look("flame"), 0, 0, 0, 0, .1f);
                later(() -> floats(flame, w.x(now + 3), w.z(now + 3), 0, .95f, 3));
                return flame;
            });
        wisps.entrySet().removeIf(entry -> {
            Wisp wisp = entry.getKey();
            ItemDisplay flame = entry.getValue();
            if (!fight.wisps.contains(wisp)) {
                vanishes(flame, 4);
                return true;
            }
            if (clock % 2 == 0) floats(flame, wisp.x(now + 2), wisp.z(now + 2), 0, .95f, 2);
            if (now > wisp.born() && now % 3 == 0) sparks(wisp.x(now), .5, wisp.z(now), 1, .2);
            return false;
        });
    }

    /** Moves something that was put into the middle of the arena, its foot a little over the floor. */
    private static void floats(ItemDisplay display, double x, double z, double yaw, float size, int blend) {
        move(display, (float) x, .05f, (float) z, (float) yaw, size, blend);
    }

    // ---------------------------------------------------------------- the charms

    private Spell spell;

    /** Nine charms, the threads between them, and the way out. */
    private final class Spell {
        private static final float SIZE = 1.35f;

        private final Vector3f from;
        private final List<ItemDisplay> charms = new ArrayList<>(), threads = new ArrayList<>();
        private ItemDisplay arrow, light;
        private Cage cage;

        Spell(Cage cage) {
            this.cage = cage;
            from = spot(fight.x, 3, fight.z);
            for (int i = 0; i < NINE; i++) charms.add(prop("shrine_charm", 0, 0, 0, 0, .1f));
        }

        private double way(int i) {
            return cage.turn() + i * NINTH;
        }

        void step(Cage now) {
            cage = now;
            int t = fight.now() - cage.cast();
            if (t <= FOLLOWS + 2 && clock % 2 == 0) {
                double k = Math.clamp((t + 2) / (double) FOLLOWS, 0, 1);
                for (int i = 0; i < NINE; i++) {
                    double x = from.x + (cage.x(i) - from.x) * k, z = from.z + (cage.z(i) - from.z) * k;
                    double y = from.y * (1 - k) + (t >= FOLLOWS ? 0 : .9 * k + 2 * k * (1 - k));
                    move(charms.get(i), (float) x, (float) y, (float) z, (float) (way(i) + 3 * (1 - k)), SIZE, 2);
                }
            }
            if (t == FOLLOWS + 2) opens();
            if (t > FOLLOWS + 2 && t < HOT - 1 && t % 3 == 0) binds(.06, 3);
            if (t == HOT - 1) {
                for (ItemDisplay thread : threads) thread.setItemStack(WeaponItems.shape("beam", 0xff5a3a));
                binds(.30, 2);
            }
            // They tremble more and more until they burst.
            if (t > HOT && t % 4 == 0) binds(.22 + .10 * Math.random() + .0024 * (t - HOT), 4);
        }

        private Vector3f end(int charm, double high) {
            return spot(cage.x(charm), high, cage.z(charm));
        }

        /** The threads grow from every charm to the next, but for one. */
        private void opens() {
            for (int i = 0; i < NINE; i++) {
                if (i == cage.door()) continue;
                for (int high = 0; high < 2; high++)
                    threads.add(paint(
                            "beam",
                            glow(),
                            0,
                            0,
                            0,
                            thread(end(i, .7 + 1.1 * high), end(i + 1, .7 + 1.1 * high), .01)));
            }
            double way = way(cage.door()) + NINTH / 2, far = VixenFight.CAGE * Math.cos(NINTH / 2);
            double x = cage.x() + far * Math.sin(way), z = cage.z() + far * Math.cos(way);
            Transformation small = sized(.4, 1, .4, way);
            arrow = paint("swiatlo_slad", SAFE, x + .3 * Math.sin(way), .1, z + .3 * Math.cos(way), small);
            arrow.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            light = stands("swiatlo_snop", SAFE, x, z, 2.6, 4.2);
            later(() -> glide(arrow, sized(3.2, 1, 3.2, way), 5));
        }

        private void binds(double wide, int blend) {
            int at = 0;
            for (int i = 0; i < NINE; i++) {
                if (i == cage.door()) continue;
                for (int high = 0; high < 2 && at < threads.size(); high++)
                    glide(threads.get(at++), thread(end(i, .7 + 1.1 * high), end(i + 1, .7 + 1.1 * high), wide), blend);
            }
        }

        void ends() {
            threads.forEach(ItemDisplay::remove);
            if (arrow != null) arrow.remove();
            if (light != null) light.remove();
            for (int i = 0; i < NINE; i++) {
                sparks(cage.x(i), 1, cage.z(i), 5, .3);
                vanishes(charms.get(i), 4);
            }
        }

        void remove() {
            charms.forEach(ItemDisplay::remove);
            threads.forEach(ItemDisplay::remove);
            if (arrow != null) arrow.remove();
            if (light != null) light.remove();
        }
    }

    /** Ticks from the moment she throws them until all of them burst. */
    static final int BURSTS = HOT + VixenFight.SEALED;

    private void spell() {
        Cage cage = fight.cage;
        // They hold until the spell bursts, however long the fight still knows about them.
        if (cage != null && fight.now() >= cage.cast() + BURSTS) cage = null;
        if (spell != null && (cage == null || cage.cast() != spell.cage.cast())) {
            if (fight.now() >= spell.cage.cast() + BURSTS) bursts(spell.cage.x(), spell.cage.z());
            spell.ends();
            spell = null;
        }
        if (cage == null) return;
        if (spell == null) spell = new Spell(cage);
        spell.step(cage);
    }

    /** All of it goes up. */
    private void bursts(double x, double z) {
        splash("circle", x, z, 9.4, 3, 14, glow());
        splash("shock", x, z, 10.5, 5, 12, RED);
        puff(at(x, 2.4, z), furious ? "feniks_wybuch" : "burst", furious ? PLAIN : JADE, 8, 8, 4, 11, false);
        for (int i = 0; i < NINE; i++) fire(x + 2.6 * Math.sin(i * NINTH), z + 2.6 * Math.cos(i * NINTH), 1.5, i % 2);
        world.spawnParticle(Particle.EXPLOSION, at(x, 1, z), 5, 2, .5, 2);
    }

    // ---------------------------------------------------------------- the gates

    private final List<ItemDisplay> films = new ArrayList<>(), eyes = new ArrayList<>();
    /** The reflections that run with her. */
    private final Map<Lane, FoxShade> runners = new IdentityHashMap<>();

    /** Where somebody can come from: two eyes in the dark. */
    private List<Lane> watched = List.of();

    private void films() {
        boolean open = fight.act() == Act.GATES && fight.at() > 4;
        if (open && films.isEmpty())
            for (double[] gate : GATEWAYS) {
                double way = Math.atan2(gate[0], gate[1]);
                ItemDisplay film = tinted("film", glow(), gate[0], 4, gate[1], sized(.1, 8, 1, way));
                later(() -> glide(film, sized(9.2, 8, 1, way), 10));
                films.add(film);
            }
        if (!open && !films.isEmpty()) {
            films.forEach(film -> vanishes(film, 7));
            films.clear();
        }
        eyes();
        runs();
    }

    private void eyes() {
        // In the leaves she has become nobody sees her, but she sees them.
        List<Lane> now = !fight.hidden() ? List.of() : fight.lane != null ? List.of(fight.lane) : fight.dashes;
        if (now.size() != watched.size() || !watched.containsAll(now)) {
            eyes.forEach(ItemDisplay::remove);
            eyes.clear();
            watched = List.copyOf(now);
            for (Lane lane : watched) {
                double back = fight.act() == Act.GATES ? .6 : 0;
                ItemDisplay pair = glow(at(lane.x(back), 3.2, lane.z(back)), "jadeit_oczy", glow());
                pair.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
                pair.setTransformation(sized(3.4, .1, 1, 0));
                later(() -> glide(pair, sized(3.4, 3.4, 1, 0), 4));
                eyes.add(pair);
            }
        }
        // They blink now and then.
        if (!eyes.isEmpty() && clock % 17 < 2)
            for (ItemDisplay pair : eyes) glide(pair, sized(3.4, clock % 17 == 0 ? .3 : 3.4, 1, 0), 1);
    }

    /** Reflections run through the courtyard like she does, on ways of their own. */
    private void runs() {
        int into = fight.at() - fight.impact() + HITS;
        boolean runs = fight.act() == Act.GATES && !fight.dashes.isEmpty() && into >= 0 && into <= CROSSES;
        if (!runs) {
            runners.forEach((lane, shade) -> {
                leaves(lane.x(lane.reach()), 2.4, lane.z(lane.reach()), 6);
                shade.remove();
            });
            runners.clear();
            return;
        }
        double k = (double) into / CROSSES;
        for (Lane lane : fight.dashes) {
            double along = lane.reach() * k;
            fire(lane.x(along), lane.z(along), 1.2, 1);
            fire(lane.x(along - 1.7), lane.z(along - 1.7), .9, 1);
            if (lane == fight.dashes.getLast()) continue;
            runners.computeIfAbsent(lane, l -> new FoxShade(this, furious))
                    .holds(
                            Shape.LEAPS,
                            FoxShade.leaps(k),
                            lane.x(along),
                            2.7 + 1.3 * Math.abs(Math.sin(2 * Math.PI * k)),
                            lane.z(along),
                            lane.way(),
                            -.22 * Math.sin(4 * Math.PI * k),
                            1,
                            2);
        }
    }

    // ---------------------------------------------------------------- nine of her

    private final Map<Fox, Mirror> mirrors = new IdentityHashMap<>();
    private ItemDisplay shadow;

    /** One of the nine as she is seen. */
    final class Mirror {
        /** Ticks from one pose of somebody who sits to the next, and those of the leap at everybody. */
        private static final int EVERY = 8, POUNCES = 9;

        private final Fox fox;
        private final FoxShade shade = new FoxShade(VixenProps.this, furious);
        /** Nothing to be seen: what looks for an entity to hit finds this. */
        final ItemDisplay stand;

        private final double late = 500 * Math.random();
        private boolean gone;

        Mirror(Fox fox) {
            this.fox = fox;
            stand = world.spawn(at(fox.x, 0, fox.z), ItemDisplay.class, e -> e.setPersistent(false));
            sits(.3, 0);
            later(() -> sits(1, 7));
            leaves(fox.x, 2.6, fox.z, 5);
        }

        double x() {
            return fox.x(fight.now());
        }

        double z() {
            return fox.z(fight.now());
        }

        private void sits(double size, int blend) {
            shade.holds(
                    Shape.SITS,
                    FoxShade.sits(clock + late),
                    fox.x,
                    0,
                    fox.z,
                    Math.atan2(-fox.x, -fox.z),
                    0,
                    size,
                    blend);
        }

        void step(int number) {
            if (gone) return;
            if (!fox.whole()) {
                goes(5.4);
                splash("shock", fox.x, fox.z, 12, 5, 10, RED);
                for (int i = 0; i < NINE; i++)
                    fire(fox.x + 2.2 * Math.sin(i * NINTH), fox.z + 2.2 * Math.cos(i * NINTH), 1.4, i % 3);
                return;
            }
            int decided = fight.decided(), left = fight.impact() - fight.at();
            if (decided >= 0) falls(number, decided);
            else if (left <= POUNCES && left >= 0) pounces(1 - (double) left / POUNCES);
            else if (fox.leaps(fight.now()) < 1) flies(fox.leaps(fight.now() + 2));
            else if (fox.leaps(fight.now() - 1) < 1) {
                sits(1, 0);
                stand.teleport(at(fox.x, 0, fox.z));
            } else if ((clock + number) % EVERY == 0) sits(1, EVERY);
        }

        /** She has been found, or has got away: the others are gone one by one, and in the end she is too. */
        private void falls(int number, int since) {
            boolean real = number == fight.real;
            if (since == 0 && real && fight.seen) shade.glows(RigBoss.OPEN);
            if (real && !fight.hidden()) {
                gone = true;
                shade.remove();
            } else if (since >= (real ? VixenFight.FOUND - 5 : 3 + 2 * Math.floorMod(number * 5, NINE))) goes(5);
        }

        private void flies(double k) {
            double way = Math.atan2(fox.x - fox.fromX, fox.z - fox.fromZ);
            shade.holds(
                    Shape.LEAPS,
                    FoxShade.leaps(k),
                    fox.fromX + (fox.x - fox.fromX) * k,
                    2.7 + 4 * 2.6 * k * (1 - k),
                    fox.fromZ + (fox.z - fox.fromZ) * k,
                    way,
                    -.45 + .9 * k,
                    1,
                    2);
        }

        /** Nobody has found her: all of them leap at once. */
        private void pounces(double k) {
            double near = 1 - .8 * k;
            shade.holds(
                    Shape.LEAPS,
                    FoxShade.leaps(k),
                    fox.x * near,
                    2.7 + 4 * 2.2 * k * (1 - k),
                    fox.z * near,
                    Math.atan2(-fox.x, -fox.z),
                    -.4 + .9 * k,
                    1,
                    2);
        }

        private void goes(double wide) {
            gone = true;
            shade.remove();
            leaves(fox.x, 2.6, fox.z, wide);
        }

        void remove() {
            shade.remove();
            stand.remove();
        }
    }

    Mirror mirror(Fox fox) {
        return mirrors.get(fox);
    }

    private void mirrors() {
        for (Fox fox : fight.foxes) mirrors.computeIfAbsent(fox, Mirror::new);
        mirrors.entrySet().removeIf(entry -> {
            if (fight.foxes.contains(entry.getKey())) return false;
            entry.getValue().remove();
            return true;
        });
        for (int i = 0; i < fight.foxes.size(); i++)
            mirrors.get(fight.foxes.get(i)).step(i);
        casts();
    }

    /** How long and how wide the shadow is that she casts, half of it in blocks, and how far from her its middle is. */
    private static final double LONG = 3.4, BROAD = 4.1, BEHIND = 4.4;

    /** The moon is behind the northern gate, so her shadow falls to the south. */
    private void casts() {
        boolean lit = fight.searching() && fight.moonlit();
        if (lit == (shadow != null)) return;
        if (lit) {
            Fox her = fight.foxes.get(fight.real);
            shadow = model("shrine_shadow", at(her.x, .08, her.z), shade(.05));
            ItemDisplay grows = shadow;
            later(() -> glide(grows, shade(1), 5));
        } else {
            glide(shadow, shade(.02), 4);
            leaving.put(shadow, clock + 5);
            shadow = null;
        }
    }

    private static Transformation shade(double k) {
        return held(spot(0, 0, BEHIND * k), new Quaternionf(), new Vector3f((float) BROAD, 1, (float)
                Math.max(.05, LONG * k)));
    }

    // ---------------------------------------------------------------- the flames that guard her

    private final Map<Flame, ItemDisplay> embers = new IdentityHashMap<>();

    private void embers() {
        int now = fight.now();
        for (Flame flame : fight.flames)
            if (flame.burns())
                embers.computeIfAbsent(flame, f -> {
                    ItemDisplay ember = prop(look("wisp"), 0, 0, 0, 0, .1f);
                    later(() -> runs(ember, f, .3f, 0));
                    later(() -> later(() -> runs(ember, f, 1.4f, 6)));
                    return ember;
                });
        embers.entrySet().removeIf(entry -> {
            Flame flame = entry.getKey();
            ItemDisplay ember = entry.getValue();
            if (!fight.flames.contains(flame) || !flame.burns()) {
                if (!flame.burns()) {
                    double x = flame.x(flame.out), z = flame.z(flame.out);
                    // Over the head of the one who runs through it, not into their eyes.
                    puff(at(x, 3.3, z), "jadeit_dym", 0xdfffee, 2.8, 2.8, 5, 14, false);
                    puff(at(x, 3, z), "swiatlo_blysk", SAFE, 2.6, 2.6, 2, 7, false);
                    world.spawnParticle(Particle.CLOUD, at(x, 3, z), 8, .4, .3, .4, .03);
                }
                vanishes(ember, 3);
                return true;
            }
            if (now - flame.born > 8 && clock % 2 == 0) runs(ember, flame, 1.4f, 2);
            if (clock % 3 == 0) sparks(flame.x(now), 1, flame.z(now), 1, .4);
            return false;
        });
    }

    /** The flame runs on its way like a small fox. */
    private void runs(ItemDisplay ember, Flame flame, float size, int blend) {
        double at = fight.now() + blend, x = flame.x(at), z = flame.z(at);
        double way = Math.atan2(flame.x(at + 1) - x, flame.z(at + 1) - z);
        double hop = .28 * Math.abs(Math.sin(at * .23 + flame.far));
        move(ember, (float) x, (float) hop, (float) z, (float) way, size, blend);
    }

    // ---------------------------------------------------------------- the lanterns

    private final Map<Lantern, Lamp> lamps = new IdentityHashMap<>();

    /** One of the lanterns, with the plate under it. */
    private final class Lamp {
        /** How high it hangs, from how far above it comes, and how large it is. */
        private static final double HANGS = 4.3, FROM = 13, SIZE = 1.3;
        /** How high her light goes. */
        private static final double TALL = 14;

        private static final int EVERY = 4;
        /** What part of its colour an unlit one shows. */
        private static final double DIM = .42;

        private final Lantern lantern;
        private final int tone;
        private final ItemDisplay body, plate;
        private final double late = 100 * Math.random();
        private int shown = -1;

        Lamp(Lantern lantern, int tone) {
            this.lantern = lantern;
            this.tone = tone;
            body = tinted("lantern", dim(), lantern.x, 0, lantern.z, hangs(0));
            plate = tinted("plate", dim(), lantern.x, .06, lantern.z, sized(.1, 1, .1, 0));
            later(() -> glide(plate, sized(PLATE, 1, PLATE, 0), 14));
        }

        private int dim() {
            return mixed(0x0a0a12, tone, DIM);
        }

        private Transformation hangs(double k) {
            double swing = .07 * Math.sin((clock + late) * .07);
            Quaternionf turn = new Quaternionf().rotateZ((float) swing).rotateX((float) (.6 * swing));
            return held(spot(0, HANGS + FROM * (1 - k) * (1 - k), 0), turn, (float) SIZE);
        }

        void step() {
            int now = fight.now(), t = fight.at();
            if (clock % EVERY == 0)
                glide(body, hangs(Math.clamp((t + EVERY) / (double) VixenFight.DESCENDS, 0, 1)), EVERY);
            boolean lit = now >= lantern.lit && now - lantern.lit < (fight.asks() ? 26 : VixenFight.NOTE);
            boolean broken = now >= lantern.burst && now - lantern.burst < 12;
            boolean helps = fight.helps() == lantern && now % 12 < 7;
            int color = broken ? 0x3a1010 : lit || helps ? tone : dim();
            if (color != shown) {
                shown = color;
                body.setItemStack(dye("lantern", color));
                plate.setItemStack(dye("plate", color));
            }
            if (now == lantern.lit) rings();
            if (now == lantern.burst) breaks();
        }

        /** Its light falls on the plate. When she has lit it a beam rises above her as well, or she would hide it. */
        private void rings() {
            boolean hers = !fight.asks() && fight.danced < fight.dance.length;
            ItemDisplay beam = stands("swiatlo_snop", tone, lantern.x, lantern.z, hers ? 5 : 3, hers ? TALL : HANGS);
            leaving.put(beam, clock + (hers ? VixenFight.NOTE : 11));
            splash("ring", lantern.x, lantern.z, 2.6 * PLATE, 6, 11, tone);
            puff(at(lantern.x, HANGS, lantern.z), "swiatlo_blysk", tone, 4.4, 4.4, 2, 8, false);
            world.spawnParticle(Particle.WAX_OFF, at(lantern.x, HANGS, lantern.z), 10, .7, .7, .7, 0);
        }

        private void breaks() {
            puff(at(lantern.x, HANGS - 1, lantern.z), "feniks_wybuch", PLAIN, 5, 5, 3, 10, false);
            splash("shock", lantern.x, lantern.z, 4.4, 4, 9, RED);
            world.spawnParticle(Particle.LAVA, at(lantern.x, 2, lantern.z), 10, .5, 1, .5);
        }

        /** The dance is over: it goes back to where it came from. */
        void leaves() {
            glide(body, hangs(0), 24);
            leaving.put(body, clock + 25);
            vanishes(plate, 8);
        }

        void remove() {
            body.remove();
            plate.remove();
        }
    }

    private void lamps() {
        for (int i = 0; i < fight.lanterns.size(); i++) {
            int tone = TONES[i % LAMPS];
            lamps.computeIfAbsent(fight.lanterns.get(i), lantern -> new Lamp(lantern, tone));
        }
        lamps.entrySet().removeIf(entry -> {
            if (fight.lanterns.contains(entry.getKey())) {
                entry.getValue().step();
                return false;
            }
            entry.getValue().leaves();
            return true;
        });
    }

    // ---------------------------------------------------------------- the moon

    /** How high it stands over the shrine, from how far below that it comes, how far off it is, and how large. */
    private static final double HIGH = 26, RISES = 20, FAR = -43, WIDE = 9.5;

    private static final int DRIFTS = 5, MOON = 0xfff6d8, BLOOD = 0xff5a3c, CLOUD = 0x8a94c4, NIGHT = 0x1c2440;
    private ItemDisplay moon, halo;
    private final List<ItemDisplay> clouds = new ArrayList<>();
    /** How much of it is behind the clouds, 0 to 1, and the colour it has now. */
    private double veiled;

    private int shine;

    /**
     * The moon rises behind the northern gate, and hides whenever that suits her.
     *
     * @param risen how much of its way up is behind it, 0 to 1
     */
    void moon(double risen, boolean shines) {
        veiled = Math.clamp(veiled + (shines ? -.09 : .09), 0, 1);
        int color = mixed(furious ? BLOOD : MOON, NIGHT, .13 * Math.round(6 * veiled));
        double y = HIGH - RISES * (1 - risen);
        if (moon == null) {
            halo = paint("glow", color, 0, 0, 0, light(y));
            halo.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            moon = tinted("moon", color, 0, 0, 0, held(spot(0, y, FAR), new Quaternionf(), (float) WIDE));
            for (int side = -1; side <= 1; side += 2) clouds.add(tinted("cloud", CLOUD, 0, 0, 0, drifts(side, y)));
        } else if (clock % DRIFTS == 0) {
            glide(halo, light(y), DRIFTS);
            glide(moon, held(spot(0, y, FAR), new Quaternionf(), (float) WIDE), DRIFTS);
            for (int i = 0; i < 2; i++) glide(clouds.get(i), drifts(2 * i - 1, y), DRIFTS);
        }
        if (color == shine) return;
        shine = color;
        moon.setItemStack(dye("moon", color));
        halo.setItemStack(WeaponItems.shape("glow", color));
    }

    private static Transformation light(double y) {
        Transformation how = sized(36, 36, 1, 0);
        how.getTranslation().set(0, (float) y, (float) FAR - .6f);
        return how;
    }

    /** One cloud on each side of it, until they close before it. */
    private Transformation drifts(int side, double y) {
        double x = side * (31 - 26 * soft(veiled)) + 1.6 * Math.sin(clock * .011 + side);
        return held(spot(x, y - 1.5 + 4.5 * side, FAR + 2 - side), new Quaternionf(), spot(8.4, 6.4, 1));
    }

    private static double soft(double k) {
        return k * k * (3 - 2 * k);
    }

    // ---------------------------------------------------------------- her mask

    /** Half of her mask breaks off and lies on the gravel for a while. */
    void breaks(Vector3f from, double way) {
        double[] to = SHRINE.within(from.x + 4.6 * Math.sin(way + .7), from.z + 4.6 * Math.cos(way + .7), 1);
        new Flight("shrine_shard", 2.7f, from, spot(to[0], .5, to[1]), 17, 2.4)
                .turned(facing(way + 1.2).rotateX(-1.35f), .42)
                .stays(110)
                .then(() -> rubble(to[0], .4, to[1], Material.EMERALD_BLOCK, 14, .3))
                .flies();
        puff(at(from.x, from.y, from.z), "jadeit_odlamki", JADE, 7, 7, 3, 9, false);
        rubble(from.x, from.y, from.z, Material.EMERALD_BLOCK, 50, .8);
    }

    // ---------------------------------------------------------------- her end

    private final List<Soul> souls = new ArrayList<>();
    private final List<ItemDisplay> risers = new ArrayList<>();
    private FoxShade kit;

    /** Ticks until a flame that has left her is as high as the stars. */
    private static final int SOARS = 62;

    /** The flame of one of her tails: it goes up in a wide circle until it is a star. */
    private final class Soul {
        private final Vector3f from;
        private final double turn = 2 * Math.PI * Math.random();
        private final int born = clock;
        private final ItemDisplay body;

        Soul(Vector3f from) {
            this.from = from;
            body = prop(look("flame"), 0, 0, 0, 0, .1f);
            holds(0, 0);
        }

        private Vector3f at(int t) {
            double far = .05 * t, angle = turn + t * .075;
            return spot(
                    from.x + far * Math.sin(angle),
                    from.y - .6 + .004 * t * t + .05 * t,
                    from.z + far * Math.cos(angle));
        }

        private void holds(int t, int blend) {
            Vector3f at = at(t);
            move(body, at.x, at.y, at.z, (float) turn, Math.min(1, .3f + .08f * t), blend);
        }

        boolean step() {
            int t = clock - born;
            if (t % 3 == 0) holds(t + 3, 3);
            // What was red with rage is jade again.
            if (t == 14) body.setItemStack(item("shrine_flame"));
            if (t < SOARS) return false;
            Vector3f at = at(t);
            puff(VixenProps.this.at(at.x, at.y + 1, at.z), "swiatlo_blysk", JADE, 5, 5, 2, 9, false);
            body.remove();
            return true;
        }
    }

    void soars(Vector3f from) {
        souls.add(new Soul(from));
        sparks(from.x, from.y, from.z, 8, .3);
    }

    /** She has lost: what was red with rage calms down. */
    void beaten() {
        furious = false;
    }

    /** Ticks of what the little fox does: it looks about, bows, turns round and trots away. */
    private static final int LOOKS = 26, BOWS = 62, TURNS = 72, TROTS = 122;

    private double[] gate;

    /**
     * What is left of her: a little fox that bows and goes home through the nearest gate.
     *
     * @param t ticks since she was gone
     * @param way where the party is
     */
    void kit(int t, double x, double z, double way) {
        if (kit == null) {
            kit = new FoxShade(this, false);
            gate = GATEWAYS[0];
            for (double[] other : GATEWAYS)
                if (Math.hypot(other[0] - x, other[1] - z) < Math.hypot(gate[0] - x, gate[1] - z)) gate = other;
        }
        if (t > TROTS) return;
        if (t == TROTS) {
            leaves(gate[0], 1, gate[1], 3.4);
            kit.remove();
            return;
        }
        if (t % 2 != 0) return;
        double home = Math.atan2(gate[0] - x, gate[1] - z),
                k = Math.clamp((t - TURNS) / (double) (TROTS - TURNS), 0, 1);
        double turns = soft(Math.clamp((t - BOWS) / (double) (TURNS - BOWS), 0, 1));
        double yaw = way + Math.IEEEremainder(home - way, 2 * Math.PI) * turns,
                fast = k > 0 ? 1 : .6 * Math.sin(Math.PI * turns);
        double bow = t < LOOKS || t > BOWS
                ? 0
                : Math.min(1, 1.7 * Math.sin(Math.PI * (t - LOOKS) / (double) (BOWS - LOOKS)));
        kit.holds(
                Shape.KIT,
                FoxShade.trots(t * .55, fast, bow, t),
                x + (gate[0] - x) * k,
                t < 10 ? 4 * 1.2 * (t / 10.0) * (1 - t / 10.0) : 0,
                z + (gate[1] - z) * k,
                yaw,
                0,
                1.25,
                2);
    }

    /** Lanterns for those who have freed the shrine: they go up one after another. */
    void rises(int number) {
        double angle = number * 2.4, far = 9 + 8.0 * ((number * 5) % 7) / 6;
        double[] at = SHRINE.within(far * Math.sin(angle), far * Math.cos(angle), 1.2);
        ItemDisplay lantern = tinted(
                "lantern", TONES[number % LAMPS], at[0], 0, at[1], held(spot(0, .6, 0), new Quaternionf(), .05f));
        later(() -> glide(lantern, held(spot(0, 1.4, 0), new Quaternionf(), .85f), 10));
        later(() -> risers.add(lantern));
    }

    private static final int FLOATS = 10;

    /** One tick after her end. */
    void mourns() {
        flies();
        burns();
        souls.removeIf(Soul::step);
        if (clock % FLOATS != 0) return;
        for (int i = 0; i < risers.size(); i++) {
            ItemDisplay lantern = risers.get(i);
            float y = lantern.getTransformation().getTranslation().y;
            double swing = .10 * Math.sin(clock * .04 + i);
            glide(lantern, held(spot(0, y + 1.15, 0), new Quaternionf().rotateZ((float) swing), .85f), FLOATS);
        }
    }

    // ---------------------------------------------------------------- the end

    @Override
    void clear() {
        super.clear();
        fires.clear();
        wisps.values().forEach(ItemDisplay::remove);
        wisps.clear();
        if (spell != null) spell.remove();
        spell = null;
        films.forEach(ItemDisplay::remove);
        films.clear();
        eyes.forEach(ItemDisplay::remove);
        eyes.clear();
        watched = List.of();
        runners.values().forEach(FoxShade::remove);
        runners.clear();
        mirrors.values().forEach(Mirror::remove);
        mirrors.clear();
        if (shadow != null) shadow.remove();
        shadow = null;
        embers.values().forEach(ItemDisplay::remove);
        embers.clear();
        lamps.values().forEach(Lamp::remove);
        lamps.clear();
    }

    @Override
    void leave() {
        super.leave();
        if (moon != null) {
            moon.remove();
            halo.remove();
        }
        clouds.forEach(ItemDisplay::remove);
        souls.forEach(soul -> soul.body.remove());
        risers.forEach(ItemDisplay::remove);
        if (kit != null) kit.remove();
    }
}
