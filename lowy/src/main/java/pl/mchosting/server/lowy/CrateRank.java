package pl.mchosting.server.lowy;

import java.util.Locale;

/** How rare a reward of a crate is, by its chance: the look of its card and how much noise it makes. */
enum CrateRank {
    ZWYKLA("Zwykła", 0xA9C2F2, 0xD5E3FF, 0xA9C2F2, 8),
    RZADKA("Rzadka", 0x5FE0FF, 0x9AF0FF, 0x5FE0FF, 14),
    EPICKA("Epicka", 0xC878FF, 0xE6B8FF, 0xD08CFF, 20),
    LEGENDARNA("Legendarna", 0xFFC83C, 0xFFE07A, 0xFFD04A, 28);

    private final String displayName;
    private final int light;
    private final int words;
    private final int edge;
    private final int sparks;

    CrateRank(String displayName, int light, int words, int edge, int sparks) {
        this.displayName = displayName;
        this.light = light;
        this.words = words;
        this.edge = edge;
        this.sparks = sparks;
    }

    /** @param chance from 0 to 1 */
    static CrateRank of(double chance) {
        if (chance >= .15) {
            return ZWYKLA;
        }
        if (chance >= .05) {
            return RZADKA;
        }
        return chance >= .02 ? EPICKA : LEGENDARNA;
    }

    /** As in the names of the pictures in the resource pack. */
    String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    String displayName() {
        return displayName;
    }

    /** The colour of the light around its card. */
    int light() {
        return light;
    }

    /** The colour of words about it. */
    int words() {
        return words;
    }

    /** A quieter colour for the small words on its tile. */
    int pale() {
        return CrateDraw.pale(edge, .45f);
    }

    /** Sparks that fly when its card is shown. */
    int sparks() {
        return sparks;
    }

    /** Worth a longer show. */
    boolean great() {
        return this == EPICKA || this == LEGENDARNA;
    }
}
