package pl.mchosting.server.hub;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class IslandPlanTest {

    private final IslandPlan plan = IslandPlan.create();

    @Test
    void spawnHasGroundAndRoomToStand() {
        int x = (int) Math.floor(IslandPlan.SPAWN.x());
        int z = (int) Math.floor(IslandPlan.SPAWN.z());
        assertNotNull(plan.blockAt(x, IslandPlan.FLOOR_Y + 1, z));
        assertNull(plan.blockAt(x, IslandPlan.FLOOR_Y + 2, z));
        assertNull(plan.blockAt(x, IslandPlan.FLOOR_Y + 3, z));
    }

    @Test
    void openPortalsCanBeWalkedInto() {
        assertEquals(
                List.of("lowy", "smecz", "legendy", "las"),
                plan.gates().stream().map(IslandPlan.Gate::gameId).toList());
        for (IslandPlan.Gate gate : plan.gates()) {
            for (int x = gate.minX(); x <= gate.maxX(); x++) {
                for (int y = gate.minY(); y <= gate.maxY(); y++) {
                    for (int z = gate.minZ(); z <= gate.maxZ(); z++) {
                        assertNull(plan.blockAt(x, y, z), "blocked at " + x + " " + y + " " + z);
                    }
                }
                assertNotNull(plan.blockAt(x, IslandPlan.FLOOR_Y, gate.minZ()));
            }
        }
    }

    @Test
    void portalRefreshEmptiesTheOpenings() {
        IslandPlan portals = IslandPlan.portalsOnly();
        IslandPlan.Gate smecz = portals.gates().get(1);
        assertTrue(portals.removed().stream()
                .anyMatch(p -> p.x() == smecz.minX() + 1 && p.y() == smecz.minY() && p.z() == smecz.minZ() + 1));
        assertEquals(plan.gates(), portals.gates());
    }

    @Test
    void allFourTunnelsHaveClearApproachesAndCounters() {
        var refresh = IslandPlan.portalsOnly();
        for (var gate : refresh.gates()) {
            assertEquals(
                    1,
                    refresh.labels().stream()
                            .filter(l -> l.tag().equals(IslandPlan.COUNT_TAG_PREFIX + gate.gameId()))
                            .count());
            boolean side = gate.gameId().equals("las");
            int x = (gate.minX() + gate.maxX()) / 2;
            int z = (gate.minZ() + gate.maxZ()) / 2;
            for (int d = -5; d <= 3; d++)
                for (int u = -2; u <= 2; u++) {
                    int bx = x + (side ? -d : u);
                    int bz = z + (side ? u : d);
                    assertNotNull(refresh.blockAt(bx, IslandPlan.FLOOR_Y, bz));
                    for (int h = 1; h <= 3; h++) assertNull(plan.blockAt(bx, IslandPlan.FLOOR_Y + h, bz));
                }
        }
    }

    @Test
    void tunnelSignsFaceThePlazaWithRoomAheadOfLintels() {
        var labels = IslandPlan.portalsOnly().labels();
        assertEquals(8, labels.size());
        for (var label : labels) {
            assertNotNull(label.yaw());
            if (label.x() == -18.5) assertEquals(-90f, label.yaw().floatValue());
            else {
                assertEquals(180f, label.yaw().floatValue());
                assertEquals(15.5, label.z());
            }
            assertNull(plan.blockAt(
                    (int) Math.floor(label.x()), (int) Math.floor(label.y()), (int) Math.floor(label.z())));
        }
    }

    @Test
    void buildingAgainGivesTheSameMap() {
        assertEquals(plan.blocks(), IslandPlan.create().blocks());
    }
}
