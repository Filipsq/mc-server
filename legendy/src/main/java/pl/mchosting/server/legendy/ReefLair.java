package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Lair.REEF;
import static pl.mchosting.server.legendy.Wilds.noise;
import static pl.mchosting.server.legendy.Wilds.random;

/**
 * Builds the lair of the crowned crab: a beach at the end of a lagoon, shut in by high cliffs of coral. In the north,
 * behind the water, stands the open shell of a giant scallop with a pearl in it, his throne, between the columns of a
 * sunken palace. In the west a ship has been thrown on the rocks, in the east corals grow like tables one over another.
 */
final class ReefLair {
    /** Height of the invisible wall round the beach: nobody climbs out or swims away. */
    private static final int WALL = 9;
    /** So far round the beach the rocks are no higher than a step: his legs and claws reach over them. */
    private static final double SHELF = 3.4;
    /** The deepest layer of the bed of the lagoon. */
    private static final int DEEP = -9;
    /** The middle of the lagoon, and how far it reaches to the sides and to the north. */
    private static final double BAY = -26, WIDE = 25.5, LONG = 12.4;

    private final WildCanvas c = new WildCanvas();
    private final int seed;

    private ReefLair(int level) {
        seed = level * 100 + 41;
    }

    static WildCanvas build(int level) {
        ReefLair b = new ReefLair(level);
        b.land();
        b.falls();
        b.throne();
        b.palace();
        b.ship();
        b.tables();
        b.gardens();
        b.passage();
        b.clear();
        for (double[] at : EmperorFight.VENTS) b.vent((int) Math.rint(at[0]), (int) Math.rint(at[1]));
        b.edge();
        b.light();
        return b.c;
    }

    // ---------------------------------------------------------------- the lagoon, the beach and the cliffs

    /** How many blocks a spot is away from the shore, positive in the lagoon. */
    private double water(double x, double z) {
        double bay = (1 - Math.hypot(x / WIDE, (z - BAY) / LONG)) * LONG;
        double strait = Math.min(14.9 - Math.abs(x), Math.min(REEF.north - z, z + 24));
        return Math.max(bay + 1.2 * (noise(x, z, 6, seed + 1) - .5), strait);
    }

    private boolean wet(double x, double z) {
        return z < REEF.north && !REEF.inside(x, z) && water(x, z) > 0;
    }

    /** The bed falls away from the beach, and less fast from the rocks. */
    private int bed(int x, int z) {
        double from = Math.min((REEF.north - z) * .42, 1 + water(x, z) * .9);
        return Math.max(DEEP, (int) Math.round(-1 - from - .8 * noise(x, z, 5, seed + 2)));
    }

    /** How far a spot on dry land is from the open beach and from the water. */
    private double out(double x, double z) {
        return z < REEF.north ? Math.min(-water(x, z), Math.hypot(x, z) - REEF.side) : REEF.edge(x, z);
    }

    private int height(int x, int z) {
        double d = out(x, z) - 1.8 * noise(x, z, 5, seed + 3);
        if (d < SHELF - 1.8) return noise(x, z, 3, seed + 4) > .56 ? 1 : 0;
        double hills = .65 * noise(x, z, 12, seed + 5) + .35 * noise(x, z, 5, seed + 6);
        double climb = Math.clamp((d - 1) / 12, 0, 1), north = Math.clamp((-z - 8) / 26.0, 0, 1);
        double south = Math.clamp(z / 26.0, 0, 1);
        double h = 3 + climb * (17 + 11 * north - 4 * south) * (.55 + .8 * hills);
        // Behind the throne they go straight up: nobody sees what is beyond them.
        double back = Math.clamp((-z - 35 - 2 * noise(x, z, 4, seed + 23)) / 4, 0, 1);
        h = Math.max(h, back * (25 + 9 * hills + 3 * Math.cos(x / 9.0)));
        // Coral breaks in ledges.
        double ledge = 4 * Math.floor(h / 4) + Math.min(4, 2.2 * (h - 4 * Math.floor(h / 4)));
        return Math.clamp((int) ledge, 2, 40);
    }

