package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Lair.CRATER;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.DuelFight.Fall;
import pl.mchosting.server.legendy.KragorFight.Act;
import pl.mchosting.server.legendy.KragorFight.Column;
import pl.mchosting.server.legendy.KragorFight.Crack;
import pl.mchosting.server.legendy.KragorFight.Isle;
import pl.mchosting.server.legendy.KragorFight.Puddle;
import pl.mchosting.server.legendy.KragorFight.Ring;
import pl.mchosting.server.legendy.KragorFight.Salvo;

/**
 * What there is in the crater besides Kragor himself: the bombs of his volcano and what they leave behind, rings of fire,
 * the cracks that break his shell, the lava that rises and the columns that stand out of it. The models are made by
 * {@code resourcepack/legendy_crater.py}.
 */
final class KragorProps extends DuelProps {
    /** What the models are called after {@code crater_}. */
    static final List<String> MODELS = List.of("bomb", "crack", "column", "lava", "alarm");

    private static final int PLAIN = 0xffffff, GOLD = RigBoss.OPEN, SAFE = 0x58ff7a, GLOW = 0xffb347;
    /** Blocks to a side of a model that is one block large. */
    private static final float CRACK = 1.3f, BOMB = 1.25f, ROCK = 3;

    private final KragorFight fight;
    /** The mouth of his volcano, in blocks from the middle of the arena. */
    Vector3f peak = new Vector3f(0, 24, (float) KragorFight.HOME);

    private final Map<Fall, Flight> falls = new IdentityHashMap<>();
    /** Bombs and rocks that only look dangerous: where they land is marked by something else. */
    private final List<Flight> flights = new ArrayList<>();

    private final Set<Puddle> puddles = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Map<Ring, Blaze> rings = new IdentityHashMap<>();
    private final Map<Crack, Sore> cracks = new IdentityHashMap<>();
    private final Map<Column, Pillar> columns = new IdentityHashMap<>();
    private final List<ItemDisplay> isles = new ArrayList<>(), tide = new ArrayList<>();
    private Salvo salvo;
    /** Ticks since the lava has begun to go for good, or -1. */
    private int ebbs = -1;

    /** @param middle the middle of the arena, on the floor */
    KragorProps(Location middle, KragorFight fight) {
        super(middle, fight);
        this.fight = fight;
        sweep();
    }

    @Override
    void follow() {
        falls();
        flights.removeIf(flight -> {
            flight.step();
            return flight.over();
        });
        puddles();
        rings();
        salvo();
        cracks();
        columns();
        alarm();
        tide();
    }

    /** Splinters of rock and drops of lava. */
    void rubble(Location spot, int count, double wide) {
        world.spawnParticle(
                Particle.BLOCK, spot, count, wide, wide * .4, wide, Material.SMOOTH_BASALT.createBlockData());
        world.spawnParticle(Particle.LAVA, spot, 2 + count / 10, wide * .6, wide * .2, wide * .6);
    }

    /** Something of his bursts: fire, smoke and splinters. */
    void boom(double x, double y, double z, double size) {
        Location spot = at(x, y, z);
        puff(spot, "feniks_wybuch", PLAIN, size, size, 3, 9, false);
        world.spawnParticle(Particle.LARGE_SMOKE, spot, (int) (size * 3), size * .2, size * .1, size * .2, .02);
        rubble(spot, (int) (size * 8), size * .22);
    }

    // ---------------------------------------------------------------- what flies

    /** A bomb on its way; it turns over and over. */
    private final class Flight {
        private static final int STEP = 3;
        final Vector3f from, to;
        final int born, hit;
        final float size, arc;
        final DangerMarks.Circle circle;
        final ItemDisplay body;
        private final Vector3f axis =
                new Vector3f((float) Math.random() - .5f, .2f, (float) Math.random() - .5f).normalize();

