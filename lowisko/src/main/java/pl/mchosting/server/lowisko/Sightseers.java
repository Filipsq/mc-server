package pl.mchosting.server.lowisko;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

/**
 * The people on holiday in one settlement: where they walk and before whose aquarium they stand. The more the fish of a house earn, the
 * more of them stay there, and some only stroll over the market. They come out of the portal to the port and leave through it. Places
 * are counted from the middle of the settlement. Pure: it knows no Bukkit; {@link Tourists} shows them.
 */
final class Sightseers {

    /** At most so many are in a settlement, however many houses there are: the best aquariums then share them. */
    static final int MOST = 40;

    /** So many stroll over the market, also when nobody has any fish. */
    static final int STROLLERS = 8;

    /** From so many thousandths of a shell a second on there is one more before an aquarium. */
    private static final int[] GUESTS = {1, 700, 2_000, 5_000, 12_000, 25_000, 50_000, 90_000};

    /** Ticks somebody stands at one place, at least and so many more. */
    private static final int STAYS = 200;

    private static final int LONGER = 180;

    /** So many times somebody goes to another place before the same aquarium, at least and so many more. */
    private static final int LOOKS = 3;

    private static final int OFTEN = 5;

    /** So many houses and sights somebody sees at most before they go home. */
    private static final int ROUNDS = 4;

    /** Ticks between two who come through the portal, at least and so many more. */
    private static final int COMES = 40;

    private static final int LATER = 70;

    /** Blocks a tick, at least and so much more; a player walks 0.22. */
    private static final double SPEED = 0.11;

    private static final double FASTER = 0.035;

    /** So many times as fast is somebody whom nobody sees: the settlement is large, and people are for those who look at them. */
    private static final double RUSH = 8;

    /** Everybody keeps to the right, so many blocks at least and at most, and nobody runs into who comes from the other side. */
    private static final double RIGHT = 0.3;

    private static final double WIDER = 0.9;

    /** Degrees a tick. */
    private static final double TURN = 15;

    /** Blocks from the middle of a portal to where one is out of it. */
    private static final double OUT = 2;

    /** Where one looks at the harbour, the fountain, the signpost and the stalls, and nobody stands before a seller. */
    static final List<Terrace.Stand> SIGHTS = List.of(
            sight(-3.5, -31.5, 172),
            sight(4.5, -31.5, -172),
            sight(-4.5, -26.5, -100),
            sight(5.5, -28.5, 85),
            sight(-14.5, -19.5, 0),
            sight(15.5, -19.5, 0),
            sight(-31.5, -19.5, 0),
            sight(32.5, -19.5, 0),
            sight(-16.5, -47.5, -90),
            sight(17.5, -46.5, 90),
            sight(-11.5, -59.5, -45),
            sight(12.5, -59.5, 45),
            sight(-39.5, -25.5, 160),
            sight(40.5, -25.5, -160),
            sight(-20.5, -54.5, 95),
            sight(22.5, -38.5, 60));

    private static Terrace.Stand sight(double x, double z, double yaw) {
        return new Terrace.Stand(new Paths.Point(x, z), yaw);
    }

    /**
     * An aquarium with fish in it.
     *
     * @param rate thousandths of a shell a second
     */
    record Sight(Plot plot, int stage, int rate) {}

    /** The ways through the streets. */
    @FunctionalInterface
    interface Ways {

        /** The corners between two places; empty as long as nobody knows them yet. */
        Optional<List<Paths.Point>> between(Paths.Point from, Paths.Point to);
    }

    /**
     * Where somebody is or goes.
     *
     * @param house null on the market
     * @param stand the number of the place there; less than 0 for the portal
     */
    private record Place(Sight house, int stand) {

        private static final Place PORTAL = new Place(null, -1);

        boolean portal() {
            return stand < 0;
        }

        boolean of(Plot plot) {
            return house != null && house.plot.equals(plot);
        }
    }

    /** The parts of a way: from the glass to the street, through the streets, and from the street to the next glass. */
    private enum Leg {
        OUT,
        STREET,
        IN
    }

    /** One of them. */
    static final class Guest {

        final Tourist who;

        /** Blocks a tick. */
        private final double speed;

