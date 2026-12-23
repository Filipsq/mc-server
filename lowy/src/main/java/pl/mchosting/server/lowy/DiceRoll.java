package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

record DiceRoll(Specimen specimen, List<Pair> rounds) {
    record Pair(int left, int right) {
        boolean upgrade() {
            return left == 6 && right == 6;
        }
    }

    private record Option(Specimen mob, double weight) {}

    // Resolve before animation so a disconnect cannot reroll or lose a reward.
    static DiceRoll roll(Species species, double luck, SafariEvent event, RandomGenerator random) {
        return roll(species, luck, event, ZoneEvent.NOTHING, random);
    }

    /** The roll for an animal of a {@link ZoneEvent}, never worse than its prize. */
    static DiceRoll roll(
            Species species, double luck, SafariEvent event, ZoneEvent.Prize prize, RandomGenerator random) {
        var plain = new Specimen(species, prize.size(), prize.finish());
        Finish floor =
                event == null ? plain.finish() : event.reward(plain, random).finish();
        var options = new ArrayList<Option>();
        double[] mass = new double[Rarity.values().length];
        double remainingSize = 1;
        for (Size size : List.of(Size.values()).reversed()) {
            double ps = size == Size.ZWYKLY ? 1 : CatchRoll.chance(luck, size.odds());
            double remainingFinish = 1;
            for (Finish finish : List.of(Finish.values()).reversed()) {
                double pf = finish == Finish.ZWYKLY ? 1 : CatchRoll.chance(luck, finish.odds());
                double weight = remainingSize * ps * remainingFinish * pf;
                remainingFinish *= 1 - pf;
                if (weight <= 0) continue;
                var mob = new Specimen(
                        species, atLeast(plain.size(), size), finish.ordinal() < floor.ordinal() ? floor : finish);
                mass[mob.rarity().ordinal()] += weight;
                options.add(new Option(mob, weight));
            }
            remainingSize *= 1 - ps;
        }
        // Conditional survival to the next tier is the product of the two six chances.
        double[] tail = mass.clone();
        for (int i = tail.length - 2; i >= 0; i--) tail[i] += tail[i + 1];
        var rounds = new ArrayList<Pair>();
        int tier = 0;
        while (tier + 1 < tail.length) {
            double six = Math.sqrt(tail[tier + 1] / tail[tier]);
            Pair pair = new Pair(face(six, random), face(six, random));
            rounds.add(pair);
            if (!pair.upgrade()) break;
            tier++;
        }
        double pick = random.nextDouble() * mass[tier];
        Specimen last = null;
        for (Option option : options) {
            if (option.mob().rarity().ordinal() != tier) continue;
            last = option.mob();
            pick -= option.weight();
            if (pick <= 0) break;
        }
        return new DiceRoll(java.util.Objects.requireNonNull(last), List.copyOf(rounds));
    }

    private static Size atLeast(Size floor, Size size) {
        return size.compareTo(floor) < 0 ? floor : size;
    }

    private static int face(double six, RandomGenerator random) {
        return random.nextDouble() < six ? 6 : 1 + random.nextInt(5);
    }
}
