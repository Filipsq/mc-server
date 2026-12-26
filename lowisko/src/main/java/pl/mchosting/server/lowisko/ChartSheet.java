package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import java.util.Optional;

/** The map of one player as it is drawn now: the sea, what they have found, and the clouds over all the rest. */
final class ChartSheet {

    /** How much of a puff goes in one step, and by how many steps it waits longer for every pixel from the boat. */
    private static final float GOES = 0.11f;

    private static final double WAITS = 0.28;

    /** What is left of a puff at the edge of the known sea: small ones make a soft edge and hide little. */
    private static final float THIN = 0.3f;

    /** Steps in which the star over a new place opens and closes. */
    private static final int STAR = 24;

    /** An unknown place shows its question mark from this far, in blocks. */
    private static final int RUMOUR = 230;

    /** Pixels that marks take, with a little sea around them. */
    private static final int MARK = 10;

    private static final int SMALL = 8;

    /** The rose of the winds and the plate with the percents. */
    private static final List<Clouds.Box> FURNITURE =
            List.of(new Clouds.Box(100, 5, 122, 27), new Clouds.Box(36, 113, 91, 122));

    private final int[] art;
    private final ChartArt sea;
    private final MapInk ink;
    private final Journal journal;
    private final List<Isle.Sight> sights;

    /** How much of every puff is left, how much of it will be, and the steps it waits before it changes. */
    private final float[] clouds = new float[Clouds.PUFFS.size()];

    private final float[] goal = new float[clouds.length];
    private final int[] waits = new int[clouds.length];
    private final byte[] inks = new byte[ChartArt.SIDE * ChartArt.SIDE];

    /** Where the mark of every sight is drawn, in pixels. */
    private final int[][] places;

    private double boatX;
    private double boatY;
    private int starred;
    private int star;
    private BitSet rumours = new BitSet();
    private int percent = -1;

    ChartSheet(ChartArt sea, MapInk ink, Journal journal, List<Isle.Sight> sights) {
        this.sea = sea;
        this.art = sea.picture();
        this.ink = ink;
        this.journal = journal;
        this.sights = sights;
        List<Clouds.Box> taken = new ArrayList<>(FURNITURE);
        for (Island island : Island.values()) {
            taken.add(name(island));
        }
        this.places = places(sights, taken);
        for (int i = 0; i < clouds.length; i++) {
            goal[i] = goal(Clouds.PUFFS.get(i));
            clouds[i] = goal[i];
        }
        paint(Clouds.Box.ALL);
    }

    /**
     * Marks are bigger than the places they stand for. Those that would cover each other or something in {@code taken}
     * move a little away.
     */
    private static int[][] places(List<Isle.Sight> sights, List<Clouds.Box> taken) {
        double[][] places = new double[sights.size()][];
        for (int i = 0; i < places.length; i++) {
            Isle.Sight sight = sights.get(i);
            places[i] = new double[] {ChartArt.pixelX(sight.x()), ChartArt.pixelY(sight.z())};
        }
        for (int round = 0; round < 60; round++) {
            for (int i = 0; i < places.length; i++) {
                if (sights.get(i).mark() == Isle.Mark.WYSPA) {
                    continue;
                }
                for (int j = 0; j < i; j++) {
                    if (sights.get(j).mark() != Isle.Mark.WYSPA) {
                        part(places[i], places[j], (size(sights.get(i)) + size(sights.get(j))) / 2.0);
                    }
                }
                for (Clouds.Box box : taken) {
                    leave(places[i], box, size(sights.get(i)) / 2.0);
                }
                places[i][0] = Math.clamp(places[i][0], 9, ChartArt.SIDE - 10);
                places[i][1] = Math.clamp(places[i][1], 9, ChartArt.SIDE - 10);
            }
        }
        int[][] pixels = new int[places.length][];
        for (int i = 0; i < places.length; i++) {
            pixels[i] = new int[] {(int) Math.round(places[i][0]), (int) Math.round(places[i][1])};
        }
        return pixels;
    }

    /** Places on an island get a small mark, so that the island itself stays to be seen. */
    static boolean small(Isle.Sight sight) {
        return Sea.zone(sight.x(), sight.z()).away(sight.x(), sight.z()) < 100 && sight.near() < 20;
    }

