package pl.mchosting.server.lowisko;

import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;

/**
 * The voice of a boat: one short sound again and again, faster and higher the faster it goes. All of them are quiet, because the
 * boat is there all the time, and those who only see it sail by hear half of it. While somebody fishes from it there is silence.
 *
 * @param slow ticks from one sound to the next when it hardly moves
 * @param quick the same at full speed
 * @param low the pitch when it hardly moves
 * @param high the pitch at full speed
 */
record Engine(Sound sound, int slow, int quick, double low, double high, double volume) {

    /** Slower than this part of its speed a boat is silent. */
    private static final double SILENT = 0.04;

    /** Others hear it from so many blocks away, and so much of it. */
    private static final double EARSHOT = 22;

    private static final double OTHERS = 0.5;

    private static Optional<Engine> of(Vessel vessel) {
        return Optional.ofNullable(
                switch (vessel.boat) {
                    case PONTON -> new Engine(Sound.BLOCK_NOTE_BLOCK_HAT, 5, 3, 0.5, 0.75, 0.11);
                    case SKUTER -> new Engine(Sound.BLOCK_NOTE_BLOCK_DIDGERIDOO, 5, 4, 0.8, 1.45, 0.055);
                    case MOTOROWKA -> new Engine(Sound.BLOCK_NOTE_BLOCK_DIDGERIDOO, 6, 4, 0.5, 0.95, 0.07);
                    case SCIGACZ -> new Engine(Sound.BLOCK_NOTE_BLOCK_DIDGERIDOO, 5, 3, 0.55, 1.15, 0.07);
                    case KUTER -> new Engine(Sound.BLOCK_NOTE_BLOCK_BASEDRUM, 7, 4, 0.5, 0.65, 0.1);
                    case TRAWLER -> new Engine(Sound.BLOCK_NOTE_BLOCK_BASEDRUM, 11, 6, 0.5, 0.56, 0.17);
                    case PAROWIEC -> new Engine(Sound.BLOCK_FIRE_EXTINGUISH, 18, 10, 0.55, 0.65, 0.05);
                    // The hum is long: a new one starts when the one before fades.
                    case PODWODNA -> new Engine(Sound.BLOCK_BEACON_AMBIENT, 50, 40, 0.5, 0.8, 0.16);
                    default -> null;
                });
    }

    /** Ticks from one sound to the next. */
    int every(double fast) {
        return (int) Math.round(slow + (quick - slow) * Math.min(1, fast));
    }

    /** With the turbo it goes higher than at full speed. */
    double pitch(double fast) {
        return Math.min(2, low + (high - low) * Math.min(1.6, fast));
    }

    /** For every tick of a boat with somebody in it. */
    static void hum(Vessel vessel, double fast) {
        if (fast < SILENT) {
            vessel.hummed = 0;
            return;
        }
        of(vessel).ifPresent(engine -> {
            if (--vessel.hummed <= 0) {
                vessel.hummed = engine.every(fast);
                double about = 0.98 + ThreadLocalRandom.current().nextDouble() * 0.04;
                play(vessel, engine.sound, engine.volume, engine.pitch(fast) * about);
            }
        });
    }

    /** One pull at the oars of a rowing boat, or one beat of the drum on the long one. */
    static void stroke(Vessel vessel) {
        double about = 0.9 + ThreadLocalRandom.current().nextDouble() * 0.2;
        play(vessel, Sound.ENTITY_BOAT_PADDLE_WATER, 0.35, about);
        if (vessel.boat == Boat.SMOCZA) {
            play(vessel, Sound.BLOCK_NOTE_BLOCK_BASEDRUM, 0.3, 0.6);
        }
    }

    private static void play(Vessel vessel, Sound sound, double volume, double pitch) {
        Location middle = vessel.middle();
        for (Player player : middle.getNearbyPlayers(EARSHOT)) {
            boolean aboard = vessel.aboard(player);
            player.playSound(
                    middle, sound, SoundCategory.PLAYERS, (float) (volume * (aboard ? 1 : OTHERS)), (float) pitch);
        }
    }
}