        /** @param arc how high it flies over the straight line */
        Flight(Vector3f from, Vector3f to, int ticks, float size, float arc, DangerMarks.Circle circle) {
            this.from = from;
            this.to = to;
            born = clock;
            hit = clock + ticks;
            this.size = size;
            this.arc = arc;
            this.circle = circle;
            body = world.spawn(middle, ItemDisplay.class, e -> {
                e.setPersistent(false);
                e.setItemStack(item("crater_bomb"));
                e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
                e.setBrightness(new Display.Brightness(15, 15));
                e.setTransformation(held(clock));
            });
        }

        Vector3f where(int now) {
            float k = Math.clamp((now - born) / (float) (hit - born), 0, 1);
            return new Vector3f(from).lerp(to, k).add(0, 4 * arc * k * (1 - k), 0);
        }

        private Transformation held(int now) {
            return new Transformation(
                    where(now),
                    new Quaternionf().rotateAxis((now - born) * .26f, axis),
                    new Vector3f(size),
                    new Quaternionf());
        }

        void step() {
            if ((clock - born) % STEP == 1) glide(body, held(clock + STEP), STEP);
            if (clock % 2 != 0) return;
            Vector3f at = where(clock);
            world.spawnParticle(Particle.LARGE_SMOKE, at(at.x, at.y, at.z), 1, .1, .1, .1, .01);
            world.spawnParticle(Particle.FLAME, at(at.x, at.y, at.z), 2, .2 * size, .2 * size, .2 * size, .01);
        }

        boolean over() {
            if (clock < hit) return false;
            remove();
            // What went up over the rim of the crater does not burst in the air.
            if (to.y < 4) boom(to.x, to.y + .4, to.z, size * 2.4);
            return true;
        }

        void remove() {
            body.remove();
            if (circle != null) circle.remove();
        }
    }

    private void falls() {
        int now = fight.now();
        for (Fall fall : fight.falls)
            if (now < fall.hit() && !falls.containsKey(fall)) {
                var circle = new DangerMarks.Circle(at(fall.x(), 0, fall.z()), fall.radius(), now);
                Vector3f to = new Vector3f((float) fall.x(), .4f, (float) fall.z());
                falls.put(fall, new Flight(new Vector3f(peak), to, fall.hit() - now, BOMB, 7, circle));
            }
        for (Iterator<Map.Entry<Fall, Flight>> it = falls.entrySet().iterator(); it.hasNext(); ) {
            var entry = it.next();
            Fall fall = entry.getKey();
            Flight flight = entry.getValue();
            int left = fall.hit() - now;
            if (left % 5 == 0 && left > 0) flight.circle.grow(1 - (left - 5) / (float) (fall.hit() - fall.born()), 5);
            flight.step();
            if (left > 0 && fight.falls.contains(fall)) continue;
            it.remove();
            flight.remove();
            if (left > 0) continue;
            boom(fall.x(), .8, fall.z(), 3.4);
            world.playSound(at(fall.x(), 0, fall.z()), Sound.ENTITY_GENERIC_EXPLODE, 1.1f, 1.2f);
        }
    }

    /** The volcano throws rocks up so high that nobody sees them come down again, yet. */
    void hurls(int count) {
        for (int i = 0; i < count; i++) {
            double angle = 2 * Math.PI * Math.random(), far = 6 + 12 * Math.random();
            Vector3f to = new Vector3f(
                    peak.x + (float) (far * Math.cos(angle)), 52, peak.z + 6 + (float) (far * Math.sin(angle)));
            flights.add(new Flight(new Vector3f(peak), to, 12 + (int) (6 * Math.random()), BOMB, 2, null));
        }
    }

    /** One rock out of the volcano, for a column his fists do not reach. */
    void hurl(double x, double z, int ticks) {
        flights.add(new Flight(new Vector3f(peak), new Vector3f((float) x, 1.4f, (float) z), ticks, ROCK, 9, null));
    }

    /** A picture of the mountain as it spits: a stem of fire with a cloud on it. */
    void erupts(double size) {
        puff(at(peak.x, peak.y - 1, peak.z), "bazalt_erupcja", PLAIN, size, size * 1.5, 4, 20, true);
        world.spawnParticle(Particle.LAVA, at(peak.x, peak.y, peak.z), 24, 1, .5, 1);
        world.spawnParticle(Particle.CAMPFIRE_COSY_SMOKE, at(peak.x, peak.y + 1, peak.z), 12, 1.2, .6, 1.2, .06);
    }

