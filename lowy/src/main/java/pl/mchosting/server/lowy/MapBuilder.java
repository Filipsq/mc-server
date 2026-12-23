package pl.mchosting.server.lowy;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.Leaves;
import org.bukkit.plugin.Plugin;

/** Places the blocks of {@link MapPlan} a few thousand per tick, so the server does not freeze. */
final class MapBuilder {

    private static final int BLOCKS_PER_TICK = 4_000;
    /** And no longer than this in a tick: others play while the next copy is built. */
    private static final long NANOS_PER_TICK = 12_000_000;
    /** Blocks looked at per tick while clearing; most of them are air already. */
    private static final int CHECKS_PER_TICK = 40_000;
    /** Margin around the map that is cleared too, so blocks of older, bigger maps go away. */
    private static final int CLEAR_MARGIN = 12;
    /** Minecraft keeps one biome for every cube of this size. */
    private static final int BIOME_STEP = 4;

    private static final int BIOMES_PER_TICK = 5_000;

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
        biomes(
                plugin,
                world,
                offsetX,
                () -> plan(plugin, MapPlan::blocks, blocks -> place(plugin, world, offsetX, blocks, done)));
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

    /**
     * Gives a copy of the map the tunnel of today, if it has an older one: the old zones and the land beside them go
     * away and the new ones are built in their place. Nothing on the plaza and in the bases changes.
     */
    static void upgradeTunnel(Plugin plugin, World world, int offsetX, Runnable done) {
        MapPlan.Placement mark = MapPlan.TUNNEL_MARK;
        Material marked =
                world.getBlockAt(mark.x() + offsetX, mark.y(), mark.z()).getType();
        if (marked == Material.matchMaterial(mark.block())) {
            done.run();
            return;
        }
        plugin.getLogger().info("Building the new tunnel at " + offsetX);
        int side = LandCanvas.WALL + 3;
        int minY = Layout.FIELD_Y + LandCanvas.DEEPEST;
        int maxY = Layout.TUNNEL_TOP_Y + 2;
        int endZ = Layout.fieldsEndZ() + 1;
        Runnable build = () -> biomes(
                plugin,
                world,
                offsetX,
                () -> plan(plugin, MapPlan::upgradedTunnel, blocks -> place(plugin, world, offsetX, blocks, done)));
        // The land beside the other zones is as high as the hills and trees on it.
        int landMinY = Layout.STAND_Y - 3;
        int landMaxY = Layout.STAND_Y + 16;
        // The land beside the first zones stays, and it reaches up to the walls.
        Box first = new Box(-LandCanvas.WALL, minY, Layout.FIRST_ZONE_Z, LandCanvas.WALL, maxY, Layout.OUTSIDE_MAX_Z);
        Box others = new Box(-side, minY, Layout.OUTSIDE_MAX_Z + 1, side, maxY, endZ);
        Box west = new Box(
                Layout.terrainMinX() - 2,
                landMinY,
                Layout.OUTSIDE_MAX_Z + 1,
                -side - 1,
                landMaxY,
                Layout.terrainMaxZ() + 3);
        Box east = new Box(
                side + 1,
                landMinY,
                Layout.OUTSIDE_MAX_Z + 1,
                Layout.terrainMaxX() + 2,
                landMaxY,
                Layout.terrainMaxZ() + 3);
        Box behind = new Box(-side, landMinY, endZ + 1, side, landMaxY, Layout.terrainMaxZ() + 3);
        wipe(plugin, world, offsetX, List.of(first, others, west, east, behind).iterator(), build);
    }

