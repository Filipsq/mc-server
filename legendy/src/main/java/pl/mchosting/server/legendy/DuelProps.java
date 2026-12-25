package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.DuelFight.Mark;
import pl.mchosting.server.legendy.DuelFight.Ring;

/**
 * Everything in a {@link Lair} that is not the boss himself, above all the red marks on the floor. After every tick it
 * looks what the {@link DuelFight} has there now, so nothing is left behind when an act ends.
 */
abstract class DuelProps {
    final World world;
    final Location middle;
    private final DuelFight<?> fight;

    private final Map<Mark, Drawn> marks = new IdentityHashMap<>();
    private final Map<Ring, Wall> rings = new IdentityHashMap<>();
    private final List<Splash> splashes = new ArrayList<>();
    /** Something the server moves right after it has put it into the world: the client needs a tick in between. */
    private final List<Runnable> soon = new ArrayList<>();
    /** Ticks this has been here: shapes fade also when the fight is over. */
    int clock;

    /** Marks on the floor and how many ticks they warn. */
    record Drawn(DangerMarks signs, int born, int hit) {
        void step(int now) {
            signs.step(frames(hit - now), frames(hit - born));
        }

        /** Fills like the others, but does not flash at the end: what is coming still has a way to go. */
        void announce(int now) {
            signs.step(Math.max(2, frames(hit - now)), frames(hit - born));
        }

        private static int frames(int ticks) {
            return Math.max(0, (ticks + 4) / 5);
        }
    }

    /** A picture that swells, stays for a while and fades away: flat on the floor, or in the air. */
    private record Splash(ItemDisplay display, String model, int color, int born, int stays) {}

    /** @param middle the middle of the arena, on the floor */
    DuelProps(Location middle, DuelFight<?> fight) {
        this.middle = middle.clone();
        this.middle.setYaw(0);
        this.middle.setPitch(0);
        world = middle.getWorld();
        this.fight = fight;
    }

    final Location at(double x, double y, double z) {
        return middle.clone().add(x, y, z);
    }

    // ---------------------------------------------------------------- every tick

    final void tick() {
        clock++;
        marks();
        follow();
        splashes.removeIf(this::fades);
    }

    /** Looks what the fight has there now. */
    abstract void follow();

    private void marks() {
        int now = fight.now();
        for (Mark mark : fight.marks) marks.computeIfAbsent(mark, this::draw);
        marks.entrySet().removeIf(entry -> {
            boolean gone = !fight.marks.contains(entry.getKey());
            if (gone) entry.getValue().signs.remove();
            else entry.getValue().step(now);
            return gone;
        });
    }

    final Drawn draw(Mark mark) {
        int waves = Math.max(1, Drawn.frames(mark.hit() - mark.born()) - 2);
        DangerShape shape = DangerShape.of(mark.ground(), mark.order(), fight.lair.side, waves);
        return new Drawn(new DangerMarks(at(0, mark.high(), 0), shape), mark.born(), mark.hit());
    }

    // ---------------------------------------------------------------- rings that run over the floor

    /** A ring as it is seen: sheets side by side that run away from each other. */
    private final class Wall {
        private static final int SHEETS = 26, STEP = 4;

        final Ring ring;
        final List<ItemDisplay> sheets = new ArrayList<>();
        private final float high;
        private final Particle spark;

        Wall(Ring ring, ItemStack sheet, float high, Particle spark) {
            this.ring = ring;
            this.high = high;
            this.spark = spark;
            int rises = ring.born - fight.now();
            for (int i = 0; i < SHEETS; i++) {
                Transformation first = held(i, ring.born, rises > 0 ? .05f : 1);
                sheets.add(world.spawn(at(ring.x, .03, ring.z), ItemDisplay.class, e -> {
                    e.setPersistent(false);
                    e.setItemStack(sheet);
                    e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
                    e.setBrightness(new Display.Brightness(15, 15));
                    e.setTransformation(first);
                }));
            }
            // Until it sets out it rises where it is, so that everybody sees from where it will come.
            if (rises > 0)
                later(() -> {
                    for (int i = 0; i < sheets.size(); i++) glide(sheets.get(i), held(i, ring.born, 1), rises - 1);
                });
        }

        private double way(int i) {
            return (i + .5) * 2 * Math.PI / SHEETS;
        }

