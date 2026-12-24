package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendMenu.text;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Location;
import pl.mchosting.server.legendy.Expedition.Member;

/**
 * Where the {@link Tale}s are told: to a party that comes to a region which one of them does not know yet, before its first
 * fight there, and once more to whoever asks for it on the map.
 */
final class Theatre {
    /** Ticks from the end of a tale until the curtain is open and the dungeon begins. */
    private static final int OPENS = 16;
    /** Blocks around the players that have to be there when they come back to the Colosseum. */
    private static final int PLAZA = 64;

    /** A trip of one player to a glade and back, only to see its tale. */
    private static final class Visit {
        final Location home;
        Arrival trip;
        TaleStage stage;

        Visit(Location home) {
            this.home = home;
        }
    }

    private final Expedition room;
    private final Map<Member, Visit> visits = new LinkedHashMap<>();
    private TaleStage stage;
    /** The dungeon that begins after the tale, or null when none waits. */
    private Runnable then;

    private int opens;

    Theatre(Expedition room) {
        this.room = room;
    }

    private static String key(int region) {
        return "tale_" + region;
    }

    static boolean seen(Member m, int region) {
        return Plaza.get(m, key(region)) > 0;
    }

    /** Somebody has seen a tale, or did not want to. */
    static void saw(Member m, int region) {
        if (!seen(m, region)) Plaza.set(m, key(region), 1);
    }

    static void forget(Member m) {
        for (Tale tale : Tales.ALL) Plaza.set(m, key(tale.region()), 0);
    }

    // ---------------------------------------------------------------------------- before the first fight

    /** Whether the party has to hear the tale of a region before anything else happens there. */
    boolean due(int region) {
        return Tale.of(region) != null && room.party.stream().anyMatch(m -> TaleStage.sees(m) && !seen(m, region));
    }

    /** Tells the party the tale of the glade it has just come to. {@code then}: what happens when all have seen it. */
    void tell(int region, Runnable then) {
        this.then = then;
        opens = 0;
        List<Member> watching = room.party.stream().filter(TaleStage::sees).toList();
        watching.forEach(room.fray.hands::drop);
        stage = new TaleStage(Tale.of(region), room.center(), watching);
    }

    /** Whether the dungeon waits for the end of a tale. */
    boolean telling() {
        return then != null;
    }

    // ------------------------------------------------------------------------------------ once more

    /** Takes a player from the Colosseum to the glade of a region, tells its tale and brings them back. */
    void visit(Member m, int region) {
        Tale tale = Tale.of(region);
        if (tale == null || room.battle != null || room.arriving() || room.watching(m) || !TaleStage.sees(m)) return;
        Visit visit = new Visit(m.player.getLocation());
        visits.put(m, visit);
        m.player.closeInventory();
        room.fray.hands.drop(m);
        Location glade = Delve.glade(room, region * DungeonMap.PER_REGION);
        Location spot = Delve.start(glade);
        visit.trip = new Arrival(
                List.of(m),
                "<gold>" + Atlas.REGIONS[region],
                spot,
                WildCanvas.HALF_X,
                WildCanvas.HALF_Z,
                true,
                () -> visit.stage = new TaleStage(tale, glade, List.of(m)));
        travel(m, visit, spot);
        m.player.setPlayerTime(Wilds.time(region), false);
    }

    private void travel(Member m, Visit visit, Location to) {
        visit.trip.cover();
        if (!m.player.teleport(to)) visits.remove(m).trip.drop();
    }

    private void back(Member m, Visit visit) {
        visit.stage.remove();
        visit.stage = null;
        visit.trip =
                new Arrival(List.of(m), "<gold>Plac Legend", visit.home, PLAZA, PLAZA, false, () -> visits.remove(m));
        travel(m, visit, visit.home);
        m.player.resetPlayerTime();
    }

    // ---------------------------------------------------------------------------------------- for the room

    /** Whether somebody watches a tale or is on the way to one or back: what they press means nothing else then. */
    boolean staged(Member m) {
        return stage != null && stage.watched(m) || visits.containsKey(m);
    }

    /** Whether somebody looks through the camera of a tale, which only its end may take away. */
    boolean holds(Member m) {
        Visit visit = visits.get(m);
        return stage != null && stage.holds(m) || visit != null && visit.stage != null && visit.stage.holds(m);
    }

    /** Every tick. */
    void tick() {
        for (Member m : List.copyOf(visits.keySet())) {
            Visit visit = visits.get(m);
            if (visit.stage != null && !visit.stage.tick()) back(m, visit);
        }
        if (then == null) return;
        if (stage != null) {
            if (stage.tick()) return;
            stage.remove();
            stage = null;
        }
        if (++opens < OPENS) return;
        Runnable begin = then;
        then = null;
        begin.run();
    }

    /** Every frame, a quarter of a second: the trips, and a word to whoever waits for their partner. */
    void step() {
        for (Visit visit : List.copyOf(visits.values()))
            if (visit.trip != null && visit.trip.step() && visit.stage != null) visit.trip = null;
        if (stage == null || room.frame % 4 != 0) return;
        for (Member m : room.party)
            if (!stage.watched(m)) m.player.sendActionBar(text("<gray>Partner słucha jeszcze opowieści wędrowca…"));
    }

    /** Whoever still watches does not see what has just come to the glade with their partner. */
    void veil() {
        if (stage != null) stage.veil();
    }

    /** Somebody goes away: they stop watching at once. */
    void leave(Member m) {
        if (stage != null) {
            stage.leave(m);
            // Nobody may be left who would take it away later.
            if (stage.empty()) {
                stage.remove();
                stage = null;
            }
        }
        Visit visit = visits.remove(m);
        if (visit == null) return;
        if (visit.trip != null) visit.trip.drop();
        if (visit.stage != null) visit.stage.remove();
        m.player.resetPlayerTime();
    }

    /** The party goes somewhere else: nobody watches any more, and no dungeon waits. */
    void close() {
        for (Member m : List.copyOf(visits.keySet())) leave(m);
        if (stage != null) stage.remove();
        stage = null;
        then = null;
    }
}
