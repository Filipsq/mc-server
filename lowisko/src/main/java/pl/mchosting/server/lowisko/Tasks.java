package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * What the game gives besides the price of fish: the first tasks of a new player, the order of the fisherman
 * that comes back for ever, the rewards of the album, of the first catch of every mutation and of the {@link Klaser}.
 * Everything here is given once for something that was really caught, so it cannot be asked for twice.
 */
final class Tasks {

    /**
     * The first tasks, one after another: they show a new player how to fish, where to sell, where the good fish are and what
     * calls them. {@link #MORZE} gives the first groundbait and the last one the first real rod.
     */
    enum First {
        POLOW("Złów 3 ryby", "Złów 3 ryby", 20),
        HANDEL("Sprzedaj ryby rybakowi", "Sprzedaj ryby", 30),
        MORZE("Złów rybę na otwartym morzu", "Wypłyń na morze", 40),
        ZANETA("Rzuć zanętę na wodę", "Rzuć zanętę", 60),
        ALBUM("Odkryj 7 gatunków ryb", "Odkryj 7 ryb", 0);

        final String label;

        /** For the board. */
        final String brief;

        final long shells;

        First(String label, String brief, long shells) {
            this.label = label;
            this.brief = brief;
            this.shells = shells;
        }

        boolean done(Journal journal) {
            return switch (this) {
                case POLOW -> journal.caught >= 3;
                case HANDEL -> journal.sold >= 1;
                case MORZE -> journal.offshore >= 1;
                case ZANETA -> journal.pantry.thrown >= 1;
                case ALBUM -> journal.album.species(Island.PORT) >= 7;
            };
        }
    }

    /** How many first tasks there were before version 2 of the {@link Journal}; who had done them has done them all. */
    static final int BEFORE = 3;

    /** Portions of the first groundbait. */
    static final int GIFT = 3;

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
     * @param portions of {@link Groundbait#OKRUSZKI}
     */
    record Prize(String what, long shells, Optional<Rod> rod, int luck, boolean title, int portions) {

        Prize(String what, long shells, Optional<Rod> rod, int luck, boolean title) {
            this(what, shells, rod, luck, title, 0);
        }
    }

    private Tasks() {}

    /** The first task that is not done yet, or empty for who has done them all. */
    static Optional<First> next(Journal journal) {
        return journal.tasks < First.values().length ? Optional.of(First.values()[journal.tasks]) : Optional.empty();
    }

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
            if (task == First.MORZE) {
                journal.pantry.add(Groundbait.OKRUSZKI, GIFT);
                prizes.add(new Prize(First.ZANETA.label, 0, Optional.empty(), 0, false, GIFT));
            }
        }
        while (journal.orders < journal.caught / ORDER) {
            journal.orders++;
            prizes.add(pay(
                    journal,
                    "Zlecenie rybaka: " + ORDER + " ryb",
                    ORDER_PAYS * journal.farthest().worth / 100,
                    Optional.empty(),
                    0,
                    false));
        }
        for (Page page : Page.values()) {
            Set<PageReward> paid = journal.paid.computeIfAbsent(page, key -> EnumSet.noneOf(PageReward.class));
            for (PageReward reward : PageReward.values()) {
                if (journal.album.species(page) >= reward.species(page) && paid.add(reward)) {
                    prizes.add(pay(
                            journal,
                            reward.title()
                                    ? "Cała strona pełna. Twój tytuł: " + page.title
                                    : page.label + ": " + Words.fish(reward.species(page)) + " w albumie",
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
