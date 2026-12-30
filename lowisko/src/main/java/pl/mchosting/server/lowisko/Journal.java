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
import java.util.UUID;
import java.util.random.RandomGenerator;

/**
 * Everything the game remembers about one player: shells, rods, boats, the map, the album, the fish they carry and the tasks. It is
 * saved as JSON with a version number. Reading never throws: a part that cannot be read starts anew and the rest is
 * kept, and what a newer version of the game wrote and this one does not know is written back untouched.
 */
final class Journal {

    /** Before 2 there was no {@link Bag}: a net held hundreds of fish, and there were three first tasks. */
    static final int VERSION = 2;

    private static final int OLD_SIDE = 32;

    private static int originalCell(int index) {
        return Sea.cell(-832 + index % OLD_SIDE * 32, -512 + index / OLD_SIDE * 32);
    }

    /** No file has more fish than this. Those from before version 2 may be far more than fit into a bag. */
    static final int MOST = 500;

    /**
     * A fish is out of the water.
     *
     * @param gone what swam away because there was no room for it: a cheaper one, or the new one itself
     */
    record Haul(Catch fish, Optional<Catch> gone) {

        /** The new one is not on board. */
        boolean lost() {
            return gone.filter(one -> one == fish).isPresent();
        }
    }

    /**
     * Somewhere on the sea, where a player has stopped to play.
     *
     * @param boat the own boat they were the captain of there
     * @param yaw where its bow looked
     */
    record Place(int x, int z, Optional<Boat> boat, int yaw) {

