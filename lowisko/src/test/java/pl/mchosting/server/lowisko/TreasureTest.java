package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** Where the treasures are buried, what is in the chests, what the pirate asks for, and who wears the crown. */
final class TreasureTest {

    private static final Path PACK = Path.of("../resourcepack/pack/assets/mchosting");

    /** Knows every island. */
    private static Journal captain() {
        Journal journal = new Journal();
        for (Island island : Island.values()) {
            journal.sights.add(island.id());
        }
        return journal;
    }

    // ---- where they are

    @Test
    void everyTreasureCanBeReachedOnFootFromTheDock() {
        List<String> wrong = new ArrayList<>();
        for (Isle.Dock dock : Sea.docks()) {
            Set<HarbourTest.Stand> reach = HarbourTest.reach(dock.x(), dock.y(), dock.z());
            for (Spot spot : Spot.of(dock.island())) {
                if (!reach.contains(new HarbourTest.Stand(spot.x(), spot.z(), spot.y()))) {
                    wrong.add(spot.id() + " cannot be reached");
                }
                // Room for the hole and for the chest that comes out of it.
                int flat = 0;
                for (int i = 0; i < 9; i++) {
                    if (reach.contains(new HarbourTest.Stand(spot.x() - 1 + i % 3, spot.z() - 1 + i / 3, spot.y()))) {
                        flat++;
                    }
                }
                if (flat < 7) {
                    wrong.add(spot.id() + " is not flat: " + flat);
                }
                for (int up = 0; up < 4; up++) {
                    if (!HarbourTest.free(spot.x(), spot.y() + up, spot.z())) {
                        wrong.add(spot.id() + " has no air above it");
                    }
                }
            }
        }
        assertEquals(List.of(), wrong);
    }

    @Test
    void nothingIsBuriedWherePeopleWorkOrFish() {
        assertEquals(60, Spot.ALL.size());
        assertEquals(60, Spot.ALL.stream().map(Spot::id).distinct().count());
        for (Island island : Island.values()) {
            assertEquals(12, Spot.of(island).size(), island.label);
        }
        for (Spot spot : Spot.ALL) {
            assertSame(spot.island(), Sea.zone(spot.x(), spot.z()), spot.id());
            assertFalse(Sea.open(spot.x(), spot.z()), spot.id());
            for (Isle.Stand stand : Sea.stands()) {
                assertTrue(spot.away(stand.x(), stand.z()) > 6, spot.id() + " is before " + stand.role());
            }
            for (Isle.Dock dock : Sea.docks()) {
                assertTrue(spot.away(dock.x(), dock.z()) > 8, spot.id() + " is on a pier");
            }
            for (Spot other : Spot.ALL) {
                assertTrue(other == spot || spot.away(other.x() + 0.5, other.z() + 0.5) > 5, spot.id() + other.id());
            }
            // The X lies on the map, not at its edge.
            int x = spot.x() - spot.left(), z = spot.z() - spot.top();
            assertTrue(Math.min(x, z) >= 8 && Math.max(x, z) < Survey.SIDE - 8, spot.id());
        }
    }

    @Test
    void thePirateStandsOnTheDeckOfHisRaft() {
        Isle.Stand pirate = Sea.stands().stream()
                .filter(stand -> stand.role() == Isle.Role.PIRAT)
                .findFirst()
                .orElseThrow();
        int x = (int) Math.floor(pirate.x()), y = (int) pirate.y(), z = (int) Math.floor(pirate.z());
        assertNotEquals("water", HarbourTest.MAP.at(x, y - 1, z));
        assertTrue(Joins.solid(HarbourTest.MAP.at(x, y - 1, z)));
        for (int i = 0; i < 9; i++) {
            assertTrue(HarbourTest.free(x - 1 + i % 3, y, z - 1 + i / 3), "a thing stands in the pirate");
        }
        assertTrue(HarbourTest.free(x, y + 1, z) && HarbourTest.free(x, y + 2, z));
    }

    // ---- the maps

    /** Two maps of every island are written to build/mapa, to look at. */
    @Test
    void everyMapHasAnXAndALineThatLeadsToIt() throws Exception {
        MapInk ink = new MapInk();
        Path folder = Path.of("build/mapa");
        Files.createDirectories(folder);
        for (Spot spot : Spot.ALL) {
            byte[] map = TreasureArt.draw(HarbourTest.MAP, spot, ink);
            assertEquals(TreasureArt.SIDE * TreasureArt.SIDE, map.length);
            BufferedImage picture = new BufferedImage(128, 128, BufferedImage.TYPE_INT_ARGB);
            int red = 0;
            for (int i = 0; i < map.length; i++) {
                int colour = map[i] == 0 ? 0 : 0xFF000000 | MapInk.shown(map[i]);
                picture.setRGB(i % 128, i / 128, colour);
                int x = i % 128 - (spot.x() - spot.left()) * TreasureArt.ZOOM;
                int y = i / 128 - (spot.z() - spot.top()) * TreasureArt.ZOOM;
                if (Math.abs(x) < 9
                        && Math.abs(y) < 9
                        && (colour >> 16 & 255) > 150
                        && (colour >> 8 & 255) < 80
                        && (colour & 255) < 80) {
                    red++;
                }
            }
            assertTrue(red > 25, spot.id() + " has no X: " + red);
            if (spot.id().matches(".*_(1|7)")) {
                ImageIO.write(
                        picture,
                        "png",
                        folder.resolve("skarb_" + spot.id() + ".png").toFile());
            }
        }
    }

