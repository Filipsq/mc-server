package pl.mchosting.server.lowisko;

import java.util.List;
import java.util.Optional;
import java.util.Random;

/**
 * What groundbait brings to a usual player and what it costs: the same player fishes at the same place for a long time, once
 * without it and once with a new circle as soon as the last one is gone. Bites are those of {@link Knack}, fights those of
 * {@link Reel}.
 */
final class GroundbaitSim {

    private static final GrowthSim.Hands HANDS = GrowthSim.USUAL;

    /** What a player throws with when they get to an island, in the order of the enum. */
    static final List<Thrower> TOOLS =
            List.of(Thrower.REKA, Thrower.PROCA, Thrower.RAKIETA, Thrower.LODKA, Thrower.LODKA);

    /**
     * Shells in a minute.
     *
     * @param without without groundbait
     * @param with with it, before it is paid
     * @param costs what it costs
     */
    record Rates(double without, double with, double costs) {

        /** What stays in the purse, in percent of what the player would earn without groundbait. */
        double gain() {
            return 100 * (with - costs - without) / without;
        }

        /** What it costs, in percent of what it brings. */
        double paid() {
            return 100 * costs / (with - without);
        }
    }

    private GroundbaitSim() {}

    /** The middle of all rods that are sold at an island. */
    static Rates rates(Island island, Groundbait kind, Thrower tool, int minutes) {
        double without = 0;
        double with = 0;
        double costs = 0;
        List<Rod> rods = FeastSim.rods(island);
        for (Rod rod : rods) {
            Journal journal = FeastSim.player(island, rod);
            without += play(journal, null, tool, minutes)[0];
            double[] fed = play(journal, kind, tool, minutes);
            with += fed[0];
            costs += fed[1];
        }
        return new Rates(without / rods.size(), with / rods.size(), costs / rods.size());
    }

    /** Shells earned and paid in a minute. */
    private static double[] play(Journal journal, Groundbait kind, Thrower tool, int minutes) {
        Random random = new Random(5);
        Knack knack = new Knack();
        Island island = journal.farthest();
        Grounds place = Grounds.of(journal.room() >= GrowthSim.ROOMY ? Reach.GLEBIA : Reach.MORZE);
        double sale = GrowthSim.sale(journal, GrowthSim.way(island, place.reach()));
        double tick = 0;
        double works = 0;
        double earned = 0;
        double costs = 0;
        int aboard = 0;
        while (tick < minutes * GrowthSim.MINUTE) {
            if (kind != null && tick >= works) {
                tick += GrowthSim.THROW + (tool == Thrower.LODKA ? GrowthSim.LITTLE_BOAT : 0);
                works = tick + tool.seconds * 20;
                costs += tool.portions * kind.price;
            }
            boolean fed = kind != null && random.nextInt(100) < GrowthSim.HITS[tool.ordinal()];
            Grounds here = fed ? place.with(kind) : place;
            Knack.Bite bite = knack.bite(island, here, journal, random);
            tick += 24 + here.wait(journal.wait(random.nextInt(60, 161))) + 8;
            double fight = GrowthSim.fight(
                            bite.fish().species().rarity,
                            journal.grip(FightLevel.SREDNI),
                            random.nextInt(100) < HANDS.quick(),
                            random)
                    * HANDS.fight();
            if (random.nextInt(100) < HANDS.lost()) {
                tick += fight * 0.7 + 30;
                continue;
            }
            tick += fight + 50;
            if (bite.chest() > 0) {
                earned += bite.chest();
                continue;
            }
            Optional<Fish> second = bite.second();
            earned += FeastSim.paid(bite.fish(), bite.market(), journal, knack, random.nextInt(100) < HANDS.perfect());
            if (second.isPresent()) {
                earned += FeastSim.paid(second.get(), bite.market(), journal, knack, false);
            }
            aboard += second.isPresent() ? 2 : 1;
            if (aboard >= journal.room()) {
                // The groundbait does not wait for anybody.
                tick += sale;
                aboard = 0;
            }
        }
        double played = tick / GrowthSim.MINUTE * (100 + HANDS.idle()) / 100;
        return new double[] {earned / played, costs / played};
    }

    static String table(int minutes) {
        StringBuilder out = new StringBuilder("ile zanęta daje na czysto (procent zarobku bez niej), "
                + "a w nawiasie jaka część zysku idzie na nią\n");
        for (Island island : Island.values()) {
            Thrower tool = TOOLS.get(island.ordinal());
            out.append(String.format("%-17s %-15s", island.label, tool.label));
            for (Groundbait kind : Groundbait.values()) {
                Rates rates = rates(island, kind, tool, minutes);
                out.append(String.format("  %s %+4.0f%% (%3.0f%%)", kind.id(), rates.gain(), rates.paid()));
            }
            out.append('\n');
        }
        for (Thrower tool : Thrower.values()) {
            out.append(String.format("%-15s", tool.label));
            for (Island island : Island.values()) {
                Rates rates = rates(island, Groundbait.values()[island.ordinal()], tool, minutes);
                out.append(String.format("  %s %+4.0f%%", island.label, rates.gain()));
            }
            out.append('\n');
        }
        return out.toString();
    }
}
