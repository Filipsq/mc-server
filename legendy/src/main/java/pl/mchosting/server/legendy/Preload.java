package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

/** Loads rooms the party may go to next while it is still busy, off the main thread, and keeps them until it moves. */
final class Preload {
    /** Counts moves, so chunks that load late are not kept for a room the party has already left. */
    private int moves;

    private final List<Chunk> kept = new ArrayList<>();

    /** Loads the room around this middle. */
    void add(Location middle) {
        Plugin plugin = JavaPlugin.getProvidingPlugin(Preload.class);
        int move = moves, x = middle.getBlockX(), z = middle.getBlockZ();
        for (int cx = x - WildCanvas.HALF_X >> 4; cx <= x + WildCanvas.HALF_X >> 4; cx++)
            for (int cz = z - WildCanvas.HALF_Z >> 4; cz <= z + WildCanvas.HALF_Z >> 4; cz++)
                middle.getWorld().getChunkAtAsync(cx, cz).thenAccept(chunk -> {
                    // A ticket belongs to the plugin, not to one room: a second one would do nothing.
                    if (move == moves && chunk.addPluginChunkTicket(plugin)) kept.add(chunk);
                });
    }

    /** The party has moved or left: nothing is kept any more. */
    void release() {
        moves++;
        Plugin plugin = JavaPlugin.getProvidingPlugin(Preload.class);
        for (Chunk chunk : kept) chunk.removePluginChunkTicket(plugin);
        kept.clear();
    }
}
