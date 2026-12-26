package pl.mchosting.server.lowisko;

import java.util.Map;
import java.util.Set;

/**
 * Connects fences, walls, panes and bars to what stands beside them. The game does this itself when a block is
 * placed by hand, but not for blocks that a generator writes.
 */
final class Joins {

    private static final Set<String> ENDINGS = Set.of(
            "_planks",
            "_log",
            "_wood",
            "_block",
            "_bricks",
            "_concrete",
            "_terracotta",
            "_wool",
            "_tiles",
            "_ice",
            "stone",
            "sand",
            "gravel",
            "dirt",
            "andesite",
            "basalt",
            "deepslate",
            "prismarine",
            "podzol",
            "barrel",
            "bookshelf",
            "froglight",
            "shroomlight",
            "sea_lantern",
            "smoker",
            "_table",
            "ice",
            "bamboo_mosaic",
            "smooth_quartz",
            "calcite",
            "tuff",
            "obsidian",
            "copper",
            "_powder",
            "mushroom_stem",
            "_pillar",
            "_stem",
            "sculk",
            "mycelium",
            "diorite",
            "glass",
            "composter");

    private Joins() {}

    static String id(String block) {
        int bracket = block.indexOf('[');
        return bracket < 0 ? block : block.substring(0, bracket);
    }

    /** Whether a block fills its whole cube, so that things can lean on it or stand on it. */
    static boolean solid(String block) {
        String id = id(block);
        if (id.equals("grindstone")) {
            return false;
        }
        for (String ending : ENDINGS) {
            if (id.endsWith(ending)) {
                return true;
            }
        }
        return false;
    }

    private static boolean joins(String id) {
        return id.endsWith("_fence") || id.endsWith("_wall") || id.equals("glass_pane") || id.equals("iron_bars");
    }

    static void connect(Plan plan) {
        for (Map.Entry<Harbour.Spot, String> entry : plan.copy().entrySet()) {
            String id = id(entry.getValue());
            if (!joins(id) || entry.getValue().contains("[")) {
                continue;
            }
            Harbour.Spot at = entry.getKey();
            boolean north = meets(id, plan.at(at.x(), at.y(), at.z() - 1));
            boolean south = meets(id, plan.at(at.x(), at.y(), at.z() + 1));
            boolean west = meets(id, plan.at(at.x() - 1, at.y(), at.z()));
            boolean east = meets(id, plan.at(at.x() + 1, at.y(), at.z()));
            boolean wet = at.y() <= Harbour.SEA && Sea.floor(at.x(), at.z()) < at.y();
            String state;
            if (id.endsWith("_wall")) {
                boolean straight = north && south && !west && !east || west && east && !north && !south;
                boolean covered = !id(plan.at(at.x(), at.y() + 1, at.z())).equals("air");
                state = "[east=" + side(east) + ",north=" + side(north) + ",south=" + side(south) + ",up="
                        + (!straight || covered) + ",waterlogged=" + wet + ",west=" + side(west) + "]";
            } else {
                state = "[east=" + east + ",north=" + north + ",south=" + south + ",waterlogged=" + wet + ",west="
                        + west + "]";
            }
            plan.set(at.x(), at.y(), at.z(), id + state);
        }
    }

    private static String side(boolean joined) {
        return joined ? "low" : "none";
    }

    private static boolean meets(String id, String other) {
        String beside = id(other);
        boolean fence = id.endsWith("_fence");
        if (fence) {
            return beside.endsWith("_fence") || solid(other);
        }
        return beside.endsWith("_wall")
                || beside.equals("glass_pane")
                || beside.equals("iron_bars")
                || beside.contains("glass")
                || solid(other);
    }
}
