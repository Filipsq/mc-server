package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Lair.RUINS;
import static pl.mchosting.server.legendy.NoxFight.CAMPFIRE;
import static pl.mchosting.server.legendy.NoxFight.COLUMN;
import static pl.mchosting.server.legendy.NoxFight.CUT;
import static pl.mchosting.server.legendy.NoxFight.CUTS;
import static pl.mchosting.server.legendy.NoxFight.DROP;
import static pl.mchosting.server.legendy.NoxFight.FALLS;
import static pl.mchosting.server.legendy.NoxFight.GUARDS;
import static pl.mchosting.server.legendy.NoxFight.HALO;
import static pl.mchosting.server.legendy.NoxFight.LIGHT;
import static pl.mchosting.server.legendy.NoxFight.LIGHTS;
import static pl.mchosting.server.legendy.NoxFight.LOWERS;
import static pl.mchosting.server.legendy.NoxFight.SHARDS;
import static pl.mchosting.server.legendy.NoxFight.SQUARE;
import static pl.mchosting.server.legendy.NoxFight.TAKES;
import static pl.mchosting.server.legendy.NoxFight.TIPS;
import static pl.mchosting.server.legendy.NoxFight.WAXES;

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
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.DuelFight.Prey;
import pl.mchosting.server.legendy.NoxFight.Act;
import pl.mchosting.server.legendy.NoxFight.Board;
import pl.mchosting.server.legendy.NoxFight.Column;
import pl.mchosting.server.legendy.NoxFight.Cut;
import pl.mchosting.server.legendy.NoxFight.Hearth;
import pl.mchosting.server.legendy.NoxFight.Knife;
import pl.mchosting.server.legendy.NoxFight.Lane;
import pl.mchosting.server.legendy.NoxFight.Sickle;
import pl.mchosting.server.legendy.NoxFight.Star;

/**
 * Everything in the ruins where Nox waits that is not his own body: the shadows on the floor, his knives and sickles, the
 * star that is the only light in his darkness, the braziers and the pillars. What hangs in the sky is in {@link NoxSky},
 * and his other two faces are {@link NoxFaces}. The models are made by {@code resourcepack/legendy_eclipse.py}.
 */
final class NoxProps extends LooseProps {
    static final int SAFE = 0x58ff7a, PLAIN = 0xffffff;
    /** The colours of his magic and of the light of the star. */
    static final int VIOLET = 0xa45cff, WARM = 0xffdf9a;

    private static final int DARK = 0x2a1f45;
    private static final List<String> THINGS =
            List.of("shade", "wanderer", "lids", "iris", "knife", "sickle", "pillar", "pillar_hot", "drum", "eyes");

    private final NoxFight fight;
    final NoxSky sky;
    final NoxFaces faces;

    NoxProps(Location middle, NoxFight fight) {
        super(middle, fight);
        this.fight = fight;
        sky = new NoxSky(this, fight);
        faces = new NoxFaces(this, fight);
    }

    /** All models of the ruins, for the check of the resource pack. */
    static List<String> models() {
        return Stream.concat(THINGS.stream(), NoxFaces.MODELS.stream())
                .map(name -> "legendy/eclipse_" + name)
                .toList();
    }

    static Vector3f spot(double x, double y, double z) {
        return new Vector3f((float) x, (float) y, (float) z);
    }

    static double soft(double k) {
        k = Math.clamp(k, 0, 1);
        return k * k * (3 - 2 * k);
    }

    // ---------------------------------------------------------------- every tick

    @Override
    void follow() {
        flies();
        slides();
        knives();
        sickles();
        strokes();
        if (clock >= shuts && !windows.isEmpty()) vanish(windows, 3);
        lodestar();
        braziers();
        columns();
        sky.follow();
    }

    // ---------------------------------------------------------------- how things are put here

    /** A picture that hangs somewhere, held any way. */
    ItemDisplay hung(String shape, Transformation how) {
        ItemDisplay picture = paint(shape, PLAIN, 0, 0, 0, how);
        picture.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
        return picture;
    }

    ItemDisplay ray(int color, Transformation how) {
        return paint("kres_promien", color, 0, 0, 0, how);
    }

