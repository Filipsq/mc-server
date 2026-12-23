package pl.mchosting.server.hub;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import pl.mchosting.server.api.ParkourCourses;

/**
 * The parkour on the great tree. It starts on the meadow, runs up a root that arches over to the
 * trunk, goes once around the trunk past the three houses, up a rope ladder and over the leaves to a
 * lookout on top of the crown. The blocks are here; the clock, the checkpoints and the records are
 * those of the Parkour game.
 */
final class Climb {

    static final String ID = "drzewo";
    static final String NAME = "Na szczyt drzewa";
    static final int DIFFICULTY = 4;

    /** The middle of the start platform. */
    static final int START_X = 12;

    static final int START_Z = 8;

    enum Kind {
        /** A stone platform on the meadow. */
        START,
        /** A place on the back of the root; the root itself is drawn apart. */
        ROOT,
        CHECKPOINT,
        /** A shelf of mushroom that grows on a bough of the trunk. */
        SHELF,
        /** A board that hangs from the crown on a chain. */
        SWING,
        /** The foot of the rope ladder, also a hanging board. */
        LADDER,
        /** A tuft of leaves with moss on it. */
        TUFT,
        FINISH;

        /** Whether a platform has a block there: the root is one row, only places of the course have corners. */
        boolean covers(int dx, int dz) {
            return switch (this) {
                case START, CHECKPOINT, FINISH -> true;
                case ROOT -> dz == 0;
                case SHELF, SWING, LADDER, TUFT -> dx == 0 || dz == 0;
            };
        }
    }

    private record Cell(int x, int h, int z) {}

    /** A place to stand on: the middle of a platform up to three blocks wide, h is its block. */
    record Step(int x, int h, int z, Kind kind) {}

    /** How far below a platform a player has fallen off; the start is only one block over the meadow. */
    private static final double FALL = 3;

    private static final double FALL_FROM_START = .5;

    /** The rope ladder goes up from the {@link Kind#LADDER} step to the next checkpoint. */
    private static final int LADDER_X = 17;

    private static final int LADDER_Z = 25;

    /** z of the root's first and last block, and the two places where it is broken. */
    private static final int ROOT_FROM = 12;

    private static final int ROOT_TO = 29;
    private static final int[] BREAKS = {17, 23};
    private static final int BREAK_LENGTH = 2;

    /** Free blocks over every platform: a player needs a little more than three to jump. */
    static final int HEADROOM = 4;

    private static final int WAY_PARTS = 8;

    private static final Vec ROOT_A = new Vec(12, -1, 10);
    private static final Vec ROOT_B = new Vec(12.5, 5, 15);
    private static final Vec ROOT_C = new Vec(11, 12, 23);
    private static final Vec ROOT_D = new Vec(7, 12, 35);

    private static final List<Step> ROUTE = route();

    private Climb() {}

    /** Every platform from the start to the finish, in order. */
    static List<Step> steps() {
        return ROUTE;
    }

    /** The course for the Parkour game, in the world the map is built in. */
    static ParkourCourses.Course course(String world) {
        List<ParkourCourses.Point> checkpoints = new ArrayList<>();
        for (int i = 1; i < ROUTE.size() - 1; i++) {
            if (ROUTE.get(i).kind() == Kind.CHECKPOINT) {
                checkpoints.add(point(ROUTE.get(i), ROUTE.get(i + 1), FALL));
            }
        }
        Step finish = ROUTE.getLast();
        return new ParkourCourses.Course(
                ID,
                NAME,
                DIFFICULTY,
                world,
                point(ROUTE.getFirst(), ROUTE.get(1), FALL_FROM_START),
                checkpoints,
                point(finish, ROUTE.getFirst(), FALL));
    }

    /** On top of a step, looking at the next one. */
    private static ParkourCourses.Point point(Step step, Step next, double fall) {
        double y = HubPlan.FLOOR_Y + step.h() + 1;
        float yaw = (float) Math.toDegrees(Math.atan2(step.x() - next.x(), next.z() - step.z()));
        return new ParkourCourses.Point(step.x() + .5, y, step.z() + .5, yaw, y - fall);
    }

