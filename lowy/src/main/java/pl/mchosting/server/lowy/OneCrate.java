package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * One crate: its cards run by in a bow, slower and slower, and the one that was won stays in the middle and comes near,
 * with its name and its chance. Pure.
 */
final class OneCrate extends CrateOpening {

    private static final int BURST = 44;
    private static final int GO = BURST + 5;
    /** So many cards run by before the one that stays. */
    static final int PASS = 30;

    static final int STOP = GO + 84;
    /** Cards after it, so that the bow is full when it stops. */
    private static final int AFTER = 8;

    /** How far away from the middle one still sees a card, in cards. */
    private static final float SEEN = 4.4f;

    /** The bow: how far apart its cards are, how wide it is and where its middle is. */
    private static final float DEGREES = 24;

    private static final float BOW = 3.55f;
    private static final Vector3fc MIDDLE = new Vector3f(0, 4.72f, 3.15f);
    private static final float CARD = 2.35f;
    /** Where the card that was won comes to. */
    private static final Vector3fc FRONT = new Vector3f(0, 3.86f, 4.35f);

    private final CrateCard won;
    private final List<CrateCard> row = new ArrayList<>();
    /** When the card that was won comes near, and when it leaves. */
    private final int comes;

    private final int leaves;

    OneCrate(String crate, CrateCard won, Supplier<CrateCard> others) {
        super(crate, BURST);
        this.won = won;
        for (int i = 0; i < PASS + AFTER; i++) {
            row.add(i == PASS ? won : others.get());
        }
        CrateRank rank = won.rank();
        comes = STOP + (rank == CrateRank.LEGENDARNA ? 26 : rank.great() ? 14 : 8);
        leaves = comes + (rank == CrateRank.LEGENDARNA ? 54 : 44);
    }

    @Override
    int known() {
        return comes;
    }

    @Override
    int leaves() {
        return leaves;
    }

    /** Where the middle of the row is at a tick, in cards. */
    static float position(int t) {
        return PASS * CrateDraw.out(CrateDraw.way(t, GO, STOP), 3.4);
    }

    @Override
    void draw(CrateDraw draw, int t) {
        key(draw, t, 7, 23, 31);
        night(draw, t, won.rank() == CrateRank.LEGENDARNA && t >= STOP ? 3 : 2);
        crate(draw, t);
        blast(draw, t, 1);
        glow(draw, t, STOP + 4);
        if (t >= GO && t < comes + 3) {
            row(draw, t);
        }
        if (t >= comes) {
            prize(draw, t);
        }
    }

    private void row(CrateDraw draw, int t) {
        CrateStage stage = draw.stage();
        float middle = position(t);
        int nearest = (int) (middle + .5f);
        boolean next = t > GO && t <= STOP && nearest != (int) (position(t - 1) + .5f);
        if (next) {
            stage.sound("tik", .5f + .5f * CrateDraw.way(t, GO, STOP), .8f + .5f * nearest / PASS);
        }
        if (t == STOP) {
            stage.sound("stop", 1, 1);
        }
        boolean great = won.rank().great();
        if (great && t >= STOP + 8 && t < comes && (t - STOP) % 4 == 0) {
            float near = CrateDraw.way(t, STOP, comes);
            stage.sound("napiecie", .6f + .4f * near, .8f + .7f * near);
        }
        float risen = CrateDraw.out(CrateDraw.way(t, GO, GO + 9), 3);
        float fallen = CrateDraw.smooth(CrateDraw.way(t, STOP + 1, STOP + 8));
        for (int i = Math.max(0, nearest - 5); i < Math.min(row.size(), nearest + 6); i++) {
            float aside = i - middle;
            if (Math.abs(aside) <= SEEN && (i != PASS || t < comes)) {
                // Eleven cards are to be seen at most, so every eleventh is the same thing for the game.
                card(draw, "r" + i % 11, i, aside, risen, fallen, t);
            }
        }
        float points = CrateDraw.out(CrateDraw.way(t, GO + 6, GO + 12), 3) * (1 - CrateDraw.way(t, STOP + 2, STOP + 6));
        if (points > 0) {
            Vector3f at = new Vector3f(MIDDLE).add(0, 1.45f + (next ? .12f : 0), .18f);
            draw.flat("wskaznik", "wskaznik", CrateStage.PLAIN, at, .72f * points, .72f * points);
        }
    }

