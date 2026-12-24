package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * Several crates at once: their cards fly out face down, lie down in rows and turn over one after the other, the rarest
 * one last. Pure.
 */
final class ManyCrates extends CrateOpening {

    /** More would not fit into the picture. */
    static final int MOST = 10;

    private static final int BURST = 40;
    private static final int IN_ROW = 5;
    /** Ticks a card takes to fly to its place, and to turn over. */
    private static final int FLIES = 15;

    private static final int TURNS = 8;
    /** How long a card holds the hunter's breath before it turns. */
    private static final int WAITS = 9;

    private static final int LAST_WAITS = 16;

    private final List<CrateCard> won;
    private final List<Vector3f> spots = new ArrayList<>();
    private final float size;
    /** When each card turns over, and which one is the last. */
    private final int[] turns;

    private final int last;
    private final int known;

    ManyCrates(String crate, List<CrateCard> won) {
        super(crate, BURST);
        if (won.isEmpty() || won.size() > MOST) {
            throw new IllegalArgumentException("Too many crates: " + won.size());
        }
        this.won = List.copyOf(won);
        boolean one = won.size() <= IN_ROW;
        size = one ? 2.45f : 2;
        for (int i = 0; i < won.size(); i++) {
            int row = i / IN_ROW;
            int across = Math.min(IN_ROW, won.size() - row * IN_ROW);
            float x = (i % IN_ROW - (across - 1) / 2f) * (one ? 1.84f : 1.52f);
            spots.add(new Vector3f(x, one ? 3.92f : 4.98f - 1.97f * row, 3.35f));
        }
        last = IntStream.range(0, won.size())
                .boxed()
                .min(Comparator.comparingDouble((Integer i) -> won.get(i).chance()))
                .orElseThrow();
        turns = new int[won.size()];
        int at = BURST + 5 + 2 * (won.size() - 1) + FLIES;
        for (int i = 0; i < won.size(); i++) {
            if (i != last) {
                at = turn(i, at);
            }
        }
        turn(last, at);
        known = turns[last] + TURNS / 2;
    }

    /** Plans when a card turns after the one before is done; gives when it is done itself. */
    private int turn(int index, int free) {
        CrateRank rank = won.get(index).rank();
        int wait = switch (rank) {
            case ZWYKLA -> 0;
            case RZADKA -> 1;
            case EPICKA -> 9;
            case LEGENDARNA -> 12;
        };
        turns[index] = free + (index == last ? Math.max(wait + 8, LAST_WAITS) : wait);
        return turns[index] + (rank.great() ? 13 : 6);
    }

    /** When a card turns over. */
    int turnsAt(int index) {
        return turns[index];
    }

    @Override
    int known() {
        return known;
    }

    @Override
    int leaves() {
        return turns[last] + 12 + 46;
    }

    @Override
    void draw(CrateDraw draw, int t) {
        key(draw, t, 2, 18, 26);
        night(draw, t, 2);
        crate(draw, t);
        blast(draw, t, 1.15f);
        glow(draw, t, BURST + 44);
        for (int i = 0; i < won.size(); i++) {
            card(draw, t, i);
        }
        int done = turns[last] + 12;
        if (t == done) {
            draw.stage().sound("koniec", 1, 1);
        }
        if (t >= done && t < leaves()) {
            float shown = CrateDraw.back(CrateDraw.way(t, done, done + 7), 2);
            String count = won.size() + " " + CrateCard.counted(won.size(), "nagroda", "nagrody", "nagród") + "!";
            draw.words(
                    "nazwa",
                    CrateDraw.LARGE,
                    count,
                    CrateRank.LEGENDARNA.words(),
                    1,
                    CratePlace.at(0, won.size() <= IN_ROW ? 5.85f : 6.32f, 3.6f).sized(Math.max(.001f, .36f * shown)));
        }
    }

