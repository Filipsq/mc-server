package pl.mchosting.server.legendy.act;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import pl.mchosting.server.legendy.vfx.Layer;
import pl.mchosting.server.legendy.vfx.Timeline;

/**
 * The signature attacks of all companions, read from {@code pomocnicy/ataki/*.yml}; {@code docs/legendy-ataki-kompanow.md}
 * describes the format.
 *
 * <p>Every companion has one entry with one clock. What belongs to the higher levels of its upgrades is marked in it:
 * {@code od: 3} is there from level 3 on, {@code do: 2} up to level 2. From that come its six attacks, one a level.
 *
 * <p>An ability that does something else each time ({@code outcomes: 3}) shows which it was: {@code gdy: 1} is there only
 * with the second outcome, {@code gdy: [0, 2]} with the first and the third, and its colours may be a list, one each.
 */
public final class ActBook {
    /** Levels of the upgrades as players count them, 1 to 6: one more than the stars of a companion. */
    public static final int LEVELS = 6;

    /** Ticks the companion takes to come back after its last hit, unless the entry says otherwise. */
    private static final int BACK = 10;

    /** Places of the layers that ride on what a companion throws, or stay behind it. */
    private static final Set<String> FLYING = Set.of("path", "trace", "wake", "line", "cord");

    /** What the two of a pair do only together. */
    private static final Set<Track.Channel> TOGETHER =
            Set.of(Track.Channel.WAY, Track.Channel.TALL, Track.Channel.SHAKE, Track.Channel.RUN, Track.Channel.PACE);

    /** For every companion its attacks: the levels with the first outcome, then with the next one. */
    private final Map<Integer, Act[]> acts = new TreeMap<>();

    /** The level an attack is read for and what came out of its ability, counted from 0. */
    private record Which(int level, int outcome) {}

    /** Reads one file, whose keys are the companions' ids. */
    public void add(Map<Object, Object> file) {
        for (var entry : file.entrySet()) {
            if (!(entry.getKey() instanceof Integer hero)) continue; // keys with names hold pieces shared in the file
            Map<String, Object> raw = map(entry.getValue());
            Act[] all = new Act[LEVELS * (int) Act.number(raw, "outcomes", 1)];
            for (int i = 0; i < all.length; i++) {
                Which which = new Which(i % LEVELS + 1, i / LEVELS);
                try {
                    all[i] = act(hero, which, raw);
                } catch (RuntimeException e) {
                    throw new IllegalArgumentException("Companion " + hero + ", " + which + ": " + e.getMessage(), e);
                }
            }
            if (acts.put(hero, all) != null) throw new IllegalArgumentException("Two attacks for companion " + hero);
        }
    }

    /** The attack of a companion with {@code stars} stars (0 to 5). */
    public Act of(int hero, int stars) {
        return of(hero, stars, 0);
    }

    /** The same after its ability did {@code outcome}, counted from 0; that changes only what is seen. */
    public Act of(int hero, int stars, int outcome) {
        return all(hero)[LEVELS * Math.floorMod(outcome, outcomes(hero)) + Math.clamp(stars, 0, LEVELS - 1)];
    }

    /** How many different things the ability of a companion can do. */
    public int outcomes(int hero) {
        return all(hero).length / LEVELS;
    }

    private Act[] all(int hero) {
        Act[] all = acts.get(hero);
        if (all == null) throw new IllegalArgumentException("No attack for companion " + hero);
        return all;
    }

    /**
     * Blocks between a companion with {@code stars} stars and the furthest enemy it attacks. One that goes to its enemy
     * reaches less far than one that stays behind; what it does on its first level decides that, so an upgrade that
     * sends it to the enemy never takes reach away.
     */
    public double range(int hero, int stars) {
        return (of(hero, 0).charges() ? 16 : 20) * (1 + .025 * stars);
    }

    /** The companions in the book. */
    public Set<Integer> heroes() {
        return acts.keySet();
    }

    /** Every recording the attacks play, without the prefix they share. */
    public Set<String> sounds() {
        Set<String> sounds = new TreeSet<>();
        for (Act[] all : acts.values()) for (Act act : all) for (Act.Note note : act.notes()) sounds.add(note.play());
        return sounds;
    }

    // ------------------------------------------------------------------ reading

