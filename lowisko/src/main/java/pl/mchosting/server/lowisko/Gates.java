package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.joml.Matrix4f;

/**
 * The gates between the port and the settlements: two poles in the water with a banner between them. Whoever sails through one
 * is in front of the pier of their own house, or back at the port. They are displays and not blocks, because the old sea
 * must not change, and they are there only while somebody can see them.
 */
final class Gates implements Part {

    /** The gate on the sea near the port, off all places where something else happens. */
    static final double PORT_X = -62;

    static final double PORT_Z = 58;

    /** From the middle to a pole. */
    static final double HALF = 6;

    private static final double SIGHT = 170;

    /** Ticks after a passage in which the next gate lets a boat through without doing anything. */
    private static final int REST = 60;

    /**
     * One gate.
     *
     * @param east whether boats pass it to the east and west; else to the north and south
     */
    private record Gate(double x, double z, boolean east, String words) {

        /** Whether the way from one place to the next leads between the poles. */
        boolean crossed(double fromX, double fromZ, double toX, double toZ) {
            double before = east ? fromX - x : fromZ - z;
            double after = east ? toX - x : toZ - z;
            double beside = east ? toZ - z : toX - x;
            return before < 0 != after < 0 && Math.abs(beside) < HALF && Math.abs(after - before) < 5;
        }
    }

    /** Where a boat was, and when it may pass again. */
    private static final class Way {
        private double x;
        private double z;
        private int rest;
    }

    private final LowiskoPlugin game;
    private final Map<Gate, List<Entity>> standing = new HashMap<>();
    private final Map<UUID, Way> ways = new HashMap<>();
    private World world;
    private int now;

    Gates(LowiskoPlugin game) {
        this.game = game;
    }

    @Override
    public void open(World opened) {
        world = opened;
    }

    private static List<Gate> gates(double x) {
        if (!Lagoon.here(x)) {
            return List.of(new Gate(PORT_X, PORT_Z, true, "<#ffd36b><b>Osada graczy"));
        }
        int middle = Lagoon.middle(Lagoon.number(x));
        String words = "<#ffd36b><b>" + Island.PORT.label;
        return List.of(
                new Gate(middle - Lagoon.GATE, 0, true, words),
                new Gate(middle + Lagoon.GATE, 0, true, words),
                new Gate(middle, -Lagoon.GATE, false, words),
                new Gate(middle, Lagoon.GATE, false, words));
    }

    @Override
    public void tick() {
        now++;
        if (world == null || now % 20 != 0) {
            return;
        }
        List<Gate> seen = new ArrayList<>();
        for (Player player : world.getPlayers()) {
            for (Gate gate : gates(player.getX())) {
                if (Math.hypot(player.getX() - gate.x, player.getZ() - gate.z) < SIGHT
                        && world.isChunkLoaded((int) gate.x >> 4, (int) gate.z >> 4)
                        && !seen.contains(gate)) {
                    seen.add(gate);
                }
            }
        }
        standing.entrySet().removeIf(entry -> {
            boolean gone =
                    !seen.contains(entry.getKey()) || entry.getValue().stream().anyMatch(Entity::isDead);
            if (gone) {
                entry.getValue().forEach(Entity::remove);
            }
            return gone;
        });
        seen.forEach(gate -> standing.computeIfAbsent(gate, this::raise));
    }

    private List<Entity> raise(Gate gate) {
        List<Entity> things = new ArrayList<>();
        float turn = gate.east ? (float) Math.PI / 2 : 0;
        for (int side : new int[] {-1, 1}) {
            things.add(
                    piece(gate, gate.east ? 0 : side * HALF, 67.4, gate.east ? side * HALF : 0, "dom_slup", 4, turn));
        }
        things.add(piece(gate, 0, 70.1, 0, "dom_baner", 4.17f, turn));
        things.add(world.spawn(new Location(world, gate.x, 73.6, gate.z), TextDisplay.class, sign -> {
            sign.setPersistent(false);
            sign.text(Texts.text(gate.words));
            sign.setBillboard(Display.Billboard.VERTICAL);
            sign.setBrightness(new Display.Brightness(15, 15));
            sign.setBackgroundColor(Color.fromARGB(120, 7, 20, 34));
            sign.setViewRange(2.6f);
            sign.setTransformationMatrix(new Matrix4f().scale(5));
        }));
        return things;
    }

    private ItemDisplay piece(Gate gate, double x, double y, double z, String model, float size, float turn) {
        return world.spawn(new Location(world, gate.x + x, y, gate.z + z), ItemDisplay.class, piece -> {
            piece.setPersistent(false);
            piece.setItemStack(Vessel.item(game, model));
            piece.setBrightness(new Display.Brightness(13, 15));
            piece.setViewRange(3);
            piece.setDisplayWidth(14);
            piece.setDisplayHeight(14);
            piece.setTransformationMatrix(new Matrix4f().rotateY(turn).scale(size));
        });
    }

    @Override
    public void tick(Player player, Journal journal) {
        Vessel vessel = game.boats().steered(player).orElse(null);
        if (vessel == null) {
            ways.remove(player.getUniqueId());
            return;
        }
        double x = vessel.hull.x();
        double z = vessel.hull.z();
        Way way = ways.get(player.getUniqueId());
        if (way == null) {
            way = new Way();
            way.rest = now + REST;
            ways.put(player.getUniqueId(), way);
        } else if (now > way.rest) {
            for (Gate gate : gates(x)) {
                if (gate.crossed(way.x, way.z, x, z)) {
                    way.rest = now + REST * 3;
                    pass(player, vessel);
                }
            }
        }
        way.x = x;
        way.z = z;
    }

    private void pass(Player captain, Vessel vessel) {
        world.playSound(captain.getLocation(), Sound.BLOCK_BELL_USE, SoundCategory.PLAYERS, 1, 1.3f);
        world.spawnParticle(Particle.SPLASH, vessel.middle(), 60, 2, 0.5, 2, 0);
        if (Lagoon.here(vessel.hull.x())) {
            Texts.title(captain, "", "<#ffd36b>Wracasz do portu", 40);
            Isle.Dock pier = Sea.docks().stream()
                    .filter(dock -> dock.island() == Island.PORT)
                    .findFirst()
                    .orElseThrow();
            Isle.Dock port =
                    new Isle.Dock(Island.PORT, pier.x(), pier.y(), pier.z(), pier.yaw(), PORT_X + 12, PORT_Z, -90);
            UUID id = captain.getUniqueId();
            world.getChunkAtAsync((int) port.boatX() >> 4, (int) port.boatZ() >> 4)
                    .thenRun(() -> sail(id, port));
            return;
        }
        Texts.title(captain, "", "<#ffd36b>Płyniesz do osady", 40);
        game.homes()
                .plot(captain.getUniqueId())
                .ifPresent(plot -> game.homes().send(captain, plot, ready -> sail(ready.getUniqueId(), plot.dock())));
    }

    private void sail(UUID id, Isle.Dock to) {
        Player captain = game.getServer().getPlayer(id);
        if (captain != null && game.isPlaying(id)) {
            game.boats().ferry(captain, to);
        }
    }

    @Override
    public void leave(Player player) {
        ways.remove(player.getUniqueId());
    }

    @Override
    public void close() {
        standing.values().forEach(things -> things.forEach(Entity::remove));
        standing.clear();
    }
}
