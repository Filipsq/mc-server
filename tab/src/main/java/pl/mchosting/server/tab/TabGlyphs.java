package pl.mchosting.server.tab;

import java.util.List;
import java.util.Optional;

/**
 * Characters of the font {@code mchosting:tab} from the resource pack ({@code
 * resourcepack/tab_art.py}): the logo frames, rank badges and game icons. Plain Java, no Bukkit.
 */
final class TabGlyphs {

    static final String FONT = "mchosting:tab";
    static final int LOGO_FRAMES = 12;

    private static final char LOGO_FIRST = '';
    private static final char BADGE_FIRST = '';
    private static final char ICON_FIRST = '';

    /** Rank ids in the order of the badges in the picture (the Rank enum of rangi, no Gracz). */
    private static final List<String> BADGES =
            List.of("wlasciciel", "admin", "moderator", "pomocnik", "budowniczy", "tworca", "zasluzony");

    /** Mode ids of {@code PlayerActivity} in the order of the icons, then the cup and the crown. */
    private static final List<String> ICONS = List.of("hub", "lowy", "smecz", "legendy", "las", "minigry");

    static final char CUP = (char) (ICON_FIRST + 6);
    static final char CROWN = (char) (ICON_FIRST + 7);

    private TabGlyphs() {}

    static char logo(int frame) {
        return (char) (LOGO_FIRST + Math.floorMod(frame, LOGO_FRAMES));
    }

    static Optional<Character> badge(String rankId) {
        int index = BADGES.indexOf(rankId);
        return index < 0 ? Optional.empty() : Optional.of((char) (BADGE_FIRST + index));
    }

    static Optional<Character> icon(String modeId) {
        int index = ICONS.indexOf(modeId);
        return index < 0 ? Optional.empty() : Optional.of((char) (ICON_FIRST + index));
    }

    /** MiniMessage for one picture of the font, in white (so it keeps its colours) and without shadow. */
    static String mini(char glyph) {
        return "<font:" + FONT + "><white><!shadow>" + glyph + "</white></font>";
    }
}
