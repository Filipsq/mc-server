package pl.mchosting.server.kosmetyki;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ShopFontTest {

    /** Where every picture of a title lands: the character and the x of its left edge, in writing order. */
    private static List<int[]> positions(String title) {
        List<int[]> out = new ArrayList<>();
        int pen = 8;
        for (int i = 0; i < title.length(); i++) {
            char c = title.charAt(i);
            if (c >= 0xF801 && c <= 0xF809) {
                pen -= 1 << (c - 0xF801);
            } else if (c >= 0xF811 && c <= 0xF819) {
                pen += 1 << (c - 0xF811);
            } else {
                out.add(new int[] {c, pen});
                pen += width(c) + 1;
            }
        }
        return out;
    }

    /** Widths of the pictures as shop3.py draws them. */
    private static int width(char c) {
        if (c >= ShopFont.FIRST_WINDOW && c < ShopFont.FIRST_WINDOW + 0x100) {
            return 44;
        }
        if ((c >= ShopFont.SUB_DIGITS && c < ShopFont.DIGITS + 10)
                || (c >= ShopFont.BIG_PRICE_DIGITS && c < ShopFont.BIG_PRICE_DIGITS + 10)
                || (c >= ShopFont.AFTER_DIGITS && c < ShopFont.AFTER_DIGITS + 10)) {
            return 5;
        }
        if (c >= ShopFont.EFFECTS_SWITCH && c < ShopFont.EFFECTS_SWITCH + 2) {
            return 54;
        }
        if ((c >= ShopFont.BUTTON && c < ShopFont.CHIP + 2 && c < ShopFont.TILE_ON)
                || (c >= ShopFont.BIG && c < ShopFont.BIG + 0x100)) {
            return 64;
        }
        if (c >= ShopFont.TILE_ON && c < ShopFont.TILE_ON + 2) {
            return 18;
        }
        if (c >= ShopFont.SMALL && c < ShopFont.SMALL + 0x200) {
            return 16;
        }
        if (c >= ShopFont.NAME && c < ShopFont.NAME + 0x200) {
            return (c - ShopFont.NAME) % 2 == 0 ? 64 : 16;
        }
        if (c >= ShopFont.PAGE_DIGITS && c < ShopFont.PRICE_DIGITS + 10) {
            return 4;
        }
        if (c >= ShopFont.CARD && c < ShopFont.CARD + 3) {
            return 36;
        }
        if (c >= ShopFont.FILTER_ON && c < ShopFont.NO_FILTER + 2) {
            return 18;
        }
        if (c >= ShopFont.OWN_OUTFIT && c < ShopFont.OWN_OUTFIT + 2) {
            return 44;
        }
        if (c == ShopFont.GIVEN_CARD) {
            return 36;
        }
        if (c == ShopFont.GIVEN_CHIP) {
            return 64;
        }
        if (c >= ShopFont.EMBLEM && c <= ShopFont.EMBLEM + ShopFont.GIVEN) {
            return 16;
        }
        if (c >= ShopFont.TITLE && c < ShopFont.TITLE + 10) {
            return 64;
        }
        if (c >= ShopFont.COLLECTION_NAME && c < ShopFont.COLLECTION_CARD) {
            return (c - ShopFont.COLLECTION_NAME) % 2 == 0 ? 64 : 16;
        }
        if (c >= ShopFont.COLLECTION_HINT && c < ShopFont.COLLECTION_HINT + 9) {
            return 54;
        }
        if ((c >= ShopFont.COLLECTION_BIG && c < ShopFont.COLLECTION_NAME)
                || (c >= ShopFont.COLLECTION_PARTS && c < ShopFont.COLLECTION_HINT)) {
            return 64;
        }
        if (c >= ShopFont.TAB && c < ShopFont.TAB + 64) {
            return ((c - ShopFont.TAB) / 8 == 1 || (c - ShopFont.TAB) / 8 == 5) ? 36 : 54;
        }
        return 30;
    }

    private static int at(List<int[]> positions, char c) {
        return positions.stream()
                .filter(p -> p[0] == c)
                .findFirst()
                .orElseThrow(() -> new AssertionError("no " + Integer.toHexString(c)))[1];
    }

    @Test
    void piecesOfTheWindowLieSideBySide() {
        List<int[]> at = positions(ShopFont.title(ShopFont.MAIN, 0));
        for (int row = 0; row < 4; row++) {
            for (int piece = 0; piece < 4; piece++) {
                int[] glyph = at.get(row * 4 + piece);
                assertEquals(ShopFont.FIRST_WINDOW + row * 4 + piece, glyph[0]);
                assertEquals(piece * 44, glyph[1]);
            }
        }
    }

    @Test
    void mcoinsEndAtTheRightOfThePill() {
        for (long mcoins : new long[] {0, 7, 950, 75_602, 123_456, 1_234_567}) {
            List<int[]> at = positions(ShopFont.title(ShopFont.MAIN, mcoins));
            int[] last = at.get(at.size() - 1);
            assertEquals(ShopFont.BALANCE_RIGHT, last[1] + ShopFont.DIGIT_ADVANCE, "mcoins " + mcoins);
            assertTrue(at.get(16)[1] >= ShopFont.BALANCE_LEFT, "mcoins " + mcoins);
        }
    }

    @Test
    void thousandsStandApartWhileTheyFit() {
        assertEquals("0", ShopFont.balance(-5, 43));
        assertEquals("950", ShopFont.balance(950, 43));
        assertEquals("75 602", ShopFont.balance(75_602, 43));
        assertEquals("123 456", ShopFont.balance(123_456, 43));
        assertEquals("1234567", ShopFont.balance(1_234_567, 43));
        assertEquals("123456", ShopFont.balance(123_456, 37));
    }

    @Test
    void categoryWindowPutsEverythingOnItsSlots() {
        List<ShopFont.Card> cards = List.of(
                new ShopFont.Card(5, 450, ShopFont.State.SALE),
                new ShopFont.Card(6, 10_000, ShopFont.State.SALE),
                new ShopFont.Card(7, 300, ShopFont.State.WORN));
        List<int[]> at = positions(ShopFont.category(1, 36, List.of(0, 2, 3), 1, cards, 2, 3, true, true, 75_602));
        // Tabs: the second shown tab is shelf 2 of category 1, lit, two slots to the right of the first.
        assertEquals(7, at(at, (char) (ShopFont.TAB + 8)));
        assertEquals(7 + 36, at(at, (char) (ShopFont.TAB + 8 + 2 * 2 + 1)));
        assertEquals(7 + 72, at(at, (char) (ShopFont.TAB + 8 + 2 * 3)));
        // Cards and their pictures: 36 pixels apart, starting at the first column of slots.
        assertEquals(7 + 36, at(at, (char) (ShopFont.PRODUCT + 6)) - 3);
        assertEquals(7 + 72, at(at, (char) (ShopFont.CARD + 2)));
        // The price of the first card ends 32 pixels into it; the long one stays right of its coin.
        assertEquals(7 + 32, at(at, ShopFont.PRICE_DIGITS) + 5);
        assertTrue(at(at, (char) (ShopFont.PRICE_DIGITS + 1)) >= 7 + 36 + 12);
        // "2/3" around the middle of the page slot, and the lit filter on slot 48.
        assertEquals(88 - 7, at(at, (char) (ShopFont.PAGE_DIGITS + 2)));
        assertEquals(7 + 54, at(at, ShopFont.FILTER_ON));
        assertEquals(7 + 90, at(at, (char) (ShopFont.FILTER_ON + 1)));
    }

    @Test
    void productWindowShowsThePriceOrTheState() {
        List<int[]> sale = positions(ShopFont.product(0, 12, 900, ShopFont.State.SALE, false, false, 5_000));
        assertEquals(26, at(sale, (char) (ShopFont.NAME + 24)));
        assertEquals(90, at(sale, (char) (ShopFont.NAME + 25)));
        assertEquals(20, at(sale, (char) (ShopFont.BIG + 12)));
        assertEquals(161 - 3 * 6, at(sale, (char) (ShopFont.BIG_PRICE_DIGITS + 9)));
        assertEquals(101, at(sale, (char) (ShopFont.BUTTON + ShopFont.BUY)));
        assertEquals(101, at(sale, (char) (ShopFont.BUTTON + ShopFont.STAR_OFF)));
        List<int[]> worn = positions(ShopFont.product(0, 12, 900, ShopFont.State.WORN, true, true, 5_000));
        assertEquals(101, at(worn, (char) (ShopFont.CHIP + 1)));
        assertEquals(101, at(worn, (char) (ShopFont.BUTTON + ShopFont.TAKE_OFF)));
        assertEquals(101, at(worn, (char) (ShopFont.BUTTON + ShopFont.STAR_ON)));
    }

    @Test
    void theListOfCollectionsHasTheirFiguresAndNoFavourites() {
        List<ShopFont.Card> cards =
                List.of(new ShopFont.Card(4, 1299, ShopFont.State.SALE), new ShopFont.Card(5, 0, ShopFont.State.WORN));
        List<int[]> at = positions(ShopFont.collections(cards, 2, 3, true, 75_602));
        assertEquals(8, at(at, (char) (ShopFont.EMBLEM + ShopFont.COLLECTIONS)));
        assertEquals(26, at(at, (char) (ShopFont.TITLE + ShopFont.COLLECTIONS)));
        // One line of text over the cards, in three pieces side by side.
        for (int i = 0; i < 3; i++) {
            assertEquals(7 + 54 * i, at(at, (char) (ShopFont.COLLECTION_HINT + i)));
        }
        assertEquals(7 + 3, at(at, (char) (ShopFont.COLLECTION_CARD + 4)));
        assertEquals(7 + 36 + 3, at(at, (char) (ShopFont.COLLECTION_CARD + 5)));
        assertEquals(7 + 36, at(at, (char) (ShopFont.CARD + 2)));
        assertEquals(7 + 32, at(at, (char) (ShopFont.PRICE_DIGITS + 9)) + 10);
        // Slot 48 shows only the bought ones, slot 50 is empty.
        assertEquals(7 + 54, at(at, ShopFont.FILTER_ON));
        assertEquals(7 + 90, at(at, (char) (ShopFont.NO_FILTER + 1)));
    }

    @Test
    void aCollectionHasAWindowLikeAProduct() {
        List<int[]> sale = positions(ShopFont.collection(3, true, 1299, ShopFont.State.SALE, 5_000));
        assertEquals(26, at(sale, (char) (ShopFont.COLLECTION_NAME + 6)));
        assertEquals(90, at(sale, (char) (ShopFont.COLLECTION_NAME + 7)));
        assertEquals(20, at(sale, (char) (ShopFont.COLLECTION_BIG + 3)));
        assertEquals(161 - 4 * 6, at(sale, (char) (ShopFont.BIG_PRICE_DIGITS + 1)));
        assertEquals(101, at(sale, (char) (ShopFont.BUTTON + ShopFont.TRY_ON)));
        assertEquals(101, at(sale, (char) (ShopFont.BUTTON + ShopFont.BUY)));
        assertEquals(101, at(sale, (char) (ShopFont.COLLECTION_PARTS + 3)));
        List<int[]> owned = positions(ShopFont.collection(3, true, 0, ShopFont.State.OWNED, 5_000));
        assertEquals(101, at(owned, ShopFont.CHIP));
        assertEquals(101, at(owned, (char) (ShopFont.BUTTON + ShopFont.PUT_ON)));

        List<int[]> confirm = positions(ShopFont.confirmCollection(3, 1299, 5_000));
        assertEquals(20, at(confirm, (char) (ShopFont.COLLECTION_BIG + 3)));
        // "3701" left.
        assertEquals(161 - 4 * 6, at(confirm, (char) (ShopFont.AFTER_DIGITS + 3)));
    }

    @Test
    void theThingsOfACollectionAreCardsUnderItsName() {
        List<int[]> at = positions(ShopFont.collectionParts(
                9, true, List.of(new ShopFont.Card(12, 250, ShopFont.State.SALE)), 1, 2, 5_000));
        assertEquals(26, at(at, (char) (ShopFont.COLLECTION_NAME + 18)));
        assertEquals(7, at(at, (char) (ShopFont.COLLECTION_HINT + 3)));
        assertEquals(7 + 3, at(at, (char) (ShopFont.PRODUCT + 12)));
        assertEquals(7 + 54, at(at, ShopFont.NO_FILTER));
        assertEquals(7 + 90, at(at, (char) (ShopFont.NO_FILTER + 1)));
    }

    @Test
    void confirmWindowShowsWhatIsLeft() {
        List<int[]> at = positions(ShopFont.confirm(0, 12, 900, 5_000));
        // "4100" left: its last digit, a zero of the second number, ends at the right of the pill.
        int[] last = at.get(at.size() - 1);
        assertEquals(ShopFont.AFTER_DIGITS, last[0]);
        assertEquals(161, last[1] + 6);
        assertEquals(161 - 4 * 6, at(at, (char) (ShopFont.AFTER_DIGITS + 4)));
    }

    @Test
    void wardrobeLightsTheTilesOfWornThings() {
        int[] worn = {-1, 40, -1, 55, -1, -1, 30, -1};
        List<int[]> at = positions(ShopFont.wardrobe(worn, false, false, 0));
        // The window, the switch of other players' effects, one digit of the mcoins and three lit tiles.
        assertEquals(16 + 1 + 1 + 3 * 2, at.size());
        assertEquals(7 + 18 * 3, at(at, ShopFont.EFFECTS_SWITCH));
        // Category 1 (head) is the upper left tile, category 3 (boots) the lower tile in the second column.
        assertEquals(8, at(at, (char) (ShopFont.SMALL + 40)));
        assertEquals(8 + 18, at(at, (char) (ShopFont.SMALL + 0x100 + 55)));
        assertEquals(7 + 18, at(at, (char) (ShopFont.TILE_ON + 1)));
        assertEquals(8 + 18 * 7, at(at, (char) (ShopFont.SMALL + 0x100 + 30)));
    }

    @Test
    void wardrobeShowsWhetherOtherPlayersEffectsAreHidden() {
        int[] none = {-1, -1, -1, -1, -1, -1, -1, -1};
        List<int[]> at = positions(ShopFont.wardrobe(none, true, false, 0));
        assertEquals(7 + 18 * 3, at(at, (char) (ShopFont.EFFECTS_SWITCH + 1)));
    }

    /** What came with a rank: its figure over the stage of the wardrobe (x 44 to 132), and "with the rank" for a price. */
    @Test
    void anOutfitThatCameWithARankHasItsOwnPictures() {
        int[] none = {-1, -1, -1, -1, -1, -1, -1, -1};
        List<int[]> wardrobe = positions(ShopFont.wardrobe(none, false, true, 0));
        assertEquals(44, at(wardrobe, ShopFont.OWN_OUTFIT));
        assertEquals(88, at(wardrobe, (char) (ShopFont.OWN_OUTFIT + 1)));

        List<int[]> outfit = positions(ShopFont.collection(10, false, 0, ShopFont.State.GIVEN, 0));
        assertEquals(8, at(outfit, (char) (ShopFont.EMBLEM + ShopFont.GIVEN)));
        assertEquals(26, at(outfit, (char) (ShopFont.COLLECTION_NAME + 20)));
        assertEquals(20, at(outfit, (char) (ShopFont.COLLECTION_BIG + 10)));
        assertEquals(101, at(outfit, ShopFont.GIVEN_CHIP));
        assertEquals(101, at(outfit, (char) (ShopFont.BUTTON + ShopFont.PUT_ON)));
        assertEquals(101, at(outfit, (char) (ShopFont.COLLECTION_PARTS + 10)));

        List<int[]> parts = positions(ShopFont.collectionParts(
                10, false, List.of(new ShopFont.Card(169, 0, ShopFont.State.GIVEN)), 1, 2, 5_000));
        assertEquals(7, at(parts, ShopFont.GIVEN_CARD));
        for (int i = 0; i < 3; i++) {
            assertEquals(7 + 54 * i, at(parts, (char) (ShopFont.COLLECTION_HINT + 6 + i)));
        }
    }
}
