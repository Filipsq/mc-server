package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import org.junit.jupiter.api.Test;

/** Walks through every stage of a house as a player would and looks for blocks that hang in the air. */
final class HouseTest {

    private static final int FEET = Harbour.DECK + 1;
    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    private static final Set<String> THIN = Set.of(
            "air", "ladder", "short_grass", "fern", "poppy", "cornflower", "torch", "wall_torch", "seagrass", "snow");
    private static final Set<String> ROOTED = Set.of("short_grass", "fern", "poppy", "cornflower", "allium");

    private record Stand(int x, int z, double feet) {}

    private static void everyStage(BiConsumer<House, List<String>> check) {
        List<String> wrong = new ArrayList<>();
        for (House house : House.all()) {
            List<String> found = new ArrayList<>();
            check.accept(house, found);
            if (!found.isEmpty()) {
                wrong.add("stage " + house.stage() + ": " + found.size() + ", such as "
                        + found.stream().limit(6).toList());
            }
        }
        assertTrue(wrong.isEmpty(), String.join("\n", wrong));
    }

    /** The end of the jetty behind a house of the outer street. */
    private static final int HEAD = Plot.straight().head();

    /** The house and in front of it and behind it the ways that are always there. */
    private static String at(House house, int x, int y, int z) {
        boolean pier = Math.abs(x) <= 1 && (z < 0 && z >= -5 || z >= Plot.PIER && z <= HEAD);
        String block = house.at(x, y, z);
        return block.equals("air") && pier && y == Harbour.DECK ? "spruce_planks" : block;
    }

    /** How high a block stands in the way: 0 where one walks through it. */
    private static double tall(String block) {
        String id = Joins.id(block);
        if (THIN.contains(id)
                || id.endsWith("_carpet")
                || id.endsWith("_door") && block.contains("open=true")
                || id.endsWith("_tulip")
                || id.endsWith("_button")
                || id.endsWith("_banner")
                || id.endsWith("_trapdoor") && block.contains("open=true")) {
            return 0;
        }
        return id.endsWith("_slab") && block.contains("type=bottom") ? 0.5 : 1;
    }

    /** Where one gets on foot from the pier in front of the house, with steps of a block at most. */
    private static Set<Stand> reach(House house) {
        Stand start = new Stand(0, -4, FEET);
        Set<Stand> seen = new HashSet<>(Set.of(start));
        Deque<Stand> open = new ArrayDeque<>(seen);
        while (!open.isEmpty()) {
            Stand from = open.poll();
            for (int[] way : SIDES) {
                int x = from.x + way[0];
                int z = from.z + way[1];
                if (Math.abs(x) > Plot.WIDE || z < -5 || z > HEAD) {
                    continue;
                }
                for (int y = (int) Math.floor(from.feet) - 2; y <= from.feet + 1; y++) {
                    String ground = at(house, x, y, z);
                    double high = tall(ground);
                    double feet = y + high;
                    Stand next = new Stand(x, z, feet);
                    if (high > 0
                            && !ground.equals("water")
                            && !Joins.id(ground).endsWith("_fence")
                            && Math.abs(feet - from.feet) <= 1
                            && free(house, x, y + 1, z)
                            && free(house, x, y + 2, z)
                            && seen.add(next)) {
                        open.add(next);
                    }
                }
            }
        }
        return seen;
    }

    private static boolean free(House house, int x, int y, int z) {
        String block = at(house, x, y, z);
        return tall(block) == 0 && !block.equals("water");
    }

    @Test
    void everyHouseStaysOnItsPlot() {
        everyStage((house, wrong) -> house.blocks().forEach((spot, block) -> {
            if (Math.abs(spot.x()) > Plot.WIDE
                    || spot.z() < Plot.FRONT
                    || spot.z() > Plot.BACK
                    || spot.y() < Plot.LOW
                    || spot.y() > Plot.HIGH) {
                wrong.add(block + " " + spot);
            }
        }));
    }

    @Test
    void nothingHangsInTheAir() {
        everyStage((house, wrong) -> {
            Set<Harbour.Spot> firm = new HashSet<>();
            Deque<Harbour.Spot> open = new ArrayDeque<>();
            house.blocks().forEach((spot, block) -> {
                boolean path = Math.abs(spot.x()) <= 1 && spot.y() == Harbour.DECK && spot.z() == Plot.BACK;
                if ((spot.y() == Plot.LOW || path) && thing(block)) {
                    firm.add(spot);
                    open.add(spot);
                }
            });
            while (!open.isEmpty()) {
                Harbour.Spot from = open.poll();
                for (int i = 0; i < 27; i++) {
                    int dx = i % 3 - 1;
                    int dy = i / 3 % 3 - 1;
                    int dz = i / 9 - 1;
                    var next = new Harbour.Spot(from.x() + dx, from.y() + dy, from.z() + dz);
                    String block = house.blocks().getOrDefault(next, "air");
                    // Only the leaves of a palm may hang on a corner.
                    boolean holds = Math.abs(dx) + Math.abs(dy) + Math.abs(dz) == 1
                            || Joins.id(block).endsWith("_leaves");
                    if (holds && thing(block) && firm.add(next)) {
                        open.add(next);
                    }
                }
            }
            house.blocks().forEach((spot, block) -> {
                if (thing(block) && !firm.contains(spot)) {
                    wrong.add(block + " " + spot);
                }
            });
        });
    }

