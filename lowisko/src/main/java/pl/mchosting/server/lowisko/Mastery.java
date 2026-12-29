package pl.mchosting.server.lowisko;

import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * What a player has done with every rod. Each has three trials in the waters of its island: some fish, some of the best ones and
 * what it is made for. Who has done them masters the rod: it gets a star and shells once, and can be covered with gold for many
 * more. Gold is only for the eyes and can be taken off again.
 */
final class Mastery {

    /** Fish of the first trial. */
    static final int FISH = 40;

    /** Fish of the second trial, epic or better. */
    static final int EPICS = 2;

    /** Gold costs so many times what the rod cost. */
    static final int GOLD = 10;

    /** Gold for a rod that was given and not sold. */
    static final long GIFT = 3_000_000;

    /** For the last trial, in percent of {@link Track#prize} of its island: half of a gold medal. */
    static final int PAYS = 50;

    static final String TITLE = "Mistrz Wędek";

    /** What counts for the third trial. */
    enum Kind {
        IDEALNE,
        RZADKIE,
        CENNE,
        EPICKIE,
        MUTACJE,
        WIDMOWE,
        PARY,
        SKRZYNIE,
        CIEZKIE,
        OLBRZYMY
    }

    /** The third trial of a rod. */
    record Trial(Kind kind, int need, String words) {

        private int counts(Knack.Bite bite, boolean perfect) {
            if (kind == Kind.SKRZYNIE) {
                return bite.chest() > 0 ? 1 : 0;
            }
            if (bite.sunken()) {
                return 0;
            }
            return switch (kind) {
                case IDEALNE -> perfect ? 1 : 0;
                case PARY -> bite.second().isPresent() ? 1 : 0;
                case OLBRZYMY -> 0;
                default -> fits(bite.fish()) + bite.second().map(this::fits).orElse(0);
            };
        }

        private int fits(Fish fish) {
            Rarity rarity = fish.species().rarity;
            boolean fits = switch (kind) {
                case RZADKIE -> rarity.compareTo(Rarity.RZADKA) >= 0;
                case CENNE -> rarity.compareTo(Rarity.BARDZO_RZADKA) >= 0;
                case EPICKIE -> rarity.compareTo(Rarity.EPICKA) >= 0;
                case MUTACJE -> fish.mutation().isPresent();
                case WIDMOWE -> fish.mutation().equals(Optional.of(Mutation.WIDMOWA));
                case CIEZKIE -> Weight.of(Prices.share(fish)).compareTo(Weight.WIELKA) >= 0;
                default -> false;
            };
            return fits ? 1 : 0;
        }
    }

    /** One of the three lines a player reads. */
    record Line(String words, int done, int need) {

        boolean full() {
            return done >= need;
        }
    }

    /**
     * Something was finished with a rod just now.
     *
     * @param line the last trial that was finished
     * @param mastered whether it was the last one of this rod
     * @param shells given for that; 0 if they were given before
     * @param all whether every rod is mastered now
     */
    record Step(Rod rod, Line line, boolean mastered, long shells, boolean all) {}

    private static final class Score {
        int fish;
        int epics;
        int own;

        /** The shells were given. */
        boolean paid;

        /** The gold is bought. */
        boolean gold;

        /** The owner wants to see the rod as it was before. */
        boolean plain;
    }

    private final Map<Rod, Score> scores = new EnumMap<>(Rod.class);

    /** The stick and the first rod are only for the beginning. */
    static boolean counts(Rod rod) {
        return rod != Rod.PATYK && rod != Rod.BAMBUSOWA;
    }

    static List<Rod> rods() {
        return Arrays.stream(Rod.values()).filter(Mastery::counts).toList();
    }

