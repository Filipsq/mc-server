package pl.mchosting.server.lowisko;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * A crew: players with a name, a flag and a chest of shells in common. Only its rules are here; {@link Crews} brings them into
 * the game and {@link CrewStore} keeps them. All times are in seconds since 1970.
 */
final class Crew {

    static final int VERSION = 1;

    /** Shells that founding one costs. */
    static final int PRICE = 1_500;

    /** People there is room for at first, see {@link Perk#KOJE}. */
    static final int PLACES = 4;

    /** Points of every level; they are never spent. */
    private static final List<Integer> LEVELS =
            List.of(0, 250, 700, 1_500, 2_800, 4_800, 7_500, 11_000, 16_000, 22_000);

    static final int HIGHEST = LEVELS.size();

    private static final long DAY = 24 * 60 * 60;

    /** So long somebody who has left waits for another crew. Those who were left cannot be robbed by them meanwhile. */
    static final long PAUSE = DAY;

    /** The name can be changed this often. */
    static final long RENAMING = 7 * DAY;

    /** After this a captain who does not play is one no more... */
    static final long LOST = 30 * DAY;

    /** ...if there is somebody else who does. */
    static final long AROUND = 14 * DAY;

    private static final int NOTES = 30;

    /** Somebody of the crew. */
    static final class Member {

        private String nick;
        private Rank rank;
        private final long since;
        private long seen;
        private long given;
        private long points;

        private Member(String nick, Rank rank, long since) {
            this.nick = nick;
            this.rank = rank;
            this.since = since;
            this.seen = since;
        }

        /** The last one that is known. */
        String nick() {
            return nick;
        }

        Rank rank() {
            return rank;
        }

        long since() {
            return since;
        }

        /** When they have played last. */
        long seen() {
            return seen;
        }

        /** Shells they have put into the chest, ever. */
        long given() {
            return given;
        }

        long points() {
            return points;
        }
    }

    /**
     * Somebody who was of the crew.
     *
     * @param walked they have left by themselves
     */
    record Former(String nick, long given, long points, long at, boolean walked) {}

    /** Something that has happened in the crew, for those who were not there. It is no MiniMessage. */
    record Note(long at, String text) {}

    /** What comes of it when somebody wants to buy a {@link Perk}. */
    enum Purchase {
        DONE,
        /** The captain has not allowed it to them. */
        RANK,
        /** The last step is bought. */
        FULL,
        /** The crew has to grow. */
        LEVEL,
        SHELLS
    }

    final UUID id;
    private String name;
    private final long founded;
    private long renamed;
    private Banner banner;
    private long points;
    private long shells;
    private Perks perks = Perks.NONE;
    private final Map<Rank, Set<Duty>> duties = new EnumMap<>(Rank.class);
    private final Map<UUID, Member> members = new LinkedHashMap<>();
    private final Map<UUID, Former> gone = new HashMap<>();
    private final Deque<Note> notes = new ArrayDeque<>();

    private Crew(UUID id, String name, long founded, Banner banner) {
        this.id = id;
        this.name = name;
        this.founded = founded;
        this.banner = banner;
        resetDuties();
    }

    static Crew found(UUID id, String name, Banner banner, UUID captain, String nick, long now) {
        Crew crew = new Crew(id, name, now, banner);
        crew.members.put(captain, new Member(nick, Rank.KAPITAN, now));
        crew.note(now, "Załogę zakłada " + nick);
        return crew;
    }

    String name() {
        return name;
    }

    long founded() {
        return founded;
    }

    Banner banner() {
        return banner;
    }

    long points() {
        return points;
    }

    /** Shells in the chest. */
    long shells() {
        return shells;
    }

    Perks perks() {
        return perks;
    }

    // ---------------------------------------------------------------- the level

    /** What a crew gets for a fish that somebody has caught away from the shore. */
    static int points(Rarity rarity) {
        return switch (rarity) {
            case ZWYKLA, NIEZWYKLA -> 1;
            case RZADKA -> 2;
            case BARDZO_RZADKA -> 3;
            case EPICKA -> 5;
            case LEGENDARNA -> 10;
            case MITYCZNA -> 25;
            case PRADAWNA -> 50;
            case SEKRETNA -> 100;
        };
    }

