package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Somebody who plays like {@link GrowthSim.Run} and has a house: puts the best fish into the aquarium and buys the next stage
 * when that does not keep the next boat waiting. Shows when each stage is paid and how much the fish help.
 */
final class HomeSim {

    /** A stage is bought at once if it costs at most this part of the next boat. */
    private static final int PART = 3;

    final GrowthSim.Run run;

    /** When every stage was bought, in minutes; shorter than all of them if the time was up. */
    final List<Double> stages = new ArrayList<>();

    /** Of every half hour: shells of the fish in the aquarium, those of everything else, and the stage at its end. */
    final List<long[]> halves = new ArrayList<>();

    HomeSim(long seed, GrowthSim.Hands hands, int hours) {
        run = new GrowthSim.Run(seed, hands, true);
        Journal journal = run.journal;
        // Without the lessons, whose first house is a present.
        journal.schooling.course().finish();
        long fishes = 0;
        for (int minute = 1; minute <= 60 * hours; minute++) {
            run.play((long) minute * GrowthSim.MINUTE);
            Aquarium.best(journal);
            fishes += Aquarium.earn(journal, 60L * minute);
            while (wanted(journal) && Aquarium.build(journal) == Shop.Answer.DONE) {
                stages.add((double) minute);
            }
            if (minute % 30 == 0) {
                int half = minute / 30;
                long before = half < 2 ? 0 : run.halves.get(half - 2);
                halves.add(new long[] {fishes, run.halves.get(half - 1) - before, journal.home.stage});
                fishes = 0;
            }
        }
    }

    private static boolean wanted(Journal journal) {
        long price = journal.home.next().map(stage -> stage.price).orElse(Long.MAX_VALUE);
        return List.of(Boat.LODZ, Boat.KUTER, Boat.PAROWIEC, Boat.FREGATA).stream()
                .filter(boat -> !journal.boats.contains(boat))
                .findFirst()
                .map(boat -> price <= boat.price / PART)
                .orElse(true);
    }

    static List<HomeSim> runs(int count, GrowthSim.Hands hands, int hours) {
        List<HomeSim> runs = new ArrayList<>();
        for (int seed = 0; seed < count; seed++) {
            runs.add(new HomeSim(seed, hands, hours));
        }
        return runs;
    }

    /** Minutes after which half of the players have a stage; infinite if they never do. */
    static double paid(List<HomeSim> runs, int stage) {
        double[] sorted = runs.stream()
                .mapToDouble(run -> run.stages.size() < stage ? Double.POSITIVE_INFINITY : run.stages.get(stage - 1))
                .sorted()
                .toArray();
        return sorted[sorted.length / 2];
    }

    /** What the fish bring in a half hour, in percent of everything else. */
    static double share(List<HomeSim> runs, int half) {
        long fishes = runs.stream().mapToLong(run -> run.halves.get(half)[0]).sum();
        long others = runs.stream().mapToLong(run -> run.halves.get(half)[1]).sum();
        return 100.0 * fishes / Math.max(1, others);
    }

    static String table(GrowthSim.Hands hands, int count, int hours) {
        List<HomeSim> runs = runs(count, hands, hours);
        StringBuilder out =
                new StringBuilder(String.format("== %s, %d prób, %d godzin%n", hands.label(), count, hours));
        for (Stage stage : Stage.values()) {
            out.append(String.format(
                    Locale.ROOT, "%-32s %9d  po %5.1f h%n", stage.label, stage.price, paid(runs, stage.number()) / 60));
        }
        for (int half = 0; half < hours * 2; half++) {
            int at = half;
            out.append(String.format(
                    Locale.ROOT,
                    "po %4.1f h: etap %4.1f, rybki %6.0f na minutę, reszta %6.0f, to %4.0f%%%n",
                    (half + 1) / 2.0,
                    runs.stream()
                            .mapToLong(run -> run.halves.get(at)[2])
                            .average()
                            .orElse(0),
                    runs.stream()
                                    .mapToLong(run -> run.halves.get(at)[0])
                                    .average()
                                    .orElse(0)
                            / 30,
                    runs.stream()
                                    .mapToLong(run -> run.halves.get(at)[1])
                                    .average()
                                    .orElse(0)
                            / 30,
                    share(runs, half)));
        }
        return out.append(String.format("%n")).toString();
    }
}