    private void card(CrateDraw draw, String key, int index, float aside, float risen, float fallen, int t) {
        double angle = Math.toRadians(DEGREES * aside);
        Vector3f at = new Vector3f((float) Math.sin(angle) * BOW, 0, ((float) Math.cos(angle) - 1) * BOW).add(MIDDLE);
        CratePlace place = CratePlace.at(CrateDraw.mix(new Vector3f(0, 2.6f, .2f), at, risen))
                .aside(DEGREES * aside);
        float size = CARD
                * CrateDraw.smooth(Math.clamp((SEEN - Math.abs(aside)) / 1.3f, 0, 1))
                * (1 + .13f * CrateDraw.smooth(Math.clamp(1 - Math.abs(aside) * 1.2f, 0, 1)));
        if (index != PASS) {
            // The others fall back into the crate.
            Vector3f down = CrateDraw.mix(place.at(), new Vector3f(0, 2.3f, .1f), fallen);
            place = new CratePlace(down, place.turn(), 1);
            size *= 1 - fallen;
        } else {
            size *= 1 + .1f * fallen;
            float waits = CrateDraw.way(t, STOP + 8, comes);
            if (won.rank().great() && waits > 0) {
                int side = t % 2 == 0 ? -1 : 1;
                place = place.moved(.035f * waits * side, 0, .25f * waits).rolled(2.1f * waits * side);
                draw.light(
                        "aura",
                        "blask",
                        won.rank().light(),
                        new Vector3f(MIDDLE).add(0, 0, -.05f),
                        1.5f + 1.3f * waits + .12f * (t % 2),
                        2 + 1.3f * waits,
                        0);
            }
        }
        draw.card(key, row.get(index), place.sized(Math.max(.001f, size * risen)), size * risen > .8f);
    }

    private void prize(CrateDraw draw, int t) {
        CrateRank rank = won.rank();
        boolean best = rank == CrateRank.LEGENDARNA;
        CrateStage stage = draw.stage();
        int since = t - comes;
        float gone = CrateDraw.in(CrateDraw.way(t, leaves, end()), 2);
        Vector3f at = leaving(CrateDraw.mix(MIDDLE, FRONT, CrateDraw.out(Math.min(1, since / 10f), 3)), gone);
        if (since == 0) {
            stage.sound("nagroda_" + rank.id(), 1, 1);
            stage.bits(
                    CrateStage.Bits.SPARKS,
                    new Vector3f(0, 3.9f, 2.2f),
                    rank.sparks(),
                    new Vector3f(.8f, .8f, .2f),
                    .16f);
        }
        lights(draw, t, since, at);
        sparks(draw, "isk", since - 1, at, rank.light(), rank.sparks(), 2.9f, 16);
        if (best) {
            sparks(draw, "isl", since - 9, at, CrateStage.PLAIN, 16, 2.4f, 22);
        }
        float size = CARD * 1.02f * (1 + .18f * (float) Math.exp(-since * .25)) * (1 - gone);
        float spin = 360 * (1 - CrateDraw.out(Math.min(1, since / 16f), 3));
        draw.turning("win", won, CratePlace.at(at).sized(Math.max(.001f, size)), spin, CAMERA, gone < .5f);
        float shown = CrateDraw.way(t, comes + 5, comes + 12);
        if (shown > 0 && t < leaves + 2) {
            float words = CrateDraw.back(shown, 2.2f) * (1 - CrateDraw.in(CrateDraw.way(t, leaves - 3, leaves + 2), 2));
            words(draw, "nazwa", CrateDraw.LARGE, won.title(), rank.words(), 5.60f, .46f * words);
            words(draw, "opis", CrateDraw.MEDIUM, won.story(), CrateStage.PLAIN, 2.36f, .38f * words);
            words(
                    draw,
                    "rzadkosc",
                    CrateDraw.MEDIUM,
                    rank.displayName() + "  –  szansa " + won.percent(),
                    rank.words(),
                    1.94f,
                    .34f * words);
        }
    }

    private static void words(
            CrateDraw draw, String key, String font, String text, int colour, float height, float size) {
        draw.words(key, font, text, colour, 1, CratePlace.at(0, height, 4.4f).sized(Math.max(.001f, size)));
    }

    private void lights(CrateDraw draw, int t, int since, Vector3fc card) {
        CrateRank rank = won.rank();
        int colour = rank.light();
        boolean great = rank.great();
        if (t < leaves + 4) {
            float strong = CrateDraw.smooth(Math.min(1, since / 6f)) * (1 - CrateDraw.way(t, leaves - 2, leaves + 4));
            Vector3f behind = new Vector3f(card).add(0, 0, -.35f);
            draw.light("aura", strong > .5f ? "blask" : "blask_b", colour, behind, 2.3f * strong, 2.6f * strong, 0);
            if (rank != CrateRank.ZWYKLA) {
                float rays = (great ? 3.4f : 2.5f) * strong;
                draw.light(
                        "promienie",
                        strong > .5f ? "promienie" : "promienie_b",
                        CrateDraw.pale(colour, .3f),
                        behind.add(0, 0, -.1f),
                        rays,
                        rays,
                        t * 1.6f);
            }
            if (great) {
                draw.light(
                        "promienie2",
                        "promienie_b",
                        colour,
                        behind.add(0, 0, -.1f),
                        4.3f * strong,
                        4.3f * strong,
                        -t * 1.1f);
            }
        }
        if (since < 14) {
            draw.light(
                    "fala2",
                    ring(since / 5),
                    CrateDraw.pale(colour, .4f),
                    new Vector3f(card).add(0, 0, -.3f),
                    .5f + CrateDraw.out(since / 14f, 3) * (rank == CrateRank.LEGENDARNA ? 5 : 3.4f));
        }
        if (great && since < 5) {
            draw.light(
                    "blysk2",
                    since < 2 ? "blask" : since < 4 ? "blask_b" : "blask_c",
                    CrateDraw.pale(colour, .7f),
                    new Vector3f(card).add(0, 0, .3f),
                    4.6f - .3f * since);
        }
    }
}
