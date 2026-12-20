package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Colosseum.*;
import static pl.mchosting.server.legendy.LobbyPalette.*;

import java.util.ArrayList;
import java.util.List;

/**
 * The finishing pass over every visible surface (Fiq 2026-12-20: "gradient, mieszać różne tekstury, żeby blending był
 * fajny"). Big blocks of one material look flat, so each surface gets soft patches of a close neighbour material from
 * a smooth noise, and a gradient on top of it:
 *
 * <ul>
 *   <li>the square's smooth sandstone paving turns grainier (plain sandstone) towards the foot of the ring wall, with a
 *       little dust (packed mud) in the darkest corners;
 *   <li>walls are weathered at the bottom (more plain sandstone in the lowest layers) and clean higher up;
 *   <li>tuff bricks get patches of raw tuff, stone bricks moss and a few cracks, polished andesite raw andesite;
 *   <li>the grass outside gets moss and a worn strip of coarse dirt along the foot of the wall.
 * </ul>
 *
 * Only blocks that a player can see change (a neighbour is air or a thin block), only these materials, and never the
 * compass rose, quartz, gold, light or anything with block properties. Runs after the decoration and before the quick
 * stands and {@link LobbyConnect}.
 */
final class LobbyTexture {
    /** A changed block: position and new state. */
    private record Change(int x, int h, int z, String state) {}

    static void build(LobbyCanvas c) {
        List<Change> changes = new ArrayList<>();
        int s = LobbyCanvas.SIZE;
        for (int x = -s; x <= s; x++)
            for (int z = -s; z <= s; z++) {
                double r = Math.hypot(x, z);
                for (int h = -3; h <= LobbyCanvas.HIGH; h++) {
                    String block = c.get(x, h, z);
                    if (block.equals(LobbyCanvas.AIR)) continue;
                    String next = finish(block, x, h, z, r);
                    if (next != null && !next.equals(block) && exposed(c, x, h, z))
                        changes.add(new Change(x, h, z, next));
                }
            }
        for (Change change : changes) c.set(change.x, change.h, change.z, change.state);
    }

    /** The finished material for {@code block} at a place, or null to keep it. */
    static String finish(String block, int x, int h, int z, double r) {
        return switch (block) {
            case SMOOTH -> h == 0 ? paving(x, z, r) : wall(x, h, z);
            case TUFF -> soft(x, h, z, 11, 4.5) > .66 ? "tuff" : null;
            case STONE_BRICKS -> {
                if (LobbyGround.noise(x * 3 + h, z * 5 - h, 17) < .06) yield "cracked_stone_bricks";
                yield soft(x, h, z, 13, 5) > .64 ? "mossy_stone_bricks" : null;
            }
            case POLISHED_ANDESITE -> soft(x, h, z, 19, 3.5) > .63 ? ANDESITE : null;
            case GRASS -> h == 0 ? grass(x, z, r) : null;
            default -> null;
        };
    }

    /**
     * The square: smooth slabs in the middle, more and bigger grainy patches towards the wall, where feet and wind
     * would have worn them. The rose stays as drawn.
     */
    private static String paving(int x, int z, double r) {
        if (r < ROSE + 1 || r >= WALL_INNER) return null;
        double edge = clamp((r - 44) / 22);
        double tone = soft(x, 0, z, 23, 7) * .75 + edge * .45 + LobbyGround.noise(x, z, 29) * .12;
        // Dust gathers in the corners at the wall's foot: a few packed mud blocks in the darkest patches.
        if (r > WALL_INNER - 5 && tone > 1.02) return "packed_mud";
        return tone > .6 ? SANDSTONE : null;
    }

    /** Walls: the lowest layers weathered, clean from about six blocks up. */
    private static String wall(int x, int h, int z) {
        double low = clamp(1 - (h - 1) / 6.0);
        double tone = soft(x, h, z, 31, 4) * .7 + low * .42 + LobbyGround.noise(x + h * 7, z, 37) * .1;
        return tone > .62 ? SANDSTONE : null;
    }

    /** Grass outside the wall: moss patches, and a worn strip along the wall's foot. */
    private static String grass(int x, int z, double r) {
        double foot = clamp(1 - (r - WALL_RADIUS - 1) / 5);
        if (foot > 0 && LobbyGround.noise(x, z, 41) < foot * .55 + soft(x, 0, z, 43, 3) * .25 - .1)
            return "coarse_dirt";
        return soft(x, 0, z, 47, 8) > .7 ? MOSS : null;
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

    private static double clamp(double v) {
        return Math.max(0, Math.min(1, v));
    }

    private LobbyTexture() {}
}
