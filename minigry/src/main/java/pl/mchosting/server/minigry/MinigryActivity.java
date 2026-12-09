package pl.mchosting.server.minigry;

import java.util.Optional;
import java.util.UUID;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import pl.mchosting.server.api.ActivitySource;
import pl.mchosting.server.api.FollowResult;
import pl.mchosting.server.api.PlayerActivity;
import pl.mchosting.server.api.QueueJoin;

/**
 * Tells friends which minigame a player waits for, plays or runs, and lets a friend join: the same
 * queue (also when the friend is already in a match, so they meet in the next one) or the same
 * parkour course.
 */
final class MinigryActivity implements ActivitySource {

    private static final String MODE = "minigry";

    private final MinigameEngine engine;
    private final Server server;

    MinigryActivity(MinigameEngine engine, Server server) {
        this.engine = engine;
        this.server = server;
    }

    @Override
    public Optional<PlayerActivity> activity(UUID playerId) {
        Optional<ActiveMatch> match = engine.matchOf(playerId);
        if (match.isPresent()) {
            ActiveMatch active = match.get();
            String state = active.match.isAlive(playerId) ? "Gra: " : "Ogląda: ";
            return Optional.of(new PlayerActivity(MODE, state + active.queue.displayName(), true));
        }
        Optional<ParkourRun> run = engine.parkour().runOf(playerId);
        if (run.isPresent()) {
            return Optional.of(
                    new PlayerActivity(MODE, "Parkour: " + run.get().course().name(), true));
        }
        return engine.queueOf(playerId)
                .map(queue -> new PlayerActivity(MODE, "W kolejce: " + queue.displayName(), true));
    }

    @Override
    public FollowResult follow(UUID joinerId, UUID friendId) {
        Player joiner = server.getPlayer(joinerId);
        if (joiner == null) {
            return FollowResult.NOT_POSSIBLE;
        }
        Optional<ParkourRun> run = engine.parkour().runOf(friendId);
        if (run.isPresent()) {
            engine.startParkour(joiner, run.get().course());
            return engine.parkour().isRunning(joinerId) ? FollowResult.JOINED : FollowResult.NOT_POSSIBLE;
        }
        Optional<QueueId> queue =
                engine.matchOf(friendId).map(active -> active.queue).or(() -> engine.queueOf(friendId));
        if (queue.isEmpty()) {
            return FollowResult.NOT_POSSIBLE;
        }
        QueueJoin joined = engine.joinQueue(joiner, queue.get());
        return switch (joined) {
            case JOINED, SWITCHED, ALREADY_QUEUED -> FollowResult.QUEUED;
            case IN_MATCH, UNKNOWN_GAME, NO_ARENA, MENU_OPENED -> FollowResult.NOT_POSSIBLE;
        };
    }
}
