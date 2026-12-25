package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.CitadelFight.PRISMS;
import static pl.mchosting.server.legendy.Lair.CAVERN;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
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
import pl.mchosting.server.legendy.CitadelFight.Act;
import pl.mchosting.server.legendy.CitadelFight.Chord;
import pl.mchosting.server.legendy.CitadelFight.Crystal;
import pl.mchosting.server.legendy.CitadelFight.Spike;
import pl.mchosting.server.legendy.CitadelFight.Star;
import pl.mchosting.server.legendy.DuelFight.Fall;
import pl.mchosting.server.legendy.DuelFight.Prey;

/**
 * Everything in the cavern that is not the guardian of the geode himself: his beams of light, the crystals at the edge
 * that throw them on, those that break out of the floor and those that sing, what comes down from the ceiling, and the
 * tree that grows out of his heart in the end. The models are made by {@code resourcepack/legendy_citadel.py}.
 */
final class CitadelProps extends LooseProps {
    static final int SAFE = 0x58ff7a;

    private static final int RED = 0xff3b30, DARK = 0x2b2338, DUST = 0xa9a393;
    /** The colour of his light, and what becomes of it in the second phase. */
    private static final int ROSE = 0xff4fe0, VIOLET = 0x7a5cff;
    /** The thread in the middle of every beam. */
    private static final int BRIGHT = 0xffe8fb;
    /** The crystals that sing, from the deepest voice to the highest: while they do, and while they are silent. */
    private static final int[] SINGS = {0x8fa8ff, 0xff8be8, 0xaef8ff}, RESTS = {0x3a50c8, 0xb8399a, 0x2f9fb4};

    /** The models that change their look with him, and those that do not. */
    private static final List<String> HIS = List.of("prism_lit", "thorn", "wave", "chip"),
            OTHERS =
                    List.of(
                            "prism", "singer0", "singer1", "singer2", "spike", "stone", "tree", "bloom", "glow",
                            "thread");

    private final CitadelFight fight;
    /** Whether the second phase shows on everything here. */
    private boolean furious;
    /** Where his eye is now; it looks at the first crystal of the labyrinth. */
    Vector3f eye = new Vector3f(0, 5, 0);

    CitadelProps(Location middle, CitadelFight fight) {
        super(middle, fight);
        this.fight = fight;
        furious = fight.awakened();
        for (int i = 0; i < PRISMS; i++) {
            double x = CitadelFight.prismX(i), z = CitadelFight.prismZ(i);
            prisms[i] = within(prop("cavern_prism", x, 0, z, (float) Math.atan2(-x, -z), PRISM), 4, 6);
        }
    }

    /** All models of the cavern, for the check of the resource pack. */
    static List<String> models() {
        return Stream.concat(HIS.stream().flatMap(name -> Stream.of(name, "fury_" + name)), OTHERS.stream())
                .map(name -> "legendy/cavern_" + name)
                .toList();
    }

    private String look(String name) {
        return (furious ? "cavern_fury_" : "cavern_") + name;
    }

    int color() {
        return furious ? VIOLET : ROSE;
    }

    /** From now on his light has another colour. */
    void rages() {
        furious = true;
    }

    private static Vector3f spot(double x, double y, double z) {
        return new Vector3f((float) x, (float) y, (float) z);
    }

    /** So many blocks from a spot one way. */
    private static Vector3f spot(double x, double z, double way, double far, double y) {
        return spot(x + far * Math.sin(way), y, z + far * Math.cos(way));
    }

    // ---------------------------------------------------------------- every tick

    /** What he was doing a tick ago, and in which tick of that something was going to happen. */
    private Act was;

    private int due;

    @Override
    void follow() {
        flies();
        boolean struck = fight.act() == was && fight.at() == due;
        shines(struck);
        was = fight.act();
        due = fight.impact();
        prisms();
        thorns();
        rings(look("wave"), 1.15f, Particle.END_ROD);
        stars();
        drops();
        needles();
        voices();
    }

    // ---------------------------------------------------------------- how things are put here

    /** A thing that gets its colour from here, held any way. */
    private ItemDisplay tinted(String name, int color, Location foot, Transformation how) {
        return world.spawn(foot, ItemDisplay.class, e -> {
            e.setPersistent(false);
            e.setItemStack(WeaponItems.dyed("legendy/cavern_" + name, color));
            e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            e.setBrightness(new Display.Brightness(15, 15));
            e.setTransformation(how);
        });
    }

    private static void outline(ItemDisplay display, int color) {
        display.setGlowing(color != 0);
        if (color != 0) display.setGlowColorOverride(Color.fromRGB(color));
    }