    static int level(long points) {
        int level = 1;
        while (level < HIGHEST && points >= LEVELS.get(level)) {
            level++;
        }
        return level;
    }

    /** Points with which a level begins. */
    static int begins(int level) {
        return LEVELS.get(level - 1);
    }

    int level() {
        return level(points);
    }

    /** @return whether the crew has a new level now */
    boolean earns(UUID player, int more) {
        int before = level();
        points += more;
        members.get(player).points += more;
        return level() > before;
    }

    // ---------------------------------------------------------------- who is in it

    /** Whoever plays now comes first when they are shown; here they stand in the order in which they have come. */
    Map<UUID, Member> members() {
        return Collections.unmodifiableMap(members);
    }

    boolean has(UUID player) {
        return members.containsKey(player);
    }

    Optional<Member> member(UUID player) {
        return Optional.ofNullable(members.get(player));
    }

    Optional<Former> former(UUID player) {
        return Optional.ofNullable(gone.get(player));
    }

    boolean captain(UUID player) {
        return is(player, Rank.KAPITAN);
    }

    private boolean is(UUID player, Rank rank) {
        return member(player).filter(one -> one.rank == rank).isPresent();
    }

    private UUID captain() {
        return members.entrySet().stream()
                .filter(one -> one.getValue().rank == Rank.KAPITAN)
                .map(Map.Entry::getKey)
                .findFirst()
                .orElseThrow();
    }

    /** How many people it has room for. */
    int places() {
        return Math.max(PLACES, perks.amount(Perk.KOJE));
    }

    boolean full() {
        return members.size() >= places();
    }

    /** Somebody comes into the crew. The caller has made sure that they are of no other one and that there is room. */
    void join(UUID player, String nick, long now) {
        Member member = new Member(nick, Rank.MARYNARZ, now);
        Former before = gone.remove(player);
        if (before != null) {
            member.given = before.given;
            member.points = before.points;
        }
        members.put(player, member);
        note(now, nick + " dołącza do załogi");
    }

    /** Somebody of the crew plays; their nick may be a new one. */
    void sees(UUID player, String nick, long now) {
        Member member = members.get(player);
        member.nick = nick;
        member.seen = Math.max(member.seen, now);
    }

    /** The captain hands the crew over first, unless nobody else is there: then it ends, see {@link #alone}. */
    boolean mayLeave(UUID player) {
        return has(player) && !captain(player);
    }

    boolean alone(UUID player) {
        return has(player) && members.size() == 1;
    }

    /** Somebody leaves by themselves. */
    void leave(UUID player, long now) {
        out(player, now, true);
    }

    boolean mayDismiss(UUID by, UUID who) {
        return !by.equals(who) && has(who) && may(by, Duty.WYRZUCAC) && (captain(by) || is(who, Rank.MARYNARZ));
    }

    /** Somebody has to go. */
    void dismiss(UUID who, long now) {
        out(who, now, false);
    }

    private void out(UUID player, long now, boolean walked) {
        Member member = members.remove(player);
        gone.put(player, new Former(member.nick, member.given, member.points, now, walked));
        note(now, member.nick + (walked ? " odchodzi z załogi" : " wylatuje z załogi"));
    }

    /** Seconds until somebody who has left this crew by themselves may join another one. */
    long pause(UUID player, long now) {
        return former(player)
                .filter(Former::walked)
                .map(one -> Math.max(0, one.at + PAUSE - now))
                .orElse(0L);
    }

    /** Whether somebody was of the crew until just now: they and the crew do not rob each other for a while. */
    boolean justLeft(UUID player, long now) {
        return former(player).filter(one -> now < one.at + PAUSE).isPresent();
    }

    // ---------------------------------------------------------------- who may do what

    private void resetDuties() {
        duties.put(Rank.BOSMAN, EnumSet.allOf(Duty.class));
        duties.put(Rank.MARYNARZ, EnumSet.noneOf(Duty.class));
    }

