package pl.mchosting.server.lowisko;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.random.RandomGenerator;
import java.util.stream.Collectors;

/**
 * An animal that can sail with a player. Those of the islands turn up there every now and then and help a little; those of the
 * sea drift on a barrel or on something else that floats, hardly anybody ever meets one, and they help a lot. Every one wants a
 * fish first, see {@link Stray}. The models are made by resourcepack/lowisko_animals.py; the name in lower case is saved.
 */
enum Animal {
    KOTEK("Kotek", "Miauczy kotek", Island.PORT, new Boon(Stat.SZCZESCIE, 3)),
    PAPUGA("Papużka", "Skrzeczy papużka", Island.ZATOKA, new Boon(Stat.PREDKOSC, 2)),
    FOKA("Mała Foka", "Woła mała foka", Island.FIORD, new Boon(Stat.BRANIE, 2)),
    LISEK("Ognisty Lisek", "Szczeka ognisty lisek", Island.WULKAN, new Boon(Stat.CENA, 2)),
    KRUK("Kruk", "Kracze kruk", Island.MIASTO, new Boon(Stat.SKRZYNIE, 4)),
    WYDRA("Wydra", Island.ZATOKA, new Boon(Stat.BRANIE, 12), new Boon(Stat.PARY, 8)),
    KAPIBARA("Kapibara", Island.WULKAN, new Boon(Stat.DOSWIADCZENIE, 25), new Boon(Stat.ZALOGA, 5)),
    MIS("Miś Polarny", Island.FIORD, new Boon(Stat.SILA, 30), new Boon(Stat.WAGA, 25)),
    SZOP("Szop Pracz", Island.MIASTO, new Boon(Stat.CENA, 10), new Boon(Stat.SKRZYNIE, 12)),
    PELIKAN("Pelikan", null, new Boon(Stat.MIEJSCE, 40), new Boon(Stat.ZWROTNOSC, 25)),
    PIESEK("Piesek", Island.PORT, new Boon(Stat.SZCZESCIE, 15), new Boon(Stat.PREDKOSC, 10));

    /** What it makes better. */
    record Boon(Stat stat, int value) {}

    /** One in so many animals of the sea belongs to no waters and drifts anywhere. */
    private static final int ANYWHERE = 4;

    final String label;

    /** What one hears of it on its island; null for one of the sea. */
    final String call;

    /** The island where it turns up, or the one in whose waters it drifts; null for one that drifts anywhere. */
    final Island island;

    final List<Boon> boons;

    Animal(String label, Island waters, Boon... boons) {
        this(label, null, waters, boons);
    }

    Animal(String label, String call, Island island, Boon... boons) {
        this.label = label;
        this.call = call;
        this.island = island;
        this.boons = List.of(boons);
    }

    String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** One of the sea, which hardly anybody meets. */
    boolean rare() {
        return call == null;
    }

    static List<Animal> ofTheSea() {
        return Arrays.stream(values()).filter(Animal::rare).toList();
    }

    /** The one that turns up on an island. */
    static Animal of(Island island) {
        return Arrays.stream(values())
                .filter(one -> !one.rare() && one.island == island)
                .findFirst()
                .orElseThrow();
    }

    /** One that drifts in the waters of an island: mostly the one that belongs there. */
    static Animal drifting(Island waters, RandomGenerator random) {
        Island home = random.nextInt(ANYWHERE) == 0 ? null : waters;
        return ofTheSea().stream().filter(one -> one.island == home).findFirst().orElseThrow();
    }

    int gives(Stat stat) {
        return boons.stream()
                .filter(boon -> boon.stat == stat)
                .mapToInt(Boon::value)
                .sum();
    }

    /** What it does, one line for everything it makes better. */
    List<String> lines() {
        return boons.stream().map(boon -> boon.stat.line(boon.value)).toList();
    }

    /** All it does in one short line. */
    String brief() {
        return boons.stream().map(boon -> boon.stat.briefly(boon.value)).collect(Collectors.joining(", "));
    }

    /** Times the size of its model on a boat: those of the sea are something to look at. */
    float size() {
        return rare() ? 1 : 0.8f;
    }

    /** Times the patience of others, see {@link Poise}. */
    int calm() {
        return this == KAPIBARA ? 3 : 1;
    }

    /** The colour of its name. */
    int colour() {
        return rare() ? 0xFFC93C : island.colour;
    }

    static Optional<Animal> named(String id) {
        return Arrays.stream(values()).filter(one -> one.id().equals(id)).findFirst();
    }
}
