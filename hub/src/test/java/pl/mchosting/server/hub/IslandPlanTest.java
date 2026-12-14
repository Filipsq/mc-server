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
    void buildingAgainGivesTheSameMap() {
        assertEquals(plan.blocks(), IslandPlan.create().blocks());
    }
}