    private static boolean thing(String block) {
        return !block.equals("air") && !block.equals("water");
    }

    @Test
    void whatNeedsAHoldHasOne() {
        everyStage((house, wrong) -> {
            for (Map.Entry<Harbour.Spot, String> entry : house.blocks().entrySet()) {
                Harbour.Spot spot = entry.getKey();
                String block = entry.getValue();
                String id = Joins.id(block);
                String below = house.at(spot.x(), spot.y() - 1, spot.z());
                String above = house.at(spot.x(), spot.y() + 1, spot.z());
                boolean good = switch (id) {
                    case "lantern", "soul_lantern" ->
                        block.contains("hanging=true") ? thing(above) && tall(above) > 0 : tall(below) > 0;
                    case "sea_pickle", "seagrass" -> tall(below) == 1 && !below.equals("water");
                    default ->
                        !(ROOTED.contains(id) || id.endsWith("_tulip"))
                                || Joins.id(below).equals("grass_block")
                                || Joins.id(below).equals("moss_block");
                };
                if (id.endsWith("_carpet")) {
                    good = tall(below) > 0;
                }
                if (id.endsWith("_door")) {
                    boolean low = block.contains("half=lower");
                    good = Joins.id(low ? above : below).equals(id) && (!low || tall(below) == 1);
                }
                if (!good) {
                    wrong.add(block + " " + spot + " on " + below + " under " + above);
                }
            }
        });
    }

    @Test
    void theWayLeadsToTheGlassTheDoorsAndThePier() {
        everyStage((house, wrong) -> {
            Set<Stand> reach = reach(house);
            if (reach.stream().noneMatch(stand -> stand.z == HEAD && stand.feet == FEET)) {
                wrong.add("no way through to the jetty");
            }
            house.tank().ifPresent(tank -> {
                double glass = tank.round() ? tank.z0() - tank.x1() : tank.z0();
                boolean near = reach.stream()
                        .anyMatch(stand -> Math.abs(stand.x + 0.5 - tank.middleX()) < 1.5
                                && glass - stand.z > 1
                                && glass - stand.z < 4
                                && Math.abs(stand.feet - tank.y0()) <= 1);
                if (!near) {
                    wrong.add("no place in front of the glass");
                }
            });
            int doors = 0;
            for (Map.Entry<Harbour.Spot, String> entry : house.blocks().entrySet()) {
                Harbour.Spot door = entry.getKey();
                if (entry.getValue().contains("_door[") && entry.getValue().contains("half=lower")) {
                    doors++;
                    long sides = reach.stream()
                            .filter(stand -> Math.abs(stand.x - door.x()) + Math.abs(stand.z - door.z()) == 1
                                    && Math.abs(stand.feet - door.y()) <= 1)
                            .count();
                    if (sides < 2) {
                        wrong.add("a door that leads nowhere: " + door);
                    }
                }
            }
            // The palaces have open arches all around the glass instead of doors.
            boolean palace = house.tank().filter(Tank::round).isPresent();
            if (palace) {
                double behind = house.tank().orElseThrow().middleZ()
                        + house.tank().orElseThrow().x1()
                        + 2;
                if (reach.stream().noneMatch(stand -> stand.x == 0 && stand.z == (int) behind)) {
                    wrong.add("no way around the glass");
                }
            } else if (house.stage() >= 1 && house.stage() <= Stage.MOST && doors == 0) {
                wrong.add("no door");
            }
        });
    }

    /** Their wings stand at the walls: in the middle they would be a post that one bumps into. */
    @Test
    void doubleDoorsOpenToBothSides() {
        everyStage((house, wrong) -> house.blocks().forEach((spot, block) -> {
            String beside = house.at(spot.x() + 1, spot.y(), spot.z());
            if (block.contains("_door[") && beside.contains("_door[")) {
                // Whoever looks south has the east at their left.
                if (!block.contains("facing=south") || !beside.contains("facing=south")) {
                    wrong.add("doors that look another way: " + spot);
                } else if (!block.contains("hinge=right") || !beside.contains("hinge=left")) {
                    wrong.add("doors that open to the middle: " + spot);
                }
            }
        }));
    }

