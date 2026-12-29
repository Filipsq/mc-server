package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

/** All crews there are, and who is of which one: nobody is of two. Everything that lets somebody in or out goes through here. */
final class Roster {

    private final Map<UUID, Crew> crews = new LinkedHashMap<>();
    private final Map<UUID, Crew> people = new HashMap<>();

    /** Crews that have ended; whoever still thinks they are of one has nothing to get back. */
    private final Set<UUID> over;

    /** Those that were on the disk when the server started. */
    private final Set<UUID> old = new HashSet<>();

    /** The crews were changed in here already and have to be saved. */
    private final Set<Crew> mended = new HashSet<>();

    /**
     * @param found as they were read
     * @param over crews that have ended, or whose files cannot be read
     */
    Roster(List<Crew> found, Set<UUID> over, long now) {
        this.over = new HashSet<>(over);
        for (Crew crew : found) {
            for (UUID player : List.copyOf(crew.members().keySet())) {
                Crew other = people.putIfAbsent(player, crew);
                if (other != null) {
                    // The server broke off while somebody went from one crew to the other: the newer one counts.
                    Crew old = since(other, player) >= since(crew, player) ? crew : other;
                    people.put(player, old == crew ? other : crew);
                    old.strike(player, now);
                    mended.add(old);
                }
            }
            crews.put(crew.id, crew);
            old.add(crew.id);
        }
        List<Crew> empty = crews.values().stream().filter(Crew::empty).toList();
        empty.forEach(crew -> crews.remove(crew.id));
    }

    private static long since(Crew crew, UUID player) {
        return crew.member(player).orElseThrow().since();
    }

    /** Crews that had to be put right when they were read. */
    Set<Crew> mended() {
        return Set.copyOf(mended);
    }

    Collection<Crew> all() {
        return Collections.unmodifiableCollection(crews.values());
    }

    Optional<Crew> of(UUID player) {
        return Optional.ofNullable(people.get(player));
    }

    Optional<Crew> crew(UUID id) {
        return Optional.ofNullable(crews.get(id));
    }

    Optional<Crew> named(String name) {
        String key = CrewName.key(name);
        return crews.values().stream()
                .filter(crew -> CrewName.key(crew.name()).equals(key))
                .findFirst();
    }

    /** Whether two players are of the same crew. */
    boolean together(UUID one, UUID other) {
        return people.containsKey(one) && people.get(one) == people.get(other);
    }

    /** Whether one of them was of the crew of the other until just now. Then neither can rob the other. */
    boolean parted(UUID one, UUID other, long now) {
        return of(one).filter(crew -> crew.justLeft(other, now)).isPresent()
                || of(other).filter(crew -> crew.justLeft(one, now)).isPresent();
    }

    // ---------------------------------------------------------------- in and out

    /** Seconds until a player may come into a crew; back into the one they have left they may at once. */
    long pause(UUID player, Optional<Crew> into, long now) {
        return crews.values().stream()
                .filter(crew -> into.isEmpty() || crew != into.get())
                .mapToLong(crew -> crew.pause(player, now))
                .max()
                .orElse(0);
    }

    /** Why a name cannot be taken, in words for the player; empty if it can. */
    Optional<String> wrong(String name, Optional<Crew> by) {
        return CrewName.wrong(name)
                .or(() -> named(name)
                        .filter(crew -> by.isEmpty() || crew != by.get())
                        .map(crew -> "Taka załoga już jest. Wymyśl inną nazwę."));
    }

    /** Why a player cannot have a crew of their own right now, in words for them; empty if they can. The name is another question. */
    Optional<String> hindersFounding(UUID player, Journal journal, long now) {
        if (people.containsKey(player)) {
            return Optional.of("Masz już załogę.");
        }
        long pause = pause(player, Optional.empty(), now);
        if (pause > 0) {
            return Optional.of(waits(pause));
        }
        if (journal.boats.stream().noneMatch(boat -> boat.seats > 1)) {
            return Optional.of("Najpierw kup łódkę dla dwóch osób.");
        }
        return journal.purse.shells() < Crew.PRICE
                ? Optional.of("Brakuje Ci " + Words.lacking(Crew.PRICE - journal.purse.shells()) + ".")
                : Optional.empty();
    }

