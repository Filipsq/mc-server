package pl.mchosting.server.hub;

import java.util.List;
import org.bukkit.ChunkSnapshot;
import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.plugin.Plugin;

/**
 * Makes a world look like a {@link BlockMap}, chunk by chunk: writes the blocks that differ, also
 * where there should be nothing. Neighbours are not told, so water stays where it is planned.
 */
final class MapSync {

    private static final int FIRST_CHUNK = Math.floorDiv(-BlockMap.REACH, 16);
    private static final int LAST_CHUNK = Math.floorDiv(BlockMap.REACH, 16);
    private static final int CHUNKS = LAST_CHUNK - FIRST_CHUNK + 1;

    private final World world;
    private final BlockMap map;
    private final BlockData[] blocks;
    private int next;
    private int changed;

    MapSync(Plugin plugin, World world, BlockMap map) {
        this.world = world;
        this.map = map;
        this.blocks = parse(plugin, map.blocks());
    }

    private static BlockData[] parse(Plugin plugin, List<String> names) {
        Server server = plugin.getServer();
        BlockData[] blocks = new BlockData[names.size()];
        for (int i = 0; i < blocks.length; i++) {
            try {
                blocks[i] = server.createBlockData(names.get(i));
            } catch (IllegalArgumentException e) {
                // The paints of the plan, replaced before anybody sees them, are in the list too.
                if (!names.get(i).startsWith("@")) {
                    plugin.getLogger().severe("Unknown block in the hub map: " + names.get(i));
                }
                blocks[i] = Material.AIR.createBlockData();
            }
        }
        return blocks;
    }

    boolean hasNext() {
        return next < CHUNKS * CHUNKS;
    }

    int percent() {
        return next * 100 / (CHUNKS * CHUNKS);
    }

    /** Blocks written so far. */
    int changed() {
        return changed;
    }

    /** Does the next chunk. Main thread only. */
    void next() {
        int chunkX = FIRST_CHUNK + next / CHUNKS;
        int chunkZ = FIRST_CHUNK + next % CHUNKS;
        next++;
        ChunkSnapshot present = world.getChunkAt(chunkX, chunkZ).getChunkSnapshot(false, false, false);
        for (int inX = 0; inX < 16; inX++) {
            for (int inZ = 0; inZ < 16; inZ++) {
                column(present, chunkX * 16 + inX, chunkZ * 16 + inZ, inX, inZ);
            }
        }
    }

    private void column(ChunkSnapshot present, int x, int z, int inX, int inZ) {
        if (!BlockMap.inside(x, 0, z)) {
            return;
        }
        for (int h = BlockMap.LOW; h <= BlockMap.HIGH; h++) {
            BlockData wanted = blocks[map.number(x, h, z)];
            int y = HubPlan.FLOOR_Y + h;
            boolean same = present.getBlockType(inX, y, inZ) == wanted.getMaterial()
                    && (wanted.getMaterial().isAir()
                            || present.getBlockData(inX, y, inZ).equals(wanted));
            if (!same) {
                world.getBlockAt(x, y, z).setBlockData(wanted, false);
                changed++;
            }
        }
    }
}