    // ---------------------------------------------------------------- what burns

    private void puddles() {
        int now = fight.now();
        puddles.retainAll(fight.puddles);
        for (Puddle puddle : fight.puddles) {
            if (puddles.add(puddle))
                splash("bazalt_jezioro", puddle.x(), puddle.z(), 2.1 * Puddle.RADIUS, 4, puddle.ends() - now, PLAIN);
            if (Math.random() < .12) world.spawnParticle(Particle.LAVA, at(puddle.x(), .2, puddle.z()), 1, .8, 0, .8);
        }
    }

    /** A ring of fire: sheets of flames side by side that run away from each other. */
    private final class Blaze {
        private static final int SHEETS = 26, STEP = 4;
        /** Everybody has to see that one can leap over it. */
        private static final float HIGH = 1.05f;

        final Ring ring;
        final List<ItemDisplay> sheets = new ArrayList<>();

        Blaze(Ring ring, int now) {
            this.ring = ring;
            for (int i = 0; i < SHEETS; i++) {
                Transformation first = held(i, now);
                sheets.add(world.spawn(at(0, .03, KragorFight.RING_Z), ItemDisplay.class, e -> {
                    e.setPersistent(false);
                    e.setItemStack(WeaponItems.shape("bazalt_sciana", PLAIN));
                    e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
                    e.setBrightness(new Display.Brightness(15, 15));
                    e.setTransformation(first);
                }));
            }
        }

        private double way(int i) {
            return (i + .5) * 2 * Math.PI / SHEETS;
        }

        private Transformation held(int i, int now) {
            double r = ring.radius(now), x = r * Math.sin(way(i)), z = r * Math.cos(way(i));
            // Over the lava and in the walls there is nothing to burn.
            boolean there = CRATER.edge(x, KragorFight.RING_Z + z) < 1;
            float wide = there ? (float) (2 * Math.PI * r / SHEETS * 1.12) : .01f;
            return new Transformation(
                    new Vector3f((float) x, 0, (float) z),
                    new Quaternionf().rotateY((float) way(i)),
                    new Vector3f(wide, there ? HIGH : .01f, 1),
                    new Quaternionf());
        }

        void step(int now) {
            if ((now - ring.born) % STEP == 1)
                for (int i = 0; i < SHEETS; i++) glide(sheets.get(i), held(i, now + STEP), STEP);
            for (int i = 0; i < 5; i++) {
                double angle = 2 * Math.PI * Math.random(), r = ring.radius(now);
                double x = r * Math.sin(angle), z = KragorFight.RING_Z + r * Math.cos(angle);
                if (CRATER.inside(x, z)) world.spawnParticle(Particle.FLAME, at(x, .3, z), 1, .2, .2, .2, .02);
            }
        }
    }

    private void rings() {
        int now = fight.now();
        for (Ring ring : fight.rings) rings.computeIfAbsent(ring, r -> new Blaze(r, now));
        rings.values().removeIf(blaze -> {
            if (fight.rings.contains(blaze.ring)) {
                if (now > blaze.ring.born) blaze.step(now);
                return false;
            }
            blaze.sheets.forEach(ItemDisplay::remove);
            return true;
        });
    }

