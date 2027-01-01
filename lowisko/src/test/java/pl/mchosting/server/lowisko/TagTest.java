package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.junit.jupiter.api.Test;

/** What lies in the inventory of a player: everything has a place of its own, a picture in the pack and words that fit. */
final class TagTest {

    private static final Path PACK = Path.of("../resourcepack/pack/assets/mchosting/items/lowisko");

    /** Pixels in the letters of the game: wider words would not fit beside the inventory on a small screen. */
    private static final int WIDEST = 230;

    private static List<Journal> players() {
        List<Journal> all = new ArrayList<>();
        all.add(new Journal());
        Journal rich = new Journal();
        rich.schooling.course().finish();
        rich.home.stage = 10;
        rich.purse = new Purse(999_999_999);
        rich.rods.addAll(EnumSet.allOf(Rod.class));
        rich.rod = Rod.TECZOWA;
        rich.boats.addAll(EnumSet.allOf(Boat.class));
        for (Island island : Island.values()) {
            rich.sights.add(island.id());
        }
        rich.travels = Optional.of(Travel.Paid.MCOINY);
        all.add(rich);
        for (int i = 0; i < 60; i++) {
            Journal journal = WindowTest.somebody(new Random(i));
            if (i % 2 == 0) {
                journal.schooling.course().finish();
            }
            all.add(journal);
        }
        return all;
    }

    @Test
    void everyPlaceIsItsOwn() {
        Set<Integer> slots = new HashSet<>();
        for (Locker place : Locker.values()) {
            assertTrue(slots.add(place.slot), place.name());
            assertTrue(place.slot >= Locker.FIRST && place.slot <= Locker.LAST, place.name());
            assertEquals(Optional.of(place), Locker.at(place.slot));
            assertEquals(-1, Locker.fish(place.slot));
        }
        for (int fish = 0; fish < Locker.FISH; fish++) {
            assertTrue(slots.add(Locker.slot(fish)), "fish " + fish);
            assertEquals(fish, Locker.fish(Locker.slot(fish)));
        }
        assertEquals(Optional.empty(), Locker.at(0));
        assertEquals(-1, Locker.fish(0));
    }

    /** As Fiq wanted it: the bait in the lower left corner, the album in the lower right one, the statistics beside it, the shop above them. */
    @Test
    void theCornersAreWhereTheyWereWanted() {
        assertEquals(27, Locker.LURE.slot);
        assertEquals(35, Locker.ALBUM.slot);
        assertEquals(Locker.ALBUM.slot - 1, Locker.STATS.slot);
        assertEquals(Locker.STATS.slot - 9, Locker.SHOP.slot);
        assertEquals(Locker.STATS.slot - 1, Locker.NEXT_BOAT.slot);
        assertEquals(Locker.STATS.slot - 2, Locker.NEXT_ROD.slot);
    }

    /** What is in the hotbar is not there a second time, and the lowest row is two blocks of four with one free place between them. */
    @Test
    void nothingLiesThereTwice() {
        for (int slot = 27; slot <= Locker.LAST; slot++) {
            assertEquals(slot != 31, Locker.at(slot).isPresent(), "slot " + slot);
        }
        for (int slot : List.of(Hotbar.ROD, Hotbar.BAIT, Hotbar.BOAT, Hotbar.BELL)) {
            assertTrue(Hotbar.opens(slot), "slot " + slot);
        }
        // The map has a click of its own, and the door leads away.
        assertFalse(Hotbar.opens(Hotbar.MAP));
        assertFalse(Hotbar.opens(Hotbar.DOOR));
    }

