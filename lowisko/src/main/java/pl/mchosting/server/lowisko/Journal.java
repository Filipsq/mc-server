package pl.mchosting.server.lowisko;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.random.RandomGenerator;

/**
 * Everything the game remembers about one player: shells, rods, boats, the map, the album, the keepnet and the tasks. It is
 * saved as JSON with a version number. Reading never throws: a part that cannot be read starts anew and the rest is
 * kept, and what a newer version of the game wrote and this one does not know is written back untouched.
 */
final class Journal {

    static final int VERSION = 1;

    /** Fish the keepnet holds without {@link Upgrade#LADOWNIA}, and how many more with every level of it. */
    static final int NET = 250;

    static final int HOLD = 50;

    /** The most fish a net ever holds. Special ones are not sold to make room, so there can be more than fit. */
    static final int MOST = NET + HOLD * Upgrade.LADOWNIA.most();

    /**
     * A journal as it was read.
     *
     * @param repaired parts that could not be read and started anew
     * @param newer written by a newer version of the game
     * @param unreadable nothing could be read and the journal is a new one
     */
    record Read(Journal journal, int repaired, boolean newer, boolean unreadable) {

        /** True if the old text has to be put aside before this journal is saved over it. */
        boolean damaged() {
            return unreadable || repaired > 0;
        }
    }

    private static final Set<String> KNOWN = Set.of(
            "version",
            "shells",
            "rod",
            "rods",
            "boat",
            "boats",
            "upgrades",
            "chart",
            "charted",
            "sights",
            "giants",
            "scales",
            "album",
            "mutations",
            "net",
            "dry",
            "caught",
            "sold",
            "earned",
            "tasks",
            "orders",
            "paid",
            "oddities",
            "bait",
            "baitDay",
            "practice",
            "skills",
            "golden",
            "wishes",
            "horn",
            "lure",
            "feast",
            "klaser",
            "klaserPaid",
            "hoard",
            "home");

    Purse purse = Purse.EMPTY;

    /** The rod in the hand, always one of {@link #rods}. */
    Rod rod = Rod.PATYK;

    final Set<Rod> rods = EnumSet.of(Rod.PATYK);

    /** The boat the player sails, always one of {@link #boats}. */
    Boat boat = Boat.TRATWA;

    final Set<Boat> boats = EnumSet.of(Boat.TRATWA);

    /** Levels of what is fitted to the boat; none for level 0. See {@link #level}. */
    final Map<Upgrade, Integer> upgrades = new EnumMap<>(Upgrade.class);

    /** The uncovered squares of the map, by {@link Sea#cell}. */
    final BitSet chart = new BitSet(Sea.CELLS * Sea.CELLS);

    /** How many of {@link Voyage.Quarter} are paid. */
    int charted;

    /** The ids of the {@link Isle.Sight}s the player has found; also of some the game may not know any more. */
    final Set<String> sights = new LinkedHashSet<>();

    /** The heaviest of every kind of big fish the player has tired out, in kilograms. */
    final Map<Giant, Integer> giants = new EnumMap<>(Giant.class);

    /** Scales of Lewiatan. */
    int scales;

    final Album album = new Album();
    final List<Catch> net = new ArrayList<>();

    /** Fish caught on an island since the last mythic one. */
    final Map<Island, Integer> dry = new EnumMap<>(Island.class);

    /** Fish caught, fish sold and shells earned with them, ever. */
    int caught;

    int sold;
    long earned;

    /** How many of {@link Tasks.First} are done, and how many orders of the fisherman are paid. */
    int tasks;

    int orders;

    /** Rewards of the album that were given. */
    final Map<Page, Set<PageReward>> paid = new EnumMap<>(Page.class);

    /** Mutations whose first catch was rewarded. */
    final Set<Mutation> oddities = EnumSet.noneOf(Mutation.class);

    /** The island with the dearest fish among those the player has been to. */
    Island farthest() {
        return Arrays.stream(Island.values())
                .filter(island -> sights.contains(island.id()))
                .max(Comparator.comparingInt(island -> island.worth))
                .orElse(Island.PORT);
    }

    /** Casts with fresh bait that are left, and the day the last ones were given; see {@link Bait}. */
    int bait;

    long baitDay = -1;

    /** Experience, see {@link Practice}. */
    long practice;

    /** Steps learned in the tree of skills; none for what is not learned. See {@link #level(Skill)}. */
    final Map<Skill, Integer> skills = new EnumMap<>(Skill.class);

    /** Fish caught since the last golden one, and golden ones that still wait for a wish; see {@link Skill#RYBKA}. */
    int golden;

