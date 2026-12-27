package pl.mchosting.server.lowisko;

import java.util.Optional;

/** The cannons of the pirate ship, see {@link Trait#SALWA}: they fire one after the other, once on this side and once on that. */
final class Salute {

    /** Cannons on every side. */
    static final int CANNONS = 4;

    /** Ticks from one shot to the next. */
    static final int BEAT = 4;

    /** Ticks from one salute to the next. */
    static final int REST = 20 * 30;

    /**
     * One shot.
     *
     * @param side 1 is the left side of the ship, -1 the right one
     * @param ahead where the cannon stands: -1 is the hindmost, 1 the foremost
     */
    record Shot(int side, double ahead) {}

    private int age = REST;

    /**
     * For every tick.
     *
     * @param pressed the space bar went down
     * @return the cannon that fires now
     */
    Optional<Shot> tick(boolean pressed) {
        age = Math.min(REST, age + 1);
        if (pressed && age >= REST) {
            age = 0;
        }
        int shot = age / BEAT;
        if (age % BEAT != 0 || shot >= CANNONS * 2) {
            return Optional.empty();
        }
        // From the bow to the stern.
        return Optional.of(new Shot(shot % 2 == 0 ? 1 : -1, 1 - 2.0 * (shot / 2) / (CANNONS - 1)));
    }

    /** Seconds until the next one. */
    int rest() {
        return Math.ceilDiv(REST - age, 20);
    }
}
