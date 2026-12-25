package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Lair.GLADE;
import static pl.mchosting.server.legendy.MatronFight.BASIN;
import static pl.mchosting.server.legendy.MatronFight.CIRCLE;
import static pl.mchosting.server.legendy.MatronFight.CRACKS;
import static pl.mchosting.server.legendy.MatronFight.INFECTS;
import static pl.mchosting.server.legendy.MatronFight.JUMPS;
import static pl.mchosting.server.legendy.MatronFight.REGROWS;
import static pl.mchosting.server.legendy.MatronFight.TURNS;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.DuelFight.Fall;
import pl.mchosting.server.legendy.DuelFight.Prey;
import pl.mchosting.server.legendy.MatronFight.Act;
import pl.mchosting.server.legendy.MatronFight.Daughter;
import pl.mchosting.server.legendy.MatronFight.Parasol;
import pl.mchosting.server.legendy.MatronFight.Root;
import pl.mchosting.server.legendy.MatronFight.Spring;

/**
 * Everything in the glade of the mother of spores that is not her own body: the egg she sleeps in, her vines, her
 * daughters and their mold, the thorns and the fairy rings, the roots she drinks through, the plague on somebody's head
 * and the spring that heals it. The rain has a class of its own, {@link GladeRain}. The models are made by
 * {@code resourcepack/legendy_glade.py}.
 */
final class MatronProps extends LooseProps {
    static final int SAFE = 0x58ff7a, PLAIN = 0xffffff, WATER = 0x9fe4ff;
    /** The colour of her spores, and of the plague they turn into. */
    static final int SPORES = 0xff9db4, PLAGUE = 0xc4ff5a;

    private static final int GOLD = RigBoss.OPEN, RED = 0xff3b30;

    /** The models that change their look with her, and those that do not. */
    private static final List<String>
            HERS = List.of("vine", "fist", "daughter", "knot", "thorn", "puff", "bud", "ring"),
            OTHERS = List.of("egg", "cracks", "shell", "cap", "rain");

    private final MatronFight fight;
    private final Carpet carpet;
    private final GladeRain rain;
    /** Whether the second phase shows on everything here. */
    private boolean furious;

    MatronProps(Location middle, MatronFight fight) {
        super(middle, fight);
        this.fight = fight;
        furious = fight.awakened();
        carpet = new Carpet(this.middle, fight.mold);
        rain = new GladeRain(this, fight);
    }

    /** All models of the glade, for the check of the resource pack. */
    static List<String> models() {
        return Stream.concat(
                        HERS.stream().flatMap(name -> Stream.of("glade_" + name, "glade_fury_" + name)),
                        OTHERS.stream().map(name -> "glade_" + name))
                .map(name -> "legendy/" + name)
                .toList();
    }

    private String look(String name) {
        return (furious ? "glade_fury_" : "glade_") + name;
    }

    int spores() {
        return furious ? PLAGUE : SPORES;
    }

    private static Vector3f spot(double x, double y, double z) {
        return new Vector3f((float) x, (float) y, (float) z);
    }

    // ---------------------------------------------------------------- every tick

    @Override
    void follow() {
        flies();
        rain.step();
        if (fight.now() % 3 == 0) carpet.step(clock);
        molders();
        tendrils.forEach(Tendril::glows);
        for (Daughter daughter : fight.daughters) if (daughter.whole()) kid(daughter);
        kids.values().removeIf(Kid::step);
        rings();
        for (Root root : fight.roots) conduits.computeIfAbsent(root, Conduit::new);
        conduits.values().removeIf(Conduit::step);
        for (Fall fall : fight.falls) balls.computeIfAbsent(fall, Ball::new);
        balls.values().removeIf(Ball::step);
        plague();
    }

    /** Spores rise from the mold now and then. */
    private void molders() {
        for (int i = 0; i < 12; i++) {
            int block = (int) (Mold.SIDE * Mold.SIDE * Math.random());
            if (fight.mold.covers(block))
                world.spawnParticle(Particle.CRIMSON_SPORE, at(Mold.x(block), .3, Mold.z(block)), 1, .4, .2, .4, 0);
        }
    }

    // ---------------------------------------------------------------- spores in the air

    /** A few grains of dust. */
    void dusts(double x, double y, double z, int count, double wide) {
        world.spawnParticle(
                Particle.DUST,
                at(x, y, z),
                count,
                wide,
                wide * .6,
                wide,
                0,
                new Particle.DustOptions(Color.fromRGB(spores()), 1.4f));
    }

    void cloud(double x, double y, double z, double wide, int stays) {
        puff(at(x, y, z), "grzyby_chmurka", spores(), wide, wide * .72, 4, stays, false);
    }

    /** They fly in all directions. */
    void scatters(double x, double y, double z, double wide) {
        puff(at(x, y, z), "grzyby_rozprysk", spores(), wide, wide, 4, 11, false);
    }

    /** A picture that hangs in the air and looks at everybody. */
    ItemDisplay floats(String shape, int color, Location spot) {
        ItemDisplay display = glow(spot, shape, color);
        display.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
        return display;
    }

    /** One that stays upright and only turns to whoever looks. */
    ItemDisplay stands(ItemStack picture, Location spot) {
        return world.spawn(spot, ItemDisplay.class, e -> {
            e.setPersistent(false);
            e.setItemStack(picture);
            e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            e.setBillboard(Display.Billboard.VERTICAL);
            e.setBrightness(new Display.Brightness(15, 15));
        });
    }