    private void land() {
        for (int x = -WildCanvas.HALF_X; x < WildCanvas.HALF_X; x++)
            for (int z = -WildCanvas.HALF_Z; z < WildCanvas.HALF_Z; z++) {
                if (REEF.inside(x, z)) {
                    c.fill(DEEP, -1, x, z, "sandstone");
                    c.set(x, 0, z, sand(x, z));
                    continue;
                }
                if (wet(x, z)) {
                    int bed = bed(x, z);
                    c.fill(DEEP - 1, bed - 1, x, z, "sandstone");
                    c.set(x, bed, z, seabed(x, z));
                    c.fill(bed + 1, 0, x, z, "water");
                    continue;
                }
                int top = height(x, z);
                for (int h = DEEP - 1; h <= top; h++) c.set(x, h, z, rock(x, h, z));
                if (top <= 1) c.set(x, top, z, shore(x, z));
                else if (random(x, z, seed + 7) < .8) c.set(x, top, z, crust(x, z));
            }
    }

    /** The beach: ripples that follow the water, and wet sand where the waves run out. */
    private String sand(int x, int z) {
        double from = z - REEF.north, bend = 5 * noise(x, z, 14, seed + 8);
        if (from < 2.2 + 1.6 * noise(x, 0, 4, seed + 9)) return random(x, z, seed + 10) < .8 ? "sandstone" : "sand";
        int ripple = Math.floorMod((int) Math.floor(z + bend + .25 * x), 5);
        if (ripple == 0 && noise(x, z, 5, seed + 11) > .36) return "smooth_sandstone";
        return ripple == 1 && noise(x, z, 4, seed + 12) > .66 ? "sandstone" : "sand";
    }

    private String seabed(int x, int z) {
        double patch = noise(x, z, 5, seed + 13);
        if (patch > .72) return coral(noise(x, z, 9, seed + 14));
        return patch < .2 ? "prismarine" : "sand";
    }

    /** Low plates of old coral round the beach. */
    private String shore(int x, int z) {
        double patch = noise(x, z, 4, seed + 15);
        return patch > .74
                ? coral(noise(x, z, 7, seed + 14))
                : patch > .5 ? "calcite" : patch > .3 ? "sandstone" : "sand";
    }

    private static String coral(double kind) {
        return kind < .36
                ? "tube_coral_block"
                : kind < .5 ? "bubble_coral_block" : kind < .64 ? "brain_coral_block" : "horn_coral_block";
    }

    /** Old reef in layers, and living coral on it in broad patches: blue below, violet and pink above, and moss on top. */
    private String rock(int x, int h, int z) {
        double alive = noise(x + .7 * h, z - .4 * h, 7, seed + 16) + .22 * (noise(x + h, z + h, 3, seed + 17) - .5);
        if (h > 0 && alive > .6) {
            double kind =
                    h / 26.0 + .5 * (noise(x, z + .5 * h, 10, seed + 18) - .5) + .08 * random(x, z + 31 * h, seed + 19);
            return kind < .2
                    ? "tube_coral_block"
                    : kind < .36
                            ? "blue_terracotta"
                            : kind < .55 ? "brain_coral_block" : kind < .72 ? "magenta_terracotta" : "moss_block";
        }
        int layer = (int) Math.floor((h + 4 * noise(x, z, 13, seed + 20)) / 2.4);
        if (random(x * 3 + h, z * 5 - h, seed + 21) < .05) return "calcite";
        return switch (Math.floorMod(layer, 4)) {
            case 0 -> "dark_prismarine";
            case 2 -> "prismarine_bricks";
            default -> "prismarine";
        };
    }

    private String crust(int x, int z) {
        double patch = noise(x, z, 6, seed + 22);
        return patch > .62 ? "moss_block" : patch > .4 ? "sand" : "prismarine";
    }

    // ---------------------------------------------------------------- behind the water