    private static Act act(int hero, Which which, Map<String, Object> raw) {
        int level = which.level;
        Size size = Size.of(hero, level - 1);
        double radius = Act.number(raw, "radius", 2) * (1 + .03 * (level - 1));
        List<Act.Hit> hits = new ArrayList<>();
        for (Map<String, Object> hit : there(raw.get("hits"), which))
            hits.add(new Act.Hit(
                    (int) Act.number(hit, "t", 0), Act.number(hit, "weight", 1), Boolean.TRUE.equals(hit.get("next"))));
        if (hits.isEmpty()) throw new IllegalArgumentException("An attack needs a hit");
        for (int i = 0; i < hits.size(); i++)
            if (hits.get(i).tick() < 1
                    || i > 0 && hits.get(i).tick() <= hits.get(i - 1).tick())
                throw new IllegalArgumentException("Hits come one after another: " + hits);
        int end = raw.get("end") == null
                ? hits.getLast().tick() + BACK
                : ((Number) stage(raw.get("end"), level)).intValue();
        if (end <= hits.getLast().tick()) throw new IllegalArgumentException("It ends before its last hit");

        List<Map<String, Object>> show = new ArrayList<>(), flights = new ArrayList<>();
        List<Act.Beam> beams = new ArrayList<>();
        for (Map<String, Object> layer : there(raw.get("fx"), which)) {
            Map<String, Object> one = new LinkedHashMap<>(layer);
            switch (one.getOrDefault("at", "self").toString()) {
                case "home" -> show.add(at(one, "origin"));
                case "self" -> show.add(at(one, "self"));
                case "steps" -> show.add(at(one, "trace"));
                case "trail" -> show.add(at(one, "wake"));
                case "target", "sky" -> show.add(one);
                case "beam" -> beams.addAll(beams(one, size));
                default -> {
                    if (!FLYING.contains(one.get("at").toString()))
                        throw new IllegalArgumentException("No such place: at: " + one.get("at"));
                    flights.add(one);
                }
            }
        }
        List<Shot> shots = new ArrayList<>();
        for (Map<String, Object> shot : there(raw.get("shots"), which))
            for (Map<String, Object> one : volley(shot)) shots.add(Shot.parse(one, shots.size()));
        List<Map<String, Object>> basic = new ArrayList<>(), tap = new ArrayList<>();
        for (Map<String, Object> layer : there(raw.get("basic"), which)) {
            String place = layer.getOrDefault("at", "path").toString();
            (FLYING.contains(place) ? basic : tap).add(at(layer, place));
        }
        for (Map<String, Object> layer : show) {
            int hit = (int) Act.number(layer, "hit", 0);
            if (hit != 0
                    && (hit >= hits.size()
                            || !List.of("target", "sky")
                                    .contains(layer.get("at").toString())))
                throw new IllegalArgumentException("Only a layer at the target belongs to one of the " + hits.size()
                        + " hits, counted from 0: " + layer);
        }
        String name = raw.get("name").toString();
        int color = color(raw, "color", which.outcome, 0xFFFFFF);
        return new Act(
                name,
                stage(raw.get("look"), level).toString(),
                color,
                color(raw, "second", which.outcome, color),
                radius,
                end,
                Act.number(raw, "pivot", .5),
                List.copyOf(hits),
                Track.parse(there(raw.get("body"), which), end),
                pair(raw, which, end),
                blocks(Timeline.parse(name, show), radius, size.height()),
                List.copyOf(shots),
                blocks(Timeline.parse(name, flights), radius, size.unit()),
                List.copyOf(beams),
                Timeline.parse(name, there(raw.get("struck"), which)),
                notes(there(raw.get("sounds"), which)),
                blocks(Timeline.parse(name, basic), 1, size.unit()),
                blocks(Timeline.parse(name, tap), 1, size.unit()));
    }

    /** The tracks of the two of a pair, {@code one} and {@code two}; none when the entry has neither. */
    private static List<Track> pair(Map<String, Object> raw, Which which, int end) {
        if (raw.get("one") == null && raw.get("two") == null) return List.of();
        List<Track> pair = new ArrayList<>();
        for (String one : List.of("one", "two")) {
            Track track = Track.parse(there(raw.get(one), which), end);
            for (Track.Channel channel : TOGETHER)
                if (track.moves(channel)) throw new IllegalArgumentException(one + ": only the body has " + channel);
            pair.add(track);
        }
        return List.copyOf(pair);
    }

    /** The members of a list that are there on a level and with an outcome. */
    private static List<Map<String, Object>> there(Object list, Which which) {
        List<Map<String, Object>> there = new ArrayList<>();
        if (list == null) return there;
        for (Object member : (List<?>) list) {
            Map<String, Object> one = member instanceof Number n ? Map.of("t", n) : map(member);
            if (which.level < Act.number(one, "od", 1) || which.level > Act.number(one, "do", LEVELS)) continue;
            Object when = one.get("gdy");
            if (when != null && !(when instanceof List<?> some ? some : List.of(when)).contains(which.outcome))
                continue;
            Map<String, Object> plain = new LinkedHashMap<>(one);
            plain.remove("od");
            plain.remove("do");
            plain.remove("gdy");
            there.add(plain);
        }
        return there;
    }