    /** Everybody can go into every house, sees the fish from inside as well and gets up to the floor above. */
    @Test
    void oneCanLiveInEveryHouse() {
        everyStage((house, wrong) -> {
            Tank tank = house.tank().orElse(null);
            if (tank == null || tank.round()) {
                return;
            }
            Set<Stand> reach = reach(house);
            int pane = (int) tank.z1() + 1;
            long behind = reach.stream()
                    .filter(stand -> stand.feet == FEET
                            && stand.z > pane
                            && stand.x >= tank.x0()
                            && stand.x <= tank.x1()
                            && house.at(stand.x, FEET + 1, pane).equals("barrier"))
                    .count();
            if (behind < 3) {
                wrong.add("nobody sees the fish from inside");
            }
            boolean bed = house.blocks().entrySet().stream()
                    .anyMatch(entry -> entry.getValue().contains("_bed[")
                            && reach.stream()
                                    .anyMatch(stand ->
                                            Math.abs(stand.feet - entry.getKey().y()) <= 1
                                                    && Math.hypot(
                                                                    stand.x
                                                                            - entry.getKey()
                                                                                    .x(),
                                                                    stand.z
                                                                            - entry.getKey()
                                                                                    .z())
                                                            <= 1));
            if (!bed) {
                wrong.add("no bed");
            }
            if (house.stage() >= 4) {
                // The planks over the tank and its lid.
                int floor = tank.y1() + 3;
                long above = reach.stream()
                        .filter(stand -> stand.feet == floor && stand.z > 2)
                        .count();
                if (above < 40) {
                    wrong.add("upstairs one gets to " + above + " places");
                }
                if (reach.stream().noneMatch(stand -> stand.feet == floor && stand.z == 1)) {
                    wrong.add("nobody gets out on the balcony");
                }
            }
        });
    }

    @Test
    void everyTreasureHasAPedestalOneCanWalkTo() {
        everyStage((house, wrong) -> {
            if (house.stage() == 0 || house.stage() > Stage.MOST) {
                assertTrue(house.pedestals().isEmpty()
                        && house.tank().isEmpty()
                        && house.statue().isEmpty());
                return;
            }
            Set<Stand> reach = reach(house);
            assertEquals(Stage.of(house.stage()).relics, house.pedestals().size(), "stage " + house.stage());
            assertEquals(house.pedestals().size(), Set.copyOf(house.pedestals()).size());
            for (Harbour.Spot place : house.pedestals()) {
                if (tall(house.at(place.x(), place.y() - 1, place.z())) == 0
                        || !free(house, place.x(), place.y(), place.z())) {
                    wrong.add("no room on " + place);
                }
                boolean seen = reach.stream()
                        .anyMatch(stand -> Math.hypot(stand.x - place.x(), stand.z - place.z()) <= 3
                                && Math.abs(stand.feet - place.y()) <= 3);
                if (!seen) {
                    wrong.add("nobody gets near " + place);
                }
            }
        });
    }

    /** What stands on a plot is written into the saved chunks, together with the number of this drawing. */
    @Test
    void whoDrawsAnythingDifferentlyAlsoRaisesTheLook() {
        long sum = 0;
        for (House house : House.all()) {
            for (Map.Entry<Harbour.Spot, String> entry : house.blocks().entrySet()) {
                Harbour.Spot spot = entry.getKey();
                long place =
                        (31L * (31L * (31L * house.stage() + spot.x()) + spot.y()) + spot.z()) * 0x9E3779B97F4A7C15L;
                // Times and not plus: two blocks that change places are another house as well.
                sum += (place ^ place >>> 29) * (2L * entry.getValue().hashCode() + 1);
            }
        }
        assertEquals(
                "look 2: da48c15d95c64dcb",
                "look " + House.LOOK + ": " + Long.toHexString(sum),
                "The houses look different: raise House.LOOK and write the new number here");
    }

    @Test
    void neighboursHaveDifferentFreePlaces() {
        for (int number = 0; number + 1 < Plot.PLACES; number++) {
            assertTrue(House.free(new Plot(number)) != House.free(new Plot(number + 1)));
            assertTrue(House.free(new Plot(number)) > Stage.MOST);
        }
    }

    @Test
    void everyBlockIsWrittenTheWayTheGameReadsIt() {
        everyStage((house, wrong) -> wrong.addAll(HarbourTest.misspelled(house.blocks()::forEach)));
    }

    @Test
    void everyStageIsMoreThanTheOneBefore() {
        for (int stage = 1; stage <= Stage.MOST; stage++) {
            if (stage > 1) {
                assertTrue(water(stage) > water(stage - 1), "the water of stage " + stage + ": " + water(stage));
                assertTrue(Stage.of(stage).fish > Stage.of(stage - 1).fish);
                assertTrue(Stage.of(stage).price > Stage.of(stage - 1).price);
                assertTrue(Stage.of(stage).minutes > Stage.of(stage - 1).minutes);
            }
        }
    }

    private static long water(int stage) {
        House house = House.of(stage);
        Tank tank = house.tank().orElseThrow();
        return house.blocks().entrySet().stream()
                .filter(entry -> entry.getKey().y() >= tank.y0()
                        && entry.getKey().y() <= tank.y1()
                        && entry.getValue().equals("water"))
                .count();
    }
}