    /** Where the rock splits behind his fist: a lane from there to the wall. */
    void fissure(double goalX, double goalZ, boolean bursts) {
        double wx = goalX, wz = goalZ - KragorFight.HOME, far = Math.hypot(wx, wz), yaw = Math.atan2(wx, wz);
        int i = 0;
        for (double d = far + 2; CRATER.inside(wx / far * d, KragorFight.HOME + wz / far * d); d += 2.6, i++) {
            double x = wx / far * d, z = KragorFight.HOME + wz / far * d;
            if (!bursts) {
                streak("bazalt_szczelina", x, z, 2.4, 3.4, yaw, 4 + 2 * i, KragorFight.SPLITS + 4, PLAIN);
                continue;
            }
            streak("bazalt_smuga_lawy", x, z, 3.6, 3.4, yaw, 2, 46, PLAIN);
            puff(at(x, 0, z), "bazalt_wytrysk", PLAIN, 2.6, 3.4 + .8 * Math.random(), 3, 14, true);
            rubble(at(x, .3, z), 14, .6);
        }
        double x = goalX * 1.2;
        world.playSound(
                at(x, 0, goalZ + 3),
                bursts ? Sound.ITEM_FIRECHARGE_USE : Sound.BLOCK_DEEPSLATE_BREAK,
                bursts ? 3 : 2,
                .5f);
        if (bursts) world.playSound(at(x, 0, goalZ + 3), Sound.ENTITY_GENERIC_EXPLODE, 1.6f, .7f);
    }

    // ---------------------------------------------------------------- the rain of bombs

    /** How many bombs are seen to come down in a salvo; everywhere between them it burns as well. */
    private static final int BOMBS = 24, FLIGHT = 13;

    private void salvo() {
        if (salvo != fight.salvo) {
            isles.forEach(ItemDisplay::remove);
            isles.clear();
            salvo = fight.salvo;
            if (salvo != null) for (Isle isle : salvo.isles()) refuge(isle);
        }
        if (salvo == null) return;
        int left = salvo.hit() - fight.now();
        if (left == FLIGHT)
            for (int i = 0, tries = 0; i < BOMBS && tries < 400; tries++) {
                double x = CRATER.side * (2 * Math.random() - 1);
                double z = CRATER.north + (CRATER.south - CRATER.north) * Math.random();
                if (CRATER.edge(x, z) > -1) continue;
                if (salvo.isles().stream().anyMatch(isle -> Math.hypot(isle.x() - x, isle.z() - z) < isle.radius() + 1))
                    continue;
                i++;
                Vector3f from = new Vector3f((float) (x * .8), 34, (float) (z - 7));
                int ticks = FLIGHT - (int) (4 * Math.random());
                flights.add(new Flight(from, new Vector3f((float) x, .3f, (float) z), ticks, BOMB, 0, null));
            }
        if (left != 0) return;
        for (int i = 0; i < 60; i++) {
            double x = CRATER.side * (2 * Math.random() - 1);
            double z = CRATER.north + (CRATER.south - CRATER.north) * Math.random();
            if (CRATER.inside(x, z) && salvo.hits(x, z))
                world.spawnParticle(Particle.FLAME, at(x, .3, z), 3, .4, .3, .4, .06);
        }
        for (int i = 0; i < 4; i++)
            world.playSound(
                    at(24 * (Math.random() - .5), 0, 20 * (Math.random() - .5)),
                    Sound.ENTITY_GENERIC_EXPLODE,
                    1.6f,
                    (float) (.6 + .5 * Math.random()));
    }

    /** Where nothing falls: a green ring and a green light over it. */
    private void refuge(Isle isle) {
        float wide = (float) (2 * isle.radius());
        isles.add(lay("ring", isle.x(), .13, isle.z(), sized(wide, 1, wide, 0)));
        isles.add(lay("shock", isle.x(), .11, isle.z(), sized(wide * .97, 1, wide * .97, 0)));
        isles.add(lay("pillar", isle.x(), .05, isle.z(), sized(wide * .7, 7, wide * .7, .4)));
        world.playSound(at(isle.x(), 0, isle.z()), Sound.BLOCK_BEACON_ACTIVATE, 1.6f, 1.6f);
    }

    private ItemDisplay lay(String shape, double x, double y, double z, Transformation how) {
        return paint(shape, SAFE, x, y, z, how);
    }

    private ItemDisplay paint(String shape, int color, double x, double y, double z, Transformation how) {
        return world.spawn(at(x, y, z), ItemDisplay.class, e -> {
            e.setPersistent(false);
            e.setItemStack(WeaponItems.shape(shape, color));
            e.setBrightness(new Display.Brightness(15, 15));
            e.setTransformation(how);
        });
    }

