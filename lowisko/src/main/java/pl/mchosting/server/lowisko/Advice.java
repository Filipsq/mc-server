package pl.mchosting.server.lowisko;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * What a player reads after a fish that was too strong for them, see {@link Might}: the one step that helps most now, where it is
 * and what it costs. Whoever loses should always know what to fish for next. It takes two lines of the chat at the most: a third
 * one would lie on the words above the hotbar.
 */
final class Advice {

    /**
     * Something in the shops.
     *
     * @param might what it adds to the strength of the player
     */
    private record Step(int might, long price, String words) {}

    private Advice() {}

    /**
     * The whole message after a fish of the usual size.
     *
     * @param words what {@link #of} says
     */
    static String fish(int needs, int might, String words) {
        return "<#ff8a7a>★ <b>Za silna ryba!</b> <white>Miała siłę <yellow>" + needs + "</yellow>, a Ty "
                + Might.odds(needs, might).coloured(might) + ". " + words;
    }

    /** The same after a big one. */
    static String giant(Giant giant, int might, String words) {
        return "<#5fe0c8>★ <b>" + giant.label + ": siła " + giant.needs + "</b> <white>Masz "
                + Might.odds(giant.needs, might).coloured(might) + ". " + words;
    }

    /** Whether somebody with so much strength in a fight has thrown {@link Groundbait#MELISA} there, or a friend has. */
    static boolean calmed(Journal journal, int might) {
        return might >= Might.of(journal) + Groundbait.MELISA.calm;
    }

    /**
     * @param lacks how much strength is missing, more than 0
     * @param calmed whether the float lay in a circle that calms fish already
     * @param giant whether it is a big fish, which several anglers can fight together
     * @return in colours, for the chat; empty if there is nothing left to do but to try again
     */
    static Optional<String> of(Journal journal, int lacks, boolean calmed, boolean giant) {
        Rod best = journal.rods.stream()
                .max(Comparator.comparingInt(rod -> rod.might))
                .orElse(journal.rod);
        if (best.might > journal.rod.might) {
            return Optional.of("Masz mocniejszą wędkę: " + Tackle.coloured(best) + more(best.might - journal.rod.might)
                    + ". Zmień ją w ekwipunku!");
        }
        List<Step> rods = Arrays.stream(Rod.values())
                .filter(rod -> RodShelf.sold(journal, rod) && rod.might > best.might)
                .map(rod -> step(Tackle.coloured(rod), rod.might - best.might, rod.price))
                .toList();
        List<Step> small = small(journal);
        Optional<Step> enough = Stream.concat(rods.stream(), small.stream())
                .filter(step -> step.might >= lacks)
                .min(Comparator.comparingLong(Step::price));
        Optional<Step> strongest = rods.stream()
                .max(Comparator.comparingInt(Step::might)
                        .thenComparing(Comparator.comparingLong(Step::price).reversed()));
        if (enough.or(() -> strongest).isPresent()) {
            return enough.or(() -> strongest).map(Step::words);
        }
        Groundbait calm = Groundbait.MELISA;
        if (!calmed && journal.pantry.left(calm) > 0) {
            return Optional.of(
                    "Masz zanętę " + calm.coloured() + ". Rzuć ją i łów w kółku: to " + gain(calm.calm) + "!");
        }
        Optional<Island> farther = Arrays.stream(Island.values())
                .filter(island -> !Voyage.knows(journal, island) && sells(island, best.might))
                .findFirst();
        if (farther.isPresent()) {
            return Optional.of("Mocniejsze wędki czekają dalej: "
                    + String.format("<#%06x><b>%s</b>", farther.get().colour, farther.get().label) + ".");
        }
        if (!calmed) {
            return Optional.of("Pomoże " + calm.coloured() + more(calm.calm) + ", zanęta u wędkarza za "
                    + price(Shop.pack(calm)) + ".");
        }
        return small.stream()
                .min(Comparator.comparingLong(Step::price))
                .map(Step::words)
                .or(() -> giant
                        ? Optional.of("Zawołaj kolegów! Każdy przy tej samej rybie dodaje wszystkim "
                                + gain(Might.FRIEND) + ".")
                        : Optional.empty());
    }

    /** What adds only a little: the next bait and the next level of the winch. */
    private static List<Step> small(Journal journal) {
        int level = journal.level(Upgrade.WYCIAGARKA);
        return Stream.concat(
                        journal
                                .lure
                                .next()
                                .map(next -> step(next.coloured(), next.might - journal.lure.might, next.price))
                                .stream(),
                        level == Upgrade.WYCIAGARKA.most()
                                ? Stream.empty()
                                : Stream.of(new Step(
                                        Upgrade.STRONGER,
                                        Upgrade.WYCIAGARKA.price(level + 1),
                                        "Pomoże <#8fe9ff><b>" + Upgrade.WYCIAGARKA.label + "</b></#8fe9ff>"
                                                + more(Upgrade.STRONGER) + ", u szkutnika za "
                                                + price(Upgrade.WYCIAGARKA.price(level + 1)) + ".")))
                .toList();
    }

    private static Step step(String what, int might, long price) {
        return new Step(might, price, "Pomoże " + what + more(might) + ", u wędkarza za " + price(price) + ".");
    }

    private static boolean sells(Island island, int might) {
        return Arrays.stream(Rod.values())
                .anyMatch(rod -> rod.island == island && !RodShelf.given(rod) && rod.might > might);
    }

    private static String gain(int might) {
        return "<#6beb6b>+" + might + " Siły</#6beb6b>";
    }

    /** The same behind the name of a thing. */
    private static String more(int might) {
        return " <#6beb6b>(+" + might + " Siły)</#6beb6b>";
    }

    private static String price(long shells) {
        return "<#ffc93c>" + Words.shells(shells) + "</#ffc93c>";
    }
}
