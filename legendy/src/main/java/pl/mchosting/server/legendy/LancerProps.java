package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Lair.COURT;

import java.util.ArrayList;
import java.util.IdentityHashMap;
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
import pl.mchosting.server.legendy.LancerFight.Act;
import pl.mchosting.server.legendy.LancerFight.Lane;
import pl.mchosting.server.legendy.LancerFight.Mirror;
import pl.mchosting.server.legendy.LancerFight.Obelisk;
import pl.mchosting.server.legendy.LancerFight.Wall;

/**
 * What there is in the court of the sun besides Avar himself: the obelisks and the shadows behind them, his rays and the
 * great one that goes round, the walls of sand, the mirrors, the hoops of light that ward him and the feathers that fall
 * out of his wings. The models are made by {@code resourcepack/legendy_court.py}.
 */
final class LancerProps extends LooseProps {
    /** What the models are called after {@code court_}. */
    static final List<String> MODELS =
            List.of("foot", "mirror", "mirror_lit", "hoop", "feather", "sand", "ray", "obelisk", "drum");

    /** The sand of the court and the light of its sun. */
    static final int DUST = 0xe6cd96, LIGHT = 0xffd24a;

    private static final int PLAIN = 0xffffff, GOLD = RigBoss.OPEN, SAFE = 0x58ff7a, RED = 0xff3b30;
    /** Blocks to a side of a model that is one block large. */
    private static final float GLASS = 2.4f, HOOP = 3.1f, QUILL = 1.6f, DRUM = 1.6f;

    private final LancerFight fight;
    /** The point of his lance, the middle of him, and the spot over his head round which stars go when he is dazed. */
    Vector3f tip = new Vector3f(), heart = new Vector3f(), brow = new Vector3f();

    private final List<Needle> needles = new ArrayList<>();
    private final Map<Lane, Ray> rays = new IdentityHashMap<>();
    private final Map<Wall, Dune> dunes = new IdentityHashMap<>();
    private final Map<Mirror, Glass> mirrors = new IdentityHashMap<>();
    private final Map<Fall, Quill> quills = new IdentityHashMap<>();
    private final List<Hoop> hoops = new ArrayList<>();
    /** The great ray, what it does to the floor, and what says where it goes next. */
    private final List<ItemDisplay> great = new ArrayList<>();
    /** The floor that burns round him, or the sand on which he stands. */
    private final List<ItemDisplay> under = new ArrayList<>();
    /** The light of the sun on his statue, and that in which he comes down. */
    private ItemDisplay shaft;

    /** @param middle the middle of the arena, on the floor */
    LancerProps(Location middle, LancerFight fight) {
        super(middle, fight);
        this.fight = fight;
        for (Obelisk obelisk : fight.obelisks) needles.add(new Needle(obelisk));
    }

    @Override
    void follow() {
        needles.forEach(Needle::step);
        rays();
        great();
        blazes();
        dunes();
        devil();
        mirrors();
        hoops();
        quills();
        stars(fight.act() == Act.STUN && fight.at() > 14 && fight.at() < fight.length() - 14 || fight.sticks(), brow);
        flies();
    }

    // ---------------------------------------------------------------- light between two spots

    private static Vector3f spot(double x, double y, double z) {
        return new Vector3f((float) x, (float) y, (float) z);
    }

    private static Quaternionf towards(Vector3f from, Vector3f to) {
        return new Quaternionf()
                .rotationTo(new Vector3f(0, 0, 1), new Vector3f(to).sub(from).normalize());
    }

    /** A ray between two spots: its model is three blocks long. */
    private static Transformation ray(Vector3f from, Vector3f to, double wide) {
        return held(new Vector3f(from).lerp(to, .5f), towards(from, to), spot(wide, wide, from.distance(to) / 3));
    }

    /** A thread of light between two spots: the picture begins at the first one and is a block long. */
    private static Transformation thread(Vector3f from, Vector3f to, double wide, double high) {
        return new Transformation(
                new Vector3f(from), towards(from, to), spot(wide, high, from.distance(to)), new Quaternionf());
    }

    /** Light that lies so high over the floor. */
    private ItemDisplay lays(int color, double high, Transformation how) {
        return paint("beam", color, 0, high, 0, how);
    }

    /** A strip of light on the floor that begins at a spot. */
    private static Transformation strip(double fromX, double fromZ, double yaw, double wide, double deep) {
        Transformation how = sized(wide, .01, Math.max(.01, deep), yaw);
        how.getTranslation().set((float) fromX, 0, (float) fromZ);
        return how;
    }

    // ---------------------------------------------------------------- dust and stone

    /** A cloud of sand that rises from the floor. */
    void dust(double x, double z, double size) {
        puff(at(x, size * .28, z), "bestia_kurz", DUST, size, size * .8, 4, 13, false);
        rubble(x, .3, z, Material.SAND, (int) (8 * size), size * .24);
    }

