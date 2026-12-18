package pl.mchosting.server.lowy;

import java.util.Iterator;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.type.Leaves;
import org.bukkit.plugin.Plugin;

/** Places the blocks of {@link MapPlan} a few thousand per tick, so the server does not freeze. */
final class MapBuilder {

    private static final int BLOCKS_PER_TICK = 4_000;
    /** Blocks looked at per tick while clearing; most of them are air already. */
    private static final int CHECKS_PER_TICK = 40_000;
    /** Margin around the map that is cleared too, so blocks of older, bigger maps go away. */
    private static final int CLEAR_MARGIN = 12;

    /** Both the initial map and later pen upgrades use permanent decorative foliage. */
    static void placeDecor(Block block, Material material) {
        if (org.bukkit.Tag.LEAVES.isTagged(material)) {
            Leaves leaves = (Leaves) material.createBlockData();
            leaves.setPersistent(true);
            block.setBlockData(leaves, false);
        } else {
            block.setType(material, false);
        }
    }

    private MapBuilder() {}

    /** Builds a copy of the map {@code offsetX} blocks east of map 0. */
    static void build(Plugin plugin, World world, int offsetX, Runnable done) {
        place(plugin, world, offsetX, MapPlan.blocks(), done);
    }

    static void upgradeSquare(Plugin plugin, World world, int offsetX, Runnable done) {
        if (world.getBlockAt(offsetX, Layout.STAND_Y - 1, -3).getType() == Material.LIME_GLAZED_TERRACOTTA) {
            place(plugin, world, offsetX, MapPlan.standWall(), done);
            return;
        }
        // Clean old fences, shops, landscaping and plots in slices before replacing the floor.
        plugin.getLogger().info("Upgrading five-plot plaza at " + offsetX);
        int[] cursor = {Layout.terrainMinX()};
        plugin.getServer()
                .getScheduler()
                .runTaskTimer(
                        plugin,
                        task -> {
                            int end = Math.min(Layout.terrainMaxX() + 1, cursor[0] + 6);
                            for (; cursor[0] < end; cursor[0]++) {
                                for (int z = Layout.terrainMinZ(); z <= Layout.PLATFORM_MAX_Z; z++) {
                                    boolean garden = PlazaGarden.covers(cursor[0], z);
                                    if (!garden && (Math.abs(cursor[0]) > 65 || z < -52)) continue;
                                    int top = Layout.STAND_Y + (garden ? 26 : 16);
                                    for (int y = Layout.STAND_Y + 1; y <= top; y++) {
                                        Block old = world.getBlockAt(offsetX + cursor[0], y, z);
                                        if (!old.getType().isAir()) {
                                            old.setType(Material.AIR, false);
                                        }
                                    }
                                }
                            }
                            if (cursor[0] > Layout.terrainMaxX()) {
                                task.cancel();
                                place(plugin, world, offsetX, MapPlan.upgradedSquare(), done);
                            }
                        },
                        1L,
                        1L);
    }

    /** Cuts the rooms of the machines into the walls of a tunnel built before they existed. */
    static void machines(Plugin plugin, World world, int offsetX, Runnable done) {
        place(plugin, world, offsetX, Machine.blocks(), done);
    }

    private static void place(
            Plugin plugin, World world, int offsetX, List<MapPlan.Placement> placements, Runnable done) {
        Iterator<MapPlan.Placement> next = placements.iterator();
        plugin.getServer()
                .getScheduler()
                .runTaskTimer(
                        plugin,
                        task -> {
                            for (int i = 0; i < BLOCKS_PER_TICK && next.hasNext(); i++) {
                                MapPlan.Placement placement = next.next();
                                Material material = Material.matchMaterial(placement.block());
                                if (material == null) {
                                    plugin.getLogger().warning("Unknown block in the map: " + placement.block());
                                    continue;
                                }
                                Block block = world.getBlockAt(placement.x() + offsetX, placement.y(), placement.z());
                                placeDecor(block, material);
                            }
                            if (!next.hasNext()) {
                                task.cancel();
                                done.run();
                            }
                        },
                        1L,
                        1L);
    }

    /**
     * Removes every block around map copy {@code offsetX}: the whole area of the map and a margin,
     * from below the fields to above the tunnel. Used before a rebuild, so nothing of an older map
     * stays behind.
     */
    static void clear(Plugin plugin, World world, int offsetX, Runnable done) {
        int[] chunks = Layout.chunkBounds();
        int minX = chunks[0] * 16 - CLEAR_MARGIN + offsetX;
        int maxX = chunks[2] * 16 + 15 + CLEAR_MARGIN + offsetX;
        int minZ = chunks[1] * 16 - CLEAR_MARGIN;
        int maxZ = chunks[3] * 16 + 15 + CLEAR_MARGIN;
        int minY = Layout.FIELD_Y - CLEAR_MARGIN;
        int maxY = Layout.TUNNEL_TOP_Y + CLEAR_MARGIN;
        int sizeX = maxX - minX + 1;
        int sizeZ = maxZ - minZ + 1;
        long total = (long) sizeX * sizeZ * (maxY - minY + 1);
        long[] next = {0};
        plugin.getServer()
                .getScheduler()
                .runTaskTimer(
                        plugin,
                        task -> {
                            for (int i = 0; i < CHECKS_PER_TICK && next[0] < total; i++, next[0]++) {
                                long index = next[0];
                                int x = minX + (int) (index % sizeX);
                                int z = minZ + (int) ((index / sizeX) % sizeZ);
                                int y = minY + (int) (index / ((long) sizeX * sizeZ));
                                Block block = world.getBlockAt(x, y, z);
                                if (!block.getType().isAir()) {
                                    block.setType(Material.AIR, false);
                                }
                            }
                            if (next[0] >= total) {
                                task.cancel();
                                done.run();
                            }
                        },
                        1L,
                        1L);
    }
}
