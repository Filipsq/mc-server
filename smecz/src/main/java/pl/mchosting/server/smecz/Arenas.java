package pl.mchosting.server.smecz;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.logging.Level;
import org.bukkit.Difficulty;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.MultipleFacing;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

/**
 * The world {@code smecz} with its courts in a row along x. {@code /smeczadmin zbuduj} builds them;
 * a marker file remembers that, so the world loads on the next start. Each match borrows one court.
 */
final class Arenas {

    static final String WORLD = "smecz";
    static final int COURTS = 6;
    static final int SPACING = 48;
    /** Players stand at this height (the floor blocks are one lower). */
    static final int FLOOR_Y = 64;
    /** Centre block of the volleyball hall, west of the first court. */
    static final int LOBBY_X = -144;

    private static final int HALL_BATCH = 1500;

    private static final long NOON = 6_000;

    private final JavaPlugin plugin;
    private final Path marker;
    private final boolean[] busy = new boolean[COURTS];
    private World world;
    private boolean built;
    private boolean outdated;
    private boolean building;

    Arenas(JavaPlugin plugin) {
        this.plugin = plugin;
        this.marker = plugin.getDataPath().resolve("boiska-zbudowane");
    }

    /** Runs once in {@code onEnable}. */
    void loadIfBuilt() {
        built = Files.exists(marker);
        if (built) {
            create();
            try {
                outdated = !Files.readAllLines(marker).contains("version=" + CourtPlan.VERSION);
            } catch (IOException e) {
                outdated = true;
            }
        }
    }

    /** Courts built from an older plan are built again (only blocks change; no match is running). */
    void rebuildIfOutdated(Runnable done) {
        if (built && outdated) {
            outdated = false;
            plugin.getLogger().info("Court plan changed, rebuilding the courts");
            build(() -> {
                plugin.getLogger().info("Courts rebuilt");
                done.run();
            });
        } else if (ready()) {
            done.run();
        }
    }

    World create() {
        if (world == null) {
            world = plugin.getServer().getWorld(WORLD);
        }
        if (world == null) {
            world = new WorldCreator(WORLD).generator(new VoidGenerator()).createWorld();
        }
        if (world == null) {
            throw new IllegalStateException("Could not create the world " + WORLD);
        }
        world.setDifficulty(Difficulty.PEACEFUL);
        world.setSpawnLocation(0, FLOOR_Y, 0);
        keepDay();
        for (int court = 0; court < COURTS; court++) {
            int x = court * SPACING;
            for (int cx = (x - CourtPlan.HALL_X) >> 4; cx <= (x + CourtPlan.HALL_X) >> 4; cx++) {
                for (int cz = (-CourtPlan.HALL_Z) >> 4; cz <= (CourtPlan.HALL_Z) >> 4; cz++) {
                    world.addPluginChunkTicket(cx, cz, plugin);
                }
            }
        }
        for (int cx = (LOBBY_X - LobbyPlan.HALF_WIDTH - 2) >> 4;
                cx <= (LOBBY_X + LobbyPlan.HALF_WIDTH + 2) >> 4;
                cx++) {
            for (int cz = (-LobbyPlan.HALF_LENGTH - 2) >> 4; cz <= (LobbyPlan.HALF_LENGTH + 2) >> 4; cz++) {
                world.addPluginChunkTicket(cx, cz, plugin);
            }
        }
        return world;
    }

    boolean ready() {
        return built && !outdated && !building && world != null;
    }

    boolean contains(World other) {
        return world != null && world.equals(other);
    }

    boolean building() {
        return building;
    }