    /** Pieces of an obelisk or of a statue fly about. */
    private void pieces(Vector3f from, int count, double size, double wide) {
        for (int i = 0; i < count; i++) {
            double angle = 2 * Math.PI * (i + Math.random()) / count, far = wide * (.4 + .6 * Math.random());
            Vector3f to = spot(from.x + far * Math.sin(angle), .3 * size, from.z + far * Math.cos(angle));
            new Flight(
                            "court_drum",
                            (float) (size * (.7 + .5 * Math.random())),
                            new Vector3f(from),
                            to,
                            10 + i % 5,
                            1.8)
                    .turned(facing(some(3)).rotateX((float) some(.5)), some(.45))
                    .stays(26)
                    .flies();
        }
    }

    /** The stone of his statue bursts off him. */
    void sheds(Vector3f from) {
        pieces(from, 9, 1, 5);
        puff(at(from.x, from.y, from.z + 1), "tytan_pyl", PLAIN, 8, 8, 3, 13, false);
        rubble(from.x, from.y, from.z, Material.SMOOTH_SANDSTONE, 160, 1.4);
    }

    // ---------------------------------------------------------------- the obelisks

    /** How an obelisk falls, and how long it is without its stump. */
    private static final FallingColumn.Way FALLS =
            new FallingColumn.Way(16 / 3f, 2.1, 8, CourtLair.STUMP, LancerFight.TOPPLES);

    private static final double SHAFT = CourtLair.TALL - CourtLair.STUMP;

    /** One of the obelisks, and the shadow behind it. */
    private final class Needle {
        /** Where the shadow begins and ends, from the middle of the court, and how wide the strip is that shows it. */
        private static final double NEAR = 13.8, FAR = 21.8, WIDE = 4.8;

        private final Obelisk obelisk;
        private final FallingColumn column;
        private final List<ItemDisplay> shade = new ArrayList<>();
        private boolean felled;
        private int struck = -1;

        Needle(Obelisk obelisk) {
            this.obelisk = obelisk;
            column = new FallingColumn(
                    LancerProps.this,
                    FALLS,
                    "court_obelisk",
                    (dx, h, dz, stands) -> CourtLair.round(dx, dz) ? CourtLair.column(dx, h, dz, stands) : null,
                    CourtLair.TALL,
                    obelisk.x,
                    obelisk.z,
                    obelisk.wayX,
                    obelisk.wayZ);
        }

        void step() {
            int t = fight.at();
            shade(obelisk.stands() && fight.act() == Act.BEAM && t > LancerFight.GETS_THERE && t < LancerFight.OVER);
            if (struck != obelisk.struck) {
                struck = obelisk.struck;
                if (obelisk.fell != struck) chips();
            }
            if (obelisk.stands()) return;
            if (!felled) cuts();
            if (column.step(fight.now() - obelisk.fell)) bursts();
        }

        /** Where the great ray does not get: a green light on the floor, and one high enough to be seen from afar. */
        private void shade(boolean on) {
            if (on == shade.isEmpty()) {
                if (!on) {
                    shade.forEach(ItemDisplay::remove);
                    shade.clear();
                    return;
                }
                double yaw = Math.atan2(obelisk.wayX, obelisk.wayZ), x = 15.6 * obelisk.wayX, z = 15.6 * obelisk.wayZ;
                shade.add(lays(SAFE, .1, strip(NEAR * obelisk.wayX, NEAR * obelisk.wayZ, yaw, WIDE, FAR - NEAR)));
                shade.add(paint("ring", SAFE, x, .13, z, sized(3.6, 1, 3.6, 0)));
                shade.add(paint("pillar", SAFE, x, .05, z, sized(.8, 6, .8, yaw + .4)));
                world.playSound(at(x, 1, z), Sound.BLOCK_BEACON_ACTIVATE, 1.4f, 1.7f);
            }
            // Whoever is there already knows, and a light in one's face only hides him.
            if (on) shade.getLast().setViewRange(near(15.6 * obelisk.wayX, 15.6 * obelisk.wayZ, 3.4) ? 0 : 1);
        }

        /** Something has hit its shaft. */
        private void chips() {
            double far = Math.hypot(fight.x - obelisk.x, fight.z - obelisk.z);
            double x = obelisk.x + (fight.x - obelisk.x) / far * 2, z = obelisk.z + (fight.z - obelisk.z) / far * 2;
            rubble(x, 2.2, z, Material.POLISHED_GRANITE, 60, .6);
            rubble(x, 1, z, Material.CUT_SANDSTONE, 40, .6);
            world.playSound(at(x, 2, z), Sound.BLOCK_DEEPSLATE_BREAK, 2, .5f);
        }