    // ---------------------------------------------------------------- the cracks

    /** A crack as it is seen: the blister of lava, the ring in which one has to stand, and the light over it. */
    private record Sore(ItemDisplay body, List<ItemDisplay> signs) {
        void remove() {
            body.remove();
            signs.forEach(ItemDisplay::remove);
        }
    }

    private void cracks() {
        int now = fight.now();
        for (Crack crack : fight.cracks) if (!crack.burst) cracks.computeIfAbsent(crack, this::opens);
        cracks.entrySet().removeIf(entry -> {
            Crack crack = entry.getKey();
            Sore sore = entry.getValue();
            if (!crack.burst && fight.cracks.contains(crack)) {
                // It swells and falls like something that is about to burst.
                if (now % 8 == 0) {
                    float size = CRACK * (now % 16 == 0 ? 1.08f : .96f);
                    shape(sore.body, 0, size, 0, (float) crack.x, size, size, size, 8);
                }
                if (now % 7 == 0) world.spawnParticle(Particle.LAVA, at(crack.x, .6, crack.z), 1, .4, .1, .4);
                return false;
            }
            sore.remove();
            if (!crack.burst) return true;
            boom(crack.x, 1.2, crack.z, 7);
            puff(at(crack.x, 0, crack.z), "bazalt_wytrysk", PLAIN, 5, 9, 4, 18, true);
            splash("feniks_kwiat", crack.x, crack.z, 8, 4, 22, PLAIN);
            world.spawnParticle(Particle.FLASH, at(crack.x, 1.5, crack.z), 1, 0, 0, 0, 0, Color.fromRGB(GOLD));
            world.playSound(at(crack.x, 0, crack.z), Sound.ENTITY_GENERIC_EXPLODE, 3, .6f);
            world.playSound(at(crack.x, 0, crack.z), Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 3, .7f);
            return true;
        });
    }

    private Sore opens(Crack crack) {
        ItemDisplay body = prop("crater_crack", crack.x, -.02, crack.z, (float) crack.x, CRACK);
        // Golden like everything that is open to a blow.
        body.setGlowColorOverride(Color.fromRGB(GOLD));
        body.setGlowing(true);
        double wide = 2 * Crack.REACH;
        rubble(at(crack.x, .3, crack.z), 40, .8);
        world.playSound(at(crack.x, 0, crack.z), Sound.BLOCK_DEEPSLATE_BREAK, 2, .5f);
        return new Sore(
                body,
                List.of(
                        paint("ring", GOLD, crack.x, .12, crack.z, sized(wide, 1, wide, 0)),
                        paint("pillar", GOLD, crack.x, .05, crack.z, sized(1.6, 6, 1.6, .4))));
    }

    // ---------------------------------------------------------------- the columns

    /** What everybody stands on while the lava is high; nothing else in the crater is made of it. */
    private static final Material STONE = Material.POLISHED_BASALT;
    /** Ticks until a column has come out of the floor, and until it has gone into it again. */
    private static final int RISING = 7, SINKING = 10;

    /** A column: drawn while it rises and sinks, made of real blocks in between, so that nobody falls through. */
    private final class Pillar {
        final Column column;
        final int born = clock;
        ItemDisplay body;
        /** The tick in which it began to sink, or -1. */
        int sinks = -1;

        Pillar(Column column) {
            this.column = column;
            body = draw(-.62f);
            later(() -> shape(body, 0, .49f, 0, 0, .998f, 1, .998f, RISING));
            rubble(at(column.x, .2, column.z), 30, 1);
        }

        private ItemDisplay draw(float high) {
            return world.spawn(at(column.x, 0, column.z), ItemDisplay.class, e -> {
                e.setPersistent(false);
                e.setItemStack(item("crater_column"));
                e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
                e.setBrightness(new Display.Brightness(13, 13));
                shape(e, 0, high, 0, 0, .998f, 1, .998f, 0);
            });
        }