        /** Blocks to the right of the way. */
        private final double side;

        double x;
        double z;

        /** Where they look, as the game counts it. */
        double yaw;

        double pitch;

        /** Where the body is turned to: while they walk that is where they look. */
        double body;

        /** Where they were the last time, or null if there is nothing any more and they stand in the street. */
        private Place here;

        /** Where they go, or null while they stay. */
        private Place next;

        private Leg leg = Leg.OUT;

        /** Nobody is near enough to see them. */
        boolean far;

        /** The corners that are still ahead of them. */
        private final Deque<Paths.Point> way = new ArrayDeque<>();

        private int rest;

        /** Ticks for which they stop and look at who speaks to them. */
        private int halt;

        private int looks;
        private int rounds;
        private double gaze;
        private double lift;
        private boolean gone;

        private Guest(Tourist who, Place here, Random dice) {
            this.who = who;
            this.here = here;
            speed = SPEED + dice.nextDouble() * FASTER;
            side = RIGHT + dice.nextDouble() * WIDER;
            looks = dice.nextInt(LOOKS + OFTEN);
            rounds = 1 + dice.nextInt(ROUNDS);
            Paths.Point at = here.portal() ? Portals.LEAVES : spot(here);
            x = at.x();
            z = at.z();
            yaw = here.portal() ? 0 : look(here);
            gaze = yaw;
            body = yaw;
        }

        /** Whether they stand still and look at something. */
        boolean stands() {
            return next == null && here != null && !here.portal();
        }

        /** Whether they do not walk right now. */
        boolean waits() {
            return halt > 0 || stands();
        }

        /** The aquarium they stand before right now. */
        Optional<Sight> sees() {
            return stands() ? Optional.ofNullable(here.house) : Optional.empty();
        }

        /** Whether they are on the deck of a house that is not as it was any more. */
        private boolean lost(Sightseers all) {
            Place place = next == null || leg == Leg.OUT ? here : leg == Leg.IN ? next : null;
            return place != null && place.house != null && all.current(place.house) == null;
        }

        /** Where they are or will be soon. */
        private Place goal() {
            return next == null ? here : next;
        }

        /** Somebody speaks to them: they stop for a moment and look there. */
        void turn(double toX, double toZ, int ticks) {
            halt = ticks;
            gaze = Math.toDegrees(Math.atan2(x - toX, toZ - z));
        }
    }

    private final Random dice;
    private final Ways ways;
    private final List<Guest> guests = new ArrayList<>();

    /** Who has just come to a place before an aquarium, and who vanished because the house is built anew. */
    private final List<Guest> came = new ArrayList<>();

    private final List<Guest> chased = new ArrayList<>();

    private List<Sight> houses = List.of();
    private Map<Plot, Integer> wanted = Map.of();
    private int pause;

    Sightseers(Random dice, Ways ways) {
        this.dice = dice;
        this.ways = ways;
    }

    List<Guest> guests() {
        return guests;
    }

    /** Whoever has come to a place before an aquarium since the last time somebody asked. */
    List<Guest> came() {
        return taken(came);
    }

    /** Whoever stood where a house is built anew, and is gone since the last time somebody asked. */
    List<Guest> chased() {
        return taken(chased);
    }

    private static List<Guest> taken(List<Guest> list) {
        List<Guest> all = List.copyOf(list);
        list.clear();
        return all;
    }

    /** How many would like to see an aquarium. */
    static int wanted(int rate) {
        int count = 0;
        while (count < GUESTS.length && rate >= GUESTS[count]) {
            count++;
        }
        return count;
    }

    /** How many stand before every aquarium of a settlement. */
    static Map<Plot, Integer> share(List<Sight> houses) {
        Map<Plot, Integer> share = new HashMap<>();
        int left = MOST - STROLLERS;
        // Everybody who has fish gets a visitor before somebody gets one more.
        for (int round = 1; round <= GUESTS.length && left > 0; round++) {
            int more = round;
            for (Sight house : houses.stream()
                    .filter(one -> Math.min(
                                    wanted(one.rate),
                                    Terrace.of(one.stage).stands.size())
                            >= more)
                    .sorted(Comparator.comparingInt(Sight::rate).reversed())
                    .toList()) {
                if (left > 0) {
                    share.merge(house.plot, 1, Integer::sum);
                    left--;
                }
            }
        }
        return share;
    }

