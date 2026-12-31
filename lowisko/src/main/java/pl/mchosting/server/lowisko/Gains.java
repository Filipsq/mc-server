package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

/**
 * How much better a {@link Stat} of a player is right now, and where that comes from: what the window of the statistics shows.
 * These are the numbers the game counts with, see GainsTest.
 *
 * @param total in the units of the statistic
 * @param sources what has a part in it: first what a player buys and learns, then what is on the boat, then the crew
 */
record Gains(Stat stat, int total, List<Source> sources) {

    /** @param value in the units of the statistic as well */
    record Source(String label, int value) {}

    static Gains of(Journal journal, Stat stat) {
        List<Source> from = new ArrayList<>(learned(journal, stat));
        for (Trophies.Hung one : journal.trophies.hung(journal.boat)) {
            from.add(new Source(one.trophy().label, one.trophy().gives(stat, one.grade())));
        }
        for (Animal animal : journal.companions.aboard(journal.boat)) {
            from.add(new Source(animal.label, animal.gives(stat)));
        }
        from.addAll(journal.perks.sources(stat, journal.mates));
        from.removeIf(source -> source.value == 0);
        int total = switch (stat) {
            case SZCZESCIE -> journal.luck();
            // Everything shortens only what the things before it have left.
            case BRANIE -> 100 - Math.round(journal.wait(10_000) / 100f);
            default -> from.stream().mapToInt(Source::value).sum();
        };
        return new Gains(stat, total, List.copyOf(from));
    }

    /** What has a part in it without any trophy or animal. */
    private static List<Source> learned(Journal journal, Stat stat) {
        Rod rod = journal.rod;
        return switch (stat) {
            case PREDKOSC -> List.of(of(journal, Upgrade.NAPED, Upgrade.FASTER), of(journal, Skill.WIATR));
            case ZWROTNOSC -> List.of(of(journal, Upgrade.NAPED, Upgrade.NIMBLER));
            case MIEJSCE -> List.of(of(journal, Upgrade.LADOWNIA, Upgrade.ROOMIER));
            case BRANIE ->
                List.of(
                        new Source(rod.label, rod.speed),
                        new Source(journal.lure.label, journal.lure.speed),
                        of(journal, Skill.ZANETA));
            case SZCZESCIE ->
                List.of(
                        new Source(rod.label, rod.luck),
                        new Source(journal.lure.label, journal.lure.luck),
                        of(journal, Skill.HACZYK),
                        new Source("Pełne strony albumu", Luck.PAGE * journal.album.lucky()),
                        new Source("Klaser", journal.klaser.luck()),
                        new Source("Prezent od rybaka", journal.bait > 0 ? Luck.BAIT : 0));
            case ODMIANY -> List.of(power(rod, Power.KORAL, 100));
            case WAGA ->
                List.of(new Source(journal.lure.label, journal.lure.heft), power(rod, Power.HARPUN, Knack.WHALER));
            case PARY ->
                List.of(power(rod, Power.DWA_HACZYKI, 100 / Knack.TWINS), power(rod, Power.SPIEW, 100 / Knack.SISTER));
            case SKRZYNIE -> {
                int every = journal.value(Skill.SKARBY);
                yield List.of(
                        power(rod, Power.MAGNES, 1000 / Knack.CHEST),
                        new Source(Skill.SKARBY.label, every == 0 ? 0 : Math.round(1000f / every)));
            }
            case CENA -> List.of(of(journal, Upgrade.LADOWNIA, Shop.ICE), of(journal, Skill.TARGOWANIE));
            case SILA ->
                List.of(
                        new Source(rod.label, rod.might),
                        new Source(journal.lure.label, journal.lure.might),
                        of(journal, Upgrade.WYCIAGARKA, Upgrade.STRONGER));
            case ZYLKA -> List.of(of(journal, Skill.ZYLKA));
            case ZALOGA, DOSWIADCZENIE -> List.of();
        };
    }

    private static Source of(Journal journal, Upgrade upgrade, int each) {
        return new Source(upgrade.label, each * journal.level(upgrade));
    }

    private static Source of(Journal journal, Skill skill) {
        return new Source(skill.label, journal.value(skill));
    }

    private static Source power(Rod rod, Power power, int value) {
        return new Source(rod.label, rod.power == power ? value : 0);
    }

    /** Whether the total is not simply all sources together. */
    boolean bent() {
        return total != sources.stream().mapToInt(Source::value).sum();
    }

    /**
     * What would make it better and is not on the boat now: what the crew has bought and nobody is there for, trophies and
     * animals, whether the player has them or not.
     */
    static List<String> more(Journal journal, Stat stat) {
        List<Trophy> hung = journal.trophies.hung(journal.boat).stream()
                .map(Trophies.Hung::trophy)
                .toList();
        List<Animal> aboard = journal.companions.aboard(journal.boat);
        return Stream.of(
                        journal.perks.sleeping(stat, journal.mates).stream(),
                        Arrays.stream(Trophy.values())
                                .filter(one -> one.gives(stat, Grade.ZWYKLE) > 0 && !hung.contains(one))
                                .map(one -> one.label),
                        Arrays.stream(Animal.values())
                                .filter(one -> one.gives(stat) > 0 && !aboard.contains(one))
                                .map(one -> one.label))
                .flatMap(all -> all)
                .toList();
    }
}
