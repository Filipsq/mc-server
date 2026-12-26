package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * What the game gives besides the price of fish: the three first tasks of a new player, the order of the fisherman
 * that comes back for ever, the rewards of the album, of the first catch of every mutation and of the {@link Klaser}.
 * Everything here is given once for something that was really caught, so it cannot be asked for twice.
 */
final class Tasks {

    /** The first tasks, one after another. The last one gives the first real rod. */
    enum First {
        POLOW("Złów 3 ryby", 20),
        HANDEL("Sprzedaj ryby rybakowi", 30),
        ALBUM("Odkryj 7 gatunków ryb", 0);

        final String label;
        final long shells;

        First(String label, long shells) {
            this.label = label;
            this.shells = shells;
        }

        boolean done(Journal journal) {
            return switch (this) {
                case POLOW -> journal.caught >= 3;
                case HANDEL -> journal.sold >= 1;
                case ALBUM -> journal.album.species(Island.PORT) >= 7;
            };
        }
    }

    /** The rod for the last of the first tasks. */
    static final Rod FIRST_ROD = Rod.BAMBUSOWA;

    /** The fisherman pays for every so many fish caught, whatever they are. */
    static final int ORDER = 25;

    static final long ORDER_PAYS = 50;

    /** Shells for the first fish with a mutation, times what the mutation is worth. */
    static final long ODDITY_PAYS = 50;

    /**
     * Something that was given just now, to tell the player.
     *
     * @param what a short name in Polish
     */
    record Prize(String what, long shells, Optional<Rod> rod, int luck, boolean title) {}

    private Tasks() {}

    /** Gives everything that is due. Call it after a catch and after a sale. */
    static List<Prize> settle(Journal journal) {
        List<Prize> prizes = new ArrayList<>();
        First[] first = First.values();
        while (journal.tasks < first.length && first[journal.tasks].done(journal)) {
            First task = first[journal.tasks++];
            boolean last = journal.tasks == first.length;
            if (last) {
                Shop.give(journal, FIRST_ROD);
            }
            prizes.add(
                    pay(journal, task.label, task.shells, last ? Optional.of(FIRST_ROD) : Optional.empty(), 0, false));
        }
        while (journal.orders < journal.caught / ORDER) {
            journal.orders++;
            prizes.add(pay(journal, "Zlecenie rybaka: " + ORDER + " ryb", ORDER_PAYS, Optional.empty(), 0, false));
        }
        for (Page page : Page.values()) {
            Set<PageReward> paid = journal.paid.computeIfAbsent(page, key -> EnumSet.noneOf(PageReward.class));
            for (PageReward reward : PageReward.values()) {
                if (journal.album.species(page) >= reward.species(page) && paid.add(reward)) {
                    prizes.add(pay(
                            journal,
                            reward.title()
                                    ? "Cała strona pełna. Twój tytuł: " + page.title
                                    : page.label + ": " + reward.species(page) + " ryb w albumie",
                            reward.shells(page, journal),
                            Optional.empty(),
                            reward.luck,
                            reward.title()));
                }
            }
        }
        for (Mutation mutation : journal.album.mutations()) {
            if (journal.oddities.add(mutation)) {
                prizes.add(pay(
                        journal,
                        "Pierwsza ryba: " + mutation.label,
                        ODDITY_PAYS * mutation.worth,
                        Optional.empty(),
                        0,
                        journal.oddities.size() == Mutation.values().length));
            }
        }
        for (Klaser.Step[] steps = Klaser.Step.values();
                journal.klaser.steps < steps.length
                        && journal.album.count() >= steps[journal.klaser.steps].versions; ) {
            Klaser.Step step = steps[journal.klaser.steps++];
            String what = "Klaser: " + step.versions + " wersji";
            prizes.add(pay(journal, what, step.shells(journal), Optional.empty(), 0, false));
            if (step.luck > 0) {
                prizes.add(pay(journal, what, 0, Optional.empty(), step.luck, false));
            }
            if (!step.title.isEmpty()) {
                prizes.add(pay(journal, "Klaser. Twój tytuł: " + step.title, 0, Optional.empty(), 0, true));
            }
        }
        return prizes;
    }

    private static Prize pay(Journal journal, String what, long shells, Optional<Rod> rod, int luck, boolean title) {
        journal.purse = journal.purse.plus(shells);
        return new Prize(what, shells, rod, luck, title);
    }
}
