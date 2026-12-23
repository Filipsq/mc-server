package pl.mchosting.server.hub;

import java.util.random.RandomGenerator;

/**
 * A name that looks like a password being cracked: a few letters at a time turn into changing
 * signs, and now and then the whole name breaks and is decoded again from the left.
 */
final class GlitchText {

    /** What a letter shows in one step. */
    enum Look {
        /** The real letter. */
        CLEAR,
        /** Another sign, picked here in every step. */
        SIGN,
        /** The letter, scrambled by the player's own game many times a second. */
        SCRAMBLED
    }

    /**
     * Signs of the same width as the letters (five pixels in the game's font), so the name does not
     * get wider and narrower as they change.
     */
    static final String SIGNS = "0123456789#$%&?/\\=+XZHNVKA";

    /** Steps from one time the whole name breaks to the next. */
    static final int ROUND = 64;
    /** At the start of a round nothing is readable for this many steps, then one letter a step comes back. */
    static final int ALL_BROKEN = 5;

    private static final int BROKEN_AT_ONCE = 3;
    private static final int SHORTEST = 3;
    private static final int LONGEST = 9;

    private final String text;
    private final RandomGenerator random;
    private final char[] shown;
    private final Look[] looks;
    /** Steps until each letter is clear again. */
    private final int[] left;

    private int step;

    GlitchText(String text, RandomGenerator random) {
        this.text = text;
        this.random = random;
        this.shown = text.toCharArray();
        this.looks = new Look[text.length()];
        this.left = new int[text.length()];
        java.util.Arrays.fill(looks, Look.CLEAR);
    }

    int length() {
        return text.length();
    }

    char at(int index) {
        return shown[index];
    }

    Look look(int index) {
        return looks[index];
    }

    /** Moves on by one step. */
    void step() {
        if (step % ROUND == 0) {
            for (int i = 0; i < left.length; i++) {
                breakLetter(i, ALL_BROKEN + i + 1);
            }
        }
        step++;
        int broken = 0;
        for (int i = 0; i < left.length; i++) {
            if (left[i] > 0 && --left[i] == 0) {
                looks[i] = Look.CLEAR;
                shown[i] = text.charAt(i);
            }
            if (looks[i] == Look.SIGN) {
                shown[i] = SIGNS.charAt(random.nextInt(SIGNS.length()));
            }
            broken += left[i] > 0 ? 1 : 0;
        }
        if (broken < BROKEN_AT_ONCE) {
            int next = random.nextInt(left.length);
            if (left[next] == 0) {
                breakLetter(next, random.nextInt(SHORTEST, LONGEST + 1));
            }
        }
    }

    private void breakLetter(int index, int steps) {
        if (text.charAt(index) == ' ') {
            return;
        }
        left[index] = steps;
        looks[index] = random.nextInt(3) == 0 ? Look.SCRAMBLED : Look.SIGN;
        shown[index] = looks[index] == Look.SIGN ? SIGNS.charAt(random.nextInt(SIGNS.length())) : text.charAt(index);
    }
}
