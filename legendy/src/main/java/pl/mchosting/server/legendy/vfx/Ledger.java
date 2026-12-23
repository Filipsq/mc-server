package pl.mchosting.server.legendy.vfx;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Counts the effect models that are alive: per player and in the whole room. When a new layer does not fit, the
 * least important and then the oldest layers make room; a layer that is itself the least important is refused.
 */
public final class Ledger {
    /** Most effect models alive in one room, whoever caused them. */
    public static final int ROOM = 260;

    /** The rank of a flash that says "this one was hit": one short model per enemy, on top of its player's limit. */
    private static final int FLASH = 4;

    private record Entry(long id, Object owner, int count, int rank, int born) {}

    private final int room;
    private final Map<Long, Entry> entries = new LinkedHashMap<>();

    public Ledger() {
        this(ROOM);
    }

    public Ledger(int room) {
        this.room = room;
    }

    /**
     * Importance of a layer: essential ones last longest, purely decorative ones go first.
     *
     * @param attack true for a shape of an attack itself; it outlasts what hits and reactions show on many enemies at
     *     once, so that a crowd never takes apart the picture that fells it
     */
    public static int rank(Layer layer, boolean attack) {
        if (layer.key()) return FLASH;
        return switch (layer.lod()) {
            case LOW -> attack ? 3 : 2;
            case MEDIUM, HIGH -> 1;
            case ULTRA -> 0;
        };
    }

    /**
     * Asks for room for a layer of {@code count} models.
     *
     * @param owner whose limit applies; any object, the same one for the same player
     * @param cap most models that owner may have alive
     * @return the ids of the layers that must be removed to make room (often none), or null when the layer is
     *     refused and nothing changes
     */
    public List<Long> admit(long id, Object owner, int count, int rank, int now, int cap) {
        if (count > cap || count > room) return null;
        List<Entry> victims = new ArrayList<>();
        List<Entry> order = new ArrayList<>(entries.values());
        order.sort(Comparator.comparingInt(Entry::rank).thenComparingInt(Entry::born));
        int mine = rank == FLASH ? 0 : counted(owner) + count - cap;
        int all = live() + count - room;
        // First the owner's own limit, then the room's: both passes take the weakest layers first.
        for (int pass = 0; pass < 2; pass++) {
            for (Entry e : order) {
                if (pass == 0 ? mine <= 0 : all <= 0) break;
                boolean weaker = e.rank < rank || e.rank == rank && e.born < now;
                if (!weaker || victims.contains(e)) continue;
                if (pass == 0 && (!e.owner.equals(owner) || e.rank == FLASH)) continue;
                victims.add(e);
                if (e.owner.equals(owner)) mine -= e.count;
                all -= e.count;
            }
        }
        if (mine > 0 || all > 0) return null;
        List<Long> dropped = new ArrayList<>();
        for (Entry e : victims) {
            entries.remove(e.id);
            dropped.add(e.id);
        }
        entries.put(id, new Entry(id, owner, count, rank, now));
        return dropped;
    }

    public void release(long id) {
        entries.remove(id);
    }

    public void clear() {
        entries.clear();
    }

    /** Models alive in the room. */
    public int live() {
        int sum = 0;
        for (Entry e : entries.values()) sum += e.count;
        return sum;
    }

    /** Models alive that count to the limit of one owner. */
    private int counted(Object owner) {
        int sum = 0;
        for (Entry e : entries.values()) if (e.owner.equals(owner) && e.rank != FLASH) sum += e.count;
        return sum;
    }

    /** Models alive that one owner caused. */
    public int live(Object owner) {
        int sum = 0;
        for (Entry e : entries.values()) if (e.owner.equals(owner)) sum += e.count;
        return sum;
    }
}
