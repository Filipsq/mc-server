package pl.mchosting.server.lowisko;

import java.util.Optional;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/**
 * The voice of a boat: its engine, its steam or the wind in its sails, and the water along the hull. Each of them is a short run of
 * sound (resourcepack/lowisko_engines.py) that is started again and again. The end of one fades under the start of the next, so nothing
 * stops while the boat goes, and the faster it goes, the higher and the louder it is. Those aboard carry the sound with them; to the
 * others it comes from where the boat is, and dies away with it. While somebody fishes from it there is silence.
 *
 * @param run ticks after which it repeats as it was made
 * @param low the pitch when the boat hardly moves
 * @param high the pitch at full speed
 * @param soft how loud it is when the boat hardly moves
 * @param loud the same at full speed
 */
record Engine(Sounds.Cue cue, int run, double low, double high, double soft, double loud) {

    /** Slower than this part of its speed a boat is silent. */
    static final double SILENT = 0.04;

    /** Like this it sounds while it waits for the start of a race. */
    static final double IDLE = 0.12;

    /** Those who are not aboard hear nothing of it from so many blocks away. */
    static final double EARSHOT = 40;

    /** How many times its own speed still makes it higher: with a turbo or in a leap. */
    private static final double MOST = 1.6;

    /** What drives the boat; nothing if those are oars, or only the waves. */
    static Optional<Engine> of(Boat boat) {
        return Optional.ofNullable(
                switch (boat) {
                    case PONTON -> new Engine(Sounds.Cue.DINGHY, 15, 0.7, 1.2, 0.2, 0.43);
                    case SKUTER -> new Engine(Sounds.Cue.SCOOTER, 15, 0.6, 1.25, 0.18, 0.42);
                    case MOTOROWKA -> new Engine(Sounds.Cue.SPEEDBOAT, 15, 0.6, 1.1, 0.22, 0.45);
                    case SCIGACZ -> new Engine(Sounds.Cue.SPEEDBOAT, 15, 0.65, 1.4, 0.22, 0.47);
                    case KUTER -> new Engine(Sounds.Cue.DIESEL, 18, 0.8, 1.35, 0.24, 0.45);
                    case TRAWLER -> new Engine(Sounds.Cue.DIESEL, 18, 0.62, 1, 0.28, 0.5);
                    case PAROWIEC -> new Engine(Sounds.Cue.STEAM, 24, 0.7, 1.45, 0.32, 0.58);
                    case PODWODNA -> new Engine(Sounds.Cue.SCREW, 30, 0.75, 1.15, 0.24, 0.44);
                    case ZAGLOWKA -> new Engine(Sounds.Cue.SAILS, 60, 0.95, 1.2, 0.14, 0.42);
                    case FREGATA -> new Engine(Sounds.Cue.SAILS, 60, 0.85, 1.05, 0.16, 0.46);
                    case PIRACKI -> new Engine(Sounds.Cue.SAILS, 60, 0.8, 1, 0.16, 0.48);
                    case WIDMO -> new Engine(Sounds.Cue.SAILS, 60, 0.62, 0.8, 0.2, 0.52);
                    case TRATWA, LODZ, SMOCZA -> null;
                });
    }

    /** The water along the hull: all there is to hear of a boat that nothing else drives. */
    static Engine water(Boat boat) {
        return new Engine(Sounds.Cue.HULL, 40, 0.85, 1.2, 0.05, of(boat).isPresent() ? 0.2 : 0.32);
    }

    /** Ticks from one run to the next. */
    int every(double fast) {
        return (int) Math.round(run / (low + (high - low) * Math.min(MOST, fast)));
    }

    /** As high as the run has to be so that it is over exactly on a tick: this is how two of them fit together. */
    double pitch(double fast) {
        return (double) run / every(fast);
    }

    double volume(double fast) {
        return soft + (loud - soft) * Math.min(1, fast);
    }

    /** What somebody hears of it from so many blocks away. */
    static double left(double away) {
        double near = Math.clamp(1 - away / EARSHOT, 0, 1);
        return near * near;
    }

    /**
     * For every tick of a boat with somebody in it.
     *
     * @param fast how fast it goes by itself; 1 is its full speed
     */
    static void hum(Vessel vessel, double fast) {
        if (fast < SILENT) {
            vessel.hums = 0;
            vessel.splashes = 0;
            return;
        }
        vessel.hums = of(vessel.boat)
                .map(engine -> engine.next(vessel, fast, vessel.hums))
                .orElse(0);
        vessel.splashes = vessel.floats() ? water(vessel.boat).next(vessel, fast, vessel.splashes) : 0;
        Rattle.hum(vessel, fast);
    }

    /** @return ticks until the next run, after this one */
    private int next(Vessel vessel, double fast, int left) {
        if (left > 0) {
            return left - 1;
        }
        Location middle = vessel.middle();
        for (Player player : middle.getNearbyPlayers(EARSHOT)) {
            if (vessel.aboard(player)) {
                Sounds.aboard(player, cue, volume(fast), pitch(fast));
            } else {
                double heard = left(player.getLocation().distance(middle));
                Sounds.passes(player, middle, cue, volume(fast) * heard, pitch(fast));
            }
        }
        return every(fast) - 1;
    }
}
