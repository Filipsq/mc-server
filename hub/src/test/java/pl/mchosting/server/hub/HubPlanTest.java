package pl.mchosting.server.hub;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.api.UnderConstruction;

class HubPlanTest {

    private static final HubPlan PLAN = HubPlan.create();
    private static final BlockMap MAP = PLAN.map();

    /** Things a player walks through. */
    private static final Set<String> SOFT = Set.of(
            BlockMap.AIR,
            "water",
            "short_grass",
            "fern",
            "allium",
            "cornflower",
            "oxeye_daisy",
            "lily_of_the_valley",
            "wildflowers",
            "pink_petals",
            "firefly_bush",
            "brown_mushroom",
            "red_mushroom");

    private record Cell(int x, int h, int z) {}

    private static boolean free(int x, int h, int z) {
        return SOFT.contains(BlockMap.name(MAP.get(x, h, z)));
    }

    /** Whether a player can stand there: something under the feet and room for the body. */
    private static boolean standable(int x, int h, int z) {
        return !free(x, h - 1, z) && free(x, h, z) && free(x, h + 1, z);
    }

    /** Every place one can walk to from the spawn, with jumps of one block and drops of up to three. */
    private static Set<Cell> reachable() {
        Cell start = new Cell((int) Math.floor(HubPlan.SPAWN.x()), (int) HubPlan.SPAWN.y() - HubPlan.FLOOR_Y, (int)
                Math.floor(HubPlan.SPAWN.z()));
        assertTrue(standable(start.x(), start.h(), start.z()), "nothing to stand on at the spawn");
        Set<Cell> seen = new HashSet<>(Set.of(start));
        ArrayDeque<Cell> queue = new ArrayDeque<>(seen);
        while (!queue.isEmpty()) {
            Cell at = queue.remove();
            for (Side side : Side.values()) {
                for (int up = 1; up >= -3; up--) {
                    Cell next = new Cell(at.x() + side.dx, at.h() + up, at.z() + side.dz);
                    boolean clear = up < 1 ? free(next.x(), at.h() + 1, next.z()) : free(at.x(), at.h() + 2, at.z());
                    if (clear && standable(next.x(), next.h(), next.z())) {
                        if (seen.add(next)) {
                            queue.add(next);
                        }
                        break;
                    }
                }
            }
        }
        return seen;
    }

    @Test
    void theSameCodeAlwaysMakesTheSameMap() {
        // Otherwise the server would build the hub again on every start.
        assertEquals(MAP.fingerprint(), HubPlan.create().map().fingerprint());
    }

    @Test
    void everythingIsMadeOfBlocksOfTheGame() {
        Set<String> wrong = new TreeSet<>();
        MAP.forEach((x, h, z, block) -> {
            String name = BlockMap.name(block);
            boolean falls = name.endsWith("sand") || name.endsWith("gravel") || name.endsWith("concrete_powder");
            if (!block.matches("[a-z_]+(\\[[a-z_=,0-9]+])?") || falls) {
                wrong.add(block);
            }
        });
        assertEquals(Set.of(), wrong);
    }

    @Test
    void theMapFitsIntoItsBox() {
        for (int i = -BlockMap.REACH; i <= BlockMap.REACH; i++) {
            for (int h = BlockMap.LOW; h <= BlockMap.HIGH; h++) {
                boolean cut = !MAP.isAir(i, h, -BlockMap.REACH)
                        || !MAP.isAir(i, h, BlockMap.REACH)
                        || !MAP.isAir(-BlockMap.REACH, h, i)
                        || !MAP.isAir(BlockMap.REACH, h, i);
                assertFalse(cut, "something is cut off at the side, near " + i + " at height " + h);
            }
        }
    }

    @Test
    void everyGameHasOneEntrance() {
        List<String> games = PLAN.gates().stream().map(HubPlan.Gate::gameId).toList();
        assertEquals(Set.of("lowy", "smecz", "legendy", "las"), Set.copyOf(games));
        assertEquals(4, games.size());
    }

