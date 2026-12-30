package pl.mchosting.server.lowisko;

import com.google.gson.JsonObject;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * What a player can do already, so that the game stops telling it (Fiq 2026-12-29: "gra cię uczy, ale później już robisz to
 * sam"). Everything that says what to click asks here first how loud it has to be. Pure: it knows no Bukkit.
 */
final class Schooling {

    /** How the game says that a fish bites and wants a click. */
    enum Call {
        /** In the middle of the screen. */
        BIG,
        /** One line over the hotbar. */
        SMALL,
        /** The splash, the sound and the float are enough. */
        NONE
    }

    /** Fish hooked in time until the call gets small, and until it is gone. A quick click counts twice. */
    static final int SMALL_FROM = 10;

    static final int NONE_FROM = 25;

    /** So many slips in a row bring the small call back for a while, and so many the big one. */
    private static final int HELP = 2;

    private static final int LOST = 3;

    private static final int HELPS = 3;

    /** So often an order of a fight has to be followed until its sign says enough. */
    private static final int KNOWN = 3;

    private int bites;
    private final Map<Order, Integer> moves = new EnumMap<>(Order.class);

    /** The way of a new player through the game. */
    private Course.Progress course = new Course.Progress();

    private int slips;
    private int helps;

    /** How loud the next bite is called. */
    Call call() {
        if (bites < SMALL_FROM || slips >= LOST) {
            return Call.BIG;
        }
        return bites < NONE_FROM || helps > 0 ? Call.SMALL : Call.NONE;
    }

    /** Whether the player still learns when to click: then a click that comes too early does no harm. */
    boolean learns() {
        return call() != Call.NONE;
    }

    void hooked(boolean quick) {
        bites = Math.min(NONE_FROM, bites + (quick ? 2 : 1));
        slips = 0;
        helps = Math.max(0, helps - 1);
    }

    /** A bite went by without a fish. */
    void slipped() {
        slips++;
        if (slips >= HELP) {
            helps = HELPS;
        }
    }

    /** The orders of a fight that were followed at least once; the others wait until the hand has found them. */
    Set<Order> moves() {
        Set<Order> all = EnumSet.noneOf(Order.class);
        all.addAll(moves.keySet());
        return all;
    }

    void moved(Order order) {
        moves.put(order, Math.min(KNOWN, moves.getOrDefault(order, 0) + 1));
    }

    /** Whether an order needs no explanation any more. */
    boolean knows(Order order) {
        return moves.getOrDefault(order, 0) >= KNOWN;
    }

    Course.Progress course() {
        return course;
    }

    /** For somebody who has played before there was any of this. */
    static Schooling before(int caught, int tussles, boolean played) {
        Schooling schooling = new Schooling();
        schooling.bites = Math.min(NONE_FROM, caught);
        if (tussles > 0) {
            for (Order order : Order.values()) {
                schooling.moves.put(order, KNOWN);
            }
        }
        if (played) {
            schooling.course.finish();
        }
        return schooling;
    }

    JsonObject write() {
        JsonObject out = new JsonObject();
        out.addProperty("bites", bites);
        JsonObject known = new JsonObject();
        moves.forEach((order, times) -> known.addProperty(id(order), times));
        out.add("moves", known);
        out.add("course", course.write());
        return out;
    }

    private static String id(Order order) {
        return order.name().toLowerCase(Locale.ROOT);
    }

    /** Never throws; what cannot be read is counted in {@code in} and left out. */
    static Schooling read(Journal.Parts in) {
        Schooling schooling = new Schooling();
        schooling.bites = (int) in.whole("bites", 0, NONE_FROM, 0);
        Journal.Parts moves = new Journal.Parts(in.object("moves"));
        for (Order order : Order.values()) {
            int times = (int) moves.whole(id(order), 0, KNOWN, 0);
            if (times > 0) {
                schooling.moves.put(order, times);
            }
        }
        Journal.Parts course = new Journal.Parts(in.object("course"));
        schooling.course = Course.Progress.read(course);
        in.repaired += moves.repaired + course.repaired;
        return schooling;
    }
}
