package pl.mchosting.server.lowisko;

import java.util.BitSet;
import java.util.List;
import java.util.Locale;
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
        this.places = places(sights);
        for (int i = 0; i < clouds.length; i++) {
            goal[i] = goal(Clouds.PUFFS.get(i));
            clouds[i] = goal[i];
        }
        paint(Clouds.Box.ALL);
    }

    /** Marks are bigger than the places they stand for: those that would cover each other move a little apart. */
    private static int[][] places(List<Isle.Sight> sights) {
        int[][] places = new int[sights.size()][];
        for (int i = 0; i < places.length; i++) {
            Isle.Sight sight = sights.get(i);
            places[i] = new int[] {
                Math.clamp(ChartArt.pixelX(sight.x()), 9, ChartArt.SIDE - 10),
                Math.clamp(ChartArt.pixelY(sight.z()), 9, ChartArt.SIDE - 10)
            };
        }
        for (int round = 0; round < 12; round++) {
            for (int i = 0; i < places.length; i++) {
                for (int j = 0; j < places.length; j++) {
                    int dx = places[i][0] - places[j][0];
                    int dy = places[i][1] - places[j][1];
                    boolean fixed = sights.get(i).mark() == Isle.Mark.WYSPA;
                    if (i != j && !fixed && Math.abs(dx) < 10 && Math.abs(dy) < 10) {
                        if (Math.abs(dx) > Math.abs(dy)) {
                            places[i][0] += dx > 0 ? 1 : -1;
                        } else {
                            places[i][1] += dy > 0 || dy == 0 && i > j ? 1 : -1;
                        }
                    }
                }
            }
        }
        return places;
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
                ChartMarks.mark(pen, sight.mark(), places[i][0], places[i][1]);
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

    /** The name of an island below its land, a word in a line. */
    private void name(MapLetters.Pen pen, Island island) {
        int top = sea.under(island, 2);
        for (String word : island.label.toUpperCase(Locale.ROOT).split(" ")) {
            int width = MapLetters.width(word);
            int left = Math.clamp(ChartArt.pixelX(island.x) - width / 2, 6, ChartArt.SIDE - 6 - width);
            MapLetters.write(pen, word, left, top, ChartArt.mix(island.colour, 0xFFFFFF, 0.25), 0x1A2036);
            top += MapLetters.HEIGHT + 3;
        }
    }
}
