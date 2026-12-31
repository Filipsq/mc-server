package pl.mchosting.server.lowisko;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;

/**
 * The voice of a boat for whoever plays without our resource pack, made of sounds of the game itself; everybody else hears the
 * {@link Engine}. It is one short sound again and again, faster and higher the faster the boat goes.
 *
 * @param slow ticks from one sound to the next when it hardly moves
 * @param quick the same at full speed
 * @param low the pitch when it hardly moves
 * @param high the pitch at full speed
 */
record Rattle(Sound sound, int slow, int quick, double low, double high, double volume) {

    /** Others hear it from so many blocks away, and so much of it. */
    private static final double EARSHOT = 22;

    private static final double OTHERS = 0.5;

    private static Optional<Rattle> of(Boat boat) {
        return Optional.ofNullable(
                switch (boat) {
                    case PONTON -> new Rattle(Sound.BLOCK_NOTE_BLOCK_HAT, 5, 3, 0.5, 0.75, 0.25);
                    case SKUTER -> new Rattle(Sound.BLOCK_NOTE_BLOCK_DIDGERIDOO, 5, 4, 0.8, 1.45, 0.13);
                    case MOTOROWKA -> new Rattle(Sound.BLOCK_NOTE_BLOCK_DIDGERIDOO, 6, 4, 0.5, 0.95, 0.16);
                    case SCIGACZ -> new Rattle(Sound.BLOCK_NOTE_BLOCK_DIDGERIDOO, 5, 3, 0.55, 1.15, 0.16);
                    case KUTER -> new Rattle(Sound.BLOCK_NOTE_BLOCK_BASEDRUM, 7, 4, 0.5, 0.65, 0.22);
                    case TRAWLER -> new Rattle(Sound.BLOCK_NOTE_BLOCK_BASEDRUM, 11, 6, 0.5, 0.56, 0.35);
                    case PAROWIEC -> new Rattle(Sound.BLOCK_FIRE_EXTINGUISH, 18, 10, 0.55, 0.65, 0.11);
                    // The hum is long: a new one starts when the one before fades.
                    case PODWODNA -> new Rattle(Sound.BLOCK_BEACON_AMBIENT, 50, 40, 0.5, 0.8, 0.35);
                    // Water at the hull.
                    default -> new Rattle(Sound.ENTITY_PLAYER_SWIM, 18, 12, 0.6, 0.8, 0.18);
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

    /** For every tick of a boat that moves. */
    static void hum(Vessel vessel, double fast) {
        of(vessel.boat).filter(voice -> vessel.age() % voice.every(fast) == 0).ifPresent(voice -> {
            Location middle = vessel.middle();
            double pitch =
                    voice.pitch(fast) * (0.98 + ThreadLocalRandom.current().nextDouble() * 0.04);
            List<Player> near = List.copyOf(middle.getNearbyPlayers(EARSHOT, player -> !player.hasResourcePack()));
            for (Player player : near) {
                boolean aboard = vessel.aboard(player);
                player.playSound(
                        aboard ? player.getLocation() : middle,
                        voice.sound,
                        SoundCategory.PLAYERS,
                        (float) (voice.volume * (aboard ? 1 : OTHERS)),
                        (float) pitch);
            }
        });
    }
}
