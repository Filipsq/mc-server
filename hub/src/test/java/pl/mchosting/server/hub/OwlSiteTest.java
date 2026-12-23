package pl.mchosting.server.hub;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class OwlSiteTest {

    @Test
    void clearingEmptiesEveryPlaceTheSiteUses() {
        for (boolean side : new boolean[] {true, false}) {
            Set<OwlSite.Cell> used = new HashSet<>();
            OwlSite.build((u, h, d, block) -> used.add(new OwlSite.Cell(u, h, d)), side);
            Set<OwlSite.Cell> cleared = new HashSet<>();
            OwlSite.clear((u, h, d, block) -> {
                assertNull(block);
                cleared.add(new OwlSite.Cell(u, h, d));
            });
            assertEquals(used, cleared);
        }
    }

    @Test
    void theEyeAndThePixelsHangInTheAir() {
        Map<OwlSite.Cell, String> blocks = new HashMap<>();
        OwlSite.build((u, h, d, block) -> blocks.put(new OwlSite.Cell(u, h, d), block), true);
        OwlSite.Cell hook = OwlSite.HOOK;
        for (int down = 1; down <= 2; down++) {
            assertNull(blocks.get(new OwlSite.Cell(hook.u(), hook.h() - down, hook.d())));
        }
        assertFalse(OwlSite.pixels().isEmpty());
        for (OwlSite.Cell cell : OwlSite.pixels()) {
            assertNull(blocks.get(cell), "a block at " + cell);
        }
    }
}