    /** Grains of light that fly from one place to another. */
    void streams(Vector3f from, Vector3f to, int color, int count, int ticks) {
        world.spawnParticle(
                Particle.TRAIL,
                at(from.x, from.y, from.z),
                count,
                .25,
                .25,
                .25,
                0,
                new Particle.Trail(at(to.x, to.y, to.z), Color.fromRGB(color), ticks));
    }

    void sparks(Vector3f at, int count, double wide, double fast) {
        world.spawnParticle(Particle.END_ROD, at(at.x, at.y, at.z), count, wide, wide, wide, fast);
    }

    /** Something breaks: so many pieces of crystal and of stone fly about and lie there for a while. */
    void bursts(double x, double y, double z, int chips, int stones, double wide) {
        for (int i = 0; i < chips + stones; i++) {
            boolean stone = i >= chips;
            double way = 2 * Math.PI * Math.random(), far = wide * (.45 + .55 * Math.random());
            float size = (float) (.5 + .55 * Math.random());
            Quaternionf lies = facing(way).rotateX((float) (Math.PI / 2 + some(.3)));
            Vector3f to = spot(x + far * Math.sin(way), .12 + .1 * size, z + far * Math.cos(way));
            if (!CAVERN.inside(to.x, to.z)) continue;
            new Flight(
                            stone ? "cavern_stone" : look("chip"),
                            size,
                            spot(x + some(.4), y + some(.4), z + some(.4)),
                            to,
                            9 + (int) (.9 * far + 5 * Math.random()),
                            .8 + 1.8 * Math.random())
                    .turned(lies, .45)
                    .stays(24 + (int) (40 * Math.random()))
                    .flies();
        }
        rubble(x, y, z, Material.AMETHYST_BLOCK, 10 * chips, .6);
        if (stones > 0) rubble(x, y, z, Material.TUFF, 12 * stones, .7);
    }

    // ---------------------------------------------------------------- light

    /** Where light goes from and to, and how wide it is there. */
    private record Ray(Vector3f from, Vector3f to, double wide) {
        Ray wide(double other) {
            return new Ray(from, to, other);
        }
    }

    /** How wide the line is that shows where a beam will go, and how high over the floor most of them are. */
    private static final double LINE = .22, HIGH = 1.3;
    /** Ticks in which a line becomes a beam. */
    private static final int SWELLS = 5;

    /** A beam: a glow, and in the middle of it a thread as bright as the sun. */
    private final class Beam {
        private final ItemDisplay glow, thread;
        private Ray shown;

        Beam(Ray first) {
            shown = first;
            glow = tinted("glow", color(), middle, lies(first, first.wide));
            thread = tinted("thread", BRIGHT, middle, lies(first, core(first)));
            outline(thread, color());
        }

        /** How large the thread is: a line is little more than that, and it goes with the beam. */
        private static double core(Ray ray) {
            return Math.min(1, ray.wide / LINE) * (.4 + .85 * ray.wide);
        }

        private static Transformation lies(Ray ray, double wide) {
            Vector3f way = new Vector3f(ray.to).sub(ray.from);
            // The glow is painted on what looks up, so that side stays above.
            Quaternionf turn =
                    facing(Math.atan2(way.x, way.z)).rotateX((float) -Math.atan2(way.y, Math.hypot(way.x, way.z)));
            Vector3f size = spot(wide, wide, Math.max(.01, way.length()));
            return new Transformation(way.mul(.5f).add(ray.from), turn, size, new Quaternionf());
        }

        void goes(Ray ray, int blend) {
            if (ray.equals(shown)) return;
            shown = ray;
            glide(glow, lies(ray, ray.wide), blend);
            glide(thread, lies(ray, core(ray)), blend);
        }

        void ends() {
            goes(shown.wide(.01), 3);
            leaving.put(glow, clock + 4);
            leaving.put(thread, clock + 4);
        }

        void remove() {
            glow.remove();
            thread.remove();
        }
    }

    /** What is there for a moment only: it is as wide as it will ever be at once, and then it fades. */
    private record Flare(Ray ray, int born, int ends) {
        Ray at(int now) {
            double left = (ends - now) / (double) (ends - born);
            return left > .6 ? ray : ray.wide(ray.wide * left / .6);
        }
    }

    /** What belongs to what: the light there is now, how it is seen, and what announced a blow a tick ago. */
    private final Map<Object, Ray> rays = new HashMap<>();

    private final Map<Object, Beam> beams = new HashMap<>();
    private final List<Ray> announced = new ArrayList<>();
    private final List<Flare> flares = new ArrayList<>();