    /** A cone of light that stands on the floor. */
    ItemDisplay sunbeam(double x, double z, double wide, double high, int color) {
        ItemDisplay beam = stands(WeaponItems.shape("swiatlo_snop", color), at(x, 0, z));
        beam.setTransformation(sized(wide, high, 1, 0));
        return beam;
    }

    /** It gets smaller where it is until nothing is left. */
    void vanishes(ItemDisplay display, int ticks) {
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

    /** Whether somebody of the party is so near. */
    private boolean near(double x, double z, double far) {
        return fight.party.stream().anyMatch(prey -> Math.hypot(prey.x() - x, prey.z() - z) < far);
    }

    // ---------------------------------------------------------------- the egg

    private static final float EGG = 3.2f;

    private ItemDisplay egg, cracks;

    /** She sleeps, and wakes up: the egg trembles more and more, until light comes out of its cracks. */
    void sleeps(int t) {
        if (egg == null) egg = model("glade_egg", lies(0, 0));
        if (t == CRACKS) {
            cracks = model("glade_cracks", lies(0, 0));
            cracks.setGlowing(true);
            cracks.setGlowColorOverride(Color.fromRGB(SPORES));
        }
        if (t % 2 != 0) return;
        double hard = t < CRACKS ? (t % 16 < 6 ? .035 : 0) : .05 + .004 * (t - CRACKS);
        Transformation how = lies(hard * Math.sin(t * 1.7), hard * Math.cos(t * 2.3));
        glide(egg, how, 2);
        if (cracks != null) glide(cracks, how, 2);
    }

    /** How the egg lies there, leaned over its foot. */
    private static Transformation lies(double ahead, double aside) {
        Quaternionf leans = new Quaternionf().rotateX((float) ahead).rotateZ((float) aside);
        return held(leans.transform(spot(0, EGG, 0)), leans, EGG);
    }

    /** It bursts, and pieces of it lie all over the glade. */
    void hatches() {
        if (egg != null) egg.remove();
        if (cracks != null) cracks.remove();
        egg = cracks = null;
        for (int i = 0; i < 14; i++) {
            double angle = (i + Math.random()) * Math.PI / 7, far = 5 + 4.5 * Math.random();
            double x = far * Math.sin(angle), z = far * Math.cos(angle);
            new Flight(
                            "glade_shell",
                            (float) (1.2 + .7 * Math.random()),
                            spot(1.8 * Math.sin(angle), 1.5 + 4 * Math.random(), 1.8 * Math.cos(angle)),
                            spot(x, .45, z),
                            14 + (int) (8 * Math.random()),
                            2.4 + 2 * Math.random())
                    .turned(facing(angle).rotateX(-1.4f), .5)
                    .stays(50 + (int) (40 * Math.random()))
                    .flies();
        }
        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4;
            cloud(3.6 * Math.sin(angle), 1.4 + (i % 2) * 2.4, 3.6 * Math.cos(angle), 4.4, 16 + i % 3);
        }
        scatters(0, 4.5, 0, 13);
    }

    // ---------------------------------------------------------------- her vines

    private final List<Tendril> tendrils = new ArrayList<>();

    /** One of her vines as it is seen: link by link, with the fist at its end. */
    private final class Tendril {
        /** Ticks a fist flashes when it is hit. */
        private static final int FLASH = 5;

        private static final float FIST = 2.8f;

        private final Vine vine;
        private final List<ItemDisplay> links = new ArrayList<>();
        private final ItemDisplay fist;
        private int flash, outline;
        private boolean stuck;

        Tendril(Vine vine, double size) {
            this.vine = vine;
            for (int i = 0; i < Vine.LINKS; i++) links.add(model(look("vine"), link(i, size)));
            fist = model(look("fist"), fist(size));
        }

        private Transformation link(int i, double size) {
            float wide = (float) Math.max(.01, vine.wide(i) * size);
            return held(
                    vine.at[i],
                    new Quaternionf(vine.turn[i]).rotateZ(1.9f * i),
                    new Vector3f(wide, wide, Math.max(.01f, 1.04f * vine.length[i])));
        }

        private Transformation fist(double size) {
            return held(vine.fist, vine.fistTurn, (float) Math.max(.01, FIST * vine.grown * size));
        }

        void holds(double size, int blend) {
            for (int i = 0; i < links.size(); i++) glide(links.get(i), link(i, size), blend);
            glide(fist, fist(size), blend);
        }

        void glows() {
            flash = Math.max(0, flash - 1);
            int color = flash > 0 ? 0xff3030 : stuck ? GOLD : 0;
            if (outline == color) return;
            outline = color;
            GladeRain.outline(fist, color);
        }

        void rages() {
            links.forEach(link -> link.setItemStack(item(look("vine"))));
            fist.setItemStack(item(look("fist")));
        }

        void remove() {
            links.forEach(ItemDisplay::remove);
            fist.remove();
        }
    }

    /** From now on her vines are seen. */
    void grows(List<Vine> vines, double size) {
        for (Vine vine : vines) tendrils.add(new Tendril(vine, size));
    }

    /** Draws them where she has them now. */
    void holds(double size, int blend) {
        for (Tendril tendril : tendrils) tendril.holds(size, blend);
    }

    private Tendril tendril(int side) {
        return tendrils.stream()
                .filter(tendril -> tendril.vine.side == side)
                .findFirst()
                .orElseThrow();
    }

    /** A fist that is stuck in the ground shines like everything that lies open. */
    void sticks(int side, boolean stuck) {
        tendril(side).stuck = stuck;
    }

