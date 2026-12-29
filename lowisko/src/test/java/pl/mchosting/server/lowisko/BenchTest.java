package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** The benches of the islands, and that no part of the sea hangs in the air beside the thing it belongs to. */
final class BenchTest {

    @Test
    void everyBenchIsThereAndHasRoomForSomebody() {
        for (Harbour.Spot seat : Sea.BENCHES) {
            String block = HarbourTest.at(seat.x(), seat.y(), seat.z());
            assertTrue(block.startsWith("spruce_stairs[") && block.contains("half=bottom"), seat + " " + block);
            assertTrue(HarbourTest.free(seat.x(), seat.y() + 1, seat.z()), seat + " has no room");
            assertTrue(HarbourTest.free(seat.x(), seat.y() + 2, seat.z()), seat + " has no room");
        }
    }

    /** Like the nest that hung beside its rock and the lamps under the roofs of the bay: touching at a corner is enough. */
    @Test
    void everythingIsHeldBySomethingThatReachesTheGround() {
        Map<Harbour.Spot, Boolean> open = new HashMap<>();
        HarbourTest.MAP.each((spot, block) -> {
            if (!block.equals("air") && !block.equals("water") && !block.startsWith("bubble_column")) {
                open.put(spot, true);
            }
        });
        List<String> wrong = new ArrayList<>();
        for (Harbour.Spot first : List.copyOf(open.keySet())) {
            if (open.remove(first) == null) {
                continue;
            }
            List<Harbour.Spot> part = new ArrayList<>(List.of(first));
            boolean held = false;
            for (int i = 0; i < part.size(); i++) {
                Harbour.Spot at = part.get(i);
                for (int way = 0; way < 27; way++) {
                    Harbour.Spot next =
                            new Harbour.Spot(at.x() + way % 3 - 1, at.y() + way / 3 % 3 - 1, at.z() + way / 9 - 1);
                    if (open.remove(next) != null) {
                        part.add(next);
                    }
                    held |= next.y() <= Harbour.SEA || next.y() <= Sea.floor(next.x(), next.z());
                }
            }
            if (!held) {
                wrong.add(part.size() + " blocks at " + first);
            }
        }
        assertEquals(List.of(), wrong);
    }
}
