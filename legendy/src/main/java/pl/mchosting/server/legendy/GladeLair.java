package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Lair.GLADE;
import static pl.mchosting.server.legendy.Wilds.noise;
import static pl.mchosting.server.legendy.Wilds.random;

import pl.mchosting.server.legendy.MatronFight.Spring;

/**
 * Builds the lair of the mother of spores: a round glade in a forest of toadstools as tall as towers. Six smaller ones
 * stand in it like parasols, and springs well up at its edge. In the north the trunk of a tree that died long ago closes
 * it off, with a fall that comes out of a hole in its bark.
 */
final class GladeLair {
    /** Height of the invisible wall round the glade. */
    private static final int WALL = 9;
    /** So far round the glade the ground is no higher than a step. */
    private static final double SHELF = 3.2;
    /** The middle of the dead tree, and how thick it is over its roots. */
    private static final int TREE = -37;

    private static final double TRUNK = 8.2;
    /** How high the caps in the glade begin, and how many layers they have. */
    static final int CAP = 6, LAYERS = 4;
    /** How far a layer of a cap reaches, from the lowest one up. */
    private static final double[] REACH = {3.7, 3.7, 3.2, 2.3};
    /** Within it a cap is hollow. */
    private static final double HOLLOW = 2.9;

    /** What a toadstool is made of: its cap, the spots on it, its gills, what lies between them, and what glows there. */
    private record Kind(String cap, String spots, String gill, String between, String glow) {}

    private static final Kind TEAL = new Kind(
            "warped_wart_block",
            "verdant_froglight[axis=y]",
            "light_blue_terracotta",
            "cyan_terracotta",
            "verdant_froglight[axis=y]");
    private static final Kind BLUE = new Kind(
            "blue_wool",
            "pearlescent_froglight[axis=y]",
            "light_gray_terracotta",
            "blue_terracotta",
            "pearlescent_froglight[axis=y]");
    private static final Kind VIOLET = new Kind(
            "purple_wool",
            "pearlescent_froglight[axis=y]",
            "magenta_terracotta",
            "purple_terracotta",
            "pearlescent_froglight[axis=y]");
    private static final Kind BROWN =
            new Kind("brown_mushroom_block", "shroomlight", "white_terracotta", "terracotta", "shroomlight");

    private final WildCanvas c = new WildCanvas();
    private final int seed;

    private GladeLair(int level) {
        seed = level * 100 + 57;
    }

    static WildCanvas build(int level) {
        GladeLair b = new GladeLair(level);
        b.land();
        b.tree();
        b.forest();
        b.undergrowth();
        b.passage();
        b.clear();
        for (Spring spring : MatronFight.SPRINGS) b.spring((int) spring.x(), (int) spring.z());
        for (double[] at : Lair.PARASOLS) b.parasol((int) at[0], (int) at[1]);
        b.edge();
        b.light();
        return b.c;
    }

    // ---------------------------------------------------------------- the ground

    private int height(int x, int z) {
        double d = GLADE.wall(x, z) - 1.8 * noise(x, z, 5, seed + 3);
        if (d < SHELF - 1.8) return noise(x, z, 3, seed + 4) > .55 ? 1 : 0;
        double hills = .65 * noise(x, z, 12, seed + 5) + .35 * noise(x, z, 5, seed + 6);
        double climb = Math.clamp((d - 1) / 17, 0, 1), far = Math.clamp((Math.hypot(x, z) - 34) / 10, 0, 1);
        double h = 2 + 12 * climb * climb * (.5 + .9 * hills) + far * (9 + 9 * hills);
        return Math.clamp((int) h, 1, 34);
    }

    private void land() {
        for (int x = -WildCanvas.HALF_X; x < WildCanvas.HALF_X; x++)
            for (int z = -WildCanvas.HALF_Z; z < WildCanvas.HALF_Z; z++) {
                if (Math.hypot(x, z) <= GLADE.side) {
                    c.fill(WildBuilder.FLOOR, -1, x, z, "dirt");
                    c.set(x, 0, z, floor(x, z));
                    continue;
                }
                int top = height(x, z);
                for (int h = WildBuilder.FLOOR; h < top; h++) c.set(x, h, z, rock(x, h, z));
                c.set(x, top, z, turf(x, z));
            }
    }

