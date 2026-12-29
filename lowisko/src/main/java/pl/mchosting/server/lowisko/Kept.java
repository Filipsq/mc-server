package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Chunk;
import org.bukkit.World;

/**
 * Land that stays in the memory because somebody needs it. Several may need the same chunk, and it goes when the last of them lets
 * it go.
 *
 * <p>Whoever is taken far away holds the land there themselves, but only a few ticks later. In between it would go once more, and with
 * it everything the server knows about the things on it: above all whose clicks go past a boat.
 */
final class Kept implements Part {

    /** Ticks in which whoever comes to a place holds the land there themselves. */
    private static final int MOMENT = 100;

    /** A chunk that is kept until a tick. */
    private record Loan(int x, int z, int until) {}

    private final LowiskoPlugin game;
    private final Map<Long, Integer> holders = new HashMap<>();
    private final List<Loan> loans = new ArrayList<>();
    private World world;
    private int now;

    Kept(LowiskoPlugin game) {
        this.game = game;
    }

    @Override
    public void open(World opened) {
        world = opened;
    }

    /**
     * Loads the land around a place, does something there and keeps it long enough for whoever comes with that.
     *
     * @param blocks how far around the place at least
     */
    void around(double x, double z, int blocks, Runnable then) {
        int west = (int) Math.floor(x) - blocks >> 4;
        int north = (int) Math.floor(z) - blocks >> 4;
        int east = (int) Math.floor(x) + blocks >> 4;
        int south = (int) Math.floor(z) + blocks >> 4;
        world.getChunksAtAsync(west, north, east, south, true, () -> {
            for (int chunkX = west; chunkX <= east; chunkX++) {
                for (int chunkZ = north; chunkZ <= south; chunkZ++) {
                    hold(chunkX, chunkZ);
                    loans.add(new Loan(chunkX, chunkZ, now + MOMENT));
                }
            }
            then.run();
        });
    }

    /** Keeps a chunk that is loaded already, until {@link #release}. */
    void hold(int chunkX, int chunkZ) {
        if (holders.merge(Chunk.getChunkKey(chunkX, chunkZ), 1, Integer::sum) == 1) {
            world.addPluginChunkTicket(chunkX, chunkZ, game);
        }
    }

    void release(int chunkX, int chunkZ) {
        if (holders.computeIfPresent(Chunk.getChunkKey(chunkX, chunkZ), (key, count) -> count == 1 ? null : count - 1)
                == null) {
            world.removePluginChunkTicket(chunkX, chunkZ, game);
        }
    }

    @Override
    public void tick() {
        now++;
        loans.removeIf(loan -> {
            if (now < loan.until) {
                return false;
            }
            release(loan.x, loan.z);
            return true;
        });
    }

    @Override
    public void close() {
        loans.clear();
        holders.clear();
        if (world != null) {
            world.removePluginChunkTickets(game);
        }
    }
}