    @Test
    void theWordsGetHotterOnTheWay() {
        Spot spot = Spot.of("port_1").orElseThrow();
        double x = spot.x() + 0.5, z = spot.z() + 0.5;
        assertTrue(Treasures.words(spot, x, spot.y(), z, 0).contains("Kop!"));
        assertTrue(Treasures.words(spot, x, spot.y() + 6, z, 0).contains("niżej"));
        assertTrue(Treasures.words(spot, x, spot.y() - 6, z, 0).contains("wyżej"));
        assertTrue(Treasures.words(spot, x - 8, spot.y(), z, 0).contains("Gorąco"));
        assertTrue(Treasures.words(spot, x - 20, spot.y(), z, 0).contains("Ciepło"));
        assertTrue(Treasures.words(spot, x - 45, spot.y(), z, 0).contains("Zimno"));
        assertTrue(Treasures.words(spot, -280, 64, 181, 0).contains(Island.PORT.label));
        assertTrue(Treasures.words(spot, Lagoon.middle(0), 64, 60, 0).contains(Island.PORT.label));
    }

    // ---- the chests

    @Test
    void atMostThreeMapsAndNeverTheSameTwice() {
        Journal journal = captain();
        Random random = new Random(3);
        for (int i = 0; i < Hoard.MAPS; i++) {
            assertTrue(Loot.map(journal, random).isPresent());
        }
        assertEquals(3, new HashSet<>(journal.hoard.maps).size());
        assertEquals(Optional.empty(), Loot.map(journal, random));
        journal.purse = journal.purse.plus(10_000_000);
        long before = journal.purse.shells();
        assertEquals(Shop.Answer.OWNED, Loot.buy(journal, random));
        assertEquals(before, journal.purse.shells(), "a map that has no room costs nothing");
    }

    @Test
    void aBeginnerGetsMapsOfThePortOnly() {
        for (int seed = 0; seed < 50; seed++) {
            Journal journal = new Journal();
            assertSame(
                    Island.PORT,
                    Loot.map(journal, new Random(seed)).orElseThrow().island());
        }
    }

    @Test
    void allTwentyAreFoundInTheEndAndTheSetsPayOnce() {
        for (int seed = 0; seed < 40; seed++) {
            Journal journal = captain();
            Random random = new Random(seed);
            int dry = 0, chests = 0, sets = 0, all = 0;
            while (!journal.hoard.complete()) {
                Spot spot = Loot.map(journal, random).orElseThrow();
                long before = journal.purse.shells();
                Loot.Found found = Loot.dig(journal, spot, random).orElseThrow();
                assertEquals(before + found.shells(), journal.purse.shells());
                assertEquals(Optional.empty(), Loot.dig(journal, spot, random), "a map is used up");
                dry = found.relic().isPresent() ? 0 : dry + 1;
                assertTrue(dry <= Loot.MERCY);
                found.relic().ifPresent(relic -> assertSame(spot.island(), relic.island));
                sets += found.four().isPresent() ? 1 : 0;
                all += found.all() ? 1 : 0;
                chests++;
            }
            assertEquals(5, sets);
            assertEquals(1, all);
            assertTrue(chests >= 20 && chests < 60, "chests " + chests);
            assertEquals(chests, journal.hoard.dug);
            // From now on only shells, and more of them.
            Spot spot = Loot.map(journal, random).orElseThrow();
            Loot.Found more = Loot.dig(journal, spot, random).orElseThrow();
            assertTrue(more.relic().isEmpty() && !more.all());
            assertTrue(more.shells() > Loot.worth(journal, Loot.CHEST) * 130 / 100);
        }
    }

    /** Buying maps only to dig them up again must not bring shells, or nobody would fish any more. */
    @Test
    void aBoughtMapCostsMoreThanItsChestBrings() {
        assertTrue(Loot.PRICE > Loot.CHEST * 160 / 100 * 115 / 100);
        // All twenty with every reward, and only with maps of the pirate and all the luck of the world.
        assertTrue(20 * Loot.PRICE > 20 * Loot.CHEST + 5 * Loot.FOUR + Loot.ALL);
    }

    @Test
    void theHoardIsSavedWithTheJournal() {
        Journal journal = captain();
        journal.hoard.relics.add(Relic.HELM);
        journal.hoard.maps.addAll(
                List.of(Spot.of("fiord_3").orElseThrow(), Spot.of("port_12").orElseThrow()));
        journal.hoard.dug = 7;
        journal.hoard.dry = 1;
        Hoard back = Journal.read(journal.write()).journal().hoard;
        assertEquals(journal.hoard.relics, back.relics);
        assertEquals(journal.hoard.maps, back.maps);
        assertEquals(7, back.dug);
        assertEquals(1, back.dry);
    }

