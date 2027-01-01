package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class PenBuildTest {

    /** Small plants an animal or a player walks through. */
    private static final Set<String> PLANTS = Set.of("pink_petals");

    /** The most animals a pen of this level holds. */
    private static int slots(PenStyle style) {
        return style.ordinal() == 0
                ? PenUpgrade.BASE_SLOTS
                : PenUpgrade.ALL.get(style.ordinal() - 1).slots();
    }

    private static Map<PenBuild.Cell, String> build(PenStyle style) {
        return PenBuild.of(style);
    }

    private static boolean free(Map<PenBuild.Cell, String> plan, int x, int y, int z) {
        String block = plan.get(new PenBuild.Cell(x, y, z));
        return block == null || PLANTS.contains(plain(block));
    }

    private static String plain(String block) {
        int states = block.indexOf('[');
        return states < 0 ? block : block.substring(0, states);
    }

    @ParameterizedTest
    @EnumSource(PenStyle.class)
    void nothingReachesIntoTheNextBaseAndEveryBlockExists(PenStyle style) {
        build(style).forEach((cell, block) -> {
            assertTrue(cell.x() >= 0 && cell.x() < Plot.WIDTH, cell + " " + block);
            assertTrue(cell.z() >= 0 && cell.z() < Plot.PEN_DEPTH + Plot.YARD_DEPTH, cell + " " + block);
            assertTrue(cell.y() >= 0 && cell.y() <= PenBuild.TOP, cell + " " + block);
            assertNotNull(Material.matchMaterial(plain(block)), block);
            assertEquals(block.contains("["), block.endsWith("]"), block);
        });
    }

    @ParameterizedTest
    @EnumSource(PenStyle.class)
    void animalsAndPlayersHaveRoom(PenStyle style) {
        Map<PenBuild.Cell, String> plan = build(style);
        Plot plot = Layout.plot(2);
        // Also the animals of the best pen, when its owner went back to this look.
        for (int spot = 0; spot < PenUpgrade.maxSlots(); spot++) {
            Point at = plot.slot(spot, style.upperFloor());
            int x = (int) Math.floor(at.x()) - plot.minX();
            int y = (int) at.y() - Layout.STAND_Y;
            int z = (int) Math.floor(at.z()) - plot.penMinZ();
            for (int up = 0; up < 3; up++) {
                assertTrue(free(plan, x, y + up, z), "spot " + spot + " up " + up);
            }
            assertNotNull(plan.get(new PenBuild.Cell(x, y - 1, z)), "floor under spot " + spot);
        }
        // The gate and the way from it to the back, where a building may lean on the fence.
        int aisle = plot.aisleX() - plot.minX();
        for (int z = 2; z < PenBuild.DEPTH; z++) {
            assertTrue(free(plan, aisle, 1, z) && free(plan, aisle, 2, z), "aisle " + z);
        }
        // The range: from the gold block to the board, and the two signs of the yard.
        int lane = plot.trainingZ() - plot.penMinZ();
        for (int x = plot.spotX() - plot.minX(); x < plot.boardX() - plot.minX(); x++) {
            for (int y = 1; y <= 3; y++) {
                assertTrue(free(plan, x, y, lane), "range " + x);
            }
        }
        assertEquals("gold_block", plan.get(new PenBuild.Cell(plot.spotX() - plot.minX(), 0, lane)));
        for (Point sign : new Point[] {plot.targetSign(), plot.penSign()}) {
            int x = (int) Math.floor(sign.x()) - plot.minX();
            int z = (int) Math.floor(sign.z()) - plot.penMinZ();
            assertTrue(free(plan, x, 1, z) && free(plan, x, 2, z), "sign " + x);
        }
    }

    /** Fails if the base has a block in this space; all in blocks from the base's corner and its floor. */
    private static void assertClear(
            Map<PenBuild.Cell, String> plan, double x, double y, double z, double width, double height, String what) {
        for (int cx = (int) Math.floor(x - width / 2); cx <= (int) Math.floor(x + width / 2); cx++) {
            for (int cy = (int) Math.floor(y + 0.01); cy <= (int) Math.floor(y + height); cy++) {
                // Nothing in the words, and nothing between them and the plaza.
                for (int cz = (int) Math.floor(z - 0.05); cz < PenBuild.DEPTH; cz++) {
                    assertTrue(free(plan, cx, cy, cz), what + " in " + cx + " " + cy + " " + cz);
                }
            }
        }
    }

    @ParameterizedTest
    @EnumSource(PenStyle.class)
    void noSignIsInABlockOrBehindOne(PenStyle style) {
        Map<PenBuild.Cell, String> plan = build(style);
        Plot plot = Layout.plot(1);
        for (Point foot : new Point[] {plot.targetSign(), plot.penSign()}) {
            assertClear(
                    plan,
                    foot.x() - plot.minX(),
                    foot.y() - Layout.STAND_Y,
                    foot.z() - plot.penMinZ(),
                    YardSign.WIDTH,
                    YardSign.BOTTOM + YardSign.HEIGHT,
                    "sign");
        }
        Point hint = plot.spotLabel();
        assertClear(
                plan, hint.x() - plot.minX(), hint.y() - Layout.STAND_Y, hint.z() - plot.penMinZ(), 2.9, 0.8, "hint");
        // Five lines of ten blocks at most over the gate.
        Point label = plot.label(style.labelY);
        assertClear(
                plan,
                label.x() - plot.minX(),
                label.y() - Layout.STAND_Y,
                label.z() - plot.penMinZ(),
                9.9,
                2.5,
                "label");
    }

    @ParameterizedTest
    @EnumSource(PenStyle.class)
    void everyAnimalOfTheBestPenHasItsOwnSpot(PenStyle style) {
        assertEquals(PenUpgrade.upperFloor(slots(style)), style.upperFloor());
        Set<Point> spots = new HashSet<>();
        for (int spot = 0; spot < PenUpgrade.maxSlots(); spot++) {
            assertTrue(spots.add(Layout.plot(2).slot(spot, style.upperFloor())), "spot " + spot);
        }
    }

    @ParameterizedTest
    @EnumSource(PenStyle.class)
    void stairsLeadToTheSecondFloor(PenStyle style) {
        if (!PenUpgrade.upperFloor(slots(style))) {
            return;
        }
        Map<PenBuild.Cell, String> plan = build(style);
        int stairs = Layout.plot(0).stairsX() - Layout.plot(0).minX();
        for (int step = 0; step < Plot.UPPER_FLOOR; step++) {
            int z = PenBuild.GATE - 1 - step;
            assertEquals("spruce_stairs", plain(plan.get(new PenBuild.Cell(stairs, step + 1, z))));
            for (int up = 2; up <= 3; up++) {
                assertTrue(free(plan, stairs, step + up, z), "step " + step);
            }
        }
    }

    @ParameterizedTest
    @EnumSource(PenStyle.class)
    void theFenceOnlyOpensAtTheGate(PenStyle style) {
        Map<PenBuild.Cell, String> plan = build(style);
        for (int x = 0; x < PenBuild.WIDTH; x++) {
            for (int z = 0; z <= PenBuild.GATE; z++) {
                boolean edge = x == 0 || x == PenBuild.LAST_X || z == 0 || z == PenBuild.GATE;
                boolean gate = x == PenBuild.MIDDLE && z == PenBuild.GATE;
                if (edge) {
                    assertEquals(gate, free(plan, x, 1, z), x + " " + z);
                }
            }
        }
    }

    /** What Fiq asked for: each level is its own building, not the last one in other colours. */
    @Test
    void everyLevelIsAnotherBuilding() {
        for (PenStyle one : PenStyle.values()) {
            for (PenStyle other : PenStyle.values()) {
                if (one.ordinal() >= other.ordinal()) {
                    continue;
                }
                Set<PenBuild.Cell> a = shape(one);
                Set<PenBuild.Cell> b = shape(other);
                Set<PenBuild.Cell> common = new HashSet<>(a);
                common.retainAll(b);
                double same = (double) common.size() / Math.min(a.size(), b.size());
                assertTrue(same < 0.75, one + " and " + other + ": " + same);
            }
        }
    }

    /** What rises over the fence of a level, or over the second floor that the big pens share. */
    private static Set<PenBuild.Cell> shape(PenStyle style) {
        Set<PenBuild.Cell> cells = new HashSet<>();
        int fence = PenUpgrade.upperFloor(slots(style)) ? Plot.UPPER_FLOOR + 1 : 1;
        for (PenBuild.Cell cell : build(style).keySet()) {
            if (cell.y() > fence) {
                cells.add(cell);
            }
        }
        return cells;
    }
}
