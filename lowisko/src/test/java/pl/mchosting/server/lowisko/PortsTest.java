package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class PortsTest {

    private static final Catch FISH =
            new Catch("plotka", Island.PORT, Rarity.ZWYKLA, 200, 50, Optional.empty(), false, false);

    private static Journal with(Boat... boats) {
        Journal journal = new Journal();
        journal.boats.addAll(List.of(boats));
        return journal;
    }

    private static Island at(Isle.Dock dock) {
        return dock.island();
    }

    /** Left beside the icy port with a raft, came back on its pier: there is no way to sail away from there. */
    @Test
    void nobodyComesBackToAPortTheyHaveNotFound() {
        Journal journal = with();
        Isle.Dock fjord = Sea.docks().stream()
                .filter(dock -> dock.island() == Island.FIORD)
                .findFirst()
                .orElseThrow();
        assertEquals(Island.PORT, at(Ports.nearest(journal, fjord.x(), fjord.z() + 170)));
        // Not even one that a friend has shown them, as long as no boat of their own gets there.
        journal.sights.add(Island.FIORD.id());
        assertEquals(Island.PORT, at(Ports.nearest(journal, fjord.x(), fjord.z() + 170)));
        journal.boats.add(Edge.helps(Island.FIORD.water));
        assertEquals(Island.FIORD, at(Ports.nearest(journal, fjord.x(), fjord.z() + 170)));
        journal.sights.clear();
        assertEquals(Island.PORT, at(Ports.nearest(journal, fjord.x(), fjord.z() + 170)));
    }

    /** The boat that has gone down lies at that pier again, so it has to be one this boat sails to. */
    @Test
    void aBoatThatHasGoneDownComesToAPortItSailsTo() {
        Journal journal = with(Boat.TRATWA, Boat.KUTER);
        double x = Island.FIORD.x + 100;
        double z = Island.FIORD.z + 80;
        assertEquals(Island.PORT, Ports.harbour(journal, Boat.KUTER, x, z), "they know no other");
        journal.sights.add(Island.FIORD.id());
        assertEquals(Island.FIORD, Ports.harbour(journal, Boat.KUTER, x, z));
        assertEquals(Island.PORT, Ports.harbour(journal, Boat.TRATWA, x, z));
        Isle.Dock bay = Ports.pier(Island.ZATOKA);
        journal.sights.add(Island.ZATOKA.id());
        assertEquals(Island.ZATOKA, Ports.harbour(journal, Boat.TRATWA, bay.x() - 60, bay.z() + 20));
    }

    @Test
    void fromEverywhereThereIsAPierAndABoatGetsAwayFromIt() {
        for (Boat boat : Boat.values()) {
            for (boolean traveller : new boolean[] {false, true}) {
                Journal journal = with(boat);
                if (traveller) {
                    Arrays.stream(Island.values()).map(Island::id).forEach(journal.sights::add);
                    journal.chart.set(0, Sea.CELLS * Sea.CELLS);
                }
                for (int x = Sea.WEST; x < Sea.EAST; x += 16) {
                    for (int z = Sea.NORTH; z < Sea.SOUTH; z += 16) {
                        Isle.Dock dock = Ports.nearest(journal, x, z);
                        assertTrue(traveller || dock.island() == Island.PORT, "not found yet: " + dock);
                        assertTrue(
                                Stream.of(boat, Boat.TRATWA)
                                        .anyMatch(one -> Edge.at(dock.boatX(), dock.boatZ(), one)
                                                .flatMap(Edge::water)
                                                .isEmpty()),
                                boat + " cannot sail away from " + dock);
                    }
                }
            }
        }
    }

    /** The first thing to see on an island is where one sells and buys, and not the water behind the pier. */
    @Test
    void whoeverIsBroughtToAnIslandLooksAtItsSellers() {
        for (Island island : Island.values()) {
            Isle.Dock pier = Ports.pier(island);
            float look = Ports.welcome(island);
            assertTrue(aside(look, pier, pier.boatX(), pier.boatZ()) > 60, island + " looks at the water");
            Sea.stands().stream()
                    .filter(stand -> stand.island() == island)
                    .filter(stand -> stand.role() == Isle.Role.RYBAK || stand.role() == Isle.Role.WEDKARZ)
                    .forEach(stand -> assertTrue(aside(look, pier, stand.x(), stand.z()) < 50, stand.toString()));
        }
    }

    /** In every port somebody brings the players home: near the pier, before their eyes and in front of nobody else. */
    @Test
    void aKeeperOfTheSettlementsWaitsAtEveryPier() {
        for (Island island : Island.values()) {
            Isle.Stand host = Market.host(island);
            assertEquals(Isle.Role.GOSPODARZ, host.role());
            assertEquals(island, Sea.zone(host.x(), host.z()));
            if (island == Island.PORT) {
                continue; // there everybody comes out on the head of the pier, and he stands beside the way from it
            }
            Isle.Dock pier = Ports.pier(island);
            assertTrue(Math.hypot(host.x() - pier.x(), host.z() - pier.z()) < 11, island.label);
            assertTrue(aside(Ports.welcome(island), pier, host.x(), host.z()) < 35, island.label);
            Isle.Dock back = new Isle.Dock(null, host.x(), host.y(), host.z(), 0, 0, 0, 0);
            assertTrue(aside(host.yaw(), back, pier.x(), pier.z()) < 30, island + " he looks at whoever comes");
            double to = Math.atan2(host.z() - pier.z(), host.x() - pier.x());
            for (Isle.Stand other : Sea.stands()) {
                if (other.island() == island && other.role() != Isle.Role.PIRAT) {
                    double beside = Math.toDegrees(Math.atan2(other.z() - pier.z(), other.x() - pier.x()) - to);
                    assertTrue(Math.abs(Math.IEEEremainder(beside, 360)) > 9, host + " hides " + other);
                    assertTrue(Math.hypot(other.x() - host.x(), other.z() - host.z()) > 3, host + " " + other);
                }
            }
            assertNotEquals(Market.name(Market.host(Island.PORT)), Market.name(host));
        }
    }

    /** How far aside of a look something is, in degrees. */
    private static double aside(float look, Isle.Dock pier, double x, double z) {
        double to = Math.toDegrees(Math.atan2(pier.x() - x, z - pier.z()));
        return Math.abs(Math.IEEEremainder(to - look, 360));
    }

    /** The landings of the archipelago are no islands: who has been there has them on the map. */
    @Test
    void aLandingIsFoundWhenItIsOnTheMap() {
        Journal journal = with(Boat.LODZ);
        for (Archipelago.Stop stop : Archipelago.STOPS) {
            assertEquals(Island.PORT, at(Ports.nearest(journal, stop.x(), stop.z())), stop.name());
        }
        for (Archipelago.Stop stop : Archipelago.STOPS) {
            Voyage.look(journal, List.of(), stop.x(), stop.z());
            assertEquals(stop.dock(), Ports.nearest(journal, stop.x(), stop.z()), stop.name());
        }
    }

    /** Whoever falls off the pier of a friend's port comes up at that pier, and not at the other end of the sea. */
    @Test
    void outOfTheWaterOneComesToThePierBesideIt() {
        for (Isle.Dock dock : Sea.docks(0)) {
            assertEquals(dock, Ports.ashore(with(), dock.boatX(), dock.boatZ()));
        }
        Isle.Dock settled = Sea.docks(Lagoon.FIRST + 10).getFirst();
        assertEquals(settled, Ports.ashore(with(), settled.x() + 1, settled.z()));
    }

    @Test
    void theCaptainGoesOnInTheirBoatAndEverybodyElseAtAPier() {
        Journal journal = with(Boat.LODZ);
        Optional<Boat> boat = Optional.of(Boat.LODZ);
        // Far out, between the islands.
        double x = -150.4;
        double z = 40.6;
        assertTrue(Sea.open(x, z));
        assertEquals(Optional.of(new Journal.Place(-151, 40, boat, -90)), Ports.left(journal, x, z, boat, 270));
        assertEquals(Optional.empty(), Ports.left(journal, x, z, Optional.empty(), 0), "nothing to lose");
        journal.net.add(FISH);
        assertEquals(Optional.of(new Journal.Place(-151, 40)), Ports.left(journal, x, z, Optional.empty(), 0));
        // Beside the port and in a settlement there is no way left.
        for (double[] near : new double[][] {{-30, -30}, {Lagoon.FIRST, 40}}) {
            assertEquals(Optional.empty(), Ports.left(journal, near[0], near[1], boat, 0));
        }
    }

    @Test
    void aBoatIsThereAgainOnlyWhereItCanBe() {
        Journal journal = with(Boat.LODZ);
        Journal.Place open = new Journal.Place(-151, 40, Optional.of(Boat.LODZ), 0);
        assertEquals(Optional.of(Boat.LODZ), Ports.boat(journal, open));
        assertEquals(Optional.empty(), Ports.boat(journal, new Journal.Place(-151, 40)));
        assertEquals(Optional.empty(), Ports.boat(with(), open), "it belongs to somebody else");
        Journal.Place ice = new Journal.Place(Island.FIORD.x, Island.FIORD.z + 60, Optional.of(Boat.LODZ), 0);
        assertEquals(Optional.empty(), Ports.boat(journal, ice), "the ice is too thick for it");
    }
}
