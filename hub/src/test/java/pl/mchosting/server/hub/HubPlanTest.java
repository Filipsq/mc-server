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
            "light",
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
        assertEquals(Set.of("lowy", "smecz", "legendy", LeviathanGate.GAME), Set.copyOf(games));
        assertEquals(4, games.size());
    }

    @Test
    void theInsideOfEveryGateIsEmptyAndWiderThanDeep() {
        for (HubPlan.Gate gate : PLAN.gates()) {
            int wide = gate.maxX() - gate.minX();
            int deep = gate.maxZ() - gate.minZ();
            // GateRegion.wayOut finds the way out of a closed gate by this. The tunnel of the lagoon goes west.
            boolean west = gate.gameId().equals(LeviathanGate.GAME);
            assertEquals(west ? 5 : 6, wide, gate.gameId());
            assertEquals(west ? 6 : 5, deep, gate.gameId());
            for (int x = gate.minX(); x <= gate.maxX(); x++) {
                for (int z = gate.minZ(); z <= gate.maxZ(); z++) {
                    // The tunnel ends in arches that get smaller, so only its front is open from wall to wall.
                    int behind = west ? gate.maxX() - x : z - gate.minZ();
                    for (int y = gate.minY(); y <= gate.maxY() && behind < GateParts.DEPTH; y++) {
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
    void theFishOfTheLagoonSwimInWaterAllTheWayAround() {
        int fish = 0;
        for (Scene.Model model : PLAN.scene().models()) {
            int turn = Math.abs(model.motion().turnTicks());
            if (model.motion().radius() == 0) {
                continue;
            }
            fish++;
            for (int tick = 0; tick < turn; tick += 5) {
                Scene.Pose at = model.after(tick);
                int h = (int) Math.floor(at.y()) - HubPlan.FLOOR_Y;
                String block = BlockMap.name(MAP.get((int) Math.floor(at.x()), h, (int) Math.floor(at.z())));
                assertTrue(Set.of("water", "seagrass").contains(block), model.item() + " swims into " + block);
            }
        }
        assertTrue(fish > 0, "no fish in the lagoon");
    }

    @Test
    void aFishLooksWhereItSwims() {
        for (int turn : new int[] {400, -400}) {
            Scene.Motion circle = new Scene.Motion(turn, 5, 0);
            Scene.Model model = new Scene.Model("ryba", 10, 100, 20, 1, 30, circle, 1);
            for (int tick = 0; tick < 400; tick += 50) {
                Scene.Pose now = model.after(tick);
                Scene.Pose next = model.after(tick + 1);
                assertEquals(5, Math.hypot(now.x() - 10, now.z() - 20), 1e-6);
                // The nose of a model points to the north when its south side looks to the south (yaw 0).
                double angle = Math.toRadians(now.yaw() + 180);
                double ahead = (next.x() - now.x()) * -Math.sin(angle) + (next.z() - now.z()) * Math.cos(angle);
                assertEquals(Math.hypot(next.x() - now.x(), next.z() - now.z()), ahead, 1e-3, turn + " " + tick);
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

    @Test
    void aVeilInTheColourOfTheGameHangsInEveryGateAndOneStepIntoItIsEnough() {
        for (HubPlan.Gate gate : PLAN.gates()) {
            String item = PortalLook.of(gate.gameId()).orElseThrow().item();
            List<Scene.Model> veils = PLAN.scene().models().stream()
                    .filter(model -> model.item().equals(item))
                    .toList();
            assertEquals(1, veils.size(), item);
            Scene.Model veil = veils.getFirst();
            boolean west = gate.gameId().equals(LeviathanGate.GAME);
            // The tunnels go south, the one of the lagoon goes west: the veil is in the first blocks of the gate.
            assertEquals(
                    west ? gate.maxX() + .5 - PortalLook.BEHIND : (gate.minX() + gate.maxX() + 1) / 2.0,
                    veil.x(),
                    1e-6,
                    item);
            assertEquals(
                    west ? (gate.minZ() + gate.maxZ() + 1) / 2.0 : gate.minZ() + .5 + PortalLook.BEHIND,
                    veil.z(),
                    1e-6,
                    item);
            assertEquals(gate.minY(), veil.y() - PortalLook.SIZE / 2.0, 1e-6, item);
            // Its corners may not stick out of the stone around the arch.
            for (int side = -PortalLook.SIZE / 2; side <= PortalLook.SIZE / 2; side++) {
                int x = (int) Math.floor(veil.x()) + (west ? 0 : side);
                int z = (int) Math.floor(veil.z()) + (west ? side : 0);
                boolean stone = false;
                for (int h = 1; h <= PortalLook.SIZE + 1; h++) {
                    boolean open =
                            free(x, h, z) || BlockMap.name(MAP.get(x, h, z)).contains("lantern");
                    assertFalse(stone && open, item + " sticks out at " + x + " " + h + " " + z);
                    stone |= !open;
                }
                assertTrue(stone, item + " has nothing over it at " + x + " " + z);
            }
        }
    }

    @Test
    void nobodyCanStandInATunnelBehindThePartThatTakesThemIntoTheGame() {
        Set<Cell> reachable = reachable();
        for (HubPlan.Gate gate : PLAN.gates()) {
            boolean west = gate.gameId().equals(LeviathanGate.GAME);
            for (int side = -GateParts.HALF; side <= GateParts.HALF; side++) {
                int x = west ? gate.minX() - 1 : (gate.minX() + gate.maxX()) / 2 + side;
                int z = west ? (gate.minZ() + gate.maxZ()) / 2 + side : gate.maxZ() + 1;
                assertFalse(reachable.contains(new Cell(x, 1, z)), "one can walk through " + gate.gameId());
            }
        }
    }
}