    /** @param struck whether what was announced happens now */
    private void shines(boolean struck) {
        if (struck) for (Ray ray : announced) flares(ray.wide(shoots()), shows());
        announced.clear();
        rays.clear();
        switch (fight.act()) {
            case EYE, CROSS -> sweeps();
            case VOLLEY -> lanes();
            case MAZE -> maze();
            case GEODE -> slits();
            case COLLAPSE -> aims();
            default -> {}
        }
        flares.removeIf(flare -> clock >= flare.ends);
        for (Flare flare : flares) rays.put(flare, flare.at(clock));
        beams.entrySet().removeIf(entry -> {
            if (rays.containsKey(entry.getKey())) return false;
            entry.getValue().ends();
            return true;
        });
        rays.forEach((of, ray) -> {
            Beam beam = beams.get(of);
            if (beam == null) beams.put(of, new Beam(ray));
            else beam.goes(ray, CitadelMotion.AHEAD);
        });
    }

    /** How wide the beam is that follows a line, and for how long it is seen. */
    private double shoots() {
        return switch (was) {
            case COLLAPSE -> 2.2 * CitadelFight.CANNON;
            case GEODE -> 2.1 * CitadelFight.SLIT;
            default -> 1.7;
        };
    }

    private int shows() {
        return was == Act.COLLAPSE ? CitadelFight.FIRES : 8;
    }

    private void flares(Ray ray, int ticks) {
        flares.add(new Flare(ray, clock, clock + ticks));
        sparks(ray.to, 14, .3, .12);
        world.spawnParticle(Particle.FLASH, at(ray.to.x, ray.to.y, ray.to.z), 1, 0, 0, 0, 0, Color.fromRGB(color()));
    }

    /** One shot that is seen for a moment, wherever it goes. */
    void fires(Vector3f from, Vector3f to) {
        flares(new Ray(from, to, 1.6), 10);
    }

    /** A line becomes brighter the nearer the blow is. */
    private void announces(Object of, Vector3f from, Vector3f to) {
        int left = fight.impact() - fight.at();
        Ray ray = new Ray(from, to, left > SWELLS ? LINE : LINE + .06 * (SWELLS - left));
        rays.put(of, ray);
        announced.add(ray);
    }

    /** The beam of his eye or the four of the cross, a little ahead of the ticks a client needs to get there. */
    private void sweeps() {
        boolean cross = fight.act() == Act.CROSS;
        double all = 2.3 * (cross ? CitadelFight.ARM : CitadelFight.GAZE);
        double wide = Math.max(LINE, all * (1 - fight.waits() / (double) SWELLS));
        for (int i = 0; i < fight.beams(); i++) {
            double way = fight.points(fight.at() + CitadelMotion.AHEAD) + i * Math.PI / 2;
            double far = fight.room(fight.x, fight.z, Math.sin(way), Math.cos(way), 0);
            Vector3f to = spot(fight.x, fight.z, way, far, .5);
            rays.put(i, new Ray(spot(fight.x, fight.z, way, cross ? .3 : CitadelMotion.EYE + .3, .5), to, wide));
            if (wide > LINE) sparks(to, 1, .15, .06);
        }
    }

    /** How far before his middle the mouths of his cannons are when they stand side by side, and how high. */
    static final double MOUTH = 4.2, ROW = 1.2;
    /** How high the mouth of his cannon is over the floor. */
    static final double MUZZLE = 2.4;

    private void lanes() {
        if (fight.at() < CitadelFight.AIMS || fight.at() >= fight.impact()) return;
        double sin = Math.sin(fight.rowWay), cos = Math.cos(fight.rowWay);
        for (int i = 0; i < CitadelFight.SHARDS; i++) {
            if (!fight.loads(i)) continue;
            double x = fight.rowX + fight.lane(i) * cos, z = fight.rowZ - fight.lane(i) * sin;
            double far = fight.room(x, z, sin, cos, 0);
            if (far > MOUTH + 1) announces(i, spot(x, z, fight.rowWay, MOUTH, ROW), spot(x, z, fight.rowWay, far, ROW));
        }
    }