        private void cuts() {
            felled = true;
            // Its tip comes to lie on the ground behind the edge of the court, which is a block higher.
            column.falls(Math.PI / 2 + Math.asin((CourtLair.STUMP - 1) / SHAFT));
            rubble(obelisk.x, 2.4, obelisk.z, Material.POLISHED_GRANITE, 120, 1.6);
            puff(
                    at(obelisk.x - 2.4 * obelisk.wayX, 2.4, obelisk.z - 2.4 * obelisk.wayZ),
                    "klasyka_wybuch",
                    PLAIN,
                    5,
                    5,
                    2,
                    8,
                    false);
            Location spot = at(obelisk.x, 3, obelisk.z);
            world.playSound(spot, Sound.BLOCK_DEEPSLATE_BREAK, 3, .5f);
            world.playSound(spot, Sound.ENTITY_ZOMBIE_ATTACK_IRON_DOOR, 2, .5f);
        }

        private void bursts() {
            for (int i = 0; i < 5; i++) {
                Vector3f at = column.lies(1 + 3 * i);
                pieces(at, 2, DRUM, 3);
                dust(at.x, at.z, 4.4);
                rubble(at.x, 1, at.z, Material.POLISHED_GRANITE, 46, 1.4);
                if (i < 3) splash("tytan_rysy", at.x, at.z, 5, 2, 44, PLAIN);
            }
            Vector3f middle = column.lies(SHAFT / 2);
            Location spot = at(middle.x, 1, middle.z);
            world.playSound(spot, Sound.ENTITY_GENERIC_EXPLODE, 2.4f, .5f);
            world.playSound(spot, Sound.ITEM_MACE_SMASH_GROUND_HEAVY, 3, .5f);
            world.playSound(spot, Sound.BLOCK_DEEPSLATE_BREAK, 3, .5f);
        }

        void remove() {
            shade(false);
            column.remove();
        }
    }

    private boolean near(double x, double z, double far) {
        return fight.party.stream().anyMatch(prey -> Math.hypot(prey.x() - x, prey.z() - z) < far);
    }

    // ---------------------------------------------------------------- his rays

    /** How high over the floor his common rays are. */
    private static final double BREAST = 1.5;

    /** One of his rays: a thread of light as long as he aims, then for a moment all of it. */
    private final class Ray {
        private final Lane lane;
        private final ItemDisplay thread;
        private ItemDisplay body;

        Ray(Lane lane) {
            this.lane = lane;
            thread = lays(LIGHT, 0, thread(from(), to(), .12, .12));
        }

        /** The mirrors make him shoot from above with the lance; the others come out of himself. */
        private Vector3f from() {
            return fight.act() == Act.MIRRORS ? tip : spot(lane.x(), BREAST, lane.z());
        }

        private Vector3f to() {
            return spot(
                    lane.x() + lane.length() * lane.wayX(),
                    fight.act() == Act.MIRRORS ? 1 : BREAST,
                    lane.z() + lane.length() * lane.wayZ());
        }

        void step(int left) {
            if (left > 0) {
                // It swells while there is still time to leave it.
                double wide = left < 7 ? .34 : .16;
                if (left % 2 == 0) glide(thread, thread(from(), to(), wide, wide), 2);
                return;
            }
            if (left == 0) {
                Vector3f from = from(), to = to();
                body = model("court_ray", ray(from, to, 2.1));
                later(() -> later(() -> glide(body, ray(from, to, .05), 5)));
                thread.remove();
                puff(at(to.x, to.y, to.z), "swiatlo_blysk", PLAIN, 3.4, 3.4, 2, 7, false);
                rubble(to.x, to.y, to.z, Material.SMOOTH_SANDSTONE, 14, .4);
            }
        }

        void remove() {
            thread.remove();
            if (body != null) body.remove();
        }
    }

    private void rays() {
        for (Lane lane : fight.rays) rays.computeIfAbsent(lane, Ray::new);
        rays.entrySet().removeIf(entry -> {
            boolean gone = fight.rays.stream().noneMatch(lane -> lane == entry.getKey());
            if (gone) entry.getValue().remove();
            else entry.getValue().step(fight.shot - fight.now());
            return gone;
        });
    }

    // ---------------------------------------------------------------- the great ray

    /** So many arrows run ahead of it, how far from him, and how far from one to the next. */
    private static final int ARROWS = 3;

    private static final double AWAY = 10.5, APART = .3;

    /** How far it gets one way: to an obelisk, or over the edge of the court to whatever is behind that. */
    private double reach(double wayX, double wayZ) {
        double far = 20;
        while (far < 30 && COURT.wall(far * wayX, far * wayZ) < 2.6) far += .25;
        for (Obelisk obelisk : fight.obelisks) {
            double along = obelisk.x * wayX + obelisk.z * wayZ;
            double aside = obelisk.x * wayZ - obelisk.z * wayX, half = Lair.OBELISK * Lair.OBELISK - aside * aside;
            if (obelisk.stands() && along > 0 && half > 0) far = Math.min(far, along - Math.sqrt(half));
        }
        return far;
    }

