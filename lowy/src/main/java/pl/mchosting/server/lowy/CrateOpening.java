package pl.mchosting.server.lowy;

import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Supplier;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * The show of opening a crate, tick by tick, after the film Fiq said yes to (2026-12-24): a key flies into the lock, the
 * crate trembles and bursts open, and the cards come out of it. {@link OneCrate} has a row of cards that slows down,
 * {@link ManyCrates} lays them down and turns them over. Pure: what is drawn at a tick depends on that tick alone, so one
 * can jump in it.
 */
abstract sealed class CrateOpening permits OneCrate, ManyCrates {

    /** Where the hunter watches from, and what they look at. */
    static final Vector3fc CAMERA = new Vector3f(0, 3.7f, 7.9f);

    static final Vector3fc LOOK = new Vector3f(0, 3.62f, 0);

    /** Ticks in which the camera gets there. */
    static final int ARRIVES = 15;

    /** The light that comes out of the crates. */
    private static final Map<String, Integer> LIGHTS =
            Map.of("drewniana", 0xE0A060, "zlota", 0xFFC83C, "diamentowa", 0x64F0FF);

    /** How far from the eyes the dark sheets are: one behind the crate, one before everything. */
    private static final float BEHIND = CAMERA.z() + 1.95f;

    private static final float BEFORE = .5f;
    /** How much of the view their pictures cover to each side, for a block of distance. */
    private static final float SEEN = 1.83f;
    /** Only this part of the frame is its picture, the rest is its border drawn out (lowy_skrzynki_art.py: _frame). */
    private static final float FRAME = 16 / 6.4f;

    /** At the end the cards fly there: into the hunter's pocket. */
    private static final Vector3fc POCKET = new Vector3f(1, 1.9f, 7.2f);

    protected final int light;
    private final int burst;

    protected CrateOpening(String crate, int burst) {
        this.light = LIGHTS.getOrDefault(crate, LIGHTS.get("drewniana"));
        this.burst = burst;
    }

    /**
     * The show for what was won in crates of one kind.
     *
     * @param others gives cards that run by, drawn like the real ones
     */
    static CrateOpening of(String crate, List<CrateCard> won, Supplier<CrateCard> others) {
        return won.size() == 1 ? new OneCrate(crate, won.getFirst(), others) : new ManyCrates(crate, won);
    }

    /** Draws tick {@code t}, from 0 to {@link #end}. */
    abstract void draw(CrateDraw draw, int t);

    /** From this tick on everything that was won is to be seen. */
    abstract int known();

    /** When the cards begin to fly away. */
    abstract int leaves();

    /** The last tick. */
    final int end() {
        return leaves() + 14;
    }

    /** The tick the show jumps to when the hunter skips at {@code t}: first to what they won, then to the end. */
    int skip(int t) {
        if (t < known() - 2) {
            return known() - 2;
        }
        return t < known() + 12 ? t : Math.max(t, leaves());
    }

    final int burst() {
        return burst;
    }

    // ---- what both shows have ----

    /** The key flies from the hand of the hunter into the lock and turns. */
    protected final void key(CrateDraw draw, int t, int from, int arrives, int turned) {
        if (t < from || t >= turned + 3) {
            return;
        }
        CrateStage stage = draw.stage();
        if (t == from) {
            stage.sound("klucz_leci", 1, 1);
        }
        Vector3f hand = new Vector3f(1.9f, 1.9f, 4.9f);
        Vector3f near = new Vector3f(CrateDraw.LOCK).add(0, 0, 1.75f);
        float way = CrateDraw.smooth(CrateDraw.way(t, from, arrives));
        float arc = (float) Math.sin(way * Math.PI);
        Vector3f at = CrateDraw.mix(hand, near, way).add(-1.2f * arc, 1.1f * arc, 0);
        if (t >= arrives) {
            at.set(near).add(0, 0, -.72f * CrateDraw.out(CrateDraw.way(t, arrives, arrives + 3), 3));
        }
        float spin = -540 * (1 - CrateDraw.out(CrateDraw.way(t, from, arrives), 2));
        float twist = 90 * CrateDraw.smooth(CrateDraw.way(t, arrives + 4, turned));
        float size = 1.35f
                * CrateDraw.back(CrateDraw.way(t, from, from + 6), 1.7f)
                * (1 - CrateDraw.in(CrateDraw.way(t, turned, turned + 3), 2));
        draw.key(CratePlace.at(at)
                .rolled(-twist)
                .aside(180 + spin)
                .leaning(-25 * (1 - way))
                .sized(size));
        if (t < arrives) {
            stage.bits(CrateStage.Bits.STARS, at.add(0, 0, .4f), 2, new Vector3f(.12f), .01f);
        }
        if (t == arrives + 2) {
            stage.sound("klucz_wchodzi", 1, 1);
            stage.bits(
                    CrateStage.Bits.SPLINTERS,
                    new Vector3f(CrateDraw.LOCK).add(0, 0, .4f),
                    8,
                    new Vector3f(.15f),
                    .25f);
        }
        if (t == arrives + 5) {
            stage.sound("klucz_obrot", 1, 1);
        }
    }