    /** Whether a rank may do something. The captain may do everything. */
    boolean may(Rank rank, Duty duty) {
        return rank == Rank.KAPITAN || duties.get(rank).contains(duty);
    }

    boolean may(UUID player, Duty duty) {
        return member(player).filter(one -> may(one.rank, duty)).isPresent();
    }

    /** The other answer for a rank. */
    void turn(Rank rank, Duty duty) {
        if (!duties.get(rank).remove(duty)) {
            duties.get(rank).add(duty);
        }
    }

    /** As it was at the beginning. */
    void firstDuties() {
        resetDuties();
    }

    /** A sailor becomes a boatswain, and the other way round. */
    void promote(UUID player, long now) {
        Member member = members.get(player);
        member.rank = member.rank == Rank.MARYNARZ ? Rank.BOSMAN : Rank.MARYNARZ;
        note(now, member.nick + ": nowa rola " + member.rank.label);
    }

    /** Somebody else is the captain from now on; the old one stays as a boatswain. */
    void hand(UUID to, long now) {
        members.get(captain()).rank = Rank.BOSMAN;
        Member next = members.get(to);
        next.rank = Rank.KAPITAN;
        note(now, "Kapitanem jest teraz " + next.nick);
    }

    /** When the captain has not played for a month, somebody who does takes over. Returns the new one. */
    Optional<UUID> succeed(long now) {
        UUID captain = captain();
        if (now - members.get(captain).seen < LOST) {
            return Optional.empty();
        }
        Optional<UUID> next = members.entrySet().stream()
                .filter(one -> !one.getKey().equals(captain) && now - one.getValue().seen <= AROUND)
                .min(Comparator.comparing((Map.Entry<UUID, Member> one) -> one.getValue().rank)
                        .thenComparingLong(one -> one.getValue().since))
                .map(Map.Entry::getKey);
        next.ifPresent(one -> hand(one, now));
        return next;
    }

    // ---------------------------------------------------------------- the chest and what it buys

    /** Shells of a player go into the chest. The {@link Dues} of the player have to know of it as well. */
    void give(UUID player, long more) {
        members.get(player).given += more;
        shells += more;
    }

    /** What somebody has given to this crew, ever, whether they are still in it or not. */
    long given(UUID player) {
        return member(player)
                .map(Member::given)
                .or(() -> former(player).map(Former::given))
                .orElse(0L);
    }

    /** The server broke off before this was written: shells that somebody has given are missing here. */
    void receive(UUID player, long missing) {
        if (has(player)) {
            give(player, missing);
            return;
        }
        shells += missing;
        Former one = former(player).orElse(new Former("?", 0, 0, 0, false));
        gone.put(player, new Former(one.nick, one.given + missing, one.points, one.at, one.walked));
    }

    /** The next step of a perk; empty after the last one. */
    Optional<Perk.Step> next(Perk perk) {
        int level = perks.level(perk);
        return level < perk.most() ? Optional.of(perk.step(level + 1)) : Optional.empty();
    }

    /** What would come of it if somebody bought the next step now. */
    Purchase check(UUID by, Perk perk) {
        Optional<Perk.Step> next = next(perk);
        if (next.isEmpty()) {
            return Purchase.FULL;
        }
        if (level() < next.get().level()) {
            return Purchase.LEVEL;
        }
        if (!may(by, Duty.KUPOWAC)) {
            return Purchase.RANK;
        }
        return shells < next.get().price() ? Purchase.SHELLS : Purchase.DONE;
    }

    Purchase buy(UUID by, Perk perk, long now) {
        Purchase result = check(by, perk);
        if (result == Purchase.DONE) {
            shells -= next(perk).orElseThrow().price();
            Map<Perk, Integer> levels = new EnumMap<>(Perk.class);
            levels.putAll(perks.levels());
            int level = levels.merge(perk, 1, Integer::sum);
            perks = new Perks(levels);
            note(now, members.get(by).nick + " kupuje: " + perk.label + " " + level);
        }
        return result;
    }