    /** Why a player cannot come into this crew right now, in words for them; empty if they can. */
    Optional<String> hindersJoining(UUID player, Crew into, long now) {
        if (people.containsKey(player)) {
            return Optional.of("Masz już załogę.");
        }
        if (crews.get(into.id) != into) {
            return Optional.of("Tej załogi już nie ma.");
        }
        if (into.full()) {
            return Optional.of("Ta załoga nie ma wolnej koi.");
        }
        long pause = pause(player, Optional.of(into), now);
        return pause > 0 ? Optional.of(waits(pause)) : Optional.empty();
    }

    private static String waits(long seconds) {
        long hours = Math.ceilDiv(seconds, 3600);
        return "Po odejściu z załogi poczekaj jeszcze " + hours + " godz.";
    }

    /** The caller has made sure that nothing hinders it. The price is paid here. */
    Crew found(UUID id, String name, Banner banner, UUID player, String nick, Journal journal, long now) {
        journal.purse = journal.purse.minus(Crew.PRICE).orElseThrow();
        journal.dues.founds(id, Crew.PRICE);
        Crew crew = Crew.found(id, name, banner, player, nick, now);
        crews.put(id, crew);
        people.put(player, crew);
        return crew;
    }

    void join(Crew crew, UUID player, String nick, Journal journal, long now) {
        crew.join(player, nick, now);
        people.put(player, crew);
        journal.dues.agrees(crew.id, crew.given(player), old.contains(crew.id));
    }

    /** Somebody leaves by themselves. */
    void leave(Crew crew, UUID player, long now) {
        crew.leave(player, now);
        people.remove(player);
    }

    /** Somebody has to go, and may not even play right now. */
    void dismiss(Crew crew, UUID player, long now) {
        crew.dismiss(player, now);
        people.remove(player);
    }

    /** The last one of a crew ends it; its shells are lost with it. */
    void end(Crew crew, UUID player) {
        crews.remove(crew.id);
        people.remove(player);
        over.add(crew.id);
    }

    // ---------------------------------------------------------------- when a player comes into the game

    /**
     * What came of it when a journal and the crews were compared.
     *
     * @param crews those whose shells have changed
     * @param refund what the player got back, because their crew was never written
     * @param older the journal knows of less than a crew: it was brought back from a copy
     */
    record Settled(Set<Crew> crews, long refund, boolean older) {}

    /** Puts right what the server has not finished before it broke off. Doing it twice changes nothing. */
    Settled settle(UUID player, Journal journal) {
        Dues dues = journal.dues;
        Set<Crew> changed = new HashSet<>();
        long refund = 0;
        boolean older = false;
        for (Map.Entry<UUID, Dues.Sum> entry : dues.sums().entrySet()) {
            UUID id = entry.getKey();
            Dues.Sum sum = entry.getValue();
            Crew crew = crews.get(id);
            if (crew != null) {
                long missing = sum.given() - crew.given(player);
                if (missing > 0) {
                    crew.receive(player, missing);
                    changed.add(crew);
                }
                older |= missing < 0;
                dues.agrees(id, crew.given(player), old.contains(id));
            } else {
                // It has ended, or the server broke off before it was ever written: then there has never been one.
                if (!sum.known() && !over.contains(id)) {
                    refund += sum.given() + sum.founding();
                }
                dues.forget(id);
            }
        }
        of(player).ifPresent(crew -> dues.agrees(crew.id, crew.given(player), old.contains(crew.id)));
        journal.purse = journal.purse.plus(refund);
        return new Settled(changed, refund, older);
    }

    // ---------------------------------------------------------------- how it is shown

    /** The people of a crew: the captain first, then whoever plays now, and among them those who are longest in it. */
    static List<Map.Entry<UUID, Crew.Member>> shown(Crew crew, Set<UUID> playing) {
        Stream<Map.Entry<UUID, Crew.Member>> all = crew.members().entrySet().stream();
        return new ArrayList<>(all.sorted(
                        Comparator.comparing((Map.Entry<UUID, Crew.Member> one) -> !playing.contains(one.getKey()))
                                .thenComparing(one -> one.getValue().rank())
                                .thenComparingLong(one -> one.getValue().since()))
                .toList());
    }
}