    @Test
    void everythingHasAPictureAndWordsThatFit() {
        for (Journal journal : players()) {
            for (Locker place : Locker.values()) {
                Tag.of(journal, place).ifPresent(tag -> {
                    if (!tag.model().isEmpty()) {
                        assertTrue(Files.exists(PACK.resolve(tag.model() + ".json")), tag.model());
                    }
                    assertTrue(tag.count() >= 1, place.name());
                    fits(tag.name());
                    tag.lore().forEach(TagTest::fits);
                    assertTrue(tag.lore().getLast().startsWith("<yellow>Kliknij"), place + ": " + tag.lore());
                });
            }
        }
        Tag rest = Tag.rest(312);
        assertEquals(312, rest.count());
        assertTrue(Files.exists(PACK.resolve(rest.model() + ".json")));
    }

    private static void fits(String line) {
        String words = MiniMessage.miniMessage().stripTags(line);
        assertFalse(words.contains("<"), line);
        assertTrue(Texts.width(words, line.contains("<b>")) <= WIDEST, words + ": " + Texts.width(words, false));
    }

    /** Only what is different is sent again. */
    @Test
    void theSameThingsLookTheSame() {
        for (int seed = 0; seed < 20; seed++) {
            Journal one = WindowTest.somebody(new Random(seed));
            Journal two = WindowTest.somebody(new Random(seed));
            for (Locker place : Locker.values()) {
                assertEquals(Tag.of(one, place), Tag.of(two, place), place.name());
            }
        }
    }

    private static Tag tag(Journal journal, Locker place) {
        return Tag.of(journal, place).orElseThrow();
    }

    private static boolean says(Tag tag, String words) {
        return tag.lore().stream().map(MiniMessage.miniMessage()::stripTags).anyMatch(line -> line.contains(words));
    }

    @Test
    void theNextRodSaysWhetherItIsTimeToGoBack() {
        Journal journal = new Journal();
        Rod next = Goals.rod(journal).orElseThrow();
        journal.purse = new Purse(0);
        Tag tag = tag(journal, Locker.NEXT_ROD);
        assertTrue(
                says(tag, "Brakuje jeszcze " + Words.lacking(next.price)),
                tag.lore().toString());
        assertFalse(tag.shines());
        journal.purse = new Purse(next.price - 1);
        journal.net.add(
                new Catch(Species.PLOTKA.id(), Island.PORT, Rarity.ZWYKLA, 100, 100, Optional.empty(), false, false));
        tag = tag(journal, Locker.NEXT_ROD);
        assertTrue(says(tag, "Wracaj!"), tag.lore().toString());
        assertTrue(tag.shines());
        journal.purse = new Purse(next.price);
        tag = tag(journal, Locker.NEXT_ROD);
        assertTrue(says(tag, "Stać Cię!"), tag.lore().toString());
        assertTrue(tag.shines());
    }

    /** Whoever has bought everything reads how to get the rest. */
    @Test
    void whatNobodySellsIsShownLast() {
        Journal journal = new Journal();
        for (Rod rod : Rod.values()) {
            if (!RodShelf.given(rod)) {
                journal.rods.add(rod);
            }
        }
        assertTrue(tag(journal, Locker.NEXT_ROD).name().contains("do zdobycia"));
        journal.rods.addAll(EnumSet.allOf(Rod.class));
        assertEquals(Optional.empty(), Tag.of(journal, Locker.NEXT_ROD));
        for (Boat boat : Boat.values()) {
            if (boat.price > 0) {
                journal.boats.add(boat);
            }
        }
        assertTrue(tag(journal, Locker.NEXT_BOAT).name().contains("do zdobycia"));
        journal.boats.addAll(EnumSet.allOf(Boat.class));
        assertEquals(Optional.empty(), Tag.of(journal, Locker.NEXT_BOAT));
    }

    /** The first words of the lessons about the tree have to be true. */
    @Test
    void theTreeShinesWhileThereIsSomethingToLearn() {
        Journal journal = new Journal();
        assertFalse(tag(journal, Locker.TREE).shines());
        journal.practice = Practice.begins(4);
        Tag tree = tag(journal, Locker.TREE);
        assertTrue(tree.shines());
        assertEquals(Skills.points(journal), tree.count());
    }
}
