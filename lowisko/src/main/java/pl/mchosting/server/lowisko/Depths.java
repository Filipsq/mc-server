package pl.mchosting.server.lowisko;

import java.util.BitSet;
import java.util.HashMap;
import java.util.Map;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;

/**
 * Where a boat can float, asked from the world once for every column and then remembered: the sea never changes, and a
 * settlement only where a house is built, see {@link #forget}.
 */
final class Depths implements Hull.Land {

    /** The boats are open above their rail; only what is lower than this over the water stops them. */
    private static final int ROOM = 3;

    private static final int WIDE = Sea.EAST - Sea.WEST;

    private final World world;
    private final BitSet known = new BitSet(WIDE * (Sea.SOUTH - Sea.NORTH));
    private final BitSet land = new BitSet(WIDE * (Sea.SOUTH - Sea.NORTH));

    /** The same for the settlements, chunk by chunk: which columns are known, and which of them are land. */
    private final Map<Long, BitSet[]> settled = new HashMap<>();

    Depths(World world) {
        this.world = world;
    }

    @Override
    public boolean at(int x, int z) {
        if (Lagoon.here(x)) {
            // No boat comes into the water between the piers: it would not get out again.
            return Lagoon.pond(x, z) || settled(x, z);
        }
        if (!Sea.inside(x, z)) {
            return false;
        }
        int place = (z - Sea.NORTH) * WIDE + x - Sea.WEST;
        if (!known.get(place)) {
            if (!world.isChunkLoaded(x >> 4, z >> 4)) {
                // Never load a chunk here. Nobody sails this fast into the unknown, and next time it is there.
                return false;
            }
            known.set(place);
            land.set(place, !floats(x, z));
        }
        return land.get(place);
    }

    private boolean settled(int x, int z) {
        BitSet[] chunk =
                settled.computeIfAbsent(chunk(x >> 4, z >> 4), key -> new BitSet[] {new BitSet(), new BitSet()});
        int place = (z & 15) * 16 + (x & 15);
        if (!chunk[0].get(place)) {
            if (!world.isChunkLoaded(x >> 4, z >> 4)) {
                return false;
            }
            chunk[0].set(place);
            chunk[1].set(place, !floats(x, z));
        }
        return chunk[1].get(place);
    }

    private static long chunk(int x, int z) {
        return (long) x << 32 | z & 0xFFFFFFFFL;
    }

    /** A house was built or taken away between these two corners. */
    void forget(int x1, int z1, int x2, int z2) {
        for (int x = Math.min(x1, x2) >> 4; x <= Math.max(x1, x2) >> 4; x++) {
            for (int z = Math.min(z1, z2) >> 4; z <= Math.max(z1, z2) >> 4; z++) {
                settled.remove(chunk(x, z));
            }
        }
    }

    private boolean floats(int x, int z) {
        Block water = world.getBlockAt(x, Sea.LEVEL, z);
        if (water.getType() != Material.WATER
                && !(water.isPassable() && !water.getType().isAir())) {
            return false;
        }
        for (int y = 1; y <= ROOM; y++) {
            if (!world.getBlockAt(x, Sea.LEVEL + y, z).isPassable()) {
                return false;
            }
        }
        return true;
    }
}
