package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;

/** The small fish around a float: who fights with a fish of their own must not take one of them for it. */
final class FryTest {

    private static final int END = 6_000;

    /** How many ticks every leap is seen, by the fish and the age at which it begins. */
    private static Map<String, Integer> seen(int[]... fights) {
        Fry fry = new Fry(Island.ZATOKA, 9, 4_711, END);
        Map<String, Integer> seen = new TreeMap<>();
        for (int age = 0; age < END; age++) {
            for (int fish = 0; fish < fry.fish(); fish++) {
                int which = fish;
                fry.leap(fish, age).ifPresent(leap -> seen.merge(which + " " + (int) leap.starts(), 1, Integer::sum));
            }
            for (int[] fight : fights) {
                if (age >= fight[0] && age < fight[1] && age % 5 == 0) {
                    fry.hush(age);
                }
            }
        }
        return seen;
    }

    @Test
    void nobodyLeapsWhileSomebodyFights() {
        Map<String, Integer> calm = seen();
        Map<String, Integer> quiet = seen(new int[] {1_000, 1_600}, new int[] {1_630, 2_400});
        int gone = 0;
        for (Map.Entry<String, Integer> leap : calm.entrySet()) {
            int starts = Integer.parseInt(leap.getKey().split(" ")[1]);
            boolean fight = starts >= 1_003 && starts < 1_600 || starts >= 1_633 && starts < 2_400;
            boolean free = starts < 1_000 || starts >= 2_420;
            int left = quiet.getOrDefault(leap.getKey(), 0);
            // A leap is seen from its first to its last tick or not at all.
            assertTrue(left == 0 || left == leap.getValue(), leap + " is seen for " + left);
            if (fight) {
                assertEquals(0, left, "leaps during a fight: " + leap);
                gone++;
            } else if (free) {
                assertEquals(leap.getValue(), left, "is gone without a fight: " + leap);
            }
        }
        assertTrue(gone > 15, "only " + gone);
        assertTrue(calm.keySet().containsAll(quiet.keySet()));
    }
}
