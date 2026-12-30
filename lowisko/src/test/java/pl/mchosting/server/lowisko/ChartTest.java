package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The map of the sea: what it uncovers, what it pays, and pictures of it to look at (build/mapa). */
class ChartTest {

    private static final List<Isle.Sight> SIGHTS = Sea.sights();

    private static ChartArt sea;
    private static MapInk ink;

    @BeforeAll
    static void paint() {
        sea = new ChartArt(new Sea());
        ink = new MapInk();
    }

    /** Somebody who can sail everywhere. */
    private static Journal sailor() {
        Journal journal = new Journal();
        journal.boats.add(Boat.FREGATA);
        return journal;
    }

    @Test
    void aGuestSeesTheMapButFindsAnIslandOnlyWithAnOwnBoat() {
        for (Island island : Island.values()) {
            Journal guest = new Journal();
            Voyage.News news = Voyage.look(guest, SIGHTS, island.x, island.z);
            assertFalse(news.squares().isEmpty(), "the map opens for a guest as well");
            boolean calm = island.water == Water.CALM;
            assertEquals(calm, news.strange().isEmpty());
            // Everybody starts in the port, nobody has to find it.
            assertEquals(
                    calm && island != Island.PORT,
                    news.found().stream().anyMatch(sight -> sight.id().equals(island.id())));
            assertEquals(calm ? island : Island.PORT, guest.farthest());
            assertEquals(guest.farthest(), Voyage.waters(guest, island.x, island.z));
            // Nothing is lost: with a boat for these waters the same place counts at once.
            for (Boat boat : Boat.values()) {
                if (boat.sails(island.water)) {
                    guest.boats.add(boat);
                    break;
                }
            }
            Voyage.News again = Voyage.look(guest, SIGHTS, island.x, island.z);
            assertTrue(again.strange().isEmpty());
            assertEquals(!calm, !again.found().isEmpty());
            assertEquals(island, Voyage.waters(guest, island.x, island.z));
        }
    }

    /** Whoever is somewhere in their own boat finds everything that is near, whatever waters are around. */
    @Test
    void everyBoatFindsWhatItGetsTo() {
        for (Boat boat : Boat.values()) {
            for (Isle.Sight sight : SIGHTS) {
                for (int angle = 0; angle < 360; angle += 15) {
                    double x = sight.x() + Math.cos(Math.toRadians(angle)) * (sight.near() - 0.5);
                    double z = sight.z() + Math.sin(Math.toRadians(angle)) * (sight.near() - 0.5);
                    boolean gets = Edge.at(x, z, boat)
                            .filter(edge -> edge.depth() >= 1)
                            .isEmpty();
                    Journal journal = new Journal();
                    journal.boats.clear();
                    journal.boats.add(boat);
                    assertEquals(
                            gets,
                            Voyage.look(journal, SIGHTS, x, z).found().contains(sight),
                            boat + " " + sight.id() + " from " + angle);
                }
            }
        }
    }

    /** Whoever is in a settlement has a flag at the portal that leads there instead of an arrow at the edge of the map. */
    @Test
    void thePortalToTheSettlementsIsOnTheMapAndTheSettlementsAreNot() {
        assertTrue(Sea.inside(Portals.PIER.door().x(), Portals.PIER.door().z()));
        for (int x = Sea.WEST; x < Sea.EAST; x++) {
            assertFalse(Lagoon.here(x));
        }
        for (Plot plot : List.of(new Plot(0), new Plot(Plot.PLACES), new Plot(5 * Plot.PLACES - 1))) {
            assertTrue(Lagoon.here(plot.worldX(0, 0)));
            assertFalse(Sea.inside(plot.worldX(0, 0), plot.worldZ(0, 0)));
        }
    }

    @Test
    void aPlaceIsFoundOnlyOnce() {
        Journal journal = sailor();
        Isle.Sight sight = SIGHTS.getFirst();
        Voyage.News news = Voyage.look(journal, SIGHTS, sight.x(), sight.z());
        assertTrue(news.found().contains(sight));
        long shells = journal.purse.shells();
        assertTrue(shells >= sight.shells());
        assertTrue(Voyage.look(journal, SIGHTS, sight.x(), sight.z()).found().isEmpty());
        Journal back = Journal.read(journal.write()).journal();
        assertTrue(Voyage.look(back, SIGHTS, sight.x(), sight.z()).found().isEmpty());
        assertEquals(shells, back.purse.shells());
        assertEquals(journal.chart, back.chart);
    }

    @Test
    void theWholeSeaCanBeUncoveredAndEveryQuarterPaysOnce() {
        Journal journal = new Journal();
        int quarters = 0;
        for (int z = Sea.NORTH + 40; z < Sea.SOUTH; z += 64) {
            for (int x = Sea.WEST; x < Sea.EAST; x += 16) {
                quarters += Voyage.look(journal, SIGHTS, x, z).quarters().size();
            }
        }
        assertEquals(100, Voyage.percent(journal));
        assertEquals(Voyage.Quarter.values().length, quarters);
        assertEquals(quarters, Journal.read(journal.write()).journal().charted);
    }