    void bruises(int side) {
        tendril(side).flash = Tendril.FLASH;
    }

    /** The plague is in bloom: everything of hers changes its look. */
    void rages() {
        furious = true;
        tendrils.forEach(Tendril::rages);
    }

    // ---------------------------------------------------------------- what comes out of the ground

    /** Something as heavy as her fist comes down. */
    void thump(double x, double z, double size, int stays) {
        splash("shock", x, z, size * 1.7, 5, 11, spores());
        splash("tytan_rysy", x, z, size, 2, stays, PLAIN);
        rubble(x, .3, z, Material.MOSS_BLOCK, (int) (10 * size), size * .2);
        rubble(x, .3, z, Material.ROOTED_DIRT, (int) (8 * size), size * .2);
        for (int i = 0; i < 5; i++) {
            double angle = i * 2 * Math.PI / 5 + Math.random();
            cloud(x + size * .46 * Math.sin(angle), .7, z + size * .46 * Math.cos(angle), size * .42, 13 + i % 3);
        }
    }

    /** Dust all along a vine that has come down. */
    void slaps(double wayX, double wayZ, double reach) {
        for (double along = 4.4; along < reach - 2; along += 2.6) {
            cloud(along * wayX, .5, along * wayZ, 2.2, 10);
            rubble(along * wayX, .2, along * wayZ, Material.MOSS_BLOCK, 14, .6);
        }
    }

    /** Thorns as tall as a man burst out of a ring round her, stay for a moment and go down again. */
    void stabs(double from, double to, int many) {
        for (int i = 0; i < many; i++) {
            double angle = (i + .3 * some(1)) * 2 * Math.PI / many;
            double far = (from + to) / 2 + some(.22 * (to - from)),
                    x = far * Math.sin(angle),
                    z = far * Math.cos(angle);
            if (GLADE.edge(x, z) > -.8 || stands(x, z)) continue;
            float size = (float) (1.35 + .35 * Math.random()), yaw = (float) (angle + some(.5));
            ItemDisplay thorn = model(look("thorn"), thorn(x, -3.6, z, yaw, size));
            later(() -> glide(thorn, thorn(x, size, z, yaw, size), 3));
            sinking.put(thorn, clock + 16 + (int) (5 * Math.random()));
            rubble(x, .3, z, Material.MOSS_BLOCK, 22, .5);
            rubble(x, .3, z, Material.ROOTED_DIRT, 16, .5);
            if (i % 2 == 0) cloud(x, .6, z, 2.2, 12);
        }
    }

    private static Transformation thorn(double x, double y, double z, float yaw, float size) {
        return held(spot(x, y, z), facing(yaw), size);
    }

    /** Whether one of the tall toadstools stands here. */
    private boolean stands(double x, double z) {
        for (Parasol parasol : fight.parasols) if (Math.hypot(parasol.x - x, parasol.z - z) < 1.7) return true;
        return false;
    }

    /** What goes down into the ground again, and when. */
    private final Map<ItemDisplay, Integer> sinking = new IdentityHashMap<>();

    /** Lets it go down into the ground. */
    private void sinks(ItemDisplay display, double deep, int ticks) {
        Transformation was = display.getTransformation();
        glide(
                display,
                new Transformation(
                        was.getTranslation().sub(0, (float) deep, 0),
                        was.getLeftRotation(),
                        was.getScale(),
                        was.getRightRotation()),
                ticks);
        leaving.put(display, clock + ticks);
    }

    // ---------------------------------------------------------------- the fairy ring

    private static final float WREATH = 3.2f;

    private ItemDisplay wreath;
    /** The signs of the only safe place in it. */
    private final List<ItemDisplay> refuge = new ArrayList<>();

    private void rings() {
        sinking.entrySet().removeIf(entry -> {
            if (clock < entry.getValue()) return false;
            sinks(entry.getKey(), 4, 7);
            return true;
        });
        int left = fight.impact() - fight.at();
        boolean dances = fight.act() == Act.FAIRY && left > (fight.awakened() ? -TURNS : 0);
        if (!dances) {
            if (wreath != null) fades();
            return;
        }
        double x = fight.circleX, z = fight.circleZ;
        if (wreath == null) {
            wreath = model(look("ring"), wreath(x, z, .06));
            ItemDisplay grows = wreath;
            later(() -> glide(grows, wreath(x, z, 1), 15));
        } else if (left < 12 && fight.now() % 3 == 0)
            glide(wreath, wreath(x, z, 1 + .16 * Math.sin(fight.now() * 1.1)), 3);
        if (left > 0) dusts(x + some(CIRCLE), .4, z + some(CIRCLE), 2, .3);
        if (left != 0) return;
        // Now it has let go of all it had, and it is the one place where nothing more will burst.
        double wide = 2 * CIRCLE;
        refuge.add(paint("ring", SAFE, x, .13, z, sized(wide, 1, wide, 0)));
        refuge.add(paint("shock", SAFE, x, .11, z, sized(wide * .96, 1, wide * .96, 0)));
        refuge.add(sunbeam(x, z, wide * .8, 7, SAFE));
        world.playSound(at(x, 1, z), Sound.BLOCK_BEACON_ACTIVATE, 2, 1.6f);
    }

    private static Transformation wreath(double x, double z, double risen) {
        // Its foot stays on the floor.
        return held(
                spot(x, WREATH * .5 * risen, z),
                facing(0),
                new Vector3f(WREATH, (float) (WREATH * Math.max(.02, risen)), WREATH));
    }

