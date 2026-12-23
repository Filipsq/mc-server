package pl.mchosting.server.hub;

import java.util.Iterator;
import java.util.List;
import java.util.function.IntConsumer;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.Leaves;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.TextDisplay;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.joml.Vector3f;

/** Places the blocks of {@link IslandPlan} a few thousand per tick, so the server does not freeze. */
final class IslandBuilder {

    private static final int BLOCKS_PER_TICK = 4_000;
    private static final int LABEL_VIEW_RANGE = 4;

    private IslandBuilder() {}

    /**
     * Builds the map, puts the labels up, and makes the islands the hub: spawn and the Łowcy portal
     * are saved in config.yml. {@code progress} gets the share of blocks placed, 0 to 100.
     */
    static void build(Plugin plugin, World world, HubSettings settings, IntConsumer progress, Runnable done) {
        IslandPlan plan = IslandPlan.create();
        List<IslandPlan.Placement> placements = plan.blocks();
        Iterator<IslandPlan.Placement> next = placements.iterator();
        int total = placements.size();
        int[] placed = {0};
        int[] lastPercent = {-1};
        plugin.getServer()
                .getScheduler()
                .runTaskTimer(
                        plugin,
                        task -> {
                            for (int i = 0; i < BLOCKS_PER_TICK && next.hasNext(); i++, placed[0]++) {
                                place(plugin, world, next.next());
                            }
                            int percent = (int) (placed[0] * 100L / Math.max(1, total));
                            if (percent / 10 != lastPercent[0] / 10) {
                                lastPercent[0] = percent;
                                progress.accept(percent);
                            }
                            if (!next.hasNext()) {
                                task.cancel();
                                finish(world, settings, plan);
                                done.run();
                            }
                        },
                        1L,
                        1L);
    }

    private static void place(Plugin plugin, World world, IslandPlan.Placement placement) {
        if (placement.block().endsWith("]")) {
            Block block = world.getBlockAt(placement.x(), placement.y(), placement.z());
            BlockData data = plugin.getServer().createBlockData(placement.block());
            if (!block.getBlockData().equals(data)) {
                block.setBlockData(data, false);
            }
            return;
        }
        Material material = Material.matchMaterial(placement.block());
        if (material == null) {
            plugin.getLogger().warning("Unknown block in the island map: " + placement.block());
            return;
        }
        Block block = world.getBlockAt(placement.x(), placement.y(), placement.z());
        if (block.getType() != material) {
            block.setType(material, false);
        }
        // Leaves far from a log would decay and vanish; ours stay.
        if (block.getBlockData() instanceof Leaves leaves) {
            leaves.setPersistent(true);
            block.setBlockData(leaves, false);
        }
    }

    private static void finish(World world, HubSettings settings, IslandPlan plan) {
        for (Entity entity : world.getEntities()) {
            if (entity.getScoreboardTags().contains(IslandPlan.LABEL_TAG)) {
                entity.remove();
            }
        }
        spawnLabels(world, plan.labels());
        register(settings, world, plan);
    }

    private static void spawnLabels(World world, List<IslandPlan.Label> labels) {
        for (IslandPlan.Label label : labels) {
            world.spawn(new Location(world, label.x(), label.y(), label.z()), TextDisplay.class, display -> {
                display.text(HubText.text(label.text()));
                if (label.yaw() == null) {
                    display.setBillboard(Display.Billboard.CENTER);
                } else {
                    display.setBillboard(Display.Billboard.FIXED);
                    display.setRotation(label.yaw(), 0);
                }
                display.setAlignment(TextDisplay.TextAlignment.CENTER);
                display.setShadowed(true);
                display.setDefaultBackground(false);
                display.setBackgroundColor(Color.fromARGB(0x40000000));
                display.setViewRange(LABEL_VIEW_RANGE);
                display.setTransformation(scaled(display.getTransformation(), label.scale()));
                display.setPersistent(true);
                display.addScoreboardTag(IslandPlan.LABEL_TAG);
                if (!label.tag().isEmpty()) {
                    display.addScoreboardTag(label.tag());
                }
            });
        }
    }

    /**
     * Puts the portals of a built island map in step with {@link IslandPlan}: when a new game opens
     * a portal, its glass, step and labels change without building the whole map again. Only changed blocks are written. Main thread only.
     */
    static void refreshPortals(Plugin plugin, World world) {
        IslandPlan plan = IslandPlan.portalsOnly();
        for (IslandPlan.Placement placement : plan.blocks()) {
            place(plugin, world, placement);
        }
        for (IslandPlan.Placement removed : plan.removed()) {
            world.getBlockAt(removed.x(), removed.y(), removed.z()).setType(Material.AIR, false);
        }
        for (Entity entity : world.getEntities()) {
            if (entity.getScoreboardTags().contains(IslandPlan.LABEL_TAG) && nearPortal(entity.getLocation())) {
                entity.remove();
            }
        }
        spawnLabels(world, plan.labels());
    }

    private static boolean nearPortal(Location at) {
        if (at.getY() > IslandPlan.FLOOR_Y
                && at.getY() < IslandPlan.FLOOR_Y + 12
                && Math.abs(at.getX()) < 32
                && at.getZ() > -1
                && at.getZ() < 24) {
            return true;
        }
        for (int[] portal : IslandPlan.PORTALS) {
            if (Math.abs(at.getX() - (portal[0] + 0.5)) < 1
                    && Math.abs(at.getZ() - (portal[1] + 0.5)) < 1
                    && at.getY() > IslandPlan.FLOOR_Y) {
                return true;
            }
        }
        return false;
    }

    /** Saves the portal gates and the spawn of the island hub in config.yml. */
    static void register(HubSettings settings, World world, IslandPlan plan) {
        for (IslandPlan.Gate gate : plan.gates()) {
            settings.setGate(
                    gate.gameId(),
                    GateRegion.between(
                            world.getName(),
                            gate.minX(),
                            gate.minY(),
                            gate.minZ(),
                            gate.maxX(),
                            gate.maxY(),
                            gate.maxZ()));
        }
        IslandPlan.Spot spawn = IslandPlan.SPAWN;
        settings.setPoint(HubPoint.SPAWN, new Location(world, spawn.x(), spawn.y(), spawn.z(), spawn.yaw(), -12f));
    }

    private static Transformation scaled(Transformation base, float scale) {
        return new Transformation(
                base.getTranslation(), base.getLeftRotation(), new Vector3f(scale), base.getRightRotation());
    }
}
