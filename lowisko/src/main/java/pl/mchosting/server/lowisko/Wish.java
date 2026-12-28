package pl.mchosting.server.lowisko;

import java.util.Arrays;
import java.util.Comparator;
import java.util.Locale;
import java.util.Optional;

/**
 * What the golden fish can do. With {@link Skill#RYBKA} every hundredth fish is the golden one; it does not go into the
 * net but grants one of these wishes. Players read the words.
 */
enum Wish {
    MUSZELKI("Muszelki", "Pełen worek muszelek: tyle, ile dostajesz za dwadzieścia pięć ryb."),
    WIEDZA("Wiedza", "Od razu pół poziomu więcej. Szybciej zdobędziesz następny punkt do drzewka."),
    RYBA("Nowa ryba", "Złota Rybka przyniesie Ci rybę z tych wód, której brakuje w Twoim albumie.");

    /** The golden fish comes with every so many fish. */
    static final int EVERY = 100;

    /** Shells for an average fish of the port, and for how many of them the bag is good. */
    private static final int FISH = 23;

    private static final int BAG = 25;

    final String label;
    final String words;

    Wish(String label, String words) {
        this.label = label;
        this.words = words;
    }

    String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** A fish was caught: whether the golden one was right behind it. Then a wish waits in the journal. */
    static boolean comes(Journal journal) {
        if (!journal.can(Skill.RYBKA) || ++journal.golden < EVERY) {
            return false;
        }
        journal.golden = 0;
        journal.wishes++;
        return true;
    }

    /** What the bag holds for this player: like the fish of the farthest waters they know. */
    static long shells(Journal journal) {
        return (long) FISH * BAG * journal.farthest().worth / 100;
    }

    static int practice(Journal journal) {
        return Practice.step(Practice.level(journal.practice)) / 2;
    }

    /** The commonest fish of these waters that is missing in the album. */
    static Optional<Species> missing(Journal journal, Island island) {
        return Arrays.stream(Species.values())
                .filter(species -> species.page() == Page.of(island))
                .filter(species -> !journal.album.page(island).containsKey(species.id()))
                .min(Comparator.comparing(species -> species.rarity));
    }

    /** Whether the golden fish can do this here. */
    boolean possible(Journal journal, Island island) {
        return this != RYBA || missing(journal, island).isPresent();
    }
}
