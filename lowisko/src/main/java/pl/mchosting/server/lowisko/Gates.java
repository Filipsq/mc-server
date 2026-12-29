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
 * The gates between the port and the settlements: a banner over the water, near the port between two poles and in a settlement between
 * the towers of its harbour. Whoever sails through one is in the harbour of the settlement where they live, or back at the port. They
 * are displays and not blocks, because the old sea must not change, and they are there only while somebody can see them.
 */
final class Gates implements Part {

    /** The gate on the sea near the port, off all places where something else happens. */
    static final double PORT_X = -62;

    static final double PORT_Z = 58;

    /**
     * Where boats from a settlement come out: on the side of the gate where all the other islands lie, with open water before the
     * bow for a very long way. On the other side there is only the end of the map.
     */
    static final double OUT_X = PORT_X - 22;

    static final float OUT_YAW = 100;

    /** From the middle to a pole. */
    static final double HALF = 6;

    /** From the middle of the canal to its walls. */
    private static final double CANAL = Marina.CANAL + 0.5;

    private static final double SIGHT = 170;

    /** Ticks after a passage in which the next gate lets a boat through without doing anything. */
    private static final int REST = 60;

    /**
     * One gate.
     *
     * @param east whether boats pass it to the east and west; else to the north and south
     * @param half from its middle to both sides
     */
    private record Gate(double x, double z, boolean east, double half, String words) {

        /** Whether the way from one place to the next leads between the poles. */
        boolean crossed(double fromX, double fromZ, double toX, double toZ) {
            double before = east ? fromX - x : fromZ - z;
            double after = east ? toX - x : toZ - z;
            double beside = east ? toZ - z : toX - x;
            return before < 0 != after < 0 && Math.abs(beside) < half && Math.abs(after - before) < 5;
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

    /** The one gate that a boat at this place can go through. */
    private static Gate gate(double x) {
        if (!Lagoon.here(x)) {
            return new Gate(PORT_X, PORT_Z, true, HALF, "<#ffd36b><b>Osada graczy");
        }
        double[] at = Lagoon.gate(x);
        return new Gate(at[0], at[1], false, CANAL, "<#ffd36b><b>" + Island.PORT.label);
    }

    @Override
    public void tick() {
        now++;
        if (world == null || now % 20 != 0) {
            return;
        }
        List<Gate> seen = new ArrayList<>();
        for (Player player : world.getPlayers()) {
            Gate gate = gate(player.getX());
            if (Math.hypot(player.getX() - gate.x, player.getZ() - gate.z) < SIGHT
                    && world.isChunkLoaded((int) gate.x >> 4, (int) gate.z >> 4)
                    && !seen.contains(gate)) {
                seen.add(gate);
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
        if (gate.east) {
            for (int side : new int[] {-1, 1}) {
                things.add(piece(gate, 67.4, side * gate.half, "dom_slup", 4, turn));
            }
        }
        things.add(piece(gate, gate.east ? 70.1 : 72.4, 0, "dom_baner", (float) (4.17 * gate.half / HALF), turn));
        things.add(
                world.spawn(new Location(world, gate.x, gate.east ? 73.6 : 76.6, gate.z), TextDisplay.class, sign -> {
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

    private ItemDisplay piece(Gate gate, double y, double side, String model, float size, float turn) {
        Location at = new Location(world, gate.x + (gate.east ? 0 : side), y, gate.z + (gate.east ? side : 0));
        return world.spawn(at, ItemDisplay.class, piece -> {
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
            // No rest for who has just come aboard: whoever lies right before the gate must not slip through it.
            way = new Way();
            ways.put(player.getUniqueId(), way);
        } else if (now > way.rest && gate(x).crossed(way.x, way.z, x, z)) {
            way.rest = now + REST;
            pass(player, vessel);
        }
        way.x = x;
        way.z = z;
    }

    private void pass(Player captain, Vessel vessel) {
        world.playSound(captain.getLocation(), Sound.BLOCK_BELL_USE, SoundCategory.PLAYERS, 1, 1.3f);
        world.spawnParticle(Particle.SPLASH, vessel.middle(), 60, 2, 0.5, 2, 0);
        if (Lagoon.here(vessel.hull.x())) {
            game.cheers().word(captain, "", "<#ffd36b>Wypływasz na morze koło Portu", 40);
            Isle.Dock pier = Sea.docks().stream()
                    .filter(dock -> dock.island() == Island.PORT)
                    .findFirst()
                    .orElseThrow();
            Isle.Dock port =
                    new Isle.Dock(Island.PORT, pier.x(), pier.y(), pier.z(), pier.yaw(), OUT_X, PORT_Z, OUT_YAW);
            sail(captain.getUniqueId(), port);
            return;
        }
        game.cheers().word(captain, "", "<#ffd36b>Płyniesz do osady", 40);
        // Everybody comes to the settlement where they have a house, and it stands before they are there.
        game.homes()
                .plot(captain.getUniqueId())
                .ifPresent(plot -> game.homes()
                        .send(captain, plot, ready -> sail(ready.getUniqueId(), harbour(plot.settlement()))));
    }

    /** Where boats come into the harbour of a settlement; whoever cannot stay in one stands on the bridge over the canal. */
    private static Isle.Dock harbour(int settlement) {
        double x = Lagoon.middle(settlement) + Marina.START_X;
        return new Isle.Dock(Island.PORT, x, Harbour.DECK + 4, Lagoon.STREET + 0.5, 180, x, Marina.START_Z, 180);
    }

    /** As soon as the land around that place is there. */
    private void sail(UUID id, Isle.Dock to) {
        game.kept().around(to.boatX(), to.boatZ(), 16, () -> arrive(id, to));
    }

    private void arrive(UUID id, Isle.Dock to) {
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
