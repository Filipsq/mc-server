package pl.mchosting.server.lowisko;

/**
 * The hand of an angler on the reel: what the rod and the {@link Branch#SILA} of the tree of skills make of it.
 *
 * @param width the width of the field, as a part of the bar
 * @param loss what is lost while the fish is outside, compared to somebody without skills
 * @param yank the part of the bar that one hard pull gains, or 0 for somebody who cannot do that
 */
record Grip(double width, double loss, double yank) {

    /** A field of this width and no skills. */
    static Grip of(double width) {
        return new Grip(width, 1, 0);
    }
}