    int wishes;

    /** When the horn can be blown again, in seconds since 1970; see {@link Skill#ROG}. */
    long horn;

    /** What hangs on the hook. */
    Lure lure = Lure.CHLEB;

    /** What the player has caught at the event they were at last. */
    final Feast feast = new Feast();
    /** What was given for the versions of fish in the album. */
    Klaser klaser = new Klaser();

    /** Treasure maps and what was dug up. */
    Hoard hoard = new Hoard();

    /** The house with the aquarium. */
    Home home = new Home();

    private int version = VERSION;
    private JsonObject unknown = new JsonObject();

    int level(Upgrade upgrade) {
        return upgrades.getOrDefault(upgrade, 0);
    }

    int level(Skill skill) {
        return skills.getOrDefault(skill, 0);
    }

    boolean can(Skill skill) {
        return level(skill) > 0;
    }

    /** What the skill gives at the level the player has, 0 without it. */
    int value(Skill skill) {
        return skill.value(level(skill));
    }

    int luck() {
        return Luck.of(rod, lure, album.lucky(), bait > 0, value(Skill.HACZYK) + klaser.luck());
    }

    /** Ticks until the next bite, for this player with this rod. */
    int wait(int ticks) {
        return Math.max(1, rod.wait(ticks) * (100 - value(Skill.ZANETA)) * (100 - lure.speed) / 10_000);
    }

    /** The hand of this player in a fight. */
    Grip grip(FightLevel level) {
        return new Grip(
                rod.field(level.field) * (100 + value(Skill.CHWYT)) / 100,
                1 - value(Skill.ZYLKA) / 100.0,
                value(Skill.SZARPNIECIE) / 100.0);
    }

    /** The rarity of the fish that bites now on an island; uses up one fresh bait. */
    Rarity bite(Island island, RandomGenerator random) {
        Rarity rarity = Luck.roll(random, luck(), dry.getOrDefault(island, 0));
        bait = Math.max(0, bait - 1);
        return rarity;
    }

    /** Fish that fit into the net. */
    int room() {
        return NET + HOLD * level(Upgrade.LADOWNIA);
    }

    boolean full() {
        return net.size() >= room();
    }

    /**
     * A fish of this game is out of the water.
     *
     * @param market the island whose prices are paid for it; not always the one where it lives
     */
    Catch land(Island market, Fish fish) {
        Fish landed = rod.land(fish);
        return land(
                market,
                landed.species().page(),
                landed.species().id(),
                landed.species().rarity,
                landed.kilograms(),
                Prices.share(landed),
                landed.mutation());
    }

    /**
     * A fish is out of the water: it goes into the album and the net. If the net is full, an ordinary fish is sold at
     * once for its full price to make room.
     */
    Catch land(Island island, String species, Rarity rarity, double kilograms, int share, Optional<Mutation> mutation) {
        return land(island, Page.of(island), species, rarity, kilograms, share, mutation);
    }

    private Catch land(
            Island market,
            Page page,
            String species,
            Rarity rarity,
            double kilograms,
            int share,
            Optional<Mutation> mutation) {
        int grams = Math.clamp(Math.round(kilograms * 1000), 1, Integer.MAX_VALUE);
        Album.Note note = album.add(page, species, grams, mutation);
        if (note.version()) {
            klaser.found(this, species, rarity, Version.of(mutation));
        }
        if (note.best()) {
            // The record before this one is an ordinary fish again.
            net.replaceAll(old -> old.best() && old.species().equals(species)
                    ? new Catch(
                            old.species(),
                            old.island(),
                            old.rarity(),
                            old.grams(),
                            old.share(),
                            old.mutation(),
                            old.first(),
                            false)
                    : old);
        }
        Catch fish = new Catch(species, market, rarity, grams, share, mutation, note.first(), note.best());
        caught++;
        if (page.island != null) {
            dry.put(page.island, rarity == Rarity.MITYCZNA ? 0 : dry.getOrDefault(page.island, 0) + 1);
        }
        net.add(fish);
        if (net.size() > room()) {
            makeRoom();
        }
        return fish;
    }

    /** Sells the oldest ordinary fish. A special one goes only from a net with {@link #MOST} of them. */
    private void makeRoom() {
        for (int place = 0; place < net.size(); place++) {
            if (!net.get(place).kept()) {
                Shop.sell(this, place);
                return;
            }
        }
        if (net.size() > MOST) {
            Shop.sell(this, 0);
        }
    }

