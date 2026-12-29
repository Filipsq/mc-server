package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Two players swap animals, fish and shells. Both lay down what they give. Once both have agreed to the same things, all of it
 * changes hands at once a short time later; until then nothing leaves anybody. Every change takes back both answers. Only the
 * rules are here, so that they can be tested: {@link Barters} brings the two together and {@link BarterWindow} shows it. All times
 * are in ticks.
 */
final class Barter {

    /** One player can lay down so many. */
    static final int THINGS = 8;

    /** From the second yes to the swap. */
    static final int CLOCK = 60;

    /** So long after a change of the other one nobody can agree: first they see what is different. */
    static final int LOOK = 40;

    /** The shells, where otherwise the place of a thing stands. */
    static final int PAID = -2;

    /** Something was taken away: there is nothing new to see. */
    private static final int LESS = -1;

    /** What one can give, one at a time. */
    sealed interface Thing {}

    record Tame(Animal animal) implements Thing {}

    record Caught(Catch fish) implements Thing {}

    /** Why nothing can change hands. */
    enum Snag {
        /** Nobody gives anything. */
        NOTHING,
        /** The fish do not fit on board. */
        ROOM,
        /** More of one kind of animal than anybody can have. */
        MANY,
        /** More than somebody may get in one day. */
        LIMIT
    }

    /**
     * What is wrong for one of them.
     *
     * @param most shells they may still get today, for {@link Snag#LIMIT}
     */
    record Problem(Side who, Snag snag, long most) {}

    /** One of the two, with what they give. */
    static final class Side {

        final Journal journal;
        private final List<Thing> things = new ArrayList<>();
        private long shells;
        private boolean agreed;

        /** When something was different the last time, and where: a place in {@link #things}, {@link #PAID} or {@link #LESS}. */
        private int changed = Integer.MIN_VALUE;

        private int fresh = LESS;

        private Side(Journal journal) {
            this.journal = journal;
        }

        List<Thing> things() {
            return List.copyOf(things);
        }

        long shells() {
            return shells;
        }

        boolean agreed() {
            return agreed;
        }

        List<Animal> animals() {
            return things.stream()
                    .filter(Tame.class::isInstance)
                    .map(thing -> ((Tame) thing).animal)
                    .toList();
        }

        List<Catch> fish() {
            return things.stream()
                    .filter(Caught.class::isInstance)
                    .map(thing -> ((Caught) thing).fish)
                    .toList();
        }

        /** What the shells and the fish are worth. An animal has no price. */
        long worth() {
            return shells + fish().stream().mapToLong(Catch::value).sum();
        }

        /** How many of an animal are left that are not laid down. */
        int spare(Animal animal) {
            Companions all = journal.companions;
            return all.count(animal)
                    - (all.coming == animal ? 1 : 0)
                    - (int) animals().stream().filter(animal::equals).count();
        }

        /** How often a thing can still be laid down. */
        int spare(Thing thing) {
            return thing instanceof Tame tame ? spare(tame.animal) : 1;
        }

        /** Everything that is not laid down: one of every kind of animal, then the fish, the dearest first. */
        List<Thing> rest() {
            List<Catch> net = new ArrayList<>(journal.net);
            fish().forEach(fish -> remove(net, fish));
            List<Thing> rest = new ArrayList<>();
            Arrays.stream(Animal.values())
                    .filter(animal -> spare(animal) > 0)
                    .sorted(Comparator.comparing(Animal::rare).reversed())
                    .map(Tame::new)
                    .forEach(rest::add);
            net.stream()
                    .sorted(Comparator.comparingLong(Catch::value).reversed())
                    .map(Caught::new)
                    .forEach(rest::add);
            return rest;
        }

        private static boolean remove(List<Catch> net, Catch fish) {
            for (int i = 0; i < net.size(); i++) {
                if (net.get(i).same(fish)) {
                    net.remove(i);
                    return true;
                }
            }
            return false;
        }
    }

    final Side one;
    final Side two;

    /** The day in Poland, for the {@link Allowance}. */
    private final long today;

    /** When all of it changes hands; -1 as long as somebody has not agreed. */
    private int clock = -1;

    Barter(Journal one, Journal two, long today) {
        this.one = new Side(one);
        this.two = new Side(two);
        this.today = today;
    }

    Side other(Side side) {
        return side == one ? two : one;
    }

    // ---------------------------------------------------------------- what they give

    /** A player lays something down. False if there is no room for it or they do not have it. */
    boolean lay(Side side, Thing thing, int now) {
        boolean there = switch (thing) {
            case Tame tame -> side.spare(tame.animal) > 0;
            case Caught caught ->
                side.rest().stream().anyMatch(rest -> rest instanceof Caught other && other.fish.same(caught.fish));
        };
        if (!there || side.things.size() >= THINGS) {
            return false;
        }
        side.things.add(thing);
        changed(side, side.things.size() - 1, now);
        return true;
    }

    /** A player takes something back. */
    boolean take(Side side, int place, int now) {
        if (place < 0 || place >= side.things.size()) {
            return false;
        }
        side.things.remove(place);
        changed(side, LESS, now);
        return true;
    }

    /** More shells, or fewer; never more than there are. */
    boolean pay(Side side, long more, int now) {
        long shells = Math.clamp(side.shells + more, 0, side.journal.purse.shells());
        if (shells == side.shells) {
            return false;
        }
        side.shells = shells;
        changed(side, PAID, now);
        return true;
    }