    @Test
    void theInsideOfEveryGateIsEmptyAndWiderThanDeep() {
        for (HubPlan.Gate gate : PLAN.gates()) {
            int wide = gate.maxX() - gate.minX();
            int deep = gate.maxZ() - gate.minZ();
            // GateRegion.wayOut finds the way out of a closed gate by this.
            assertEquals(gate.gameId().equals("las") ? 2 : 6, wide, gate.gameId());
            assertEquals(gate.gameId().equals("las") ? 6 : 2, deep, gate.gameId());
            for (int x = gate.minX(); x <= gate.maxX(); x++) {
                for (int z = gate.minZ(); z <= gate.maxZ(); z++) {
                    for (int y = gate.minY(); y <= gate.maxY(); y++) {
                        assertTrue(free(x, y - HubPlan.FLOOR_Y, z), gate.gameId() + " is blocked at " + x + " " + z);
                    }
                }
            }
        }
    }

    @Test
    void onePlayerCanWalkFromTheSpawnToEveryGateAndToTheParkour() {
        Set<Cell> reachable = reachable();
        for (HubPlan.Gate gate : PLAN.gates()) {
            Cell inside = new Cell(
                    (gate.minX() + gate.maxX()) / 2, gate.minY() - HubPlan.FLOOR_Y, (gate.minZ() + gate.maxZ()) / 2);
            assertTrue(reachable.contains(inside), "no way to " + gate.gameId());
        }
        assertTrue(reachable.contains(new Cell(Climb.START_X, 2, Climb.START_Z)), "no way to the parkour");
        for (Scene.Host host : PLAN.scene().hosts()) {
            boolean near = reachable.stream()
                    .anyMatch(cell -> Math.hypot(cell.x() + .5 - host.x(), cell.z() + .5 - host.z()) < 2.6
                            && Math.abs(cell.h() + HubPlan.FLOOR_Y - host.y()) < 2);
            assertTrue(near, "nobody can come up to " + host.name());
        }
    }

    @Test
    void aGameThatIsBeingBuiltHasASiteAtItsGate() {
        List<String> sites = PLAN.sites().stream().map(HubPlan.Site::gameId).toList();
        for (HubPlan.Gate gate : PLAN.gates()) {
            assertEquals(UnderConstruction.includes(gate.gameId()), sites.contains(gate.gameId()), gate.gameId());
        }
        for (HubPlan.Site site : PLAN.sites()) {
            HubPlan.Gate gate = PLAN.gates().stream()
                    .filter(one -> one.gameId().equals(site.gameId()))
                    .findFirst()
                    .orElseThrow();
            // The signs face away from the inside of the gate.
            double middleX = (gate.minX() + gate.maxX() + 1) / 2.0;
            double middleZ = (gate.minZ() + gate.maxZ() + 1) / 2.0;
            double angle = Math.toRadians(site.yaw());
            double front = (middleX - site.x()) * -Math.sin(angle) + (middleZ - site.z()) * Math.cos(angle);
            assertTrue(front < -4, "the signs of " + site.gameId() + " look into the tunnel");
        }
    }

    @Test
    void loosePixelsAndTheEyeOfTheOwlHangInFreeAir() {
        Frame forest = new Frame(MAP, Valley.FOREST[0], 0, Valley.FOREST[1], Side.WEST);
        assertFalse(ForestGate.pixels().isEmpty());
        for (ForestGate.Cell cell : ForestGate.pixels()) {
            assertTrue(free(forest.x(cell.u(), cell.d()), cell.h(), forest.z(cell.u(), cell.d())), cell.toString());
        }
        ForestGate.Cell hook = ForestGate.HOOK;
        for (int u = -2; u <= 2; u++) {
            for (int down = 1; down <= 5; down++) {
                int x = forest.x(hook.u() + u, hook.d());
                int z = forest.z(hook.u() + u, hook.d());
                assertTrue(free(x, hook.h() - down, z), "the eye touches something " + u + " " + down);
            }
        }
    }

    @Test
    void everyOpenGameShowsHowManyPeoplePlayIt() {
        for (HubPlan.Gate gate : PLAN.gates()) {
            boolean shown = PLAN.scene().labels().stream()
                    .anyMatch(label -> label.topic().equals(Scene.PLAYERS + gate.gameId()));
            assertEquals(!UnderConstruction.includes(gate.gameId()), shown, gate.gameId());
        }
    }
}
