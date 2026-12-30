package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.joml.Matrix4f;

/**
 * The line a few boat lengths before a berth in a settlement, a banner between two poles: whoever sails through is on the sea. Behind
 * a house it stands for everybody as long as the boat of its owner is there. In the harbour, where the berths lie side by side, only
 * the crew that is about to sail sees the one of its boat.
 */
final class Lanes implements Part {

    /** Ticks between two looks at which boats are there. */
    private static final int LOOK = 10;

    /** From the middle to a pole and to the board that hangs from it, for whoever has a sail before their eyes. */
    private static final double HALF = 4.3;

    private static final double BESIDE = 6.9;

    /** How big the poles, the banner and the boards are. */
    private static final float POLE = 3;

    private static final float BANNER = 3;

    private static final float BOARD = 2;

    /** Their middles over the water. */
    private static final double POLES = 3.6;

    private static final double HANGS = 6;

    private static final double BOARDS = 2.6;

    /** One of them. */
    private record Line(int settlement, Berth berth) {}

    /** What stands there, and who of the crew sees it. */
    private static final class Arch {
        private final List<Entity> things;
        private final Set<UUID> seen = new HashSet<>();

        private Arch(List<Entity> things) {
            this.things = things;
        }
    }

    private final LowiskoPlugin game;
    private final Map<Line, Arch> standing = new HashMap<>();
    private World world;
    private int now;

    Lanes(LowiskoPlugin game) {
        this.game = game;
    }

    @Override
    public void open(World opened) {
        world = opened;
    }

    @Override
    public void tick() {
        if (world == null || ++now % LOOK != 0) {
            return;
        }
        Map<Line, List<Player>> wanted = new HashMap<>();
        for (Vessel vessel : game.boats().afloat()) {
            game.boats().berth(vessel).ifPresent(berth -> {
                Line line = new Line(Lagoon.number(vessel.hull.x()), berth);
                List<Player> crew = vessel.crew();
                Location at = middle(line, Vessel.WATER);
                if ((Marina.behind(berth) || !crew.isEmpty())
                        && world.isChunkLoaded(at.getBlockX() >> 4, at.getBlockZ() >> 4)) {
                    wanted.put(line, crew);
                }
            });
        }
        standing.entrySet().removeIf(entry -> {
            boolean gone = !wanted.containsKey(entry.getKey())
                    || entry.getValue().things.stream().anyMatch(Entity::isDead);
            if (gone) {
                entry.getValue().things.forEach(Entity::remove);
            }
            return gone;
        });
        wanted.forEach((line, crew) -> {
            Arch arch = standing.computeIfAbsent(line, key -> new Arch(raise(key)));
            if (!Marina.behind(line.berth)) {
                for (Player player : crew) {
                    if (arch.seen.add(player.getUniqueId())) {
                        arch.things.forEach(thing -> player.showEntity(game, thing));
                    }
                }
            }
        });
    }

    private Location middle(Line line, double y) {
        double[] at = line.berth.at(Berth.LINE);
        return new Location(world, Lagoon.middle(line.settlement) + at[0], y, at[1]);
    }

    private List<Entity> raise(Line line) {
        List<Entity> things = new ArrayList<>();
        Location at = middle(line, Vessel.WATER);
        for (int side : new int[] {-1, 1}) {
            things.add(piece(line, beside(line, at, side * HALF, POLES), "dom_slup", POLE));
            things.add(piece(line, beside(line, at, side * BESIDE, BOARDS), "dom_tablica", BOARD));
        }
        things.add(piece(line, at.add(0, HANGS, 0), "dom_baner", BANNER));
        return things;
    }

    private static Location beside(Line line, Location middle, double aside, double high) {
        return middle.clone().add(line.berth.outZ() * aside, high, line.berth.outX() * aside);
    }

    private ItemDisplay piece(Line line, Location at, String model, float size) {
        return world.spawn(at, ItemDisplay.class, piece -> {
            piece.setPersistent(false);
            piece.setVisibleByDefault(Marina.behind(line.berth));
            piece.setItemStack(Vessel.item(game, model));
            piece.setBrightness(new Display.Brightness(13, 15));
            piece.setViewRange(2);
            piece.setDisplayWidth(10);
            piece.setDisplayHeight(10);
            piece.setTransformationMatrix(new Matrix4f()
                    .rotateY((float) Math.toRadians(-line.berth.yaw()))
                    .scale(size));
        });
    }

    @Override
    public void close() {
        standing.values().forEach(arch -> arch.things.forEach(Entity::remove));
        standing.clear();
    }
}
