package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigInteger;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class YardSignTest {

    private static final BigInteger RICH = BigInteger.TEN.pow(30);

    /** Pixels of a line in the game's font, never less than in the game. */
    private static int width(String line) {
        return line.chars()
                .map(c -> switch (c) {
                    case 'i', '.', ',', '!', ':' -> 2;
                    case 'l' -> 3;
                    case ' ', 't', 'I' -> 4;
                    case 'f', 'k' -> 5;
                    case '→', '⛁' -> 10;
                    default -> 6;
                })
                .sum();
    }

    private static void fits(String words) {
        String plain = PlainTextComponentSerializer.plainText().serialize(Text.text(words));
        for (String line : plain.split("\n")) {
            assertTrue(width(line) <= YardSign.LINE_WIDTH, line + " " + width(line));
        }
        assertTrue(YardSign.textHeight(words) <= YardSign.HEIGHT - 2 * YardSign.FRAME, plain);
    }

    @ParameterizedTest
    @EnumSource(TargetTier.class)
    void everyTargetFitsOnItsSign(TargetTier target) {
        fits(YardSign.target(target, BigInteger.ZERO));
        fits(YardSign.target(target, BigInteger.ONE));
        fits(YardSign.target(target, RICH));
    }

    @ParameterizedTest
    @EnumSource(PenStyle.class)
    void everyPenFitsOnItsSign(PenStyle level) {
        int slots = level.ordinal() == 0
                ? PenUpgrade.BASE_SLOTS
                : PenUpgrade.ALL.get(level.ordinal() - 1).slots();
        fits(YardSign.pen(level, slots, BigInteger.ZERO));
        fits(YardSign.pen(level, slots, BigInteger.ONE));
        fits(YardSign.pen(level, slots, RICH));
    }

    @Test
    void theSignsOfAYardDoNotTouch() {
        Plot plot = Layout.plot(0);
        assertTrue(plot.targetSign().x() - plot.penSign().x() > YardSign.WIDTH);
        assertTrue(plot.penSign().y() + YardSign.BOTTOM + YardSign.HEIGHT
                < plot.spotLabel().y());
    }
}
