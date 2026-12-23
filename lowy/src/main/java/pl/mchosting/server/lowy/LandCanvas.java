package pl.mchosting.server.lowy;

import java.util.Locale;
import java.util.function.BiPredicate;
import java.util.function.DoubleUnaryOperator;
import java.util.random.RandomGenerator;
import java.util.random.RandomGeneratorFactory;

/**
 * The blocks of one zone of the tunnel while its {@link Land} is being drawn. {@code x} runs across the tunnel from
 * {@code -SIDE} to {@code SIDE}, {@code y} is the height over the floor block (0) and {@code z} the way in from the
 * zone's gate. Blocks are named as in Minecraft's commands: {@code oak_log[axis=x]}.
 *
 * <p>Whatever a land draws, the way of the hunters' cameras and shots through the middle stays open.
 */
final class LandCanvas {

    /** The tunnel is this wide to each side of its middle; the walls are one block further. */
    static final int SIDE = Layout.FIELD_MAX_X;

    static final int WALL = SIDE + 1;
    /** Things behind a wall of glass may reach this far. */
    private static final int REACH = WALL + 3;

    static final int DEPTH = Layout.ZONE_DEPTH;
    private static final int GATE = Layout.GATE_DEPTH;
    static final int CEILING = Layout.TUNNEL_TOP_Y - Layout.FIELD_Y;
    /** Something may stand on the ceiling, like water on glass. */
    private static final int HIGHEST = CEILING + 2;

    static final int DEEPEST = -10;

    /** The open way: so far to both sides of the middle, from the first to the last of these heights. */
    static final int OPEN_SIDE = 11;

    static final int OPEN_FROM = 5;
    static final int OPEN_TO = 14;

    static final String AIR = "air";
    /** Holds arrows and cameras in, and nobody sees it: the open sky. */
    static final String SKY = "barrier";

    /** Parts of names of blocks that let one see the block behind them. */
    private static final String[] SEE_THROUGH = {
        "leaves",
        "glass",
        "_slab",
        "_stairs",
        "fence",
        "_wall",
        "water",
        "lava",
        "lantern",
        "carpet",
        "torch",
        "chain",
        "bars",
        "rod",
        "barrier",
        "roots",
        "sprouts",
        "door",
        "campfire",
        "candle",
        "coral_fan",
        "pointed_",
        "[layers",
        "cluster",
        "_bud",
        "azalea",
        "bamboo",
        "cactus",
        "scaffolding",
        "bell",
        "chorus",
        "portal",
        "vine",
        "lichen",
        "button",
        "ladder",
        "rail",
        "sign",
        "banner",
        "egg",
        "_head",
        "skull",
        "pot",
        "cauldron",
        "anvil",
        "hopper",
        "moss_carpet",
        "hanging",
        "cobweb",
        "path",
        "farmland",
        "blossom",
        "spawner",
        "shelf",
        "_bed",
        "lectern",
        "dripleaf",
        "frog",
        "pickle",
        "kelp",
        "seagrass",
        "mushroom_plant",
        "lightning",
        "conduit",
        "beacon",
        "grate",
        "heavy_core",
        "composter",
        "stonecutter",
        "brewing",
        "enchanting",
        "sensor",
        "shrieker",
        "vault"
    };

    /** Whole names of small plants. */
    private static final java.util.Set<String> PLANTS = java.util.Set.of(
            "short_grass",
            "tall_grass",
            "fern",
            "large_fern",
            "dead_bush",
            "bush",
            "firefly_bush",
            "short_dry_grass",
            "tall_dry_grass",
            "dandelion",
            "poppy",
            "cornflower",
            "azure_bluet",
            "allium",
            "oxeye_daisy",
            "red_tulip",
            "orange_tulip",
            "white_tulip",
            "pink_tulip",
            "lily_of_the_valley",
            "blue_orchid",
            "wither_rose",
            "torchflower",
            "sunflower",
            "lilac",
            "rose_bush",
            "peony",
            "pink_petals",
            "wildflowers",
            "leaf_litter",
            "red_mushroom",
            "brown_mushroom",
            "crimson_fungus",
            "warped_fungus",
            "lily_pad",
            "wheat",
            "sugar_cane",
            "sweet_berry_bush",
            "cactus_flower",
            "closed_eyeblossom",
            "open_eyeblossom",
            "pumpkin_stem",
            "carrots",
            "potatoes",
            "beetroots",
            "nether_wart",
            "pitcher_plant",
            "snow");

