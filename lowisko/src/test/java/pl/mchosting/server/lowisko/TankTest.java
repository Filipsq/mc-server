package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Follows the fish of every aquarium for some minutes, with the sizes of the real models. */
final class TankTest {

    private static final int SECONDS = 240;

    /** The largest and the smallest models take turns, so that every place meets every size. */
    private static Species species(int fish, int stage) {
        return Species.values()[(fish * 37 + stage * 11) % Species.values().length];
    }

    @Test
    void noFishLeavesTheWaterOrSwimsThroughACoral() {
        List<String> wrong = new ArrayList<>();
        for (int stage = 1; stage <= Stage.MOST; stage++) {
            House house = House.of(stage);
            Tank tank = house.tank().orElseThrow();
            int count = Stage.of(stage).fish;
            int inside = 0;
            for (int fish = 0; fish < count; fish++) {
                Species species = species(fish, stage);
                FishSize size = FishSize.of(species.id());
                double scale = size.scale(tank, species.rarity);
                for (int half = 0; half < SECONDS * 2; half++) {
                    Tank.Spot at = tank.swim(fish, count, size.ahead() * 2 * scale, size.up() * scale, half / 2.0);
                    if (!tank.holds(at.x(), at.y(), at.z())) {
                        wrong.add("stage " + stage + " fish " + fish + " at " + at);
                    }
                    if (touches(house, at, size, scale)) {
                        inside++;
                    }
                }
            }
            double part = 100.0 * inside / (count * SECONDS * 2);
            if (part > 1) {
                wrong.add("stage " + stage + ": " + Math.round(part) + "% of the time in a coral");
            }
        }
        assertTrue(
                wrong.isEmpty(),
                wrong.size() + ", such as " + wrong.stream().limit(12).toList());
    }

    /** Whether the head, the back, the belly or the root of the tail is in a coral. */
    private static boolean touches(House house, Tank.Spot at, FishSize size, double scale) {
        double way = Math.toRadians(at.yaw());
        for (double along : new double[] {-0.55, 0, 0.8}) {
            for (double up : new double[] {-0.5, 0.5}) {
                double x = at.x() - Math.sin(way) * along * size.ahead() * scale;
                double z = at.z() + Math.cos(way) * along * size.ahead() * scale;
                double y = at.y() + up * size.up() * scale;
                String block = house.at((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z));
                if (block.endsWith("_coral_block") || block.equals("sea_lantern")) {
                    return true;
                }
            }
        }
        return false;
    }

    @Test
    void theDearestFishHasTheBestPlace() {
        for (int stage = 1; stage <= Stage.MOST; stage++) {
            Tank tank = House.of(stage).tank().orElseThrow();
            for (int second = 0; second < SECONDS; second++) {
                Tank.Spot first = tank.swim(0, Stage.of(stage).fish, 1.5, 0.4, second);
                assertTrue(first.y() - tank.y0() < 2.2, "at the height of the eyes in stage " + stage);
                double glass = tank.round()
                        ? tank.x1() - Math.hypot(first.x() - tank.x0(), first.z() - tank.z0())
                        : first.z() - tank.z0();
                assertTrue(glass < 1.8, "near the glass in stage " + stage + ": " + glass);
            }
        }
    }

    @Test
    void fishSwimCalmlyAndWithTheHeadAhead() {
        for (int stage = 1; stage <= Stage.MOST; stage++) {
            Tank tank = House.of(stage).tank().orElseThrow();
            int count = Stage.of(stage).fish;
            for (int fish = 0; fish < count; fish++) {
                for (double second = 0; second < 60; second += 0.5) {
                    Tank.Spot one = tank.swim(fish, count, 1.2, 0.3, second);
                    Tank.Spot next = tank.swim(fish, count, 1.2, 0.3, second + 0.05);
                    double dx = next.x() - one.x();
                    double dz = next.z() - one.z();
                    double pace = Math.hypot(dx, dz) * 20;
                    assertTrue(pace < 1.6, "stage " + stage + " fish " + fish + ": " + pace + " blocks a second");
                    if (pace > 0.12) {
                        double way = Math.toDegrees(Math.atan2(-dx, dz));
                        double off = Math.abs(Math.IEEEremainder(way - one.yaw(), 360));
                        assertTrue(off < 25, "stage " + stage + " fish " + fish + " looks " + off + " degrees aside");
                    }
                }
            }
        }
    }

    @Test
    void theWaterCannotRunOut() {
        for (int stage = 1; stage <= Stage.MOST; stage++) {
            House house = House.of(stage);
            Tank tank = house.tank().orElseThrow();
            List<String> open = new ArrayList<>();
            house.blocks().forEach((spot, block) -> {
                if (block.equals("water") && spot.y() > Harbour.SEA) {
                    for (int[] way : new int[][] {{1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, -1, 0}}) {
                        String beside = house.at(spot.x() + way[0], spot.y() + way[1], spot.z() + way[2]);
                        if (beside.equals("air")) {
                            open.add(spot + " " + beside);
                        }
                    }
                }
            });
            assertTrue(
                    open.isEmpty(),
                    "stage " + stage + ": " + open.stream().limit(5).toList());
            assertTrue(tank.high() > 1.8 && tank.panes().size() == (tank.round() ? 8 : 1));
        }
    }

    @Test
    void everyFishOfTheGameHasASize() {
        Set<String> alike = new HashSet<>();
        for (Species species : Species.values()) {
            FishSize size = FishSize.of(species.id());
            assertTrue(size.ahead() > 0.1 && size.ahead() < 2 && size.up() < 2, species.id() + " " + size);
            alike.add(size.toString());
        }
        assertTrue(alike.size() > 40, "measured, not guessed: " + alike.size());
        assertEquals(FishSize.of("nieznana"), FishSize.of("tez"));
    }
}
