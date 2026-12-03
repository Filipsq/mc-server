package pl.mchosting.server.lowy;

import java.util.Iterator;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.plugin.Plugin;

/** Places the blocks of {@link MapPlan} a few thousand per tick, so the server does not freeze. */
final class MapBuilder {

    private static final int BLOCKS_PER_TICK = 4_000;

    private MapBuilder() {}

    /** Builds a copy of the map {@code offsetX} blocks east of map 0. */
    static void build(Plugin plugin, World world, int offsetX, Runnable done) {
        List<MapPlan.Placement> placements = MapPlan.blocks();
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
                                world.getBlockAt(placement.x() + offsetX, placement.y(), placement.z())
                                        .setType(material, false);
                            }
                            if (!next.hasNext()) {
                                task.cancel();
                                done.run();
                            }
                        },
                        1L,
                        1L);
    }
}
