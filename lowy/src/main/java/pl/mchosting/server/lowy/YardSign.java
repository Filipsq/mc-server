package pl.mchosting.server.lowy;

import java.math.BigInteger;

/**
 * The two wooden signs of a yard, for a better target and for a bigger pen: their size in blocks
 * and their words, short enough that every line fits on the wood.
 */
final class YardSign {

    static final float WIDTH = 3.9f;
    static final float HEIGHT = 1.5f;
    /** The wood starts this high above the ground. */
    static final float BOTTOM = 0.9f;
    /** Width of the lighter rim. */
    static final float FRAME = 0.09f;

    static final float MIDDLE = BOTTOM + HEIGHT / 2;

    /** Size of the words; at 1 a pixel of the font is a fortieth of a block and a line ten pixels. */
    static final float SCALE = 0.9f;

    private static final float PIXEL = SCALE / 40;
    /** The most pixels a line may have. */
    static final int LINE_WIDTH = (int) ((WIDTH - 4 * FRAME) / PIXEL);

    /** Click boxes side by side over the width of a sign. */
    static final int BOXES = 3;

    static final float BOX_WIDTH = WIDTH / BOXES;

    private YardSign() {}

    static String target(TargetTier target, BigInteger money) {
        return "<gold>" + target.displayName() + "\n"
                + target.next()
                        .map(next -> "<white>→ <aqua>" + next.displayName() + "\n" + offer(next.price(), money))
                        .orElse("<green>Najlepsza tarcza!");
    }

    static String pen(PenStyle level, int slots, BigInteger money) {
        return "<gold>" + level.label() + "\n"
                + PenUpgrade.after(slots)
                        .map(next -> "<white>→ <aqua>"
                                + PenStyle.forSlots(next.slots()).label()
                                + "\n<white>Miejsca: " + slots + " → " + next.slots() + "\n"
                                + offer(next.price(), money))
                        .orElse("<green>Największa zagroda\n<white>" + PenUpgrade.places(slots)
                                + "\n<yellow>Kliknij, aby zmienić wygląd");
    }

    private static String offer(BigInteger price, BigInteger money) {
        BigInteger missing = price.subtract(money);
        return Text.coins(price) + "\n"
                + (missing.signum() > 0 ? "<red>Brakuje " + Text.coins(missing) : "<green>Kliknij, aby kupić");
    }

    /** Height of words with these lines on a sign, in blocks. */
    static float textHeight(String words) {
        return words.split("\n").length * 10 * PIXEL;
    }
}