    private final String[] cells = new String[(2 * REACH + 1) * (HIGHEST - DEEPEST + 1) * DEPTH];
    private final int[] ground = new int[(2 * SIDE + 1) * DEPTH];

    /** The wall with the room of a machine: -1 west, 1 east, 0 for a zone without one. */
    final int machine;

    final RandomGenerator random;
    final Noise noise;

    LandCanvas(long seed, int machine) {
        this.machine = machine;
        random = RandomGeneratorFactory.of("L64X128MixRandom").create(seed);
        noise = new Noise(seed);
    }

    // ---- blocks ----

    private static boolean inside(int x, int y, int z) {
        return Math.abs(x) <= REACH && y >= DEEPEST && y <= HIGHEST && z >= 0 && z < DEPTH;
    }

    /** The way through the middle that nothing may stand in. */
    static boolean open(int x, int y) {
        return Math.abs(x) <= OPEN_SIDE && y >= OPEN_FROM && y <= OPEN_TO;
    }

    /** The same strip that {@link Machine#blocks} clears: the opening of the room and its big sign are seen there. */
    private boolean beforeMachine(int x, int y, int z) {
        return machine != 0
                && x * machine < WALL
                && x * machine >= WALL - Machine.CLEARING
                && y >= Machine.FLOOR_Y - Layout.FIELD_Y
                && y <= Machine.CEILING_Y + Machine.CLEARING_ABOVE - Layout.FIELD_Y
                && Math.abs(z - Lands.MACHINE_Z) <= Machine.HALF_WIDTH + Machine.CLEARING_SIDE;
    }

    /** True around the room of a machine, where nothing big should hide it. */
    boolean nearMachine(int x, int z) {
        return machine != 0 && x * machine > 4 && Math.abs(z - Lands.MACHINE_Z) < 14;
    }

    private static int cell(int x, int y, int z) {
        return ((x + REACH) * DEPTH + z) * (HIGHEST - DEEPEST + 1) + y - DEEPEST;
    }

    /** Puts a block; one outside the zone, in the open way or before a machine is left out. */
    void set(int x, int y, int z, String block) {
        if (!inside(x, y, z)) return;
        cells[cell(x, y, z)] = AIR.equals(block) || open(x, y) || beforeMachine(x, y, z) ? null : block;
    }

    /** Puts a block only where there is none. */
    void add(int x, int y, int z, String block) {
        if (get(x, y, z) == null) set(x, y, z, block);
    }

    /** The block, or null for air. */
    String get(int x, int y, int z) {
        return inside(x, y, z) ? cells[cell(x, y, z)] : null;
    }

    static String name(String block) {
        int states = block.indexOf('[');
        return states < 0 ? block : block.substring(0, states);
    }

    /** True for blocks that hide everything behind them. */
    static boolean opaque(String block) {
        if (block == null || PLANTS.contains(name(block))) return false;
        for (String part : SEE_THROUGH) {
            if (block.contains(part)) return false;
        }
        return true;
    }

    // ---- the ground ----

    /** What the ground is made of: {@code depth} 0 is its top, {@code top} its height there. */
    interface Soil {
        String at(int x, int y, int z, int depth, int top);
    }

    /** Raises the ground of the whole zone, down to two blocks under the lowest one around. */
    void ground(Land land, Soil soil) {
        for (int x = -SIDE; x <= SIDE; x++) {
            for (int z = 0; z < DEPTH; z++) ground[(x + SIDE) * DEPTH + z] = Lands.height(land, machine, x, z);
        }
        for (int x = -SIDE; x <= SIDE; x++) {
            for (int z = 0; z < DEPTH; z++) {
                int top = top(x, z);
                int low = Math.min(
                        top, Math.min(Math.min(top(x - 1, z), top(x + 1, z)), Math.min(top(x, z - 1), top(x, z + 1))));
                for (int y = Math.max(DEEPEST, Math.min(low, 0) - 2); y <= top; y++)
                    set(x, y, z, soil.at(x, y, z, top - y, top));
            }
        }
    }

