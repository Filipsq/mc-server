package pl.mchosting.server.legendy;

import io.papermc.paper.math.Position;
import java.util.HashMap;
import java.util.Map;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;

/**
 * The floor of the glade as everybody sees it: where {@link Mold} covers it, the games of those who are here show another
 * one, and in the end flowers. The world itself stays as it is.
 */
final class Carpet {
    /** Ticks after which everything is sent once more, for whoever has loaded this part of the world again. */
    private static final int AGAIN = 40;

    private static final double SIGHT = 56;
    /** On how much of the mold something grows, and how many blocks of the glade have a flower in the end. */
    private static final double SHOOTS = .24, FLOWERS = .3;

    private static final BlockData MOLD = Material.CRIMSON_NYLIUM.createBlockData(),
            ROOTS = Material.CRIMSON_ROOTS.createBlockData(),
            FUNGUS = Material.CRIMSON_FUNGUS.createBlockData(),
            MOSS = Material.MOSS_BLOCK.createBlockData();
    private static final Material[] KINDS = {
        Material.PINK_TULIP,
        Material.OXEYE_DAISY,
        Material.ALLIUM,
        Material.LILY_OF_THE_VALLEY,
        Material.BLUE_ORCHID,
        Material.AZURE_BLUET,
        Material.ORANGE_TULIP,
        Material.CORNFLOWER
    };

    private final Location middle;
    private final Mold mold;
    private final Block[] floor = new Block[Mold.SIDE * Mold.SIDE];
    /** What is shown over the floor now, and what grows on it; null where everything is as it is in the world. */
    private final BlockData[] ground = new BlockData[floor.length], plants = new BlockData[floor.length];
    /** How far from the middle of the glade the flowers have come. */
    private double blooms;

    /** @param middle the middle of the glade, on the floor */
    Carpet(Location middle, Mold mold) {
        this.middle = middle.clone();
        this.mold = mold;
        for (int i = 0; i < floor.length; i++)
            floor[i] = middle.clone().add(Mold.x(i), -1, Mold.z(i)).getBlock();
    }

    /** Looks where the mold has come to by now. */
    void step(int clock) {
        Map<Position, BlockData> changes = new HashMap<>();
        boolean again = clock % AGAIN == 0;
        for (int i = 0; i < floor.length; i++) {
            boolean covers = mold.covers(i);
            if (covers == (ground[i] != null) && !(again && covers)) continue;
            double kind = Mold.ragged(i);
            lays(changes, i, covers ? MOLD : null, !covers || kind > SHOOTS ? null : kind < .04 ? FUNGUS : ROOTS);
        }
        send(changes);
    }

    /** All the mold is gone, and flowers come up from the middle to so far away from it. */
    void blooms(double far) {
        Map<Position, BlockData> changes = new HashMap<>();
        for (int i = 0; i < floor.length; i++) {
            double out = Math.hypot(Mold.x(i), Mold.z(i));
            if (out < blooms || out >= far || !mold.grows(i)) continue;
            // It is moss that was mold; and nothing grows through a stem.
            double kind = Mold.ragged(i) / FLOWERS;
            boolean flower = kind < 1 && floor[i].getRelative(0, 1, 0).isEmpty();
            BlockData plant = flower ? KINDS[(int) (kind * KINDS.length)].createBlockData() : null;
            if (flower || ground[i] != null) lays(changes, i, ground[i] != null || flower ? MOSS : null, plant);
        }
        blooms = far;
        send(changes);
    }

    private void lays(Map<Position, BlockData> changes, int i, BlockData soil, BlockData plant) {
        Block over = floor[i].getRelative(0, 1, 0);
        ground[i] = soil;
        changes.put(Position.block(floor[i].getLocation()), soil != null ? soil : floor[i].getBlockData());
        // Whatever stands there stays.
        BlockData grows = plant != null && over.isEmpty() ? plant : null;
        if (grows == null && plants[i] == null) return;
        plants[i] = grows;
        changes.put(Position.block(over.getLocation()), grows != null ? grows : over.getBlockData());
    }

    /** Everything is as it is in the world again. */
    void clear() {
        Map<Position, BlockData> changes = new HashMap<>();
        for (int i = 0; i < floor.length; i++) if (ground[i] != null) lays(changes, i, null, null);
        send(changes);
    }

    private void send(Map<Position, BlockData> changes) {
        if (changes.isEmpty()) return;
        for (Player player : middle.getWorld().getNearbyEntitiesByType(Player.class, middle, SIGHT))
            player.sendMultiBlockChange(changes);
    }
}