    static Trial trial(Rod rod) {
        return switch (rod) {
            case PATYK, BAMBUSOWA -> throw new IllegalArgumentException(rod.label);
            case PORTOWA -> new Trial(Kind.IDEALNE, 3, "Idealne hole");
            case LATARNIKA -> new Trial(Kind.IDEALNE, 5, "Idealne hole");
            case SZCZESCIARZA -> new Trial(Kind.RZADKIE, 10, "Rzadkie albo lepsze");
            case KORALOWA -> new Trial(Kind.MUTACJE, 8, "Ryby z mutacją");
            case PODWOJNA -> new Trial(Kind.PARY, 10, "Dwie ryby naraz");
            case PERLOWA -> new Trial(Kind.IDEALNE, 5, "Perły z idealnych holi");
            case LODOWA -> new Trial(Kind.IDEALNE, 5, "Idealne hole");
            case WIELORYBNIKA -> new Trial(Kind.OLBRZYMY, 1, "Wielka ryba, na dowolnych wodach");
            case MAGNETYCZNA -> new Trial(Kind.SKRZYNIE, 6, "Skrzynie z dna");
            case MAGMOWA -> new Trial(Kind.CIEZKIE, 6, "Usmażone ryby: Wielkie i cięższe");
            case OBSYDIANOWA -> new Trial(Kind.CENNE, 6, "Bardzo rzadkie albo lepsze");
            case BURZOWA -> new Trial(Kind.IDEALNE, 6, "Idealne hole");
            case WIDMOWA -> new Trial(Kind.WIDMOWE, 2, "Widmowe ryby");
            case SYRENIA -> new Trial(Kind.IDEALNE, 6, "Idealne hole");
            case TROJZAB -> new Trial(Kind.IDEALNE, 8, "Idealne hole");
            case TYTANA -> new Trial(Kind.CIEZKIE, 10, "Ryby Wielkie i cięższe");
            case LEWIATANA -> new Trial(Kind.CENNE, 15, "Bardzo rzadkie albo lepsze");
            case TECZOWA -> new Trial(Kind.MUTACJE, 20, "Ryby z mutacją");
        };
    }

    /** Whether fish paid like those of this island count: a rod that was given works everywhere. */
    static boolean home(Rod rod, Island waters) {
        return rod.price == 0 || rod.island == waters;
    }

    /** Where the trials count, for the player. */
    static String where(Rod rod) {
        return rod.price == 0 ? "Na morzu przy każdej wyspie." : "Na morzu: " + rod.island.label + ".";
    }

    /** A rod that was given counts everywhere and is as hard as those of the last island, whatever its colour is. */
    static long pays(Rod rod) {
        return Track.of(rod.price == 0 ? Island.MIASTO : rod.island).prize * PAYS / 100;
    }

    static long price(Rod rod) {
        return rod.price == 0 ? GIFT : rod.price * GOLD;
    }

    private Score score(Rod rod) {
        return scores.getOrDefault(rod, new Score());
    }

    /** The three lines for the window of rods, none for a rod without trials. */
    List<Line> lines(Rod rod) {
        if (!counts(rod)) {
            return List.of();
        }
        Score score = score(rod);
        Trial trial = trial(rod);
        return List.of(
                new Line("Złowione ryby", score.fish, FISH),
                new Line("Epickie albo lepsze", score.epics, EPICS),
                new Line(trial.words, score.own, trial.need));
    }

    boolean mastered(Rod rod) {
        return counts(rod) && lines(rod).stream().allMatch(Line::full);
    }

    int mastered() {
        return (int) rods().stream().filter(this::mastered).count();
    }

    boolean complete() {
        return mastered() == rods().size();
    }

    /** The gold is bought, whether it is shown or not. */
    boolean gilded(Rod rod) {
        return score(rod).gold;
    }

    /** Everybody sees this rod in gold. */
    boolean shines(Rod rod) {
        return score(rod).gold && !score(rod).plain;
    }

    /** Everything done with a rod and its gold on at once, to see what it looks like. */
    void finish(Rod rod) {
        if (counts(rod)) {
            Score score = scores.computeIfAbsent(rod, key -> new Score());
            score.fish = FISH;
            score.epics = EPICS;
            score.own = trial(rod).need;
            score.paid = true;
            score.gold = true;
            score.plain = false;
        }
    }

    /** Takes the gold off or puts it on again. */
    void turn(Rod rod) {
        if (gilded(rod)) {
            score(rod).plain = !score(rod).plain;
        }
    }

    /**
     * Whatever hung on the line is out of the water.
     *
     * @param sea away from the shore; near it nothing counts
     */
    static Optional<Step> landed(Journal journal, Knack.Bite bite, boolean sea, boolean perfect) {
        Rod rod = journal.rod;
        if (!sea || !counts(rod) || !home(rod, bite.market())) {
            return Optional.empty();
        }
        int fish = bite.sunken() ? 0 : bite.second().isPresent() ? 2 : 1;
        int epics = bite.sunken()
                ? 0
                : epic(bite.fish()) + bite.second().map(Mastery::epic).orElse(0);
        return journal.mastery.count(journal, rod, fish, epics, trial(rod).counts(bite, perfect));
    }

