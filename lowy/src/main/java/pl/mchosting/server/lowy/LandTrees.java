package pl.mchosting.server.lowy;

/** Trees and other big plants for the zones of the tunnel. All stand on the ground at (x, z). */
final class LandTrees {

    private LandTrees() {}

    /** A direction for something at {@code x} to lean to: never into the open way of the hunters. */
    private static double outward(LandCanvas c, int x) {
        double angle = c.random(-1.3, 1.3);
        return x < 0 ? Math.PI - angle : angle;
    }

    private static double[] at(double x, double y, double z) {
        return new double[] {x, y, z};
    }

    /** A leafy tree with a few branches. */
    static void leafy(LandCanvas c, int x, int z, int height, String log, String leaves) {
        int y = c.top(x, z);
        c.box(x, y + 1, z, x, y + height, z, log);
        double turn = c.random(0, Math.TAU);
        int branches = 2 + height / 4;
        for (int i = 0; i < branches; i++) {
            double angle = turn + i * Math.TAU / branches;
            double reach = 1.6 + height * .16;
            double from = y + height * .62;
            double bx = x + Math.cos(angle) * reach;
            double bz = z + Math.sin(angle) * reach;
            c.line(at(x, from, z), at(bx, from + 1.8, bz), .5, .5, log);
            c.crown(bx, from + 2.6, bz, 1.7 + height * .11, 1.6 + height * .06, leaves);
        }
        c.crown(x, y + height + .6, z, 1.9 + height * .13, 1.8 + height * .08, leaves);
    }

    /** A cone of needles; {@code snow} lies on it if not null. */
    static void spruce(LandCanvas c, int x, int z, int height, String snow) {
        int y = c.top(x, z);
        c.box(x, y + 1, z, x, y + height - 1, z, "spruce_log");
        double wide = 1.4 + height * .17;
        for (int at = y + 2 + height / 7; at <= y + height + 1; at++) {
            double part = (double) (y + height + 1 - at) / height;
            // Each floor of branches starts wide and gets narrower.
            double step = (at - y) % 3;
            double radius = Math.max(.3, wide * part * 1.25 - step * .55 + .4);
            needles(c, x, at, z, radius, snow);
        }
    }

