package pl.mchosting.server.lowy;

import io.papermc.paper.math.Position;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Waterlogged;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/**
 * The plants around a catch and before the camera are gone while the hunter watches the roll: tall grass
 * right before the eyes would hide half of the picture. Only this hunter sees it, the world stays as it is.
 */
final class Clearing {
    /** Lower things, such as petals and thin snow, hide nothing and stay. */
    private static final double FLAT = .3;

    /** Blocks below and above the feet of the catch where plants are looked for. */
    private static final int DOWN = 2;

    private static final int UP = 5;

    /** Half the width of the open way next to the camera, and how far it goes on behind it. */
    private static final double AT_CAMERA = 2;

    private static final double BEHIND = 1.5;

    /** Only so many plants fall apart into bits, the others are just gone. */
    private static final int MOST_BITS = 16;

    /** Without them there would be a hole in the water or in the ground. */
    private static final Set<Material> KEPT = Set.of(
            Material.KELP,
            Material.KELP_PLANT,
            Material.SEAGRASS,
            Material.TALL_SEAGRASS,
            Material.POWDER_SNOW,
            Material.BUBBLE_COLUMN);

    private final Player player;
    private final Map<Position, BlockData> plants = new HashMap<>();

    Clearing(Player player) {
        this.player = player;
    }

    /** Opens the ring around the catch, {@code ring} blocks wide to each side, and the way to the camera. */
    void open(Location feet, Location camera, double ring) {
        Vector way = camera.toVector().subtract(feet.toVector());
        double reach = Math.max(ring, Math.hypot(way.getX(), way.getZ()) + BEHIND + AT_CAMERA);
        open(feet, reach, (x, z) -> before(x, z, way.getX(), way.getZ(), ring));
    }

    /** Opens the whole circle, for a camera that goes around the catch. */
    void openAround(Location feet, Location camera) {
        Vector way = camera.toVector().subtract(feet.toVector());
        double reach = Math.hypot(way.getX(), way.getZ()) + BEHIND;
        open(feet, reach, (x, z) -> Math.hypot(x, z) <= reach);
    }

    /** True for a place, seen from the catch, in the ring around it or between it and the camera. */
    static boolean before(double x, double z, double cameraX, double cameraZ, double ring) {
        if (Math.hypot(x, z) <= ring) return true;
        double length = Math.hypot(cameraX, cameraZ);
        if (length < 1e-6) return false;
        double along = (x * cameraX + z * cameraZ) / length;
        double aside = Math.abs(x * cameraZ - z * cameraX) / length;
        if (along < 0 || along > length + BEHIND) return false;
        return aside <= ring + (AT_CAMERA - ring) * Math.min(1, along / length);
    }

    private interface Area {
        boolean has(double x, double z);
    }

    private void open(Location feet, double reach, Area area) {
        Map<Position, BlockData> gone = new HashMap<>();
        BlockData air = Material.AIR.createBlockData();
        Block middle = feet.getBlock();
        int far = (int) Math.ceil(reach);
        for (int x = -far; x <= far; x++) {
            for (int z = -far; z <= far; z++) {
                if (!area.has(middle.getX() + x + .5 - feet.getX(), middle.getZ() + z + .5 - feet.getZ())) continue;
                for (int y = -DOWN; y <= UP; y++) {
                    Block block = middle.getRelative(x, y, z);
                    if (!hides(block)) continue;
                    Position at = Position.block(block.getLocation());
                    if (plants.putIfAbsent(at, block.getBlockData()) != null) continue;
                    gone.put(at, air);
                    if (plants.size() <= MOST_BITS) bits(block);
                }
            }
        }
        if (!gone.isEmpty()) player.sendMultiBlockChange(gone);
    }

    private void bits(Block block) {
        Location at = block.getLocation().add(.5, .5, .5);
        player.spawnParticle(Particle.BLOCK, at, 4, .25, .25, .25, 0, block.getBlockData());
    }

    private static boolean hides(Block block) {
        if (block.isEmpty() || block.isLiquid() || !block.isPassable()) return false;
        Material type = block.getType();
        // The client would lose what is written on a sign or painted on a banner.
        if (KEPT.contains(type) || Tag.ALL_SIGNS.isTagged(type) || Tag.BANNERS.isTagged(type)) return false;
        BlockData data = block.getBlockData();
        if (data.getLightEmission() > 0 || data instanceof Waterlogged wet && wet.isWaterlogged()) return false;
        return block.getBoundingBox().getHeight() > FLAT;
    }

    /** All the plants are back. Safe to call twice. */
    void close() {
        if (!plants.isEmpty() && player.isOnline()) player.sendMultiBlockChange(plants);
        plants.clear();
    }
}
