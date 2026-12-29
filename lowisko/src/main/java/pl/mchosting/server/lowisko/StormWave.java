package pl.mchosting.server.lowisko;

import io.papermc.paper.math.Position;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The wave at the end of the dream: water that only one player is told about, so for their game it is real, and whoever looks from
 * under it sees the sea from below. It rolls from east to west and leaves the water as high as it was.
 */
final class StormWave {

    static final int HIGH = 11;

    /** Blocks from its foot to its top. */
    private static final double STEEP = 7;

    /** Blocks between two pieces of the white top. */
    private static final double GAP = 1.15;

    /** One piece of the white top: how far it is behind the foot of the wave, and how high over its water. */
    private record Foam(BlockDisplay display, double z, double behind, double over) {}

    private final Plugin plugin;
    private final Player player;
    private final World world;
    private final int north;
    private final int south;
    private final int west;
    private final Map<Long, Integer> told = new HashMap<>();
    private final BlockData water = Material.WATER.createBlockData();
    private final List<Foam> foam = new ArrayList<>();

    StormWave(Plugin plugin, Player player, int west, int north, int south) {
        this.plugin = plugin;
        this.player = player;
        this.world = player.getWorld();
        this.west = west;
        this.north = north;
        this.south = south;
    }

    /** How high it stands at a place: blocks over the sea. */
    static double height(double behind, double z) {
        if (behind <= 0) {
            return 0;
        }
        double part = Math.min(1, behind / STEEP);
        double crest = HIGH - 1.5 + 1.2 * Math.sin(z * 0.21) + 0.8 * Math.sin(z * 0.53 + 1);
        return Math.pow(part, 0.7) * crest;
    }

    /**
     * @param front how far west its foot is
     * @param grown how much of its height it has, 0 to 1
     */
    void tick(double front, double grown, int ticks) {
        Map<Position, BlockData> news = new HashMap<>();
        for (int x = Math.max(west, (int) Math.floor(front)); x < front + STEEP + 3; x++) {
            for (int z = north; z <= south; z++) {
                int high = (int) Math.round(grown * height(x + 0.5 - front, z));
                long key = (long) x << 32 | z & 0xFFFFFFFFL;
                int before = told.getOrDefault(key, 0);
                for (int up = before + 1; up <= high; up++) {
                    if (world.getBlockAt(x, Sea.LEVEL + up, z).isEmpty()) {
                        news.put(Position.block(x, Sea.LEVEL + up, z), water);
                    }
                }
                if (high > before) {
                    told.put(key, high);
                }
            }
        }
        if (!news.isEmpty()) {
            player.sendMultiBlockChange(news);
        }
        if (foam.isEmpty()) {
            crest(front);
        } else if (ticks % 2 == 0) {
            for (Foam one : foam) {
                // The displays need two ticks for their way: they are sent to where the water will be.
                one.display.teleport(place(one, front - 1.5, grown, ticks));
            }
        }
        for (int z = north; z <= south; z += 4) {
            Location crest = new Location(
                    world,
                    front + STEEP * 0.5,
                    Sea.LEVEL + 1.3 + grown * height(STEEP * 0.5, z),
                    z + Math.floorMod(ticks, 4));
            player.spawnParticle(Particle.CLOUD, crest, 0, -1, 0.25, 0, 0.35, null, true);
        }
    }

    /** The white top that breaks over its front, and a little foam at its foot. */
    private void crest(double front) {
        int number = 0;
        for (double z = north; z <= south; z += GAP) {
            number++;
            double odd = Harbour.chance(number, 3, 77);
            double other = Harbour.chance(number, 9, 79);
            foam.add(foam(z, STEEP * 0.66 - odd * 1.6, 0.1 + other * 0.7, front, 1 + odd * 0.7));
            foam.add(foam(z + GAP / 2, STEEP * 0.45 - other * 1.4, 0.1 + odd * 0.4, front, 0.6 + other * 0.7));
            if (number % 2 == 0) {
                foam.add(foam(z, STEEP * 0.2 + odd, -0.1, front, 0.4 + other * 0.5));
            } else if (number % 3 == 0) {
                foam.add(foam(z, 0.4 + odd, 0.1, front, 0.6 + odd * 0.6));
            }
        }
    }

    private Foam foam(double z, double behind, double over, double front, double size) {
        Material white = Harbour.chance((int) (z * 10), 5, 78) < 0.8 ? Material.SNOW_BLOCK : Material.PACKED_ICE;
        BlockDisplay display = world.spawn(new Location(world, front, Sea.LEVEL + 1, z), BlockDisplay.class, one -> {
            one.setPersistent(false);
            one.setVisibleByDefault(false);
            one.setBlock(white.createBlockData());
            one.setBrightness(new Display.Brightness(15, 15));
            one.setViewRange(3);
            one.setTeleportDuration(3);
            float half = (float) size / 2;
            Quaternionf turn = new Quaternionf().rotateY((float) (z * 7)).rotateX((float) (z * 11));
            one.setTransformation(new Transformation(
                    turn.transform(new Vector3f(-half, -half, -half)),
                    turn,
                    new Vector3f(2 * half, 2 * half, 2 * half),
                    new Quaternionf()));
        });
        player.showEntity(plugin, display);
        return new Foam(display, z, behind, over);
    }

    private Location place(Foam one, double front, double grown, int ticks) {
        double up = Sea.LEVEL
                + 0.9
                + grown * height(one.behind, one.z)
                + one.over
                + 0.25 * Math.sin(ticks * 0.6 + one.z * 1.3);
        return new Location(world, front + one.behind, up, one.z);
    }

    void remove() {
        foam.forEach(one -> one.display.remove());
        foam.clear();
    }
}
