package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.Runaway.Floor;
import pl.mchosting.server.legendy.Runaway.Spot;
import pl.mchosting.server.legendy.Wilds.Shape;

final class RunawayTest {
    private static final double HALF_X = Vault.HALF_X - 1, HALF_Z = Vault.HALF_Z - 1;

    @Test
    void aBagFallsEveryFiveSecondsAndThenHeVanishes() {
        Runaway thief = new Runaway(new Random(1));
        List<Integer> falls = new ArrayList<>();
        int frame = 0;
        while (!thief.gone()) {
            frame++;
            if (thief.drops()) falls.add(frame);
        }
        assertEquals(List.of(20, 40, 60, 80), falls);
        assertEquals(0, thief.bags());
        assertEquals(84, frame);
    }

    /** The complaint this class was written for: he used to run into a corner and stay there. */
    @Test
    void heRunsAllOverEveryHallAndNeverStaysInACorner() {
        for (int region = 0; region < 10; region++)
            for (int variant = 0; variant < 6; variant++) {
                WildCanvas room = WildBuilder.build(region * 5 + variant % 5, Shape.HALL, variant);
                Floor floor = (x, z) -> Math.abs(x) <= HALF_X
                        && Math.abs(z) <= HALF_Z
                        && WildsTest.walkable(room.get((int) Math.floor(x), 1, (int) Math.floor(z)))
                        && WildsTest.walkable(room.get((int) Math.floor(x), 2, (int) Math.floor(z)));
                String name = region + " " + variant;
                Runaway thief = new Runaway(new Random(region * 10L + variant));
                Spot at = new Spot(5, 5), player = new Spot(0, 0);
                int west = 0, east = 0, north = 0, south = 0, cornered = 0, still = 0;
                for (int frame = 0; frame < 400; frame++) {
                    Spot next = thief.run(at, List.of(player), HALF_X, HALF_Z, floor);
                    if (at.to(next) < .5) still++;
                    assertTrue(floor.free(next.x(), next.z()), name + " runs into a wall");
                    at = next;
                    // The player sprints after him, as far as the floor lets them.
                    double d = Math.max(.001, player.to(at)), step = Math.min(1.1, d);
                    player = new Spot(
                            player.x() + (at.x() - player.x()) / d * step,
                            player.z() + (at.z() - player.z()) / d * step);
                    if (at.x() < -6) west++;
                    if (at.x() > 6) east++;
                    if (at.z() < -5) north++;
                    if (at.z() > 5) south++;
                    if (Math.abs(at.x()) > HALF_X - 4 && Math.abs(at.z()) > HALF_Z - 4) cornered++;
                }
                assertTrue(Math.min(Math.min(west, east), Math.min(north, south)) > 25, name + " stays on one side");
                assertTrue(cornered < 12, name + " in a corner for " + cornered);
                assertTrue(still < 4, name + " stands still for " + still);
            }
    }

    @Test
    void heTurnsRoundInFrontOfAPlayer() {
        Runaway thief = new Runaway(new Random(4));
        Floor open = (x, z) -> Math.abs(x) <= HALF_X && Math.abs(z) <= HALF_Z;
        Spot at = new Spot(-12, 0);
        for (int i = 0; i < 6; i++) at = thief.run(at, List.of(), HALF_X, HALF_Z, open);
        Spot before = thief.run(at, List.of(), HALF_X, HALF_Z, open);
        Spot player = new Spot(at.x() + (before.x() - at.x()) * 4, at.z() + (before.z() - at.z()) * 4);
        at = before;
        double closest = at.to(player);
        for (int i = 0; i < 12; i++) {
            at = thief.run(at, List.of(player), HALF_X, HALF_Z, open);
            closest = Math.min(closest, at.to(player));
        }
        assertTrue(closest > 1.5, "ran into the player: " + closest);
        assertTrue(at.to(player) > Runaway.SCARED, "still next to the player: " + at.to(player));
    }

    @Test
    void walledInHeStaysWhereHeIs() {
        Spot at = new Spot(3, 3);
        assertEquals(at, new Runaway(new Random(2)).run(at, List.of(), HALF_X, HALF_Z, (x, z) -> false));
    }
}