    private void slits() {
        int left = fight.impact() - fight.at();
        if (fight.impact() == CitadelFight.NEVER || left <= 0) return;
        if (fight.at() >= fight.time) {
            // Nobody has opened his shell in time, and the light bursts out of it on all sides.
            double k = Math.max(0, 1 - left / 34.0);
            for (int i = 0; i < 10; i++) {
                double way = i * Math.PI / 5 + .02 * clock, high = i % 2 == 0 ? 1 : 3 + 4 * k;
                rays.put(
                        i,
                        new Ray(
                                spot(0, 0, way, 2.4, 2 + (i % 2)),
                                spot(0, 0, way, 4 + 15 * k, high),
                                LINE + 1.1 * k * k));
            }
            return;
        }
        for (int i = 0; i < fight.shots.size(); i++) {
            double way = fight.shots.get(i), far = fight.room(0, 0, Math.sin(way), Math.cos(way), 0);
            announces(i, spot(0, 0, way, 2.6, 1.6), spot(0, 0, way, far, HIGH));
        }
    }

    private void aims() {
        if (fight.at() < fight.charges || fight.at() >= fight.impact()) return;
        for (int i = 0; i < fight.party.size(); i++) {
            if (!fight.party.get(i).up()) continue;
            double way = fight.aims[i], far = fight.reaches(way) - (fight.stops(way) == null ? 0 : .9);
            announces(i, spot(0, 0, way, 3.4, MUZZLE), spot(0, 0, way, Math.max(5, far), 1.6));
        }
    }

    private static Vector3f prism(int i) {
        return spot(CitadelFight.prismX(i), HIGH, CitadelFight.prismZ(i));
    }

    /** The way of the beam is drawn from crystal to crystal, then all of it burns. */
    private void maze() {
        int seen = fight.traced(), since = fight.at() - fight.began;
        for (int i = 0; i < seen; i++) {
            Chord chord = fight.path.get(i);
            Vector3f from = prism(chord.from());
            float k = Math.min(1, (since - i * fight.runs() + 2) / (float) fight.runs());
            int left = fight.impact() - fight.at();
            double wide = seen == fight.path.size() && left < SWELLS ? LINE + .06 * (SWELLS - left) : LINE;
            rays.put(chord, new Ray(from, new Vector3f(from).lerp(prism(chord.to()), k), wide));
        }
        if (seen > 0) rays.put("eye", new Ray(eye, prism(fight.path.getFirst().from()), LINE));
        int burns = fight.blazes - fight.at();
        if (burns <= 0) return;
        boolean fresh = burns > CitadelFight.BLAZES - 6;
        // It flickers for as long as it burns.
        double wide = fresh ? 2.2 * CitadelFight.BEAM : 2.1 * CitadelFight.GLOWS * (1 + .06 * Math.sin(1.9 * clock));
        for (Chord chord : fight.burning)
            rays.put(chord, new Ray(prism(chord.from()), prism(chord.to()), burns < 4 ? .25 * burns * wide : wide));
        if (fresh) rays.put("eye", new Ray(eye, prism(fight.burning.getFirst().from()), 1.2));
    }

    // ---------------------------------------------------------------- the crystals at the edge

    /** How large they are. */
    private static final float PRISM = 2.4f;

    private final ItemDisplay[] prisms = new ItemDisplay[PRISMS];
    private final boolean[] lit = new boolean[PRISMS];

    /** Whatever light touches them is in them for as long as it is there. */
    private void prisms() {
        boolean[] now = new boolean[PRISMS];
        if (fight.act() == Act.MAZE) {
            for (Chord chord : fight.path.subList(0, fight.traced())) now[chord.from()] = now[chord.to()] = true;
            if (fight.at() < fight.blazes) for (Chord chord : fight.burning) now[chord.from()] = now[chord.to()] = true;
        }
        for (int i = 0; i < PRISMS; i++) {
            if (now[i] == lit[i]) continue;
            lit[i] = now[i];
            prisms[i].setItemStack(item(lit[i] ? look("prism_lit") : "cavern_prism"));
            outline(prisms[i], lit[i] ? color() : 0);
        }
    }

    // ---------------------------------------------------------------- crystals out of the floor

    /** Crystals that have yet to break out of the floor, and the tick in which each of them does. */
    private record Thorn(double x, double z, float size, int due) {}

    private final List<Thorn> thorns = new ArrayList<>();

    void thorn(double x, double z, double size, int later) {
        if (CAVERN.inside(x, z)) thorns.add(new Thorn(x, z, (float) size, clock + later));
    }

    private void thorns() {
        thorns.removeIf(thorn -> {
            if (clock < thorn.due) return false;
            float yaw = (float) (2 * Math.PI * Math.random());
            ItemDisplay crystal = within(prop(look("thorn"), thorn.x, 0, thorn.z, yaw, .1f), 3, 3);
            later(() -> move(crystal, 0, 0, 0, yaw, thorn.size, 3));
            lying.put(crystal, clock + 26 + (int) (10 * Math.random()));
            return true;
        });
    }

