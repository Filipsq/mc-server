package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.List;
import pl.mchosting.server.legendy.HatcheryLayout.Arc;
import pl.mchosting.server.legendy.HatcheryLayout.Slot;

/**
 * What marks the regions of the hatchery besides blocks, as plain data for the code that spawns display entities
 * ({@link Plaza}): one banner and one name per region on the back wall, behind and above the eggs, and a small flat
 * plate under every egg. Nothing here moves, so every entity is spawned once and never ticked.
 *
 * <p>Coordinates as in {@link HatcheryLayout}: local to the lobby centre, heights above the paving's top. A yaw is
 * the direction the front of the thing faces (towards the rose), like {@link Slot#yaw()}.
 */
final class HatcheryDecor {
    /** Colour of each region: banners, the light of the hatching animation, menus. Same table as the resource pack. */
    static final int[] COLOR = {
        0x4CAF50, 0xE6B422, 0x7FD4FF, 0xFF7FA8, 0xC0503C, 0xFF6A1A, 0x8BC34A, 0xA46BFF, 0x4F8DFF, 0x6A4BD8
    };

    /** Distance from the rose's middle of everything that hangs on the back wall: just in front of its face. */
    static final double FACE = 49.4;
    /** Height of the top edge of a banner (the underside of the wall's coping) and how many times it is enlarged. */
    static final double BANNER_TOP = 7;

    static final float BANNER_SCALE = 2;
    /** A banner model is this wide and tall at scale 1. */
    static final double BANNER_WIDTH = 1, BANNER_HEIGHT = 1.5;
    /** Lower edge of a region's name (on the coping, over the banner) and the scale of its text. */
    static final double NAME_BASE = 7.1;

    static final float NAME_SCALE = 3;
    /** Side and thickness of the plate under an egg. */
    static final float PLATE_SIDE = 1.1f, PLATE_HEIGHT = (float) HatcheryLayout.PLATE;
    /** Block the plates are drawn from (a block display squeezed flat). */
    static final String PLATE_BLOCK = "gold_block";

    /**
     * The banner of a region: item model {@code mchosting:legendy/region/banner<r>}, the middle of its top edge at
     * {@code x, y, z}, hanging down {@code scale * 1.5} blocks.
     */
    record Banner(int region, String model, double x, double y, double z, float yaw, float scale) {
        /** Height of the banner's lower edge. */
        double bottom() {
            return y - scale * BANNER_HEIGHT;
        }
    }

    /**
     * The name of a region: one line of text in the region's colour, its lower edge's middle at {@code x, y, z}, flat
     * on the wall.
     */
    record Name(int region, String text, int color, double x, double y, double z, float yaw, float scale) {}

    /** The plate under an egg: the middle of its underside at {@code x, y, z}, turned like the egg. */
    record Plate(int egg, double x, double y, double z, float yaw) {}

    /** Item model of a region's banner (made by the resource pack). */
    static String bannerModel(int region) {
        return "mchosting:legendy/region/banner" + region;
    }

    /** Item model of a region's flat symbol, the same in every menu. */
    static String sigilModel(int region) {
        return "mchosting:legendy/region/sigil" + region;
    }

    /** Colour of a region as MiniMessage writes it: {@code #4CAF50}. */
    static String hex(int region) {
        return String.format("#%06X", color(region));
    }

    static int color(int region) {
        return COLOR[Math.floorMod(region, COLOR.length)];
    }

    /** Full name of a region, as the dungeon map writes it. */
    static String name(int region) {
        return Atlas.REGIONS[Math.floorMod(region, Atlas.REGIONS.length)];
    }

    static List<Banner> banners() {
        Arc arc = HatcheryLayout.arc();
        List<Banner> out = new ArrayList<>();
        for (int r = 0; r < arc.regions(); r++) {
            if (arc.columns(r) == 0) continue;
            double[] at = HatcheryLayout.point(FACE, arc.middle(r));
            out.add(new Banner(r, bannerModel(r), at[0], BANNER_TOP, at[1], yaw(at), BANNER_SCALE));
        }
        return List.copyOf(out);
    }

    static List<Name> names() {
        Arc arc = HatcheryLayout.arc();
        List<Name> out = new ArrayList<>();
        for (int r = 0; r < arc.regions(); r++) {
            if (arc.columns(r) == 0) continue;
            double[] at = HatcheryLayout.point(FACE, arc.middle(r));
            out.add(new Name(r, name(r), color(r), at[0], NAME_BASE, at[1], yaw(at), NAME_SCALE));
        }
        return List.copyOf(out);
    }

    static List<Plate> plates() {
        Arc arc = HatcheryLayout.arc();
        List<Plate> out = new ArrayList<>();
        for (int egg = 0; egg < arc.eggs(); egg++) {
            Slot slot = arc.slot(egg);
            out.add(new Plate(egg, slot.x(), slot.y() - HatcheryLayout.PLATE, slot.z(), slot.yaw()));
        }
        return List.copyOf(out);
    }

    /** Display entities the decoration needs in all. */
    static int entities() {
        return banners().size() + names().size() + plates().size();
    }

    private static float yaw(double[] at) {
        return Math.round(Math.toDegrees(Math.atan2(at[0], -at[1])) * 10) / 10f;
    }

    private HatcheryDecor() {}
}
