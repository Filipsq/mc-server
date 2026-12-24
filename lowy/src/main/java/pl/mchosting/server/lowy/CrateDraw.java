package pl.mchosting.server.lowy;

import java.util.List;
import java.util.Set;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * Draws the things of a crate on a {@link CrateStage}: the chest, its key, cards, lights and words. The pictures are made
 * by {@code resourcepack/lowy_skrzynki_art.py}. Pure.
 */
final class CrateDraw {

    /** Crates with a look of their own in the resource pack; others look like the first one. */
    static final List<String> LOOKS = List.of("drewniana", "zlota", "diamentowa");

    /** The chest is this many blocks large. */
    static final float CHEST = CrateStands.SIZE;

    /** Where the key goes in: the middle of the lock. */
    static final Vector3fc LOCK = new Vector3f(0, CHEST * 8.7f / 16, CHEST * 7 / 16);

    private static final String CARDS = "lowy/karty/";
    private static final String CHESTS = "lowy/skrzynia/";
    /** The hinge of the lid: the upper back edge of the body. */
    private static final Vector3fc HINGE = new Vector3f(0, CHEST * 9 / 16, -CHEST * 6 / 16);

    /** Letters for the words around the cards, from the largest; {@link #middle} is how high their middle is. */
    static final String LARGE = "legendy_scena/duzy";

    static final String MEDIUM = "legendy_scena/sredni";

    /** The size of the words on a card, for a card one block large, as in lowy_skrzynki_art.py. */
    private static final float CARD_TEXT = .15f;

    /** The words on a card stand this far before it. */
    private static final float BEFORE_CARD = .024f;

    /** Blocks in a pixel of the game's texts. */
    private static final float PIXEL = 1 / 40f;

    /** Takes back what the picture of a letter is wider than the letter. */
    private static final char BACK = 0xF800;

    private static final Set<Integer> LETTERS = Set.copyOf(
            ("ABCDEFGHIJKLMNOPQRSTUVWXYZĄĆĘŁŃÓŚŹŻabcdefghijklmnopqrstuvwxyząćęłńóśźż0123456789 .,:!?'-–/×+%()•▲„”")
                    .chars()
                    .boxed()
                    .toList());

    private final CrateStage stage;
    private final String look;

    CrateDraw(CrateStage stage, String crate) {
        this.stage = stage;
        this.look = look(crate);
    }

    static String look(String crate) {
        return LOOKS.contains(crate) ? crate : LOOKS.getFirst();
    }

    CrateStage stage() {
        return stage;
    }

    /** Whether the fonts of the stage have this letter. */
    static boolean known(int letter) {
        return LETTERS.contains(letter);
    }

    // ---- the chest ----

    /** The chest standing on its foot: {@code wide} and {@code high} squash it, {@code lid} is how far it is open. */
    void chest(CratePlace foot, float lid, float wide, float high) {
        Vector3f size = new Vector3f(wide, high, wide);
        Quaternionf open = new Quaternionf().rotationX((float) Math.toRadians(-lid));
        stage.model("korpus", CHESTS + look + "_korpus", CrateStage.PLAIN, part(foot, size, new Quaternionf()));
        stage.model("wieko", CHESTS + look + "_wieko", CrateStage.PLAIN, part(foot, size, open));
    }

    private static CratePose part(CratePlace foot, Vector3f squash, Quaternionf open) {
        // The model is drawn around its middle; the lid turns on the hinge before the chest is squashed.
        Vector3f middle =
                open.transform(new Vector3f(0, CHEST / 2, 0).sub(HINGE)).add(HINGE);
        CratePlace at = foot.moved(middle.x * squash.x, middle.y * squash.y, middle.z * squash.z);
        return new CratePose(
                new Vector3f(at.at()), new Quaternionf(at.turn()), new Vector3f(squash).mul(CHEST * foot.size()), open);
    }

    void key(CratePlace at) {
        stage.model("klucz", CARDS + "klucz_" + look, CrateStage.PLAIN, at.pose());
    }

    // ---- flat things ----

    void flat(String key, String picture, int colour, Vector3fc at, float wide, float high) {
        stage.model(
                key,
                CARDS + picture,
                colour,
                CratePose.flat(new Vector3f(at), new Quaternionf(), new Vector3f(wide, high, 1)));
    }

    /** The plate of the board, a pointer: pictures that stand on a place. */
    void flat(String key, String picture, CratePlace at) {
        stage.model(key, CARDS + picture, CrateStage.PLAIN, at.flat());
    }

