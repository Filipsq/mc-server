package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashMap;
import org.junit.jupiter.api.Test;

class StallsTest {
    @Test
    void shopfrontsHaveClearSightLinesAndReachableKeepers() {
        record Block(int x, int y, int z) {}
        var blocks = new HashMap<Block, String>();
        Stalls.build((x, y, z, material) -> blocks.put(new Block(x, y, z), material));
        for (int i = 0; i < Stalls.COUNT; i++) {
            Point keeper = Stalls.keeper(i);
            int x = (int) Math.floor(keeper.x());
            int z = (int) Math.floor(keeper.z());
            assertEquals(Stalls.COUNTER_Z - 1, z);
            assertEquals(Stalls.style(i).counter(), blocks.get(new Block(x, Layout.STAND_Y + 1, z + 1)));
            assertNull(blocks.get(new Block(x, Layout.STAND_Y + 1, z)));
            for (int front = z; front < Layout.PATH_MIN_Z; front++) {
                assertNull(blocks.get(new Block(x, Layout.STAND_Y + 2, front)));
            }
        }
    }
}