    private void fades() {
        refuge.forEach(ItemDisplay::remove);
        refuge.clear();
        shrinks(wreath);
        wreath = null;
    }

    /** It bursts, within or all around it. */
    void bursts(double x, double z, boolean around) {
        int many = around ? 13 : 6;
        double far = around ? 7.4 : 2.3;
        for (int i = 0; i < many; i++) {
            double angle = (i + .5 * Math.random()) * 2 * Math.PI / many;
            double px = x + far * Math.sin(angle), pz = z + far * Math.cos(angle);
            if (GLADE.edge(px, pz) > 0) continue;
            scatters(px, 1.5, pz, around ? 5.2 : 4);
            if (i % 2 == 0) cloud(px, 1, pz, 3.4, 13);
        }
        if (!around) puff(at(x, 0, z), "grzyby_wybuch", PLAIN, 6.4, 6.4, 4, 14, true);
        splash("shock", x, z, around ? 24 : 2.3 * CIRCLE, 5, 12, spores());
    }

    // ---------------------------------------------------------------- her breath

    /** The air of the glade runs to her mouth. */
    void inhales(Vector3f mouth, double way) {
        for (int i = 0; i < 5; i++) {
            double along = 4 + 15 * Math.random(), aside = some(MatronFight.wide(along));
            double x = along * Math.sin(way) + aside * Math.cos(way), z = along * Math.cos(way) - aside * Math.sin(way);
            if (GLADE.edge(x, z) > 0) continue;
            streams(at(x, .3 + 2.4 * Math.random(), z), mouth, spores(), 8 + (int) (.5 * along));
        }
    }

    /** A grain that flies from one place to another. */
    private void streams(Location from, Vector3f to, int color, int ticks) {
        world.spawnParticle(
                Particle.TRAIL,
                from,
                1,
                .15,
                .15,
                .15,
                0,
                new Particle.Trail(at(to.x, to.y, to.z), Color.fromRGB(color), ticks));
    }

    /** What she has breathed in comes out again: the clouds of it that are so far from her now. */
    void exhales(double way, double along) {
        double half = MatronFight.wide(along) - .5;
        int many = 1 + (int) Math.round(half / 1.15);
        for (int i = 0; i < many; i++) {
            double aside = many == 1 ? 0 : half * (2.0 * i / (many - 1) - 1);
            double x = along * Math.sin(way) + aside * Math.cos(way), z = along * Math.cos(way) - aside * Math.sin(way);
            if (GLADE.edge(x, z) > .5) continue;
            dusts(x, 1, z, 5, .7);
            // Nobody has to look at the inside of a cloud.
            if (near(x, z, 1.8)) continue;
            cloud(
                    x,
                    1.3 + .5 * Math.random(),
                    z,
                    2.9 + .06 * along + .6 * Math.random(),
                    13 + (int) (4 * Math.random()));
        }
    }

    // ---------------------------------------------------------------- her daughters

    private final Map<Daughter, Kid> kids = new IdentityHashMap<>();

    Kid kid(Daughter daughter) {
        return kids.computeIfAbsent(daughter, Kid::new);
    }

    /** One of her daughters as she is seen; where the model is, others can look for her. */
    final class Kid {
        /** How large she is while she hops, and once she has dug herself in; how high she sits on the cap. */
        private static final double SMALL = 1.5, LARGE = 1.95, RIM = 6.4;

        /** Ticks a hop takes, how high it goes, and ticks in which she digs herself in. */
        private static final int HOP = 9, DIGS = 10;

        private static final double LEAPS = .8;
        private static final int EVERY = 2, FLASH = 5;

        final Daughter daughter;
        final ItemDisplay body;
        private double yaw;
        private int flash, outline;
        private boolean down;

        Kid(Daughter daughter) {
            this.daughter = daughter;
            yaw = Math.atan2(daughter.fromX, daughter.fromZ);
            body = prop(look("daughter"), x(), high(), z(), (float) yaw, .3f);
            body.setTeleportDuration(EVERY);
        }

        /** How much of her leap from the cap is behind her. */
        private double leapt() {
            return Math.clamp((fight.now() - daughter.born) / (double) JUMPS, 0, 1);
        }

        private double out() {
            // She lets go of the rim, a little nearer to the middle than where she lands.
            return .8 + .2 * leapt();
        }

        double x() {
            return leapt() < 1 ? daughter.fromX * out() : daughter.x(fight.now());
        }

        double z() {
            return leapt() < 1 ? daughter.fromZ * out() : daughter.z(fight.now());
        }

        /** How high over the floor she is. */
        double high() {
            double k = leapt();
            if (k < 1) return RIM * (1 - k * k) + 4 * 1.4 * k * (1 - k);
            if (fight.now() >= daughter.digs) return 0;
            double hop = Math.floorMod(fight.now() - daughter.lands, HOP) / (double) HOP;
            return 4 * LEAPS * hop * (1 - hop);
        }

        /** Whether nothing more is to be seen of her. */
        boolean step() {
            if (!daughter.whole()) {
                falls();
                return true;
            }
            int now = fight.now(), dug = now - daughter.digs;
            if (now == daughter.lands || now > daughter.lands && dug < 0 && (now - daughter.lands) % HOP == 0) hops();
            if (dug >= 0 && !down) digs();
            flash = Math.max(0, flash - 1);
            int color = flash > 0 ? 0xff3030 : now >= daughter.lands ? GOLD : 0;
            if (color != outline) {
                outline = color;
                GladeRain.outline(body, color);
            }
            if (clock % EVERY == 0) moves(dug);
            return false;
        }

