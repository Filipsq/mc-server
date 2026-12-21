package pl.mchosting.server.legendy;

/** What the combat HUD shows for a number of the fight; no Bukkit here, so it can be tested. */
final class HudFace {
    /** How a weapon skill slot is drawn. */
    enum Mark {
        READY,
        /** Off cooldown, but there is not enough energy to pay for it. */
        DRY,
        COOLING
    }

    static final int ENERGY_STEPS = 50, MAX_SECONDS = 60;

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

    /** The picture of the energy bar (0..{@link #ENERGY_STEPS}) for an energy between 0 and {@code max}. */
    static int energyStep(double energy, int max) {
        return Math.clamp(Math.round(energy * ENERGY_STEPS / max), 0, ENERGY_STEPS);
    }

    /** The combo shown as the experience level: a single hit is not a combo yet. */
    static int combo(int streak) {
        return streak > 1 ? streak : 0;
    }
}
