package pl.mchosting.server.lowisko;

/** Tells somebody who learns to hold a fish when the space bar has to be down, by the picture that shows it. */
final class Coach {

    /** What has to be done now does not change more often than this. */
    private static final int HINT = 9;

    /** The last thing it said, whether that was to press, and since when. */
    private boolean on;

    private boolean presses;
    private int since;

    /**
     * What the thumb should do now, or that it is right as it is.
     *
     * @param waits nothing moves before the space bar goes down
     * @param lifts it is down
     * @param now a clock that counts ticks
     */
    Gestures.Kind says(Reel reel, boolean waits, boolean lifts, int now) {
        if (waits) {
            // The first press only begins the fight: soon after it the space bar may have to be up again.
            on = false;
            return Gestures.Kind.TAP;
        }
        boolean next = rises(reel);
        if (!on || next != presses && now >= since + HINT) {
            on = true;
            presses = next;
            since = now;
        }
        if (presses) {
            return lifts ? Gestures.Kind.HELD : Gestures.Kind.HOLD;
        }
        return lifts ? Gestures.Kind.RELEASE : Gestures.Kind.RELEASED;
    }

    /** The lesson is over for now. */
    void rests() {
        on = false;
    }

    /** Whether the field has to go up, or to the right, to have the fish in its middle. */
    private static boolean rises(Reel reel) {
        return reel.fish() > reel.field() + reel.width() * 0.5;
    }
}