    /** He has come down so hard that the floor breaks all around him. */
    void crashes(double x, double z, double size) {
        splash("cracks", x, z, 1.7 * size, 2, 90, DARK);
        splash("shock", x, z, 2.4 * size, 5, 11, color());
        puff(at(x, 1.6, z), "geoda_olsnienie", color(), 1.5 * size, 1.5 * size, 2, 8, false);
        for (int i = 0; i < 14; i++) {
            double way = i * Math.PI / 7 + some(.15), far = (i % 2 == 0 ? .92 : .6) * size;
            thorn(x + far * Math.sin(way), z + far * Math.cos(way), i % 2 == 0 ? 1.5 : 1.1, i % 2 == 0 ? 2 : 1);
        }
        rubble(x, .4, z, Material.POLISHED_DEEPSLATE, 120, .4 * size);
    }

    /** One of his fists has struck the floor. */
    void strikes(double x, double z) {
        splash("cracks", x, z, 5, 2, 70, DARK);
        splash("shock", x, z, 2.4 * CitadelFight.KNUCKLES, 4, 9, color());
        rubble(x, .4, z, Material.POLISHED_DEEPSLATE, 70, 1);
        dust(x, z, 3.4);
    }

    void dust(double x, double z, double size) {
        puff(at(x, size * .28, z), "bestia_kurz", DUST, size, size * .8, 4, 13, false);
    }

    // ---------------------------------------------------------------- crystals that burst into stars

    private final Map<Star, ItemDisplay> buds = new IdentityHashMap<>();

    private void stars() {
        int now = fight.now();
        for (Star star : fight.stars)
            buds.computeIfAbsent(star, s -> {
                ItemDisplay bud = within(prop(look("thorn"), s.x(), 0, s.z(), (float) s.turn(), .1f), 3, 3);
                later(() -> move(bud, 0, 0, 0, (float) s.turn(), .7f, 6));
                outline(bud, color());
                splash("cracks", s.x(), s.z(), 3, 3, s.hit() - s.born() + 8, DARK);
                rubble(s.x(), .2, s.z(), Material.AMETHYST_BLOCK, 14, .4);
                return bud;
            });
        buds.entrySet().removeIf(entry -> {
            Star star = entry.getKey();
            ItemDisplay bud = entry.getValue();
            int left = star.hit() - now;
            if (left > 0 && fight.stars.contains(star)) {
                // It grows all the time, and in the end it trembles.
                if (left % 4 == 0) {
                    float size = 1.5f - .8f * left / (star.hit() - star.born());
                    float shivers = left < 13 ? (float) some(.12) : 0;
                    move(bud, shivers, 0, -shivers, (float) star.turn() + 2 * shivers, size, 4);
                }
                return false;
            }
            bud.remove();
            if (left <= 0) bursts(star);
            return true;
        });
    }

    private void bursts(Star star) {
        for (int i = 0; i < star.beams(); i++) {
            double way = star.turn() + i * 2 * Math.PI / star.beams();
            double far = Math.min(CitadelFight.SHINES, fight.room(star.x(), star.z(), Math.sin(way), Math.cos(way), 0));
            Vector3f to = spot(star.x(), star.z(), way, far, .9);
            flares.add(new Flare(new Ray(spot(star.x(), .9, star.z()), to, 2 * CitadelFight.RAY), clock, clock + 9));
        }
        puff(at(star.x(), 1, star.z()), "geoda_olsnienie", color(), 5, 5, 2, 8, false);
        bursts(star.x(), .7, star.z(), 5, 0, 4);
    }

    // ---------------------------------------------------------------- what comes down from the ceiling

    /** Ticks a spike falls, how large it is, and how high its middle is over the floor when it is stuck there. */
    private static final int FLIGHT = 12;

    private static final float SPIKE = 2, STUCK = 1.8f;

    /** A spike on its way, and the circle where it will come down. */
    private final class Drop {
        private final Fall fall;
        private final DangerMarks.Circle circle;
        private final ItemDisplay body;
        private final double top;
        private final float yaw = (float) (2 * Math.PI * Math.random());

        Drop(Fall fall) {
            this.fall = fall;
            circle = new DangerMarks.Circle(at(fall.x(), 0, fall.z()), fall.radius(), fight.now());
            top = CavernLair.ceiling(fall.x(), fall.z()) - 2;
            body = within(
                    model("cavern_spike", at(fall.x(), 0, fall.z()), held(spot(0, top + 2.4, 0), facing(yaw), .2f)),
                    6,
                    34);
            later(() -> glide(body, hangs(top, 0), 9));
        }