    @Test
    void theLastPlaceBringsTheGhostShipOnce() {
        Journal journal = sailor();
        for (Isle.Sight sight : SIGHTS) {
            assertFalse(journal.boats.contains(Boat.WIDMO), "too early, before " + sight.label());
            Voyage.look(journal, SIGHTS, sight.x(), sight.z());
        }
        assertEquals(Boat.WIDMO, journal.boat);
        Isle.Sight last = SIGHTS.getLast();
        assertFalse(Voyage.look(journal, SIGHTS, last.x(), last.z()).ship());
    }

    @Test
    void aLanternUncoversMore() {
        Journal plain = new Journal();
        Journal bright = new Journal();
        bright.upgrades.put(Upgrade.LATARNIA, Upgrade.LATARNIA.most());
        assertTrue(Voyage.look(plain, List.of(), -400, 0).squares().cardinality() * 2
                < Voyage.look(bright, List.of(), -400, 0).squares().cardinality());
    }

    @Test
    void theNamesOfAllIslandsCanBeWritten() {
        for (Island island : Island.values()) {
            for (char letter : island.name().toCharArray()) {
                assertTrue(MapLetters.knows(letter), island.name() + ": " + letter);
            }
        }
    }

    @Test
    void marksCoverNeitherEachOtherNorNames() {
        ChartSheet sheet = new ChartSheet(sea, ink, new Journal(), SIGHTS);
        for (int i = 0; i < SIGHTS.size(); i++) {
            Isle.Sight sight = SIGHTS.get(i);
            if (sight.mark() == Isle.Mark.WYSPA) {
                continue;
            }
            int[] place = sheet.place(i);
            int half = ChartSheet.small(sight) ? 3 : 4;
            // A boat that sails to the mark should still see the place itself.
            int moved = Math.max(
                    Math.abs(place[0] - ChartArt.pixelX(sight.x())), Math.abs(place[1] - ChartArt.pixelY(sight.z())));
            assertTrue(moved <= 9, sight.id() + " moved " + moved);
            for (int j = 0; j < i; j++) {
                int[] other = sheet.place(j);
                int apart = half + 1 + (ChartSheet.small(SIGHTS.get(j)) ? 3 : 4);
                assertTrue(
                        SIGHTS.get(j).mark() == Isle.Mark.WYSPA
                                || Math.abs(place[0] - other[0]) >= apart
                                || Math.abs(place[1] - other[1]) >= apart,
                        sight.id() + " covers " + SIGHTS.get(j).id());
            }
            for (Island island : Island.values()) {
                Clouds.Box name = sheet.name(island);
                assertTrue(
                        place[0] + half < name.left()
                                || place[0] - half > name.right()
                                || place[1] + half < name.top()
                                || place[1] - half > name.low(),
                        sight.id() + " covers the name of " + island);
            }
        }
    }

    @Test
    void picturesToLookAt() throws IOException {
        Journal journal = sailor();
        double x = Harbour.START_X;
        double z = Harbour.START_Z;
        Voyage.look(journal, SIGHTS, x, z);
        ChartSheet sheet = new ChartSheet(sea, ink, journal, SIGHTS);
        sheet.step(x, z);
        save(sheet, "0-start");
        for (; x > -300; x -= 4) {
            z += 2;
            Voyage.News news = Voyage.look(journal, SIGHTS, x, z);
            if (!news.squares().isEmpty()) {
                sheet.uncover(x, z);
            }
            news.found().forEach(sheet::found);
            sheet.step(x, z);
            if (Math.abs(x + 200) < 2) {
                save(sheet, "1-w-drodze");
            }
        }
        save(sheet, "2-zatoka");
        while (sheet.moving()) {
            sheet.step(x, z);
        }
        save(sheet, "3-po-chwili");
        for (int wz = Sea.NORTH; wz < Sea.SOUTH; wz += 32) {
            for (int wx = Sea.WEST; wx < Sea.EAST; wx += 32) {
                Voyage.look(journal, SIGHTS, wx, wz);
            }
        }
        SIGHTS.forEach(sight -> journal.sights.add(sight.id()));
        ChartSheet whole = new ChartSheet(sea, ink, journal, SIGHTS);
        assertFalse(whole.step(0, 0).isPresent());
        save(whole, "4-cale");
    }

    private static void save(ChartSheet sheet, String name) throws IOException {
        int big = 6;
        BufferedImage picture = new BufferedImage(ChartArt.SIDE * big, ChartArt.SIDE * big, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < picture.getHeight(); y++) {
            for (int x = 0; x < picture.getWidth(); x++) {
                picture.setRGB(x, y, MapInk.shown(sheet.ink(x / big, y / big)));
            }
        }
        Path folder = Path.of(Optional.ofNullable(System.getenv("MAPA")).orElse("build/mapa"));
        Files.createDirectories(folder);
        ImageIO.write(picture, "png", folder.resolve(name + ".png").toFile());
    }

    @Test
    void theSmallMapLiesInTheOtherHandUntilThePlayerPutsItAway() {
        assertTrue(Chart.small(Hotbar.ROD, false, false));
        assertFalse(Chart.small(Hotbar.MAP, false, false), "the big one needs both hands");
        assertFalse(Chart.small(Hotbar.ROD, true, false), "put away");
        assertFalse(Chart.small(Hotbar.ROD, false, true), "a big fish shows itself");
    }
}