    private static int size(Isle.Sight sight) {
        return small(sight) ? SMALL : MARK;
    }

    /** Two marks that are too close go apart, each by half of the way. */
    private static void part(double[] one, double[] other, double apart) {
        double dx = one[0] - other[0];
        double dy = one[1] - other[1];
        double tooWide = apart - Math.abs(dx);
        double tooTall = apart - Math.abs(dy);
        if (tooWide <= 0 || tooTall <= 0) {
            return;
        }
        int axis = tooWide < tooTall ? 0 : 1;
        double step = Math.min(tooWide, tooTall) / 2 * ((axis == 0 ? dx : dy) < 0 ? -1 : 1);
        one[axis] += step;
        other[axis] -= step;
    }

    /** Moves a mark on its shortest way out of a box. */
    private static void leave(double[] place, Clouds.Box box, double half) {
        double left = place[0] + half - box.left();
        double right = box.right() + 1 + half - place[0];
        double up = place[1] + half - box.top();
        double down = box.low() + 1 + half - place[1];
        double way = Math.min(Math.min(left, right), Math.min(up, down));
        if (way <= 0) {
            return;
        }
        if (way == up || way == down) {
            place[1] += way == up ? -way : way;
        } else {
            place[0] += way == left ? -way : way;
        }
    }

    /** Where the mark of a sight is drawn, in pixels. */
    int[] place(int sight) {
        return places[sight].clone();
    }

    /** The number of a colour of the game for a pixel. */
    byte ink(int x, int y) {
        return inks[y * ChartArt.SIDE + x];
    }

    /** Squares were uncovered while the boat is at a place of the world: their clouds pull away. */
    void uncover(double x, double z) {
        boatX = (x - Sea.WEST) / ChartArt.BLOCKS;
        boatY = (z - Sea.NORTH) / ChartArt.BLOCKS;
        for (int i = 0; i < clouds.length; i++) {
            Clouds.Puff puff = Clouds.PUFFS.get(i);
            float wanted = goal(puff);
            if (wanted < goal[i]) {
                goal[i] = wanted;
                waits[i] = (int) (Math.min(30, Math.hypot(puff.x() - boatX, puff.y() - boatY)) * WAITS);
            }
        }
    }

    private float goal(Clouds.Puff puff) {
        if (journal.chart.get(puff.cell())) {
            return 0;
        }
        double reach = puff.wide() * ChartArt.BLOCKS;
        double x = Sea.WEST + puff.x() * ChartArt.BLOCKS;
        double z = Sea.NORTH + puff.y() * ChartArt.BLOCKS;
        for (int side = 0; side < 4; side++) {
            int beside = Sea.cell(
                    x + (side == 0 ? reach : side == 1 ? -reach : 0), z + (side == 2 ? reach : side == 3 ? -reach : 0));
            if (beside >= 0 && journal.chart.get(beside)) {
                return THIN;
            }
        }
        return 1;
    }

    void found(Isle.Sight sight) {
        starred = sights.indexOf(sight);
        star = STAR;
    }

    /**
     * Moves the clouds and the star one step on.
     *
     * @param x where the player is in the world, to tell them of unknown places close to them
     * @return the part of the map that looks different now, if any
     */
    Optional<Clouds.Box> step(double x, double z) {
        Clouds.Box changed = null;
        for (int i = 0; i < clouds.length; i++) {
            if (clouds[i] <= goal[i] || waits[i]-- > 0) {
                continue;
            }
            clouds[i] = Math.max(goal[i], clouds[i] - GOES);
            Clouds.Puff puff = Clouds.PUFFS.get(i);
            changed = add(changed, Clouds.Box.around(puff.x(), puff.y(), puff.wide() + 10));
        }
        if (star > 0) {
            star--;
            changed = add(changed, around(starred));
        }
        BitSet near = new BitSet();
        for (int i = 0; i < sights.size(); i++) {
            Isle.Sight sight = sights.get(i);
            near.set(i, !journal.sights.contains(sight.id()) && Math.hypot(sight.x() - x, sight.z() - z) < RUMOUR);
        }
        if (!near.equals(rumours)) {
            BitSet other = (BitSet) near.clone();
            other.xor(rumours);
            rumours = near;
            for (int i = other.nextSetBit(0); i >= 0; i = other.nextSetBit(i + 1)) {
                changed = add(changed, around(i));
            }
        }
        if (percent != Voyage.percent(journal)) {
            changed = add(changed, new Clouds.Box(30, 112, 98, 124));
        }
        if (changed != null) {
            paint(changed);
        }
        return Optional.ofNullable(changed);
    }