        private Transformation hangs(double high, double shivers) {
            return held(spot(shivers, high, -shivers), facing(yaw), SPIKE);
        }

        /** Returns whether it is over. */
        boolean step() {
            int left = fall.hit() - fight.now();
            if (left > 0 && left % 5 == 0) circle.grow(1 - (left - 5) / (float) (fall.hit() - fall.born()), 5);
            if (left > FLIGHT && left < FLIGHT + 12 && left % 2 == 0) glide(body, hangs(top, some(.1)), 2);
            if (left > 0 && left <= FLIGHT && left % 2 == 0) {
                double k = 1 - (left - 2) / (double) FLIGHT;
                glide(body, hangs(top + (STUCK - top) * k * k, 0), 2);
            }
            if (left > 0 && fight.falls.contains(fall)) return false;
            circle.remove();
            if (left > 0) body.remove();
            else lands();
            return true;
        }

        private void lands() {
            down.add(this.fall);
            splash("cracks", fall.x(), fall.z(), 4.4, 2, 60, DARK);
            dust(fall.x(), fall.z(), 3.6);
            Spike stays = fight.spikes.stream()
                    .filter(spike -> spike.x == fall.x() && spike.z == fall.z() && spike.fell == fight.now())
                    .findFirst()
                    .orElse(null);
            if (stays == null) {
                body.remove();
                bursts(fall.x(), 1.4, fall.z(), 3, 3, 3.4);
                return;
            }
            rubble(fall.x(), .4, fall.z(), Material.POLISHED_DEEPSLATE, 50, 1);
            needles.put(stays, new Needle(stays, within(body, 6, 7)));
        }

        void remove() {
            circle.remove();
            body.remove();
        }
    }

    private final Map<Fall, Drop> drops = new IdentityHashMap<>();
    /** What has hit the floor in this tick. */
    final List<Fall> down = new ArrayList<>();

    private void drops() {
        down.clear();
        for (Fall fall : fight.falls) if (fight.now() < fall.hit()) drops.computeIfAbsent(fall, Drop::new);
        drops.values().removeIf(Drop::step);
    }

    /** One that stands there and keeps his light off whoever is behind it. */
    private final class Needle {
        private final Spike spike;
        private final ItemDisplay body;
        private final List<ItemDisplay> shade = new ArrayList<>();
        /** Where one stands well behind it. */
        private final double wayX, wayZ, x, z;

        Needle(Spike spike, ItemDisplay body) {
            this.spike = spike;
            this.body = body;
            double far = Math.hypot(spike.x, spike.z);
            wayX = spike.x / far;
            wayZ = spike.z / far;
            x = spike.x + CitadelFight.SHADE * wayX;
            z = spike.z + CitadelFight.SHADE * wayZ;
        }

        /** Returns whether nothing is left of it. */
        boolean step() {
            boolean stands = spike.stands() && fight.spikes.contains(spike);
            shade(stands && fight.act() == Act.COLLAPSE && fight.at() >= fight.charges && fight.at() < fight.impact());
            if (stands) return false;
            // Those that are left when the feat is over fall to pieces all at once, so there are fewer of them.
            breaks(spike.stands() ? 3 : 6);
            return true;
        }

        /** Where his cannon does not get: a green light on the floor, and one high enough to be seen from afar. */
        private void shade(boolean on) {
            if (on == shade.isEmpty()) {
                if (!on) {
                    shade.forEach(ItemDisplay::remove);
                    shade.clear();
                    return;
                }
                double yaw = Math.atan2(wayX, wayZ), wide = 2 * CitadelFight.SPIKE - .3;
                double deep = Math.min(5, fight.room(spike.x, spike.z, wayX, wayZ, 0));
                Transformation strip = sized(wide, .01, deep, yaw);
                strip.getTranslation().set((float) spike.x, 0, (float) spike.z);
                shade.add(paint("beam", SAFE, 0, .1, 0, strip));
                shade.add(paint("ring", SAFE, x, .13, z, sized(2.6, 1, 2.6, 0)));
                shade.add(paint("pillar", SAFE, x, .05, z, sized(.7, 6, .7, yaw + .4)));
            }
            // Whoever is there already knows, and a light in one's face only hides him.
            if (on) shade.getLast().setViewRange(near(x, z, 2.6) ? 0 : 1);
        }

        private void breaks(int pieces) {
            body.remove();
            bursts(spike.x, 2.4, spike.z, pieces, pieces, 5);
            puff(at(spike.x, 2, spike.z), "geoda_bum", color(), 5, 5, 2, 9, false);
            dust(spike.x, spike.z, 5);
        }

