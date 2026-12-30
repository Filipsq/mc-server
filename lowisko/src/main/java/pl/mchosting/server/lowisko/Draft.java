package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** The paper a {@link House} is drawn on: strokes in the directions of a plot and short names for the blocks builders use. */
final class Draft {

    static final int DECK = Harbour.DECK;
    static final int FLOOR = DECK + 1;

    private static final String[] CORALS = {"tube", "brain", "bubble", "fire", "horn"};

    /** The plot the houses are drawn on: its directions are those of the world. */
    private static final Plot PLOT = Plot.straight();

    private final Plan plan = new Plan();
    final Site site = new Site(plan, PLOT.x(0, 0), PLOT.z(0, 0));
    private final List<Harbour.Spot> pedestals = new ArrayList<>();
    private Tank tank;
    private Harbour.Spot statue;

    // ---------------------------------------------------------------- words

    static String log(String kind, char axis) {
        return kind + "[axis=" + axis + "]";
    }

    static String stairs(String kind, String facing, boolean upsideDown) {
        return Plan.stairs(kind, facing, upsideDown, false);
    }

    static String slab(String kind, boolean upper) {
        return Plan.slab(kind, upper);
    }

    static String lantern(boolean hanging) {
        return Plan.lantern(hanging);
    }

    static String trapdoor(String kind, String facing, boolean open, boolean upper) {
        return kind + "_trapdoor[facing=" + facing + ",half=" + (upper ? "top" : "bottom") + ",open=" + open + "]";
    }

    static String leaves(boolean flowers) {
        return (flowers ? "flowering_azalea_leaves" : "azalea_leaves") + "[persistent=true]";
    }

    /** From 0 to 1, the same for the same place every time. */
    static double chance(int x, int z, int seed) {
        return Harbour.chance(x, z, 1300 + seed);
    }

    // ---------------------------------------------------------------- strokes

    void set(int x, int y, int z, String block) {
        site.set(x, y, z, block);
    }

    void box(int x1, int y1, int z1, int x2, int y2, int z2, String block) {
        site.box(x1, y1, z1, x2, y2, z2, block);
    }

    String at(int x, int y, int z) {
        String block = plan.drawn(site.x() + x, y, site.z() + z);
        return block != null ? block : y <= Harbour.SEA ? "water" : "air";
    }

    void ring(int x, int y, int z, double inner, double outer, String block) {
        site.round(x, y, z, inner, outer, block);
    }

    /** A pile down into the sea floor, however deep that is. */
    void pile(int x, int z, int top, String block) {
        box(x, Plot.LOW, z, x, top, z, block);
    }

    void door(String kind, int x, int y, int z, String hinge, boolean open) {
        String state = "[facing=south,half=%s,hinge=" + hinge + ",open=" + open + "]";
        set(x, y, z, kind + "_door" + state.formatted("lower"));
        set(x, y + 1, z, kind + "_door" + state.formatted("upper"));
    }

    /** A lamp on a post. */
    void lamp(int x, int y, int z, String fence) {
        box(x, y, z, x, y + 1, z, fence);
        set(x, y + 2, z, lantern(false));
    }

    /** The way from the back of a house to the head of its pier. */
    void pier(int from, String planks, String beam) {
        for (int z = from; z < Plot.PIER; z++) {
            for (int x = -1; x <= 1; x++) {
                set(x, DECK, z, planks);
            }
            if ((z - from) % 5 == 2) {
                pile(-1, z, DECK, beam);
                pile(1, z, DECK, beam);
            }
        }
    }

    /** Corals on the bottom of a tank; {@code much} from 0 to 1. */
    void reef(int x1, int x2, int y, int z1, int z2, double much, int tall, int seed) {
        for (int x = x1; x <= x2; x++) {
            for (int z = z1; z <= z2; z++) {
                double chance = chance(x * 7, z * 3, seed);
                if (!at(x, y, z).equals("water")) {
                    continue;
                }
                if (chance < much) {
                    String coral =
                            CORALS[(int) (chance(Math.floorDiv(x, 2), Math.floorDiv(z, 2), seed + 1) * 5)] + "_coral";
                    int high = 1 + (int) (chance(x, z, seed + 2) * tall);
                    box(x, y, z, x, y + high - 1, z, coral + "_block");
                    if (chance(x, z, seed + 3) < 0.6 && at(x, y + high, z).equals("water")) {
                        set(x, y + high, z, coral + "[waterlogged=true]");
                    }
                } else if (chance < much + 0.25) {
                    set(x, y, z, chance < much + 0.17 ? "seagrass" : "sea_pickle[pickles=3,waterlogged=true]");
                }
            }
        }
    }

    static String coral(int number) {
        return CORALS[Math.floorMod(number, CORALS.length)] + "_coral_block";
    }

    /**
     * A tank with one large pane in front and at its sides the wall of the house. The glass itself is a model that hangs in front
     * of barriers, because glass of the game shows a grid.
     *
     * @param x1 the first and the last column of water, like {@code y1} and {@code z1}
     * @param back what is behind it
     */
    void tank(int x1, int y1, int z1, int x2, int y2, int z2, int reef, String frame, String back) {
        box(x1, y1, z1, x2, y2, z2, "water");
        box(x1, y1 - 1, z1, x2, y1 - 1, z2, "sand");
        box(x1, y1 - 2, z1, x2, y1 - 2, z2, "spruce_planks");
        box(x1 - 1, y1, z1 - 1, x2 + 1, y2, z1 - 1, "barrier");
        box(x1 - 1, y1 - 1, z1 - 1, x2 + 1, y1 - 1, z1 - 1, log(frame, 'x'));
        for (int y = y1; y <= y2; y++) {
            set(x1 - 1, y, z1 - 1, log(frame, 'y'));
            set(x2 + 1, y, z1 - 1, log(frame, 'y'));
            for (int z = z1; z <= z2 + 1; z++) {
                set(x1 - 1, y, z, back);
                set(x2 + 1, y, z, back);
            }
            for (int x = x1; x <= x2; x++) {
                set(x, y, z2 + 1, back);
            }
        }
        for (int x = x1 - 1; x <= x2 + 1; x++) {
            set(x, y2 + 1, z1 - 1, log(frame, 'x'));
            for (int z = z1; z <= z2 + 1; z++) {
                set(x, y2 + 1, z, (x + z) % 3 == 0 && x >= x1 && x <= x2 && z <= z2 ? "sea_lantern" : back);
            }
        }
        tank = Tank.box(x1, y1, z1, x2, y2, z2, reef);
    }

    void tank(Tank made) {
        tank = made;
    }

    /** A window in a wall of the tank, for whoever is inside the house: the water stands behind it without any grid or glint. */
    void window(int x1, int y1, int z1, int x2, int y2, int z2) {
        box(x1, y1, z1, x2, y2, z2, "barrier");
    }

    /** A place for a treasure: a block to put it on. */
    void pedestal(int x, int y, int z, String block) {
        set(x, y, z, block);
        pedestals.add(new Harbour.Spot(x, y + 1, z));
    }

    void statue(int x, int y, int z) {
        statue = new Harbour.Spot(x, y, z);
    }

    House finish(int stage) {
        Joins.connect(plan);
        Map<Harbour.Spot, String> blocks = new HashMap<>();
        plan.each((spot, block) ->
                blocks.put(new Harbour.Spot(spot.x() - site.x(), spot.y(), spot.z() - site.z()), block));
        return new House(
                stage,
                Map.copyOf(blocks),
                Optional.ofNullable(tank),
                List.copyOf(pedestals),
                Optional.ofNullable(statue));
    }
}