    /**
     * The whole screen around the show gets dark, and light again before the end. The frame is before the eyes, so this
     * waits until they are there.
     */
    protected final void night(CrateDraw draw, int t, int deep) {
        float dark = Math.min(CrateDraw.way(t, ARRIVES - 1, ARRIVES + 6), CrateDraw.way(-t, 4 - end(), 12 - end()));
        if (dark <= 0) {
            return;
        }
        int level = Math.min(deep, (int) (dark * (deep + 1)));
        sheet(draw, "zaslona", "noc" + level, BEHIND, 1);
        sheet(draw, "winieta", "winieta" + level, BEFORE, FRAME);
    }

    /** A dark sheet across the look of the hunter, {@code far} away; sheets at any distance cover the same picture. */
    private static void sheet(CrateDraw draw, String key, String picture, float far, float drawn) {
        float down = (CAMERA.y() - LOOK.y()) / (CAMERA.z() - LOOK.z());
        Vector3f at = new Vector3f(0, CAMERA.y() - down * far, CAMERA.z() - far);
        draw.flat(key, picture, CrateStage.PLAIN, at, drawn * SEEN * far, drawn * SEEN * far);
    }

    /** The crate: it trembles, light comes through the gap, the lid springs up, and in the end it closes. */
    protected final void crate(CrateDraw draw, int t) {
        int closes = leaves() + 6;
        CratePlace foot = CratePlace.at(0, 0, 0);
        float wide = 1;
        float high = 1;
        float lid = 0;
        if (t >= burst - 16 && t < burst) {
            float fear = CrateDraw.in(CrateDraw.way(t, burst - 14, burst - 2), 2);
            int side = t % 2 == 0 ? -1 : 1;
            foot = CratePlace.at(.05f * fear * side, 0, 0).rolled(1.6f * fear * side);
            lid = 3.5f * fear * (side > 0 ? 1 : .55f);
            draw.light(
                    "szpara",
                    fear > .25f ? "blask" : "blask_b",
                    CrateDraw.pale(light, .4f),
                    new Vector3f(0, CrateDraw.CHEST * 9.2f / 16, 1.5f),
                    1.9f * fear + .2f,
                    .55f * fear + .05f,
                    0);
            float ducks = CrateDraw.smooth(CrateDraw.way(t, burst - 5, burst));
            high = 1 - .16f * ducks;
            wide = 1 + .08f * ducks;
            int left = burst - t;
            if (left == 14 || left == 10 || left == 7 || left == 4 || left == 2) {
                draw.stage().sound("drzenie", .5f + .5f * fear, .8f + .5f * fear);
            }
        } else if (t >= burst) {
            int since = t - burst;
            lid = 112 * CrateDraw.back(Math.min(1, since / 7f), 2.6f);
            float swing = (float) (Math.exp(-since * .32) * Math.cos(since * 1.15));
            high = 1 + .2f * swing;
            wide = 1 - .09f * swing;
            foot = CratePlace.at(0, .55f * (float) Math.sin(Math.PI * Math.min(1, since / 6f)), 0);
            lid *= 1 - CrateDraw.smooth(CrateDraw.way(t, closes, closes + 7));
        }
        draw.chest(foot, lid, wide, high);
    }

