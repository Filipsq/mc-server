package pl.mchosting.server.api;

import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Games that are still being built. Players see a building site where the game's entrance is and
 * cannot get in; only staff with {@link #ENTER} can. To open a game, take its id out of the list:
 * the entrance, the game menu and the game itself all ask here.
 */
public final class UnderConstruction {

    /** Permission to go into a closed game: Owners and Admins have it. */
    public static final String ENTER = "mchosting.budowa.wejscie";

    private static final Set<String> GAMES = Set.of("las", "lowisko");

    private UnderConstruction() {}

    /** True if the game is closed for players for now. */
    public static boolean includes(String gameId) {
        return GAMES.contains(Objects.requireNonNull(gameId, "gameId"));
    }

    /**
     * True if someone may go into the game now.
     *
     * @param permissions what they are allowed to do, usually {@code player::hasPermission}
     */
    public static boolean mayEnter(String gameId, Predicate<String> permissions) {
        return !includes(gameId) || permissions.test(ENTER);
    }
}