        private void build(BlockData data) {
            Block block = at(column.x, 0, column.z).getBlock();
            for (int x = -1; x <= 1; x++)
                for (int z = -1; z <= 1; z++) block.getRelative(x, 0, z).setBlockData(data, false);
        }

        /** Whether nothing more is to be seen of it. */
        boolean step() {
            int age = clock - born;
            if (sinks < 0 && age == RISING) {
                lift();
                build(STONE.createBlockData());
            }
            if (sinks < 0 && age == RISING + 3) {
                body.remove();
                body = null;
            }
            if (sinks < 0 && (column.sunk || !fight.columns.contains(column))) sink();
            return sinks >= 0 && clock >= sinks + SINKING;
        }

        /** Whoever stands where it grows stands on it afterwards. */
        private void lift() {
            Location top = at(column.x, 1.02, column.z);
            for (Player player : world.getNearbyEntitiesByType(Player.class, top, 1.9, 1.4, 1.9)) {
                Location at = player.getLocation();
                if (at.getY() >= top.getY() - .02) continue;
                at.setY(top.getY());
                player.teleport(at);
            }
        }

        private void sink() {
            sinks = clock;
            build(Material.AIR.createBlockData());
            if (body == null) body = draw(.49f);
            ItemDisplay goes = body;
            later(() -> shape(goes, 0, -.9f, 0, .12f, .998f, 1, .998f, SINKING - 1));
            if (!column.sunk) return;
            boom(column.x, 1.4, column.z, 6);
            puff(at(column.x, 0, column.z), "bazalt_wytrysk", PLAIN, 4, 5, 4, 16, true);
        }

        void remove() {
            if (sinks < 0) build(Material.AIR.createBlockData());
            if (body != null) body.remove();
        }
    }

    private void columns() {
        for (Column column : fight.columns) if (!column.sunk) columns.computeIfAbsent(column, Pillar::new);
        columns.values().removeIf(pillar -> {
            boolean gone = pillar.step();
            if (gone) pillar.remove();
            return gone;
        });
    }

    /** How high the red light round a column stands: over the eyes of whoever is there, so they see it wherever they look. */
    private static final float FENCE = 2.3f;

    /** The column that is struck next, and the light round it. */
    private Column doomed;

    private ItemDisplay alarm;

    private void alarm() {
        Column next = fight.smashed == null || fight.smashed.sunk ? null : fight.smashed;
        if (next == doomed) return;
        doomed = next;
        if (alarm != null) alarm.remove();
        alarm = null;
        if (next == null) return;
        ItemDisplay rises = world.spawn(at(next.x, 1.02, next.z), ItemDisplay.class, e -> {
            e.setPersistent(false);
            e.setItemStack(item("crater_alarm"));
            e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            e.setBrightness(new Display.Brightness(15, 15));
            shape(e, 0, .3f, 0, 0, 1, .3f, 1, 0);
        });
        alarm = rises;
        later(() -> shape(rises, 0, FENCE, 0, 0, 1, FENCE, 1, 7));
    }

    /** Takes away what a server that stopped in the middle of a fight has left standing here. */
    private void sweep() {
        Block middle = this.middle.getBlock();
        for (int x = (int) -CRATER.side; x <= CRATER.side; x++)
            for (int z = (int) CRATER.north; z <= CRATER.south; z++) {
                if (!CRATER.inside(x, z)) continue;
                Block block = middle.getRelative(x, 0, z);
                if (block.getType() == STONE) block.setType(Material.AIR, false);
            }
    }

    // ---------------------------------------------------------------- the lava

    /** Four by three sheets of lava, twelve blocks to a side; the first row begins behind him. */
    private static final int TILE = 12, FROM_X = -18, FROM_Z = -10, FLOWS = 4;
    /** How deep the lake lies under the floor, and ticks the last of the lava takes to get back there. */
    private static final double LAKE = 2.15;

    private static final int LEAVES = 24;

