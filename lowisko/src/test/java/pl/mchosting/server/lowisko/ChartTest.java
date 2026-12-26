package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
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

    @Test
    void aPlaceIsFoundOnlyOnce() {
        Journal journal = new Journal();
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
            for (char letter : island.label.toUpperCase(Locale.ROOT).toCharArray()) {
                assertTrue(MapLetters.knows(letter), island.label + ": " + letter);
            }
        }
    }

    @Test
    void picturesToLookAt() throws IOException {
        Journal journal = new Journal();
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
}