        private void moves(int dug) {
            Prey prey = fight.prey();
            double to = dug < 0 && leapt() == 1
                    ? Math.atan2(daughter.x - daughter.fromX, daughter.z - daughter.fromZ)
                    : dug < 0 ? yaw : Math.atan2(prey.x() - daughter.x, prey.z() - daughter.z);
            yaw += .3 * Math.IEEEremainder(to - yaw, 2 * Math.PI);
            double high = high(), size, tall;
            if (dug < 0) {
                size = Math.min(SMALL, .3 + (fight.now() - daughter.born) * .15);
                // She stretches as she leaps and is flat for a moment when she lands.
                double hop = high / LEAPS;
                tall = leapt() < 1 ? 1.12 : .84 + .34 * Math.min(1, hop * 1.6);
            } else {
                double grown = Math.clamp(dug / (double) DIGS, 0, 1);
                size = SMALL + (LARGE - SMALL) * grown + .05 * Math.sin(clock * .23 + daughter.x);
                tall = 1 + .05 * Math.sin(clock * .23 + daughter.z) - .3 * Math.sin(Math.PI * grown);
                high = -.25 * grown;
                // She rocks from side to side and hums.
                yaw += .02 * Math.sin(clock * .15 + daughter.x);
            }
            Location there = at(x(), 0, z());
            if (body.getLocation().distanceSquared(there) > 1e-4) body.teleport(there);
            shape(
                    body,
                    0,
                    (float) (high + size * tall),
                    0,
                    (float) yaw,
                    (float) (size * (2 - tall)),
                    (float) (size * tall),
                    (float) (size * (2 - tall)),
                    EVERY);
        }

        private void hops() {
            world.playSound(at(x(), 0, z()), Sound.ENTITY_SLIME_JUMP_SMALL, 1, (float) (.8 + .3 * Math.random()));
            rubble(x(), .1, z(), Material.MOSS_BLOCK, 6, .3);
        }

        private void digs() {
            down = true;
            rubble(daughter.x, .2, daughter.z, Material.ROOTED_DIRT, 30, .6);
            splash("grzyby_plama", daughter.x, daughter.z, 4.4, 8, 30, PLAIN);
            world.playSound(at(daughter.x, 0, daughter.z), Sound.ENTITY_SNIFFER_DIGGING, 1.4f, 1.3f);
            world.playSound(at(daughter.x, 0, daughter.z), Sound.BLOCK_FUNGUS_PLACE, 2, .6f);
        }

        void bruised() {
            flash = FLASH;
            dusts(x(), 1.2, z(), 8, .5);
            world.playSound(at(x(), 1, z()), Sound.BLOCK_FUNGUS_HIT, 1.6f, .8f);
            world.playSound(at(x(), 1, z()), Sound.ENTITY_SLIME_HURT_SMALL, 1, 1.2f);
        }

        /** She is broken, or she dries up with all the others. */
        private void falls() {
            double x = x(), z = z(), high = high();
            GladeRain.outline(body, 0);
            if (daughter.health > 0) {
                shrinks(body);
                dusts(x, high + 1, z, 10, .6);
                world.playSound(at(x, 0, z), Sound.BLOCK_NETHER_SPROUTS_BREAK, 1.6f, .5f);
                return;
            }
            body.remove();
            scatters(x, high + 1.2, z, 4.6);
            cloud(x, high + .8, z, 3.2, 14);
            rubble(x, high + 1, z, Material.NETHER_WART_BLOCK, 40, .6);
            rubble(x, high + 1, z, Material.MUSHROOM_STEM, 20, .5);
            world.playSound(at(x, 1, z), Sound.ENTITY_SLIME_DEATH_SMALL, 2, .8f);
            world.playSound(at(x, 1, z), Sound.BLOCK_FUNGUS_BREAK, 3, .6f);
            world.playSound(at(x, 1, z), Sound.ENTITY_PUFFER_FISH_DEATH, 1.6f, .9f);
        }
    }

    // ---------------------------------------------------------------- the roots that feed her

    private final Map<Root, Conduit> conduits = new IdentityHashMap<>();

    /** How one of them is seen, or null as long as it is not. */
    Conduit conduit(Root root) {
        return conduits.get(root);
    }

    /** One of the roots she drinks through as it is seen, with the knot that can be cut. */
    final class Conduit {
        private static final int LINKS = 9;
        /** Where it comes out of her stalk and where it dips into the spring, and how thick it is at both ends. */
        private static final double FROM = 2.4, TO = 14.9, THICK = 1.9, THIN = 1.15;

        /** Ticks in which it comes out of the ground, link after link, and for how long one sees it grow again. */
        private static final int RISES = 7, HEALS = 60;

        private static final float KNOT = 2.1f;
        private static final int EVERY = 3, FLASH = 5;

        final Root root;
        final ItemDisplay knot;
        private final List<ItemDisplay> links = new ArrayList<>();
        private final ItemDisplay sign;
        private final double way;
        private final int born = clock;
        private int flash, outline;
        private boolean whole = true;

        Conduit(Root root) {
            this.root = root;
            way = Math.atan2(root.x, root.z);
            for (int i = 0; i < LINKS; i++) links.add(model(look("vine"), link(i, .02, -.8)));
            knot = prop(look("knot"), root.x, -2, root.z, (float) way, KNOT);
            sign = paint("ring", GOLD, root.x, .13, root.z, sized(3.8, 1, 3.8, 0));
            rubble(root.x, .3, root.z, Material.ROOTED_DIRT, 50, .8);
            world.playSound(at(root.x, 0, root.z), Sound.ENTITY_CREAKING_SPAWN, 2, .7f);
        }