    String write() {
        JsonObject out = new JsonObject();
        unknown.entrySet().forEach(entry -> out.add(entry.getKey(), entry.getValue()));
        out.addProperty("version", version);
        out.addProperty("shells", purse.shells());
        out.addProperty("rod", id(rod));
        out.add("rods", ids(rods));
        out.addProperty("boat", id(boat));
        out.add("boats", ids(boats));
        JsonObject fitted = new JsonObject();
        upgrades.forEach((upgrade, level) -> fitted.addProperty(id(upgrade), level));
        out.add("upgrades", fitted);
        out.addProperty("chart", HexFormat.of().formatHex(chart.toByteArray()));
        out.addProperty("charted", charted);
        JsonArray found = new JsonArray();
        sights.forEach(found::add);
        out.add("sights", found);
        JsonObject heaviest = new JsonObject();
        giants.forEach((giant, kilograms) -> heaviest.addProperty(id(giant), kilograms));
        out.add("giants", heaviest);
        out.addProperty("scales", scales);
        JsonObject pages = new JsonObject();
        for (Page page : Page.values()) {
            JsonObject species = new JsonObject();
            album.page(page).forEach(species::addProperty);
            pages.add(id(page), species);
        }
        out.add("album", pages);
        out.add("mutations", ids(album.mutations()));
        JsonArray fishes = new JsonArray();
        for (Catch fish : net) {
            fishes.add(written(fish));
        }
        out.add("net", fishes);
        JsonObject since = new JsonObject();
        dry.forEach((island, count) -> since.addProperty(id(island), count));
        out.add("dry", since);
        out.addProperty("caught", caught);
        out.addProperty("sold", sold);
        out.addProperty("earned", earned);
        out.addProperty("tasks", tasks);
        out.addProperty("orders", orders);
        JsonObject given = new JsonObject();
        paid.forEach((page, rewards) -> given.add(id(page), ids(rewards)));
        out.add("paid", given);
        out.add("oddities", ids(oddities));
        out.addProperty("bait", bait);
        out.addProperty("baitDay", baitDay);
        out.addProperty("practice", practice);
        JsonObject learned = new JsonObject();
        skills.forEach((skill, level) -> learned.addProperty(id(skill), level));
        out.add("skills", learned);
        out.addProperty("golden", golden);
        out.addProperty("wishes", wishes);
        out.addProperty("horn", horn);
        out.addProperty("lure", id(lure));
        out.add("feast", feast.write());
        out.add("klaser", Klaser.write(album));
        out.add("klaserPaid", klaser.write());
        out.add("hoard", hoard.write());
        out.add("home", home.write());
        return out.toString();
    }

    /** A fish as it is saved; {@link Parts#fish} reads it. */
    static JsonObject written(Catch fish) {
        JsonObject one = new JsonObject();
        one.addProperty("species", fish.species());
        one.addProperty("island", id(fish.island()));
        one.addProperty("rarity", id(fish.rarity()));
        one.addProperty("grams", fish.grams());
        one.addProperty("share", fish.share());
        fish.mutation().ifPresent(kind -> one.addProperty("mutation", id(kind)));
        one.addProperty("first", fish.first());
        one.addProperty("best", fish.best());
        return one;
    }

