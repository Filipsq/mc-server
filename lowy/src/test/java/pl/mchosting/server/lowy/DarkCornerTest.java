package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class DarkCornerTest {

    private static final UUID PLAYER = new UUID(0, 1);

    /** The upgraded square, block by block. */
    private static Map<String, String> square() {
        Map<String, String> blocks = new HashMap<>();
        for (var block : MapPlan.upgradedSquare()) {
            blocks.put(block.x() + ":" + block.y() + ":" + block.z(), block.block());
        }
        return blocks;
    }

    @Test
    void theSellerStandsFreeAtTheEndOfTheLane() {
        Map<String, String> blocks = square();
        Point seller = DarkCorner.seller();
        for (int x : new int[] {(int) Math.floor(seller.x()) - 1, (int) Math.floor(seller.x())}) {
            for (int z = (int) Math.floor(seller.z()); z < Layout.PATH_MIN_Z; z++) {
                for (int y = Layout.STAND_Y + 1; y <= Layout.STAND_Y + 4; y++) {
                    String block = blocks.getOrDefault(x + ":" + y + ":" + z, "AIR");
                    assertEquals("AIR", block, x + " " + y + " " + z);
                }
            }
        }
        assertTrue(blocks.get("-8:" + (Layout.STAND_Y + 5) + ":-44").endsWith("_WOOL"));
    }

    @Test
    void theCornerTouchesNeitherStall() {
        DarkCorner.build((x, y, z, block) -> {
            assertTrue(x >= DarkCorner.MIN_X && x <= DarkCorner.MAX_X, "x " + x);
            assertTrue(x > Stalls.keeper(1).x() + 6 && x < Stalls.keeper(2).x() - 6.5, "x " + x);
        });
    }

    @Test
    void heWhispersOnceUntilSomebodyComesBackLater() {
        Whispers whispers = new Whispers();
        assertTrue(whispers.hear(PLAYER, 30, 0).isEmpty());
        assertEquals(Optional.of(Whispers.LINES.get(0)), whispers.hear(PLAYER, 8, 10));
        for (int second = 11; second < 500; second++) {
            assertTrue(whispers.hear(PLAYER, 8, second).isEmpty());
        }
        assertTrue(whispers.hear(PLAYER, 20, 500).isEmpty());
        assertEquals(Optional.of(Whispers.LINES.get(1)), whispers.hear(PLAYER, 8, 501));
        // Away and back too soon.
        assertTrue(whispers.hear(PLAYER, 20, 505).isEmpty());
        assertTrue(whispers.hear(PLAYER, 8, 510).isEmpty());
        assertEquals(Optional.of(Whispers.LINES.get(2)), whispers.hear(PLAYER, 8, 501 + Whispers.QUIET_SECONDS));
    }
}