        private Vector3f along(double far) {
            double aside = GladeLair.winds(far);
            return spot(far * Math.sin(way) + aside * Math.cos(way), .28, far * Math.cos(way) - aside * Math.sin(way));
        }

        private Transformation link(int i, double grown, double high) {
            double step = (TO - FROM) / LINKS;
            Vector3f from = along(FROM + i * step),
                    to = along(FROM + (i + 1) * step),
                    goes = new Vector3f(to).sub(from);
            float wide = (float) (grown * DuelMotion.mix(THICK, THIN, i / (LINKS - 1.0)));
            Quaternionf turn = new Quaternionf().rotationTo(new Vector3f(0, 0, 1), new Vector3f(goes).normalize());
            return held(
                    from.lerp(to, .5f).add(0, (float) high, 0), turn.rotateZ(1.9f * i), new Vector3f(wide, wide, (float)
                            (goes.length() * 1.06 * Math.min(1, .3 + grown))));
        }

        /** Whether this link is beyond the knot, seen from her. */
        private boolean beyond(int i) {
            return FROM + (i + .5) * (TO - FROM) / LINKS > MatronFight.KNOTS;
        }

        void bruised() {
            flash = FLASH;
            rubble(root.x, 1, root.z, Material.MANGROVE_ROOTS, 14, .5);
            dusts(root.x, 1.4, root.z, 6, .5);
            world.playSound(at(root.x, 1, root.z), Sound.BLOCK_CREAKING_HEART_HIT, 2, .8f);
            world.playSound(at(root.x, 1, root.z), Sound.BLOCK_MANGROVE_ROOTS_HIT, 2, .6f);
        }

        boolean step() {
            if (!fight.roots.contains(root)) {
                links.forEach(link -> sinks(link, 1.6, 12));
                sinks(knot, 3, 12);
                sign.remove();
                return true;
            }
            if (whole != root.whole()) {
                whole = root.whole();
                if (whole) world.playSound(at(root.x, 1, root.z), Sound.ENTITY_CREAKING_ACTIVATE, 2, .7f);
                else bursts();
            }
            flash = Math.max(0, flash - 1);
            int color = flash > 0 ? 0xff3030 : whole ? GOLD : 0;
            if (color != outline) {
                outline = color;
                GladeRain.outline(knot, color);
            }
            if (clock % EVERY == 0) pulses();
            return false;
        }

        /** Whatever she drinks runs through it to her; what is cut off lies there dry until it grows again. */
        private void pulses() {
            double heals = whole ? 1 : Math.clamp((fight.now() - root.cut - REGROWS + HEALS) / (double) HEALS, 0, 1);
            for (int i = 0; i < LINKS; i++) {
                double risen = Math.clamp((clock - born - 1.6 * i) / RISES, 0, 1), thick = risen;
                if (beyond(i)) thick *= whole ? 1 : .34 + .66 * Math.clamp(heals * 5 - (LINKS - 1 - i), 0, 1);
                if (whole) thick *= 1 + .3 * Math.max(0, Math.sin(clock * .34 + i * 1.1));
                glide(links.get(i), link(i, Math.max(.02, thick), -.8 * (1 - risen)), EVERY);
            }
            double beats = 1 + .07 * Math.sin(clock * .34 + 5), up = Math.clamp((clock - born) / 8.0, 0, 1);
            float size = (float) (KNOT * (whole ? beats : Math.max(.02, .8 * heals * heals)));
            move(knot, 0, (float) (-2 * (1 - up)), 0, (float) way, size, EVERY);
            sign.setViewRange(whole ? 1 : 0);
        }

        /** Somebody has cut it. */
        private void bursts() {
            scatters(root.x, 1.4, root.z, 6);
            cloud(root.x, 1, root.z, 4, 16);
            puff(at(root.x, 0, root.z), "woda_plusk", PLAIN, 5, 4, 4, 13, true);
            splash("shock", root.x, root.z, 7, 5, 12, GOLD);
            rubble(root.x, 1, root.z, Material.MANGROVE_ROOTS, 60, .9);
            world.spawnParticle(Particle.FLASH, at(root.x, 1.4, root.z), 1, 0, 0, 0, 0, Color.fromRGB(GOLD));
            world.playSound(at(root.x, 1, root.z), Sound.BLOCK_CREAKING_HEART_BREAK, 4, .7f);
            world.playSound(at(root.x, 1, root.z), Sound.ENTITY_CREAKING_DEATH, 3, .7f);
            world.playSound(at(root.x, 1, root.z), Sound.ENTITY_PLAYER_SPLASH_HIGH_SPEED, 2, .8f);
        }

        void remove() {
            links.forEach(ItemDisplay::remove);
            knot.remove();
            sign.remove();
        }
    }

    // ---------------------------------------------------------------- puffballs

    private final Map<Fall, Ball> balls = new IdentityHashMap<>();

    /** A puffball that swells where somebody stands, and bursts. */
    private final class Ball {
        private static final double SIZE = 1.9;

        private final Fall fall;
        private final ItemDisplay body;
        private final DangerMarks.Circle circle;
        private final int born = clock;

        Ball(Fall fall) {
            this.fall = fall;
            body = prop(look("puff"), fall.x(), -.2, fall.z(), (float) some(3), .25f);
            circle = new DangerMarks.Circle(at(fall.x(), 0, fall.z()), fall.radius(), clock);
            world.playSound(at(fall.x(), 0, fall.z()), Sound.ENTITY_PUFFER_FISH_BLOW_UP, 1.4f, .8f);
        }