        private Transformation held(int i, int now, float risen) {
            double r = ring.radius(now), x = r * Math.sin(way(i)), z = r * Math.cos(way(i));
            // Beyond the edge of the arena there is nothing to run over.
            boolean there = fight.lair.edge(ring.x + x, ring.z + z) < 1;
            float wide = there ? (float) (2 * Math.PI * r / SHEETS * 1.12) : .01f;
            return new Transformation(
                    new Vector3f((float) x, 0, (float) z),
                    new Quaternionf().rotateY((float) way(i)),
                    new Vector3f(wide, there ? high * risen : .01f, 1),
                    new Quaternionf());
        }

        void step(int now) {
            if ((now - ring.born) % STEP == 1)
                for (int i = 0; i < SHEETS; i++) glide(sheets.get(i), held(i, now + STEP, 1), STEP);
            for (int i = 0; i < 5; i++) {
                double angle = 2 * Math.PI * Math.random(), r = ring.radius(now);
                double x = ring.x + r * Math.sin(angle), z = ring.z + r * Math.cos(angle);
                if (fight.lair.inside(x, z)) world.spawnParticle(spark, at(x, .3, z), 1, .2, .2, .2, .02);
            }
        }
    }

    /**
     * Shows the rings that run over the floor now.
     *
     * @param model the picture on every sheet of them
     * @param high how high they are: everybody has to see that one can leap over it
     */
    final void rings(String model, float high, Particle spark) {
        for (Ring ring : fight.rings) rings.computeIfAbsent(ring, r -> new Wall(r, item(model), high, spark));
        rings.values().removeIf(wall -> {
            if (fight.rings.contains(wall.ring)) {
                if (fight.now() > wall.ring.born) wall.step(fight.now());
                return false;
            }
            wall.sheets.forEach(ItemDisplay::remove);
            return true;
        });
    }

    // ---------------------------------------------------------------- shapes

    /** Cracks, a shock or a ring on the floor, spreading over {@code grows} ticks to {@code size} blocks. */
    final void splash(String shape, double x, double z, double size, int grows, int stays, int color) {
        streak(shape, x, z, size, size, 0, grows, stays, color);
    }

    /** The same for a shape that is longer than it is wide and points the way of {@code yaw}, 0 for south. */
    final void streak(
            String shape, double x, double z, double wide, double deep, double yaw, int grows, int stays, int color) {
        swells(
                at(x, .07 + .03 * Math.random(), z),
                shape,
                color,
                Display.Billboard.FIXED,
                sized(wide * .2, 1, deep * .2, yaw),
                sized(wide, 1, deep, yaw),
                grows,
                stays);
    }

    /** The trail of a weapon: a picture that lies in the air and turns until its bright end points the way of {@code yaw}. */
    final void slash(Location spot, String shape, double wide, double yaw, int stays, int color) {
        swells(
                spot,
                shape,
                color,
                Display.Billboard.FIXED,
                sized(wide * .92, 1, wide * .92, yaw + .8),
                sized(wide, 1, wide, yaw),
                3,
                stays);
    }

    /**
     * An explosion, a fountain or smoke: a picture in the air that looks at everybody.
     *
     * @param stands whether the picture has its foot at the spot and stays upright, instead of its middle
     */
    final void puff(
            Location spot, String shape, int color, double wide, double high, int grows, int stays, boolean stands) {
        swells(
                spot,
                shape,
                color,
                stands ? Display.Billboard.VERTICAL : Display.Billboard.CENTER,
                sized(wide * .35, high * .2, 1, 0),
                sized(wide, high, 1, 0),
                grows,
                stays);
    }

    private void swells(
            Location spot,
            String shape,
            int color,
            Display.Billboard way,
            Transformation from,
            Transformation to,
            int grows,
            int stays) {
        ItemDisplay display = world.spawn(spot, ItemDisplay.class, e -> {
            e.setPersistent(false);
            e.setItemStack(WeaponItems.shape(shape, color));
            // Some pictures get their light from this pose alone.
            e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            e.setBillboard(way);
            e.setBrightness(new Display.Brightness(15, 15));
            e.setTransformation(from);
        });
        splashes.add(new Splash(display, shape, color, clock, stays));
        later(() -> glide(display, to, grows));
    }