    /** Whether clouds are still moving or a star shines, so that the next step comes soon. */
    boolean moving() {
        boolean moving = star > 0;
        for (int i = 0; i < clouds.length && !moving; i++) {
            moving = clouds[i] > goal[i];
        }
        return moving;
    }

    private static Clouds.Box add(Clouds.Box all, Clouds.Box more) {
        return all == null ? more : all.and(more);
    }

    private Clouds.Box around(int sight) {
        return Clouds.Box.around(places[sight][0], places[sight][1], 9);
    }

    private void paint(Clouds.Box box) {
        int[] picture = new int[art.length];
        for (int y = box.top(); y <= box.low(); y++) {
            System.arraycopy(
                    art,
                    y * ChartArt.SIDE + box.left(),
                    picture,
                    y * ChartArt.SIDE + box.left(),
                    box.right() - box.left() + 1);
        }
        MapLetters.Pen pen = (x, y, rgb) -> {
            if (x >= 0 && y >= 0 && x < ChartArt.SIDE && y < ChartArt.SIDE) {
                picture[y * ChartArt.SIDE + x] = rgb;
            }
        };
        Clouds.draw(picture, clouds, goal, journal.chart, boatX, boatY, box);
        for (int i = 0; i < places.length; i++) {
            Isle.Sight sight = sights.get(i);
            if (journal.sights.contains(sight.id()) && sight.mark() != Isle.Mark.WYSPA) {
                if (small(sight)) {
                    ChartMarks.gem(pen, places[i][0], places[i][1]);
                } else {
                    ChartMarks.mark(pen, sight.mark(), places[i][0], places[i][1]);
                }
            }
        }
        for (Island island : Island.values()) {
            if (Voyage.knows(journal, island)) {
                name(pen, island);
            }
        }
        for (int i = rumours.nextSetBit(0); i >= 0; i = rumours.nextSetBit(i + 1)) {
            if (sights.get(i).mark() != Isle.Mark.WYSPA) {
                ChartMarks.question(pen, places[i][0], places[i][1], false, 0xFFE04A);
            }
        }
        for (Island island : Island.values()) {
            if (!Voyage.knows(journal, island)) {
                ChartMarks.question(
                        pen,
                        ChartArt.pixelX(island.x),
                        ChartArt.pixelY(island.z),
                        true,
                        ChartArt.mix(island.colour, 0xFFFFFF, 0.2));
            }
        }
        if (star > 0) {
            int size = (int) Math.round(7 * Math.sin(Math.PI * star / STAR));
            ChartMarks.star(pen, places[starred][0], places[starred][1], size);
        }
        ChartMarks.rose(pen, 111, 16);
        percent = Voyage.percent(journal);
        ChartMarks.plate(pen, "ODKRYTE " + percent + "%", ChartArt.SIDE / 2, 114);
        ChartMarks.frame(pen);
        for (int y = box.top(); y <= box.low(); y++) {
            for (int x = box.left(); x <= box.right(); x++) {
                inks[y * ChartArt.SIDE + x] = ink.of(picture[y * ChartArt.SIDE + x]);
            }
        }
    }

    /**
     * The place of the name below the land of an island, with its dark edge. Names on the map are the one word that
     * everybody says ("FIORD"): whole ones would cover half of the sea.
     */
    Clouds.Box name(Island island) {
        int width = MapLetters.width(island.name());
        int left = Math.clamp(ChartArt.pixelX(island.x) - width / 2, 6, ChartArt.SIDE - 6 - width);
        int top = sea.under(island, 2);
        return new Clouds.Box(left - 1, top - 1, left + width, top + MapLetters.HEIGHT);
    }

    private void name(MapLetters.Pen pen, Island island) {
        Clouds.Box box = name(island);
        int colour = ChartArt.mix(island.colour, 0xFFFFFF, 0.25);
        MapLetters.write(pen, island.name(), box.left() + 1, box.top() + 1, colour, 0x1A2036);
    }
}