        void remove() {
            shade(false);
            body.remove();
        }
    }

    /** How a model is turned, seen from the way it was drawn. */
    private static Quaternionf turned(ItemDisplay body) {
        return body.getTransformation().getLeftRotation().rotateY((float) Math.PI);
    }

    private final Map<Spike, Needle> needles = new IdentityHashMap<>();

    private void needles() {
        needles.values().removeIf(Needle::step);
    }

    private boolean near(double x, double z, double far) {
        for (Prey prey : fight.party) if (Math.hypot(prey.x() - x, prey.z() - z) < far) return true;
        return false;
    }

    // ---------------------------------------------------------------- the crystals that sing

    /** One of the three crystals that sing while he is shut. */
    final class Voice {
        private static final float SIZE = 2;
        /** For how many ticks it is red once somebody has hit it out of turn. */
        private static final int BLUSHES = 12;

        final Crystal crystal;
        final ItemDisplay body;
        private final float yaw = (float) (2 * Math.PI * Math.random());
        /** What it looks like now, and until when it is red. */
        private int shown = -1, blushes;

        private boolean whole;
        private ItemDisplay light;

        Voice(Crystal crystal) {
            this.crystal = crystal;
            body = within(
                    tinted(
                            "singer" + crystal.voice,
                            RESTS[crystal.voice],
                            at(crystal.x, 0, crystal.z),
                            sized(.02, .02, .02, yaw)),
                    4,
                    6);
        }

        private void grows(float size, int ticks) {
            move(body, 0, 0, 0, yaw, size, ticks);
        }

        void step() {
            if (whole != crystal.whole()) {
                whole = !whole;
                if (whole) {
                    later(() -> grows(SIZE, 8));
                    rubble(crystal.x, .3, crystal.z, Material.POLISHED_DEEPSLATE, 40, .8);
                    splash("cracks", crystal.x, crystal.z, 4, 2, 40, DARK);
                } else {
                    grows(.02f, 2);
                    bursts(crystal.x, 1.6, crystal.z, 9, 1, 4.6);
                    puff(at(crystal.x, 2, crystal.z), "geoda_blysk", SINGS[crystal.voice], 6, 6, 2, 9, false);
                }
            }
            boolean sounds = fight.sounds() == crystal;
            int look = !whole ? 0 : clock < blushes ? 3 : sounds ? 2 : 1;
            if (look != shown) looks(look);
            if (sounds && clock % 3 == 0)
                world.spawnParticle(
                        Particle.NOTE, at(crystal.x, 4.4, crystal.z), 0, (4 + 7 * crystal.voice) / 24.0, 0, 0, 1);
        }

        private void looks(int look) {
            boolean sang = shown == 2;
            shown = look;
            int color = look == 3 ? RED : look == 2 ? SINGS[crystal.voice] : RESTS[crystal.voice];
            body.setItemStack(WeaponItems.dyed("legendy/cavern_singer" + crystal.voice, color));
            outline(body, look == 0 ? 0 : color);
            if (look == 2) {
                grows(1.18f * SIZE, 2);
                splash("geoda_kregi", crystal.x, crystal.z, 7, 5, 13, SINGS[crystal.voice]);
                light = paint("pillar", SINGS[crystal.voice], crystal.x, .05, crystal.z, sized(1.4, 9, 1.4, yaw));
            } else if (sang && look == 1) grows(SIZE, 4);
            if (look != 2 && light != null) {
                light.remove();
                light = null;
            }
        }

        /** Somebody has hit it. */
        void rings(boolean right) {
            if (!right) {
                blushes = clock + BLUSHES;
                return;
            }
            rubble(crystal.x, 1.8, crystal.z, Material.AMETHYST_BLOCK, 16, .5);
            float leans = (float) some(.12);
            move(body, leans, 0, leans, yaw, .94f * SIZE, 2);
            later(() -> grows(SIZE, 3));
        }

        void remove() {
            body.remove();
            if (light != null) light.remove();
        }
    }

    private final Map<Crystal, Voice> voices = new IdentityHashMap<>();

    private void voices() {
        for (Crystal crystal : fight.crystals) voices.computeIfAbsent(crystal, Voice::new);
        voices.values().removeIf(voice -> {
            if (fight.crystals.contains(voice.crystal)) {
                voice.step();
                return false;
            }
            if (voice.light != null) voice.light.remove();
            shrinks(voice.body);
            return true;
        });
    }

    /** The one that stands for a crystal, or null while it has not come out of the floor yet. */
    Voice voice(Crystal crystal) {
        return voices.get(crystal);
    }