    private void great() {
        int t = fight.at();
        if (fight.act() != Act.BEAM || t <= LancerFight.GETS_THERE || t >= LancerFight.OVER) {
            great.forEach(ItemDisplay::remove);
            great.clear();
            return;
        }
        double way = fight.points(t + LancerMotion.LATE),
                wayX = Math.sin(way),
                wayZ = Math.cos(way),
                far = reach(wayX, wayZ);
        boolean first = great.isEmpty(), burns = fight.burns();
        if (!first && clock % 2 != 0 && t != LancerFight.CHARGES) return;
        double from = LancerFight.BURNS;
        Transformation floor = strip(from * wayX, from * wayZ, way, 2 * LancerFight.WIDE + .5, far - from);
        if (first) great.add(lays(RED, .15, floor));
        else glide(great.getFirst(), floor, 2);
        for (int i = 0; i < ARROWS; i++) {
            double turn = way + fight.spins * APART * (i + 1), x = AWAY * Math.sin(turn), z = AWAY * Math.cos(turn);
            Transformation how = sized(2.6, 1, 2.6, turn + fight.spins * Math.PI / 2);
            how.getTranslation().set((float) x, 0, (float) z);
            if (first) great.add(paint("swiatlo_slad", RED, 0, .17, 0, how));
            else glide(great.get(1 + i), how, 2);
        }
        if (!burns) {
            // It is only a thread yet, out of the light he gathers.
            Transformation thin = thread(
                    spot(from * wayX, LancerMotion.RAY_HIGH, from * wayZ),
                    spot(far * wayX, LancerMotion.RAY_HIGH, far * wayZ),
                    .16 + .06 * Math.sin(t * .9),
                    .16);
            if (first) great.add(lays(LIGHT, 0, thin));
            else glide(great.get(1 + ARROWS), thin, 2);
            return;
        }
        Vector3f end = spot(far * wayX, LancerMotion.RAY_HIGH, far * wayZ);
        double begins = Math.hypot(tip.x, tip.z), swell = 2.3 + .3 * Math.random();
        Transformation how = held(
                spot((begins + far) / 2 * wayX, LancerMotion.RAY_HIGH, (begins + far) / 2 * wayZ),
                facing(way),
                spot(swell, swell, (far - begins) / 3));
        if (great.size() == 2 + ARROWS) {
            great.removeLast().remove();
            great.add(model("court_ray", how));
            ItemDisplay glare = paint("swiatlo_slonce", PLAIN, end.x, end.y, end.z, sized(4, 4, 4, 0));
            glare.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            glare.setBillboard(Display.Billboard.CENTER);
            glare.setTeleportDuration(2);
            great.add(glare);
            return;
        }
        glide(great.get(1 + ARROWS), how, 2);
        great.getLast().teleport(at(end.x, end.y, end.z));
        rubble(end.x, end.y, end.z, Material.SMOOTH_SANDSTONE, 10, .5);
        world.spawnParticle(Particle.LAVA, at(end.x, .4, end.z), 2, .3, .1, .3);
    }

    /** The floor that burns round him while the light comes out of him. */
    private void blazes() {
        int t = fight.at();
        if (fight.act() != Act.BEAM || t < LancerFight.BLAZES || t >= LancerFight.OVER) {
            if (fight.act() != Act.STORM) sweeps();
            return;
        }
        double wide = 2 * LancerFight.BURNS;
        if (under.isEmpty()) {
            under.add(paint("ring", RED, 0, .14, 0, sized(wide, 1, wide, 0)));
            under.add(paint("swiatlo_znak", PLAIN, 0, .12, 0, sized(wide * .98, 1, wide * .98, 0)));
            under.add(paint("shock", RED, 0, .1, 0, sized(wide, 1, wide, 0)));
        }
        if (clock % 5 == 0) glide(under.get(1), sized(wide * .98, 1, wide * .98, .012 * t * fight.spins), 5);
        double angle = 2 * Math.PI * Math.random(), far = LancerFight.BURNS * Math.sqrt(Math.random());
        world.spawnParticle(Particle.FLAME, at(far * Math.sin(angle), .2, far * Math.cos(angle)), 0, 0, 1, 0, .12);
    }

    private void sweeps() {
        under.forEach(ItemDisplay::remove);
        under.clear();
    }

    // ---------------------------------------------------------------- the storm

    /** A wall of sand, the green strips that lead to its gaps, and the lights beside them. */
    private final class Dune {
        /** Ticks between two moves, and half the height of a sheet. */
        private static final int STEP = 4;

        private static final double HIGH = 3, SHEET = 4.4;

        /** @param aside how far to the side of the middle it is */
        private record Part(ItemDisplay body, double aside, double wide) {}

