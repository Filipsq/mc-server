package pl.mchosting.server.las;

import java.util.*;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.plugin.java.JavaPlugin;

final class Timber {
    private final Map<Block, Material> removed = new HashMap<>();
    private final Set<BlockDisplay> falling = new HashSet<>();

    void fell(JavaPlugin plugin, Block log) {
        Block stump = log.getWorld().getBlockAt(log.getX(), 65, log.getZ());
        if (stump.getRelative(0, 3, 0).getType() != Material.SPRUCE_LOG) return;
        var origin = stump.getLocation().add(0, 1, 0);
        var pieces = new ArrayList<BlockDisplay>();
        for (int y = 1; y <= 9; y++) {
            int radius = y >= 5 ? 2 : 0;
            for (int x = -radius; x <= radius; x++)
                for (int z = -radius; z <= radius; z++) {
                    Block block = stump.getRelative(x, y, z);
                    Material type = block.getType();
                    if (type != Material.SPRUCE_LOG && type != Material.NETHER_WART_BLOCK) continue;
                    removed.put(block, type);
                    block.setType(Material.AIR, false);
                    if (type == Material.SPRUCE_LOG) {
                        BlockDisplay piece = block.getWorld().spawn(block.getLocation(), BlockDisplay.class, e -> {
                            e.setBlock(Material.SPRUCE_LOG.createBlockData());
                            e.setPersistent(false);
                            e.setInterpolationDuration(14);
                        });
                        pieces.add(piece);
                        falling.add(piece);
                    }
                }
        }
        log.getWorld().playSound(origin, Sound.BLOCK_WOOD_BREAK, 1, 0.6f);
        plugin.getServer()
                .getScheduler()
                .runTaskLater(
                        plugin,
                        () -> {
                            for (BlockDisplay piece : pieces) {
                                if (!falling.contains(piece)) continue;
                                float height = (float) (piece.getLocation().getY() - origin.getY());
                                var transform = piece.getTransformation();
                                transform.getTranslation().set(height, -height, 0);
                                transform.getLeftRotation().rotateZ((float) (-Math.PI / 2));
                                piece.setInterpolationDelay(0);
                                piece.setTransformation(transform);
                            }
                        },
                        2L);
        plugin.getServer()
                .getScheduler()
                .runTaskLater(
                        plugin,
                        () -> {
                            for (BlockDisplay piece : pieces) if (falling.remove(piece)) piece.remove();
                        },
                        18L);
    }

    void restore() {
        falling.forEach(BlockDisplay::remove);
        falling.clear();
        removed.forEach((block, type) -> block.setType(type, false));
        removed.clear();
    }
}
