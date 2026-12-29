package pl.mchosting.server.kosmetyki;

/**
 * How the arms and the trunk of a player move: what the players' games show of them without telling the server. The others
 * see a swing of an arm when the server passes it on, and count it by the same clock as the server. The player's own game
 * is ahead by the way there and back, but it tells the server of each of its ticks, so the server can count along: how
 * far a swing is, and how the limbs step. Plain logic, times are those of {@link System#nanoTime}.
 */
final class Motion {

    private static final double TICK = 50_000_000;
    private static final double MS_IN_A_TICK = 50;

    /** What the server says has to wait for the next tick of the player's game: half a tick on average. */
    private static final double WAITING = 0.5;

    /** The furthest the server looks ahead, in ticks: with a longer way things would jump at every change. */
    private static final double FURTHEST = 6;

    /** A game that has been silent for this many ticks does not move at all. */
    private static final double SILENT = 20;

    /** Arms that swing less than this in a stride hang still. */
    private static final double STILL = 0.03;

    final Stance stance = new Stance();
    private final Steps steps = new Steps();

    /** The last swing by the clock of the server, and by that of the player's own game. */
    private final Swing swing = new Swing();

    private final Swing mine = new Swing();

    /** When the last swing began, and whether that is news. */
    private long swung;

    private boolean fresh;
    /** Whether the others' games heard of it so long before a tick of the server that they were ahead by one. */
    private boolean early;

    /** Whether the arm has yet to come up, and whether it did in this tick. */
    private boolean coming;

    private boolean struck;

    /** When the player's game told of its last tick. */
    private long heard = Long.MIN_VALUE;

    /** How everybody else sees the player, if they stand, and how the player's own game shows them. */
    private Posture seen = Posture.REST;

    private Posture own = Posture.REST;
    private boolean ownRests = true;

    /** An arm swings (see {@link Swing#start}). */
    void swing(boolean right, boolean strikes, int duration, long now) {
        if (swing.start(right, strikes, duration)) {
            swung = now;
            fresh = true;
            coming = true;
        }
        mine.start(right, strikes, duration);
    }

    /** The player's game ended a tick, in which it moved them this far over the ground, in blocks. */
    void step(double way, long now) {
        mine.tick();
        steps.step(way);
        heard = now;
    }

    /** Somebody put the player somewhere else; their game hears of it a little later. */
    void jump(int ping) {
        steps.coast((int) Math.round(ping / MS_IN_A_TICK));
    }

    /** The player's game made them anew, as in another world, or they sit: their limbs hang still. */
    void stop() {
        steps.stop();
    }

    /** One tick of the server later. */
    void tick(boolean shaken, long now) {
        swing.tick();
        if (fresh) {
            early = now - swung > TICK / 2;
            fresh = false;
        }
        if (shaken) {
            steps.shake();
        }
        struck = coming && over() > 0;
        coming &= !struck;
    }

    /** Whether everybody sees an arm up now that began to swing: once for every swing, one tick after it began. */
    boolean struck() {
        return struck;
    }

    /** Whether it is the right arm that everybody sees swing. */
    boolean rightSwings() {
        return swing.right();
    }

    /** Whether everybody sees an arm swing now. */
    boolean swinging() {
        return over() > 0;
    }

    private float over() {
        return swing.over(early ? 1 : 0);
    }

    /**
     * Where that leaves the arms and the trunk.
     *
     * @param walked how far the player walked in this tick, in blocks
     * @param shaken whether a blow shook them
     * @param ping how long a word takes to the player's game and back, in milliseconds
     */
    void hold(Posture.Doing doing, double walked, boolean shaken, int ping, long now) {
        stance.tick(walked, shaken, swing.going(), doing.busy());
        seen = Posture.of(doing, Steps.Stride.NONE, swing, over());
        double silent = heard == Long.MIN_VALUE ? SILENT : (now - heard) / TICK;
        Steps.Stride stride = Steps.Stride.NONE;
        float over = 0;
        if (silent < SILENT) {
            double ahead = Math.min(FURTHEST, silent + ping / MS_IN_A_TICK + WAITING);
            stride = steps.ahead(ahead);
            over = mine.over(ahead);
        }
        ownRests = stride.wide() < STILL && over == 0 && !doing.seated();
        // What is on an arm that is up in front of the eyes would be in the player's view: it stays at the body.
        own = doing.busy()
                ? Posture.of(doing.hanging(), Steps.Stride.NONE, mine, 0)
                : Posture.of(doing, stride, mine, over);
    }

    /** The player's body bends for a sneak now, or stands up again, and the arms with it. */
    void bend(boolean sneaking) {
        seen = seen.bent(sneaking);
        own = own.bent(sneaking);
    }

    /** How everybody else sees the arms of the player, as long as they stand. */
    Posture seen() {
        return seen;
    }

    /** Whether the arms hang still in the player's own game, and so does their view. */
    boolean ownRests() {
        return ownRests;
    }

    /** How the player's own game shows their arms, as far as the server can tell; hanging ones while they aim. */
    Posture own() {
        return own;
    }
}
