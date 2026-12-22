package pl.mchosting.server.legendy.vfx;

import org.joml.Vector3fc;

/**
 * Leads the weapon in one of a player's hands through its swings, tick by tick: where it goes next, when the game may show
 * the item in the hand again and when the model that struck in its place may go. Pure logic; whoever owns the models
 * carries the orders out.
 *
 * <p>There is always exactly one weapon to see: the item before the attack, the model during it, the item after it.
 */
public final class Handling {
    /** Ticks the weapon takes from the ground to the hand. */
    static final int RETURN = 3;
    /** Ticks it then sinks out of the player's view while the game raises the item: down for three, up for three. */
    static final int SINK = 3;

    /**
     * The next stretch of the way: the client gets there on its own in so many ticks.
     *
     * @param look the model to show from now on, or null for the weapon's own
     */
    public record Way(Grip grip, int ticks, String look) {}

    /**
     * What changes this tick; ways are null while the model is already on its way.
     *
     * @param own in the player's own view
     * @param side as others see it
     * @param strikes true one tick before a blow lands: the moment for the arm to follow
     */
    public record Orders(Way own, Way side, boolean strikes) {
        private static final Orders NONE = new Orders(null, null, false);
    }

    private final Swing.Carry carry;
    private final boolean left;
    private Swing.Track swing;
    private int clock, reached, hold;
    private boolean fresh, inHand = true, sideGone = true;
    private float sentPitch;

    /** @param left true for the left hand, whose swings are written in a mirror (see {@link Swing}) */
    public Handling(Swing.Carry carry, boolean left) {
        this.carry = carry;
        this.left = left;
    }

    /** Where an attack begins: the weapon in the hand, already drawn back a little. */
    public Grip ready() {
        return left ? carry.ready().mirrored() : carry.ready();
    }

    /** The weapon at rest as others see it. */
    public Grip atRest() {
        return left ? carry.side().mirrored() : carry.side();
    }

    /**
     * An attack begins.
     *
     * @param clock ticks from the damage, so negative
     * @param fresh true when the model appears only now: the client has to draw it once before it can move it
     */
    public void begin(Swing.Track next, int clock, boolean fresh) {
        swing = next;
        this.clock = clock;
        this.fresh = fresh;
        reached = clock;
        hold = 0;
        inHand = false;
        sideGone = false;
    }

    /**
     * The attack stands still for a moment after a hit, and the weapon with it. In the middle of a sweep it only
     * jolts and carries on through the enemy.
     */
    public void hold(int ticks) {
        // A weapon on its way back to the hand has nothing to stop at any more.
        if (swing == null || ticks <= 0 || clock > swing.back()) return;
        Swing.Key next = swing.after(clock);
        hold = Math.max(hold, next != null && !next.level() ? 1 : ticks);
    }

    public void stop() {
        swing = null;
        inHand = true;
        sideGone = true;
    }

    /** True while the model strikes in place of the item. */
    public boolean busy() {
        return swing != null;
    }

    /** True when the item in the hand is the weapon to see. */
    public boolean inHand() {
        return inHand;
    }

    /** True when others no longer need the model: for them the item is back at once, without being raised. */
    public boolean sideGone() {
        return sideGone;
    }

    /**
     * @param more another attack waits for this one to end, so the weapon stays up instead of going to rest
     * @param pitch degrees the player looks down
     * @param spot where the attack is aimed, level with the ground and counted from the eyes, or null
     */
    public Orders tick(boolean more, float pitch, Vector3fc spot) {
        Orders orders = lead(more, pitch, left && spot != null ? Grip.mirrored(spot) : spot);
        return left ? new Orders(mirrored(orders.own), mirrored(orders.side), orders.strikes) : orders;
    }

    private static Way mirrored(Way way) {
        return way == null ? null : new Way(way.grip.mirrored(), way.ticks, way.look);
    }

    private Orders lead(boolean more, float pitch, Vector3fc spot) {
        if (swing == null) return Orders.NONE;
        if (hold > 0) {
            hold--;
            return Orders.NONE;
        }
        if (fresh) {
            fresh = false;
            clock++;
            reached = clock;
            return Orders.NONE;
        }
        Way own = null, side = null;
        Swing.Key next = swing.after(clock);
        boolean strikes = next != null && next.at() - clock == 1 && (next.level() || next.at() == 0);
        if (next != null) {
            if (clock >= reached) {
                Grip grip = Swing.aimed(next, carry, spot);
                reached = next.at();
                own = new Way(seen(next, grip, pitch), reached - clock, next.look());
                side = new Way(grip, reached - clock, next.look());
                sentPitch = pitch;
            }
        } else if (clock < swing.back() || more && waits()) {
            // The head of a hammer stays on the ground when the player looks up or down.
            Swing.Key last = swing.keys().getLast();
            if (clock <= swing.back() && last.level() && Math.abs(pitch - sentPitch) > 1.5) {
                own = new Way(seen(last, Swing.aimed(last, carry, spot), pitch), 1, last.look());
                sentPitch = pitch;
            }
            if (clock >= swing.back()) return own == null ? Orders.NONE : new Orders(own, null, false);
        } else {
            switch (clock - swing.back()) {
                case 0 -> {
                    Swing.Key last = swing.keys().getLast();
                    Grip down = seen(last, Swing.aimed(last, carry, spot), pitch);
                    own = new Way(down.toward(carry.eyes(), .72f), RETURN, null);
                    side = new Way(carry.side(), RETURN, null);
                }
                case RETURN -> {
                    inHand = true;
                    own = new Way(carry.lowered(), SINK, null);
                }
                case RETURN + 1 -> sideGone = true;
                case RETURN + SINK -> stop();
                default -> {}
            }
        }
        clock++;
        return own == null && side == null && !strikes ? Orders.NONE : new Orders(own, side, strikes);
    }

    /**
     * With the next click already waiting there is no need to change the model for the item and back: a weapon that
     * lies on the ground stays there, any other comes back to the hand and is held up in it.
     */
    private boolean waits() {
        int since = clock - swing.back();
        return since == 0 && swing.keys().getLast().level() || since == RETURN;
    }

    /** A pose that belongs to the ground is drawn in the view, so it is turned against the way the player looks. */
    private static Grip seen(Swing.Key key, Grip grip, float pitch) {
        return key.level() ? grip.tipped(pitch) : grip;
    }
}
