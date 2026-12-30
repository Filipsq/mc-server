package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * The bell of a player ({@link Keepsake#BELL}) can bring them to every island they know, not only to the port, once they have paid for
 * that. Whoever pays has seen enough of the sea already, and whoever does not misses only the way, never a place. Pure: it knows no
 * Bukkit.
 */
final class Travel {

    /** Islands a player has to know first, the port is one of them. */
    static final int ISLANDS = 3;

    /** What it costs, once and for good. */
    static final long SHELLS = 100_000;

    /** The same in the money of the whole network. */
    static final long MCOINS = 200;

    /** What it was paid with. The name in lower case is saved. What was paid with mcoins stays also after a full reset. */
    enum Paid {
        MUSZELKI,
        MCOINY
    }

    /** The places in the order of the {@link TravelWindow}. */
    enum Stop {
        DOM("Dom", null),
        PORT("Port", Island.PORT),
        ZATOKA("Zatoka", Island.ZATOKA),
        FIORD("Fiord", Island.FIORD),
        WULKAN("Wulkan", Island.WULKAN),
        MIASTO("Miasto", Island.MIASTO);

        /** Short enough for its picture. */
        final String label;

        /** Null for the own house, to which another thing leads. */
        final Island island;

        Stop(String label, Island island) {
            this.label = label;
            this.island = island;
        }

        /** The whole name. */
        String name(Journal journal) {
            return island == null ? Stage.of(Math.max(1, journal.home.stage)).label : island.label;
        }

        /** After the word "do". */
        String to() {
            return switch (this) {
                case DOM -> "domu";
                case PORT -> "Portu";
                default -> island.of;
            };
        }

        static Stop of(Island island) {
            return Arrays.stream(values())
                    .filter(stop -> stop.island == island)
                    .findFirst()
                    .orElseThrow();
        }
    }

    /** Whether a player can be brought to a place. */
    enum Way {
        /** They stand there. */
        HERE,
        OPEN,
        /** They know it, but the bell does not yet. */
        LOCKED,
        UNKNOWN
    }

    private Travel() {}

    /** @param here where the player is right now, if it is one of the places */
    static Way way(Journal journal, Stop stop, Optional<Stop> here) {
        if (here.filter(stop::equals).isPresent()) {
            return Way.HERE;
        }
        if (stop.island == null) {
            return Course.homeward(journal) ? Way.OPEN : Way.UNKNOWN;
        }
        if (goes(journal, stop.island)) {
            return Way.OPEN;
        }
        return Voyage.knows(journal, stop.island) ? Way.LOCKED : Way.UNKNOWN;
    }

    static boolean owned(Journal journal) {
        return journal.travels.isPresent();
    }

    /** How many islands a player has been to. */
    static int known(Journal journal) {
        return (int) Arrays.stream(Island.values())
                .filter(island -> Voyage.knows(journal, island))
                .count();
    }

    /** Whether a player may pay for it. */
    static boolean offered(Journal journal) {
        return !owned(journal) && known(journal) >= ISLANDS;
    }

    /** Whether the bell goes to an island. */
    static boolean goes(Journal journal, Island island) {
        return Course.bell(journal)
                && (island == Island.PORT || owned(journal) && Ports.open(journal, Ports.pier(island)));
    }

    static Shop.Answer buy(Journal journal) {
        if (owned(journal)) {
            return Shop.Answer.OWNED;
        }
        if (!offered(journal)) {
            return Shop.Answer.NOT_SOLD;
        }
        Optional<Purse> left = journal.purse.minus(SHELLS);
        if (left.isEmpty()) {
            return Shop.Answer.POOR;
        }
        journal.purse = left.get();
        journal.travels = Optional.of(Paid.MUSZELKI);
        return Shop.Answer.DONE;
    }

    /** What lies in the inventory for it; nothing before there is a bell. */
    static Optional<Tag> tag(Journal journal) {
        if (!Course.bell(journal)) {
            return Optional.empty();
        }
        List<String> lore = new ArrayList<>();
        if (owned(journal)) {
            lore.add("<gray>Dzwon zabiera Cię na każdą wyspę,");
            lore.add("<gray>którą już znasz.");
            lore.add(Tag.click("wybierz wyspę"));
        } else {
            lore.add("<gray>Dzwon zabiera Cię do Portu.");
            lore.add("<gray>Naucz go drogi na inne wyspy!");
            lore.add(
                    offered(journal)
                            ? "<gray>Cena: <#ffc93c>" + Words.shells(SHELLS)
                            : "<gray>Odkryte wyspy: <white>" + known(journal) + " z " + ISLANDS);
            lore.add(Tag.click("zobacz wyspy"));
        }
        return Optional.of(Tag.plain("powrot_dzwon", "<#ffc93c><b>Podróże", lore));
    }
}
