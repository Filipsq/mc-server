package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.structure.StructureRotation;

/**
 * Builds a house on a plot, from the sea floor to the top and only a slice in every tick. What stands there already is left
 * alone. With {@code slow} it is a show: the house grows before the eyes of its owner with dust and hammering.
 */
final class Mason {

    /** Something else than what the house before had here. */
    record Brick(int x, int y, int z, String block) {}

    /** Ticks of the show. */
    static final int SHOW = 90;

    /** What turns a block of a plot into one of the world, by {@link Plot#turn}. */
    static final StructureRotation[] TURNS = {
        StructureRotation.NONE,
        StructureRotation.COUNTERCLOCKWISE_90,
        StructureRotation.CLOCKWISE_180,
        StructureRotation.CLOCKWISE_90
    };

    /** Every kind of block for every turn; main thread only. */
    private static final Map<String, BlockData> KNOWN = new HashMap<>();

    private final World world;
    private final int turn;
    private final List<Brick> bricks;
    private final boolean slow;
    private int next;
    private int ticks;

    Mason(World world, Plot plot, List<Brick> bricks, boolean slow) {
        this.world = world;
        this.turn = plot.turn();
        this.bricks = bricks;
        this.slow = slow;
    }

    /**
     * What has to change so that a house of the stage {@code to} stands on the plot, lowest first.
     *
     * @param from the stage that stands there, or -1 if nobody knows: then every place is looked at
     */
    static List<Brick> plan(Plot plot, int from, int to) {
        House after = House.of(to);
        Set<Harbour.Spot> places = new HashSet<>();
        if (from < 0) {
            for (int x = -Plot.WIDE; x <= Plot.WIDE; x++) {
                for (int z = Plot.FRONT; z <= Plot.BACK; z++) {
                    for (int y = Plot.LOW; y <= Plot.HIGH; y++) {
                        places.add(new Harbour.Spot(x, y, z));
                    }
                }
            }
        } else {
            House before = House.of(from);
            places.addAll(before.blocks().keySet());
            places.addAll(after.blocks().keySet());
            places.removeIf(spot ->
                    before.blocks().getOrDefault(spot, "").equals(after.blocks().getOrDefault(spot, "")));
        }
        Map<Long, Integer> floors = new HashMap<>();
        List<Brick> bricks = new ArrayList<>();
        for (Harbour.Spot spot : places) {
            int x = plot.x(spot.x(), spot.z());
            int z = plot.z(spot.x(), spot.z());
            int floor = floors.computeIfAbsent((long) x << 32 ^ z & 0xFFFFFFFFL, key -> Sea.floor(x, z));
            if (spot.y() > floor) {
                String block = after.blocks().get(spot);
                bricks.add(new Brick(x, spot.y(), z, block != null ? block : Lagoon.at(x, spot.y(), z)));
            }
        }
        // Within one height in no order, or it would look like a printer.
        bricks.sort(Comparator.comparingInt(Brick::y)
                .thenComparingDouble(brick -> Harbour.chance(brick.x(), brick.z(), brick.y())));
        return bricks;
    }

    /**
     * One slice.
     *
     * @param room how many places may be looked at in this tick
     * @return how many were
     */
    int tick(int room) {
        ticks++;
        int until =
                Math.min(bricks.size(), slow ? (int) Math.ceil((double) bricks.size() * ticks / SHOW) : next + room);
        int first = next;
        for (; next < until; next++) {
            lay(bricks.get(next));
        }
        if (slow && next > first) {
            show(first);
        }
        return next - first;
    }

    private void lay(Brick brick) {
        Block block = world.getBlockAt(brick.x, brick.y, brick.z);
        // The nature of a settlement is never turned, but nothing in it has a direction.
        BlockData wanted = KNOWN.computeIfAbsent(turn + brick.block, key -> {
            BlockData data = Bukkit.createBlockData(brick.block);
            data.rotate(TURNS[turn]);
            return data;
        });
        if (!block.getBlockData().equals(wanted)) {
            block.setBlockData(wanted, false);
        }
    }

    private void show(int first) {
        for (int i = 0; i < 4; i++) {
            Brick brick = bricks.get(first + (next - first - 1) * i / 4);
            if (!brick.block.equals("air") && !brick.block.startsWith("water")) {
                Location at = new Location(world, brick.x + 0.5, brick.y + 0.5, brick.z + 0.5);
                world.spawnParticle(Particle.BLOCK, at, 6, 0.4, 0.4, 0.4, 0, Bukkit.createBlockData(brick.block));
                world.spawnParticle(Particle.CLOUD, at, 1, 0.5, 0.3, 0.5, 0.01);
            }
        }
        if (ticks % 3 == 0) {
            Brick brick = bricks.get(next - 1);
            world.playSound(
                    new Location(world, brick.x, brick.y, brick.z),
                    ticks % 2 == 0 ? Sound.BLOCK_WOOD_PLACE : Sound.BLOCK_STONE_PLACE,
                    SoundCategory.BLOCKS,
                    0.8f,
                    0.8f + 0.7f * ticks / SHOW);
        }
    }

    boolean done() {
        return next >= bricks.size();
    }

    boolean slow() {
        return slow;
    }
}