    static Read read(String json) {
        JsonObject in;
        try {
            JsonElement parsed = JsonParser.parseString(json);
            if (!parsed.isJsonObject()) {
                return new Read(new Journal(), 0, false, true);
            }
            in = parsed.getAsJsonObject();
        } catch (JsonParseException | IllegalStateException e) {
            return new Read(new Journal(), 0, false, true);
        }
        Journal journal = new Journal();
        Parts parts = new Parts(in);
        journal.version = (int) Math.max(VERSION, parts.whole("version", 1, Integer.MAX_VALUE, VERSION));
        journal.purse = new Purse(parts.whole("shells", 0, Purse.MOST, 0));
        journal.rods.addAll(parts.all("rods", Rod.class));
        journal.boats.addAll(parts.all("boats", Boat.class));
        journal.boat = parts.one("boat", Boat.class)
                .filter(journal.boats::contains)
                .orElseGet(() ->
                        journal.boats.stream().max(Comparator.naturalOrder()).orElse(Boat.TRATWA));
        Parts fitted = new Parts(parts.object("upgrades"));
        for (Upgrade upgrade : Upgrade.values()) {
            int level = (int) fitted.whole(id(upgrade), 0, upgrade.most(), 0);
            if (level > 0) {
                journal.upgrades.put(upgrade, level);
            }
        }
        journal.chart.or(parts.squares("chart", Sea.CELLS * Sea.CELLS));
        journal.charted = (int) parts.whole("charted", 0, Voyage.Quarter.values().length, 0);
        for (JsonElement sight : parts.list("sights")) {
            if (sight.isJsonPrimitive()) {
                journal.sights.add(sight.getAsString());
            } else {
                parts.repaired++;
            }
        }
        Parts heaviest = new Parts(parts.object("giants"));
        for (Giant giant : Giant.values()) {
            int kilograms = (int) heaviest.whole(id(giant), 0, Integer.MAX_VALUE, 0);
            if (kilograms > 0) {
                journal.giants.put(giant, kilograms);
            }
        }
        journal.scales = (int) parts.whole("scales", 0, Integer.MAX_VALUE, 0);
        parts.repaired += fitted.repaired + heaviest.repaired;
        journal.rod = parts.one("rod", Rod.class)
                .filter(journal.rods::contains)
                .orElseGet(() ->
                        journal.rods.stream().max(Comparator.naturalOrder()).orElse(Rod.PATYK));
        Parts since = new Parts(parts.object("dry"));
        Parts given = new Parts(parts.object("paid"));
        for (Page page : Page.values()) {
            for (Map.Entry<String, JsonElement> fish :
                    parts.inside("album", id(page)).entrySet()) {
                journal.album.restore(
                        page, fish.getKey(), (int) parts.number(fish.getValue(), 0, Integer.MAX_VALUE, 1));
            }
            if (page.island != null && since.in.has(id(page))) {
                journal.dry.put(page.island, (int) since.whole(id(page), 0, Luck.PITY, 0));
            }
            journal.paid.put(page, EnumSet.noneOf(PageReward.class));
            journal.paid.get(page).addAll(given.all(id(page), PageReward.class));
        }
        parts.repaired += since.repaired + given.repaired;
        parts.all("mutations", Mutation.class).forEach(journal.album::restore);
        for (JsonElement one : parts.list("net")) {
            Optional<Catch> fish = journal.net.size() < MOST ? parts.fish(one) : Optional.empty();
            fish.ifPresent(journal.net::add);
            if (fish.isEmpty()) {
                parts.repaired++;
            }
        }
        journal.caught = (int) parts.whole("caught", 0, Integer.MAX_VALUE, 0);
        journal.sold = (int) parts.whole("sold", 0, Integer.MAX_VALUE, 0);
        journal.earned = parts.whole("earned", 0, Long.MAX_VALUE, 0);
        journal.tasks = (int) parts.whole("tasks", 0, Tasks.First.values().length, 0);
        journal.orders = (int) parts.whole("orders", 0, Integer.MAX_VALUE, 0);
        journal.oddities.addAll(parts.all("oddities", Mutation.class));
        journal.bait = (int) parts.whole("bait", 0, Bait.MOST, 0);
        journal.baitDay = parts.whole("baitDay", -1, Long.MAX_VALUE, -1);
        journal.practice = parts.whole("practice", 0, Practice.MOST, Practice.before(journal));
        Parts learned = new Parts(parts.object("skills"));
        for (Skill skill : Skill.values()) {
            int level = (int) learned.whole(id(skill), 0, skill.most(), 0);
            if (level > 0) {
                journal.skills.put(skill, level);
            }
        }
        parts.repaired += learned.repaired;
        journal.golden = (int) parts.whole("golden", 0, Integer.MAX_VALUE, 0);
        journal.wishes = (int) parts.whole("wishes", 0, Integer.MAX_VALUE, 0);
        journal.horn = parts.whole("horn", 0, Long.MAX_VALUE, 0);
        journal.lure = parts.one("lure", Lure.class).orElse(Lure.CHLEB);
        Parts feast = new Parts(parts.object("feast"));
        journal.feast.read(feast);
        Parts versions = new Parts(parts.object("klaser"));
        Parts rewarded = new Parts(parts.object("klaserPaid"));
        journal.klaser = Klaser.read(journal, versions, rewarded);
        parts.repaired += versions.repaired + rewarded.repaired;
        Parts hoard = new Parts(parts.object("hoard"));
        journal.hoard = Hoard.read(hoard);
        Parts home = new Parts(parts.object("home"));
        journal.home = Home.read(home);
        parts.repaired += feast.repaired + hoard.repaired + home.repaired;
        for (Map.Entry<String, JsonElement> other : in.entrySet()) {
            if (!KNOWN.contains(other.getKey())) {
                journal.unknown.add(other.getKey(), other.getValue());
            }
        }
        if (parts.repaired > 0) {
            // A damaged file must never pay a reward twice: what would be due now counts as given.
            Purse before = journal.purse;
            Tasks.settle(journal);
            journal.purse = before;
        }
        return new Read(journal, parts.repaired, journal.version > VERSION, false);
    }