    /** Moss in rings, as toadstools grow, and the roots of the one who stands in the middle, on their way to the water. */
    private String floor(int x, int z) {
        double far = Math.hypot(x, z), wave = noise(x, z, 6, seed + 8);
        for (Spring spring : MatronFight.SPRINGS) if (spring.x() != 0 && root(x, z, spring)) return "mushroom_stem";
        if (far < 3.6 + wave) return random(x, z, seed + 9) < .7 ? "rooted_dirt" : "podzol";
        for (double[] at : Lair.PARASOLS) {
            double under = Math.hypot(x - at[0], z - at[1]);
            if (under < MatronFight.DRY) return under > MatronFight.DRY - .8 ? "pale_moss_block" : "moss_block";
        }
        if (far < 6 + 1.6 * wave) return random(x, z, seed + 10) < .55 ? "podzol" : "moss_block";
        double ring = Math.abs(far + 1.2 * (wave - .5) - 9.6);
        if (ring < .6) return "mycelium";
        double patch = noise(x, z, 5, seed + 11);
        return patch > .74 ? "warped_nylium" : patch < .2 ? "podzol" : "moss_block";
    }

    /** Whether one of her roots runs here: it winds a little and grows thinner. */
    private boolean root(int x, int z, Spring spring) {
        double way = MatronFight.drinks(spring), along = x * Math.sin(way) + z * Math.cos(way);
        if (along < 0 || along > spring.far(0, 0) - 1) return false;
        double aside = x * Math.cos(way) - z * Math.sin(way);
        return Math.abs(aside - winds(along)) < 1.35 - .045 * along;
    }

    /** How far to its side a root is so far away from her. */
    static double winds(double along) {
        return .8 * Math.sin(along * .62) * Math.min(1, along / 6);
    }

    private String turf(int x, int z) {
        double patch = noise(x, z, 6, seed + 12);
        return patch > .64 ? "podzol" : patch < .24 ? "mycelium" : "moss_block";
    }

    private String rock(int x, int h, int z) {
        double kind = noise(x + .6 * h, z - .5 * h, 6, seed + 13) + .2 * (random(x, z + 31 * h, seed + 14) - .5);
        return kind > .7
                ? "moss_block"
                : kind > .5 ? "packed_mud" : kind > .32 ? "muddy_mangrove_roots[axis=y]" : "rooted_dirt";
    }

    // ---------------------------------------------------------------- the dead tree

    private void tree() {
        for (int x = -18; x <= 18; x++)
            for (int z = -WildCanvas.HALF_Z; z <= TREE + 16; z++) {
                double far = Math.hypot(x, z - TREE), angle = Math.atan2(x, z - TREE);
                for (int h = 0; h <= WildCanvas.HIGH; h++) {
                    double rim = girth(angle, h);
                    if (far > rim || GLADE.wall(x, z) < SHELF) continue;
                    // It broke off long ago, and not at the same height everywhere.
                    if (h > 34 + 9 * noise(angle * 5, 0, 1.3, seed + 15)) continue;
                    c.set(x, h, z, bark(angle, h, far > rim - 1.2));
                }
            }
        for (int side = -1; side <= 1; side += 2) arm(side);
        fall();
        shelf(-1.05, 11, 5.2, BROWN);
        shelf(-.55, 17, 4.2, TEAL);
        shelf(.62, 13, 5, TEAL);
        shelf(1.1, 20, 5.4, BROWN);
        shelf(-.95, 24, 4.6, VIOLET);
        shelf(.42, 27, 4, BROWN);
        shelf(-.3, 31, 3.4, TEAL);
    }

    /** How thick it is on one side at a height: deep furrows, and roots that spread at its foot. */
    private double girth(double angle, int h) {
        double furrow = Math.abs(Math.sin(angle * 5.5 + .9 * noise(angle * 3, h, 9, seed + 16)));
        double foot = 7 * Math.exp(-h / 3.2) * (.35 + .9 * furrow);
        return TRUNK - .035 * h + 1.3 * furrow + foot;
    }