    // ---------------------------------------------------------------- where he gathers his strength

    private ItemDisplay ember;

    /** A ball of light at a spot, {@code size} blocks wide; there is none if that is nothing. */
    void gathers(Vector3f at, double size) {
        if (size <= 0) {
            if (ember != null) ember.remove();
            ember = null;
            return;
        }
        Location spot = at(at.x, at.y, at.z);
        if (ember == null) {
            ember = glow(spot, "geoda_blysk", color());
            ember.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            ember.setTransformation(sized(.05, .05, .05, 0));
            ember.setTeleportDuration(2);
            return;
        }
        ember.teleport(spot);
        if (clock % 2 == 0) glide(ember, sized(size, size, 1, 0), 2);
    }

    // ---------------------------------------------------------------- the end

    /** How large the tree is that grows out of his heart, and which way it is turned. */
    private static final float TREE = 4, TURNED = .4f;
    /** Its crowns, the one on the top first: how far to the side, ahead and up they hang, and how large they are. */
    private static final double[][] CROWNS = {
        {0, 0, 7, 3}, {2.7, 0, 4.8, 2.1}, {-2.7, 0, 4.8, 2.1}, {0, 2.6, 5.4, 1.9}, {0, -2.6, 5.4, 1.9}
    };
    /** How many blossoms it has: two on every bough and one on the top. */
    static final int BLOSSOMS = 9;

    /** What stays there until everybody goes. */
    private final List<ItemDisplay> kept = new ArrayList<>();

    /** A tree of crystal grows where his heart was. */
    void grows(double x, double z) {
        ItemDisplay tree = within(prop("cavern_tree", x, 0, z, TURNED, .1f), 10, 12);
        kept.add(tree);
        later(() -> move(tree, 0, 0, 0, TURNED, TREE, 22));
    }

    /** One of its crowns opens, the one on the top last. */
    void crowns(double x, double z, int i) {
        double[] crown = CROWNS[CROWNS.length - 1 - i];
        double sin = Math.sin(TURNED), cos = Math.cos(TURNED);
        opens(
                WeaponItems.dyed("legendy/cavern_crown", i % 2 == 0 ? 0xff8fe0 : 0xffa8ea),
                new Vector3f((float) (x + crown[0] * cos + crown[1] * sin), (float) crown[2], (float)
                        (z - crown[0] * sin + crown[1] * cos)),
                TURNED + i,
                (float) crown[3],
                12);
    }

    /** Where one of its blossoms opens. */
    Vector3f blossom(double x, double z, int i) {
        boolean top = i == BLOSSOMS - 1;
        double[] crown = CROWNS[top ? 0 : 1 + i % 4];
        double way = Math.atan2(crown[0], crown[1]) + (i < 4 ? .26 : -.28) + TURNED, far = top ? 0 : 3.8;
        double high = crown[2] + (top ? 2.9 : i < 4 ? 1 : -.4);
        return new Vector3f((float) (x + far * Math.sin(way)), (float) high, (float) (z + far * Math.cos(way)));
    }

    void blooms(Vector3f at, int i) {
        opens(item("cavern_bloom"), at, i, i == BLOSSOMS - 1 ? 2 : 1.35f, 8);
        sparks(at, 12, .3, .06);
    }

    /** Something that hangs in the air by its middle opens there. */
    private void opens(ItemStack look, Vector3f at, float yaw, float size, int ticks) {
        ItemDisplay display = within(prop("cavern_bloom", at.x, at.y, at.z, yaw, .05f), 2 * size, 12);
        display.setItemStack(look);
        kept.add(display);
        later(() -> move(display, 0, at.y - size, 0, yaw, size, ticks));
    }

    @Override
    void clear() {
        super.clear();
        beams.values().forEach(Beam::remove);
        beams.clear();
        flares.clear();
        announced.clear();
        thorns.clear();
        buds.values().forEach(ItemDisplay::remove);
        buds.clear();
        drops.values().forEach(Drop::remove);
        drops.clear();
        needles.values().forEach(Needle::remove);
        needles.clear();
        voices.values().forEach(Voice::remove);
        voices.clear();
        gathers(null, 0);
        IntStream.range(0, PRISMS).filter(i -> lit[i]).forEach(i -> {
            prisms[i].setItemStack(item("cavern_prism"));
            outline(prisms[i], 0);
        });
        Arrays.fill(lit, false);
    }

    @Override
    void leave() {
        super.leave();
        for (ItemDisplay prism : prisms) prism.remove();
        kept.forEach(ItemDisplay::remove);
    }
}
