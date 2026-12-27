package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.random.RandomGenerator;

/**
 * Where a new treasure map leads, what it costs and what lies in the chest. Shells follow the farthest island the player
 * knows, not the one where they dig: so the old islands stay worth a visit. A chest is worth about seven minutes of
 * ordinary fishing.
 */
final class Loot {

    /** Shells in a chest in the port, give or take {@link #SPREAD} percent; more for who has been farther. */
    static final long CHEST = 900;

    private static final int SPREAD = 15;

    /** So much more when there is no relic left on the island. */
    private static final int EMPTY_ISLAND = 160;

    /** For a map that has no room any more. */
    static final long SPARE = 400;

    /** What the pirate wants for a map: about two and a half hunts of ten minutes. Maps from the sea are the good way. */
    static final long PRICE = 3_000;

    /** For all four relics of an island, and for all twenty. */
    static final long FOUR = 1_500;

    static final long ALL = 8_000;

    /** The title for all twenty; the board shows it on the open sea. */
    static final String TITLE = "Łowca Skarbów";

    /** Experience for a chest, and more for a relic. */
    static final int PRACTICE = 150;

    static final int RELIC_PRACTICE = 100;

    /** How often a relic is in the chest, in percent; after {@link #MERCY} chests without one it is there for sure. */
    static final int CHANCE = 60;

    static final int MERCY = 2;

    /**
     * What was in a chest.
     *
     * @param shells all of them, with those for a full set
     * @param four the island whose last relic this was
     */
    record Found(long shells, int practice, Optional<Relic> relic, Optional<Island> four, boolean all) {}

    private Loot() {}

    /** Shells of the port in the prices of the farthest island of the player. */
    static long worth(Journal journal, long shells) {
        return shells * journal.farthest().worth / 100;
    }

    /**
     * A new map for the player; empty if they hold as many as they can. It leads to an island they know, first of all to
     * those where relics are still missing.
     */
    static Optional<Spot> map(Journal journal, RandomGenerator random) {
        Hoard hoard = journal.hoard;
        if (hoard.full()) {
            return Optional.empty();
        }
        List<Island> known = Arrays.stream(Island.values())
                .filter(island -> island == Island.PORT || Voyage.knows(journal, island))
                .toList();
        List<Island> chances = new ArrayList<>();
        for (Island island : known) {
            Relic.of(island).stream()
                    .filter(relic -> !hoard.relics.contains(relic))
                    .forEach(relic -> chances.add(island));
        }
        List<Island> from = chances.isEmpty() ? known : chances;
        Island island = from.get(random.nextInt(from.size()));
        List<Spot> free = Spot.of(island).stream()
                .filter(spot -> !hoard.maps.contains(spot))
                .toList();
        Spot spot = free.get(random.nextInt(free.size()));
        hoard.maps.add(spot);
        return Optional.of(spot);
    }

    /** The player buys a map from the pirate. */
    static Shop.Answer buy(Journal journal, RandomGenerator random) {
        if (journal.hoard.full()) {
            return Shop.Answer.OWNED;
        }
        Optional<Purse> left = journal.purse.minus(worth(journal, PRICE));
        if (left.isEmpty()) {
            return Shop.Answer.POOR;
        }
        journal.purse = left.get();
        map(journal, random);
        return Shop.Answer.DONE;
    }

    /** The pirate ship is for everybody who has found all treasures. True if the player gets it now. */
    static boolean ship(Journal journal) {
        if (!journal.hoard.complete() || !journal.boats.add(Boat.PIRACKI)) {
            return false;
        }
        journal.boat = Boat.PIRACKI;
        return true;
    }

    /** The chest is out of the ground: gives what is in it and uses up the map. Empty if the player has no map of the spot. */
    static Optional<Found> dig(Journal journal, Spot spot, RandomGenerator random) {
        Hoard hoard = journal.hoard;
        if (!hoard.maps.remove(spot)) {
            return Optional.empty();
        }
        hoard.dug++;
        List<Relic> missing = Relic.of(spot.island()).stream()
                .filter(relic -> !hoard.relics.contains(relic))
                .toList();
        long shells = worth(journal, CHEST) * random.nextInt(100 - SPREAD, 101 + SPREAD) / 100;
        if (missing.isEmpty()) {
            shells = shells * EMPTY_ISLAND / 100;
            journal.purse = journal.purse.plus(shells);
            return Optional.of(new Found(shells, PRACTICE, Optional.empty(), Optional.empty(), false));
        }
        if (hoard.dry < MERCY && random.nextInt(100) >= CHANCE) {
            hoard.dry++;
            journal.purse = journal.purse.plus(shells);
            return Optional.of(new Found(shells, PRACTICE, Optional.empty(), Optional.empty(), false));
        }
        Relic relic = missing.get(random.nextInt(missing.size()));
        hoard.dry = 0;
        hoard.relics.add(relic);
        boolean four = hoard.complete(spot.island());
        shells += (four ? worth(journal, FOUR) : 0) + (hoard.complete() ? worth(journal, ALL) : 0);
        journal.purse = journal.purse.plus(shells);
        return Optional.of(new Found(
                shells,
                PRACTICE + RELIC_PRACTICE,
                Optional.of(relic),
                four ? Optional.of(spot.island()) : Optional.empty(),
                hoard.complete()));
    }
}