    private String bark(double angle, int h, boolean outside) {
        double furrow = Math.abs(Math.sin(angle * 5.5 + .9 * noise(angle * 3, h, 9, seed + 16)));
        double moss = noise(angle * 6, h, 5, seed + 17);
        if (outside && moss > .74 - .006 * h) return "moss_block";
        return furrow < .3
                ? "dark_oak_wood[axis=y]"
                : furrow < .75 ? "spruce_wood[axis=y]" : "stripped_spruce_wood[axis=y]";
    }

    /** A root of the tree that lies round the glade like an arm. */
    private void arm(int side) {
        for (int i = 0; i <= 60; i++) {
            double t = i / 60.0, angle = Math.PI - side * (.28 + 1.0 * t), out = 27.5 - 1.5 * t + 1.2 * Math.sin(9 * t);
            double x = out * Math.sin(angle),
                    z = out * Math.cos(angle),
                    thick = 2.7 - 1.5 * t,
                    high = 4.4 * (1 - t) + 1;
            for (int dx = -3; dx <= 3; dx++)
                for (int dy = -3; dy <= 3; dy++)
                    for (int dz = -3; dz <= 3; dz++) {
                        int px = (int) Math.rint(x) + dx, h = (int) Math.rint(high) + dy, pz = (int) Math.rint(z) + dz;
                        double far = Math.sqrt(dx * dx + dy * dy + dz * dz);
                        if (h < 0 || far > thick || GLADE.wall(px, pz) < SHELF - 1) continue;
                        boolean top = dy > 0 && far > thick - 1 && noise(px, pz, 4, seed + 18) > .5;
                        c.set(px, h, pz, top ? "moss_block" : "spruce_wood[axis=x]");
                    }
        }
    }

    /** Water comes out of a hole high up in the bark and falls into a pool between the roots. */
    private void fall() {
        int face = TREE + 9;
        for (int x = -3; x <= 3; x++)
            for (int h = 17; h <= 24; h++)
                if (Math.hypot(x / 3.1, (h - 20.5) / 3.8) < 1)
                    for (int z = face - 6; z <= face + 6; z++)
                        c.set(x, h, z, z < face - 4 ? "black_concrete" : WildCanvas.AIR);
        for (int x = -4; x <= 4; x++)
            for (int z = face; z <= face + 6; z++) {
                double far = Math.hypot(x / 4.4, (z - face - 1) / 4.4);
                if (GLADE.wall(x, z) < .9 || far > 1) continue;
                c.fill(-1, 16, x, z, WildCanvas.AIR);
                c.set(x, -2, z, far < .5 ? "sea_lantern" : "mossy_cobblestone");
                c.fill(-1, 0, x, z, "water");
            }
        for (int x = -1; x <= 1; x++) {
            c.fill(1, 18, x, face, "water[level=8]");
            for (int z = face - 4; z < face; z++) {
                c.set(x, 18, z, "water");
                c.set(x, 17, z, "mossy_cobblestone");
            }
            for (int h = 1; h <= 16; h++) c.set(x, h, face - 1, h % 6 == 3 ? "sea_lantern" : "mossy_cobblestone");
        }
    }

    /** A fungus that grows out of the bark like a shelf. */
    private void shelf(double angle, int h, double wide, Kind kind) {
        double from = girth(angle, h) - .6, atX = from * Math.sin(angle), atZ = TREE + from * Math.cos(angle);
        for (int dx = -7; dx <= 7; dx++)
            for (int dz = -7; dz <= 7; dz++) {
                int x = (int) Math.rint(atX) + dx, z = (int) Math.rint(atZ) + dz;
                double far = Math.hypot(dx, dz);
                if (far > wide || Math.hypot(x, z - TREE) < from - 1) continue;
                int spot = (int) (far * 1.4);
                c.add(x, h + 1, z, spot % 3 == 2 ? kind.spots : kind.cap);
                if (far < wide - .8) c.add(x, h, z, far < 1.6 ? kind.glow : kind.gill);
            }
    }

    // ---------------------------------------------------------------- the forest

    /** How the cap of a toadstool is shaped. */
    private enum Form {
        DOME,
        BELL,
        PLATE
    }