    /** Works out the blocks away from the server's thread; {@code use} gets them back on it. */
    private static void plan(
            Plugin plugin, Supplier<List<MapPlan.Placement>> plan, Consumer<List<MapPlan.Placement>> use) {
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            List<MapPlan.Placement> blocks = plan.get();
            if (plugin.isEnabled()) {
                plugin.getServer().getScheduler().runTask(plugin, () -> use.accept(blocks));
            }
        });
    }

    private static void place(
            Plugin plugin, World world, int offsetX, List<MapPlan.Placement> placements, Runnable done) {
        Iterator<MapPlan.Placement> next = placements.iterator();
        Map<String, BlockData> known = new HashMap<>();
        plugin.getServer()
                .getScheduler()
                .runTaskTimer(
                        plugin,
                        task -> {
                            long until = System.nanoTime() + NANOS_PER_TICK;
                            for (int i = 0; i < BLOCKS_PER_TICK && next.hasNext() && System.nanoTime() < until; i++) {
                                MapPlan.Placement placement = next.next();
                                BlockData data =
                                        known.computeIfAbsent(placement.block(), name -> blockData(plugin, name));
                                world.getBlockAt(placement.x() + offsetX, placement.y(), placement.z())
                                        .setBlockData(data, false);
                            }
                            if (!next.hasNext()) {
                                task.cancel();
                                done.run();
                            }
                        },
                        1L,
                        1L);
    }

    /** The block of a {@link MapPlan.Placement}. A name this version of the game does not know becomes air. */
    private static BlockData blockData(Plugin plugin, String name) {
        String state = name.toLowerCase(Locale.ROOT);
        BlockData data;
        try {
            data = Bukkit.createBlockData(state);
        } catch (IllegalArgumentException e) {
            Material plain = Material.matchMaterial(LandCanvas.name(state));
            plugin.getLogger().warning("Unknown block in the map: " + name);
            data = (plain == null || !plain.isBlock() ? Material.AIR : plain).createBlockData();
        }
        if (data instanceof Leaves leaves) leaves.setPersistent(true);
        return data;
    }

    /** Gives every zone the biome of its {@link Land}: the colour of grass, water, sky and fog, and its sounds. */
    private static void biomes(Plugin plugin, World world, int offsetX, Runnable done) {
        int side = LandCanvas.WALL + 3;
        Box tunnel = new Box(
                -side,
                Layout.FIELD_Y + LandCanvas.DEEPEST,
                Layout.FIRST_ZONE_Z,
                side,
                Layout.TUNNEL_TOP_Y + BIOME_STEP,
                Layout.fieldsEndZ());
        Map<Zone, Biome> known = new HashMap<>();
        walk(
                plugin,
                tunnel,
                BIOME_STEP,
                BIOMES_PER_TICK,
                (x, y, z) -> {
                    Zone zone = Zone.values()[(z - Layout.FIRST_ZONE_Z) / Layout.ZONE_DEPTH];
                    Biome biome = known.computeIfAbsent(zone, MapBuilder::biome);
                    world.setBiome(x + offsetX, y, z, biome);
                },
                done);
    }

    private static Biome biome(Zone zone) {
        NamespacedKey key = NamespacedKey.minecraft(Lands.of(zone).biome());
        return RegistryAccess.registryAccess().getRegistry(RegistryKey.BIOME).getOrThrow(key);
    }

    /**
     * Removes every block around map copy {@code offsetX}: the whole area of the map and a margin,
     * from below the fields to above the tunnel. Used before a rebuild, so nothing of an older map
     * stays behind.
     */
    static void clear(Plugin plugin, World world, int offsetX, Runnable done) {
        int[] chunks = Layout.chunkBounds();
        Box all = new Box(
                chunks[0] * 16 - CLEAR_MARGIN,
                Layout.FIELD_Y - CLEAR_MARGIN,
                chunks[1] * 16 - CLEAR_MARGIN,
                chunks[2] * 16 + 15 + CLEAR_MARGIN,
                Layout.TUNNEL_TOP_Y + CLEAR_MARGIN,
                chunks[3] * 16 + 15 + CLEAR_MARGIN);
        wipe(plugin, world, offsetX, all, done);
    }

    /** One part after the other. */
    private static void wipe(Plugin plugin, World world, int offsetX, Iterator<Box> boxes, Runnable done) {
        if (boxes.hasNext()) {
            wipe(plugin, world, offsetX, boxes.next(), () -> wipe(plugin, world, offsetX, boxes, done));
        } else {
            done.run();
        }
    }

    private static void wipe(Plugin plugin, World world, int offsetX, Box box, Runnable done) {
        walk(
                plugin,
                box,
                1,
                CHECKS_PER_TICK,
                (x, y, z) -> {
                    Block block = world.getBlockAt(x + offsetX, y, z);
                    if (!block.getType().isAir()) {
                        block.setType(Material.AIR, false);
                    }
                },
                done);
    }

    /** A part of map 0, both corners included. */
    private record Box(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {}

    private interface Step {
        void at(int x, int y, int z);
    }

    /** Goes through a part of the map over many ticks, {@code step} blocks at a time. */
    private static void walk(Plugin plugin, Box box, int step, int perTick, Step action, Runnable done) {
        int sizeX = (box.maxX - box.minX) / step + 1;
        int sizeZ = (box.maxZ - box.minZ) / step + 1;
        long total = (long) sizeX * sizeZ * ((box.maxY - box.minY) / step + 1);
        long[] next = {0};
        plugin.getServer()
                .getScheduler()
                .runTaskTimer(
                        plugin,
                        task -> {
                            for (int i = 0; i < perTick && next[0] < total; i++, next[0]++) {
                                long index = next[0];
                                action.at(
                                        box.minX + step * (int) (index % sizeX),
                                        box.minY + step * (int) (index / ((long) sizeX * sizeZ)),
                                        box.minZ + step * (int) (index / sizeX % sizeZ));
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