    /** What there is to see now. Whoever stands where a house is built anew is gone. */
    void look(List<Sight> now) {
        houses = List.copyOf(now);
        wanted = share(houses);
        guests.removeIf(guest -> {
            boolean lost = guest.lost(this);
            if (lost) {
                chased.add(guest);
            }
            return lost;
        });
    }

    /** The same house as it is now, or null if it is another one or has no fish any more. */
    private Sight current(Sight house) {
        return houses.stream()
                .filter(one -> one.plot.equals(house.plot) && one.stage == house.stage)
                .findFirst()
                .orElse(null);
    }

    /** Everybody is where they would be after a while: somebody comes and must not find an empty settlement. */
    void fill() {
        for (Sight house : houses) {
            for (int i = 0; i < wanted.getOrDefault(house.plot, 0); i++) {
                settle(new Place(house, free(house)));
            }
        }
        for (int i = 0; i < STROLLERS; i++) {
            settle(new Place(null, free(null)));
        }
    }

    private void settle(Place place) {
        if (place.stand >= 0) {
            Guest guest = new Guest(who(), place, dice);
            guest.rest = dice.nextInt(STAYS + LONGER);
            guests.add(guest);
        }
    }

    /** One of those of whom there are the fewest. */
    private Tourist who() {
        Map<Tourist, Integer> count = new HashMap<>();
        guests.forEach(guest -> count.merge(guest.who, 1, Integer::sum));
        int least = List.of(Tourist.values()).stream()
                .mapToInt(who -> count.getOrDefault(who, 0))
                .min()
                .orElseThrow();
        List<Tourist> rare = List.of(Tourist.values()).stream()
                .filter(who -> count.getOrDefault(who, 0) == least)
                .toList();
        return rare.get(dice.nextInt(rare.size()));
    }