    private void forest() {
        toadstool(-28, -13, 21, 10, 2, Form.DOME, TEAL);
        toadstool(29, -11, 24, 11, 2, Form.PLATE, VIOLET);
        toadstool(-31, 8, 16, 9, 1.6, Form.PLATE, BLUE);
        toadstool(31, 9, 19, 9.5, 1.7, Form.DOME, TEAL);
        toadstool(-22, 25, 23, 9.5, 1.8, Form.BELL, VIOLET);
        toadstool(23, 25, 20, 9, 1.7, Form.DOME, BLUE);
        toadstool(-35, -31, 30, 10, 2, Form.BELL, BLUE);
        toadstool(34, -31, 29, 10, 2, Form.DOME, TEAL);
        toadstool(-12, 35, 14, 6.5, 1.2, Form.DOME, BROWN);
        toadstool(13, 36, 16, 7, 1.2, Form.PLATE, BROWN);
        toadstool(-36, 32, 26, 8, 1.6, Form.DOME, TEAL);
        toadstool(36, 34, 27, 8.5, 1.6, Form.BELL, VIOLET);
        toadstool(-25, -24, 9, 4.2, .9, Form.BELL, BROWN);
        toadstool(24, -23, 11, 4.6, .9, Form.DOME, BLUE);
        toadstool(-24.5, 0, 8, 3.6, .8, Form.DOME, VIOLET);
        toadstool(25, 0, 7, 3.4, .8, Form.BELL, BROWN);
        toadstool(25, 17, 8, 3.8, .8, Form.PLATE, TEAL);
        toadstool(-26, 15, 9, 4, .8, Form.BELL, TEAL);
    }

    private void toadstool(double x, double z, int most, double wide, double thick, Form form, Kind kind) {
        int foot = Math.max(0, c.top((int) x, (int) z) - 1);
        int tall = Math.min(most, WildCanvas.HIGH - 1 - foot - (int) Math.ceil(drops(form, wide, wide)));
        // They lean over the glade a little, and their stems are never quite straight.
        double inX = -x / Math.hypot(x, z), inZ = -z / Math.hypot(x, z);
        for (int h = 0; h <= tall; h++) {
            double t = h / (double) tall, lean = 1.6 * t * t + .5 * Math.sin(5 * t);
            double r = thick * (1.25 - .45 * t + .8 * Math.exp(-h / 1.6));
            int far = (int) Math.ceil(r);
            for (int dx = -far; dx <= far; dx++)
                for (int dz = -far; dz <= far; dz++) {
                    int px = (int) Math.rint(x + lean * inX) + dx, pz = (int) Math.rint(z + lean * inZ) + dz;
                    if (Math.hypot(dx, dz) <= r && GLADE.wall(px, pz) > .5) c.set(px, foot + h, pz, "mushroom_stem");
                }
            // The torn veil hangs round it like a collar.
            if (h == tall * 2 / 3 && thick > 1.1)
                for (int dx = -5; dx <= 5; dx++)
                    for (int dz = -5; dz <= 5; dz++) {
                        double out = Math.hypot(dx, dz);
                        int px = (int) Math.rint(x + lean * inX) + dx, pz = (int) Math.rint(z + lean * inZ) + dz;
                        if (out <= thick + 2.1)
                            c.add(px, foot + h - (out > thick + 1.2 ? 1 : 0), pz, "bone_block[axis=y]");
                    }
        }
        double lean = 1.6 + .5 * Math.sin(5);
        cap((int) Math.rint(x + lean * inX), foot + tall, (int) Math.rint(z + lean * inZ), wide, form, kind);
    }

    /** How far the skin of a cap has come down, so far from its middle: 0 at its tip. */
    private static double drops(Form form, double far, double wide) {
        double t = far / wide;
        return switch (form) {
            case DOME -> .55 * wide * (1 - Math.sqrt(Math.max(0, 1 - .96 * t * t)));
            case BELL -> .95 * wide * Math.pow(t, 1.5);
            case PLATE -> .10 * wide + .22 * wide * (t * t - .5 * Math.exp(-t * t * 18));
        };
    }