    /** Two falls that come down over the cliffs on both sides of the throne. */
    private void falls() {
        for (int side = -1; side <= 1; side += 2)
            for (int d = -2; d <= 2; d++) {
                int x = side * 21 + d, top = 24 + (Math.abs(d) < 2 ? 1 : 0), face = 0;
                for (int z = -30; z > -WildCanvas.HALF_Z && face == 0; z--) if (!wet(x, z)) face = z;
                for (int h = 1; h <= top; h++) {
                    c.set(x, h, face, "water[level=8]");
                    c.set(x, h, face - 1, h % 7 == 0 ? "sea_lantern" : "dark_prismarine");
                    for (int z = face + 1; z <= face + 4; z++) if (!wet(x, z)) c.set(x, h, z, WildCanvas.AIR);
                }
            }
    }

    /** How far the shell reaches from its hinge, and the plane of its rim. */
    private static final double SHELL = 15.5;

    private static final int RIM = -36;

    private void throne() {
        for (int x = -18; x <= 18; x++) {
            for (int z = -43; z <= -28; z++) {
                // The lower half lies in the water before it.
                double far = Math.hypot(x, z + 37), angle = Math.atan2(x, z + 37);
                if (z >= -37 && far < 9.5 * scallop(angle)) {
                    c.fill(DEEP, 0, x, z, "calcite");
                    c.set(x, 1, z, rib(angle, far > 8.4 * scallop(angle), far));
                }
            }
            for (int h = 1; h <= 20; h++) {
                double far = Math.hypot(x, h - 1), angle = Math.atan2(x, h - 1), rim = SHELL * scallop(angle);
                if (Math.abs(angle) > 1.5 || far > rim) continue;
                // It is hollow: the middle lies deeper than the rim.
                int z = RIM - (int) Math.round(4.5 * (1 - Math.pow(far / rim, 2)));
                for (int front = z + 1; front <= RIM + 6; front++) if (h > 1) c.set(x, h, front, WildCanvas.AIR);
                c.set(x, h, z, rib(angle, far > rim - 1.4, far));
                c.set(x, h, z - 1, "calcite");
            }
        }
        for (int x = -3; x <= 3; x++)
            for (int h = 2; h <= 7; h++)
                for (int z = -39; z <= -32; z++)
                    if (Math.sqrt(x * x + (h - 3.7) * (h - 3.7) + (z + 35) * (z + 35)) < 2.3)
                        c.set(x, h, z, "pearlescent_froglight[axis=y]");
    }

    /** The rim is wavy, as far as the ribs go. */
    private static double scallop(double angle) {
        return .93 + .07 * Math.abs(Math.cos(angle * 5.5));
    }

    private static String rib(double angle, boolean rim, double far) {
        if (rim) return "white_wool";
        double groove = Math.abs(Math.cos(angle * 5.5));
        return groove < .45 ? "brain_coral_block" : far < 5 ? "white_wool" : "pink_wool";
    }

    /** What the sea has left of the palace: columns, two of them still with their beam. */
    private void palace() {
        column(-17, -31, 17, true);
        column(17, -31, 17, true);
        column(-22, -24, 11, false);
        column(22, -24, 15, true);
        column(-12, -39, 21, true);
        column(12, -39, 21, true);
        for (int d = 11; d <= 18; d++)
            for (int side = -1; side <= 1; side += 2)
                for (int w = -1; w <= 1; w++) {
                    // A beam from the front column to the one behind it.
                    int x = side * (int) Math.round(17 - (d - 11) * 5 / 7.0), z = -31 - (d - 11) * 8 / 7;
                    c.set(x + w, 18, z, "dark_prismarine");
                    c.set(x + w, 19, z, "prismarine_bricks");
                }
        // One has fallen and lies in the shallow water.
        for (int d = 0; d < 9; d++)
            for (int dy = -1; dy <= 1; dy++)
                for (int dz = -1; dz <= 1; dz++)
                    if (Math.abs(dy) + Math.abs(dz) < 2)
                        c.set(-19 + d, dy, -20 + dz - d / 4, d % 4 == 3 ? "dark_prismarine" : "prismarine_bricks");
    }

