package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Portals one walks through: nobody runs past the picture, and nobody is taken along who has not walked in. */
final class DoorwayTest {

    /** Looks to the south, like those on the market. */
    private static final Doorway SOUTH = new Doorway(100.5, -31.5, 0, 2);

    /** Blocks in a tick of somebody who sneaks, walks, runs and leaps. */
    private static final double[] PACES = {0.06, 0.21, 0.28, 0.6, 1.1};

    /** Walks a straight line past a place and counts how often somebody came in. */
    private static int entries(Doorway door, double x, double z, double wayX, double wayZ, double pace) {
        double length = Math.hypot(wayX, wayZ);
        int count = 0;
        double lastX = x - wayX / length * 10;
        double lastZ = z - wayZ / length * 10;
        for (double done = -10 + pace; done < 10; done += pace) {
            double nextX = x + wayX / length * done;
            double nextZ = z + wayZ / length * done;
            count += door.entered(lastX, lastZ, nextX, nextZ) ? 1 : 0;
            lastX = nextX;
            lastZ = nextZ;
        }
        return count;
    }

    @Test
    void whoeverWalksThroughIsIn() {
        for (float yaw : new float[] {0, 90, -135, 180, 33}) {
            Doorway door = new Doorway(100.5, -31.5, yaw, 2);
            double[] front = door.front(1);
            double wayX = front[0] - door.x();
            double wayZ = front[1] - door.z();
            for (double pace : PACES) {
                assertEquals(1, entries(door, door.x(), door.z(), -wayX, -wayZ, pace), "from the front, " + yaw);
                assertEquals(1, entries(door, door.x(), door.z(), wayX, wayZ, pace), "from behind, " + yaw);
                assertEquals(1, entries(door, door.x(), door.z(), -wayX - wayZ, wayX - wayZ, pace), "askew, " + yaw);
            }
        }
    }

    @Test
    void whoeverWalksByIsNot() {
        for (double pace : PACES) {
            assertEquals(0, entries(SOUTH, 100.5, -29.5, 1, 0, pace), "before it");
            assertEquals(0, entries(SOUTH, 103.5, -31.5, 0, 1, pace), "beside it");
        }
    }

    /** The boat puts its crew ashore somewhere near, and a teleport may end anywhere. */
    @Test
    void whoeverIsPutThereHasNotWalkedIn() {
        assertFalse(SOUTH.entered(80, 0, 100.5, -31.5));
        assertFalse(SOUTH.entered(100.5, -26, 100.5, -31.5));
        assertFalse(SOUTH.entered(100.5, -31.6, 100.5, -31.4), "they stand in it already");
    }

    @Test
    void theFrontIsWhereItLooks() {
        double[] south = SOUTH.front(3);
        assertEquals(100.5, south[0], 1e-9);
        assertEquals(-28.5, south[1], 1e-9);
        double[] pier = Portals.PIER.door().front(1);
        assertEquals(Portals.PIER.door().x() + 1, pier[0], 1e-9);
        assertEquals(0.5, pier[1], 1e-9, "straight along the middle of the pier");
        assertTrue(Portals.PIER.door().entered(-38.9, 0.5, -39.1, 0.5), "whoever walks on along the pier goes through");
    }

    /** There is firm ground before it and in it, and whoever comes back to the port does not stand in it. */
    @Test
    void thePortalOfThePortStandsOnThePier() {
        Doorway door = Portals.PIER.door();
        List<String> wrong = new ArrayList<>();
        Sea sea = new Sea();
        for (double before = -0.8; before <= 3.2; before += 0.4) {
            double[] at = door.front(before);
            for (double aside = -1.6; aside <= 1.6; aside += 0.4) {
                double x = at[0] + aside * Math.cos(Math.toRadians(door.yaw()));
                double z = at[1] + aside * Math.sin(Math.toRadians(door.yaw()));
                String floor = sea.at((int) Math.floor(x), Harbour.DECK, (int) Math.floor(z));
                String feet = sea.at((int) Math.floor(x), Harbour.DECK + 1, (int) Math.floor(z));
                if (floor.equals("air") || floor.equals("water") || !feet.equals("air")) {
                    wrong.add(before + " " + aside + ": " + floor + ", " + feet);
                }
            }
        }
        assertEquals(List.of(), wrong);
        Paths.Point out = Portals.PLANKS;
        assertFalse(door.entered(out.x(), out.z() - 1, out.x(), out.z()));
        assertTrue(door.away(out.x(), out.z()) < 8, "they see where they have come from");
        assertEquals("spruce_planks", sea.at((int) Math.floor(out.x()), Harbour.DECK, (int) Math.floor(out.z())));
    }
}
