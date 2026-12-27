package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;

/**
 * The picture that a player wears, cut into the parts of their double ({@link Twin}). The second layer lies flat on the first one.
 * The order of the colours of a part is that of the squares of its model in {@code resourcepack/lowisko_twin.py}.
 */
final class Skin {

    /** One part of a body: where it is in the picture, first and second layer, and which rows of its twelve it shows. */
    enum Limb {
        HEAD("glowa", 0, 0, 32, 0, 8, 8, 8, 0),
        BODY("tulow", 16, 16, 16, 32, 8, 12, 4, 0),
        RIGHT_ARM("ramie", 40, 16, 40, 32, 4, 6, 4, 0),
        RIGHT_HAND("przedramie", 40, 16, 40, 32, 4, 6, 4, 6),
        LEFT_ARM("ramie", 32, 48, 48, 48, 4, 6, 4, 0),
        LEFT_HAND("przedramie", 32, 48, 48, 48, 4, 6, 4, 6),
        RIGHT_THIGH("udo", 0, 16, 0, 32, 4, 6, 4, 0),
        RIGHT_SHIN("lydka", 0, 16, 0, 32, 4, 6, 4, 6),
        LEFT_THIGH("udo", 16, 48, 0, 48, 4, 6, 4, 0),
        LEFT_SHIN("lydka", 16, 48, 0, 48, 4, 6, 4, 6);

        private final String model;
        private final int u;
        private final int v;
        private final int overU;
        private final int overV;
        private final int width;
        private final int height;
        private final int depth;
        private final int from;

        Limb(String model, int u, int v, int overU, int overV, int width, int height, int depth, int from) {
            this.model = model;
            this.u = u;
            this.v = v;
            this.overU = overU;
            this.overV = overV;
            this.width = width;
            this.height = height;
            this.depth = depth;
            this.from = from;
        }

        private boolean arm() {
            return this == RIGHT_ARM || this == RIGHT_HAND || this == LEFT_ARM || this == LEFT_HAND;
        }

        /** Rows of the whole limb in the picture. */
        private int whole() {
            return height == 6 ? 12 : height;
        }

        String model(boolean slim) {
            return "lowisko/blizniak_" + model + (slim && arm() ? "_waskie" : "");
        }
    }

    /** Pixels of a side of the picture. */
    static final int SIDE = 64;

    private final int[] pixels;

    /** Arms of three pixels instead of four. */
    final boolean slim;

    /**
     * @param pixels 0xAARRGGBB, row by row
     */
    Skin(int[] pixels, boolean slim) {
        if (pixels.length != SIDE * SIDE) {
            throw new IllegalArgumentException("a skin has " + SIDE + " times " + SIDE + " pixels");
        }
        this.pixels = pixels.clone();
        this.slim = slim;
    }

    /** The colours of a part, 0xRRGGBB. */
    List<Integer> colours(Limb limb) {
        int w = slim && limb.arm() ? 3 : limb.width;
        int h = limb.height;
        int d = limb.depth;
        List<Integer> out = new ArrayList<>();
        // Front, back, right, left: the sides of a box lie beside each other in the picture.
        int[] starts = {d, d + w + d, 0, d + w};
        int[] wides = {w, w, d, d};
        for (int side = 0; side < 4; side++) {
            for (int row = 0; row < h; row++) {
                for (int i = 0; i < wides[side]; i++) {
                    out.add(at(limb, starts[side] + i, d + limb.from + row));
                }
            }
        }
        boolean top = limb.from == 0;
        boolean bottom = limb.from + h == limb.whole();
        for (int row = 0; row < d; row++) {
            for (int i = 0; i < w; i++) {
                // Where a limb is cut in the middle there is no picture: it takes the colour of its front.
                out.add(top ? at(limb, d + i, row) : at(limb, d + i, d + limb.from));
            }
        }
        for (int row = 0; row < d; row++) {
            for (int i = 0; i < w; i++) {
                out.add(bottom ? at(limb, d + w + i, row) : at(limb, d + i, d + limb.from + h - 1));
            }
        }
        return out;
    }

    private int at(Limb limb, int x, int y) {
        int over = pixels[(limb.overV + y) * SIDE + limb.overU + x];
        int under = pixels[(limb.v + y) * SIDE + limb.u + x];
        return ((over >>> 24) > 127 ? over : under) & 0xFFFFFF;
    }
}
