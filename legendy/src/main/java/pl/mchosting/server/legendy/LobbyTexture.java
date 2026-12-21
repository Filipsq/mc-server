package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LobbyPalette.*;

import java.util.ArrayList;
import java.util.List;

/**
 * The finishing pass over every visible surface (Fiq 2026-12-20: "gradient, mieszać różne tekstury, żeby blending był
 * fajny"). Big areas of one material look flat, so masonry, cobbles and grass get soft patches of close
 * neighbours: walls are mossy near the ground and cleaner higher up, the grass has moss.
 *
 * <p>Only blocks that a player can see change (a neighbour is air or a thin block). Runs after the decoration and before
 * the stations and {@link LobbyConnect}.
 */
final class LobbyTexture {
    /** A changed block: position and new state. */
    private record Change(int x, int h, int z, String state) {}

    static void build(LobbyCanvas c) {
        List<Change> changes = new ArrayList<>();
        int s = LobbyCanvas.SIZE;
        for (int x = -s; x <= s; x++)
            for (int z = -s; z <= s; z++) {
                for (int h = -3; h <= LobbyCanvas.HIGH; h++) {
                    String block = c.get(x, h, z);
                    if (block.equals(LobbyCanvas.AIR)) continue;
                    String next = finish(block, x, h, z);
                    if (next != null && !next.equals(block) && exposed(c, x, h, z))
                        changes.add(new Change(x, h, z, next));
                }
            }
        for (Change change : changes) c.set(change.x, change.h, change.z, change.state);
    }

    /** The finished material for {@code block} at a place, or null to keep it. */
    static String finish(String block, int x, int h, int z) {
        double n = LobbyGround.noise(x * 3 + h * 5, z * 5 - h * 3, 17);
        return switch (block) {
            case STONE -> h == 0 ? null : masonry(x, h, z, n);
            case COBBLE -> {
                if (soft(x, h, z, 13, 4) > .58) yield "mossy_cobblestone";
                yield n < .2 ? "andesite" : n < .32 ? "tuff" : n < .42 ? STONE : null;
            }
            case GRASS -> soft(x, 0, z, 47, 8) > .72 ? MOSS : null;
            default -> null;
        };
    }

    /** Old masonry: damp and mossy at the foot, tuff in patches, odd stones everywhere. */
    private static String masonry(int x, int h, int z, double n) {
        double damp = Math.max(0, 1 - h / 9.0), tone = soft(x, h, z, 11, 5);
        if (tone + damp * .16 > .68) return n < .75 ? "mossy_stone_bricks" : "mossy_cobblestone";
        if (tone < .36) return n < .5 ? "tuff_bricks" : n < .62 ? "dripstone_block" : n < .8 ? "andesite" : null;
        return n < .07
                ? "cracked_stone_bricks"
                : n < .17 ? "tuff_bricks" : n < .27 ? "andesite" : n < .35 ? COBBLE : null;
    }

    /** True if a player can see the block: a neighbour is air or a thin, see-through block. */
    static boolean exposed(LobbyCanvas c, int x, int h, int z) {
        return open(c.get(x + 1, h, z))
                || open(c.get(x - 1, h, z))
                || open(c.get(x, h + 1, z))
                || open(c.get(x, h - 1, z))
                || open(c.get(x, h, z + 1))
                || open(c.get(x, h, z - 1));
    }

    private static final String[] THIN = {
        "light", "slab", "stairs", "carpet", "lantern", "fence", "_wall", "banner", "grass", "fern", "chain",
                "trapdoor",
        "pot", "candle", "leaves", "bars", "azalea", "flower", "tulip", "daisy", "allium", "bluet", "lily", "cornflower"
    };

    private static boolean open(String state) {
        if (state.equals(LobbyCanvas.AIR)) return true;
        String name = LobbyCanvas.name(state);
        if (name.equals(GRASS)) return false;
        for (String thin : THIN) if (name.contains(thin)) return true;
        return false;
    }

    /**
     * Smooth value noise in [0, 1): two octaves of a lattice of {@link LobbyGround#noise} with spacing {@code size},
     * blended smoothly, so neighbouring blocks get close values and patches have soft edges.
     */
    static double soft(int x, int h, int z, int salt, double size) {
        return lattice(x / size, h / size, z / size, salt) * .65
                + lattice(x / (size / 2.3), h / (size / 2.3), z / (size / 2.3), salt + 101) * .35;
    }

    private static double lattice(double x, double y, double z, int salt) {
        int x0 = (int) Math.floor(x), y0 = (int) Math.floor(y), z0 = (int) Math.floor(z);
        double fx = fade(x - x0), fy = fade(y - y0), fz = fade(z - z0);
        double sum = 0;
        for (int dx = 0; dx <= 1; dx++)
            for (int dy = 0; dy <= 1; dy++)
                for (int dz = 0; dz <= 1; dz++) {
                    double w = (dx == 0 ? 1 - fx : fx) * (dy == 0 ? 1 - fy : fy) * (dz == 0 ? 1 - fz : fz);
                    sum += w * LobbyGround.noise(x0 + dx + (y0 + dy) * 7919, z0 + dz, salt);
                }
        return sum;
    }

    private static double fade(double t) {
        return t * t * (3 - 2 * t);
    }

    private LobbyTexture() {}
}
