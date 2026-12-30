package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;

/**
 * Tells a player on the sea the moment there is enough for the next rod or boat, so that nobody has to look it up: it is time to go
 * back. The board says the same as long as it is so, see {@link Panel}.
 */
final class Lookout implements Part {

    /** Ticks between two looks. */
    private static final int LOOK = 20;

    /**
     * Something to fish for.
     *
     * @param id tells it from all others, also one part of a boat from the next
     * @param name in its colour
     * @param seller who has it, after the word "u"
     */
    record Goal(String id, String name, String seller, long price) {

        /** What stands below {@link #NEWS}: where it is, or that the fish have to be sold first. */
        String words(Goals.Reach reach) {
            return (reach == Goals.Reach.WITH_FISH ? "<white>Sprzedaj ryby i kup: " : "<white>Kup u " + seller + ": ")
                    + name;
        }
    }

    static final String NEWS = "Stać Cię!";

    private final LowiskoPlugin game;

    /** The goals that were too dear for a player when we looked the last time. */
    private final Map<UUID, Set<String>> far = new HashMap<>();

    Lookout(LowiskoPlugin game) {
        this.game = game;
    }

    /** What a player fishes for now and could buy if there were enough shells. */
    static List<Goal> goals(Journal journal) {
        List<Goal> goals = new ArrayList<>();
        Goals.rod(journal)
                .filter(rod -> RodShelf.sold(journal, rod))
                .ifPresent(
                        rod -> goals.add(new Goal("wedka_" + rod.id(), Tackle.coloured(rod), "wędkarza", rod.price)));
        Goals.boat(journal).ifPresent(boat -> {
            String part =
                    Keel.next(journal, boat).map(name -> " (" + name + ")").orElse("");
            goals.add(new Goal(
                    "lodz_" + boat.id() + "_" + Keel.built(journal, boat),
                    "<#ffd36b><b>" + boat.label + "</b></#ffd36b>" + part,
                    "szkutnika",
                    Keel.price(journal, boat)));
        });
        return goals;
    }

    /** The goals that have come into reach since the last look; {@code far} is brought up to date. */
    static List<Goal> reached(Journal journal, Set<String> far) {
        List<Goal> news = new ArrayList<>();
        Set<String> left = new HashSet<>();
        for (Goal goal : goals(journal)) {
            if (Goals.reach(journal, goal.price) == Goals.Reach.LATER) {
                left.add(goal.id);
            } else if (far.contains(goal.id)) {
                news.add(goal);
            }
        }
        far.clear();
        far.addAll(left);
        return news;
    }

    @Override
    public void tick(Player player, Journal journal) {
        if ((game.getServer().getCurrentTick() + player.getEntityId()) % LOOK != 0
                // At a counter there may be more or less a moment later: whoever has bought it there needs no news of
                // it.
                || player.getOpenInventory().getType() != InventoryType.CRAFTING
                || !journal.schooling.course().over()
                || game.lessons().guides(player)) {
            return;
        }
        for (Goal goal : reached(journal, far.computeIfAbsent(player.getUniqueId(), id -> new HashSet<>()))) {
            game.cheers()
                    .say(
                            player,
                            "<#7beb80><b>" + NEWS,
                            goal.words(Goals.reach(journal, goal.price)),
                            70,
                            Cheers.Size.BIG);
        }
    }

    @Override
    public void leave(Player player) {
        far.remove(player.getUniqueId());
    }
}