    private void changed(Side side, int fresh, int now) {
        side.changed = now;
        side.fresh = fresh;
        refuse();
    }

    private void refuse() {
        one.agreed = false;
        two.agreed = false;
        clock = -1;
    }

    /** Whether something of this side is still new to the other one. */
    boolean news(Side side, int now) {
        return side.changed != Integer.MIN_VALUE && now < side.changed + LOOK;
    }

    /** Whether the thing at a place was laid down just now, or for {@link #PAID} whether the shells are others. */
    boolean fresh(Side side, int place, int now) {
        return news(side, now) && side.fresh == place;
    }

    // ---------------------------------------------------------------- whether both want it

    /** What is in the way, if anything is. */
    Optional<Problem> problem() {
        if (one.things.isEmpty() && two.things.isEmpty() && one.shells == 0 && two.shells == 0) {
            return Optional.of(new Problem(one, Snag.NOTHING, 0));
        }
        for (Side side : List.of(one, two)) {
            Side from = other(side);
            long left = side.journal.allowance.left(today, side.journal.farthest());
            if (from.worth() - side.worth() > left) {
                return Optional.of(new Problem(side, Snag.LIMIT, left));
            }
            if (!animalsFit(side, from)) {
                return Optional.of(new Problem(side, Snag.MANY, 0));
            }
            if (!fishFit(side, from)) {
                return Optional.of(new Problem(side, Snag.ROOM, 0));
            }
        }
        return Optional.empty();
    }

    private static boolean animalsFit(Side side, Side from) {
        List<Animal> come = from.animals();
        List<Animal> gone = side.animals();
        return come.stream()
                .distinct()
                .allMatch(animal -> side.journal.companions.count(animal) - count(gone, animal) + count(come, animal)
                        <= Companions.MOST);
    }

    private static int count(List<Animal> all, Animal animal) {
        return (int) all.stream().filter(animal::equals).count();
    }

    /** With the animals that are aboard afterwards: some make more room for fish. */
    private static boolean fishFit(Side side, Side from) {
        Journal journal = side.journal;
        int come = from.fish().size();
        int after = journal.net.size() - side.fish().size() + come;
        return come == 0 || after <= journal.room(journal.companions.after(side.animals(), from.animals()));
    }

    /**
     * A player says yes, or takes it back. Nobody can say yes to something they have hardly seen, or that cannot be done.
     *
     * @return whether anything is different now
     */
    boolean agree(Side side, boolean yes, int now) {
        if (side.agreed == yes || yes && (news(other(side), now) || problem().isPresent())) {
            return false;
        }
        side.agreed = yes;
        clock = one.agreed && two.agreed ? now + CLOCK : -1;
        return true;
    }

    /** Seconds until the swap; empty as long as somebody has not agreed. */
    Optional<Integer> seconds(int now) {
        return clock < 0 ? Optional.empty() : Optional.of(Math.max(0, Math.ceilDiv(clock - now, 20)));
    }

    boolean due(int now) {
        return clock >= 0 && now >= clock;
    }

    // ---------------------------------------------------------------- it changes hands

    /** Takes away what a player does not have any more, for whatever reason. True if there was something. */
    boolean settle(int now) {
        boolean gone = settle(one, now);
        return settle(two, now) || gone;
    }

    private boolean settle(Side side, int now) {
        List<Catch> net = new ArrayList<>(side.journal.net);
        List<Animal> seen = new ArrayList<>();
        boolean gone = side.things.removeIf(thing -> switch (thing) {
            case Caught caught -> !Side.remove(net, caught.fish);
            case Tame tame -> {
                seen.add(tame.animal);
                Companions all = side.journal.companions;
                yield count(seen, tame.animal) > all.count(tame.animal) - (all.coming == tame.animal ? 1 : 0);
            }
        });
        if (side.shells > side.journal.purse.shells()) {
            side.shells = side.journal.purse.shells();
            gone = true;
        }
        if (gone) {
            changed(side, LESS, now);
        }
        return gone;
    }

    /**
     * Everything changes hands at once. Nothing happens if it cannot be done any more; then both have to agree anew.
     *
     * @return whether it was done
     */
    boolean swap(int now) {
        if (!due(now) || settle(now) || problem().isPresent()) {
            refuse();
            return false;
        }
        long forOne = two.worth() - one.worth();
        // All of it leaves both of them before anything arrives.
        leaves(one);
        leaves(two);
        arrives(two, one.journal);
        arrives(one, two.journal);
        one.journal.allowance.add(today, Math.max(0, forOne), one.journal.farthest());
        two.journal.allowance.add(today, Math.max(0, -forOne), two.journal.farthest());
        clock = -1;
        return true;
    }

    private static void leaves(Side side) {
        side.animals().forEach(side.journal.companions::take);
        side.fish().forEach(fish -> Side.remove(side.journal.net, fish));
        side.journal.purse = side.journal.purse.minus(side.shells).orElseThrow();
    }

    private static void arrives(Side from, Journal journal) {
        from.animals().forEach(journal.companions::add);
        from.fish().forEach(journal::welcome);
        journal.purse = journal.purse.plus(from.shells);
    }
}
