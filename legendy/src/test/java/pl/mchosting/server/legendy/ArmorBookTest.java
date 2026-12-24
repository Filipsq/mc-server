package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.ArmorBook.State;
import pl.mchosting.server.legendy.ArmorBook.Step;
import pl.mchosting.server.legendy.combat.ArmorPart;
import pl.mchosting.server.legendy.combat.ArmorSet;
import pl.mchosting.server.legendy.combat.Wardrobe;

/** What the armour windows say about a set and its parts, and where their buttons lie. */
final class ArmorBookTest {
    private static ArmorBook book(Wardrobe wardrobe, int gems, int unlocked) {
        return new ArmorBook(wardrobe, gems, unlocked);
    }

    @Test
    void aBeginnerIsSentToTheFirstDungeonAndSeesWhereTheOthersBegin() {
        ArmorBook book = book(new Wardrobe(), 150, 0);
        assertEquals(Step.SEARCH, book.step(ArmorSet.GOBLIN));
        assertEquals(State.GIFT, book.state(ArmorSet.GOBLIN, ArmorPart.HEAD));
        for (ArmorSet set : ArmorSet.values()) {
            assertEquals(set == ArmorSet.GOBLIN, book.open(set), set.title);
            if (set == ArmorSet.GOBLIN) continue;
            assertEquals(Step.LOCKED, book.step(set), set.title);
            assertEquals(State.SHUT, book.state(set, ArmorPart.FEET), set.title);
        }
        // Kragor lives in the dungeons 26 to 30.
        assertFalse(book(new Wardrobe(), 0, 24).open(ArmorSet.KRAGOR));
        assertTrue(book(new Wardrobe(), 0, 25).open(ArmorSet.KRAGOR));
    }

    @Test
    void theForgeAsksForFragmentsAndCrystals() {
        ArmorSet set = ArmorSet.KRAGOR;
        Wardrobe wardrobe = new Wardrobe();
        for (int level : List.of(25, 26, 27)) wardrobe.win(level);
        assertFalse(book(wardrobe, 99_999, 30).forge(set), "three fragments");
        wardrobe.win(28);
        assertTrue(book(wardrobe, set.price(), 30).forge(set));
        assertFalse(book(wardrobe, set.price() - 1, 30).forge(set), "a crystal short");
        assertEquals(State.SHUT, book(wardrobe, set.price() - 1, 30).state(set, ArmorPart.CHEST));
        assertEquals(State.FORGE, book(wardrobe, set.price(), 30).state(set, ArmorPart.CHEST));
        assertTrue(wardrobe.forge(set, ArmorPart.CHEST));
        ArmorBook book = book(wardrobe, set.price(), 30);
        assertEquals(State.WORN, book.state(set, ArmorPart.CHEST));
        assertEquals(State.SHUT, book.state(set, ArmorPart.HEAD));
        assertEquals(Step.SEARCH, book.step(set));
        for (int i = 0; i < 12; i++) wardrobe.win(29);
        assertEquals(Step.FORGE, book.step(set), "enough for the other three");
    }

    @Test
    void whatIsNotWornCanBePutOn() {
        Wardrobe wardrobe = new Wardrobe();
        wardrobe.give(ArmorSet.GOBLIN);
        ArmorBook book = book(wardrobe, 0, 1);
        assertEquals(Step.COMPLETE, book.step(ArmorSet.GOBLIN));
        assertEquals(0, book.spare(ArmorSet.GOBLIN));
        wardrobe.takeOff(ArmorPart.LEGS);
        assertEquals(State.OWNED, book.state(ArmorSet.GOBLIN, ArmorPart.LEGS));
        assertEquals(Step.WEAR, book.step(ArmorSet.GOBLIN));
        assertEquals(1, book.spare(ArmorSet.GOBLIN));
        assertEquals(4 + 3, ArmorArt.badge(book, ArmorSet.GOBLIN), "three of four parts are worn");
        // Hidden armour is there to be put on again, all of it.
        wardrobe.hide(true);
        assertEquals(0, book.worn(ArmorSet.GOBLIN));
        assertEquals(4, book.spare(ArmorSet.GOBLIN));
        assertEquals(4, ArmorArt.badge(book, ArmorSet.GOBLIN), "the player has all four and wears none");
        for (ArmorPart part : ArmorPart.values()) assertEquals(State.OWNED, book.state(ArmorSet.GOBLIN, part));
    }

    @Test
    void everySlotOfTheWindowDoesOneThing() {
        List<int[]> sets = new ArrayList<>(List.of(ArmorSets.DUMMY, PaintedScreen.STRIP, ArmorSets.ARMOR));
        sets.addAll(List.of(ArmorSets.SHOP, new int[] {ArmorSets.HELP, LegendStyle.BACK, LegendStyle.CLOSE}));
        for (ArmorSet set : ArmorSet.values()) sets.add(ArmorSets.slots(set));
        whole(sets);
        List<int[]> card = new ArrayList<>(List.of(rect(0, 29), PaintedScreen.STRIP, PaintedScreen.WIDE));
        card.add(new int[] {LegendStyle.BACK, LegendStyle.CLOSE});
        for (ArmorPart part : ArmorPart.values()) card.add(ArmorCard.slots(part));
        whole(card);
    }

    private static int[] rect(int first, int last) {
        return MenuScreen.rect(first, last);
    }

    /** These slots are the whole window, each of them once. */
    private static void whole(List<int[]> areas) {
        Set<Integer> slots = new HashSet<>();
        for (int[] area : areas) for (int slot : area) assertTrue(slots.add(slot), "twice: " + slot);
        assertEquals(54, slots.size());
        assertTrue(slots.stream().allMatch(slot -> slot >= 0 && slot < 54));
    }

    @Test
    void nothingIsTakenOffUnderThePointer() {
        // A window comes up with the pointer over the middle of its lowest row.
        assertEquals(49, ArmorSets.HELP);
        for (int[] button : List.of(ArmorSets.ARMOR, ArmorSets.SHOP, ArmorSets.DUMMY))
            assertTrue(Arrays.stream(button).noneMatch(slot -> slot == ArmorSets.HELP));
    }
}