    private static int epic(Fish fish) {
        return fish.species().rarity.compareTo(Rarity.EPICKA) >= 0 ? 1 : 0;
    }

    /** One of the big fish is tired out. */
    static Optional<Step> tired(Journal journal) {
        Rod rod = journal.rod;
        return counts(rod) && trial(rod).kind == Kind.OLBRZYMY
                ? journal.mastery.count(journal, rod, 0, 0, 1)
                : Optional.empty();
    }

    private Optional<Step> count(Journal journal, Rod rod, int fish, int epics, int own) {
        if (mastered(rod) || fish + epics + own == 0) {
            return Optional.empty();
        }
        List<Line> before = lines(rod);
        Score score = scores.computeIfAbsent(rod, key -> new Score());
        score.fish = Math.min(FISH, score.fish + fish);
        score.epics = Math.min(EPICS, score.epics + epics);
        score.own = Math.min(trial(rod).need, score.own + own);
        List<Line> fresh = new ArrayList<>();
        List<Line> now = lines(rod);
        for (int i = 0; i < now.size(); i++) {
            if (now.get(i).full() && !before.get(i).full()) {
                fresh.add(now.get(i));
            }
        }
        if (fresh.isEmpty()) {
            return Optional.empty();
        }
        boolean mastered = mastered(rod);
        long shells = mastered && !score.paid ? pays(rod) : 0;
        if (shells > 0) {
            score.paid = true;
            journal.purse = journal.purse.plus(shells);
        }
        return Optional.of(new Step(rod, fresh.getLast(), mastered, shells, mastered && complete()));
    }

    /** Covers a rod with gold; it shines at once. */
    static Shop.Answer gild(Journal journal, Rod rod) {
        Mastery mastery = journal.mastery;
        if (mastery.gilded(rod)) {
            return Shop.Answer.OWNED;
        }
        if (!journal.rods.contains(rod) || !mastery.mastered(rod)) {
            return Shop.Answer.NOT_SOLD;
        }
        Optional<Purse> left = journal.purse.minus(price(rod));
        if (left.isEmpty()) {
            return Shop.Answer.POOR;
        }
        journal.purse = left.get();
        mastery.scores.get(rod).gold = true;
        return Shop.Answer.DONE;
    }

    JsonObject write() {
        JsonObject out = new JsonObject();
        scores.forEach((rod, score) -> {
            JsonObject one = new JsonObject();
            one.addProperty("fish", score.fish);
            one.addProperty("epics", score.epics);
            one.addProperty("own", score.own);
            one.addProperty("paid", score.paid);
            one.addProperty("gold", score.gold);
            one.addProperty("plain", score.plain);
            out.add(rod.id(), one);
        });
        return out;
    }

    /** What is damaged begins anew, but the shells for it count as given. */
    static Mastery read(Journal.Parts journal) {
        Mastery mastery = new Mastery();
        int before = journal.repaired;
        Journal.Parts parts = new Journal.Parts(journal.object("mastery"));
        boolean lost = journal.repaired > before;
        for (Rod rod : rods()) {
            if (!parts.in.has(rod.id()) && !lost) {
                continue;
            }
            int damaged = parts.repaired;
            Journal.Parts one = new Journal.Parts(parts.object(rod.id()));
            Score score = new Score();
            score.fish = (int) one.whole("fish", 0, FISH, 0);
            score.epics = (int) one.whole("epics", 0, EPICS, 0);
            score.own = (int) one.whole("own", 0, trial(rod).need, 0);
            boolean paid = one.in.has("paid") && one.flag("paid");
            score.gold = one.in.has("gold") && one.flag("gold");
            score.plain = one.in.has("plain") && one.flag("plain");
            score.paid = paid || lost || one.repaired > 0 || parts.repaired > damaged;
            parts.repaired += one.repaired;
            mastery.scores.put(rod, score);
        }
        journal.repaired += parts.repaired;
        return mastery;
    }
}
