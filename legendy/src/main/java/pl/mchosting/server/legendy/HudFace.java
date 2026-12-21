package pl.mchosting.server.legendy;

/** What the combat HUD shows for a number of the fight; no Bukkit here, so it can be tested. */
final class HudFace {
    /** How a weapon skill slot is drawn; the order is the order of the pictures in the resource pack. */
    enum Mark {
        READY,
        /** Off cooldown, but there is not enough energy to pay for it. */
        DRY,
        COOLING
    }

    static final int MAX_SECONDS = 60;

    private HudFace() {}

    /** The team's health (0..100) in half hearts; never zero, the client would show the death screen. */
    static int halfHearts(int health) {
        return Math.clamp((health + 4) / 5, 1, 20);
    }

    /** Whole seconds left of a cooldown given in ticks, rounded up so "1" stays until it is really over. */
    static int seconds(int ticks) {
        return Math.clamp((ticks + 19) / 20, 0, MAX_SECONDS);
    }

    static Mark mark(int cooldownTicks, boolean affordable) {
        return cooldownTicks > 0 ? Mark.COOLING : affordable ? Mark.READY : Mark.DRY;
    }

    /** How many of the ultimate picture's rows are lit for a charge of 0..100; full only at 100. */
    static int chargeRows(int charge, int rows) {
        return Math.clamp(charge * rows / 100, 0, rows);
    }

    /** The combo shown as the experience level: a single hit is not a combo yet. */
    static int combo(int streak) {
        return streak > 1 ? streak : 0;
    }
}