    /** A place where nobody stands and nobody goes; less than 0 if there is none. */
    private int free(Sight house) {
        int count =
                house == null ? SIGHTS.size() : Terrace.of(house.stage).stands.size();
        List<Integer> free = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            int stand = i;
            if (guests.stream()
                    .noneMatch(guest -> takes(guest.here, house, stand) || takes(guest.next, house, stand))) {
                free.add(stand);
            }
        }
        return free.isEmpty() ? -1 : free.get(dice.nextInt(free.size()));
    }

    private static boolean takes(Place place, Sight house, int stand) {
        return place != null && place.stand == stand && (house == null ? place.house == null : place.of(house.plot));
    }

    // ---------------------------------------------------------------- places

    private static Paths.Point spot(Place place) {
        return place.house == null
                ? SIGHTS.get(place.stand).at()
                : world(
                        place.house.plot,
                        Terrace.of(place.house.stage).stands.get(place.stand).at());
    }

    private static double look(Place place) {
        return place.house == null
                ? SIGHTS.get(place.stand).yaw()
                : place.house.plot.yaw(
                        Terrace.of(place.house.stage).stands.get(place.stand).yaw());
    }

    /** A place of a plot, counted from the middle of the settlement. */
    private static Paths.Point world(Plot plot, Paths.Point at) {
        return new Paths.Point(
                plot.worldX(at.x(), at.z()) - Lagoon.middle(plot.settlement()), plot.worldZ(at.x(), at.z()));
    }

    /** Where the way through the streets to a place ends. */
    private static Paths.Point street(Place place) {
        return place.house == null ? spot(place) : world(place.house.plot, Terrace.GATE);
    }

    /** Right before the portal, on the side of somebody at {@code far}. */
    private static Paths.Point before(Paths.Point far) {
        Paths.Point portal = Portals.LEAVES;
        return new Paths.Point(portal.x(), portal.z() + (far.z() < portal.z() ? -OUT : OUT));
    }

    /** The way through the streets on its right side, if there is room for that. */
    static List<Paths.Point> right(Paths.Point from, List<Paths.Point> way, double side) {
        List<Paths.Point> beside = new ArrayList<>();
        Paths.Point before = from;
        Paths.Point last = from;
        for (int i = 0; i < way.size(); i++) {
            Paths.Point corner = way.get(i);
            Paths.Point to = corner;
            if (i < way.size() - 1) {
                Paths.Point after = way.get(i + 1);
                double comes = Math.atan2(corner.z() - before.z(), corner.x() - before.x());
                double half = Math.IEEEremainder(
                                Math.atan2(after.z() - corner.z(), after.x() - corner.x()) - comes, 2 * Math.PI)
                        / 2;
                double far = side / Math.max(0.6, Math.cos(half));
                to = new Paths.Point(
                        corner.x() - Math.sin(comes + half) * far, corner.z() + Math.cos(comes + half) * far);
            }
            if (!Walkway.clear(last, to)) {
                return way;
            }
            beside.add(to);
            before = corner;
            last = to;
        }
        return beside;
    }

    // ---------------------------------------------------------------- every tick

    void tick() {
        for (Guest guest : guests) {
            if (guest.halt > 0) {
                guest.halt--;
                guest.yaw = turned(guest.yaw, guest.gaze);
                guest.body = turned(guest.body, guest.gaze);
                guest.pitch += Math.clamp(-guest.pitch, -3, 3);
            } else if (!guest.way.isEmpty()) {
                walk(guest);
            } else if (guest.next != null) {
                onward(guest);
            } else if (--guest.rest <= 0) {
                decide(guest);
            } else {
                watch(guest);
            }
        }
        guests.removeIf(guest -> guest.gone);
        if (--pause <= 0 && guests.size() < MOST && staying() < target()) {
            pause = COMES + dice.nextInt(LATER);
            Guest guest = new Guest(who(), Place.PORTAL, dice);
            guests.add(guest);
            decide(guest);
        }
    }

    private int target() {
        return STROLLERS + wanted.values().stream().mapToInt(count -> count).sum();
    }

    /** Everybody who is not on the way home. */
    private long staying() {
        return guests.stream()
                .filter(guest -> guest.goal() == null || !guest.goal().portal())
                .count();
    }

    /** Around, up and down, as one looks at fish. */
    private void watch(Guest guest) {
        if (guest.here == null) {
            return;
        }
        if (dice.nextInt(70) == 0) {
            guest.gaze = look(guest.here) + (dice.nextDouble() - 0.5) * 50;
            guest.lift = guest.here.house == null ? 0 : -14 + dice.nextDouble() * 24;
        }
        guest.yaw = turned(guest.yaw, guest.gaze);
        guest.body = turned(guest.body, look(guest.here));
        guest.pitch += Math.clamp(guest.lift - guest.pitch, -3, 3);
    }

    private static double turned(double from, double to) {
        double turn = Math.IEEEremainder(to - from, 360);
        return Math.IEEEremainder(from + Math.clamp(turn, -TURN, TURN), 360);
    }

    private static void walk(Guest guest) {
        double left = guest.far ? guest.speed * RUSH : guest.speed;
        while (left > 0 && !guest.way.isEmpty()) {
            Paths.Point corner = guest.way.getFirst();
            double away = corner.away(guest.x, guest.z);
            if (away > left) {
                guest.yaw = turned(guest.yaw, Math.toDegrees(Math.atan2(guest.x - corner.x(), corner.z() - guest.z)));
                guest.x += (corner.x() - guest.x) / away * left;
                guest.z += (corner.z() - guest.z) / away * left;
            } else {
                guest.x = corner.x();
                guest.z = corner.z();
                guest.way.removeFirst();
            }
            left -= away;
        }
        guest.body = guest.yaw;
        guest.pitch += Math.clamp(3 - guest.pitch, -2, 2);
    }

    /** They have looked long enough: another place before the same glass, another house, the market or home. */
    private void decide(Guest guest) {
        Sight now = guest.here == null || guest.here.house == null ? null : current(guest.here.house);
        if (now != null && guest.looks > 0 && going(now.plot) <= wanted.getOrDefault(now.plot, 0)) {
            guest.looks--;
            int stand = free(now);
            if (stand >= 0) {
                go(guest, new Place(now, stand));
            } else {
                stay(guest);
            }
            return;
        }
        if (guest.rounds > 0) {
            guest.rounds--;
            Optional<Sight> lonely = houses.stream()
                    .filter(house -> now == null || !house.plot.equals(now.plot))
                    .filter(house -> lacks(house) > 0 && free(house) >= 0)
                    .max(Comparator.<Sight, Boolean>comparing(house -> !twin(guest, house))
                            .thenComparingLong(this::lacks)
                            .thenComparingDouble(
                                    house -> -world(house.plot, Terrace.GATE).away(guest.x, guest.z)));
            if (lonely.isPresent()) {
                guest.looks = LOOKS + dice.nextInt(OFTEN);
                go(guest, new Place(lonely.get(), free(lonely.get())));
                return;
            }
            int sight = strolling(guest) < STROLLERS ? free(null) : -1;
            if (sight >= 0) {
                go(guest, new Place(null, sight));
                return;
            }
        }
        if (guest.here != null && guest.here.portal()) {
            guest.gone = true;
        } else {
            go(guest, Place.PORTAL);
        }
    }

    /** Whether somebody who looks just the same is there already: two of them side by side look odd. */
    private boolean twin(Guest guest, Sight house) {
        return guests.stream()
                .anyMatch(other -> other != guest
                        && other.who == guest.who
                        && other.goal() != null
                        && other.goal().of(house.plot));
    }

    private void stay(Guest guest) {
        guest.rest = STAYS + dice.nextInt(LONGER);
    }

    /** So many more would like to see this aquarium. */
    private long lacks(Sight house) {
        return wanted.getOrDefault(house.plot, 0) - going(house.plot);
    }

    /** How many stand before an aquarium or are on their way there. Whoever is about to leave does not count: the next one needs a while. */
    private long going(Plot plot) {
        return guests.stream()
                .filter(guest -> guest.goal() != null && guest.goal().of(plot) && !(guest.stands() && guest.looks == 0))
                .count();
    }

    private long strolling(Guest but) {
        return guests.stream()
                .filter(guest -> guest != but
                        && guest.goal() != null
                        && guest.goal().house == null
                        && !guest.goal().portal())
                .count();
    }

    private void go(Guest guest, Place to) {
        Place from = guest.here;
        guest.next = to;
        guest.leg = Leg.OUT;
        if (from == null || from.house == null) {
            if (from != null && from.portal()) {
                guest.way.add(before(street(to)));
            }
            return;
        }
        boolean stays = to.of(from.house.plot);
        guest.leg = stays ? Leg.IN : Leg.OUT;
        Terrace terrace = Terrace.of(from.house.stage);
        across(
                guest,
                from.house,
                terrace.stands.get(from.stand).at(),
                stays ? terrace.stands.get(to.stand).at() : Terrace.GATE);
    }

    /** Over the deck of a house. */
    private static void across(Guest guest, Sight house, Paths.Point from, Paths.Point to) {
        Terrace.of(house.stage).way(from, to).forEach(corner -> guest.way.add(world(house.plot, corner)));
    }

    /** One part of the way is done. */
    private void onward(Guest guest) {
        Place to = guest.next;
        switch (guest.leg) {
            case OUT -> {
                Paths.Point from = new Paths.Point(guest.x, guest.z);
                ways.between(from, to.portal() ? before(from) : street(to)).ifPresent(way -> {
                    guest.way.addAll(right(from, way, guest.side));
                    guest.leg = Leg.STREET;
                });
            }
            case STREET -> {
                if (to.portal()) {
                    guest.way.add(Portals.LEAVES);
                } else if (to.house != null) {
                    if (current(to.house) == null) {
                        // It was sold or is built anew: they stand in the street and think of something else.
                        guest.here = null;
                        guest.next = null;
                        guest.rest = 40;
                        return;
                    }
                    across(
                            guest,
                            to.house,
                            Terrace.GATE,
                            Terrace.of(to.house.stage).stands.get(to.stand).at());
                }
                guest.leg = Leg.IN;
            }
            case IN -> {
                guest.gone = to.portal();
                guest.here = to;
                guest.next = null;
                stay(guest);
                guest.gaze = to.portal() ? guest.yaw : look(to);
                guest.lift = 0;
                if (to.house != null) {
                    came.add(guest);
                }
            }
        }
    }
}