    private void cap(int x, int foot, int z, double wide, Form form, Kind kind) {
        int far = (int) Math.ceil(wide);
        double low = drops(form, wide, wide), high = Math.max(1.6, low);
        for (int dx = -far; dx <= far; dx++)
            for (int dz = -far; dz <= far; dz++) {
                double out = Math.hypot(dx, dz) + .5 * (noise(x + dx, z + dz, 3, seed + 20) - .5);
                if (out > wide) continue;
                int top = foot + (int) Math.rint(high - drops(form, out, wide));
                // The gills run from the stem to the rim, a little higher than the edge of the cap.
                int under = Math.min(top, foot + (int) Math.rint(.35 * high * (1 - out / wide)));
                boolean spot = spot(x + dx, z + dz) && out < wide - 1;
                c.set(x + dx, top, z + dz, spot ? kind.spots : kind.cap);
                if (out > wide - 1.2) {
                    c.fill(foot, top, x + dx, z + dz, kind.cap);
                    continue;
                }
                for (int h = under; h < top; h++) c.set(x + dx, h, z + dz, kind.between);
                if (under >= top) continue;
                double turn = Math.atan2(dx, dz) * Math.max(6, Math.rint(wide * 1.6)) / Math.PI;
                boolean gill = Math.floorMod((int) Math.floor(turn), 2) == 0;
                boolean glows = out > 1.6 && out < wide * .62 && gill && random(x + dx, z + dz, seed + 21) < .34;
                c.set(x + dx, under, z + dz, glows ? kind.glow : gill ? kind.gill : kind.between);
            }
    }

    /** Round spots, a few blocks across. */
    private boolean spot(int x, int z) {
        int i = Math.floorDiv(x, 5), j = Math.floorDiv(z, 5);
        double atX = 5 * i + 1.5 + 2 * random(i, j, seed + 22), atZ = 5 * j + 1.5 + 2 * random(j, i, seed + 23);
        return Math.hypot(x - atX, z - atZ) < .7 + 1.1 * random(i, j, seed + 24);
    }

    private void undergrowth() {
        for (int x = -WildCanvas.HALF_X; x < WildCanvas.HALF_X; x++)
            for (int z = -WildCanvas.HALF_Z; z < WildCanvas.HALF_Z; z++) {
                double d = GLADE.wall(x, z), kind = random(x, z, seed + 25), wild = noise(x, z, 4, seed + 26);
                if (d < .8) continue;
                int top = c.top(x, z);
                String soil = c.get(x, top, z);
                boolean ground = soil.endsWith("moss_block") || soil.equals("podzol") || soil.endsWith("nylium");
                if (!ground || top > 26 || kind > .42 * wild) continue;
                String plant = kind < .03
                        ? "red_mushroom"
                        : kind < .07
                                ? "brown_mushroom"
                                : kind < .11
                                        ? "azalea"
                                        : kind < .2 ? "fern" : kind < .26 ? "moss_carpet" : "short_grass";
                if (soil.endsWith("nylium")) plant = kind < .1 ? "warped_fungus" : "warped_roots";
                c.add(x, top + 1, z, plant);
            }
        // What hangs from the caps: vines with berries that glow.
        for (int i = 0; i < 90; i++) {
            int x = (int) (random(i, 1, seed + 27) * 78) - 39, z = (int) (random(i, 2, seed + 28) * 86) - 43;
            int h = 6;
            while (h < WildCanvas.HIGH && (!c.air(x, h, z) || c.air(x, h + 1, z))) h++;
            if (h >= WildCanvas.HIGH - 1 || Math.hypot(x, z) < 15 || c.top(x, z) < 12) continue;
            int links = 2 + (int) (5 * random(i, 3, seed + 29));
            for (int k = 0; k < links && c.air(x, h - k, z); k++)
                c.set(
                        x,
                        h - k,
                        z,
                        (k == links - 1 ? "cave_vines[age=25,berries=" : "cave_vines_plant[berries=")
                                + (random(i, k, seed + 30) < .5) + "]");
        }
    }

    // ---------------------------------------------------------------- what stands in the glade

    /** The block of a cap in the glade, {@code h} layers over its lowest one, or null; the model of it is made the same. */
    static String cap(int dx, int h, int dz) {
        double far = Math.hypot(dx, dz);
        if (h < 0 || h >= LAYERS || far > REACH[h] || h == 0 && far < HOLLOW) return null;
        // Its gills glow like a star: whoever sees it from below knows that it is open.
        if (h == 1 && far < HOLLOW)
            return dx == 0 || dz == 0 || Math.abs(dx) == Math.abs(dz) ? "verdant_froglight" : "mushroom_stem";
        return Math.floorMod(dx * 5 + dz * 3 + h * 4, 13) == 0 ? "verdant_froglight" : "warped_wart_block";
    }

