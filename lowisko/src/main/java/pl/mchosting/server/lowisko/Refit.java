package pl.mchosting.server.lowisko;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.persistence.PersistentDataType;

/**
 * Brings the port of a world that is finished already to what {@link Harbour} draws today. A new world for every change, see
 * {@link Sea#WORLD}, would do that, too, but the houses of the players stand in this one. Every chunk of the port remembers which look
 * it has; only what differs is changed, and nothing outside of these chunks.
 */
final class Refit implements Part {

    /** One more for every change of the port. */
    private static final int LOOK = 2;

    /** The chunks with the sellers and the square, and to the west the whole pier. */
    static final int WEST = -3;

    static final int FIRST = -1;

    static final int LAST = 1;

    /** Nothing in the port is higher. */
    private static final int TOP = Harbour.DECK + 30;

    /** Kept on every chunk of the port. */
    static final NamespacedKey KEY = new NamespacedKey("lowisko", "port_wyglad");

    private final LowiskoPlugin game;

    Refit(LowiskoPlugin game) {
        this.game = game;
    }

    @Override
    public void open(World world) {
        List<CompletableFuture<Chunk>> coming = IntStream.rangeClosed(WEST, LAST)
                .boxed()
                .flatMap(x -> IntStream.rangeClosed(FIRST, LAST).mapToObj(z -> world.getChunkAtAsync(x, z)))
                .toList();
        CompletableFuture.allOf(coming.toArray(CompletableFuture[]::new)).thenRun(() -> {
            List<Chunk> old = coming.stream()
                    .map(CompletableFuture::join)
                    .filter(this::old)
                    .toList();
            if (!old.isEmpty()) {
                old.forEach(chunk -> chunk.addPluginChunkTicket(game));
                // Drawing the sea takes a moment.
                game.getServer().getScheduler().runTaskAsynchronously(game, () -> {
                    Sea sea = new Sea();
                    game.getServer().getScheduler().runTask(game, () -> refit(sea, old));
                });
            }
        });
    }

    private boolean old(Chunk chunk) {
        return chunk.getPersistentDataContainer().getOrDefault(KEY, PersistentDataType.INTEGER, 0) < LOOK;
    }

    private void refit(Sea sea, List<Chunk> chunks) {
        int changed = 0;
        for (Chunk chunk : chunks) {
            changed += Stream.iterate(0, at -> at < 256, at -> at + 1)
                    .mapToInt(at -> column(sea, chunk, at & 15, at >> 4))
                    .sum();
            chunk.getPersistentDataContainer().set(KEY, PersistentDataType.INTEGER, LOOK);
            chunk.removePluginChunkTicket(game);
        }
        game.getLogger().info("Port: " + changed + " blocks changed");
    }

    private static int column(Sea sea, Chunk chunk, int inX, int inZ) {
        int x = chunk.getX() * 16 + inX;
        int z = chunk.getZ() * 16 + inZ;
        int changed = 0;
        for (int y = Sea.floor(x, z); y <= TOP; y++) {
            Block block = chunk.getBlock(inX, y, inZ);
            String name = sea.at(x, y, z);
            if (name.equals("air") && block.getType().isAir()) {
                continue;
            }
            BlockData wanted = Bukkit.createBlockData(name);
            if (!block.getBlockData().equals(wanted)) {
                block.setBlockData(wanted, false);
                changed++;
            }
        }
        return changed;
    }
}
