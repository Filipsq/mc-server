package pl.mchosting.server.hub;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * Removes the old hub "Dolina" (a valley built into the main world by a data pack): every block
 * in its box turns to air, a part of a tick at a time, so the server does not freeze.
 */
final class ValleyCleaner {

    /** The valley spans -92..92 in x and z and y 92..183; a little extra covers the edges. */
    static final int HALF_SIZE = 96;

    static final int MIN_Y = 88;
    static final int MAX_Y = 190;

    private static final int CHECKS_PER_TICK = 40_000;

    private ValleyCleaner() {}

    /** Empties the valley box in {@code world}; {@code done} runs when it is finished. */
    static void clear(Plugin plugin, World world, Location safePlace, Runnable done) {
        // Nobody may stand in what is being removed.
        for (Player player : world.getPlayers()) {
            if (Math.abs(player.getLocation().getX()) <= HALF_SIZE
                    && Math.abs(player.getLocation().getZ()) <= HALF_SIZE) {
                player.teleport(safePlace);
            }
        }
        int size = 2 * HALF_SIZE + 1;
        int height = MAX_Y - MIN_Y + 1;
        long total = (long) size * size * height;
        long[] next = {0};
        plugin.getServer()
                .getScheduler()
                .runTaskTimer(
                        plugin,
                        task -> {
                            for (int i = 0; i < CHECKS_PER_TICK && next[0] < total; i++, next[0]++) {
                                long index = next[0];
                                int x = -HALF_SIZE + (int) (index % size);
                                int z = -HALF_SIZE + (int) ((index / size) % size);
                                int y = MIN_Y + (int) (index / ((long) size * size));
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