    private static List<Step> route() {
        List<Step> route = new ArrayList<>();
        route.add(new Step(START_X, 1, START_Z, Kind.START));
        for (int z = ROOT_FROM; z <= ROOT_TO; z++) {
            if (!broken(z)) {
                Vec back = rootAt(z);
                // A player jumps one block; where the root is steeper, the path is cut into it.
                int h = Math.min((int) Math.round(back.h()), route.getLast().h() + 1);
                route.add(new Step((int) Math.round(back.x()), h, z, Kind.ROOT));
            }
        }
        // Across the front of the trunk to the first house.
        add(route, Kind.CHECKPOINT, 7, 14, 31);
        add(route, Kind.SHELF, 2, 14, 30, -3, 15, 30, -7, 16, 29);
        add(route, Kind.CHECKPOINT, -11, 17, 28);
        // Around the back of the tree to the second house.
        add(route, Kind.SHELF, -16, 18, 30, -17, 19, 35, -15, 19, 40, -12, 20, 44, -8, 20, 48, -3, 21, 50);
        add(route, Kind.SHELF, 2, 21, 50, 7, 22, 48, 11, 22, 44, 14, 23, 40);
        add(route, Kind.CHECKPOINT, 16, 23, 35);
        // Up in front of the tree to the highest house.
        add(route, Kind.SWING, 17, 24, 30, 14, 25, 26, 9, 26, 25, 5, 27, 24, 1, 28, 22, -3, 29, 24);
        add(route, Kind.CHECKPOINT, 1, 30, 26);
        add(route, Kind.SWING, 6, 31, 28, 11, 32, 27);
        add(route, Kind.LADDER, 15, 33, 25);
        add(route, Kind.CHECKPOINT, 19, 45, 25);
        // Along the leaves of the crown, through them, and out on top.
        add(route, Kind.TUFT, 17, 46, 20, 13, 47, 18, 8, 48, 16, 4, 49, 14, 0, 50, 12, -4, 51, 13);
        add(route, Kind.TUFT, -8, 52, 16, -10, 53, 21, -6, 54, 24, -2, 55, 25, 2, 56, 24, 5, 57, 22);
        add(route, Kind.FINISH, 1, 58, 19);
        return List.copyOf(route);
    }

    private static void add(List<Step> route, Kind kind, int... places) {
        for (int i = 0; i < places.length; i += 3) {
            route.add(new Step(places[i], places[i + 1], places[i + 2], kind));
        }
    }

    private static boolean broken(int z) {
        for (int from : BREAKS) {
            if (z >= from && z < from + BREAK_LENGTH) {
                return true;
            }
        }
        return false;
    }

    private static double rootThickness(double t) {
        return 1.4 + t * 1.1;
    }

    /** The top of the root above {@code z}. */
    private static Vec rootAt(int z) {
        double low = 0;
        double high = 1;
        for (int i = 0; i < 30; i++) {
            double middle = (low + high) / 2;
            if (Vec.onCurve(ROOT_A, ROOT_B, ROOT_C, ROOT_D, middle).z() < z) {
                low = middle;
            } else {
                high = middle;
            }
        }
        return Vec.onCurve(ROOT_A, ROOT_B, ROOT_C, ROOT_D, low).plus(0, rootThickness(low), 0);
    }

    // ---- blocks -------------------------------------------------------------

    static void build(BlockMap map, Scene scene) {
        root(map);
        for (Cell cell : way()) {
            clear(map, cell.x(), cell.h(), cell.z());
        }
        // From the top down, so a chain ends at the platform it meets above.
        for (int i = ROUTE.size() - 1; i >= 0; i--) {
            platform(map, ROUTE.get(i));
        }
        ladder(map);
        welcome(new Frame(map, START_X, 0, START_Z, Side.SOUTH), scene);
        Set<Cell> way = way();
        for (Step step : ROUTE) {
            hang(map, step, way);
        }
    }

    /** A frame over the first jump with the name on it, the times beside it and somebody who knows every course. */
    private static void welcome(Frame l, Scene scene) {
        for (int side : new int[] {-1, 1}) {
            l.box(side * 4, 1, 3, side * 4, 6, 3, Paint.log("stripped_spruce_log", "y"));
            l.set(side * 4, 8, 3, "gold_block");
            l.set(side * 3, 6, 3, Paint.HANGING_LANTERN);
        }
        l.box(-4, 7, 3, 4, 7, 3, "stripped_dark_oak_wood");
        l.box(-3, 8, 3, 3, 8, 3, "stripped_dark_oak_wood");
        scene.title(l, 7.55, 2.4, Scene.gradient("PARKOUR", "#ffe27a", "#ff9d4a"), 3.6);
        scene.records(l.at(-3.4, 3.1, 1), 1.1, l.front().yaw());
        scene.host(
                l,
                3,
                -1,
                0,
                "spruce",
                "legendy/zegarmistrz",
                Set.of(),
                2.9,
                Scene.Errand.COURSES,
                "",
                "Zegarmistrz",
                "Zmierzę ci czas",
                "#ffd27a");
    }

