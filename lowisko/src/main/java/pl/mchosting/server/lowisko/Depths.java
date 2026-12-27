package pl.mchosting.server.lowisko;

import java.util.BitSet;
import java.util.HashMap;
import java.util.Map;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;

/**
 * Where a boat can float, asked from the world once for every column and then remembered: neither the sea nor the harbour of a
 * settlement ever changes.
 */
final class Depths implements Hull.Land, Hull.Sounding {

    /** The boats are open above their rail; only what is lower than this over the water stops them. */
    private static final int ROOM = 3;

    private static final int WIDE = Sea.EAST - Sea.WEST;

    private final World world;
    private final BitSet known = new BitSet(WIDE * (Sea.SOUTH - Sea.NORTH));
    private final BitSet land = new BitSet(WIDE * (Sea.SOUTH - Sea.NORTH));

    /** The same for the settlements, chunk by chunk: which columns are known, and which of them are land. */
    private final Map<Long, BitSet[]> settled = new HashMap<>();

    /** Nobody asks for more water than this. */
    static final int ENOUGH = 8;

    /** Free water under the top of the sea, one more than it is, chunk by chunk; 0 where nobody has asked. */
    private final Map<Long, byte[]> water = new HashMap<>();

    Depths(World world) {
        this.world = world;
    }

    @Override
    public boolean at(int x, int z) {
        if (Lagoon.here(x)) {
            // The water around the houses is only to look at.
            return !Lagoon.harbour(x, z) || settled(x, z);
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

    /** Blocks of free water below the top of the sea, at most {@link #ENOUGH}; none in a harbour, where nobody dives. */
    @Override
    public int under(int x, int z) {
        if (Lagoon.here(x) || !world.isChunkLoaded(x >> 4, z >> 4)) {
            return 0;
        }
        byte[] chunk = water.computeIfAbsent(chunk(x >> 4, z >> 4), key -> new byte[256]);
        int place = (z & 15) * 16 + (x & 15);
        if (chunk[place] == 0) {
            int free = 0;
            while (free < ENOUGH && world.getBlockAt(x, Sea.LEVEL - free, z).isPassable()) {
                free++;
            }
            chunk[place] = (byte) (free + 1);
        }
        return chunk[place] - 1;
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
