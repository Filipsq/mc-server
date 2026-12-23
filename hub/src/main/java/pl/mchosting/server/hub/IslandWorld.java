package pl.mchosting.server.hub;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.bukkit.Difficulty;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.entity.TextDisplay;
import org.bukkit.plugin.Plugin;

/**
 * The world of the island hub: empty sky, always noon, no weather and no monsters. The labels over
 * the portals that show player counts are refreshed from here.
 */
final class IslandWorld {

    static final String NAME = "wyspy";
    private static final long NOON = 6000L;

    private final Plugin plugin;
    private final HubGames games;
    private World world;

    IslandWorld(Plugin plugin, HubGames games) {
        this.plugin = plugin;
        this.games = games;
    }

    /** Loads or creates the world. Main thread only. */
    World load() {
        if (world == null) {
            world = plugin.getServer().getWorld(NAME);
        }
        if (world == null) {
            world = new WorldCreator(NAME).generator(new IslandVoid()).createWorld();
        }
        if (world == null) {
            throw new IllegalStateException("Could not create the world " + NAME);
        }
        world.setDifficulty(Difficulty.PEACEFUL);
        world.setSpawnLocation((int) Math.floor(IslandPlan.SPAWN.x()), (int) IslandPlan.SPAWN.y(), (int)
                Math.floor(IslandPlan.SPAWN.z()));
        tick();
        return world;
    }

    /** True once {@code /hubadmin zbuduj} has put the islands up (the floor under spawn exists). */
    boolean built() {
        return world != null
                && !world.getBlockAt(0, IslandPlan.FLOOR_Y, 0).getType().isAir();
    }

    /** Keeps the day and the sky clear and updates player counts; called every second or so. */
    void tick() {
        if (world == null) {
            return;
        }
        world.setTime(NOON);
        if (world.hasStorm()) {
            world.setStorm(false);
            world.setThundering(false);
        }
        List<TextDisplay> counters = new ArrayList<>();
        for (TextDisplay display : world.getEntitiesByClass(TextDisplay.class)) {
            for (String tag : display.getScoreboardTags()) {
                if (tag.startsWith(IslandPlan.COUNT_TAG_PREFIX)) {
                    counters.add(display);
                }
            }
        }
        for (TextDisplay display : counters) {
            gameOf(display)
                    .ifPresent(gameId ->
                            display.text(HubText.text(countText(games.isRunning(gameId), games.players(gameId)))));
        }
    }

    private static Optional<String> gameOf(TextDisplay display) {
        for (String tag : display.getScoreboardTags()) {
            if (tag.startsWith(IslandPlan.COUNT_TAG_PREFIX)) {
                return Optional.of(tag.substring(IslandPlan.COUNT_TAG_PREFIX.length()));
            }
        }
        return Optional.empty();
    }

    /** The line under a portal's name. */
    static String countText(boolean open, int players) {
        if (!open) {
            return "<red>Gra jest teraz wyłączona";
        }
        return "<green>Grają: <white>" + players + " <gray>• wejdź do tunelu";
    }
}