    private void column(int x, int z, int tall, boolean whole) {
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -2; dz <= 2; dz++) {
                int far = Math.abs(dx) + Math.abs(dz), wide = Math.max(Math.abs(dx), Math.abs(dz));
                if (far < 4) c.fill(DEEP, 1, x + dx, z + dz, "dark_prismarine");
                if (wide <= 1) {
                    int top = whole ? tall : tall - (int) (3 * random(x + dx, z + dz, seed + 30));
                    for (int h = 2; h <= top; h++)
                        c.set(
                                x + dx,
                                h,
                                z + dz,
                                far == 2 && h % 5 == 0
                                        ? "sea_lantern"
                                        : h % 5 == 0 ? "dark_prismarine" : "prismarine_bricks");
                }
                if (whole && far < 4)
                    c.set(x + dx, tall + 1, z + dz, wide == 2 ? "dark_prismarine" : "prismarine_bricks");
            }
    }

    // ---------------------------------------------------------------- the ship

    /** The middle of the wreck, half its length, and how high its deck is over its keel. */
    private static final int WRECK_X = -29, WRECK_Z = -1, HALF = 14, DECK = 8;

    /** Thrown on the rocks, it leans over the beach; half of its planks are gone, and the ribs show. */
    private void ship() {
        // The rocks have broken under it.
        for (int x = -39; x <= -24; x++)
            for (int z = WRECK_Z - HALF - 2; z <= WRECK_Z + HALF + 2; z++) {
                double hole = 1 - Math.hypot((x - WRECK_X) / 9.5, (z - WRECK_Z) / (HALF + 2.5));
                if (hole <= 0 || REEF.edge(x, z) < SHELF) continue;
                c.fill(3, WildCanvas.HIGH, x, z, WildCanvas.AIR);
                c.set(x, 2, z, random(x, z, seed + 31) < .5 ? "sand" : "prismarine");
            }
        for (int z = -HALF; z <= HALF; z++)
            for (int h = 0; h <= DECK + 4; h++) {
                double t = z / (HALF + .5), beam = 5.6 * Math.pow(1 - Math.pow(Math.abs(t), z < 0 ? 2.2 : 4), .75);
                // The stern is higher, and the bow rises a little too.
                double deck = DECK + (z > 7 ? 4 : z < -10 ? 1.5 : 0);
                if (h > deck) continue;
                double half = beam * Math.sqrt(Math.min(1, (h + .6) / 6.5));
                int lean = (int) Math.round(WRECK_X + .32 * (h - 3));
                for (int side = -1; side <= 1; side += 2) {
                    boolean rib = Math.floorMod(z, 4) == 0, rail = h >= deck - .5;
                    boolean gone = noise(z + 40 * side, h * 1.4, 4, seed + 32) > (side > 0 ? .5 : .62) && !rail;
                    int from = (int) Math.round(half);
                    if (rib) c.set(lean + side * from, 3 + h, WRECK_Z + z, "dark_oak_log[axis=y]");
                    else if (!gone) c.set(lean + side * from, 3 + h, WRECK_Z + z, plank(z, h, rail));
                }
                if (h == 0) for (int x = -1; x <= 1; x++) c.set(lean + x, 3, WRECK_Z + z, "dark_oak_planks");
                if (h == (int) deck - 1)
                    for (int x = -(int) half + 1; x < (int) half; x++)
                        if (random(x, z, seed + 33) < .72) c.set(lean + x, 3 + h, WRECK_Z + z, "spruce_planks");
            }
        mast(-3, 19);
        mast(7, 11);
        // What is left of the bowsprit.
        for (int d = 0; d < 7; d++) c.set(WRECK_X + 2, 12 + d / 2, WRECK_Z - HALF - d, "stripped_dark_oak_log[axis=z]");
    }

    private String plank(int z, int h, boolean rail) {
        if (rail) return "stripped_spruce_log[axis=z]";
        return h % 3 == 0
                ? "spruce_planks"
                : random(z, h, seed + 34) < .12 ? "stripped_spruce_log[axis=z]" : "dark_oak_planks";
    }

    /** It leans with the ship, and rags of its sail hang on the yard. */
    private void mast(int z, int tall) {
        for (int h = 0; h < tall; h++)
            c.set(WRECK_X + (int) Math.round(.32 * (h + 2)), 6 + h, WRECK_Z + z, "stripped_dark_oak_log[axis=y]");
        int yard = 6 + tall - 4, x = WRECK_X + (int) Math.round(.32 * (tall - 2)) + 1;
        if (tall < 15) return;
        for (int d = -7; d <= 7; d++) {
            c.set(x, yard, WRECK_Z + z + d, "stripped_dark_oak_log[axis=z]");
            int torn = (int) (3 + 7 * noise(d, 0, 3, seed + 35));
            for (int h = 1; h <= torn; h++)
                c.set(x, yard - h, WRECK_Z + z + d, (d + h) % 6 == 0 ? "light_gray_wool" : "white_wool");
        }
    }

    // ---------------------------------------------------------------- the corals

    /** In the east they grow like tables, one over another. */
    private void tables() {
        table(27, -9, 9, 6.5, "bubble_coral_block", "blue_terracotta");
        table(29, 3, 13, 7.5, "brain_coral_block", "magenta_terracotta");
        table(25, 1, 6, 4.2, "horn_coral_block", "calcite");
        table(26, 13, 9, 5.5, "tube_coral_block", "dark_prismarine");
        table(-25, 17, 8, 5, "brain_coral_block", "magenta_terracotta");
        table(-27, -19, 10, 5, "bubble_coral_block", "blue_terracotta");
    }

    private void table(int x, int z, int tall, double wide, String top, String below) {
        for (int dx = -9; dx <= 9; dx++)
            for (int dz = -9; dz <= 9; dz++) {
                double far = Math.hypot(dx, dz), rim = wide - 1.2 * noise(x + dx, z + dz, 3, seed + 40);
                if (REEF.edge(x + dx, z + dz) < .8) continue;
                if (far < rim) {
                    c.set(x + dx, tall, z + dz, top);
                    if (far < rim - 2) c.set(x + dx, tall - 1, z + dz, below);
                }
                // The stem widens towards the plate.
                for (int h = 2; h < tall - 1; h++)
                    if (far < 1.1 + Math.max(0, h - tall + 4) * .7) c.set(x + dx, h, z + dz, below);
            }
    }

    private void gardens() {
        // Fans and sponges wherever a ledge has room for them.
        for (int i = 0; i < 260; i++) {
            int x = (int) (random(i, 1, seed + 41) * 78) - 39, z = (int) (random(i, 2, seed + 42) * 86) - 43;
            int h = c.top(x, z);
            if (out(x, z) < SHELF + 1 || h < 2 || h > 26 || wood(c.get(x, h, z))) continue;
            double kind = random(i, 3, seed + 43);
            if (kind < .16 && h > 11) WildFlora.grow(c, 1, x, h, z, .5, seed);
            else if (kind < .5) fan(x, h, z, 4 + (int) (4 * random(i, 4, seed + 44)), kind < .33);
            else if (kind < .8) sponge(x, h, z, 3 + (int) (4 * random(i, 5, seed + 45)));
        }
        // Clams that lie open round the beach.
        clam(-19, 13, 1);
        clam(20, 10, -1);
        clam(16, 17, -1);
        clam(-22, -10, 1);
    }

    private static boolean wood(String block) {
        return block.contains("oak") || block.contains("spruce") || block.contains("wool") || block.contains("jungle");
    }

    /** A sea fan: flat, with branches that part more and more. */
    private void fan(int x, int h, int z, int tall, boolean warm) {
        boolean along = random(x, z, seed + 46) < .5;
        for (int y = 1; y <= tall; y++)
            for (int d = -y; d <= y; d++) {
                double far = Math.hypot(d * 1.15, y - 1);
                if (far > tall - .4 || Math.abs(d) > .5 && Math.floorMod(d + (d < 0 ? -y : y), 2) == 0 && y < tall - 1)
                    continue;
                boolean tip = far > tall - 1.7;
                c.add(
                        x + (along ? d : 0),
                        h + y,
                        z + (along ? 0 : d),
                        warm
                                ? tip ? "yellow_concrete" : "orange_concrete"
                                : tip ? "pink_concrete" : "magenta_concrete");
            }
    }

    /** Hollow pipes, a few beside each other. */
    private void sponge(int x, int h, int z, int tall) {
        for (int k = 0; k < 3; k++) {
            int px = x + (k == 1 ? 2 : k == 2 ? -1 : 0), pz = z + (k == 2 ? 2 : 0), top = tall - k;
            if (REEF.edge(px, pz) < SHELF + 1) continue;
            for (int dx = -1; dx <= 1; dx++)
                for (int dz = -1; dz <= 1; dz++)
                    if (Math.abs(dx) + Math.abs(dz) == 1)
                        for (int y = 1; y <= top; y++)
                            c.add(px + dx, h + y, pz + dz, y == top ? "light_blue_terracotta" : "blue_terracotta");
        }
    }

    /** An open clam with a pearl; it looks to the middle of the beach. */
    private void clam(int x, int z, int way) {
        if (REEF.edge(x, z) < 1.5) {
            double far = Math.hypot(x, z), k = (REEF.side + 2.4) / far;
            x = (int) Math.round(x * k);
            z = (int) Math.round(z * k);
        }
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dz) == 2 && dx != 0) continue;
                c.set(x + dx, 1, z + dz, "calcite");
                if (dx == -way) c.fill(2, Math.abs(dz) == 1 ? 3 : 2, x + dx, z + dz, "calcite");
                if (dx == 0 && Math.abs(dz) < 2) c.set(x, 1, z + dz, "brain_coral_block");
            }
        c.set(x, 2, z, "pearlescent_froglight[axis=y]");
    }

    // ---------------------------------------------------------------- what everybody needs

    /** The way the party has come: a passage under an arch of coral. */
    private void passage() {
        for (int x = -3; x <= 3; x++)
            for (int z = 21; z <= 32; z++) {
                int high = 6 - (Math.abs(x) == 3 ? 2 : Math.abs(x) == 2 ? 1 : 0);
                c.fill(1, high, x, z, WildCanvas.AIR);
                c.set(x, 0, z, "sand");
                for (int h = high + 1; h <= 8; h++) c.add(x, h, z, rock(x, h, z));
                if (z == 32) c.fill(1, high, x, z, "black_concrete");
            }
        for (int side = -1; side <= 1; side += 2)
            for (int z = 22; z <= 32; z++) for (int h = 1; h <= 8; h++) c.add(side * 4, h, z, rock(side * 4, h, z));
    }

    /** Nothing may stand on the ground people fight on. */
    private void clear() {
        for (int x = -21; x <= 21; x++)
            for (int z = -15; z <= 21; z++) if (REEF.inside(x, z)) c.fill(1, 14, x, z, WildCanvas.AIR);
    }

    /** A dark mouth in a crust of what the hot water has left there. */
    private void vent(int x, int z) {
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -2; dz <= 2; dz++) {
                double far = Math.hypot(dx, dz), crust = random(x + dx, z + dz, seed + 24);
                String block = null;
                if (far < 1.2) block = far < .5 ? "black_concrete" : "blackstone";
                else if (far < 1.5) block = crust < .5 ? "blackstone" : "tuff";
                else if (far < 2.3) block = crust < .5 ? "tuff" : crust < .85 ? "calcite" : null;
                if (block != null) c.set(x + dx, 0, z + dz, block);
            }
    }

    private void edge() {
        for (int x = -22; x <= 22; x++)
            for (int z = -17; z <= 22; z++) {
                if (REEF.inside(x, z)) continue;
                boolean next = false;
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) next |= REEF.inside(x + dx, z + dz);
                if (next) for (int h = 1; h <= WALL; h++) c.add(x, h, z, "barrier");
            }
    }

    private void light() {
        for (int x = -20; x <= 20; x += 4)
            for (int z = -14; z <= 20; z += 4) if (REEF.edge(x, z) < -.6) c.add(x, 3, z, "light[level=15]");
        for (int x = -36; x <= 36; x += 6)
            for (int z = -42; z <= 42; z += 6) {
                int top = c.top(x, z);
                if (REEF.edge(x, z) > 1 && top < 24) c.add(x, top + 2, z, "light[level=13]");
            }
    }
}
