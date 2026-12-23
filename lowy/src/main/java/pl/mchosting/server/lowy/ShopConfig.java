package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * The mcoin shop of Łowcy Okazów as read from {@code skrzynki.yml}: crates (opened with keys) with
 * reward weights,
 * how long boosts last and prices of the extras for shots and of the classes. Built from the file's values by path, with
 * {@code /} between keys (reward ids have dots in them: {@code mnoznik-pieniedzy-x1.5}).
 *
 * @param crates crates in the order of the file
 * @param extraPrices mcoin price of every {@link ShotExtra}
 * @param classPrices mcoin prices of the levels of a {@link HunterClass}, the first level first
 * @param forgePrices mcoin prices of the forge of shine (the machine in the tunnel)
 * @param problems mistakes found in the file, for the server log; broken entries are skipped
 */
record ShopConfig(
        List<Crate> crates,
        Map<ShotExtra, Long> extraPrices,
        List<Long> classPrices,
        Forge.Prices forgePrices,
        List<String> problems) {

    static final String CRATES = "skrzynki";
    static final String BOOST_MINUTES = "czas-mnoznika-minuty";
    static final String EXTRAS = "dodatki";
    static final String CLASSES = "klasy";
    static final String FORGE = "kuznia";
    static final long DEFAULT_BOOST_MINUTES = 10;
    /** Version key of the file; older files are replaced by the default one. */
    static final String VERSION = "wersja";

    static final int CURRENT_VERSION = 2;

    ShopConfig {
        crates = List.copyOf(crates);
        extraPrices = Map.copyOf(extraPrices);
        classPrices = List.copyOf(classPrices);
        problems = List.copyOf(problems);
    }

    Optional<Crate> crate(String id) {
        return crates.stream().filter(crate -> crate.id().equals(id)).findFirst();
    }

    /**
     * Reads the shop from the file's values. {@code values} has every leaf value of the file under
     * its path, for example {@code skrzynki/drewniana/nagrody/pieniadze-100k -> 500}.
     */
    static ShopConfig parse(Map<String, Object> values) {
        List<String> problems = new ArrayList<>();
        long boostMinutes = number(values.get(BOOST_MINUTES), DEFAULT_BOOST_MINUTES);
        if (boostMinutes <= 0) {
            problems.add(BOOST_MINUTES + " musi być większe od 0, biorę " + DEFAULT_BOOST_MINUTES);
            boostMinutes = DEFAULT_BOOST_MINUTES;
        }
        long boostSeconds = boostMinutes * 60;

        Map<String, CrateDraft> drafts = new LinkedHashMap<>();
        Map<ShotExtra, Long> extras = new EnumMap<>(ShotExtra.class);
        for (ShotExtra extra : ShotExtra.values()) {
            extras.put(extra, price(values, EXTRAS, extra.id(), extra.price(), problems));
        }
        List<Long> classes = new ArrayList<>();
        for (int level = 1; level <= HunterClass.MAX_LEVEL; level++) {
            classes.add(price(values, CLASSES, "poziom-" + level, HunterClass.PRICES.get(level - 1), problems));
        }
        Forge.Prices forge = new Forge.Prices(
                price(values, FORGE, "do-zlotego", Forge.Prices.DEFAULT.toGold(), problems),
                price(values, FORGE, "do-szmaragdowego", Forge.Prices.DEFAULT.toEmerald(), problems),
                price(values, FORGE, "wyzej", Forge.Prices.DEFAULT.above(), problems));
        for (Map.Entry<String, Object> value : values.entrySet()) {
            String[] path = value.getKey().split("/");
            if (path.length >= 3 && path[0].equals(CRATES)) {
                CrateDraft draft = drafts.computeIfAbsent(path[1], CrateDraft::new);
                draft.read(path, value.getValue(), boostSeconds, problems);
            }
        }

        List<Crate> crates = new ArrayList<>();
        for (CrateDraft draft : drafts.values()) {
            draft.build(problems).ifPresent(crates::add);
        }
        return new ShopConfig(crates, extras, classes, forge, problems);
    }

    /** A price of one of the newer sections; a file from before it has none and gets the default. */
    private static long price(
            Map<String, Object> values, String section, String key, long fallback, List<String> problems) {
        Object value = values.get(section + "/" + key);
        if (value == null) {
            return fallback;
        }
        long price = number(value, -1);
        if (price < 0) {
            problems.add("zła cena " + section + "/" + key + ", biorę " + fallback);
            return fallback;
        }
        return price;
    }

    private static final class CrateDraft {

        private final String id;
        private String name;
        private String icon = "CHEST";
        private long price = -1;
        private long keyDropOdds;
        private final List<Crate.Entry> rewards = new ArrayList<>();

        CrateDraft(String id) {
            this.id = id.toLowerCase(Locale.ROOT);
            this.name = id;
        }

        void read(String[] path, Object value, long boostSeconds, List<String> problems) {
            switch (path[2]) {
                case "nazwa" -> name = String.valueOf(value);
                case "ikona" -> icon = String.valueOf(value).trim().toUpperCase(Locale.ROOT);
                case "cena-klucza-mcoin" -> price = number(value, -1);
                case "klucz-za-zlapanie-1-na" -> keyDropOdds = Math.max(0, number(value, 0));
                case "nagrody" -> {
                    if (path.length != 4) {
                        problems.add("skrzynka " + id + ": zła nagroda " + String.join("/", path));
                        return;
                    }
                    Optional<CrateReward> reward = CrateReward.parse(path[3], boostSeconds);
                    long weight = number(value, -1);
                    if (reward.isEmpty()) {
                        problems.add("skrzynka " + id + ": nieznana nagroda " + path[3]);
                    } else if (weight <= 0) {
                        problems.add("skrzynka " + id + ": waga " + path[3] + " musi być liczbą większą od 0");
                    } else {
                        rewards.add(new Crate.Entry(reward.get(), weight));
                    }
                }
                default -> problems.add("skrzynka " + id + ": nieznane pole " + path[2]);
            }
        }

        Optional<Crate> build(List<String> problems) {
            if (price < 0) {
                problems.add("skrzynka " + id + ": brak cena-klucza-mcoin, pomijam ją");
                return Optional.empty();
            }
            if (rewards.isEmpty()) {
                problems.add("skrzynka " + id + ": brak nagród, pomijam ją");
                return Optional.empty();
            }
            return Optional.of(new Crate(id, name, icon, price, keyDropOdds, rewards));
        }
    }

    private static long number(Object value, long fallback) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        if (value == null) {
            return fallback;
        }
        try {
            return Long.parseLong(value.toString().trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