    /** Whether anything can be bought right now. */
    boolean buys(UUID by) {
        for (Perk perk : Perk.values()) {
            if (check(by, perk) == Purchase.DONE) {
                return true;
            }
        }
        return false;
    }

    // ---------------------------------------------------------------- name and flag

    /** Seconds until the name can be changed. */
    long renames(long now) {
        return renamed == 0 ? 0 : Math.max(0, renamed + RENAMING - now);
    }

    void rename(String next, long now) {
        name = next;
        renamed = now;
        note(now, "Nowa nazwa: " + next);
    }

    /** Whether somebody may fly this flag: its sign has to be open. */
    boolean open(Banner next) {
        return next.emblem().open(Emblem.open(perks));
    }

    void flies(Banner next, String nick, long now) {
        banner = next;
        note(now, nick + " wywiesza nową flagę");
    }

    // ---------------------------------------------------------------- what has happened

    private void note(long now, String text) {
        notes.addFirst(new Note(now, text));
        while (notes.size() > NOTES) {
            notes.removeLast();
        }
    }

    /** The newest first. */
    List<Note> notes() {
        return List.copyOf(notes);
    }

    // ---------------------------------------------------------------- the file

    /** Everybody whose journal has to be on the disk before this crew is. */
    Set<UUID> people() {
        Set<UUID> all = new HashSet<>(members.keySet());
        all.addAll(gone.keySet());
        return all;
    }

    String write() {
        JsonObject out = new JsonObject();
        out.addProperty("version", VERSION);
        out.addProperty("id", id.toString());
        out.addProperty("name", name);
        out.addProperty("founded", founded);
        out.addProperty("renamed", renamed);
        out.add("flag", banner.write());
        out.addProperty("points", points);
        out.addProperty("shells", shells);
        JsonObject bought = new JsonObject();
        perks.levels().forEach((perk, level) -> bought.addProperty(perk.id(), level));
        out.add("upgrades", bought);
        JsonObject rules = new JsonObject();
        duties.forEach((rank, allowed) -> {
            JsonArray list = new JsonArray();
            allowed.forEach(duty -> list.add(duty.id()));
            rules.add(rank.id(), list);
        });
        out.add("rules", rules);
        JsonObject people = new JsonObject();
        members.forEach((player, member) -> {
            JsonObject one = new JsonObject();
            one.addProperty("name", member.nick);
            one.addProperty("role", member.rank.id());
            one.addProperty("since", member.since);
            one.addProperty("seen", member.seen);
            one.addProperty("given", member.given);
            one.addProperty("points", member.points);
            people.add(player.toString(), one);
        });
        out.add("members", people);
        JsonObject former = new JsonObject();
        gone.forEach((player, before) -> {
            JsonObject one = new JsonObject();
            one.addProperty("name", before.nick);
            one.addProperty("given", before.given);
            one.addProperty("points", before.points);
            one.addProperty("at", before.at);
            one.addProperty("walked", before.walked);
            former.add(player.toString(), one);
        });
        out.add("gone", former);
        JsonArray log = new JsonArray();
        notes.forEach(note -> {
            JsonObject one = new JsonObject();
            one.addProperty("at", note.at);
            one.addProperty("text", note.text);
            log.add(one);
        });
        out.add("log", log);
        return out.toString();
    }

    /** @param repaired parts that could not be read and started anew */
    record Read(Crew crew, int repaired) {}