        /** On foot, or as a guest. */
        Place(int x, int z) {
            this(x, z, Optional.empty(), 0);
        }
    }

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
            "outerChart",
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
            "kinds",
            "hoard",
            "home",
            "bag",
            "groundbait",
            "paintwork",
            "offshore",
            "tussles",
            "chartHidden",
            "schooling",
            "left",
            "races",
            "tavern",
            "trophies",
            "animals",
            "trade",
            "mastery",
            "keel",
            "deck",
            "dues",
            "travels",
            "told");

    Purse purse = Purse.EMPTY;

    /** The rod in the hand, always one of {@link #rods}. */
    Rod rod = Rod.PATYK;

    final Set<Rod> rods = EnumSet.of(Rod.PATYK);

    /** The boat the player sails, always one of {@link #boats}. */
    Boat boat = Boat.TRATWA;

    final Set<Boat> boats = EnumSet.of(Boat.TRATWA);

    /** The paints of the player and the colours of the boats. */
    Paintwork paintwork = new Paintwork();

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

    /** What the player carries fish in. */
    Bag bag = Bag.TORBA;

    /** The fish the player has with them, in the bag and in the hold of the boat; see {@link #room()}. */
    final List<Catch> net = new ArrayList<>();

    /** Fish caught away from the islands, ever. */
    int offshore;

    /** Fights with the better fish that the player has won, see {@link Tussle}. */
    int tussles;

    /** The player does not want the small map in the other hand, see {@link Chart}. */
    boolean chartHidden;

    /** What the player can do already, and how far the tutorial is. */
    Schooling schooling = new Schooling();

    /** Groundbait and what it is thrown with. */
    Pantry pantry = new Pantry();

    /** Where the player went out of the game with fish on board; they come back to the pier next to it. */
    Optional<Place> left = Optional.empty();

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

    /** The races against the clock. */
    RaceLog races = new RaceLog();

    /** The dishes of the day and the stamps for them. */
    Tavern tavern = new Tavern();

    /** What was won against the big fish and the skulls from the bottom. */
    Trophies trophies = new Trophies();

    /** The animals. */
    Companions companions = new Companions();

    /** What came from other players today. */
    Allowance allowance = new Allowance();

    /** What was done with every rod, and which of them are golden. */
    Mastery mastery = new Mastery();

    /** Boats that are not ready yet. */
    Keel keel = new Keel();

    /** Who may do what on the boat of the player. */
    Rights rights = new Rights();

    /** What there is between the player and their {@link Crew}. */
    Dues dues = new Dues();

    /** Whether the bell goes everywhere, and what that was paid with; see {@link Travel}. */
    Optional<Travel.Paid> travels = Optional.empty();

    final Set<Hint> told = EnumSet.noneOf(Hint.class);

    /** What that crew has bought. Not saved: the file of the crew knows it, see {@link Crews}. */
    Perks perks = Perks.NONE;

    /** The flag of that crew. Not saved either. */
    Optional<Banner> banner = Optional.empty();

    /** How many of the crew sail together with the player right now, themselves included; 0 on land. Not saved. */
    int mates;

    /** Whether the black flag flies on their boat instead, see {@link Theft}. Not saved. */
    boolean black;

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

    /** What the trophies on the boat, the animals aboard and the crew give. */
    int value(Stat stat) {
        return value(stat, boat);
    }

    /** The same with another boat, which may have room for more of them. */
    int value(Stat stat, Boat one) {
        return trophies.value(stat, one) + companions.value(stat, one) + perks.gives(stat, mates);
    }

    /** Most luck that shanties can bring everybody in a boat to; trophies and animals alone may bring more. */
    private static final int LOUD = 50;

    /**
     * The luck of everybody in the boat of this player, see {@link Stat#ZALOGA}.
     *
     * @param people everybody in the boat
     * @param singers those of them who are of the crew of this player and do something, see {@link Perks#TOGETHER}
     */
    int cheer(int people, int singers) {
        int all = (trophies.value(Stat.ZALOGA, boat) + companions.value(Stat.ZALOGA, boat)) * people;
        return Math.max(all, Math.min(LOUD, all + perks.gives(Stat.ZALOGA, singers) * singers));
    }

    /** The luck of this player at every place; trophies and animals come on top of the most there is without them. */
    int luck() {
        return Luck.of(rod, lure, album.lucky(), bait > 0, value(Skill.HACZYK) + klaser.luck()) + value(Stat.SZCZESCIE);
    }

    /** Ticks until the next bite, for this player with this rod. */
    int wait(int ticks) {
        int waits = rod.wait(ticks) * (100 - value(Skill.ZANETA)) * (100 - lure.speed) / 10_000;
        return Math.max(1, waits * (100 - value(Stat.BRANIE)) / 100);
    }

    /** The hand of this player in a fight. */
    Grip grip(FightLevel level) {
        return new Grip(
                rod.field(level.field) * (100 + value(Skill.CHWYT)) / 100,
                1 - (value(Skill.ZYLKA) + value(Stat.ZYLKA)) / 100.0,
                value(Skill.SZARPNIECIE) / 100.0);
    }

    /** The rarity of the fish that bites now on the open sea around an island. */
    Rarity bite(Island island, RandomGenerator random) {
        return bite(island, Grounds.of(Reach.MORZE), random);
    }

    /** The rarity of the fish that bites now. Away from the shore it uses up one fresh bait. */
    Rarity bite(Island island, Grounds grounds, RandomGenerator random) {
        if (grounds.small()) {
            return Luck.small(random);
        }
        Rarity rarity = Luck.roll(random, luck() + grounds.luck(), dry.getOrDefault(island, 0));
        bait = Math.max(0, bait - 1);
        return rarity;
    }

    /** Fish that fit into the bag and into the hold of the boat together. */
    int room() {
        return bag.fish + hold(boat);
    }

    /** Fish that fit into the hold of a boat, with the ice this player has bought and what would hang on it. */
    int hold(Boat one) {
        return one.holds(level(Upgrade.LADOWNIA), value(Stat.MIEJSCE, one));
    }

    /** Fish that fit in if other animals sailed along; some of them make more room. */
    int room(Companions others) {
        return bag.fish
                + boat.holds(
                        level(Upgrade.LADOWNIA),
                        trophies.value(Stat.MIEJSCE, boat)
                                + others.value(Stat.MIEJSCE, boat)
                                + perks.gives(Stat.MIEJSCE, mates));
    }

    boolean full() {
        return net.size() >= room();
    }

    /** How fast a boat of this player is, in percent of one without anything. */
    int speed(Boat one) {
        return 100 + Upgrade.FASTER * level(Upgrade.NAPED) + value(Skill.WIATR) + value(Stat.PREDKOSC, one);
    }

    /** How quickly it turns, in percent as well. */
    int turning(Boat one) {
        return 100 + Upgrade.NIMBLER * level(Upgrade.NAPED) + value(Stat.ZWROTNOSC, one);
    }

    /**
     * A fish of this game is out of the water.
     *
     * @param market the island whose prices are paid for it; not always the one where it lives
     */
    Haul land(Island market, Fish fish) {
        return land(market, fish, Catch.PLAIN);
    }

    /** @param pays percent of its price, after a good fight */
    Haul land(Island market, Fish fish, int pays) {
        Fish landed = rod.land(fish);
        return land(
                market,
                landed.species().page(),
                landed.species().id(),
                landed.species().rarity,
                landed.kilograms(),
                Prices.share(landed),
                landed.mutation(),
                pays);
    }

    /**
     * A fish is out of the water: it goes into the album and to the others on board. Without room for it the cheapest of all
     * swims away again; one that somebody wants to keep only if there is no other.
     */
    Haul land(Island island, String species, Rarity rarity, double kilograms, int share, Optional<Mutation> mutation) {
        return land(island, Page.of(island), species, rarity, kilograms, share, mutation, Catch.PLAIN);
    }

    private Haul land(
            Island market,
            Page page,
            String species,
            Rarity rarity,
            double kilograms,
            int share,
            Optional<Mutation> mutation,
            int pays) {
        int grams = Math.clamp(Math.round(kilograms * 1000), 1, Integer.MAX_VALUE);
        Album.Note note = album.add(page, species, grams, mutation);
        if (note.version() && Page.KLASER.contains(page)) {
            klaser.found(this, species, rarity, Version.of(mutation));
        } else if (Page.KLASER.contains(page)) {
            klaser.again(species);
        }
        if (note.best()) {
            // The record before this one is an ordinary fish again.
            net.replaceAll(old -> old.best() && old.species().equals(species) ? old.beaten() : old);
        }
        Catch landed = new Catch(species, market, rarity, grams, share, mutation, note.first(), note.best()).paid(pays);
        boolean fed =
                Species.of(species).filter(kind -> companions.lacks(net, kind)).isPresent();
        Catch fish = fed ? companions.keep(landed) : landed.ordered(!landed.star() && Tavern.lacks(this, landed));
        caught++;
        if (page.island != null) {
            dry.put(page.island, rarity == Rarity.MITYCZNA ? 0 : dry.getOrDefault(page.island, 0) + 1);
        }
        boolean full = full();
        net.add(fish);
        return new Haul(fish, full ? Optional.of(net.remove(least())) : Optional.empty());
    }

    /** A fish from another player comes on board; it does not count as caught. */
    void welcome(Catch fish) {
        Catch given = fish.given();
        boolean fed = Species.of(given.species())
                .filter(kind -> companions.lacks(net, kind))
                .isPresent();
        net.add(fed ? companions.keep(given) : given.ordered(!given.star() && Tavern.lacks(this, given)));
    }

    /**
     * A fish from somebody who was not fast enough, see {@link Theft}. As with a caught one the cheapest of all swims away if there
     * is no room for it.
     */
    Haul plunder(Catch fish) {
        boolean full = full();
        welcome(fish);
        Catch came = net.getLast();
        return new Haul(came, full ? Optional.of(net.remove(least())) : Optional.empty());
    }

    /**
     * A fish that was away for a while is on board again. If a heavier one of its kind was caught meanwhile, it is the best no
     * more.
     */
    void back(Catch fish) {
        boolean beaten = fish.best()
                && net.stream()
                        .anyMatch(other -> other.best() && other.species().equals(fish.species()));
        net.add(beaten ? fish.beaten() : fish);
    }

    /** The place of the fish that is missed least. */
    private int least() {
        Comparator<Catch> dear = Comparator.comparing((Catch fish) -> fish.star())
                .thenComparing(fish -> fish.ordered())
                .thenComparingLong(Catch::value);
        int least = 0;
        for (int place = 1; place < net.size(); place++) {
            if (dear.compare(net.get(place), net.get(least)) < 0) {
                least = place;
            }
        }
        return least;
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
        // Keep the 32x32 chart readable by older servers. They preserve unknown keys on save.
        BitSet original = new BitSet();
        BitSet outer = (BitSet) chart.clone();
        for (int i = 0; i < OLD_SIDE * OLD_SIDE; i++) {
            int cell = originalCell(i);
            original.set(i, chart.get(cell));
            outer.clear(cell);
        }
        out.addProperty("chart", HexFormat.of().formatHex(original.toByteArray()));
        out.addProperty("outerChart", HexFormat.of().formatHex(outer.toByteArray()));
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
        out.add("kinds", klaser.counts());
        out.add("hoard", hoard.write());
        out.add("home", home.write());
        out.addProperty("bag", bag.id());
        out.add("groundbait", pantry.write());
        out.add("paintwork", paintwork.write());
        out.addProperty("offshore", offshore);
        out.addProperty("tussles", tussles);
        out.addProperty("chartHidden", chartHidden);
        out.add("schooling", schooling.write());
        out.add("races", races.write());
        out.add("tavern", tavern.write());
        out.add("trophies", trophies.write());
        out.add("animals", companions.write());
        out.add("trade", allowance.write());
        out.add("mastery", mastery.write());
        out.add("keel", keel.write());
        out.add("deck", rights.write());
        out.add("dues", dues.write());
        travels.ifPresent(paid -> out.addProperty("travels", id(paid)));
        out.add("told", ids(told));
        left.ifPresent(place -> {
            JsonObject at = new JsonObject();
            at.addProperty("x", place.x());
            at.addProperty("z", place.z());
            place.boat().ifPresent(boat -> {
                at.addProperty("boat", id(boat));
                at.addProperty("yaw", place.yaw());
            });
            out.add("left", at);
        });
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
        one.addProperty("star", fish.star());
        if (fish.ordered()) {
            one.addProperty("ordered", true);
        }
        if (fish.pays() != Catch.PLAIN) {
            one.addProperty("pays", fish.pays());
        }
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
        int written = (int) parts.whole("version", 1, Integer.MAX_VALUE, VERSION);
        journal.version = Math.max(VERSION, written);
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
        journal.chart.or(parts.squares("outerChart", Sea.CELLS * Sea.CELLS));
        BitSet original = parts.squares("chart", OLD_SIDE * OLD_SIDE);
        for (int i = 0; i < OLD_SIDE * OLD_SIDE; i++) {
            journal.chart.set(originalCell(i), original.get(i));
        }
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
        int tasks = (int) parts.whole("tasks", 0, Tasks.First.values().length, 0);
        journal.tasks = written < 2 && tasks == Tasks.BEFORE ? Tasks.First.values().length : tasks;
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
        Parts kinds = new Parts(parts.object("kinds"));
        journal.klaser.count(kinds);
        parts.repaired += versions.repaired + rewarded.repaired + kinds.repaired;
        Parts hoard = new Parts(parts.object("hoard"));
        journal.hoard = Hoard.read(hoard);
        Parts home = new Parts(parts.object("home"));
        journal.home = Home.read(home);
        journal.bag = parts.one("bag", Bag.class).orElse(Bag.TORBA);
        Parts pantry = new Parts(parts.object("groundbait"));
        journal.pantry = Pantry.read(pantry);
        if (!in.has("groundbait") && tasks == Tasks.BEFORE) {
            // Whoever had finished the first tasks before there was groundbait gets the first of it too.
            journal.pantry.add(Groundbait.OKRUSZKI, Tasks.GIFT);
        }
        Parts paintwork = new Parts(parts.object("paintwork"));
        journal.paintwork = Paintwork.read(paintwork);
        journal.offshore = (int) parts.whole("offshore", 0, Integer.MAX_VALUE, 0);
        journal.tussles = (int) parts.whole("tussles", 0, Integer.MAX_VALUE, 0);
        journal.chartHidden = in.has("chartHidden") && parts.flag("chartHidden");
        if (in.has("schooling")) {
            Parts schooling = new Parts(parts.object("schooling"));
            journal.schooling = Schooling.read(schooling);
            parts.repaired += schooling.repaired;
        } else {
            boolean played = journal.caught > 0 || journal.sold > 0 || journal.tasks > 0 || journal.home.stage > 0;
            journal.schooling = Schooling.before(journal.caught, journal.tussles, played);
        }
        if (in.has("left")) {
            Parts at = new Parts(parts.object("left"));
            int x = (int) at.whole("x", Sea.WEST, Sea.EAST, 0);
            int z = (int) at.whole("z", Sea.NORTH, Sea.SOUTH, 0);
            int yaw = (int) at.whole("yaw", -180, 180, 0);
            journal.left = Optional.of(new Place(x, z, at.one("boat", Boat.class), yaw));
            parts.repaired += at.repaired;
        }
        parts.repaired += feast.repaired + hoard.repaired + home.repaired + pantry.repaired + paintwork.repaired;
        Parts races = new Parts(parts.object("races"));
        journal.races = RaceLog.read(races);
        Parts tavern = new Parts(parts.object("tavern"));
        journal.tavern = Tavern.read(tavern);
        if (in.has("trophies")) {
            Parts trophies = new Parts(parts.object("trophies"));
            journal.trophies = Trophies.read(trophies);
            parts.repaired += trophies.repaired;
        } else {
            journal.trophies = Trophies.before(journal);
        }
        Parts animals = new Parts(parts.object("animals"));
        journal.companions = Companions.read(animals);
        Parts trade = new Parts(parts.object("trade"));
        journal.allowance = Allowance.read(trade);
        journal.mastery = Mastery.read(parts);
        Parts keel = new Parts(parts.object("keel"));
        journal.keel = Keel.read(journal, keel);
        Parts deck = new Parts(parts.object("deck"));
        journal.rights = Rights.read(deck);
        Parts dues = new Parts(parts.object("dues"));
        journal.dues = Dues.read(dues);
        journal.travels = parts.one("travels", Travel.Paid.class);
        journal.told.addAll(parts.all("told", Hint.class));
        parts.repaired += races.repaired + tavern.repaired + animals.repaired + trade.repaired + keel.repaired;
        parts.repaired += deck.repaired + dues.repaired;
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
            // Nor may it send somebody who knows the game to school again.
            journal.schooling.course().finish();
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

        /** Some words, or empty if there are none. */
        Optional<String> text(String key) {
            if (!in.has(key)) {
                return Optional.empty();
            }
            JsonElement element = in.get(key);
            if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
                return Optional.of(element.getAsString());
            }
            repaired++;
            return Optional.empty();
        }

        /** The id of a player or of something else that has one. */
        static Optional<UUID> parse(String text) {
            try {
                return Optional.of(UUID.fromString(text));
            } catch (IllegalArgumentException e) {
                return Optional.empty();
            }
        }

        /** A caught fish, or empty if its price can no longer be told. */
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
            int share = (int) fish.whole("share", 0, Weight.MOST, 0);
            boolean first = fish.flag("first");
            boolean best = fish.flag("best");
            boolean ordered = fish.in.has("ordered") && fish.flag("ordered");
            int pays = (int) fish.whole("pays", Theft.HALF, Tussle.TOP, Catch.PLAIN);
            // Fish from before the stars have none in the file.
            boolean star = fish.in.has("star")
                    ? fish.flag("star")
                    : rarity.map(kind -> Catch.precious(kind, mutation)).orElse(false);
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
                    best,
                    star,
                    ordered,
                    pays));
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