        boolean step() {
            int left = fall.hit() - fight.now(), all = Math.max(1, left + clock - born);
            double full = (clock - born) / (double) all;
            if (!fight.falls.contains(fall)) {
                remove();
                scatters(fall.x(), 1.2, fall.z(), 2.4 * fall.radius());
                cloud(fall.x(), .8, fall.z(), 2.6, 12);
                splash("shock", fall.x(), fall.z(), 2.3 * fall.radius(), 4, 10, spores());
                world.playSound(at(fall.x(), 0, fall.z()), Sound.ENTITY_PUFFER_FISH_BLOW_OUT, 2, .6f);
                world.playSound(at(fall.x(), 0, fall.z()), Sound.ENTITY_GENERIC_EXPLODE, .6f, 1.5f);
                return true;
            }
            if ((clock - born) % 5 == 0) circle.grow((float) Math.min(1, full + 5.0 / all), 5);
            if ((clock - born) % 3 != 1) return false;
            // It trembles before it bursts.
            double size = SIZE * (.25 + .75 * Math.sqrt(full)), shakes = full > .6 ? .07 * Math.sin(clock * 2.6) : 0;
            shape(
                    body,
                    0,
                    (float) (size * (1 + shakes) - .2),
                    0,
                    (float) fall.x(),
                    (float) (size * (1 - shakes)),
                    (float) (size * (1 + shakes)),
                    (float) (size * (1 - shakes)),
                    3);
            return false;
        }

        void remove() {
            body.remove();
            circle.remove();
        }
    }

    // ---------------------------------------------------------------- the plague

    /** How high over somebody's feet the bud on their head begins, and how large it is at first and before it bursts. */
    private static final double HEAD = 2.3, BUD = .9, RIPE = 2;

    private ItemDisplay bud;
    /** What moves along with whoever is ill, and what shows them the spring. */
    private final List<ItemDisplay> moves = new ArrayList<>(), leads = new ArrayList<>();
    /** The tick in which whoever carries it now fell ill, or -1. */
    private int infected = -1;

    private void plague() {
        boolean ill = fight.ill >= 0;
        if (infected >= 0 && (!ill || infected != fight.infected)) heals();
        if (!ill) return;
        Prey prey = fight.party.get(fight.ill);
        Spring spring = fight.gush;
        if (infected < 0) {
            infected = fight.infected;
            infects(prey, spring);
        }
        int now = fight.now(), left = fight.ripe - now;
        double ripe = (now - infected) / (double) Math.max(1, fight.ripe - infected);
        if (clock % 2 == 0) {
            Location here = at(prey.x(), prey.y(), prey.z());
            bud.teleport(here);
            // Faster and faster, like a heart.
            double beats = Math.max(0, Math.sin(now * (.35 + .5 * ripe))),
                    size = BUD + (RIPE - BUD) * ripe + .16 * beats;
            shape(bud, 0, (float) (HEAD + size), 0, now * .05f, (float) size, (float) size, (float) size, 2);
            for (ItemDisplay sign : moves) sign.teleport(at(prey.x(), .14, prey.z()));
        }
        int beat = left < 30 ? 6 : left < 70 ? 12 : 20;
        if (now % beat == 0) {
            GladeRain.outline(bud, PLAGUE);
            Sound tick = left < 30 ? Sound.ENTITY_CREEPER_HURT : Sound.BLOCK_CREAKING_HEART_IDLE;
            world.playSound(at(prey.x(), prey.y() + 2, prey.z()), tick, 1.4f, (float) (.8 + .8 * ripe));
        } else if (now % beat == beat / 2) GladeRain.outline(bud, RED);
        dusts(prey.x(), prey.y() + 2.4, prey.z(), 1, .5);
        // Drops of water fly ahead of them.
        double far = Math.max(.1, spring.far(prey.x(), prey.z())), go = Math.min(far, 7) / far;
        if (now % 3 == 0)
            streams(
                    at(prey.x(), 1.1, prey.z()),
                    spot(prey.x() + go * (spring.x() - prey.x()), 1, prey.z() + go * (spring.z() - prey.z())),
                    WATER,
                    14);
        world.spawnParticle(Particle.SPLASH, at(spring.x(), 1, spring.z()), 8, .6, .4, .6, .1);
        if (now % 10 == 0)
            world.playSound(at(spring.x(), 1, spring.z()), Sound.BLOCK_BUBBLE_COLUMN_UPWARDS_AMBIENT, 4, .9f);
    }

    private void infects(Prey prey, Spring spring) {
        bud = prop(look("bud"), prey.x(), HEAD, prey.z(), 0, .2f);
        bud.setTeleportDuration(2);
        moves.add(paint("shock", PLAGUE, prey.x(), .14, prey.z(), sized(2.6, 1, 2.6, 0)));
        // Whoever fights beside them has to keep away.
        if (fight.party.size() > 1)
            moves.add(paint("ring", RED, prey.x(), .14, prey.z(), sized(2 * INFECTS, 1, 2 * INFECTS, 0)));
        moves.forEach(sign -> sign.setTeleportDuration(2));
        double wide = 2 * BASIN + 1;
        leads.add(paint("ring", SAFE, spring.x(), .16, spring.z(), sized(wide, 1, wide, 0)));
        leads.add(paint("shock", SAFE, spring.x(), .15, spring.z(), sized(wide * .96, 1, wide * .96, 0)));
        ItemDisplay water = stands(WeaponItems.shape("woda_slup", PLAIN), at(spring.x(), 0, spring.z()));
        water.setTransformation(sized(2.4, .4, 1, 0));
        later(() -> glide(water, sized(2.8, 7.5, 1, 0), 8));
        leads.add(water);
        ItemDisplay light = stands(WeaponItems.shape("swiatlo_slup", SAFE), at(spring.x(), 0, spring.z()));
        light.setTransformation(sized(1.6, 26, 1, 0));
        leads.add(light);
        puff(at(spring.x(), 0, spring.z()), "woda_plusk", PLAIN, 6, 4.5, 4, 14, true);
        world.playSound(at(spring.x(), 1, spring.z()), Sound.ENTITY_PLAYER_SPLASH_HIGH_SPEED, 4, .7f);
        world.playSound(at(spring.x(), 1, spring.z()), Sound.BLOCK_BEACON_ACTIVATE, 4, 1.6f);
    }

