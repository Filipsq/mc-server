package pl.mchosting.server.lowisko;

import java.util.List;
import java.util.Optional;
import java.util.Random;

/**
 * Compares what a player of {@link GrowthSim} earns in the eight minutes of an event with what the same player earns in the
 * same time in the waters where they normally fish. Bites are those of {@link Feast} and {@link Knack}, fights those of
 * {@link Reel}.
 */
final class FeastSim {

    /** Ticks in which a big fish comes, bites, leaps after every round and lies there for the picture. */
    private static final int GIANT_COMES = 150;

    private static final int GIANT_LEAP = 45;
    private static final int GIANT_POSES = 190;

    /** Ticks until the next of the three passes near enough to see the float, with a boat that waits for it. */
    private static final int GIANT_PASSES = 160;

    /** Percent of casts that fall into the light of a star. */
    static final int LIT = 55;

    private FeastSim() {}

    /** A player who fishes at an island with the rods and the skills one has when one gets there. */
    static Journal player(Island island, Rod rod) {
        Journal journal = new Journal();
        for (Island each : Island.values()) {
            if (each.compareTo(island) <= 0) journal.sights.add(each.id());
        }
        journal.rod = rod;
        // The first picture of every kind was taken long ago.
        for (Giant giant : Giant.values()) journal.giants.put(giant, giant.lightest);
        journal.lure = Lure.values()[island.ordinal()];
        journal.boat = Boat.LODZ;
        journal.caught = 100;
        Random random = new Random(3);
        journal.practice = Practice.begins(6 + 6 * island.ordinal());
        while (Skills.points(journal) > 0) {
            List<Skill> open = List.of(Skill.values()).stream()
                    .filter(skill -> Skills.open(journal, skill) && !Skills.full(journal, skill))
                    .toList();
            Skills.learn(journal, open.get(random.nextInt(open.size())));
        }
        return journal;
    }

    /**
     * Shells for eight minutes.
     *
     * @param occasion null for ordinary fishing
     */
    static double shells(Journal journal, GrowthSim.Hands hands, Occasion occasion, int runs) {
        Random random = new Random(11);
        Knack knack = new Knack();
        double all = 0;
        for (int run = 0; run < runs; run++) {
            double tick = 0;
            while (tick < Almanac.STAYS * 20) {
                if (occasion == Occasion.WIR && random.nextInt(100) < 65) {
                    // Near the whirlpool most floats are seen by one of the three before a fish bites.
                    Giant giant = Feast.around(List.of(journal.farthest())).get(random.nextInt(3));
                    double[] done = giant(giant, journal, hands, random);
                    tick += done[0];
                    all += done[1] > 0 ? Feast.pays(giant, journal) : 0;
                    continue;
                }
                boolean lit = occasion == Occasion.GWIAZDY && random.nextInt(100) < LIT;
                Knack.Bite bite = occasion == null
                        ? knack.bite(journal.farthest(), journal, random)
                        : Feast.bite(occasion, lit, journal.farthest(), journal, knack, random);
                Rarity rarity = bite.fish().species().rarity;
                int wait = journal.wait(random.nextInt(60, 161));
                tick += 24 + (occasion == null ? wait : Feast.wait(occasion, lit, wait)) + 8;
                double fight = GrowthSim.fight(
                                rarity, journal.grip(FightLevel.SREDNI), random.nextInt(100) < hands.quick(), random)
                        * hands.fight();
                if (random.nextInt(100) < hands.lost()) {
                    tick += fight * 0.7 + 30;
                    continue;
                }
                tick += fight + 50;
                if (bite.chest() > 0) {
                    all += bite.chest();
                    continue;
                }
                all += paid(bite.fish(), bite.market(), journal, knack, random.nextInt(100) < hands.perfect());
                Optional<Fish> second = bite.second();
                if (second.isPresent()) all += paid(second.get(), bite.market(), journal, knack, false);
            }
        }
        return all / runs * (100 - hands.idle()) / 100;
    }

    private static double paid(Fish fish, Island market, Journal journal, Knack knack, boolean perfect) {
        Fish landed = journal.rod.land(fish);
        Catch note =
                new Catch("x", market, fish.species().rarity, 1, Prices.share(landed), landed.mutation(), false, false);
        return Shop.pays(journal, note)
                + knack.caught(journal.rod.power, note, perfect).shells();
    }

    /** Ticks for one big fish and whether it was tired out. */
    private static double[] giant(Giant giant, Journal journal, GrowthSim.Hands hands, Random random) {
        Bout bout = new Bout(giant);
        double ticks = GIANT_PASSES + GIANT_COMES;
        while (true) {
            Reel reel = new Reel(
                    giant.fight(bout.won(), giant.tires(journal)),
                    FightLevel.SREDNI,
                    journal.grip(FightLevel.SREDNI),
                    false,
                    false,
                    Power.BRAK,
                    random);
            ticks += GrowthSim.fight(reel, random) * hands.fight();
            Bout.Score score = random.nextInt(100) < hands.lost() * 2 ? bout.lose() : bout.win();
            if (score == Bout.Score.AWAY) return new double[] {ticks, 0};
            if (score == Bout.Score.TIRED) return new double[] {ticks + GIANT_POSES, 1};
            ticks += GIANT_LEAP;
        }
    }

    /** How many times more an event brings; the middle of all rods that are sold at the island. */
    static double times(Island island, Occasion occasion) {
        return rods(island).stream()
                .mapToDouble(rod -> {
                    Journal journal = player(island, rod);
                    return shells(journal, GrowthSim.USUAL, occasion, 40) / shells(journal, GrowthSim.USUAL, null, 60);
                })
                .average()
                .orElseThrow();
    }

    private static List<Rod> rods(Island island) {
        return List.of(Rod.values()).stream()
                .filter(rod -> rod.island == island && rod.price > 0)
                .toList();
    }

    static String table() {
        StringBuilder out =
                new StringBuilder("muszelki w 8 minut (zwykły gracz) i ile razy więcej na evencie; w świetle gwiazdy "
                        + LIT + "% rzutów\n");
        for (Island island : Island.values()) {
            for (Rod rod : rods(island)) {
                Journal journal = player(island, rod);
                double usual = shells(journal, GrowthSim.USUAL, null, 60);
                out.append(String.format("%-17s %-17s zwykle %8.0f", island.label, rod.label, usual));
                for (Occasion occasion : Occasion.values()) {
                    out.append(String.format(
                            "   %s %.2f", occasion.label, shells(journal, GrowthSim.USUAL, occasion, 40) / usual));
                }
                out.append('\n');
            }
        }
        return out.toString();
    }
}
