package pl.mchosting.server.lowy;

import java.util.Arrays;
import java.util.List;

/**
 * Which spot of the pen ({@link Plot#slot}) each placed animal gets. In a divided pen an animal
 * goes to the section its owner chose while there is room; the rest fill the ground in order, and
 * what does not fit there goes up to the second floor.
 */
final class PenSpots {

    private PenSpots() {}

    /**
     * @param sections the chosen section of each placed animal (0 any, 1 to 4), in order
     * @param divided true if the pen has its sections (the owner bought them)
     * @param upperFloor true if the pen has the second floor
     * @return the spot of each animal, or -1 for one that does not fit anywhere
     */
    static int[] assign(List<Integer> sections, boolean divided, boolean upperFloor) {
        int total = Plot.GROUND_SPOTS + (upperFloor ? Plot.UPPER_SPOTS : 0);
        boolean[] taken = new boolean[total];
        int[] spots = new int[sections.size()];
        Arrays.fill(spots, -1);
        if (divided) {
            for (int i = 0; i < spots.length; i++) {
                int section = sections.get(i);
                if (section < 1 || section > Plot.SECTIONS) {
                    continue;
                }
                int first = Plot.firstSpot(section - 1);
                for (int spot = first; spot < first + Plot.sectionSpots(); spot++) {
                    if (!taken[spot]) {
                        taken[spot] = true;
                        spots[i] = spot;
                        break;
                    }
                }
            }
        }
        int next = 0;
        for (int i = 0; i < spots.length; i++) {
            if (spots[i] >= 0) {
                continue;
            }
            while (next < total && taken[next]) {
                next++;
            }
            if (next < total) {
                taken[next] = true;
                spots[i] = next;
            }
        }
        return spots;
    }
}
