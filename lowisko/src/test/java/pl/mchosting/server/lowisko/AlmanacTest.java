package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

final class AlmanacTest {

    @Test
    void anEventIsNeverTogetherWithLewiatan() {
        for (long number = 0; number < 40; number++) {
            Almanac.Entry entry = Almanac.entry(number);
            long since = Math.floorMod(entry.begins() - Almanac.CALL, Tide.EVERY);
            assertTrue(since > Tide.STAYS, "it is announced after he has gone");
            assertTrue(Math.floorMod(entry.ends(), Tide.EVERY) < Tide.EVERY - Tide.CALL, "over before he is called");
        }
    }

    @Test
    void theClockAloneSaysWhatIsOn() {
        Almanac.Entry entry = Almanac.entry(1_000_000);
        assertEquals(entry, Almanac.next(entry.begins()));
        assertEquals(entry, Almanac.next(entry.ends() - 1));
        assertEquals(1_000_001, Almanac.next(entry.ends()).number());
        assertTrue(entry.on(entry.begins()));
        assertFalse(entry.on(entry.begins() - 1));
        assertTrue(entry.told(entry.begins() - Almanac.CALL));
        assertFalse(entry.told(entry.ends()));
    }

    /** A raft crosses the whole sea before an event is over, but nobody is sent there for its last minute. */
    @Test
    void nobodyIsSentToAnEventThatIsOverWhenTheyArrive() {
        for (long number = 0; number < 10; number++) {
            Almanac.Entry entry = Almanac.entry(number);
            double x = entry.spot().x();
            double z = entry.spot().z();
            for (Island island : Island.values()) {
                assertTrue(entry.inTime(island.x, island.z, Boat.TRATWA.speed, entry.begins() - Almanac.CALL));
            }
            assertTrue(entry.inTime(x, z, Boat.TRATWA.speed, entry.ends() - Almanac.WORTH));
            assertFalse(entry.inTime(x, z, Boat.TRATWA.speed, entry.ends() - Almanac.WORTH + 1));
            assertFalse(entry.inTime(x + 600, z, Boat.TRATWA.speed, entry.ends() - 90));
        }
    }

    @Test
    void everyKindComesToEveryPlaceAndNeverTwiceBesideOneIsland() {
        Set<String> seen = new HashSet<>();
        for (long number = 0; number < 40; number++) {
            Almanac.Entry entry = Almanac.entry(number);
            seen.add(entry.occasion() + " " + entry.spot());
            assertNotEquals(
                    entry.spot().near(), Almanac.entry(number + 1).spot().near());
            assertNotEquals(entry.occasion(), Almanac.entry(number + 1).occasion());
        }
        assertEquals(40, seen.size());
    }

    @Test
    void anEventIsOnOpenWater() {
        for (Almanac.Spot spot : Almanac.SPOTS) {
            assertEquals(spot.near(), Sea.zone(spot.x(), spot.z()));
            for (int dx = -Almanac.REACH; dx <= Almanac.REACH; dx += 2) {
                for (int dz = -Almanac.REACH; dz <= Almanac.REACH; dz += 2) {
                    if (Math.hypot(dx, dz) <= Almanac.REACH) {
                        assertTrue(Sea.floor(spot.x() + dx, spot.z() + dz) < Harbour.SEA - 5, spot.toString());
                    }
                }
            }
        }
    }

    @Test
    void theLightOfAStarLiesInsideTheEvent() {
        Almanac.Entry entry = Almanac.entry(3);
        for (long number = 0; number < Almanac.STAYS / Stars.EVERY; number++) {
            Stars.Star star = Stars.star(entry, number);
            assertTrue(entry.away(star.x(), star.z()) + Stars.WIDE < Almanac.REACH);
            assertFalse(Stars.seen(entry, star.lands()).isEmpty());
            assertTrue(Stars.lit(entry, star.lands() + 1, star.x(), star.z()));
            assertEquals(0, star.light(star.lands() - 0.1));
            assertEquals(0, star.light(star.lands() + Stars.SHINES + 0.01));
        }
        assertFalse(Stars.lit(
                entry, 30, entry.spot().x() + Almanac.REACH + 1, entry.spot().z()));
    }
}