    private static void root(BlockMap map) {
        int steps = 200;
        for (int i = 0; i <= steps; i++) {
            double t = i / (double) steps;
            Vec middle = Vec.onCurve(ROOT_A, ROOT_B, ROOT_C, ROOT_D, t);
            double r = rootThickness(t);
            boolean gap = broken((int) Math.round(middle.z()));
            if (!gap) {
                Shapes.ellipsoid(map, middle, r, r, r, Paint.BARK);
            }
        }
        for (int z = ROOT_FROM; z <= ROOT_TO; z++) {
            if (broken(z)) {
                Vec back = rootAt(z);
                int x = (int) Math.round(back.x());
                int h = (int) Math.round(back.h());
                for (int dx = -4; dx <= 4; dx++) {
                    for (int y = h - 6; y <= h + 2; y++) {
                        if (map.get(x + dx, y, z).equals(Paint.BARK)) {
                            map.set(x + dx, y, z, BlockMap.AIR);
                        }
                    }
                }
            }
        }
    }

    /** Takes leaves and hanging lanterns out of the way, and cuts the path into the root. */
    private static void clear(BlockMap map, int x, int h, int z) {
        String block = map.get(x, h, z);
        if (block.equals(Paint.CHAIN) || block.equals(Paint.HANGING_LANTERN)) {
            // Everything that hung below goes too.
            for (int y = h; hangs(map.get(x, y, z)); y--) {
                map.set(x, y, z, BlockMap.AIR);
            }
        } else if (block.equals(Paint.ELF_LEAVES)
                || block.equals(Paint.OAK_LEAVES)
                || z <= ROOT_TO + 1 && block.equals(Paint.BARK) && h < 18) {
            map.set(x, h, z, BlockMap.AIR);
        }
    }

    private static boolean hangs(String block) {
        return block.equals(Paint.CHAIN) || block.equals(Paint.HANGING_LANTERN);
    }

