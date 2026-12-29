package pl.mchosting.server.api;

import java.math.BigInteger;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * A contest in a game with a real prize for first place, like the Minecraft Premium account for the
 * best hunter in Łowcy Okazów. The game registers it in Bukkit's services manager; the Tab list and
 * the welcome message show it. Main thread only.
 */
public interface PrizeRace {

    /** The game, in Polish, for example "Łowcy Okazów". */
    String game();

    /** What first place gets, for example "Minecraft Premium". */
    String prize();

    /** What decides the contest, one short Polish sentence with a full stop. */
    String rule();

    /**
     * The last day of the contest that is running now, all of it still counting (Polish time), or
     * empty in a break between two contests.
     */
    Optional<LocalDate> lastDay();

    /** The best players now, first place first, at most {@code places}. Empty in a break. */
    List<Standing> top(int places);

    /** Where a player is now, or empty if they have not scored yet or there is a break. */
    Optional<Standing> standing(UUID playerId);

    /** The score as players read it, with the game's unit, for example "2,41 mln ⛁". */
    String format(BigInteger score);

    /** The winner of the last finished contest, if there was one. */
    Optional<Winner> lastWinner();

    /**
     * One player's place in the race.
     *
     * @param place 1 for the leader
     * @param name the player's nick: player text, never put it into MiniMessage as tags
     */
    record Standing(int place, UUID playerId, String name, BigInteger score) {

        public Standing(int place, UUID playerId, String name, long score) {
            this(place, playerId, name, BigInteger.valueOf(score));
        }

        public Standing {
            Objects.requireNonNull(score, "score");
            Objects.requireNonNull(playerId, "playerId");
            Objects.requireNonNull(name, "name");
            if (place < 1) {
                throw new IllegalArgumentException("place starts at 1");
            }
        }
    }

    /** First place of a finished contest, and the last day of that contest. */
    record Winner(LocalDate lastDay, Standing standing) {

        public Winner {
            Objects.requireNonNull(lastDay, "lastDay");
            Objects.requireNonNull(standing, "standing");
        }
    }
}
