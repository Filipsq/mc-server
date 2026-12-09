package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * Where the team panel in the player's inventory puts things. The inventory's three rows (slots
 * 9 to 35) are: the team row on top (info, seven team places, arrows), then two rows of the other
 * animals, sixteen at a time, with the up and down buttons in the right column.
 */
final class TeamPages {

    static final int INFO_SLOT = 9;
    static final int FIRST_TEAM_SLOT = 10;
    static final int TEAM_PLACES = 7;
    static final int AMMO_SLOT = 17;
    static final int UP_SLOT = 26;
    static final int DOWN_SLOT = 35;
    /** Animals shown at once under the team row. */
    static final int PAGE_SIZE = 16;

    private static final int LIST_START = 18;
    private static final int ROW = 9;

    private TeamPages() {}

    /** Number of pages for this many animals; at least one, also when there are none. */
    static int pages(int animals) {
        return Math.max(1, (animals + PAGE_SIZE - 1) / PAGE_SIZE);
    }

    /** The page kept in range after the list got shorter or longer. */
    static int clamp(int page, int animals) {
        return Math.clamp(page, 0, pages(animals) - 1);
    }

    /** Team place (0 to 6) of a slot, or -1 if the slot is not in the team row. */
    static int teamPlace(int slot) {
        int place = slot - FIRST_TEAM_SLOT;
        return place >= 0 && place < TEAM_PLACES ? place : -1;
    }

    /** Inventory slot of a team place. */
    static int teamSlot(int place) {
        return FIRST_TEAM_SLOT + place;
    }

    /** Position on the page (0 to 15) of a slot, or -1 if the slot is not in the list. */
    static int listPosition(int slot) {
        if (slot < LIST_START || slot >= LIST_START + 2 * ROW) {
            return -1;
        }
        int row = (slot - LIST_START) / ROW;
        int column = (slot - LIST_START) % ROW;
        return column == ROW - 1 ? -1 : row * (ROW - 1) + column;
    }

    /** Inventory slot of a position on the page. */
    static int listSlot(int position) {
        return LIST_START + (position / (ROW - 1)) * ROW + position % (ROW - 1);
    }

    /**
     * Animals that can join the team, best helpers first: rarer gives a bigger bonus, then the one
     * that earns more, so the list stays in the same order between clicks.
     */
    static List<OwnedAnimal> candidates(List<OwnedAnimal> animals, Set<Long> team) {
        List<OwnedAnimal> list = new ArrayList<>();
        for (OwnedAnimal animal : animals) {
            if (!team.contains(animal.id())) {
                list.add(animal);
            }
        }
        list.sort(Comparator.comparingInt(
                        (OwnedAnimal animal) -> Helper.percent(animal.specimen().rarity()))
                .reversed()
                .thenComparing(Comparator.comparingLong(
                                (OwnedAnimal animal) -> animal.specimen().income())
                        .reversed())
                .thenComparingLong(OwnedAnimal::id));
        return list;
    }

    /** The animals on one page of the list. */
    static List<OwnedAnimal> page(List<OwnedAnimal> candidates, int page) {
        int from = Math.min(candidates.size(), page * PAGE_SIZE);
        int to = Math.min(candidates.size(), from + PAGE_SIZE);
        return candidates.subList(from, to);
    }
}
