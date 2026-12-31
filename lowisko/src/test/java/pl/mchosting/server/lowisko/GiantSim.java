package pl.mchosting.server.lowisko;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Somebody with a pair of hands from {@link TussleSim} and a big fish on the line, from the first round to the last. */
final class GiantSim {

    /** So long somebody looks away. */
    private static final int AWAY = 14;

    /** What somebody fights with. */
    record Kit(String label, Rod rod, Lure lure, int winch, int grip, int line, int yank) {

        Journal journal() {
            Journal journal = new Journal();
            journal.rod = rod;
            journal.rods.add(rod);
            journal.lure = lure;
            journal.upgrades.put(Upgrade.WYCIAGARKA, winch);
            journal.skills.putAll(Map.of(Skill.CHWYT, grip, Skill.ZYLKA, line, Skill.SZARPNIECIE, yank));
            journal.upgrades.values().removeIf(level -> level == 0);
            journal.skills.values().removeIf(level -> level == 0);
            return journal;
        }
    }

    /** What one has on the way through the game: the stick, the first rod, and then the best one of every island. */
    static final List<Kit> KITS = List.of(
            new Kit("Patyk", Rod.PATYK, Lure.CHLEB, 0, 0, 0, 0),
            new Kit("Bambusowa", Rod.BAMBUSOWA, Lure.ROBAK, 0, 0, 0, 0),
            new Kit("Portowa", Rod.PORTOWA, Lure.ROBAK, 0, 1, 0, 0),
            new Kit("Perłowa", Rod.PERLOWA, Lure.SER, 1, 1, 0, 0),
            new Kit("Lodowa", Rod.LODOWA, Lure.KREWETKA, 1, 2, 1, 0),
            new Kit("Burzowa", Rod.BURZOWA, Lure.KIELBASA, 3, 3, 2, 1),
            new Kit("Trójząb", Rod.TROJZAB, Lure.PACZEK, 3, 3, 3, 2));

    /**
     * How a fight went.
     *
     * @param ticks on the bar only, without the leaps between the rounds
     */
    record Fought(boolean won, int ticks) {}

    private GiantSim() {}

    static Fought fight(Giant giant, Journal journal, int might, TussleSim.Hands hands, Random random) {
        Bout bout = new Bout(giant);
        Bout.Score score = Bout.Score.GOES_ON;
        TussleSim.Eyes eyes = new TussleSim.Eyes(hands);
        int ticks = 0;
        for (boolean first = true; score == Bout.Score.GOES_ON; first = false) {
            Reel reel = new Reel(
                    giant.fight(bout.won(), might, journal.rod.power == Power.HARPUN),
                    FightLevel.SREDNI,
                    giant.grip(journal.grip(FightLevel.SREDNI), might),
                    first,
                    false,
                    journal.rod.power,
                    random);
            ticks += round(reel, hands, eyes, random);
            score = reel.state() == Reel.State.CAUGHT ? bout.win() : bout.lose();
        }
        return new Fought(score == Bout.Score.TIRED, ticks);
    }

    /** One round: the thumb does what the eyes have told it a while ago. */
    private static int round(Reel reel, TussleSim.Hands hands, TussleSim.Eyes eyes, Random random) {
        Deque<Boolean> thumb = new ArrayDeque<>();
        for (int i = 0; i < hands.late(); i++) {
            thumb.add(false);
        }
        double field = reel.field();
        int away = 0;
        int ticks = 0;
        for (; reel.state() == Reel.State.FIGHTING && ticks < 6000; ticks++) {
            double way = reel.field() - field;
            field = reel.field();
            if (away > 0) {
                away--;
            } else if (ticks % 20 == 0 && random.nextInt(100) < hands.away()) {
                away = AWAY;
            }
            boolean wants = eyes.fish(reel)
                    > reel.field() + reel.width() / 2 + way * hands.ahead() + random.nextGaussian() * hands.aims();
            thumb.add(away > 0 ? thumb.peekLast() : wants);
            reel.tick(thumb.remove());
            if (ticks > 30) {
                reel.yank();
            }
        }
        return ticks;
    }

    /** How often somebody wins, from 0 to 1, and how many seconds they hold the bar. */
    static double[] rates(Giant giant, Kit kit, int more, TussleSim.Hands hands, int runs) {
        Journal journal = kit.journal();
        int might = Might.of(journal) + more;
        int won = 0;
        long ticks = 0;
        for (int i = 0; i < runs; i++) {
            Random random = new Random(i * 7919L);
            Fought fought = fight(giant, journal, might, somebody(hands, random), random);
            won += fought.won ? 1 : 0;
            ticks += fought.ticks;
        }
        return new double[] {won / (double) runs, ticks / 20.0 / runs};
    }

    /** No two players are the same: the hands of every one are a little better or worse. */
    private static TussleSim.Hands somebody(TussleSim.Hands usual, Random random) {
        double worse = Math.exp(random.nextGaussian() * 0.2);
        return new TussleSim.Hands(
                Math.max(5, (int) Math.round(usual.late() * worse)),
                usual.aims() * worse,
                usual.ahead(),
                (int) (usual.away() * worse),
                usual.react(),
                usual.shaky(),
                usual.beat(),
                usual.wrong(),
                usual.dreams(),
                usual.reads());
    }

    /** Every big fish against everything one has on the way through the game. */
    static String table(int runs) {
        StringBuilder table = new StringBuilder();
        Map<String, TussleSim.Hands> all = Map.of(
                "zwykły gracz", TussleSim.USUAL, "gra słabo", TussleSim.CLUMSY, "gra świetnie", TussleSim.SKILLED);
        for (String who : List.of("gra słabo", "zwykły gracz", "gra świetnie")) {
            table.append(String.format("%n%-22s", who));
            KITS.forEach(kit -> table.append(String.format("%16s", kit.label + " " + Might.of(kit.journal()))));
            table.append('\n');
            for (Giant giant : Giant.values()) {
                table.append(String.format("%-18s %3d", giant.label, giant.needs));
                for (Kit kit : KITS) {
                    double[] rates = rates(giant, kit, 0, all.get(who), runs);
                    table.append(String.format("%9.0f%% %4.0f s", 100 * rates[0], rates[1]));
                }
                table.append('\n');
            }
        }
        table.append(String.format("%nLewiatan (%d): gra słabo, zwykły gracz, gra świetnie%n", Giant.LEWIATAN.needs));
        for (Kit kit : List.of(
                KITS.get(5),
                new Kit("Syrena", Rod.SYRENIA, Lure.KIELBASA, 3, 3, 2, 1),
                KITS.getLast(),
                new Kit("Trójząb+4", Rod.TROJZAB, Lure.PACZEK, 4, 3, 3, 2),
                new Kit("Tytana", Rod.TYTANA, Lure.PACZEK, 4, 3, 3, 2))) {
            for (int more : new int[] {0, 6, 15, 21, 27, 33}) {
                table.append(String.format("%-10s %3d", kit.label, Might.of(kit.journal()) + more));
                for (TussleSim.Hands hands : List.of(TussleSim.CLUMSY, TussleSim.USUAL, TussleSim.SKILLED)) {
                    double[] rates = rates(Giant.LEWIATAN, kit, more, hands, runs);
                    table.append(String.format("%9.0f%% %4.0f s", 100 * rates[0], rates[1]));
                }
                table.append('\n');
            }
        }
        return table.toString();
    }
}
