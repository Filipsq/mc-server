package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/**
 * How long the {@link Klaser} takes: a player who catches as many fish as the one of {@link GrowthSim}, sees the islands at
 * the same pace and afterwards fishes where most is missing, which is what a collector does. Every second event is
 * visited; there one bite in four is a guest.
 */
final class KlaserSim {

    /** Fish an hour with all the walking, selling and sailing, as {@link GrowthSim} catches them. */
    private static final int AN_HOUR = 170;

    /** Minutes at which a usual player comes to the islands. */
    private static final int[] COMES = {0, 11, 85, 200, 400};

    /** Fish caught during the eight minutes of an event, and the way there and back. */
    private static final int AT_EVENT = 25;

    /** The luck of rod, bait and skills that grows with the game. */
    private static final Map<Integer, Rod> RODS =
            Map.of(0, Rod.BAMBUSOWA, 1, Rod.PORTOWA, 2, Rod.KORALOWA, 3, Rod.LODOWA, 4, Rod.MAGMOWA);

    private KlaserSim() {}

    /** Hours at which every step was reached, infinite for those that were not. */
    static double[] run(long seed, int hours) {
        Random random = new Random(seed);
        Journal journal = new Journal();
        journal.tasks = Tasks.First.values().length;
        double[] when = new double[Klaser.Step.values().length];
        Arrays.fill(when, Double.POSITIVE_INFINITY);
        for (int fish = 0; fish < hours * AN_HOUR; fish++) {
            double minute = fish * 60.0 / AN_HOUR;
            int far = 0;
            while (far + 1 < COMES.length && COMES[far + 1] <= minute) {
                far++;
            }
            journal.sights.add(Island.values()[far].id());
            journal.rods.add(RODS.get(far));
            journal.rod = RODS.get(far);
            // Every event of an hour; the player goes to the first of them.
            boolean event = far > 0 && fish % AN_HOUR < AT_EVENT;
            if (event && random.nextInt(4) == 0) {
                Occasion occasion = Occasion.values()[fish / AN_HOUR % Occasion.values().length];
                List<Species> guests = Species.of(occasion);
                int roll = random.nextInt(100);
                catches(journal, Island.PORT, guests.get(roll < 65 ? 0 : roll < 92 ? 1 : 2), random);
            } else {
                Island at = minute < 420 ? Island.values()[far] : poorest(journal);
                Rarity rarity = journal.bite(at, random);
                List<Species> alike = Species.of(at, rarity);
                catches(journal, at, alike.get(random.nextInt(alike.size())), random);
            }
            for (int step = 0; step < journal.klaser.steps; step++) {
                when[step] = Math.min(when[step], (fish + 1.0) / AN_HOUR);
            }
        }
        return when;
    }

    private static Island poorest(Journal journal) {
        Island poorest = Island.PORT;
        for (Island island : Island.values()) {
            if (journal.album.count(Page.of(island)) < journal.album.count(Page.of(poorest))) {
                poorest = island;
            }
        }
        return poorest;
    }

    private static void catches(Journal journal, Island at, Species species, Random random) {
        Fish fish = Fish.of(species, Mutation.roll(random), random);
        journal.land(at, journal.klaser.helps(fish, journal.album, random));
        journal.net.clear();
        journal.klaser.news();
        Tasks.settle(journal);
    }

    /** The middle of many players for every step, in hours. */
    static double[] middle(int players, int hours) {
        List<double[]> runs = new ArrayList<>();
        for (int i = 0; i < players; i++) {
            runs.add(run(i, hours));
        }
        double[] middle = new double[Klaser.Step.values().length];
        for (int step = 0; step < middle.length; step++) {
            int at = step;
            middle[step] = runs.stream().mapToDouble(run -> run[at]).sorted().toArray()[players / 2];
        }
        return middle;
    }

    static String table(double[] middle) {
        StringBuilder out = new StringBuilder("== klaser: po ilu godzinach gry (środek)\n");
        for (Klaser.Step step : Klaser.Step.values()) {
            out.append(String.format(Locale.ROOT, "%4d wersji | %7.1f%n", step.versions, middle[step.ordinal()]));
        }
        return out.toString();
    }
}
