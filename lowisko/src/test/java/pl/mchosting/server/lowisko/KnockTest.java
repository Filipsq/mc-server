package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

final class KnockTest {

    private static List<House> houses() {
        return House.all().subList(1, Stage.MOST + 1);
    }

    /** The first block of the house on a line through the middle of the glass, from in front of it or from behind. */
    private static Harbour.Spot seen(House house, int from, int step) {
        Tank tank = house.tank().orElseThrow();
        int x = (int) Math.floor(tank.middleX());
        for (int z = from; ; z += step) {
            String block = house.at(x, tank.y0() + 1, z);
            if (!block.equals("air")) {
                return new Harbour.Spot(x, tank.y0() + 1, z);
            }
        }
    }

    @Test
    void whoLooksAtTheFishMeansTheAquarium() {
        for (House house : houses()) {
            assertTrue(Knock.aquarium(house, seen(house, -5, 1)), "from the path, stage " + house.stage());
            Tank tank = house.tank().orElseThrow();
            int behind = (int) (tank.round() ? tank.z0() + tank.x1() + 3 : tank.z1() + 3);
            assertTrue(Knock.aquarium(house, seen(house, behind, -1)), "from inside, stage " + house.stage());
        }
    }

    @Test
    void thePathInFrontOfAHouseIsNearEnough() {
        for (House house : houses()) {
            Harbour.Spot glass = seen(house, -5, 1);
            assertTrue(glass.z() + 4.5 < Knock.SIGHT, "stage " + house.stage() + ": " + glass);
        }
    }

    @Test
    void fromTheFrontEveryWallWillDoButNoDoor() {
        for (House house : houses()) {
            int walls = 0;
            for (Map.Entry<Harbour.Spot, String> entry : house.blocks().entrySet()) {
                String block = entry.getValue();
                boolean front = Knock.front(house, entry.getKey(), -4.5);
                if (block.contains("_door[")
                        || block.equals("water")
                        || block.equals("air")
                        || entry.getKey().y() <= Harbour.DECK) {
                    assertFalse(front, block + " " + entry.getKey());
                } else {
                    assertTrue(front, block + " " + entry.getKey());
                    walls++;
                }
                assertFalse(Knock.front(house, entry.getKey(), 24), "from the jetty behind the house");
            }
            assertTrue(walls > 100);
        }
    }

    /** The benches behind the tank are there to sit down and look. */
    @Test
    void inTheRoomTheBenchesAreNotTheAquarium() {
        for (House house : houses()) {
            house.blocks().forEach((spot, block) -> {
                boolean bench = block.contains("_stairs[") && block.contains("half=bottom") && spot.y() == House.FEET;
                if (bench) {
                    assertFalse(Knock.aquarium(house, spot), "stage " + house.stage() + " " + spot);
                    assertFalse(Knock.front(house, spot, spot.z() - 1.5), "stage " + house.stage() + " " + spot);
                }
            });
        }
    }

    @Test
    void theWaysOutKeepTheirClick() {
        assertTrue(Hotbar.leaves(Hotbar.BOAT) && Hotbar.leaves(Hotbar.BELL) && Hotbar.leaves(Hotbar.DOOR));
        assertFalse(Hotbar.leaves(Hotbar.ROD) || Hotbar.leaves(Hotbar.HOME) || Hotbar.leaves(Hotbar.MAP));
    }

    @Test
    void everyBlockOfAPlotIsFoundAgain() {
        for (int number = 0; number < 2 * Plot.PLACES; number++) {
            Plot plot = new Plot(number);
            for (int x = -Plot.WIDE; x <= Plot.WIDE; x += 7) {
                for (int z = Plot.FRONT; z <= Plot.BACK; z++) {
                    int worldX = plot.x(x, z);
                    int worldZ = plot.z(x, z);
                    assertEquals(new Harbour.Spot(x, 70, z), plot.spot(worldX, 70, worldZ));
                    assertEquals(Optional.of(plot), Plot.at(worldX, worldZ));
                }
            }
            assertEquals(Optional.empty(), Plot.at(plot.x(0, Plot.FRONT - 1), plot.z(0, Plot.FRONT - 1)));
        }
        assertEquals(Optional.empty(), Plot.at(0, 0), "the port");
    }

    @Test
    void allFishFitIntoTheWindowOfAGuest() {
        for (Stage stage : Stage.values()) {
            assertTrue(stage.fish <= GuestWindow.SHOWN, stage.label);
        }
    }
}