    private static String id(Enum<?> value) {
        return value.name().toLowerCase(Locale.ROOT);
    }

    private static JsonArray ids(Set<? extends Enum<?>> values) {
        JsonArray out = new JsonArray();
        values.forEach(value -> out.add(id(value)));
        return out;
    }

    /** Reads the parts of a saved journal one by one and counts those that were missing their shape. */
    static final class Parts {

        final JsonObject in;

        /** Raise it for every piece that could not be read. */
        int repaired;

        Parts(JsonObject in) {
            this.in = in;
        }

        long whole(String key, long least, long most, long otherwise) {
            return in.has(key) ? number(in.get(key), least, most, otherwise) : otherwise;
        }

        long number(JsonElement element, long least, long most, long otherwise) {
            try {
                if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()) {
                    long value = element.getAsBigDecimal().toBigInteger().longValueExact();
                    if (value >= least && value <= most) {
                        return value;
                    }
                }
            } catch (ArithmeticException | NumberFormatException e) {
                // Counted below like every other part that is not a number in its range.
            }
            repaired++;
            return otherwise;
        }

        BitSet squares(String key, int most) {
            if (!in.has(key)) {
                return new BitSet();
            }
            try {
                BitSet squares =
                        BitSet.valueOf(HexFormat.of().parseHex(in.get(key).getAsString()));
                if (squares.length() <= most) {
                    return squares;
                }
            } catch (IllegalArgumentException | IllegalStateException | UnsupportedOperationException e) {
                // Counted below like every other part that is not what it should be.
            }
            repaired++;
            return new BitSet();
        }

        JsonObject object(String key) {
            if (!in.has(key)) {
                return new JsonObject();
            }
            if (in.get(key).isJsonObject()) {
                return in.getAsJsonObject(key);
            }
            repaired++;
            return new JsonObject();
        }

        JsonObject inside(String key, String inner) {
            Parts outer = new Parts(object(key));
            JsonObject found = outer.object(inner);
            repaired += outer.repaired;
            return found;
        }

        JsonArray list(String key) {
            if (!in.has(key)) {
                return new JsonArray();
            }
            if (in.get(key).isJsonArray()) {
                return in.getAsJsonArray(key);
            }
            repaired++;
            return new JsonArray();
        }

        <E extends Enum<E>> Optional<E> one(String key, Class<E> type) {
            return in.has(key) ? named(in.get(key), type) : Optional.empty();
        }

        <E extends Enum<E>> List<E> all(String key, Class<E> type) {
            List<E> found = new ArrayList<>();
            for (JsonElement element : list(key)) {
                named(element, type).ifPresent(found::add);
            }
            return found;
        }

        <E extends Enum<E>> Optional<E> named(JsonElement element, Class<E> type) {
            if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
                for (E value : type.getEnumConstants()) {
                    if (id(value).equals(element.getAsString())) {
                        return Optional.of(value);
                    }
                }
            }
            repaired++;
            return Optional.empty();
        }

        /** A fish of the net, or empty if its price can no longer be told. */
        Optional<Catch> fish(JsonElement element) {
            if (!element.isJsonObject()) {
                return Optional.empty();
            }
            Parts fish = new Parts(element.getAsJsonObject());
            Optional<Island> island = fish.one("island", Island.class);
            Optional<Rarity> rarity = fish.one("rarity", Rarity.class);
            JsonElement species = fish.in.get("species");
            Optional<Mutation> mutation = fish.one("mutation", Mutation.class);
            int grams = (int) fish.whole("grams", 1, Integer.MAX_VALUE, 1);
            int share = (int) fish.whole("share", 0, 1000, 0);
            boolean first = fish.flag("first");
            boolean best = fish.flag("best");
            if (island.isEmpty() || rarity.isEmpty() || species == null || fish.repaired > 0) {
                return Optional.empty();
            }
            return Optional.of(new Catch(
                    species.isJsonPrimitive() ? species.getAsString() : "",
                    island.get(),
                    rarity.get(),
                    grams,
                    share,
                    mutation,
                    first,
                    best));
        }

        boolean flag(String key) {
            JsonElement element = in.get(key);
            if (element != null
                    && element.isJsonPrimitive()
                    && element.getAsJsonPrimitive().isBoolean()) {
                return element.getAsBoolean();
            }
            repaired++;
            return false;
        }
    }
}
