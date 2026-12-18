package pl.mchosting.server.api;

import java.math.BigInteger;
import java.time.YearMonth;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * A monthly race in a game with a real prize for first place, like the Minecraft Premium account
 * for the best hunter in Łowcy Okazów. The game registers it in Bukkit's services manager; the Tab
 * list shows it. Scores start from zero every month. Main thread only.
 */
public interface PrizeRace {

    /** The game, in Polish, for example "Łowcy Okazów". */
    String game();

    /** What first place gets, for example "Minecraft Premium". */
    String prize();

    /** What the score counts, in Polish and short, for example "zarobione monety". */
    String scoreName();

    /** The month that is being raced now. */
    YearMonth season();

    /** The best players this month, first place first. At most {@code places}. */
    List<Standing> top(int places);

    /** Where a player is this month, or empty if they have not scored yet. */
    Optional<Standing> standing(UUID playerId);

    /** The score as players read it, with the game's unit, for example "2,41 mln ⛁". */
    String format(BigInteger score);

    /** The winner of the last finished month, if there was one. */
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

    /** First place of a finished month. */
    record Winner(YearMonth season, Standing standing) {

        public Winner {
            Objects.requireNonNull(season, "season");
            Objects.requireNonNull(standing, "standing");
        }
    }
}
