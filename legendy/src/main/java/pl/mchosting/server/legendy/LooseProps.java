package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Props of a {@link Lair} where things come loose: they fly about, lie there for a while and shrink away. */
abstract class LooseProps extends DuelProps {
    private final List<Flight> flights = new ArrayList<>();
    private final List<ItemDisplay> stars = new ArrayList<>();
    /** What shrinks away, and the tick in which it begins to; what is as good as gone, and when it is taken away. */
    final Map<ItemDisplay, Integer> lying = new IdentityHashMap<>(), leaving = new IdentityHashMap<>();

    /** @param middle the middle of the arena, on the floor */
    LooseProps(Location middle, DuelFight<?> fight) {
        super(middle, fight);
    }

    /** One tick for all of it; that goes on also when the boss has fallen. */
    final void flies() {
        List<Flight> down = flights.stream().filter(Flight::over).toList();
        flights.removeAll(down);
        down.forEach(Flight::lands);
        lying.entrySet().removeIf(entry -> {
            if (clock < entry.getValue()) return false;
            shrinks(entry.getKey());
            return true;
        });
        leaving.entrySet().removeIf(entry -> {
            if (clock < entry.getValue()) return false;
            entry.getKey().remove();
            return true;
        });
    }

    // ---------------------------------------------------------------- models that are held any way

    static double some(double most) {
        return most * (2 * Math.random() - 1);
    }

    /** How a model is held; {@code turn} is the way it is turned seen from the way it was drawn. */
    static Transformation held(Vector3f at, Quaternionf turn, float size) {
        return held(at, turn, new Vector3f(size));
    }

    /** The same for one that is not as wide as it is high or long. */
    static Transformation held(Vector3f at, Quaternionf turn, Vector3f size) {
        // An item display draws its item turned half a circle.
        return new Transformation(at, new Quaternionf(turn).rotateY((float) Math.PI), size, new Quaternionf());
    }

    static Quaternionf facing(double yaw) {
        return new Quaternionf().rotateY((float) yaw);
    }

    final ItemDisplay model(String name, Transformation first) {
        return model(name, middle, first);
    }

    final ItemDisplay model(String name, Location foot, Transformation first) {
        return world.spawn(foot, ItemDisplay.class, e -> {
            e.setPersistent(false);
            e.setItemStack(item(name));
            e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            e.setBrightness(new Display.Brightness(15, 15));
            e.setTransformation(first);
        });
    }

    /** It becomes smaller until nothing is left of it. */
    final void shrinks(ItemDisplay display) {
        Transformation was = display.getTransformation();
        glide(
                display,
                new Transformation(
                        was.getTranslation().sub(0, .4f, 0),
                        was.getLeftRotation(),
                        was.getScale().mul(.02f),
                        was.getRightRotation()),
                9);
        leaving.put(display, clock + 10);
    }

    /** Splinters of the ground, of wood or of rock. */
    final void rubble(double x, double y, double z, Material what, int count, double wide) {
        world.spawnParticle(Particle.BLOCK, at(x, y, z), count, wide, wide * .35, wide, what.createBlockData());
    }

    /** Something that flies in an arc and lies there for a while. */
    final class Flight {
        private static final int STEP = 2;

        private final String model;
        private final Vector3f from, to;
        private final int born = clock, ends;
        private final float size, arc;
        private final Vector3f axis = new Vector3f((float) some(1), .3f, (float) some(1)).normalize();
        /** How it is held when it comes down, and how far it turns in a tick on its way there. */
        private Quaternionf last = new Quaternionf();

        private float spin;
        private int stays;
        private Runnable then = () -> {};
        private ItemDisplay body;

        /** @param arc how high it flies over the straight line */
        Flight(String model, float size, Vector3f from, Vector3f to, int ticks, double arc) {
            this.model = model;
            this.size = size;
            this.from = from;
            this.to = to;
            this.arc = (float) arc;
            ends = clock + ticks;
        }

        Flight turned(Quaternionf last, double spin) {
            this.last = last;
            this.spin = (float) spin;
            return this;
        }

        /** It stays there for so many ticks before it shrinks away. */
        Flight stays(int ticks) {
            stays = ticks;
            return this;
        }

        Flight then(Runnable then) {
            this.then = then;
            return this;
        }

        void flies() {
            body = model(model, where(clock));
            flights.add(this);
        }

        private Transformation where(int now) {
            float k = Math.clamp((now - born) / (float) (ends - born), 0, 1);
            Vector3f at = new Vector3f(from).lerp(to, k).add(0, 4 * arc * k * (1 - k), 0);
            return held(
                    at, new Quaternionf().rotateAxis(spin * (now - ends), axis).mul(last), size);
        }

        private boolean over() {
            if (clock < ends && (clock - born) % STEP == 1) glide(body, where(Math.min(ends, clock + STEP)), STEP);
            return clock >= ends;
        }

        private void lands() {
            if (stays > 0) lying.put(body, clock + stays);
            else body.remove();
            then.run();
        }
    }

    // ---------------------------------------------------------------- stars

    /** Stars go round his head as long as he does not know where he is. */
    final void stars(boolean dazed, Vector3f brow) {
        stars(dazed, brow, 1.7);
    }

    /** The same for a head that is so wide. */
    final void stars(boolean dazed, Vector3f brow, double wide) {
        if (!dazed) {
            stars.forEach(ItemDisplay::remove);
            stars.clear();
            return;
        }
        if (stars.isEmpty())
            for (int i = 0; i < 5; i++) {
                ItemDisplay star = glow(star(i, brow, wide), "star", 0xffe45c);
                double size = .4 + .13 * wide;
                star.setTransformation(sized(size, size, size, 0));
                star.setTeleportDuration(3);
                stars.add(star);
            }
        if (clock % 2 == 0) for (int i = 0; i < stars.size(); i++) stars.get(i).teleport(star(i, brow, wide));
    }

    private Location star(int i, Vector3f brow, double wide) {
        double angle = clock * .13 + i * 2 * Math.PI / 5;
        return at(
                brow.x + wide * Math.sin(angle),
                brow.y + .22 * Math.sin(2 * angle + clock * .05),
                brow.z + wide * Math.cos(angle));
    }

    // ---------------------------------------------------------------- the end

    @Override
    void clear() {
        super.clear();
        stars(false, null);
        flights.forEach(flight -> flight.body.remove());
        flights.clear();
    }

    @Override
    void leave() {
        lying.keySet().forEach(ItemDisplay::remove);
        leaving.keySet().forEach(ItemDisplay::remove);
    }
}
