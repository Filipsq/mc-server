package pl.mchosting.server.kosmetyki;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ShopFontTest {

    /** Where every picture character of a title lands: x of its left edge, in the order they are written. */
    private static List<int[]> positions(String title) {
        List<int[]> out = new ArrayList<>();
        int pen = 8;
        for (int i = 0; i < title.length(); i++) {
            char c = title.charAt(i);
            if (c >= 0xF801 && c <= 0xF809) {
                pen -= 1 << (c - 0xF801);
            } else if (c >= 0xF811 && c <= 0xF819) {
                pen += 1 << (c - 0xF811);
            } else if (c >= ShopFont.DIGITS && c < ShopFont.DIGITS + 10) {
                out.add(new int[] {c, pen});
                pen += ShopFont.DIGIT_ADVANCE;
            } else {
                out.add(new int[] {c, pen});
                pen += ShopFont.PIECE_ADVANCE;
            }
        }
        return out;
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
        assertEquals("0", ShopFont.balance(-5));
        assertEquals("950", ShopFont.balance(950));
        assertEquals("75 602", ShopFont.balance(75_602));
        assertEquals("123 456", ShopFont.balance(123_456));
        assertEquals("1234567", ShopFont.balance(1_234_567));
    }
}