    /** A value that changes on some levels: {@code {1: a, 3: b}} is b from level 3 on; anything else is the same on all. */
    private static Object stage(Object value, int level) {
        if (value == null) throw new IllegalArgumentException("A value is missing");
        if (!(value instanceof Map<?, ?> stages)) return value;
        Object now = null;
        int from = 0;
        for (var stage : stages.entrySet()) {
            int start = (Integer) stage.getKey();
            if (start > level || start < from) continue;
            from = start;
            now = stage.getValue();
        }
        if (now == null) throw new IllegalArgumentException("Nothing for level " + level + " in " + value);
        return now;
    }

    private static int color(Map<String, Object> raw, String key, int outcome, int fallback) {
        Object value = raw.get(key) instanceof List<?> each ? each.get(outcome) : raw.get(key);
        return value instanceof Number n ? n.intValue() : fallback;
    }

    private static Map<String, Object> at(Map<String, Object> layer, String anchor) {
        Map<String, Object> placed = new LinkedHashMap<>(layer);
        placed.put("at", anchor);
        return placed;
    }

    /** {@code repeat: {times, t, end, pos, aim, curve, arc}}: more of the same shot, each a step further. */
    private static List<Map<String, Object>> volley(Map<String, Object> raw) {
        if (!(raw.get("repeat") instanceof Map<?, ?>)) return List.of(raw);
        Map<String, Object> row = map(raw.get("repeat"));
        List<Map<String, Object>> all = new ArrayList<>();
        for (int i = 0; i < (int) Act.number(row, "times", 1); i++) {
            Map<String, Object> one = new LinkedHashMap<>(raw);
            one.remove("repeat");
            double later = Act.number(row, "t", 0);
            one.put("t", (int) Math.round(Act.number(raw, "t", 0) + later * i));
            one.put("end", (int) Math.round(Act.number(raw, "end", 0) + Act.number(row, "end", later) * i));
            for (String key : List.of("curve", "arc"))
                if (row.containsKey(key)) one.put(key, Act.number(raw, key, 0) + Act.number(row, key, 0) * i);
            for (String key : List.of("pos", "aim")) {
                if (!row.containsKey(key)) continue;
                double[] place = Act.list(raw.get(key), 3, 0), step = Act.list(row.get(key), 3, 0);
                one.put(key, List.of(place[0] + step[0] * i, place[1] + step[1] * i, place[2] + step[2] * i));
            }
            all.add(one);
        }
        return all;
    }

    /** Beams start in the companion and end in its enemy, so of their own place only the ends are left. */
    private static List<Act.Beam> beams(Map<String, Object> raw, Size size) {
        double[] pos = raw.get("pos") == null ? new double[] {0, .6, .3} : Act.list(raw.get("pos"), 3, 0);
        double[] aim = Act.list(raw.get("aim"), 3, 0);
        if (raw.get("aim") == null) aim[1] = Double.NaN;
        Map<String, Object> plain = at(raw, "line");
        plain.remove("pos");
        plain.remove("aim");
        plain.put("every", 1);
        plain.put("sized", false);
        List<Act.Beam> beams = new ArrayList<>();
        for (Layer layer : Timeline.parse("beam", List.of(plain)).layers()) {
            Layer wide = layer.inBlocks(size.unit(), 1);
            // Only its thickness grows with the companion; it is as long as the way to the enemy.
            wide.from()[2] = layer.from()[2];
            wide.to()[2] = layer.to()[2];
            beams.add(new Act.Beam(
                    wide, new double[] {pos[0] * size.height(), pos[1] * size.height(), pos[2] * size.height()}, aim));
        }
        return beams;
    }

    /**
     * Brings an effect to blocks. Around the companion one unit is its height, on what it throws its {@link Size#unit},
     * and at the target the radius of the hit; heights at the target are blocks already. A layer with {@code sized:
     * false} is in blocks throughout.
     *
     * @param own blocks in one unit of what is not at the target
     */
    private static Timeline blocks(Timeline timeline, double radius, double own) {
        List<Layer> layers = new ArrayList<>();
        for (Layer layer : timeline.layers()) {
            if (!layer.sized()) {
                layers.add(layer);
                continue;
            }
            boolean there = layer.anchor() == Layer.Anchor.TARGET || layer.anchor() == Layer.Anchor.SKY;
            layers.add(there ? layer.inBlocks(radius, 1) : layer.inBlocks(own, own));
        }
        return new Timeline(timeline.name(), List.copyOf(layers));
    }

    private static List<Act.Note> notes(List<Map<String, Object>> raw) {
        List<Act.Note> notes = new ArrayList<>();
        for (Map<String, Object> note : raw) {
            double pitch = Act.number(note, "pitch", 1);
            if (pitch < .5 || pitch > 2) throw new IllegalArgumentException("Pitch is 0.5 to 2: " + note);
            notes.add(new Act.Note(
                    note.get("play").toString(),
                    (int) Act.number(note, "t", 0),
                    Act.number(note, "volume", 1),
                    pitch,
                    "target".equals(note.get("at"))));
        }
        return List.copyOf(notes);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> map(Object value) {
        return (Map<String, Object>) value;
    }
}
