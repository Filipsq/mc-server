package pl.mchosting.server.legendy.vfx;

/**
 * Hard limits on particles: per packet, per effect and per second. One budget belongs to a player, one to the
 * whole room; a puff must fit in both. Counts are for standard quality; a viewer's quality scales what they are
 * sent afterwards. Damage is never affected.
 */
public final class Budget {
    /** Most particles one layer sends at a time. */
    public static final int PER_PUFF = 12;
    /** Most particles one effect sends over its whole life. */
    public static final int PER_EFFECT = 64;
    /** Most particles one player causes per second. */
    public static final int PER_SECOND = 160;
    /** Most particles the whole room causes per second. */
    public static final int ROOM_PER_SECOND = 480;

    private final int perSecond;
    private double left;

    public Budget(int perSecond) {
        this.perSecond = perSecond;
        left = perSecond;
    }

    /** Refills the allowance; call once per tick. A full second of allowance may be saved up, never more. */
    public void tick() {
        left = Math.min(perSecond, left + perSecond / 20.0);
    }

    /** How many of {@code wanted} particles a layer may send when its effect has already sent {@code used}. */
    public int allow(int wanted, int used) {
        int capped = Math.min(Math.min(wanted, PER_PUFF), PER_EFFECT - used);
        return (int) Math.clamp(Math.min(capped, left), 0, PER_PUFF);
    }

    /** Takes particles out of the allowance. */
    public void spend(int count) {
        left = Math.max(0, left - count);
    }

    public int left() {
        return (int) left;
    }
}
