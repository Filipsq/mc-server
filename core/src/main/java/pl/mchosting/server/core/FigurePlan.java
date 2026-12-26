package pl.mchosting.server.core;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * How a figure moves, read from its file in postacie/ (written by resourcepack/npc/build.py). A figure is a set of parts;
 * every part gets orders: at a tick, go to a place and a turn, and take that many ticks. After {@link #beat} ticks it all
 * starts again, unless the figure plays only {@link #once}: then its first orders say how it stands before it begins, and it
 * stays as the last ones left it.
 *
 * <p>The file counts in pixels of the model, whose face looks to -z. An item display draws its model turned half around, so
 * here everything is turned too: x to the figure's left hand, y up, z to where it faces.
 */
final class FigurePlan {
    /** The part that looks at players. */
    static final String HEAD = "glowa";

    /** From this tick on the part goes to {@code at} and {@code turn}, and arrives {@code ticks} later. */
    record Order(int tick, int ticks, Vector3f at, Quaternionf turn) {}

    /** Where a part is at a moment. */
    record Pose(Vector3f at, Quaternionf turn) {}

    /** Something to see or hear at a tick. */
    record Event(int tick, String what, Vector3f at) {}

    /**
     * @param withHead whether the head takes it along
     * @param orders sorted by tick, at least one
     */
    record Part(String name, boolean withHead, List<Order> orders) {
        boolean head() {
            return name.equals(HEAD);
        }

        /** The last order given up to this tick, perhaps in the round before. */
        private int last(int tick) {
            for (int i = orders.size() - 1; i >= 0; i--) if (orders.get(i).tick <= tick) return i;
            return orders.size() - 1;
        }

        /** The order that begins at this tick, or null. */
        Order begins(int tick) {
            Order last = orders.get(last(tick));
            return last.tick == tick ? last : null;
        }
    }

    final int beat;
    final boolean once;
    /** How high the eyes are, in pixels. */
    final float eyes;
    /** How high any of its parts ever reaches, in pixels. */
    final float top;

    final List<Part> parts;
    final List<Event> events;

    private FigurePlan(int beat, boolean once, float eyes, float top, List<Part> parts, List<Event> events) {
        this.beat = beat;
        this.once = once;
        this.eyes = eyes;
        this.top = top;
        this.parts = List.copyOf(parts);
        this.events = List.copyOf(events);
    }

    static FigurePlan read(Stream<String> lines) {
        int beat = 0;
        boolean once = false;
        float eyes = 0, top = 0;
        List<Part> parts = new ArrayList<>();
        List<Event> events = new ArrayList<>();
        for (String line :
                lines.filter(line -> !line.isBlank() && !line.startsWith("#")).toList()) {
            String[] word = line.trim().split(" ");
            switch (word[0]) {
                case "figura" -> {
                    beat = Integer.parseInt(word[1]);
                    eyes = Float.parseFloat(word[2]);
                    top = Float.parseFloat(word[3]);
                    once = word.length > 4 && word[4].equals("raz");
                }
                case "czesc" ->
                    parts.add(new Part(word[1], word.length > 2 && word[2].equals(HEAD), new ArrayList<>()));
                case "zdarzenie" -> events.add(new Event(Integer.parseInt(word[1]), word[2], turned(word, 3)));
                default ->
                    parts.getLast()
                            .orders
                            .add(new Order(
                                    Integer.parseInt(word[0]),
                                    Integer.parseInt(word[1]),
                                    turned(word, 2),
                                    new Quaternionf(
                                                    -Float.parseFloat(word[5]),
                                                    Float.parseFloat(word[6]),
                                                    -Float.parseFloat(word[7]),
                                                    Float.parseFloat(word[8]))
                                            .normalize()));
            }
        }
        if (beat < 1 || parts.isEmpty() || parts.stream().anyMatch(part -> part.orders.isEmpty()))
            throw new IllegalArgumentException("Not a figure");
        return new FigurePlan(beat, once, eyes, top, parts, events);
    }

    private static Vector3f turned(String[] word, int from) {
        return new Vector3f(
                -Float.parseFloat(word[from]), Float.parseFloat(word[from + 1]), -Float.parseFloat(word[from + 2]));
    }

    /** The tick of the plan at any tick of the clock. */
    private int now(int tick) {
        return once ? Math.clamp(tick, 0, beat) : Math.floorMod(tick, beat);
    }

    /** Where a part is at a tick, as a player sees it. */
    Pose pose(Part part, int tick) {
        int now = now(tick), i = part.last(now);
        Order order = part.orders.get(i),
                before = part.orders.get(once ? Math.max(0, i - 1) : Math.floorMod(i - 1, part.orders.size()));
        float done = Math.min(1, Math.floorMod(now - order.tick, beat) / (float) order.ticks);
        return new Pose(
                new Vector3f(before.at).lerp(order.at, done), new Quaternionf(before.turn).slerp(order.turn, done));
    }

    /** The order a part follows at a tick, with the ticks that are left of it. For a part that did not move so far. */
    Order rest(Part part, int tick) {
        int now = now(tick);
        Order order = part.orders.get(part.last(now));
        return new Order(now, Math.max(1, order.ticks - Math.floorMod(now - order.tick, beat)), order.at, order.turn);
    }

    /** Where the head, or a part it takes along, is at a tick while the figure looks at somebody. */
    Pose looking(Part part, int tick, FigureGaze gaze) {
        Pose pose = pose(part, tick);
        if (part.head()) return new Pose(pose.at, gaze.over(pose.turn));
        for (Part head : parts)
            if (head.head()) {
                Pose neck = pose(head, tick);
                // What turns the head from where it would be to where it looks also turns whatever is on it.
                Quaternionf more = gaze.over(neck.turn).mul(new Quaternionf(neck.turn).conjugate());
                Vector3f at = new Vector3f(pose.at).sub(neck.at).rotate(more).add(neck.at);
                return new Pose(at, more.mul(pose.turn));
            }
        return pose;
    }
}