    /** The dark plate of the crate's board. */
    void plate(String key, CratePlace at) {
        flat(key, "tablica_" + look, at);
    }

    /** A light in a colour, turned by {@code roll} degrees. */
    void light(String key, String picture, int colour, Vector3fc at, float wide, float high, float roll) {
        stage.model(
                key,
                CARDS + "s_" + picture,
                colour,
                CratePose.flat(
                        new Vector3f(at),
                        new Quaternionf().rotationZ((float) Math.toRadians(roll)),
                        new Vector3f(wide, high, 1)));
    }

    void light(String key, String picture, int colour, Vector3fc at, float size) {
        light(key, picture, colour, at, size, size, 0);
    }

    // ---- cards ----

    /** The front of a card; the words are left out while it is too small to read them. */
    void card(String key, CrateCard card, CratePlace at, boolean words) {
        flat(key, card.kind().id() + "_" + card.rank().id(), at);
        if (words) {
            String large = card.big().length() < 4 ? "duzy_a" : card.big().length() < 5 ? "duzy_b" : "duzy_c";
            stage.words(
                    key + "t",
                    List.of(
                            line("lowy_karty/" + large, card.big(), CrateStage.PLAIN),
                            line("lowy_karty/opis", card.small(), CrateStage.PLAIN),
                            line(
                                    "lowy_karty/szansa",
                                    card.percent(),
                                    card.rank().words())),
                    1,
                    at.moved(0, 0, BEFORE_CARD).sized(CARD_TEXT).pose());
        }
    }

    void back(String key, CratePlace at) {
        flat(key, "tyl_" + look, at);
    }

    /**
     * A card turned around itself: either its front or its back is towards the {@code eye}, and nobody sees a picture
     * from behind.
     */
    void turning(String key, CrateCard card, CratePlace at, float degrees, Vector3fc eye, boolean words) {
        CratePlace turned = at.aside(degrees);
        if (faces(turned, eye)) {
            card(key, card, turned, words);
        } else {
            back(key, turned.aside(180));
        }
    }

    /** A card that whirls through the air and shows only its back, from both sides. */
    void whirling(String key, CratePlace at, float degrees, Vector3fc eye) {
        CratePlace turned = at.aside(degrees);
        back(key, faces(turned, eye) ? turned : turned.aside(180));
    }

    private static boolean faces(CratePlace flat, Vector3fc eye) {
        return flat.turn().transform(new Vector3f(0, 0, 1)).dot(new Vector3f(eye).sub(flat.at())) > 0;
    }

    // ---- words ----

    /** One line with its middle at a place, in one of the sizes of letters. */
    void words(String key, String font, String text, int colour, float alpha, CratePlace at) {
        stage.words(
                key,
                List.of(line(font, text, colour)),
                alpha,
                at.moved(0, -middle(font) * PIXEL, 0).pose());
    }

    /** How many pixels the middle of the letters is over the foot of the text. */
    private static int middle(String font) {
        return font.equals(LARGE) ? 26 : 15;
    }

    private static CrateStage.Line line(String font, String text, int colour) {
        StringBuilder out = new StringBuilder();
        text.codePoints()
                .filter(CrateDraw::known)
                .forEach(letter -> out.appendCodePoint(letter).append(BACK));
        return new CrateStage.Line(font, out.toString(), colour);
    }

    // ---- colours and numbers ----

    /** A colour mixed with white: 0 leaves it, 1 is white. */
    static int pale(int colour, float white) {
        int out = 0;
        for (int shift = 16; shift >= 0; shift -= 8) {
            int part = colour >> shift & 255;
            out |= Math.round(part + (255 - part) * white) << shift;
        }
        return out;
    }

    /** How far {@code t} is on its way from {@code start} to {@code end}, 0 to 1. */
    static float way(float t, float start, float end) {
        return Math.clamp((t - start) / (end - start), 0f, 1f);
    }

    /** Slow at both ends. */
    static float smooth(float k) {
        return k * k * (3 - 2 * k);
    }

    /** Fast first, slow at the end. */
    static float out(float k, double strength) {
        return (float) (1 - Math.pow(1 - k, strength));
    }

    /** Slow first. */
    static float in(float k, double strength) {
        return (float) Math.pow(k, strength);
    }

    /** Swings over its end and comes back. */
    static float back(float k, float strength) {
        float left = k - 1;
        return 1 + left * left * ((strength + 1) * left + strength);
    }

    static Vector3f mix(Vector3fc from, Vector3fc to, float k) {
        return from.lerp(to, k, new Vector3f());
    }
}