    /** How high the surface is shown at a place, at a tick of the act. */
    private double surface(double z, double t) {
        // Before it comes over the edge it fills the bay.
        if (t < KragorFight.RISES) {
            double k = Math.clamp((t - KragorFight.GROWS) / (KragorFight.RISES - KragorFight.GROWS), 0, 1);
            return fight.lava(z, KragorFight.RISES) - LAKE * (1 - k * k * (3 - 2 * k));
        }
        return fight.lava(z, t);
    }

    private void tide() {
        boolean high = fight.act() == Act.FLOOD && fight.at() >= KragorFight.GROWS;
        if (!high && tide.isEmpty()) return;
        if (high) {
            ebbs = -1;
            boolean first = tide.isEmpty();
            for (int i = 0; first && i < 12; i++)
                tide.add(world.spawn(middle, ItemDisplay.class, e -> {
                    e.setPersistent(false);
                    e.setItemStack(item("crater_lava"));
                    e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
                    e.setBrightness(new Display.Brightness(15, 15));
                }));
            if (first || fight.at() % FLOWS == 0)
                for (int i = 0; i < tide.size(); i++) {
                    double z = FROM_Z + i / 4 * TILE, t = fight.at() + (first ? 0 : FLOWS);
                    flow(i, surface(z - TILE / 2.0, t), surface(z + TILE / 2.0, t), first ? 0 : FLOWS);
                }
            boil();
            return;
        }
        if (ebbs < 0) {
            ebbs = clock;
            for (int i = 0; i < tide.size(); i++) flow(i, -LAKE, -LAKE, LEAVES);
        }
        if (clock < ebbs + LEAVES) return;
        tide.forEach(ItemDisplay::remove);
        tide.clear();
    }

    /** Lays a sheet between the heights of its northern and of its southern edge. */
    private void flow(int i, double north, double south, int ticks) {
        double x = FROM_X + i % 4 * TILE, z = FROM_Z + i / 4 * TILE, tilt = Math.atan2(north - south, TILE);
        float size = TILE / 3f;
        glide(
                tide.get(i),
                new Transformation(
                        new Vector3f((float) x, (float) ((north + south) / 2), (float) z),
                        new Quaternionf().rotateX((float) tilt),
                        new Vector3f(size, 1, (float) (size / Math.cos(tilt))),
                        new Quaternionf()),
                ticks);
    }

    /** Sparks over the lava, most of them where it comes over the rock. */
    private void boil() {
        double t = fight.at();
        for (int i = 0; i < 5; i++) {
            double x = CRATER.side * (2 * Math.random() - 1);
            double z = CRATER.north + (CRATER.south - CRATER.north) * Math.random(), deep = surface(z, t);
            if (deep > 0 && CRATER.inside(x, z)) world.spawnParticle(Particle.LAVA, at(x, deep + .1, z), 1);
        }
        // Its edge, as long as it has one: there the surface is as high as the floor.
        if (t < KragorFight.RISES || fight.flooded >= 0) return;
        double front = KragorFight.HOME + (t - KragorFight.RISES) * KragorFight.RISE / KragorFight.SLOPE;
        if (front > CRATER.south) return;
        for (int i = 0; i < 8; i++) {
            double x = CRATER.side * (2 * Math.random() - 1);
            if (CRATER.inside(x, front)) world.spawnParticle(Particle.FLAME, at(x, .2, front), 1, .3, .1, .3, .02);
        }
    }

    // ---------------------------------------------------------------- the end

    @Override
    void clear() {
        super.clear();
        falls.values().forEach(Flight::remove);
        falls.clear();
        flights.forEach(Flight::remove);
        flights.clear();
        puddles.clear();
        rings.values().forEach(blaze -> blaze.sheets.forEach(ItemDisplay::remove));
        rings.clear();
        cracks.values().forEach(Sore::remove);
        cracks.clear();
        columns.values().forEach(Pillar::remove);
        columns.clear();
        if (alarm != null) alarm.remove();
        alarm = null;
        doomed = null;
        isles.forEach(ItemDisplay::remove);
        isles.clear();
        tide.forEach(ItemDisplay::remove);
        tide.clear();
        salvo = null;
    }
}