    /** Height of the ground, without the things standing on it. */
    int top(int x, int z) {
        return ground[(Math.clamp(x, -SIDE, SIDE) + SIDE) * DEPTH + Math.clamp(z, 0, DEPTH - 1)];
    }

    /** How steep the ground is: the biggest step to a neighbour. */
    int slope(int x, int z) {
        int top = top(x, z);
        int steep = Math.max(Math.abs(top(x - 1, z) - top), Math.abs(top(x + 1, z) - top));
        return Math.max(steep, Math.max(Math.abs(top(x, z - 1) - top), Math.abs(top(x, z + 1) - top)));
    }

    /** Lays a block over the ground in place of its top one. */
    void pave(int x, int z, String block) {
        if (Math.abs(x) <= SIDE) set(x, top(x, z), z, block);
    }

    /** Lays a winding strip along the zone, {@code half} blocks to each side of its middle, with ragged edges. */
    void trail(DoubleUnaryOperator middle, double half, String... blocks) {
        for (int z = 3; z < DEPTH; z++) {
            for (int x = -SIDE; x <= SIDE; x++) {
                if (Math.abs(x - middle.applyAsDouble(z)) > half + .8 * noise.at(x, z, 3.5)) continue;
                if (opaque(get(x, top(x, z), z))) pave(x, z, pickAt(x, 0, z, blocks));
            }
        }
    }

    /** Puts a plant on the ground, if nothing stands there. */
    void plant(int x, int z, String block) {
        int y = top(x, z);
        if (Math.abs(x) > SIDE || z < 3 || z >= DEPTH || get(x, y + 1, z) != null || !opaque(get(x, y, z))) return;
        String name = name(block);
        boolean tall = switch (name) {
            case "tall_grass", "large_fern", "sunflower", "lilac", "rose_bush", "peony", "pitcher_plant" -> true;
            default -> false;
        };
        set(x, y + 1, z, tall ? name + "[half=lower]" : block);
        if (tall) set(x, y + 2, z, name + "[half=upper]");
    }

    /** Plants something on about one block in {@code every} where {@code where} allows it. */
    void meadow(int every, BiPredicate<Integer, Integer> where, String... plants) {
        for (int x = -SIDE; x <= SIDE; x++) {
            for (int z = 3; z < DEPTH; z++) {
                if (random.nextInt(every) == 0 && where.test(x, z)) plant(x, z, pick(plants));
            }
        }
    }

    String pick(String... options) {
        return options[random.nextInt(options.length)];
    }

    double random(double from, double to) {
        return from + (to - from) * random.nextDouble();
    }

    // ---- shapes ----