    private static void needles(LandCanvas c, int x, int y, int z, double radius, String snow) {
        int reach = (int) Math.ceil(radius);
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                double far = Math.hypot(dx, dz) + .35 * c.noise.grain(x + dx, y, z + dz);
                if (far > radius + .3) continue;
                c.add(x + dx, y, z + dz, "spruce_leaves");
                if (snow != null && far > radius - 1.2) c.add(x + dx, y + 1, z + dz, snow);
            }
        }
    }

    /** The flat umbrella of the savanna on a bent trunk. */
    static void acacia(LandCanvas c, int x, int z, int height) {
        int y = c.top(x, z);
        double angle = outward(c, x);
        double lean = height * .32;
        double bx = x + Math.cos(angle) * lean;
        double bz = z + Math.sin(angle) * lean;
        c.line(at(x, y + 1, z), at(x, y + height * .45, z), .5, .5, "acacia_log");
        c.line(at(x, y + height * .45, z), at(bx, y + height, bz), .5, .5, "acacia_log");
        double ox = x - Math.cos(angle + .5) * lean * .5;
        double oz = z - Math.sin(angle + .5) * lean * .9;
        c.line(at(x, y + height * .45, z), at(ox, y + height * .8, oz), .5, .5, "acacia_log");
        umbrella(c, bx, y + height + 1, bz, 3.4 + height * .16, "acacia_leaves");
        umbrella(c, ox, y + height * .8 + 1, oz, 2.4 + height * .1, "acacia_leaves");
    }

    private static void umbrella(LandCanvas c, double x, double y, double z, double wide, String leaves) {
        for (int layer = 0; layer < 2; layer++) {
            double radius = layer == 0 ? wide : wide * .62;
            for (int px = (int) Math.floor(x - radius); px <= x + radius + 1; px++) {
                for (int pz = (int) Math.floor(z - radius); pz <= z + radius + 1; pz++) {
                    int py = (int) Math.round(y) + layer;
                    if (Math.hypot(px - x, pz - z) <= radius - .8 * c.noise.grain(px, py, pz))
                        c.add(px, py, pz, leaves);
                }
            }
        }
    }

    /** A bent trunk with a star of drooping fronds. */
    static void palm(LandCanvas c, int x, int z, int height) {
        int y = c.top(x, z);
        double angle = outward(c, x);
        double lean = height * .3;
        double tx = x + Math.cos(angle) * lean;
        double tz = z + Math.sin(angle) * lean;
        c.curve(
                .5,
                .5,
                new String[] {"jungle_log"},
                at(x, y + 1, z),
                at(x + Math.cos(angle) * lean * .25, y + height * .5, z + Math.sin(angle) * lean * .25),
                at(tx, y + height, tz));
        for (int i = 0; i < 8; i++) {
            double way = i * Math.TAU / 8 + .2;
            double far = i % 2 == 0 ? 4.6 : 3.7;
            for (double step = 0; step <= far; step += .4) {
                double drop = 1.3 * Math.sin(step / far * 2.1) - 2.3 * LandCanvas.square(step / far);
                c.add(
                        (int) Math.round(tx + Math.cos(way) * step),
                        (int) Math.round(y + height + 1 + drop),
                        (int) Math.round(tz + Math.sin(way) * step),
                        "azalea_leaves");
            }
        }
        c.set((int) Math.round(tx), y + height, (int) Math.round(tz) + 1, "cocoa[age=2,facing=north]");
    }

    /**
     * A tree as thick as a tower: roots run out over the ground, and the branches end in crowns.
     *
     * @param branches how many big branches there are; {@code from} (0 to 1) is where on the trunk they begin
     */
    static void giant(
            LandCanvas c,
            double x,
            double z,
            int height,
            double thick,
            int branches,
            double from,
            double reach,
            String log,
            String wood,
            String leaves) {
        int y = c.top((int) Math.round(x), (int) Math.round(z));
        c.line(at(x, y - 1, z), at(x, y + height, z), thick, thick * .62, log);
        double turn = c.random(0, Math.TAU);
        for (int i = 0; i < 6; i++) {
            double angle = turn + i * Math.TAU / 6 + c.random(-.3, .3);
            double out = thick + c.random(2.5, 4.5);
            double ex = x + Math.cos(angle) * out;
            double ez = z + Math.sin(angle) * out;
            c.curve(
                    thick * .62,
                    .5,
                    new String[] {wood},
                    at(x, y + thick * 1.8, z),
                    at(x + Math.cos(angle) * thick * 1.2, y + thick * .7, z + Math.sin(angle) * thick * 1.2),
                    at(ex, c.top((int) Math.round(ex), (int) Math.round(ez)) + .3, ez));
        }
        for (int i = 0; i < branches; i++) {
            double angle = turn + i * Math.TAU * .382;
            double start = y + height * (from + (1 - from) * i / Math.max(1, branches));
            double far = reach * c.random(.75, 1.05);
            double ex = x + Math.cos(angle) * far;
            double ez = z + Math.sin(angle) * far;
            double ey = start + far * c.random(.25, .55);
            c.curve(
                    thick * .5,
                    .5,
                    new String[] {wood},
                    at(x, start, z),
                    at(x + Math.cos(angle) * far * .5, start + far * .12, z + Math.sin(angle) * far * .5),
                    at(ex, ey, ez));
            c.crown(ex, ey + .8, ez, 2.6 + reach * .28, 1.8 + reach * .13, leaves);
            c.crown(
                    Noise.mix(x, ex, .6),
                    Noise.mix(start, ey, .6) + 1.4,
                    Noise.mix(z, ez, .6),
                    2 + reach * .2,
                    1.6 + reach * .1,
                    leaves);
        }
        c.crown(x, y + height + 1, z, 3 + reach * .32, 2.4 + reach * .16, leaves);
    }

    /** A giant mushroom: a red one with a dome, or a brown one as flat as a table. */
    static void mushroom(LandCanvas c, int x, int z, int height, double wide, boolean red) {
        mushroom(c, x, c.top(x, z), z, height, wide, red ? "red_mushroom_block" : "brown_mushroom_block", red);
    }

    static void mushroom(LandCanvas c, int x, int y, int z, int height, double wide, String cap, boolean dome) {
        double stem = wide / 5.5;
        for (int h = 0; h <= height; h++) {
            double thick = stem * (h < 2 ? 1.5 : 1);
            if (thick < .9) c.set(x, y + h, z, "mushroom_stem");
            else c.blob(x, y + h, z, thick, .5, thick, 0, "mushroom_stem");
        }
        String under = cap.endsWith("mushroom_block") ? cap + "[down=false]" : cap;
        double high = dome ? wide * .72 : 1.4;
        for (int dx = (int) -wide - 1; dx <= wide + 1; dx++) {
            for (int dz = (int) -wide - 1; dz <= wide + 1; dz++) {
                double far = Math.hypot(dx, dz);
                if (far > wide + .3) continue;
                double part = Math.min(1, far / (wide + .3));
                double top = high * Math.sqrt(1 - part * part);
                // The rim hangs down a little; under the dome it is hollow.
                double bottom = dome ? Math.max(-wide * .34, top - Math.max(1.4, wide * .3)) : far > wide - 1 ? -1 : 0;
                boolean lowest = true;
                for (int dy = (int) Math.floor(bottom); dy <= top; dy++) {
                    boolean spot =
                            dome && cap.startsWith("red") && c.noise.at(x + dx * 1.3, dy * 1.3, z + dz * 1.3, 2.3) > .5;
                    c.set(x + dx, y + height + dy, z + dz, spot ? "mushroom_stem" : lowest ? under : cap);
                    lowest = false;
                }
            }
        }
    }

    /** A huge fungus of the Nether: a trunk and a heavy cap that hangs down at its sides and glows here and there. */
    static void fungus(LandCanvas c, double x, double z, int height, double wide, String stem, String cap) {
        int y = c.top((int) Math.round(x), (int) Math.round(z));
        double thick = .4 + wide * .2;
        double lean = outward(c, (int) x);
        double tx = x + Math.cos(lean) * height * .09;
        double tz = z + Math.sin(lean) * height * .09;
        c.line(at(x, y - 1, z), at(tx, y + height, tz), thick * 1.25, thick, stem);
        double high = wide * .85;
        for (int dx = (int) -wide - 1; dx <= wide + 1; dx++) {
            for (int dz = (int) -wide - 1; dz <= wide + 1; dz++) {
                int px = (int) Math.round(tx) + dx;
                int pz = (int) Math.round(tz) + dz;
                double far = Math.hypot(dx, dz) + .7 * c.noise.at(px, pz, 3);
                if (far > wide) continue;
                double part = far / wide;
                double top = high * (1 - Math.pow(part, 1.7));
                double skirt = part > .74 ? wide * (.3 + .45 * c.noise.grain(px, 1, pz)) : 0;
                for (int dy = (int) Math.floor(Math.min(top - 1.6, -skirt)); dy <= top; dy++) {
                    boolean glow = c.noise.grain(px, dy, pz) < .045;
                    c.set(px, y + height + dy, pz, glow ? "shroomlight" : cap);
                }
            }
        }
    }

    /** A bush: a lump of leaves on the ground. */
    static void bush(LandCanvas c, int x, int z, double size, String leaves) {
        int y = c.top(x, z);
        if (LandCanvas.opaque(c.get(x, y + 1, z))) return;
        c.crown(x, y + .8, z, size, size * .8, leaves);
    }

    /** A boulder half sunk in the ground. */
    static void boulder(LandCanvas c, double x, double z, double size, String... blocks) {
        c.blob(
                x,
                c.top((int) Math.round(x), (int) Math.round(z)) + size * .35,
                z,
                size * 1.15,
                size * .85,
                size,
                .8,
                blocks);
    }

    /** A trunk lying on the ground, open at both ends. */
    static void fallen(
            LandCanvas c, double x1, double z1, double x2, double z2, double thick, String wood, String moss) {
        double length = Math.hypot(x2 - x1, z2 - z1);
        double y = Math.max(c.top((int) Math.round(x1), (int) Math.round(z1)), c.top((int) Math.round(x2), (int)
                        Math.round(z2)))
                + thick * .8;
        for (double step = 0; step <= length; step += .5) {
            double x = Noise.mix(x1, x2, step / length);
            double z = Noise.mix(z1, z2, step / length);
            for (int py = (int) Math.floor(y - thick); py <= y + thick + 1; py++) {
                for (double side = -thick - 1; side <= thick + 1; side += .5) {
                    double far = Math.hypot(py - y, side);
                    if (far > thick + .25 || far < thick - .95) continue;
                    int px = (int) Math.round(x - side * (z2 - z1) / length);
                    int pz = (int) Math.round(z + side * (x2 - x1) / length);
                    c.set(px, py, pz, wood);
                    if (py >= y + thick - .8 && c.noise.at(px, pz, 2.5) > -.1) c.add(px, py + 1, pz, moss);
                }
            }
        }
    }
}
