package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.ArmorArt.Sheet;
import pl.mchosting.server.legendy.ArmorArt.Strip;
import pl.mchosting.server.legendy.Letters.Size;
import pl.mchosting.server.legendy.combat.ArmorBonus;
import pl.mchosting.server.legendy.combat.ArmorPart;
import pl.mchosting.server.legendy.combat.ArmorSet;
import pl.mchosting.server.legendy.combat.ArmorStat;
import pl.mchosting.server.legendy.combat.Wardrobe;

/** The pictures of the armour windows are where {@link ArmorArt} looks for them, and what is written there has room. */
final class ArmorFontTest {
    /** The left end of the strip's words in the card of a set. */
    private static final int LINE_LEFT = ArmorArt.STRIP_LEFT + 2;

    @Test
    void theFontHoldsTheSheets() throws IOException {
        new DrawnFont("legendy_zbroja").holds(Sheet.values());
    }

    @Test
    void everythingASetCanBeInHasAPictureOfItsOwn() {
        Set<Integer> badges = new HashSet<>(), buttons = new HashSet<>();
        for (ArmorSet set : ArmorSet.values())
            for (int unlocked : List.of(0, 49))
                for (int parts = 0; parts < 16; parts++)
                    for (int fragments : List.of(0, 4, 16))
                        for (boolean on : new boolean[] {true, false}) {
                            // The first set is given whole and never forged.
                            if (set == ArmorSet.GOBLIN && (parts % 15 != 0 || fragments > 0)) continue;
                            Wardrobe wardrobe = wardrobe(set, parts, fragments, on);
                            ArmorBook book = new ArmorBook(wardrobe, 99_999, unlocked);
                            badges.add(ArmorArt.badge(book, set));
                            buttons.add(ArmorArt.wide(book, set));
                        }
        assertEquals(Sheet.BADGE.pictures().rows(), badges.size());
        assertEquals(Sheet.WIDE.pictures().rows(), buttons.size());
        for (var rows : List.of(badges, buttons))
            assertEquals(rows.size() - 1, rows.stream().max(Integer::compare).orElseThrow());
    }

    /** {@code parts}: a bit for each part the player has. */
    private static Wardrobe wardrobe(ArmorSet set, int parts, int fragments, boolean on) {
        Wardrobe wardrobe = Wardrobe.load("1;,,,;" + set.id() + ":" + parts + ":" + fragments);
        if (on) wardrobe.wearAll(set);
        return wardrobe;
    }

    /** Every way to mix the sets, with every talisman there is. */
    @Test
    void theBonusesOfEveryArmourFitIntoTheStrip() {
        ArmorSet[] sets = ArmorSet.values();
        int all = (int) Math.pow(sets.length + 1, ArmorPart.values().length), words = 0;
        for (int mix = 1; mix < all; mix++) {
            Wardrobe wardrobe = new Wardrobe();
            for (ArmorSet set : sets) wardrobe.give(set);
            int left = mix;
            for (ArmorPart part : ArmorPart.values()) {
                int choice = left % (sets.length + 1);
                left /= sets.length + 1;
                if (choice == 0) wardrobe.takeOff(part);
                else wardrobe.wear(sets[choice - 1], part);
            }
            for (int level = 0; level <= Ware.STEPS; level++) {
                wardrobe.improve(Ware.ARMOR_TALISMAN.share(level));
                ArmorBonus bonus = wardrobe.bonus();
                Strip strip = ArmorArt.strip(bonus);
                assertEquals(bonus.lines().size(), strip.sums().size());
                assertTrue(strip.gap() > 0, () -> "no room: " + strip);
                assertTrue(strip.left() >= ArmorArt.STRIP_LEFT, () -> "outside: " + strip);
                if (strip.words()) words++;
            }
        }
        // Only one part from each of four sets is too much to say in words.
        assertTrue(words > .95 * (all - 1) * (Ware.STEPS + 1), words + " of " + all);
    }

    @Test
    void whatASetGivesFitsOnItsCard() {
        for (ArmorSet set : ArmorSet.values()) {
            for (var line : List.of("Każda część: " + set.part.lines(), "Cały komplet: " + set.full.lines()))
                assertTrue(LINE_LEFT + Letters.width(Size.S, line) <= ArmorArt.STRIP_RIGHT, line);
            // The price stands on a button that begins at 134.6.
            assertTrue(ArmorArt.CRYSTALS_END - Letters.width(Size.S, "" + set.price()) >= 136, set.title);
        }
        for (int count = 0; count <= 16; count++)
            assertTrue(Letters.width(Size.S, ArmorArt.fragments(count)) <= 51, ArmorArt.fragments(count));
        assertEquals("3 z 4 fragmentów", ArmorArt.fragments(3));
        assertEquals("4 fragmenty", ArmorArt.fragments(4));
        assertEquals("16 fragmentów", ArmorArt.fragments(16));
    }

    @Test
    void aBonusIsWrittenAsANumberOverAWord() {
        assertEquals("+15%", ArmorStat.DAMAGE.number(.15));
        assertEquals("+2,5%", ArmorStat.SPEED.number(.025));
        assertEquals("20%", ArmorStat.HASTE.number(.2));
        assertEquals("+16", ArmorStat.HEALTH.number(16));
        assertEquals("×2", ArmorStat.CRIT_DAMAGE.number(.4));
        assertEquals("×2,1", ArmorStat.CRIT_DAMAGE.number(.54));
    }

    /** The heights at which these windows write exist in the pack. */
    @Test
    void theLettersHaveTheirHeights() {
        for (int top : List.of(91, 94)) assertTrue(Letters.at(Size.M, top), "M " + top);
        for (int top : List.of(27, 45, 63, 81, 92, 99)) assertTrue(Letters.at(Size.S, top), "S " + top);
    }
}