    /** Build all match halls in batches, then the lobby. Publish the marker only after the last block. */
    void build(Runnable done) {
        World target = create();
        List<CourtPlan.Placement> plan = CourtPlan.blocks();
        var hall = LobbyPlan.blocks().iterator();
        building = true;
        class Builder implements Consumer<BukkitTask> {
            private int court;
            private int index;
            private int clearX = -CourtPlan.HALL_X + 1;

            @Override
            public void accept(BukkitTask task) {
                if (court < COURTS) {
                    int offset = court * SPACING;
                    // Two vertical slices per tick, including the old wool stands.
                    if (clearX < CourtPlan.HALL_X) {
                        for (int i = 0; i < 2 && clearX < CourtPlan.HALL_X; i++) {
                            clearSlice(target, offset + clearX++);
                        }
                        return;
                    }
                    int end = Math.min(plan.size(), index + HALL_BATCH);
                    while (index < end) {
                        place(target, offset, plan.get(index++));
                    }
                    if (index == plan.size()) {
                        court++;
                        index = 0;
                        clearX = -CourtPlan.HALL_X + 1;
                    }
                    return;
                }
                for (int i = 0; i < HALL_BATCH && hall.hasNext(); i++) {
                    place(target, LOBBY_X, hall.next());
                }
                if (!hall.hasNext()) {
                    task.cancel();
                    building = false;
                    markBuilt();
                    done.run();
                }
            }
        }
        plugin.getServer().getScheduler().runTaskTimer(plugin, new Builder(), 1L, 1L);
    }

    private static void clearSlice(World target, int x) {
        for (int z = -CourtPlan.WALL_Z - 1; z <= CourtPlan.WALL_Z + 1; z++) {
            for (int y = 0; y <= CourtPlan.WALL_HEIGHT; y++) {
                Block block = target.getBlockAt(x, FLOOR_Y + y, z);
                if (!block.getType().isAir()) {
                    block.setType(Material.AIR, false);
                }
            }
        }
    }

    private void place(World target, int offsetX, CourtPlan.Placement placement) {
        Material material = Material.getMaterial(placement.block());
        if (material == null) {
            plugin.getLogger().warning("Unknown block in the court plan: " + placement.block());
            return;
        }
        Block block = target.getBlockAt(offsetX + placement.x(), FLOOR_Y + placement.y(), placement.z());
        block.setType(material, false);
        // Placed without physics, panes would stand alone as thin posts; the net joins east-west.
        if (block.getBlockData() instanceof MultipleFacing pane) {
            pane.setFace(BlockFace.EAST, true);
            pane.setFace(BlockFace.WEST, true);
            block.setBlockData(pane, false);
        }
    }

    private void markBuilt() {
        built = true;
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                Files.createDirectories(marker.getParent());
                Files.writeString(marker, "courts=" + COURTS + "\nversion=" + CourtPlan.VERSION + "\n");
            } catch (IOException e) {
                plugin.getLogger().log(Level.SEVERE, "Could not write " + marker, e);
            }
        });
    }

    /** A free court, now taken, or empty if all are in use. */
    Optional<Integer> claim() {
        for (int i = 0; i < COURTS; i++) {
            if (!busy[i]) {
                busy[i] = true;
                return Optional.of(i);
            }
        }
        return Optional.empty();
    }

    void release(int court) {
        busy[court] = false;
    }

    boolean anyFree() {
        for (boolean taken : busy) {
            if (!taken) {
                return true;
            }
        }
        return false;
    }

    /** World position of a point of court {@code court}. */
    Location at(int court, Vec3 local) {
        return new Location(world, centerX(court) + local.x(), FLOOR_Y + local.y(), 0.5 + local.z());
    }

    /** World position of a point of the lobby. */
    Location lobbyAt(Vec3 local) {
        return new Location(world, LOBBY_X + 0.5 + local.x(), FLOOR_Y + local.y(), 0.5 + local.z());
    }

    /** Lobby coordinates of a world position. */
    static Vec3 lobbyLocal(Location at) {
        return new Vec3(at.getX() - LOBBY_X - 0.5, at.getY() - FLOOR_Y, at.getZ() - 0.5);
    }

    /** Court coordinates of a world position near court {@code court}. */
    static Vec3 local(int court, Location at) {
        return new Vec3(at.getX() - centerX(court), at.getY() - FLOOR_Y, at.getZ() - 0.5);
    }

    private static double centerX(int court) {
        return court * SPACING + 0.5;
    }

    void keepDay() {
        if (world != null) {
            world.setTime(NOON);
            if (world.hasStorm()) {
                world.setStorm(false);
                world.setThundering(false);
            }
        }
    }

    void release() {
        if (world != null) {
            world.removePluginChunkTickets(plugin);
        }
    }
}