    /** The bud is gone, one way or the other. */
    private void heals() {
        infected = -1;
        if (bud != null) bud.remove();
        bud = null;
        moves.forEach(ItemDisplay::remove);
        moves.clear();
        for (ItemDisplay sign : leads) vanishes(sign, 8);
        leads.clear();
    }

    /** She has spat it at somebody. */
    void spits(Vector3f mouth, Prey prey) {
        for (int i = 0; i < 14; i++)
            streams(at(mouth.x, mouth.y, mouth.z), spot(prey.x(), prey.y() + 2, prey.z()), PLAGUE, 5 + i % 5);
        scatters(mouth.x, mouth.y, mouth.z, 3.6);
    }

    /** It has burst on somebody's head. */
    void ripens(double x, double z) {
        for (int i = 0; i < 6; i++) {
            double angle = i * Math.PI / 3;
            cloud(x + 2.9 * Math.sin(angle), 1.2, z + 2.9 * Math.cos(angle), 3, 15);
        }
        scatters(x, 3.4, z, 9);
        splash("shock", x, z, 2.4 * INFECTS, 5, 13, PLAGUE);
        world.spawnParticle(Particle.FLASH, at(x, 2.6, z), 1, 0, 0, 0, 0, Color.fromRGB(PLAGUE));
    }

    /** The water has washed it off. */
    void washes(double x, double z) {
        puff(at(x, 0, z), "woda_plusk", PLAIN, 6, 4.5, 4, 15, true);
        splash("woda_krag", x, z, 8, 6, 14, PLAIN);
        world.spawnParticle(Particle.SPLASH, at(x, 1.4, z), 90, 1, .8, 1, .2);
    }

    // ---------------------------------------------------------------- her end

    /** What goes on once she is beaten. */
    void mourns(int dead) {
        flies();
        rain.ends();
        // Her spores have done nobody any good, but flowers like them.
        int since = dead - MatronMotion.SHRINKS;
        if (since >= 0 && since <= 54) carpet.blooms(.42 * since);
        if (since == 6) splash("knieja_wiosna", 0, 0, 11, 20, 90, PLAIN);
        if (since >= 0 && since < 44 && since % 4 == 0)
            for (int i = 0; i < 3; i++) {
                double angle = 2 * Math.PI * Math.random(), far = .42 * since + some(1), x = far * Math.sin(angle);
                double z = far * Math.cos(angle);
                if (GLADE.edge(x, z) < -1)
                    puff(at(x, 0, z), i == 0 ? "knieja_kwiaty" : "stw_kwiaty", PLAIN, 1.3, 1.5, 7, 70, true);
            }
        if (dead == MatronMotion.VANISHES) {
            // All that is left of her.
            ItemDisplay last = prop("glade_daughter", 0, 0, 0, 0, .1f);
            later(() -> move(last, 0, 0, 0, 0, 1.5f, 4));
            left.add(last);
        }
        if (!left.isEmpty() && dead == MatronMotion.VANISHES + 6) move(left.getFirst(), 0, 0, 0, 0, 1.15f, 5);
        if (!left.isEmpty() && dead > MatronMotion.VANISHES + 12 && dead % 6 == 0) {
            double beat = dead % 12 == 0 ? 1.08 : .94;
            shape(
                    left.getFirst(),
                    0,
                    (float) (1.15 * beat),
                    0,
                    (float) (.35 * Math.sin(dead * .2)),
                    (float) (1.15 * (2 - beat)),
                    (float) (1.15 * beat),
                    (float) (1.15 * (2 - beat)),
                    6);
        }
    }

    /** The little toadstool that stands where she stood. */
    private final List<ItemDisplay> left = new ArrayList<>();

    /** Whether she has been beaten here: then two of the caps would hide the ways out. */
    private boolean beaten;

    void beaten() {
        beaten = true;
    }

    @Override
    void clear() {
        super.clear();
        if (egg != null) egg.remove();
        if (cracks != null) cracks.remove();
        egg = cracks = null;
        if (wreath != null) fades();
        kids.values().forEach(kid -> vanishes(kid.body, 10));
        kids.clear();
        conduits.values().forEach(Conduit::remove);
        conduits.clear();
        balls.values().forEach(Ball::remove);
        balls.clear();
        if (infected >= 0) heals();
        rain.clear();
    }

    @Override
    void leave() {
        super.leave();
        tendrils.forEach(Tendril::remove);
        tendrils.clear();
        sinking.keySet().forEach(ItemDisplay::remove);
        left.forEach(ItemDisplay::remove);
        left.clear();
        carpet.clear();
        rain.leaves(beaten);
    }
}