    /** Empty if there is nobody in it that can be read: such a file is no crew. Never throws. */
    static Optional<Read> read(UUID id, String json) {
        Journal.Parts parts;
        try {
            JsonElement parsed = JsonParser.parseString(json);
            if (!parsed.isJsonObject()) {
                return Optional.empty();
            }
            parts = new Journal.Parts(parsed.getAsJsonObject());
        } catch (JsonParseException | IllegalStateException e) {
            return Optional.empty();
        }
        Journal.Parts flag = new Journal.Parts(parts.object("flag"));
        Crew crew = new Crew(
                id,
                parts.text("name").orElse("Załoga"),
                parts.whole("founded", 0, Long.MAX_VALUE, 0),
                Banner.read(flag));
        crew.renamed = parts.whole("renamed", 0, Long.MAX_VALUE, 0);
        crew.points = parts.whole("points", 0, Purse.MOST, 0);
        crew.shells = parts.whole("shells", 0, Purse.MOST, 0);
        Journal.Parts bought = new Journal.Parts(parts.object("upgrades"));
        Map<Perk, Integer> levels = new EnumMap<>(Perk.class);
        for (Perk perk : Perk.values()) {
            int level = (int) bought.whole(perk.id(), 0, perk.most(), 0);
            if (level > 0) {
                levels.put(perk, level);
            }
        }
        crew.perks = new Perks(levels);
        Journal.Parts rules = new Journal.Parts(parts.object("rules"));
        crew.duties.forEach((rank, allowed) -> {
            if (rules.in.has(rank.id())) {
                allowed.clear();
                allowed.addAll(rules.all(rank.id(), Duty.class));
            }
        });
        parts.repaired += flag.repaired + bought.repaired + rules.repaired;
        for (Map.Entry<String, JsonElement> entry : parts.object("members").entrySet()) {
            Optional<UUID> player = Journal.Parts.parse(entry.getKey());
            if (player.isEmpty() || !entry.getValue().isJsonObject()) {
                parts.repaired++;
                continue;
            }
            Journal.Parts one = new Journal.Parts(entry.getValue().getAsJsonObject());
            Member member = new Member(
                    one.text("name").orElse("?"),
                    one.one("role", Rank.class).orElse(Rank.MARYNARZ),
                    one.whole("since", 0, Long.MAX_VALUE, 0));
            member.seen = one.whole("seen", 0, Long.MAX_VALUE, member.since);
            member.given = one.whole("given", 0, Purse.MOST, 0);
            member.points = one.whole("points", 0, Purse.MOST, 0);
            crew.members.put(player.get(), member);
            parts.repaired += one.repaired;
        }
        for (Map.Entry<String, JsonElement> entry : parts.object("gone").entrySet()) {
            Optional<UUID> player = Journal.Parts.parse(entry.getKey());
            if (player.isEmpty() || !entry.getValue().isJsonObject()) {
                parts.repaired++;
                continue;
            }
            Journal.Parts one = new Journal.Parts(entry.getValue().getAsJsonObject());
            crew.gone.put(
                    player.get(),
                    new Former(
                            one.text("name").orElse("?"),
                            one.whole("given", 0, Purse.MOST, 0),
                            one.whole("points", 0, Purse.MOST, 0),
                            one.whole("at", 0, Long.MAX_VALUE, 0),
                            one.flag("walked")));
            parts.repaired += one.repaired;
        }
        for (JsonElement entry : parts.list("log")) {
            if (entry.isJsonObject() && crew.notes.size() < NOTES) {
                Journal.Parts one = new Journal.Parts(entry.getAsJsonObject());
                crew.notes.addLast(new Note(
                        one.whole("at", 0, Long.MAX_VALUE, 0), one.text("text").orElse("")));
            }
        }
        if (crew.members.isEmpty()) {
            return Optional.empty();
        }
        crew.oneCaptain();
        return Optional.of(new Read(crew, parts.repaired));
    }

    /** Exactly one of them leads the crew, whatever the file says. */
    private void oneCaptain() {
        List<Member> captains = members.values().stream()
                .filter(one -> one.rank == Rank.KAPITAN)
                .toList();
        captains.stream().skip(1).forEach(one -> one.rank = Rank.BOSMAN);
        if (captains.isEmpty()) {
            members.values().stream()
                    .min(Comparator.comparing(Member::rank).thenComparingLong(Member::since))
                    .ifPresent(one -> one.rank = Rank.KAPITAN);
        }
    }

    /** Somebody stands in two files because the server broke off: here they are no more. Nobody has left by themselves. */
    void strike(UUID player, long now) {
        out(player, now, false);
        if (!members.isEmpty()) {
            oneCaptain();
        }
    }

    boolean empty() {
        return members.isEmpty();
    }
}