    private void card(CrateDraw draw, int t, int i) {
        int out = BURST + 2 + 2 * i;
        if (t < out) {
            return;
        }
        CrateStage stage = draw.stage();
        CrateCard card = won.get(i);
        CrateRank rank = card.rank();
        int turn = turns[i];
        if (t == out) {
            stage.sound("karta", .7f, .9f + .04f * i);
        }
        float flown = Math.min(1, (t - out) / (float) FLIES);
        float way = CrateDraw.out(flown, 2.4);
        float arc = 1.5f * (float) Math.sin(Math.PI * flown) * (1 - .3f * (i / IN_ROW));
        Vector3f at =
                CrateDraw.mix(new Vector3f(0, 2.5f, .2f), spots.get(i), way).add(0, arc, 0);
        float large = size * CrateDraw.back(Math.min(1, flown * 1.6f), 1.3f);
        boolean slow = rank.great() || i == last;
        float waits = CrateDraw.way(t, turn - (i == last ? LAST_WAITS : WAITS), turn);
        if (slow && waits > 0 && t < turn) {
            at.add(.03f * waits * (t % 2 == 0 ? -1 : 1), 0, .35f * waits);
            draw.light(
                    "blask" + i,
                    "blask",
                    CrateDraw.pale(rank.light(), .15f),
                    new Vector3f(at).add(0, 0, -.06f),
                    1.2f + .5f * waits,
                    1.6f + .5f * waits,
                    0);
            if ((t - turn) % 4 == 0) {
                stage.sound("napiecie", .4f + .5f * waits, .8f + .6f * waits);
            }
        }
        if (t == turn) {
            stage.sound("odkryj_" + rank.id(), .9f, 1);
        }
        if (t == turn + 4 && rank != CrateRank.ZWYKLA) {
            stage.bits(
                    CrateStage.Bits.STARS,
                    new Vector3f(at).add(0, 0, -.4f),
                    rank.sparks() / 2,
                    new Vector3f(.7f, .9f, .1f),
                    .02f);
        }
        float turned = CrateDraw.way(t, turn, turn + TURNS);
        if (turned > 0 && turned < 1) {
            at.add(new Vector3f(0, .12f, .75f).mul((float) Math.sin(Math.PI * turned)));
        }
        float gone = CrateDraw.in(CrateDraw.way(t, leaves() + i * .5f, end() - 1f), 2);
        at = leaving(at, gone);
        large *= 1 - gone;
        if (i == last && t >= turn) {
            float near = CrateDraw.smooth(CrateDraw.way(t, turn + 2, turn + 9));
            at.add(0, 0, .5f * near * (1 - gone));
            large *= 1 + .06f * near;
        }
        lights(draw, t, i, at);
        CratePlace place = CratePlace.at(at).sized(Math.max(.001f, large));
        float spin = (1 - way) * (i % 2 == 0 ? -420 : 420);
        if (t < turn) {
            // While it flies one sees only its back, or the hunter would know already.
            draw.whirling("k" + i, place, spin, CAMERA);
        } else {
            draw.turning("k" + i, card, place, 180 * (1 - CrateDraw.smooth(turned)), CAMERA, large > .8f);
        }
    }

    /** The light of a card that lies face up. */
    private void lights(CrateDraw draw, int t, int i, Vector3fc card) {
        CrateRank rank = won.get(i).rank();
        int colour = rank.light();
        int since = t - turns[i] - 3;
        if (since < 0 || t >= leaves()) {
            return;
        }
        float strong = CrateDraw.out(Math.min(1, since / 6f), 3) * (1 - CrateDraw.way(t, leaves() - 4f, leaves()));
        Vector3f behind = new Vector3f(card).add(0, 0, -.08f);
        float wide = size / 2;
        if (rank.great() || i == last) {
            draw.light(
                    "blask" + i,
                    since < 11 ? "blask" : "blask_b",
                    colour,
                    behind,
                    1.55f * wide * strong,
                    1.95f * wide * strong,
                    0);
        } else if (since < 6) {
            draw.light("blask" + i, "blask_b", colour, behind, 1.3f * wide * strong, 1.7f * wide * strong, 0);
        }
        if (!rank.great()) {
            return;
        }
        float rays = 2 * wide * strong;
        draw.light(
                "promienie" + i,
                "promienie_b",
                CrateDraw.pale(colour, .3f),
                new Vector3f(card).add(0, 0, -.12f),
                rays,
                rays,
                t * 1.7f);
        if (since < 12) {
            draw.light(
                    "fala" + i,
                    ring(since / 4),
                    CrateDraw.pale(colour, .4f),
                    new Vector3f(card).add(0, 0, .1f),
                    .4f + CrateDraw.out(since / 12f, 3) * 2.2f);
        }
        sparks(draw, "isk" + i + "_", since - 1, card, colour, rank == CrateRank.EPICKA ? 12 : 18, 1.7f, 16);
    }
}