        private final Wall wall;
        private final double yaw;
        private final List<Part> sheets = new ArrayList<>(), strips = new ArrayList<>(), posts = new ArrayList<>();
        private boolean gone;

        Dune(Wall wall) {
            this.wall = wall;
            yaw = Math.atan2(wall.wayX, wall.wayZ);
            double from = -COURT.side - .5;
            List<Double> gaps = new ArrayList<>(wall.gaps);
            for (double gap : gaps) {
                sheets(from, gap - LancerFight.GAP);
                from = gap + LancerFight.GAP;
                strips.add(new Part(lays(SAFE, .1 + .02 * (dunes.size() % 2), lane(gap)), gap, 0));
                for (int side = -1; side <= 1; side += 2) {
                    double aside = gap + side * LancerFight.GAP;
                    posts.add(new Part(paint("pillar", SAFE, 0, .05, 0, post(aside, wall.at(fight.now()))), aside, 0));
                }
            }
            sheets(from, COURT.side + .5);
            later(() -> sheets.forEach(sheet -> glide(
                    sheet.body, sheet(sheet.aside, sheet.wide, wall.at(fight.now()), 1), LancerFight.ANNOUNCED / 2)));
            double x = -LancerFight.STARTS * wall.wayX, z = -LancerFight.STARTS * wall.wayZ;
            world.playSound(at(x, 2, z), Sound.ENTITY_WARDEN_DIG, 3, .8f);
            world.playSound(at(x, 2, z), Sound.ITEM_ELYTRA_FLYING, 2, .6f);
        }

        /** Sheet beside sheet from one gap to the next. */
        private void sheets(double from, double to) {
            int count = (int) Math.ceil((to - from) / SHEET);
            double wide = (to - from) / Math.max(1, count);
            for (int i = 0; i < count; i++) {
                double aside = from + (i + .5) * wide;
                sheets.add(new Part(model("court_sand", sheet(aside, wide, wall.at(fight.now()), .02)), aside, wide));
            }
        }

        private double x(double along, double aside) {
            return along * wall.wayX + aside * wall.wayZ;
        }

        private double z(double along, double aside) {
            return along * wall.wayZ - aside * wall.wayX;
        }

        /** Beyond the corners of the court there is nothing to run over. */
        private double there(double along, double aside) {
            return Math.clamp((3 - COURT.wall(x(along, aside), z(along, aside))) / 1.6, .02, 1);
        }

        private Transformation sheet(double aside, double wide, double along, double risen) {
            double high = HIGH * risen * there(along, aside);
            return held(spot(x(along, aside), high - .15, z(along, aside)), facing(yaw), spot(wide * 1.06, high, HIGH));
        }

        private Transformation post(double aside, double along) {
            Transformation how = sized(.7, 7 * there(along, aside), .7, yaw + .4);
            how.getTranslation().set((float) x(along, aside), 0, (float) z(along, aside));
            return how;
        }

        /** What is still before the wall of the lane that leads through its gap. */
        private Transformation lane(double gap) {
            double from = Math.max(wall.at(fight.now()) + .6, -COURT.side), to = COURT.side;
            while (from < to && !COURT.inside(x(from, gap), z(from, gap)) && COURT.wall(x(from, gap), z(from, gap)) > 0)
                from += .25;
            while (to > from && COURT.wall(x(to, gap), z(to, gap)) > 0) to -= .25;
            return strip(x(from, gap), z(from, gap), yaw, 2 * LancerFight.GAP, to - from);
        }

        void step() {
            int now = fight.now();
            if (gone || now <= wall.leaves) return;
            double along = wall.at(now);
            if (along > LancerFight.STARTS) {
                ends();
                return;
            }
            if ((now - wall.leaves) % STEP == 1) {
                double next = wall.at(now + STEP);
                sheets.forEach(sheet -> glide(sheet.body, sheet(sheet.aside, sheet.wide, next, 1), STEP));
                posts.forEach(post -> glide(post.body, post(post.aside, next), STEP));
                strips.forEach(strip -> glide(strip.body, lane(strip.aside), STEP));
            }
            for (int i = 0; i < 2; i++) {
                double aside = some(COURT.side), x = x(along + 1, aside), z = z(along + 1, aside);
                if (!wall.open(x, z) && COURT.inside(x, z) && !near(x, z, 3)) rubble(x, .4, z, Material.SAND, 6, .5);
            }
            if (now % 24 == 0) world.playSound(at(x(along, 0), 2, z(along, 0)), Sound.ITEM_ELYTRA_FLYING, 1.4f, .7f);
        }

        /** The sand falls down again. */
        void ends() {
            if (gone) return;
            gone = true;
            double along = Math.min(wall.at(fight.now()), LancerFight.STARTS);
            for (Part sheet : sheets) {
                glide(sheet.body, sheet(sheet.aside, sheet.wide, along, .02), 9);
                leaving.put(sheet.body, clock + 10);
            }
            strips.forEach(strip -> strip.body.remove());
            posts.forEach(post -> post.body.remove());
        }
    }