    static Transformation sized(double wide, double high, double deep, double yaw) {
        return new Transformation(
                new Vector3f(),
                new Quaternionf().rotateY((float) yaw),
                new Vector3f((float) wide, (float) high, (float) deep),
                new Quaternionf());
    }

    static void glide(ItemDisplay display, Transformation to, int ticks) {
        display.setInterpolationDelay(0);
        display.setInterpolationDuration(ticks);
        display.setTransformation(to);
    }

    /** Moves something in the next tick: the client has to see it where it starts. */
    final void later(Runnable move) {
        soon.add(move);
    }

    /** Moves on what was spawned in the last tick. */
    final void settle() {
        List<Runnable> due = List.copyOf(soon);
        soon.clear();
        due.forEach(Runnable::run);
    }

    private boolean fades(Splash splash) {
        int left = splash.born + splash.stays - clock;
        if (left <= 0) {
            splash.display.remove();
            return true;
        }
        // Every shape has three paler pictures of itself.
        if (left % 3 == 0 && left <= 9)
            splash.display.setItemStack(WeaponItems.shape(splash.model + "_" + (4 - left / 3), splash.color));
        return false;
    }

    static ItemStack item(String model) {
        ItemStack item = new ItemStack(Material.CARVED_PUMPKIN);
        item.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", "legendy/" + model)));
        return item;
    }

    /** One of the pictures of the attacks, always turned to whoever looks. */
    final ItemDisplay glow(Location spot, String shape, int color) {
        return world.spawn(spot, ItemDisplay.class, e -> {
            e.setPersistent(false);
            e.setItemStack(WeaponItems.shape(shape, color));
            e.setBillboard(Display.Billboard.CENTER);
            e.setBrightness(new Display.Brightness(15, 15));
        });
    }

    /** One of the pictures of the attacks, held any way. */
    final ItemDisplay paint(String shape, int color, double x, double y, double z, Transformation how) {
        return world.spawn(at(x, y, z), ItemDisplay.class, e -> {
            e.setPersistent(false);
            e.setItemStack(WeaponItems.shape(shape, color));
            e.setBrightness(new Display.Brightness(15, 15));
            e.setTransformation(how);
        });
    }

    /** One of the models of a lair, its foot {@code y} blocks over a spot of the floor. */
    final ItemDisplay prop(String model, double x, double y, double z, float yaw, float size) {
        return world.spawn(at(x, 0, z), ItemDisplay.class, e -> {
            e.setPersistent(false);
            e.setItemStack(item(model));
            e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            e.setBrightness(new Display.Brightness(15, 15));
            shape(e, 0, (float) y + size, 0, yaw, size, size, size, 0);
        });
    }

    /** The same for one that is there already; {@code x} and {@code z} from where it stands. */
    static void move(ItemDisplay display, float x, float y, float z, float yaw, float size, int blend) {
        shape(display, x, y + size, z, yaw, size, size, size, blend);
    }

    /** It never leaves a box that wide and that high over its foot: whoever looks another way does not have to draw it. */
    static ItemDisplay within(ItemDisplay display, float wide, float high) {
        display.setDisplayWidth(wide);
        display.setDisplayHeight(high);
        return display;
    }

    static void shape(
            ItemDisplay display, float x, float y, float z, float yaw, float wide, float high, float deep, int blend) {
        // An item display draws its item turned half a circle.
        Quaternionf turn = new Quaternionf().rotateY(yaw + (float) Math.PI);
        glide(
                display,
                new Transformation(new Vector3f(x, y, z), turn, new Vector3f(wide, high, deep), new Quaternionf()),
                blend);
    }

    // ---------------------------------------------------------------- the end

    /** The fight is over: only what lies on the floor fades away on its own. */
    void clear() {
        marks.values().forEach(drawn -> drawn.signs.remove());
        marks.clear();
        rings.values().forEach(wall -> wall.sheets.forEach(ItemDisplay::remove));
        rings.clear();
    }

    /** One tick after the end of the fight. */
    final void fade() {
        clock++;
        splashes.removeIf(this::fades);
    }

    /** Everybody goes: what belongs to the place itself is taken away too. */
    void leave() {}

    final void remove() {
        clear();
        leave();
        splashes.forEach(splash -> splash.display.remove());
        splashes.clear();
        soon.clear();
    }
}
