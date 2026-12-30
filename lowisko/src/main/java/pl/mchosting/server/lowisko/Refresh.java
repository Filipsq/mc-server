package pl.mchosting.server.lowisko;

import java.util.Set;
import java.util.TreeSet;

/**
 * When an open window is painted anew because the shells in it have changed by themselves: the fish at home earn all the
 * time, and others pay into the chest of a crew.
 */
final class Refresh {

    /** Ticks between two looks at the shells. */
    static final int LOOK = 10;

    /** Ticks between two pictures where only a number has changed. */
    static final int CALM = 60;

    /** Ticks after a click in which that number has to wait, because the next click may be on its way. */
    static final int CLICKED = 20;

    /** What an open window has to do. */
    enum Answer {
        NOTHING,
        PAINT,
        /** The same, and from now on there is enough for something that is for sale here. */
        ENOUGH
    }

    /** The prices in the picture. */
    private final Set<Long> prices = new TreeSet<>();

    /** The numbers in the picture as they are written, and the shells they stand for. */
    private String words = "";

    private long shells;
    private int painted;
    private int clicked = -CLICKED;

    /** A new picture begins, {@code words} are all the numbers in it that can change by themselves. */
    void paint(long now, String numbers, int tick) {
        prices.clear();
        shells = now;
        words = numbers;
        painted = tick;
    }

    void price(long price) {
        prices.add(price);
    }

    void click(int tick) {
        clicked = tick;
    }

    Answer look(long now, String numbers, int tick) {
        if (prices.stream().anyMatch(price -> shells < price && price <= now)) {
            return Answer.ENOUGH;
        }
        if (prices.stream().anyMatch(price -> now < price && price <= shells)) {
            return Answer.PAINT;
        }
        // The same words need no new picture: "2,2 mln".
        return !numbers.equals(words) && tick - painted >= CALM && tick - clicked >= CLICKED
                ? Answer.PAINT
                : Answer.NOTHING;
    }
}