    private void dunes() {
        for (Wall wall : fight.walls) dunes.computeIfAbsent(wall, Dune::new);
        dunes.entrySet().removeIf(entry -> {
            if (fight.walls.contains(entry.getKey())) {
                entry.getValue().step();
                return false;
            }
            entry.getValue().ends();
            return true;
        });
    }

    /** The sand devil on which he stands while the storm goes over the court. */
    private void devil() {
        int t = fight.at();
        if (fight.act() != Act.STORM || t < LancerFight.GETS_THERE) return;
        double wide = 2 * LancerFight.DEVIL;
        if (under.isEmpty()) {
            for (int i = 0; i < 4; i++) under.add(paint("wydmy_krag", PLAIN, 0, .15 + .72 * i, 0, sized(.1, 1, .1, 0)));
            world.playSound(at(0, 1, 0), Sound.ENTITY_BREEZE_WIND_BURST, 3, .5f);
        }
        if (clock % 4 != 0) return;
        double risen = Math.clamp((t - LancerFight.GETS_THERE) / 12.0, .05, 1);
        for (int i = 0; i < under.size(); i++) {
            double size = risen * wide * (1 - .17 * i) * (1 + .05 * Math.sin(t * .3 + i));
            glide(under.get(i), sized(size, 1, size, -.16 * t * (1 + .2 * i)), 4);
        }
        double angle = 2 * Math.PI * Math.random();
        rubble(1.8 * Math.sin(angle), .5, 1.8 * Math.cos(angle), Material.SAND, 6, .6);
    }

    /** Streaks of sand that fly past in the storm; none right before somebody's eyes. */
    void blows(double wayX, double wayZ) {
        double x = some(18) - 9 * wayX, z = some(18) - 9 * wayZ, high = 1.2 + 6 * Math.random();
        if (high < 4 && near(x + 6 * wayX, z + 6 * wayZ, 7)) return;
        double yaw = Math.atan2(wayX, wayZ) + Math.PI / 2, size = 3 + 2 * Math.random();
        ItemDisplay streak = paint("wydmy_powiew", PLAIN, x, high, z, sized(size, size, size, yaw));
        streak.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
        Transformation last = sized(size * 1.3, size, size, yaw);
        last.getTranslation().set((float) (15 * wayX), 0, (float) (15 * wayZ));
        later(() -> glide(streak, last, 15));
        leaving.put(streak, clock + 16);
    }

    // ---------------------------------------------------------------- the mirrors

    /** How much farther out a mirror stands than the ring before it. */
    static final double BEHIND = 16 / 13.5;

    /** One of the mirrors, the ring before it in which one has to stand, and its light on him once it has turned. */
    private final class Glass {
        /** How high the middle of its disc is, and how long it rises. */
        private static final double HIGH = 1.475;

        private static final int RISES = 16;
        /** How far it is turned away at first. */
        private static final double AVERTED = 1.25;

        private final Mirror mirror;
        private final double x, z, yaw;
        private final ItemDisplay foot, glass;
        private final List<ItemDisplay> signs = new ArrayList<>();
        private ItemDisplay light;
        private double shown;

        Glass(Mirror mirror) {
            this.mirror = mirror;
            x = BEHIND * mirror.x;
            z = BEHIND * mirror.z;
            yaw = Math.atan2(-x, -z);
            foot = model("court_foot", stands(-5, 0));
            glass = model("court_mirror", stands(-5, AVERTED));
            later(() -> {
                glide(foot, stands(0, 0), RISES);
                glide(glass, stands(0, AVERTED), RISES);
            });
            double wide = 2 * LancerFight.BEFORE;
            signs.add(paint("ring", GOLD, mirror.x, .13, mirror.z, sized(wide, 1, wide, 0)));
            signs.add(paint("shock", GOLD, mirror.x, .11, mirror.z, sized(wide, 1, wide, 0)));
            signs.add(sunbeam(mirror.x, 0, mirror.z, 5, 24));
            rubble(x, .3, z, Material.SMOOTH_SANDSTONE, 60, 1);
            world.playSound(at(x, 1, z), Sound.ENTITY_WARDEN_DIG, 2, .7f);
            world.playSound(at(x, 1, z), Sound.BLOCK_BEACON_ACTIVATE, 1.6f, 1.5f);
        }

        private Transformation stands(double y, double averted) {
            return held(spot(x, GLASS + y, z), facing(yaw + averted), GLASS);
        }

        private Vector3f middle() {
            return spot(x, GLASS * HIGH, z);
        }

