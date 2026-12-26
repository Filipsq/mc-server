package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.joml.Matrix4f;

/**
 * Shows the crew of one boat where their berth is: a column of light one sees from the gate, a frame on the water, the number with an
 * arrow above it and lights that run along the way. Nobody else sees any of it, so fifty of them do not disturb each other.
 */
final class Marks {

    private static final Display.Brightness LIGHT = new Display.Brightness(15, 15);

    /** Just above the water. */
    private static final double WATER = Vessel.WATER + 0.06;

    /** The frame is as long as the longest boat. */
    private static final double LONG = Berth.LONG - 1;

    private static final double HALF = Berth.WIDE / 2 - 0.7;

    /** Blocks between two lights on the way, and ticks until they run on. */
    private static final int GAP = 3;

    private static final int BEAT = 4;

    private static final Particle.DustOptions GREEN = new Particle.DustOptions(Color.fromRGB(0x8DFF6B), 2.2f);

    private final LowiskoPlugin game;
    private final World world;
    private final int middle;
    private final Berth berth;
    private final List<Entity> things = new ArrayList<>();
    private final Set<UUID> seen = new HashSet<>();
    private TextDisplay arrow;

    Marks(LowiskoPlugin game, World world, int middle, Berth berth) {
        this.game = game;
        this.world = world;
        this.middle = middle;
        this.berth = berth;
    }

    /** @param way the corners that are left, or nothing if there is no way to show */
    void tick(int now, List<Player> crew, Location boat, List<double[]> way) {
        if (things.isEmpty() || things.stream().anyMatch(Entity::isDead)) {
            remove();
            Location at = place(LONG / 2, 0);
            if (!world.isChunkLoaded(at.getBlockX() >> 4, at.getBlockZ() >> 4)) {
                return;
            }
            build(at);
        }
        for (Player player : crew) {
            if (seen.add(player.getUniqueId())) {
                things.forEach(thing -> player.showEntity(game, thing));
            }
        }
        if (now % 20 == 0) {
            arrow.setInterpolationDelay(0);
            arrow.setTransformationMatrix(hanging(now % 40 == 0 ? 0 : 1.1f));
        }
        if (now % BEAT == 0) {
            lights(now / BEAT, crew, boat, way);
        }
    }

    /** A place on the water of the berth: blocks from the quay and to the side. */
    private Location place(double out, double side) {
        return new Location(
                world,
                middle + berth.x() + berth.outX() * out + berth.outZ() * side,
                WATER,
                berth.z() + berth.outZ() * out + berth.outX() * side);
    }

    private void build(Location at) {
        add(column(at, Material.LIME_STAINED_GLASS));
        for (int side : new int[] {-1, 1}) {
            add(bar(place(LONG / 2, side * HALF), LONG, berth.outX() != 0));
            add(bar(place(side < 0 ? 0.4 : LONG, 0), HALF * 2, berth.outX() == 0));
        }
        add(text(
                at.clone().add(0, 8.4, 0),
                "<#8dff6b><b>" + berth.label(),
                sign -> sign.setTransformationMatrix(new Matrix4f().scale(11))));
        arrow = text(at.clone().add(0, 4.2, 0), "<#8dff6b><b>⬇", sign -> {
            sign.setTransformationMatrix(hanging(0));
            sign.setInterpolationDuration(20);
        });
        add(arrow);
    }

    /** One side of the frame, along x or along z. */
    private static BlockDisplay bar(Location at, double length, boolean alongX) {
        float side = (float) length;
        return block(at, Material.LIME_CONCRETE, alongX ? side : 0.22f, 0.05f, alongX ? 0.22f : side);
    }

    private static Matrix4f hanging(float up) {
        return new Matrix4f().translate(0, up, 0).scale(12);
    }

    private void add(Entity thing) {
        things.add(thing);
    }

    /** A column of light that nobody sees until it is shown to them. */
    static BlockDisplay column(Location at, Material glass) {
        return block(at, glass, 0.9f, 60, 0.9f);
    }

    private static BlockDisplay block(Location at, Material material, float x, float y, float z) {
        return at.getWorld().spawn(at, BlockDisplay.class, thing -> {
            hidden(thing);
            thing.setBlock(material.createBlockData());
            thing.setTransformationMatrix(
                    new Matrix4f().translate(-x / 2, 0, -z / 2).scale(x, y, z));
        });
    }

    private TextDisplay text(Location at, String words, Consumer<TextDisplay> more) {
        return world.spawn(at, TextDisplay.class, sign -> {
            hidden(sign);
            sign.text(Texts.text(words));
            sign.setBillboard(Display.Billboard.CENTER);
            sign.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            sign.setSeeThrough(true);
            more.accept(sign);
        });
    }

    /** For nobody but those it is shown to. */
    private static void hidden(Display thing) {
        thing.setPersistent(false);
        thing.setVisibleByDefault(false);
        thing.setBrightness(LIGHT);
        thing.setViewRange(4);
    }

    /** Lights on the water that run from the boat to the berth. */
    private static void lights(int step, List<Player> crew, Location boat, List<double[]> way) {
        double x = boat.getX();
        double z = boat.getZ();
        int middle = Lagoon.middle(Lagoon.number(x));
        // Each beat a block farther; after as many as there are between two of them the row looks as before.
        double next = 5 + step % GAP;
        for (double[] corner : way) {
            double toX = corner[0] + middle - x;
            double toZ = corner[1] - z;
            double far = Math.hypot(toX, toZ);
            for (; next < far; next += GAP) {
                Location at = new Location(boat.getWorld(), x + toX / far * next, WATER + 0.25, z + toZ / far * next);
                for (Player player : crew) {
                    player.spawnParticle(Particle.DUST, at, 1, 0, 0, 0, 0, GREEN, true);
                }
            }
            next -= far;
            x = corner[0] + middle;
            z = corner[1];
        }
    }

    void remove() {
        things.forEach(Entity::remove);
        things.clear();
        seen.clear();
        arrow = null;
    }
}