    /** A ray that is there for a moment only. */
    void flares(Transformation how, int stays) {
        ItemDisplay ray = ray(VIOLET, how);
        later(() -> vanishes(ray, stays));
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

    /** A star that hangs in the air and always looks at everybody. */
    private ItemDisplay star(double x, double y, double z, double size) {
        ItemDisplay star = glow(at(x, y, z), "gwiazda_duza", PLAIN);
        star.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
        star.setTransformation(sized(size, size, 1, 0));
        star.setTeleportDuration(2);
        return star;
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

    /** All of them get smaller until nothing is left. */
    private void vanish(List<ItemDisplay> displays, int ticks) {
        displays.forEach(display -> vanishes(display, ticks));
        displays.clear();
    }

    /** Grains of light that fly from one place to another. */
    void streams(Vector3f from, Vector3f to, int color, int count, double wide, int ticks) {
        world.spawnParticle(
                Particle.TRAIL,
                at(from.x, from.y, from.z),
                count,
                wide,
                wide,
                wide,
                0,
                new Particle.Trail(at(to.x, to.y, to.z), Color.fromRGB(color), ticks));
    }

    /** The smoke he is made of. */
    void smokes(double x, double y, double z, int count, double wide) {
        world.spawnParticle(Particle.SQUID_INK, at(x, y, z), count, wide, wide * .5, wide, .02);
        world.spawnParticle(Particle.REVERSE_PORTAL, at(x, y, z), count, wide, wide * .7, wide, .03);
    }

    /** The night gathers in one place or bursts from it: smoke, and tongues of shadow all around. */
    void bursts(double x, double z, double wide) {
        puff(at(x, wide * .3, z), "cien_dym", PLAIN, wide, wide * .8, 4, 13, false);
        splash("cien_krag", x, z, wide * 1.3, 5, 13, PLAIN);
        for (int i = 0; i < 5; i++) {
            double way = i * 2 * Math.PI / 5 + .4, far = wide * .34;
            puff(
                    at(x + far * Math.sin(way), 0, z + far * Math.cos(way)),
                    "cien_zaslona",
                    PLAIN,
                    wide * .5,
                    wide * .55,
                    4,
                    12,
                    true);
        }
        smokes(x, 1, z, (int) (4 * wide), wide * .25);
    }

    // ---------------------------------------------------------------- shadows on the floor

    private ItemDisplay pool;
    private double poolX, poolZ, poolWide;

    /** The shadow he stands in, comes out of and goes away in; it is {@code wide} blocks across, or gone. */
    void pool(double x, double z, double wide) {
        if (wide <= 0) {
            // It closes where it is, wherever he may be by now.
            x = poolX;
            z = poolZ;
        } else if (Math.hypot(x - poolX, z - poolZ) > 4) {
            // He has not gone there on the floor: this one closes, and another one opens.
            if (pool != null) vanishes(pool, 6);
            pool = null;
            poolWide = 0;
        }
        poolX = x;
        poolZ = z;
        poolWide += Math.clamp(wide - poolWide, -.55, .55);
        if (poolWide < .1) {
            if (pool != null) pool.remove();
            pool = null;
            return;
        }
        Transformation how = sized(poolWide, 1, poolWide, 0);
        how.getTranslation().set((float) x, .06f, (float) z);
        if (pool == null) pool = paint("cien_kaluza", PLAIN, 0, 0, 0, how);
        else glide(pool, how, 2);
    }

    /** A shadow as flat as they are, its head the way of {@code way}. */
    private static Transformation cast(double x, double z, double way, double wide, double tall) {
        return held(spot(x, .08, z), facing(way + Math.PI), spot(wide, 1, tall));
    }

    private ItemDisplay shade;
    private double shadeX, shadeZ, shadeWay;

    /** His shadow, or that of one of his faces, slides behind somebody. */
    private void slides() {
        boolean on = fight.stalker() >= 0 && fight.at() >= fight.slides();
        if (!on) {
            if (shade != null) vanishes(shade, 4);
            shade = null;
            return;
        }
        double x = fight.shadeX, z = fight.shadeZ, dx = x - shadeX, dz = z - shadeZ;
        if (shade != null && Math.hypot(dx, dz) > .04) shadeWay = Math.atan2(dx, dz);
        else if (shade == null) shadeWay = fight.faces;
        shadeX = x;
        shadeZ = z;
        Transformation how = cast(x, z, shadeWay, 2.8, 3.1);
        if (shade == null) shade = model("eclipse_shade", how);
        else glide(shade, how, 2);
        if (clock % 2 == 0) world.spawnParticle(Particle.REVERSE_PORTAL, at(x, .2, z), 3, .5, .1, .5, .01);
    }

    /** A cut from behind: two crescents of shadow, and the floor cracks before them. */
    void cuts(Cut cut) {
        double sin = Math.sin(cut.way()), cos = Math.cos(cut.way()), x = cut.x(), z = cut.z();
        slash(at(x + 1.6 * sin, 1, z + 1.6 * cos), "cien_ciecie", 1.7 * CUT, cut.way(), 9, PLAIN);
        slash(at(x + 1.2 * sin, 2.3, z + 1.2 * cos), "cien_ciecie", 1.4 * CUT, cut.way() + .6, 9, PLAIN);
        double far = CUT * .62;
        splash("cracks", x + far * sin, z + far * cos, CUT * .8, 2, 46, DARK);
        puff(at(x + far * sin, 1.2, z + far * cos), "cien_blysk", PLAIN, 3.6, 3.6, 2, 8, false);
        rubble(x + far * sin, .3, z + far * cos, Material.PURPUR_BLOCK, 26, 1.2);
    }

    // ---------------------------------------------------------------- the knives

    private final List<Blade> blades = new ArrayList<>();

    /** One of his knives as it is seen: before him, on its way, or stuck in the floor. */
    private final class Blade {
        private static final float SIZE = 1.6f;
        /** How high and how far before him it hangs until it is let go, and how it points down there. */
        private static final double HANGS = 3.2, BEFORE = 1.5, POINTS = .24;
        /** How high it sticks in the floor, and how steep. */
        private static final double STICKS = .8, STEEP = .72;
        /** Ticks before it flies back in which it gets loose from the floor and turns round. */
        private static final int LOOSE = 17;

        private final ItemDisplay body;
        private final double late = 9 * Math.random();
        private Knife knife;
        /** Whether it is on its way back to him, and the way it pointed when it stuck. */
        private boolean back;

        private double stuck;

        Blade(Knife knife) {
            this.knife = knife;
            body = model("eclipse_knife", where(fight.now()));
        }

        void takes(Knife next, boolean back) {
            stuck = knife.lane().way();
            knife = next;
            this.back = back;
        }

        private Transformation where(int now) {
            Lane lane = knife.lane();
            int left = knife.flies() - now;
            double k = knife.flown(now), along, high, pitch, way = lane.way(), size = SIZE, roll = 0;
            double trembles = .05 * Math.sin(now * 2.3 + late);
            if (back) {
                double loose = soft(1 - left / (double) LOOSE);
                along = k * (lane.reach() - .9);
                high = STICKS + (1.1 - STICKS) * loose + 1.9 * k;
                pitch = STEEP * (1 - loose);
                // It turns on the spot, the short way round.
                way = stuck + FootFight.between(stuck, lane.way()) * loose + trembles * loose * (1 - k);
                roll = 3 * trembles * (left < LOOSE + 10 ? 1 : 0);
                if (k >= 1) size = .1;
            } else {
                int since = now - knife.flies() + NoxFight.AIMS - 3;
                double draws = soft(1 - left / 9.0) * (left > 0 ? 1 : 0);
                along = left > 0 ? BEFORE + .8 - .8 * draws : BEFORE + k * (lane.reach() - .4 - BEFORE);
                high = left > 0 ? HANGS + trembles : HANGS + (STICKS - HANGS) * k;
                pitch = left > 0 ? POINTS : POINTS + (STEEP - POINTS) * k * k;
                roll = k >= 1 ? 6 * trembles * Math.exp(left * .2) : 0;
                size = SIZE * Math.clamp((since + 1) / 7.0, .1, 1);
            }
            Quaternionf turn = new Quaternionf().rotationYXZ((float) way, (float) pitch, (float) roll);
            return held(spot(lane.x(along), high, lane.z(along)), turn, (float) size);
        }

        void step() {
            int now = fight.now(), into = now - knife.flies();
            boolean flies = into >= -1 && into <= NoxFight.FLIES;
            if (flies) glide(body, where(now + 1), 1);
            else if (clock % 2 == 0) glide(body, where(now + 2), 2);
            Lane lane = knife.lane();
            if (into == 1) {
                double mid = lane.reach() / 2;
                streak("gwiazda_linia", lane.x(mid), lane.z(mid), 1.1, lane.reach(), lane.way(), 2, 9, VIOLET);
            }
            if (into != NoxFight.FLIES) return;
            if (back) {
                streams(spot(fight.x, 3, fight.z), spot(fight.x, 4, fight.z), VIOLET, 2, .5, 8);
                return;
            }
            double x = lane.x(lane.reach()), z = lane.z(lane.reach());
            puff(at(x, .5, z), "cien_lsnienie", PLAIN, 1.8, 1.8, 2, 8, false);
            rubble(x, .1, z, Material.PURPUR_BLOCK, 6, .2);
        }
    }

    private void knives() {
        List<Knife> now = fight.knives;
        if (now.isEmpty()) {
            for (Blade blade : blades) vanishes(blade.body, 5);
            blades.clear();
            return;
        }
        if (blades.isEmpty()) for (Knife knife : now) blades.add(new Blade(knife));
        for (int i = 0; i < blades.size(); i++) {
            Blade blade = blades.get(i);
            if (blade.knife != now.get(i)) blade.takes(now.get(i), fight.flight == 1);
            blade.step();
        }
    }

    // ---------------------------------------------------------------- the sickles

    /** How large a sickle is, and how high over the floor. */
    private static final double WAXED = 3.5, GLIDES = .42;

    private final Map<Sickle, ItemDisplay> sickles = new IdentityHashMap<>();

    private void sickles() {
        int now = fight.now();
        for (Sickle sickle : fight.sickles)
            sickles.computeIfAbsent(sickle, s -> model("eclipse_sickle", crescent(s, now)));
        sickles.entrySet().removeIf(entry -> {
            Sickle sickle = entry.getKey();
            if (!fight.sickles.contains(sickle)) {
                vanishes(entry.getValue(), 5);
                return true;
            }
            if (clock % 2 == 0) glide(entry.getValue(), crescent(sickle, now + 2), 2);
            double along = sickle.along(now), sin = Math.sin(sickle.way), cos = Math.cos(sickle.way);
            double x = sickle.x + along * sin, z = sickle.z + along * cos;
            if (now == sickle.born) splash("kres_ton", x, z, 6, 5, 13, PLAIN);
            if (now < sickle.born && now % 3 == 0) {
                double way = 2 * Math.PI * Math.random();
                streams(spot(x + 4 * Math.sin(way), 1.6, z + 4 * Math.cos(way)), spot(x, .5, z), 0xbff4ff, 2, .2, 8);
            }
            if (now > sickle.born && now % 2 == 0 && RUINS.inside(x, z)) {
                double aside = some(NoxFight.HORNS), back = NoxFight.BENDS * Math.pow(aside / NoxFight.HORNS, 2);
                world.spawnParticle(
                        Particle.END_ROD,
                        at(x - back * sin + aside * cos, .5, z - back * cos - aside * sin),
                        1,
                        .1,
                        .1,
                        .1,
                        .01);
            }
            return false;
        });
    }

    private static Transformation crescent(Sickle sickle, int now) {
        double along = sickle.along(now);
        double x = sickle.x + along * Math.sin(sickle.way), z = sickle.z + along * Math.cos(sickle.way);
        double size = WAXED * Math.max(.05, soft(1 - (sickle.born - now) / (double) WAXES));
        // Over the edge of the world there is nothing left for it to cut.
        if (RUINS.edge(x, z) > .6) size = .05;
        return held(spot(x, GLIDES, z), facing(sickle.way), (float) size);
    }

    // ---------------------------------------------------------------- the star of cuts

    /** How large the picture of a star is, seen from how far its points are from its middle. */
    private static final double PENTAGRAM = 1 / .4625;

    private Star drawn;
    private int cut;

    /** Every cut leaves light behind until the star is whole. */
    private void strokes() {
        Star star = fight.star;
        if (star != drawn) {
            drawn = star;
            cut = 0;
        }
        if (star == null || cut == CUTS || fight.now() < star.hits(cut)) return;
        Lane lane = star.lane(cut++);
        double mid = lane.reach() / 2;
        int stays = star.every() * (CUTS - cut) + 15;
        streak("gwiazda_linia", lane.x(mid), lane.z(mid), 2.6, lane.reach(), lane.way(), 2, stays, PLAIN);
        slash(at(lane.x(mid), 1.4, lane.z(mid)), "cien_ciecie", 6, lane.way(), 8, PLAIN);
        if (cut < CUTS) return;
        double wide = TIPS * PENTAGRAM;
        streak("gwiazda_slad", star.x(), star.z(), wide, wide, star.turn(), 4, 26, PLAIN);
        splash("kres_ton", star.x(), star.z(), 5, 4, 14, PLAIN);
    }

    /** He comes down in the middle of it. */
    void drops(double x, double z) {
        splash("cracks", x, z, 1.7 * DROP, 2, 70, DARK);
        splash("shock", x, z, 2.3 * DROP, 5, 10, VIOLET);
        puff(at(x, 1.4, z), "gwiazda_wybuch", PLAIN, 6, 6, 3, 10, false);
        for (int i = 0; i < 7; i++) {
            double way = i * 2 * Math.PI / 7, far = .8 * DROP;
            puff(at(x + far * Math.sin(way), 0, z + far * Math.cos(way)), "cien_zaslona", PLAIN, 2.6, 3.2, 3, 12, true);
        }
        rubble(x, .4, z, Material.PURPUR_BLOCK, 60, 1.7);
    }

    // ---------------------------------------------------------------- the chessboard

    /** The windows that stand open, and when they fall shut: soon, for the next squares are shown by then. */
    private final List<ItemDisplay> windows = new ArrayList<>();

    private int shuts;

    /** The black squares fall open for a moment, and the night looks out of them. */
    void closes(Board board) {
        vanish(windows, 2);
        shuts = clock + 6;
        double sin = Math.sin(board.turn()), cos = Math.cos(board.turn());
        for (int i = -7; i <= 7; i++)
            for (int j = -7; j <= 7; j++) {
                // The middles of the squares around the middle of the arena, however the board lies.
                double u = SQUARE * (Math.floor(board.x() / SQUARE) + i + .5) - board.x();
                double v = SQUARE * (Math.floor(board.z() / SQUARE) + j + .5) - board.z();
                double x = u * cos + v * sin, z = v * cos - u * sin;
                if (!board.black(x, z) || RUINS.edge(x, z) > -1) continue;
                Transformation small = window(x, z, board.turn(), .3);
                ItemDisplay window = hung("kres_pustka", small);
                later(() -> glide(window, window(x, z, board.turn(), SQUARE * .96), 2));
                windows.add(window);
                puff(at(x, 0, z), "cien_zaslona", PLAIN, SQUARE * .8, 2.8, 2, 7, true);
            }
    }

    /** A picture that lies on the floor. */
    private static Transformation window(double x, double z, double turn, double size) {
        return new Transformation(
                spot(x, .16, z),
                new Quaternionf().rotationYXZ((float) turn, (float) -Math.PI / 2, 0),
                spot(size, size, 1),
                new Quaternionf());
    }

    // ---------------------------------------------------------------- the only light

    /** How high over the floor the star hangs that keeps the darkness away. */
    private static final double HANGS = 3.7;

    private ItemDisplay star;
    private final List<ItemDisplay> light = new ArrayList<>(), eyes = new ArrayList<>();
    private List<Lane> watched = List.of();

    private void lodestar() {
        int t = fight.at();
        boolean on = fight.act() == Act.DARKNESS && t >= FALLS - 8 && t <= fight.ends();
        if (!on) {
            if (star != null) star.remove();
            star = null;
            vanish(light, 5);
            eyes();
            return;
        }
        double[] at = fight.shine(2);
        double high =
                HANGS + 27 * (1 - soft((t - FALLS + 8) / (double) (LOWERS - FALLS + 8))) + .16 * Math.sin(clock * .09);
        if (star == null) star = star(at[0], high, at[1], 3.4);
        else if (clock % 2 == 0) star.teleport(at(at[0], high, at[1]));
        // The same signs as wherever else it is safe: whoever stands in them is not hurt by the night.
        if (t >= FALLS)
            shaft(at[0], at[1], 2 * LIGHT * soft((t - FALLS) / 12.0) + .02 * Math.sin(clock * .3), HANGS + .5, true);
        if (t > LOWERS && clock % 3 == 0)
            world.spawnParticle(Particle.END_ROD, at(at[0], HANGS, at[1]), 1, .5, .5, .5, .01);
        eyes();
    }

    /** The shaft of light stands on this round of the floor now; where it is safe, a green ring is around it. */
    private void shaft(double x, double z, double wide, double high, boolean safe) {
        if (light.isEmpty()) {
            light.add(paint("shock", WARM, 0, 0, 0, sized(.1, 1, .1, 0)));
            if (safe) light.add(paint("ring", SAFE, 0, 0, 0, sized(.1, 1, .1, 0)));
            ItemDisplay beam = stands("swiatlo_snop", WARM, x, z, .1, .1);
            beam.setTeleportDuration(2);
            light.add(beam);
        }
        if (clock % 2 != 0) return;
        for (int i = 0; i < light.size() - 1; i++) {
            Transformation flat = sized(wide, 1, wide, 0);
            flat.getTranslation().set((float) x, .11f + .02f * i, (float) z);
            glide(light.get(i), flat, 2);
        }
        light.getLast().teleport(at(x, 0, z));
        glide(light.getLast(), sized(.8 * wide, high, 1, 0), 2);
    }

    /** Two eyes in the dark tell from where he will come. */
    private void eyes() {
        List<Lane> now = fight.act() == Act.DARKNESS && fight.at() < fight.impact() - 3 ? fight.dashes : List.of();
        if (now.size() == watched.size() && watched.containsAll(now)) {
            // They blink now and then.
            if (!eyes.isEmpty() && clock % 19 < 2)
                for (int i = 0; i < eyes.size(); i++)
                    glide(eyes.get(i), look(watched.get(i), clock % 19 == 0 ? .1 : 1), 1);
            return;
        }
        vanish(eyes, 3);
        watched = List.copyOf(now);
        for (Lane lane : watched) {
            ItemDisplay pair = model("eclipse_eyes", look(lane, .1));
            later(() -> glide(pair, look(lane, 1), 4));
            // The darkness hides everything that is far, but no outline.
            pair.setGlowColorOverride(Color.fromRGB(0xc98bff));
            pair.setGlowing(true);
            eyes.add(pair);
            smokes(lane.x(), 2.4, lane.z(), 12, .8);
        }
    }

    private static Transformation look(Lane lane, double open) {
        return held(spot(lane.x(), 3, lane.z()), facing(lane.way()), spot(2.6, 2.6 * open, 2.6));
    }

    /** Something dashes through the light. */
    void streaks(Lane dash) {
        double mid = dash.reach() / 2;
        streak("gwiazda_linia", dash.x(mid), dash.z(mid), 2.4, dash.reach(), dash.way(), 5, 16, VIOLET);
        slash(at(dash.x(mid), 1.5, dash.z(mid)), "cien_ciecie", 6, dash.way(), 10, PLAIN);
        smokes(dash.x(), 1.5, dash.z(), 14, .7);
    }

    /** Something has come out of the dark and cut somebody from behind. */
    void bites(Prey prey) {
        puff(at(prey.x(), 1.1, prey.z()), "cien_rysa", PLAIN, 2.6, 2.6, 2, 9, false);
        smokes(prey.x(), 1, prey.z(), 5, .4);
    }

    /** The star has burned what is made of shadow, or it has gone out. */
    void flashes(double x, double z, boolean bright) {
        if (!bright) {
            puff(at(x, HANGS, z), "cien_dym", PLAIN, 4, 3.4, 5, 16, false);
            smokes(x, HANGS, z, 30, .6);
            return;
        }
        puff(at(x, HANGS, z), "gwiazda_wybuch", PLAIN, 11, 11, 4, 14, false);
        splash("swiatlo_halo", x, z, 13, 5, 15, PLAIN);
        world.spawnParticle(Particle.FLASH, at(x, HANGS, z), 1, 0, 0, 0, 0, Color.fromRGB(WARM));
        world.spawnParticle(Particle.END_ROD, at(x, HANGS, z), 60, .5, .5, .5, .25);
    }

    // ---------------------------------------------------------------- the braziers

    /** How high the bowl of a brazier is, and how high over somebody's feet the flame hangs that they carry. */
    static final double BOWL = 3, OVERHEAD = 2.75;
    /** How high the flame burns in the middle. */
    private static final double BURNS = 1.5;

    private ItemDisplay flame;
    private final List<ItemDisplay> camp = new ArrayList<>(), takes = new ArrayList<>(), leads = new ArrayList<>();
    private final Map<Hearth, Fire> fires = new IdentityHashMap<>();
    private final ItemDisplay[] carried = new ItemDisplay[8];
    private int leadsTo = -1;

    /** A brazier that burns: the flame, the star in it and the light around it. */
    private final class Fire {
        private final List<ItemDisplay> parts = new ArrayList<>();
        private final Hearth hearth;

        Fire(Hearth hearth) {
            this.hearth = hearth;
            ItemDisplay body = model("lair_flame", held(spot(hearth.x, BOWL, hearth.z), facing(0), .3f));
            later(() -> glide(body, held(spot(hearth.x, BOWL + 2.1, hearth.z), facing(0), 4.2f), 6));
            parts.add(body);
            parts.add(star(hearth.x, BOWL + 2.1, hearth.z, 3.4));
            // As far as that the shadow does not dare to come.
            ItemDisplay rim = paint("ring", RigBoss.OPEN, hearth.x, .12, hearth.z, sized(.2, 1, .2, 0));
            later(() -> glide(rim, sized(2 * HALO, 1, 2 * HALO, 0), 8));
            parts.add(rim);
            puff(at(hearth.x, BOWL + 1.4, hearth.z), "gwiazda_wybuch", PLAIN, 8, 8, 4, 14, false);
            splash("swiatlo_halo", hearth.x, hearth.z, 2 * HALO + 1, 7, 17, PLAIN);
            world.spawnParticle(Particle.FLAME, at(hearth.x, BOWL + .6, hearth.z), 50, .6, .4, .6, .06);
        }

        void step() {
            if (clock % 3 == 0)
                world.spawnParticle(Particle.FLAME, at(hearth.x, BOWL + .5, hearth.z), 2, .6, .2, .6, .02);
        }
    }

    private void braziers() {
        int t = fight.at();
        boolean on = fight.act() == Act.BRAZIERS && t >= GUARDS - 12;
        if (!on) {
            if (flame != null) flame.remove();
            flame = null;
            vanish(camp, 6);
            vanish(takes, 4);
            leads(-1);
            for (int i = 0; i < carried.length; i++) carries(i, false);
            // They burn on while he lies there, blinded by them.
            if (fight.act() == Act.STUN) fires.values().forEach(Fire::step);
            else puts();
            return;
        }
        if (flame == null) {
            flame = star(0, BURNS, 0, 2.6);
            camp.add(model("lair_flame", held(spot(0, 1.1, 0), facing(0), 2.2f)));
            camp.add(paint("ring", RigBoss.OPEN, 0, .12, 0, sized(2 * CAMPFIRE, 1, 2 * CAMPFIRE, 0)));
            puff(at(0, BURNS, 0), "gwiazda_wybuch", PLAIN, 6, 6, 4, 13, false);
        }
        if (clock % 3 == 0) world.spawnParticle(Particle.FLAME, at(0, .7, 0), 2, .4, .2, .4, .02);
        for (Hearth hearth : fight.hearths) if (hearth.burns()) fires.computeIfAbsent(hearth, Fire::new);
        fires.values().forEach(Fire::step);
        int bearers = 0;
        for (int i = 0; i < carried.length; i++) {
            carries(i, fight.bears[i]);
            if (fight.bears[i]) bearers++;
        }
        boolean asks = t >= GUARDS && t < NoxFight.TIME;
        // Whoever has no flame yet sees where there is one, and whoever has sees where it is wanted.
        boolean wants = asks && bearers == 0;
        if (wants && takes.isEmpty()) {
            takes.add(paint("ring", SAFE, 0, .15, 0, sized(2 * TAKES, 1, 2 * TAKES, 0)));
            takes.add(stands("swiatlo_slup", SAFE, 0, 0, 2.2, 13));
        }
        if (!wants) vanish(takes, 4);
        leads(asks && bearers > 0 ? fight.lit() : -1);
    }

    /** Green light on every brazier that is still dark; {@code lit} is how many burn, or -1 when nobody has a flame. */
    private void leads(int lit) {
        if (lit == leadsTo) return;
        leadsTo = lit;
        vanish(leads, 4);
        if (lit < 0) return;
        for (Hearth hearth : fight.hearths) {
            if (hearth.burns()) continue;
            leads.add(paint("ring", SAFE, hearth.x, .13, hearth.z, sized(2 * LIGHTS, 1, 2 * LIGHTS, 0)));
            leads.add(paint("shock", SAFE, hearth.x, .11, hearth.z, sized(1.96 * LIGHTS, 1, 1.96 * LIGHTS, 0)));
            leads.add(stands("swiatlo_slup", SAFE, hearth.x, hearth.z, 3, 16));
        }
    }

    /** The flame goes along over the head of whoever has it. */
    private void carries(int who, boolean on) {
        if (!on || who >= fight.party.size()) {
            if (carried[who] != null) carried[who].remove();
            carried[who] = null;
            return;
        }
        Prey prey = fight.party.get(who);
        double y = prey.y() + OVERHEAD + .08 * Math.sin(clock * .2);
        if (carried[who] == null) carried[who] = star(prey.x(), y, prey.z(), 1.5);
        else carried[who].teleport(at(prey.x(), y, prey.z()));
        if (clock % 2 == 0) world.spawnParticle(Particle.FLAME, at(prey.x(), y, prey.z()), 1, .12, .12, .12, .005);
    }

    /** All of them go out. */
    private void puts() {
        if (fires.isEmpty()) return;
        for (Fire fire : fires.values()) {
            puff(at(fire.hearth.x, BOWL + 1, fire.hearth.z), "cien_dym", PLAIN, 4, 3.4, 5, 14, false);
            fire.parts.forEach(ItemDisplay::remove);
        }
        fires.clear();
    }

    /** All three blaze: that is the end of his night. */
    void blazes() {
        for (Hearth hearth : fight.hearths) fires.computeIfAbsent(hearth, Fire::new);
    }

    /** Somebody's flame has been put out. */
    void snuffs(Prey prey) {
        puff(at(prey.x(), OVERHEAD, prey.z()), "cien_dym", PLAIN, 2.6, 2.2, 4, 13, false);
        smokes(prey.x(), 2.4, prey.z(), 10, .3);
    }

    // ---------------------------------------------------------------- the pillars

    private final Map<Column, Drum> columns = new IdentityHashMap<>();

    /** One of the pillars, from the sky until it bursts. */
    private final class Drum {
        /** Blocks it falls in a tick, and ticks before it lands in which it can be seen. */
        private static final double FAST = 2.1;

        private static final int SEEN = 17;
        /** How large it is: exactly as large as the blocks it is painted with. */
        private static final float SIZE = 4;
        /** How long the strip of shade behind it is, and how far behind it one stands well. */
        private static final double LONG = 5.6, BEHIND = COLUMN + 1.4;

        private final Column column;
        private ItemDisplay body;
        private boolean hot;
        private final List<ItemDisplay> shade = new ArrayList<>();
        private double from = 99;

        Drum(Column column) {
            this.column = column;
        }

        /** Returns whether nothing is left of it. */
        boolean step() {
            int now = fight.now(), left = column.lands - now;
            if (left > SEEN) return false;
            if (body == null) body = prop("eclipse_pillar", column.x, FAST * left, column.z, 0, SIZE);
            else if (left >= 0) move(body, 0, (float) (FAST * Math.max(0, left - 1)), 0, 0, SIZE, 1);
            if (left == 0) lands();
            boolean there = fight.columns.contains(column) && column.stands(now);
            shade(there && left < 0 && column.split < 0 && fight.since() >= 0);
            if (left >= 0) return false;
            if (!there) {
                bursts();
                return true;
            }
            if (column.split >= 0) trembles(now - column.split);
            return false;
        }

        private void lands() {
            within(body, 5, 8);
            splash("cracks", column.x, column.z, 6.4, 2, 60, DARK);
            splash("shock", column.x, column.z, 7.5, 6, 11, 0xd8cfe6);
            for (int i = 0; i < 5; i++) {
                double way = i * 2 * Math.PI / 5;
                puff(
                        at(column.x + 2.3 * Math.sin(way), .7, column.z + 2.3 * Math.cos(way)),
                        "bestia_kurz",
                        0xd8cfe6,
                        2.6,
                        1.9,
                        5,
                        13,
                        false);
            }
            rubble(column.x, .3, column.z, Material.PURPUR_BLOCK, 50, 1.6);
        }

        /** The ray has gone through it: it glows, and shakes more and more. */
        private void trembles(int since) {
            if (!hot) {
                hot = true;
                body.setItemStack(item("eclipse_pillar_hot"));
                body.setGlowColorOverride(Color.fromRGB(0xff7a3c));
                body.setGlowing(true);
            }
            float much = .02f + .005f * since;
            move(body, (float) some(much), 0, (float) some(much), (float) some(much * .3), SIZE, 1);
            if (since % 2 == 0)
                world.spawnParticle(Particle.LAVA, at(column.x, 1 + 5 * Math.random(), column.z), 1, 1.4, .3, 1.4);
        }

        /** Where the ray does not get: a green light on the floor, and one high enough to be seen from afar. */
        private void shade(boolean on) {
            double way = Math.atan2(column.x - fight.eyeX(), column.z - fight.eyeZ());
            if (!shade.isEmpty() && (!on || Math.abs(way - from) > .01)) vanish(shade, 4);
            if (!on) return;
            double sin = Math.sin(way), cos = Math.cos(way);
            double x = column.x + BEHIND * sin, z = column.z + BEHIND * cos;
            if (shade.isEmpty()) {
                from = way;
                Transformation strip =
                        sized(2 * COLUMN - .3, .01, Math.min(LONG, COLUMN + fight.room(x, z, sin, cos, 0)), way);
                strip.getTranslation().set((float) column.x, 0, (float) column.z);
                shade.add(paint("beam", SAFE, 0, .1, 0, strip));
                shade.add(paint("ring", SAFE, x, .13, z, sized(2.6, 1, 2.6, 0)));
                shade.add(paint("pillar", SAFE, x, .05, z, sized(.7, 6, .7, way + .4)));
            }
            // Whoever is there already knows, and a light in one's face only hides the eye.
            shade.getLast().setViewRange(near(x, z, 2.6) ? 0 : 1);
        }

        /** It flies apart. */
        private void bursts() {
            shade(false);
            body.remove();
            boolean split = column.bursts >= 0;
            for (int i = 0; i < (split ? 7 : 3); i++) {
                double way = i * 2.4 + Math.random(), far = 2 + 4.5 * Math.random();
                new Flight(
                                "eclipse_drum",
                                (float) (1.1 + Math.random()),
                                spot(column.x, .8 + i * .8, column.z),
                                spot(column.x + far * Math.sin(way), .5, column.z + far * Math.cos(way)),
                                9 + i,
                                1.6 + 2 * Math.random())
                        .turned(new Quaternionf().rotationXYZ((float) some(1), (float) way, (float) some(1)), .35)
                        .stays(24 + i * 4)
                        .flies();
            }
            rubble(column.x, 2.5, column.z, Material.QUARTZ_PILLAR, split ? 110 : 40, 1.2);
            if (!split) return;
            puff(at(column.x, 2.6, column.z), "kres_nowa_gwiazda", PLAIN, 9, 9, 3, 11, false);
            splash("shock", column.x, column.z, 2.2 * SHARDS, 5, 11, 0xffb070);
        }

        void remove() {
            shade.forEach(ItemDisplay::remove);
            shade.clear();
            if (body != null) body.remove();
        }
    }

    private void columns() {
        for (Column column : fight.columns)
            if (column.bursts < 0 || fight.now() < column.bursts) columns.computeIfAbsent(column, Drum::new);
        columns.values().removeIf(Drum::step);
    }

    private boolean near(double x, double z, double far) {
        return fight.party.stream().anyMatch(prey -> Math.hypot(prey.x() - x, prey.z() - z) < far);
    }

    // ---------------------------------------------------------------- how he comes and how he goes

    private final List<ItemDisplay> shadows = new ArrayList<>();
    private final List<double[]> feet = new ArrayList<>();

    /**
     * The shadows of everybody get up and leave: they run together in the middle, and he comes out of them.
     *
     * @param k how much of their way they have gone, 0 to 1
     * @param tall how long they are, 0 to 1
     */
    void gathers(double k, double tall) {
        if (k >= 1) {
            if (!shadows.isEmpty()) vanish(shadows, 5);
            return;
        }
        if (shadows.isEmpty())
            for (Prey prey : fight.party) {
                feet.add(new double[] {prey.x(), prey.z()});
                shadows.add(model("eclipse_shade", cast(prey.x(), prey.z(), 0, 1.2, .1)));
            }
        if (clock % 2 != 0) return;
        for (int i = 0; i < shadows.size(); i++) {
            Prey prey = fight.party.get(Math.min(i, fight.party.size() - 1));
            double[] from = feet.get(i);
            if (k <= 0) {
                // The sun is in the north, so it lies behind whoever looks at it.
                from[0] = prey.x();
                from[1] = prey.z() + 1.5 * tall + .2;
                glide(shadows.get(i), cast(from[0], from[1], 0, 1.5, 1.7 * tall + .1), 2);
                continue;
            }
            double off = RISES * (1 - k), way = Math.atan2(-from[0], off - from[1]);
            double x = from[0] * (1 - k), z = from[1] * (1 - k) + NoxFight.RISES_AT * k;
            glide(shadows.get(i), cast(x, z, way, 1.5 + 1.2 * k, 1.7 * tall + 1.2 * k), 2);
            world.spawnParticle(Particle.REVERSE_PORTAL, at(x, .2, z), 2, .4, .1, .4, .01);
        }
    }

    private static final double RISES = NoxFight.RISES_AT;

    /** Ticks: the little shadow gets up from the floor, bows, sets out, and is home. */
    static final int GETS_UP = 14, BOWS = 38, GOES = 62, HOME = 142;
    /** Half of how high it is, and ticks in which it turns round. */
    private static final double SMALL = 1.15, TURNS = 8;

    private ItemDisplay wanderer;

    /**
     * All that is left of him is a small shadow with a hat and a staff. The sun finds it, it gets up, bows and goes home to
     * the north.
     *
     * @param since ticks since it is alone
     * @return where it is
     */
    double[] leaves(int since, double fromX, double fromZ) {
        double way = Math.atan2(-fromX, -19 - fromZ), room = Math.min(14, Math.hypot(fromX, 19 + fromZ));
        double far = room * soft((since - GOES) / (double) (HOME - GOES));
        double x = fromX + far * Math.sin(way), z = fromZ + far * Math.cos(way);
        double left = 1 - soft((since - HOME + 14) / 14.0);
        if (since > HOME) {
            if (wanderer != null) wanderer.remove();
            vanish(light, 5);
            return new double[] {x, z};
        }
        shaft(x, z, 4.6 * soft((since - 4) / 16.0) * left + .1, 13, false);
        Transformation how = figure(x, z, way, since, SMALL * Math.max(.03, soft(since / 12.0) * left));
        if (wanderer == null) wanderer = model("eclipse_wanderer", how);
        else if (clock % 2 == 0) glide(wanderer, how, 2);
        if (since > GOES && since < HOME - 8 && since % 3 == 0)
            world.spawnParticle(Particle.END_ROD, at(x, .3, z), 1, .3, .1, .3, .01);
        return new double[] {x, z};
    }

    /** It lies flat on the floor and gets up; it turns round, bows, and sways when it walks. */
    private static Transformation figure(double x, double z, double way, int since, double size) {
        double up = Math.PI / 2 * soft((since - GETS_UP) / 12.0), round = soft((since - BOWS + TURNS) / TURNS);
        double bow = Math.sin(Math.PI * Math.clamp((since - BOWS - 2) / (GOES - BOWS - TURNS - 4), 0, 1));
        double turned = Math.PI * (round + soft((since - GOES + TURNS) / TURNS));
        boolean walks = since > GOES && since < HOME;
        double sways = walks ? .1 * Math.sin(since * .45) : 0, bobs = walks ? .1 * Math.abs(Math.cos(since * .45)) : 0;
        // Its feet stay where they are, whatever its head does.
        Quaternionf turn =
                facing(way + Math.PI + turned).rotateX((float) (up - .35 * bow)).rotateY((float) sways);
        Vector3f head = turn.transform(new Vector3f(0, 0, -1)).mul((float) size);
        return held(spot(x, .08 + bobs, z).add(head), turn, spot(size, size * Math.max(.02, up / Math.PI * 2), size));
    }

    /** What goes on once he is beaten. */
    void mourns() {
        flies();
        fires.values().forEach(Fire::step);
    }

    // ---------------------------------------------------------------- the end

    /** Everything he has thrown or called here is put away. */
    private void tidies() {
        blades.forEach(blade -> vanishes(blade.body, 5));
        blades.clear();
        sickles.values().forEach(sickle -> vanishes(sickle, 5));
        sickles.clear();
        columns.values().forEach(Drum::remove);
        columns.clear();
        for (int i = 0; i < carried.length; i++) carries(i, false);
        for (ItemDisplay one : new ItemDisplay[] {star, flame, shade}) if (one != null) one.remove();
        star = flame = shade = null;
        for (List<ItemDisplay> some : List.of(windows, light, eyes, camp, takes, leads, shadows)) {
            some.forEach(ItemDisplay::remove);
            some.clear();
        }
        watched = List.of();
        leadsTo = -1;
    }

    @Override
    void clear() {
        super.clear();
        tidies();
        sky.shut();
    }

    @Override
    void leave() {
        super.leave();
        fires.values().forEach(fire -> fire.parts.forEach(ItemDisplay::remove));
        fires.clear();
        if (pool != null) pool.remove();
        if (wanderer != null) wanderer.remove();
        light.forEach(ItemDisplay::remove);
        light.clear();
        faces.remove();
        sky.remove();
    }
}