    @Test
    void anOldJournalAndASpotThatIsGoneLoseNothing() {
        Journal journal = captain();
        journal.hoard.maps.add(Spot.of("wulkan_2").orElseThrow());
        String saved = journal.write();
        Journal.Read gone = Journal.read(saved.replace("wulkan_2\"", "wulkan_99\""));
        assertEquals(1, gone.journal().hoard.maps.size());
        assertSame(Island.WULKAN, gone.journal().hoard.maps.getFirst().island());
        assertFalse(gone.damaged());
        Hoard old = Journal.read("{\"version\":1}").journal().hoard;
        assertTrue(old.maps.isEmpty() && old.relics.isEmpty() && old.dug == 0);
    }

    // ---- the crown

    private static final UUID ANIA = new UUID(0, 1), BARTEK = new UUID(0, 2);

    @Test
    void theCrownGoesOnlyToARealLead() {
        Fortune fortune = new Fortune();
        fortune.put(ANIA, "Ania", 100);
        assertEquals(Optional.empty(), fortune.settle(), "that is no fortune");
        assertEquals(400, fortune.missing(ANIA, 100));
        fortune.put(ANIA, "Ania", 10_000);
        assertEquals("Ania", fortune.settle().orElseThrow().name());
        fortune.put(BARTEK, "Bartek", 10_100);
        assertEquals("Ania", fortune.settle().orElseThrow().name());
        assertEquals(100, fortune.missing(BARTEK, 10_100));
        fortune.put(BARTEK, "Bartek", 10_200);
        assertEquals("Bartek", fortune.settle().orElseThrow().name());
        assertEquals(0, fortune.missing(BARTEK, 10_200));
        // Whoever spends everything loses it.
        fortune.put(BARTEK, "Bartek", 3);
        assertEquals("Ania", fortune.settle().orElseThrow().name());
    }

    @Test
    void theChangeIsToldOnceAndNotAllTheTime() {
        Fortune fortune = new Fortune();
        fortune.put(ANIA, "Ania", 10_000);
        fortune.settle();
        long now = 1_800_000_000_000L;
        assertEquals("Ania", fortune.news(now).orElseThrow().name());
        assertEquals(Optional.empty(), fortune.news(now + 1000));
        fortune.put(BARTEK, "Bartek", 20_000);
        fortune.settle();
        assertEquals(Optional.empty(), fortune.news(now + 2000));
        assertEquals("Bartek", fortune.news(now + Fortune.QUIET).orElseThrow().name());
    }

    @Test
    void theListLivesThroughARestart() {
        Fortune fortune = new Fortune();
        fortune.put(ANIA, "Ania", 10_000);
        fortune.put(BARTEK, "Bartek", 9_000);
        fortune.settle();
        fortune.news(1_800_000_000_000L);
        String saved = fortune.write().orElseThrow();
        assertEquals(Optional.empty(), fortune.write(), "nothing new");
        Fortune next = new Fortune();
        next.put(BARTEK, "Bartek", 9_500);
        next.restore(saved);
        assertEquals("Ania", next.settle().orElseThrow().name());
        assertEquals(10_200 - 9_500, next.missing(BARTEK, 9_500));
        assertEquals(Optional.empty(), next.news(1_900_000_000_000L), "everybody knows already");
        assertThrows(RuntimeException.class, () -> new Fortune().restore("{\"players\":[{}]}"));
    }

    // ---- the pack and the windows

    @Test
    void everythingThatIsShownIsInThePack() {
        List<String> models = new ArrayList<>(List.of(Crown.MODEL, "ikona_mapa_skarbu", "duza_mapa_skarbu"));
        models.addAll(DigShow.MODELS);
        for (Relic relic : Relic.values()) {
            models.addAll(List.of(
                    relic.model().substring("lowisko/".length()),
                    "ikona_skarb_" + relic.id(),
                    "cien_skarb_" + relic.id()));
        }
        for (String model : models) {
            assertTrue(Files.exists(PACK.resolve("items/lowisko/" + model + ".json")), model);
            assertTrue(Files.exists(PACK.resolve("models/item/lowisko/" + model + ".json")), model);
        }
    }

    @Test
    void theWordsOfThePirateFitHisWindow() {
        for (String name : List.of("WWWWWWWWWWWWWWWW", "Gracz_Z_Nickiem1")) {
            String words = PirateWindow.wears(new Fortune.Rich(ANIA, name, 99_999_999));
            words.codePoints()
                    .filter(code -> code != ' ')
                    .forEach(code -> assertTrue(WindowArt.knows(WindowArt.Size.S, code), words));
            assertTrue(WindowArt.width(WindowArt.Size.S, words) <= 150, words);
        }
        assertTrue(WindowArt.width(
                        WindowArt.Size.S,
                        PirateWindow.lacks(Optional.of(new Fortune.Rich(ANIA, "A", 999_999_999)), 999_999_999))
                <= 150);
    }
}