        void step() {
            if (mirror.shines >= 0) {
                if (light == null) shines();
                else if (clock % 2 == 0) glide(light, ray(middle(), heart, .5 + .12 * Math.sin(clock * .5)), 2);
                return;
            }
            signs.getLast().setViewRange(near(mirror.x, mirror.z, 3.4) ? 0 : 1);
            if (mirror.turned <= shown || clock % 2 != 0) return;
            shown = mirror.turned;
            glide(glass, stands(0, AVERTED * (1 - shown)), 2);
            Vector3f middle = middle();
            world.spawnParticle(Particle.WAX_ON, at(middle.x, middle.y, middle.z), 2, .9, .9, .9, 0);
            if (clock % 6 == 0)
                world.playSound(at(x, 2, z), Sound.BLOCK_GRINDSTONE_USE, .7f, (float) (.6 + .6 * shown));
        }

        /** It looks at him now, and all the light that falls on it hits him. */
        private void shines() {
            glide(glass, stands(0, 0), 2);
            glass.setItemStack(item("court_mirror_lit"));
            signs.forEach(ItemDisplay::remove);
            signs.clear();
            Vector3f middle = middle();
            light = model("court_ray", ray(middle, heart, .1));
            puff(at(middle.x, middle.y, middle.z), "swiatlo_blysk", PLAIN, 7, 7, 2, 9, false);
            world.spawnParticle(Particle.FLASH, at(middle.x, middle.y, middle.z), 1, 0, 0, 0, 0, Color.fromRGB(LIGHT));
            world.playSound(at(x, 2, z), Sound.BLOCK_BELL_USE, 3, 1.2f);
            world.playSound(at(x, 2, z), Sound.BLOCK_AMETHYST_CLUSTER_BREAK, 3, .8f);
            if (!hoops.isEmpty()) hoops.removeLast().bursts();
        }

        /** They sink back into the floor. */
        void sinks() {
            signs.forEach(ItemDisplay::remove);
            if (light != null) light.remove();
            glide(foot, stands(-6, 0), 16);
            glide(glass, stands(-6, AVERTED * (1 - mirror.turned)), 16);
            leaving.put(foot, clock + 17);
            leaving.put(glass, clock + 17);
            rubble(x, .3, z, Material.SAND, 50, 1);
            world.playSound(at(x, 0, z), Sound.BLOCK_SAND_BREAK, 2, .5f);
        }
    }

    private void mirrors() {
        for (Mirror mirror : fight.mirrors) mirrors.computeIfAbsent(mirror, Glass::new);
        mirrors.entrySet().removeIf(entry -> {
            if (fight.mirrors.contains(entry.getKey())) {
                entry.getValue().step();
                return false;
            }
            entry.getValue().sinks();
            return true;
        });
    }

    /** One of the hoops of light that go round him: as long as there is one, nothing can hurt him. */
    private final class Hoop {
        private final int which, born = clock;
        private final ItemDisplay body;

        Hoop(int which) {
            this.which = which;
            body = model("court_hoop", turns(.05f));
        }

        private Transformation turns(double size) {
            int t = clock - born + 3;
            Quaternionf turn = new Quaternionf()
                    .rotateY((float) (t * .05 * (1 + .3 * which) + which * 1.1))
                    .rotateX((float) (.5 + .9 * which))
                    .rotateZ(t * .03f);
            return held(new Vector3f(heart), turn, (float) size);
        }

        void step() {
            if ((clock - born) % 3 == 1) glide(body, turns(HOOP * Math.min(1, (clock - born + 3) / 14.0)), 3);
        }

        /** Its light flies apart. */
        void bursts() {
            glide(body, turns(HOOP * 2.4), 6);
            leaving.put(body, clock + 6);
            for (int i = 0; i < 10; i++) {
                double angle = i * 2 * Math.PI / 10;
                puff(
                        at(heart.x + 4 * Math.sin(angle), heart.y + some(2.4), heart.z + 4 * Math.cos(angle)),
                        "swiatlo_iskra",
                        PLAIN,
                        1.6,
                        1.6,
                        2,
                        8 + i % 4,
                        false);
            }
            world.playSound(at(heart.x, heart.y, heart.z), Sound.BLOCK_GLASS_BREAK, 3, .6f);
        }
    }

    private void hoops() {
        boolean wards = fight.act() == Act.MIRRORS && fight.at() < LancerFight.TIME + 34;
        if (!wards) {
            hoops.forEach(Hoop::bursts);
            hoops.clear();
            return;
        }
        if (fight.at() == LancerFight.GETS_THERE) for (int i = 0; i < 3; i++) hoops.add(new Hoop(i));
        hoops.forEach(Hoop::step);
    }

    // ---------------------------------------------------------------- the feathers

    /** A feather of light that comes down like a javelin. */
    private final class Quill {
        /** Ticks one sees it fall, from how far, and from its middle to its point. */
        private static final int FALLS = 9;

        private static final double FROM = 20, POINT = 2.2 / 1.6 * QUILL;

        private final Fall fall;
        private final DangerMarks.Circle circle;
        /** Which way it comes: a little slanted, from where he is. */
        private final Vector3f way;

