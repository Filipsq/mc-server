package pl.mchosting.server.lowisko;

/**
 * The hand of an angler on the reel: what the rod and the {@link Branch#SILA} of the tree of skills make of it.
 *
 * @param width the width of the field, as a part of the bar
 * @param loss what is lost while the fish is outside, compared to somebody without skills
 * @param yank the part of the bar that one hard pull gains, or 0 for somebody who cannot do that
 * @param pull how many times faster a fish in the field comes in than with a stick, see {@link Might#pull}
 */
record Grip(double width, double loss, double yank, double pull) {

    Grip(double width, double loss, double yank) {
        this(width, loss, yank, 1);
    }

    /** A field of this width and no skills. */
    static Grip of(double width) {
        return new Grip(width, 1, 0);
    }

    /** The same hand with a rod that reels in this fast. */
    Grip pulls(double times) {
        return new Grip(width, loss, yank, times);
    }
}
