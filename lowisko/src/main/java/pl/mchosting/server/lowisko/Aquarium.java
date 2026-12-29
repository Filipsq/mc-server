package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * The rules of the aquarium: what every fish in it earns, how fish go in and out and how a house grows. What a fish earns
 * grows far slower than its price, so that the aquarium helps along and never replaces fishing; {@code HomeSim} watches it.
 */
final class Aquarium {

    /** Thousandths of a shell a second for a fish of the port, by rarity. */
    private static final int[] BASE = {100, 150, 230, 290, 370, 520, 800, 1_200, 2_000};

    /** Percent of that for a fish of every island, and for one with every mutation. */
    private static final int[] FAR = {100, 110, 125, 140, 160};

    private static final int[] ODD = {120, 135, 150, 180};

    /** The dearest first. */
    static final Comparator<Catch> DEAREST = Comparator.<Catch>comparingInt(Aquarium::rate)
            .thenComparingLong(Catch::value)
            .reversed();

    private Aquarium() {}

    /** Thousandths of a shell a fish earns in a second. */
    static int rate(Catch fish) {
        int odd = fish.mutation().map(kind -> ODD[kind.ordinal()]).orElse(100);
        return BASE[fish.rarity().ordinal()] * FAR[fish.island().ordinal()] / 100 * odd / 100;
    }

    /** Thousandths of a shell the whole aquarium earns in a second. */
    static int rate(Home home) {
        return home.fish.stream().mapToInt(Aquarium::rate).sum();
    }

    /** "2,5": shells a second with one digit; two for the little that a single fish brings. */
    static String shown(int rate) {
        int digits = rate < 1000 ? 2 : 1;
        return String.format(Locale.ROOT, "%." + digits + "f", rate / 1000.0).replace('.', ',');
    }

    /** Pays for the time until now while the owner plays. */
    static long earn(Journal journal, long now) {
        return earn(journal, now, 0);
    }

    /**
     * The same while the owner may have gone and left the game open: then the house collects as long as it would without
     * them.
     *
     * @param idle seconds since they have touched anything
     */
    static long earn(Journal journal, long now, long idle) {
        long since = journal.home.seen == 0 ? 0 : Math.max(0, now - journal.home.seen);
        return pay(journal, now, Math.clamp(collects(journal) - (idle - since), 0, since));
    }

    /** Pays for the time the owner was away, at most for as long as the house collects. */
    static long collect(Journal journal, long now) {
        return pay(journal, now, collects(journal));
    }

    /** Seconds for which the house collects without its owner. */
    private static long collects(Journal journal) {
        return journal.home.stage == 0 ? 0 : Stage.of(journal.home.stage).minutes * 60L;
    }

    private static long pay(Journal journal, long now, long most) {
        Home home = journal.home;
        // A clock that was set back pays nothing instead of taking something away.
        long seconds = home.seen == 0 ? 0 : Math.clamp(now - home.seen, 0, most);
        home.seen = now;
        long thousandths = home.rest + seconds * rate(home);
        home.rest = (int) (thousandths % 1000);
        long shells = thousandths / 1000;
        journal.purse = journal.purse.plus(shells);
        return shells;
    }

    /** Puts a fish of the net into the aquarium; false if there is no room or no such fish. */
    static boolean put(Journal journal, Catch fish) {
        return journal.home.fish.size() < journal.home.room()
                && journal.net.remove(fish)
                && journal.home.fish.add(fish.ordered(false));
    }

    /** Puts a fish back into the net; false if the net is full or there is no such fish. */
    static boolean take(Journal journal, Catch fish) {
        if (journal.full() || !journal.home.fish.remove(fish)) {
            return false;
        }
        journal.net.add(current(journal, fish));
        return true;
    }

    /** Fills the aquarium with the fish that earn most, from it and from the net; the others go to the net. */
    static boolean best(Journal journal) {
        List<Catch> tank = journal.home.fish;
        List<Catch> all = new ArrayList<>(tank);
        all.addAll(journal.net);
        all.sort(DEAREST);
        List<Catch> best = List.copyOf(all.subList(0, Math.min(journal.home.room(), all.size())));
        // Two fish can be alike in everything, so it matters which one it is.
        Set<Catch> chosen = Collections.newSetFromMap(new IdentityHashMap<>());
        chosen.addAll(best);
        List<Catch> out = tank.stream().filter(fish -> !chosen.contains(fish)).toList();
        boolean better = !out.isEmpty() || best.size() > tank.size();
        journal.net.removeIf(chosen::contains);
        tank.clear();
        best.forEach(fish -> tank.add(fish.ordered(false)));
        out.forEach(fish -> journal.net.add(current(journal, fish)));
        return better;
    }

    /** While a fish was in the aquarium a heavier one of its kind may have been caught: then it is the best no more. */
    private static Catch current(Journal journal, Catch fish) {
        boolean beaten = fish.best()
                && journal.net.stream()
                        .anyMatch(other -> other.best() && other.species().equals(fish.species()));
        return beaten ? fish.beaten() : fish;
    }

    /** Buys the next stage of the house. */
    static Shop.Answer build(Journal journal) {
        Optional<Stage> next = journal.home.next();
        if (next.isEmpty()) {
            return Shop.Answer.NOT_SOLD;
        }
        Optional<Purse> left = journal.purse.minus(next.get().price);
        if (left.isEmpty()) {
            return Shop.Answer.POOR;
        }
        journal.purse = left.get();
        journal.home.stage++;
        journal.home.told = Math.max(journal.home.told, journal.home.stage);
        return Shop.Answer.DONE;
    }

    /** The stage the player can pay since a moment ago and was not told about. */
    static Optional<Stage> news(Journal journal) {
        Optional<Stage> next = journal.home
                .next()
                .filter(stage -> stage.number() > journal.home.told && journal.purse.shells() >= stage.price);
        next.ifPresent(stage -> journal.home.told = stage.number());
        return next;
    }
}