    void box(int x1, int y1, int z1, int x2, int y2, int z2, String block) {
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
            for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++) {
                for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) set(x, y, z, block);
            }
        }
    }

    /** A column from the ground, or from below it on a slope, up to {@code y}. */
    void post(int x, int y, int z, String block) {
        for (int at = Math.min(top(x, z), y); at <= y; at++) set(x, at, z, block);
    }

    /** A round lump; {@code rough} from 0 (smooth) to 1 bends its skin. */
    void blob(double cx, double cy, double cz, double rx, double ry, double rz, double rough, String... blocks) {
        for (int x = (int) Math.floor(cx - rx - 1); x <= cx + rx + 1; x++) {
            for (int y = (int) Math.floor(cy - ry - 1); y <= cy + ry + 1; y++) {
                for (int z = (int) Math.floor(cz - rz - 1); z <= cz + rz + 1; z++) {
                    double far = Math.sqrt(square((x - cx) / rx) + square((y - cy) / ry) + square((z - cz) / rz));
                    if (far <= 1 + rough * .55 * noise.at(x, y, z, 3.1)) set(x, y, z, pickAt(x, y, z, blocks));
                }
            }
        }
    }

    /** Leaves in a round crown with a ragged edge; they never replace wood. */
    void crown(double cx, double cy, double cz, double wide, double high, String leaves) {
        for (int x = (int) Math.floor(cx - wide); x <= cx + wide + 1; x++) {
            for (int y = (int) Math.floor(cy - high); y <= cy + high + 1; y++) {
                for (int z = (int) Math.floor(cz - wide); z <= cz + wide + 1; z++) {
                    double far = Math.sqrt(square((x - cx) / wide) + square((y - cy) / high) + square((z - cz) / wide));
                    if (far <= .78 + .24 * noise.grain(x, y, z) + .12 * noise.at(x, y, z, 2.6)) add(x, y, z, leaves);
                }
            }
        }
    }

    /** A thick line that may get thinner: a branch, a root, a rib. */
    void line(double[] from, double[] to, double first, double last, String... blocks) {
        double length = Math.sqrt(square(to[0] - from[0]) + square(to[1] - from[1]) + square(to[2] - from[2]));
        int steps = Math.max(1, (int) Math.ceil(length * 2.2));
        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps;
            ball(
                    Noise.mix(from[0], to[0], t),
                    Noise.mix(from[1], to[1], t),
                    Noise.mix(from[2], to[2], t),
                    Noise.mix(first, last, t),
                    blocks);
        }
    }

    /** A smooth thick line through all points. */
    void curve(double first, double last, String[] blocks, double[]... points) {
        int steps = 0;
        for (int i = 1; i < points.length; i++) {
            steps += (int) Math.ceil(2.4
                    * Math.sqrt(square(points[i][0] - points[i - 1][0])
                            + square(points[i][1] - points[i - 1][1])
                            + square(points[i][2] - points[i - 1][2])));
        }
        for (int i = 0; i <= steps; i++) {
            double t = (double) i / Math.max(1, steps);
            double[] at = along(points, t);
            ball(at[0], at[1], at[2], Noise.mix(first, last, t), blocks);
        }
    }

    /** The place {@code t} (0 to 1) of the way along a smooth line through all points. */
    static double[] along(double[][] points, double t) {
        double at = Math.clamp(t, 0, 1) * (points.length - 1);
        int i = Math.min((int) at, points.length - 2);
        double u = at - i;
        double[] a = points[Math.max(0, i - 1)];
        double[] b = points[i];
        double[] c = points[i + 1];
        double[] d = points[Math.min(points.length - 1, i + 2)];
        double[] place = new double[3];
        for (int k = 0; k < 3; k++) {
            place[k] = .5
                    * (2 * b[k]
                            + (c[k] - a[k]) * u
                            + (2 * a[k] - 5 * b[k] + 4 * c[k] - d[k]) * u * u
                            + (3 * b[k] - a[k] - 3 * c[k] + d[k]) * u * u * u);
        }
        return place;
    }

    void ball(double cx, double cy, double cz, double radius, String... blocks) {
        if (radius < .75) {
            int x = (int) Math.round(cx);
            int y = (int) Math.round(cy);
            int z = (int) Math.round(cz);
            set(x, y, z, pickAt(x, y, z, blocks));
            return;
        }
        for (int x = (int) Math.ceil(cx - radius); x <= cx + radius; x++) {
            for (int y = (int) Math.ceil(cy - radius); y <= cy + radius; y++) {
                for (int z = (int) Math.ceil(cz - radius); z <= cz + radius; z++) {
                    if (square(x - cx) + square(y - cy) + square(z - cz) <= radius * radius)
                        set(x, y, z, pickAt(x, y, z, blocks));
                }
            }
        }
    }

    /** One of the blocks, in patches: the first most often. */
    String pickAt(int x, int y, int z, String... blocks) {
        if (blocks.length == 1) return blocks[0];
        double spot = (noise.at(x, y, z, 2.7) + 1) / 2 * .7 + .3 * noise.grain(x, y, z);
        double part = Math.clamp((spot - .3) / .5, 0, .999);
        return blocks[(int) (part * part * blocks.length)];
    }

    static double square(double value) {
        return value * value;
    }

    /** Rock that bulges from the side walls up to {@code deepest} blocks into the tunnel. */
    void bulge(double deepest, Soil rock) {
        for (int side = -1; side <= 1; side += 2) {
            for (int z = GATE; z < DEPTH; z++) {
                for (int y = 1; y < CEILING; y++) {
                    double swell = (noise.at(side * 90, y * 1.2, z, 7) + 1) / 2;
                    int deep = (int) Math.round(deepest * swell * swell + noise.at(side * 60, y, z, 2.5));
                    for (int depth = 0; depth < deep; depth++)
                        add(side * (WALL - deep + depth), y, z, rock.at(side * (WALL - deep + depth), y, z, depth, y));
                }
            }
        }
    }

    /** Where a hanging plant may hold on. */
    interface Hold {
        boolean on(String block);
    }

    /**
     * Hangs plants under about one block in {@code every} that {@code hold} accepts, up to {@code longest} blocks
     * down; {@code body} is all of a plant but its last block, {@code tip}.
     */
    void hang(int every, int longest, Hold hold, String body, String tip) {
        for (int x = -SIDE; x <= SIDE; x++) {
            for (int z = 3; z < DEPTH; z++) {
                for (int y = CEILING - 1; y > top(x, z) + 2; y--) {
                    String above = get(x, y + 1, z);
                    if (above == null || get(x, y, z) != null || !hold.on(name(above)) || random.nextInt(every) != 0)
                        continue;
                    int length = 1 + random.nextInt(longest);
                    for (int i = 0; i < length && get(x, y - i, z) == null && y - i > top(x, z) + 1; i++)
                        set(x, y - i, z, i == length - 1 ? tip : body);
                }
            }
        }
    }

    // ---- walls, sky and gate ----

    /** What the tunnel is closed with at a height of its wall or a place of its ceiling. */
    interface Cover {
        String at(int side, int y, int z);
    }

    void walls(Cover cover) {
        for (int side = -1; side <= 1; side += 2) {
            for (int z = 0; z < DEPTH; z++) {
                for (int y = DEEPEST; y < CEILING; y++) {
                    if (y >= -2 || top(side * SIDE, z) < 0) set(side * WALL, y, z, cover.at(side, y, z));
                }
            }
        }
    }

    /** The ceiling, from wall to wall; {@code at(x, y, z)} is asked for every block of it. */
    void ceiling(Cover cover) {
        for (int x = -WALL; x <= WALL; x++) {
            for (int z = 0; z < DEPTH; z++) set(x, CEILING, z, cover.at(x, CEILING, z));
        }
    }

    /** Height of the lowest rock over a place. */
    interface Vault {
        double at(int x, int z);
    }

    /** An uneven roof of rock from wall to wall. */
    void vault(Vault vault, Soil rock) {
        int[][] low = new int[2 * WALL + 1][DEPTH];
        for (int x = -WALL; x <= WALL; x++) {
            for (int z = 0; z < DEPTH; z++) {
                int y = (int) Math.round(vault.at(x, z));
                low[x + WALL][z] = Math.clamp(y, Math.abs(x) <= OPEN_SIDE ? OPEN_TO + 1 : 2, CEILING);
            }
        }
        for (int x = -WALL; x <= WALL; x++) {
            for (int z = 0; z < DEPTH; z++) {
                int from = low[x + WALL][z];
                int to = from;
                for (int side = -1; side <= 1; side += 2) {
                    to = Math.max(to, low[Math.clamp(x + side, -WALL, WALL) + WALL][z]);
                    to = Math.max(to, low[x + WALL][Math.clamp(z + side, 0, DEPTH - 1)]);
                }
                for (int y = from; y <= Math.min(CEILING, to + 1); y++) set(x, y, z, rock.at(x, y, z, y - from, from));
            }
        }
    }

    /** The opening of a gate: how far it reaches to each side of the middle at a height, 0 or less over its top. */
    interface Arch {
        double at(int y);

        /** Straight sides up to {@code shoulder}, then round up to {@code top}. */
        static Arch round(double half, double shoulder, double top) {
            return y -> y <= shoulder
                    ? half
                    : y >= top ? 0 : half * Math.sqrt(1 - LandCanvas.square((y - shoulder) / (top - shoulder)));
        }

        /** The same with a point at the top, like the windows of a cathedral. */
        static Arch pointed(double half, double shoulder, double top) {
            return y -> y <= shoulder ? half : half * (1 - Math.pow((y - shoulder) / (top - shoulder), 1.55));
        }

        /** Straight sides and a flat top with cut corners. */
        static Arch square(double half, double top, double corner) {
            return y -> y > top ? 0 : Math.min(half, half - corner + (top - y));
        }
    }

    /**
     * The gate the zone begins with: an arch in a wall three blocks thick.
     *
     * @param crest height of the ridge the arch is in, or {@link #CEILING} to close the tunnel all the way up
     */
    void gate(Arch arch, int crest, String frame, String lamp, String... wall) {
        for (int z = 0; z < Layout.GATE_DEPTH; z++) {
            boolean outer = z != 1;
            for (int x = -SIDE; x <= SIDE; x++) {
                int across = Math.abs(x);
                double ridge =
                        crest >= CEILING ? CEILING : Math.min(CEILING - 1, crest + 2.6 * noise.at(x, z * 1.5 + 200, 7));
                set(x, 0, z, across % 5 == 0 && z == 1 ? lamp : frame);
                for (int y = 1; y < CEILING; y++) {
                    double room = arch.at(y) - across;
                    boolean rim = room > 0 && (room <= 1.6 || arch.at(y + 2) <= across);
                    if (room > 0 && !(rim && outer)) {
                        set(x, y, z, AIR);
                    } else if (y > ridge) {
                        set(x, y, z, SKY);
                    } else if (rim) {
                        set(x, y, z, (y + across) % 7 == 3 ? lamp : frame);
                    } else {
                        set(x, y, z, pickAt(x, y, z, wall));
                    }
                }
            }
        }
    }

    // ---- the finished zone ----

    /** Where the blocks go, in the coordinates of map 0. */
    interface Sink {
        void set(int x, int y, int z, String block);
    }

    /** Hands over every block that somebody could see. */
    void copyTo(Zone zone, Sink sink) {
        int startZ = Layout.zoneStartZ(zone);
        for (int x = -REACH; x <= REACH; x++) {
            for (int z = 0; z < DEPTH; z++) {
                for (int y = DEEPEST; y <= HIGHEST; y++) {
                    String block = cells[cell(x, y, z)];
                    if (block != null && !hidden(x, y, z))
                        sink.set(x, Layout.FIELD_Y + y, startZ + z, joined(x, y, z, block));
                }
            }
        }
    }

    private boolean hidden(int x, int y, int z) {
        return y != 0
                && opaque(get(x - 1, y, z))
                && opaque(get(x + 1, y, z))
                && opaque(get(x, y - 1, z))
                && opaque(get(x, y + 1, z))
                && opaque(get(x, y, z - 1))
                && opaque(get(x, y, z + 1));
    }

    /** Fences, bars and panes reach for their neighbours; blocks placed by the map do not do it by themselves. */
    private String joined(int x, int y, int z, String block) {
        boolean wall = block.endsWith("_wall");
        if (!wall && !block.endsWith("_fence") && !block.endsWith("_bars") && !block.endsWith("glass_pane"))
            return block;
        String yes = wall ? "low" : "true";
        String no = wall ? "none" : "false";
        return String.format(
                Locale.ROOT,
                "%s[east=%s,north=%s,south=%s,west=%s]",
                block,
                joins(block, x + 1, y, z) ? yes : no,
                joins(block, x, y, z - 1) ? yes : no,
                joins(block, x, y, z + 1) ? yes : no,
                joins(block, x - 1, y, z) ? yes : no);
    }

    private boolean joins(String block, int x, int y, int z) {
        String other = get(x, y, z);
        return other != null && (other.equals(block) || opaque(other));
    }
}