    /** The moment the crate bursts open. */
    protected final void blast(CrateDraw draw, int t, float large) {
        int since = t - burst;
        if (since < 0) {
            return;
        }
        if (since == 0) {
            CrateStage stage = draw.stage();
            stage.sound("wybuch", 1, 1);
            stage.bits(
                    CrateStage.Bits.SPARKS,
                    new Vector3f(0, 3, -.2f),
                    Math.round(22 * large),
                    new Vector3f(.7f, .2f, .3f),
                    .16f);
            stage.bits(
                    CrateStage.Bits.STARS,
                    new Vector3f(0, 3.2f, .3f),
                    Math.round(20 * large),
                    new Vector3f(1, .5f, .5f),
                    .02f);
        }
        if (since < 12) {
            float gone = since / 12f;
            draw.light(
                    "blysk",
                    since < 5 ? "blask" : since < 9 ? "blask_b" : "blask_c",
                    CrateDraw.pale(light, since < 4 ? .55f : .2f),
                    new Vector3f(0, 3.1f, 1.7f),
                    (2 + CrateDraw.out(gone, 3) * 5.5f * large) * (1 - .35f * CrateDraw.in(gone, 2)));
        }
        if (since < 11) {
            draw.light(
                    "fala",
                    ring(since / 4),
                    CrateDraw.pale(light, .4f),
                    new Vector3f(0, 2.9f, 1.75f),
                    .6f + CrateDraw.out(since / 11f, 3) * 5.4f * large);
        }
    }

    /** The light that stands over the open crate until {@code fades}. */
    protected final void glow(CrateDraw draw, int t, int fades) {
        float strong = Math.min(
                CrateDraw.out(CrateDraw.way(t, burst + 1, burst + 9), 3), 1 - CrateDraw.way(t, fades, fades + 8));
        if (strong <= 0) {
            return;
        }
        float breath = 1 + .05f * (float) Math.sin(t * .7);
        draw.light(
                "slup",
                strong > .6f ? "slup" : "slup_b",
                CrateDraw.pale(light, .25f),
                new Vector3f(0, 2.35f + 3.6f * strong, -.5f),
                1.75f * breath,
                3.6f * strong,
                0);
        draw.light(
                "wnetrze",
                "blask",
                CrateDraw.pale(light, .45f),
                new Vector3f(0, 2.75f, .4f),
                2.6f * strong * breath,
                strong,
                0);
    }

    /** Sparks that fly out from a place, {@code far} blocks, and go out after about {@code life} ticks. */
    protected static void sparks(
            CrateDraw draw, String key, float since, Vector3fc from, int colour, int count, float far, int life) {
        if (since < 0 || since > life * 1.2f) {
            return;
        }
        Random dice = new Random(key.hashCode());
        for (int i = 0; i < count; i++) {
            double angle = 2 * Math.PI * (i + dice.nextFloat() * .7) / count;
            float reach = far * (.65f + .5f * dice.nextFloat());
            float before = .2f + .5f * dice.nextFloat();
            float gone = since / (life * (.7f + .5f * dice.nextFloat()));
            float large = .6f + dice.nextFloat();
            float white = .35f * dice.nextFloat();
            if (gone >= 1) {
                continue;
            }
            float way = reach * CrateDraw.out(gone, 3);
            draw.light(
                    key + i,
                    "iskra",
                    CrateDraw.pale(colour, white),
                    new Vector3f(
                                    (float) Math.cos(angle) * way,
                                    (float) Math.sin(angle) * way - .9f * gone * gone,
                                    before)
                            .add(from),
                    .075f * far * large * (1 - CrateDraw.in(gone, 3)),
                    .075f * far * large * (1 - CrateDraw.in(gone, 3)),
                    since * 9 * (i % 2 == 0 ? -1 : 1));
        }
    }

    /** The looks of a ring that runs out and fades. */
    protected static String ring(int look) {
        return look <= 0 ? "fala" : look == 1 ? "fala_b" : "fala_c";
    }

    /** From where a card is to the pocket of the hunter. */
    protected static Vector3f leaving(Vector3fc at, float gone) {
        return CrateDraw.mix(at, POCKET, gone);
    }
}