    /** Every block a player's body may pass between two steps, which must stay free of chains and lanterns. */
    private static Set<Cell> way() {
        Set<Cell> way = new HashSet<>();
        for (int i = 0; i < ROUTE.size(); i++) {
            Step from = ROUTE.get(i);
            Step to = i + 1 < ROUTE.size() ? ROUTE.get(i + 1) : from;
            for (int part = 0; part <= WAY_PARTS; part++) {
                int x = between(from.x(), to.x(), part);
                int z = between(from.z(), to.z(), part);
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        for (int h = 1; h <= HEADROOM; h++) {
                            way.add(new Cell(x + dx, from.h() + h, z + dz));
                        }
                    }
                }
            }
        }
        return way;
    }

    private static int between(int from, int to, int part) {
        return (int) Math.round(from + (to - from) * (part / (double) WAY_PARTS));
    }

    private static void platform(BlockMap map, Step step) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (step.kind().covers(dx, dz)) {
                    map.set(step.x() + dx, step.h(), step.z() + dz, top(step, dx, dz));
                }
            }
        }
        switch (step.kind()) {
            case SHELF -> bough(map, step);
            case TUFT -> Shapes.ball(map, new Vec(step.x(), step.h() - 2, step.z()), 2.4, 1.5, Paint.ELF_LEAVES);
            case START -> map.box(step.x() - 1, 0, step.z() - 1, step.x() + 1, 0, step.z() + 1, Paint.STONE);
            case FINISH -> lookout(map, step);
            case ROOT, CHECKPOINT, SWING, LADDER -> {}
        }
    }

    private static String top(Step step, int dx, int dz) {
        boolean middle = dx == 0 && dz == 0;
        return switch (step.kind()) {
            case START -> middle ? "emerald_block" : "mossy_stone_bricks";
            case CHECKPOINT -> middle ? "gold_block" : "stripped_spruce_wood";
            case FINISH -> middle ? "diamond_block" : "stripped_spruce_wood";
            case ROOT -> dx == 0 ? "stripped_spruce_wood" : Paint.BARK;
            // Little light reaches the back of the trunk, so the mushrooms glow.
            case SHELF ->
                middle
                        ? "shroomlight"
                        : Math.floorMod(step.h(), 2) == 0 ? "red_mushroom_block" : "brown_mushroom_block";
            case SWING, LADDER -> middle ? "stripped_oak_wood" : "spruce_planks";
            case TUFT -> middle ? "moss_block" : Paint.ELF_LEAVES;
        };
    }

    /** A bough from under a shelf to the trunk. */
    private static void bough(BlockMap map, Step step) {
        double length = Math.hypot(WorldTree.X - step.x(), WorldTree.Z - step.z());
        for (double way = 0; way < length; way += .5) {
            double share = way / length;
            int x = (int) Math.round(step.x() + (WorldTree.X - step.x()) * share);
            int z = (int) Math.round(step.z() + (WorldTree.Z - step.z()) * share);
            int h = step.h() - 1 - (int) (way / 4);
            if (way > 2 && !map.isAir(x, h, z)) {
                break;
            }
            map.set(x, h, z, Paint.BARK);
        }
    }

    /** The chain a board hangs on and the lanterns under it, wherever they are not in the way of a player. */
    private static void hang(BlockMap map, Step step, Set<Cell> way) {
        if (step.kind() == Kind.CHECKPOINT) {
            for (int dx : new int[] {-1, 1}) {
                for (int dz : new int[] {-1, 1}) {
                    lantern(map, new Cell(step.x() + dx, step.h() - 1, step.z() + dz), way);
                }
            }
        }
        if (step.kind() == Kind.SWING || step.kind() == Kind.LADDER) {
            lantern(map, new Cell(step.x(), step.h() - 1, step.z()), way);
            for (int dx : new int[] {-1, 1}) {
                for (int dz : new int[] {-1, 1}) {
                    if (chain(map, step.x() + dx, step.h(), step.z() + dz)) {
                        return;
                    }
                }
            }
        }
    }

    private static void lantern(BlockMap map, Cell at, Set<Cell> way) {
        if (!way.contains(at) && map.isAir(at.x(), at.h(), at.z())) {
            map.set(at.x(), at.h(), at.z(), Paint.HANGING_LANTERN);
        }
    }

    /** A chain from a board up to whatever is above it, unless it would cross the way of a player. */
    private static boolean chain(BlockMap map, int x, int h, int z) {
        int top = h + 1;
        while (top < BlockMap.HIGH && map.isAir(x, top, z)) {
            if (betweenSteps(x, top, z)) {
                return false;
            }
            top++;
        }
        if (top == BlockMap.HIGH || top == h + 1) {
            return false;
        }
        map.set(x, h, z, "spruce_planks");
        map.column(x, z, h + 1, top - 1, Paint.CHAIN);
        return true;
    }

    /** Whether a chain there would stand between the middles of two platforms. */
    private static boolean betweenSteps(int x, int h, int z) {
        for (int i = 1; i < ROUTE.size(); i++) {
            Step a = ROUTE.get(i - 1);
            Step b = ROUTE.get(i);
            if (h <= a.h() || h > b.h() + HEADROOM) {
                continue;
            }
            double dx = b.x() - a.x();
            double dz = b.z() - a.z();
            double share = Math.clamp(((x - a.x()) * dx + (z - a.z()) * dz) / (dx * dx + dz * dz), 0, 1);
            if (Math.hypot(x - a.x() - share * dx, z - a.z() - share * dz) < 1.1) {
                return true;
            }
        }
        return false;
    }

    private static void ladder(BlockMap map) {
        int top = 45;
        for (int h = 34; h <= top; h++) {
            map.set(LADDER_X, h, LADDER_Z, "ladder[facing=west]");
            if (h < top) {
                map.set(LADDER_X + 1, h, LADDER_Z, Paint.log("stripped_spruce_log", "y"));
            }
        }
    }

    /** The lookout on top: a wider deck with a railing and two flags one can see from the meadow. */
    private static void lookout(BlockMap map, Step step) {
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 2; dz++) {
                if (Math.max(Math.abs(dx), Math.abs(dz)) < 2) {
                    continue;
                }
                map.set(step.x() + dx, step.h(), step.z() + dz, "spruce_planks");
                for (int h = 1; h <= 4; h++) {
                    map.set(step.x() + dx, step.h() + h, step.z() + dz, BlockMap.AIR);
                }
                if (dz == -3 || Math.abs(dx) == 3 && dz < 1) {
                    map.set(step.x() + dx, step.h() + 1, step.z() + dz, "spruce_fence");
                }
            }
        }
        for (int side : new int[] {-1, 1}) {
            Shapes.flag(
                    map,
                    step.x() + side * 3,
                    step.h() + 1,
                    step.z() - 3,
                    5,
                    side < 0 ? "lime" : "yellow",
                    side < 0 ? Side.WEST : Side.EAST);
        }
    }
}
