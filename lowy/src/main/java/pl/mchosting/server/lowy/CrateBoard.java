package pl.mchosting.server.lowy;

import java.util.List;
import java.util.Map;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * What a hunter sees who looks at a crate of the square: it opens a little, and over it stands a board with a card for
 * every reward and its chance. The board keeps its place and size in the picture, however far away the eyes are. Pure.
 *
 * @param name the name of the crate
 * @param foot the line under the cards: the price or the keys
 */
record CrateBoard(String crate, String name, List<CrateCard> cards, String foot) {

    /** The colours of the names over the crates. */
    static final Map<String, Integer> COLOURS =
            Map.of("drewniana", 0xFFD6A0, "zlota", 0xFFE07A, "diamentowa", 0xA6F6FF);

    /** So many cards in a row are as large as they can be. */
    private static final int ROOM = 6;

    /** The middle of the board is this many degrees over the height of the eyes. */
    static final float UP = 24;

    /** It is so many blocks before the crate, and at least that far from the eyes. */
    private static final float BEFORE = CrateDraw.CHEST / 2 + .35f;

    private static final float NEAREST = 2.2f;

    private static final float LID = 48;
    private static final int GLOW = 0xFFF0B0;

    CrateBoard {
        cards = List.copyOf(cards);
    }

    /** The line under the cards. */
    static String foot(int keys, long price) {
        if (keys > 0) {
            return "Masz " + Text.number(keys) + " " + CrateCard.counted(keys, "klucz", "klucze", "kluczy")
                    + "  –  kliknij, by otworzyć";
        }
        return "Kliknij, by otworzyć  –  " + Text.number(price) + " "
                + CrateCard.counted(price, "mcoin", "mcoiny", "mcoinów");
    }

    /**
     * Draws the crate and its board.
     *
     * @param eye where the hunter looks from
     * @param open how far the board is there, from 0 to 1
     * @param lift how high the crate floats
     */
    void draw(CrateDraw draw, Vector3fc eye, float open, float lift) {
        draw.chest(CratePlace.at(0, lift, 0), open <= 0 ? 0 : LID * CrateDraw.back(Math.min(1, open * 1.4f), 2), 1, 1);
        if (open <= 0) {
            return;
        }
        draw.light("wnetrze", "blask", GLOW, new Vector3f(0, 2.7f + lift, .5f), 2.3f * open, .9f * open, 0);
        float away = (float) Math.toDegrees(Math.atan2(eye.x(), eye.z()));
        float far = Math.max(NEAREST, (float) Math.hypot(eye.x(), eye.z()) - BEFORE);
        double up = Math.toRadians(UP);
        CratePlace middle = CratePlace.at(eye)
                .aside(away)
                .moved(0, (float) Math.sin(up) * far, (float) -Math.cos(up) * far)
                .leaning(UP * .8f);
        // It grows out of the crate.
        Vector3f mouth = new Vector3f(0, CrateDraw.CHEST * .6f + lift, .3f);
        float grown = CrateDraw.smooth(Math.min(1, open * 1.6f));
        float size = .95f * far * (open < 1 ? CrateDraw.back(open, 1.2f) : 1);
        CratePlace board = new CratePlace(CrateDraw.mix(mouth, middle.at(), grown), middle.turn(), size);
        draw.plate("tablica", board.moved(0, 0, -.012f * far / size).sized(.545f));
        if (open < .35f) {
            return;
        }
        float seen = CrateDraw.way(open, .5f, .9f);
        draw.words(
                "tytul",
                CrateDraw.MEDIUM,
                name,
                COLOURS.getOrDefault(crate, CrateStage.PLAIN),
                seen,
                board.moved(0, .271f, 0).sized(.098f));
        draw.words(
                "dol",
                CrateDraw.MEDIUM,
                foot,
                CrateStage.PLAIN,
                seen,
                board.moved(0, -.283f, 0).sized(.066f));
        int columns = (cards.size() + 1) / 2;
        float tight = Math.min(1, ROOM / (float) columns);
        // While everything grows the plate must not swallow the cards.
        float before = (open < 1 ? .03f : .004f) * far / size;
        for (int i = 0; i < cards.size(); i++) {
            int row = i / columns;
            int column = i % columns;
            int across = row == 0 ? columns : cards.size() - columns;
            float shown = open < 1 ? CrateDraw.way(open - .05f * tight * (row + column), .35f, .69f) : 1;
            if (shown <= 0) {
                continue;
            }
            float card = open < 1 ? CrateDraw.back(shown, 1.4f) : 1;
            draw.card(
                    "k" + i,
                    cards.get(i),
                    board.moved((column - (across - 1) / 2f) * .170f * tight, .108f - .236f * row, before)
                            .sized(.256f * tight * card),
                    card > .6f);
        }
    }
}