        private ItemDisplay body;

        Quill(Fall fall) {
            this.fall = fall;
            circle = new DangerMarks.Circle(at(fall.x(), 0, fall.z()), fall.radius(), fight.now());
            way = spot(fall.x() - fight.x, 0, fall.z() - fight.z);
            if (way.length() > .1) way.normalize(.34f);
            way.y = -1;
            way.normalize();
        }

        /** So far before the spot where it comes to rest, a hand deep in the floor. */
        private Transformation comes(double far) {
            Vector3f at = spot(fall.x(), .4, fall.z()).sub(new Vector3f(way).mul((float) (POINT + far)));
            return held(at, new Quaternionf().rotationTo(new Vector3f(0, -1, 0), way), QUILL);
        }

        /** Whether it has come down. */
        boolean step() {
            int left = fall.hit() - fight.now();
            if (left % 5 == 0 && left > 0) circle.grow(1 - (left - 5) / (float) (fall.hit() - fall.born()), 5);
            if (left == FALLS) body = model("court_feather", comes(FROM));
            if (left == FALLS - 1 && body != null) glide(body, comes(0), FALLS - 1);
            if (left > 0 && fight.falls.contains(fall)) return false;
            circle.remove();
            if (left > 0) {
                if (body != null) body.remove();
                return true;
            }
            if (body != null) lying.put(body, clock + 24);
            splash("shock", fall.x(), fall.z(), 2.2 * fall.radius(), 4, 9, LIGHT);
            splash("tytan_rysy", fall.x(), fall.z(), 2.4, 2, 24, PLAIN);
            rubble(fall.x(), .2, fall.z(), Material.SMOOTH_SANDSTONE, 12, .3);
            if (Math.random() < .5)
                world.playSound(
                        at(fall.x(), 0, fall.z()), Sound.ITEM_TRIDENT_HIT_GROUND, 1.5f, (float) (1.1 + some(.2)));
            return true;
        }

        void remove() {
            circle.remove();
            if (body != null) body.remove();
        }
    }

    private void quills() {
        for (Fall fall : fight.falls) if (fight.now() < fall.hit()) quills.computeIfAbsent(fall, Quill::new);
        quills.values().removeIf(Quill::step);
    }

    // ---------------------------------------------------------------- light out of the sun

    /** A shaft of sunlight that ends at a spot. */
    private ItemDisplay sunbeam(double x, double y, double z, double wide, double high) {
        ItemDisplay beam = paint("swiatlo_snop", PLAIN, x, y, z, sized(wide, high, 1, 0));
        beam.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
        beam.setBillboard(Display.Billboard.VERTICAL);
        return beam;
    }

    /** The sun shines on one spot of the court, or on the statue; {@code wide} 0 when it does not any more. */
    void shines(double x, double y, double z, double wide, int ticks) {
        if (shaft == null) {
            if (wide == 0) return;
            shaft = sunbeam(x, y, z, .2, 26);
        }
        ItemDisplay light = shaft;
        later(() -> glide(light, sized(Math.max(.01, wide), 26, 1, 0), ticks));
        if (wide > 0) return;
        leaving.put(light, clock + ticks + 2);
        shaft = null;
    }

    /** Light runs over the floor in a cross out of the spot where he has come down. */
    void crosses(double x, double z, double turn) {
        for (int i = 0; i < 2; i++) {
            double way = turn + i * Math.PI / 2;
            float far = (float) LancerFight.RUNS;
            Vector3f from = spot(x - far * Math.sin(way), .9, z - far * Math.cos(way)),
                    to = spot(x + far * Math.sin(way), .9, z + far * Math.cos(way)),
                    middle = spot(x, .9, z);
            ItemDisplay light = model("court_ray", held(middle, facing(way), spot(2, 2, .1)));
            later(() -> glide(light, ray(from, to, 2.4), 2));
            later(() -> later(() -> later(() -> later(() -> glide(light, ray(from, to, .05), 7)))));
            leaving.put(light, clock + 13);
        }
    }

    // ---------------------------------------------------------------- the end

    /** One tick after he has fallen. */
    void mourns() {
        flies();
    }

    @Override
    void clear() {
        super.clear();
        rays.values().forEach(Ray::remove);
        rays.clear();
        dunes.values().forEach(Dune::ends);
        dunes.clear();
        mirrors.values().forEach(Glass::sinks);
        mirrors.clear();
        hoops.forEach(Hoop::bursts);
        hoops.clear();
        quills.values().forEach(Quill::remove);
        quills.clear();
        needles.forEach(Needle::remove);
        great.forEach(ItemDisplay::remove);
        great.clear();
        sweeps();
        shines(0, 0, 0, 0, 1);
    }

    @Override
    void leave() {
        super.leave();
        for (Needle needle : needles) needle.column.build(true);
    }
}