    /** A cap that is folded has no blocks: then it is a model (see {@link MatronProps}). */
    static String state(String block) {
        return block.endsWith("froglight") ? block + "[axis=y]" : block;
    }

    private void parasol(int x, int z) {
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++)
                if (Math.abs(dx) + Math.abs(dz) < 2)
                    c.fill(1, dx == 0 && dz == 0 ? CAP : 1, x + dx, z + dz, "mushroom_stem");
        for (int dx = -4; dx <= 4; dx++)
            for (int dz = -4; dz <= 4; dz++)
                for (int h = 0; h < LAYERS; h++) {
                    String block = cap(dx, h, dz);
                    if (block != null) c.set(x + dx, CAP + h, z + dz, state(block));
                }
    }

    /** A basin so shallow that nobody has to climb out of it. */
    private void spring(int x, int z) {
        for (int dx = -3; dx <= 3; dx++)
            for (int dz = -3; dz <= 3; dz++) {
                double far = Math.hypot(dx, dz), kind = random(x + dx, z + dz, seed + 31);
                if (far < MatronFight.BASIN + .35) {
                    c.set(x + dx, -1, z + dz, "prismarine");
                    c.set(x + dx, 0, z + dz, "prismarine_brick_slab[type=bottom,waterlogged=true]");
                } else if (far < MatronFight.BASIN + 1.1)
                    c.set(
                            x + dx,
                            0,
                            z + dz,
                            kind < .5 ? "mossy_cobblestone" : kind < .8 ? "prismarine_bricks" : "calcite");
            }
        c.set(x, 0, z, "sea_lantern");
    }

    // ---------------------------------------------------------------- what everybody needs

    /** The way the party has come: a passage under roots. */
    private void passage() {
        for (int x = -3; x <= 3; x++)
            for (int z = 21; z <= 32; z++) {
                int high = 6 - (Math.abs(x) == 3 ? 2 : Math.abs(x) == 2 ? 1 : 0);
                c.fill(1, high, x, z, WildCanvas.AIR);
                c.set(x, 0, z, random(x, z, seed + 32) < .5 ? "podzol" : "moss_block");
                for (int h = high + 1; h <= 8; h++)
                    c.add(x, h, z, h == high + 1 ? "spruce_wood[axis=x]" : rock(x, h, z));
                if (z == 32) c.fill(1, high, x, z, "black_concrete");
            }
        for (int side = -1; side <= 1; side += 2)
            for (int z = 22; z <= 32; z++) for (int h = 1; h <= 8; h++) c.add(side * 4, h, z, rock(side * 4, h, z));
    }

    /** Nothing may stand on the ground people fight on; the caps of the forest reach over it high up. */
    private void clear() {
        for (int x = -21; x <= 21; x++)
            for (int z = -21; z <= 21; z++)
                if (Math.hypot(x, z) <= GLADE.side)
                    c.fill(1, Math.hypot(x, z) < 15 ? WildCanvas.HIGH : 11, x, z, WildCanvas.AIR);
    }

    private void edge() {
        for (int x = -22; x <= 22; x++)
            for (int z = -22; z <= 22; z++) {
                if (Math.hypot(x, z) <= GLADE.side) continue;
                boolean next = false;
                for (int dx = -1; dx <= 1; dx++)
                    for (int dz = -1; dz <= 1; dz++) next |= Math.hypot(x + dx, z + dz) <= GLADE.side;
                if (next) for (int h = 1; h <= WALL; h++) c.add(x, h, z, "barrier");
            }
    }

    private void light() {
        // The dead tree would be a black shape at night.
        for (int h = 5; h <= 33; h += 7)
            for (int side = -1; side <= 1; side++)
                c.add(side * 9, h, TREE + 14 - Math.abs(side) * 3, "light[level=15]");
        for (int x = -20; x <= 20; x += 4)
            for (int z = -20; z <= 20; z += 4) if (GLADE.edge(x, z) < -.6) c.add(x, 3, z, "light[level=15]");
        for (int x = -36; x <= 36; x += 6)
            for (int z = -42; z <= 42; z += 6) {
                int top = c.top(x, z);
                if (GLADE.wall(x, z) > 1 && top < 24) c.add(x, top + 2, z, "light[level=12]");
            }
    }
}
