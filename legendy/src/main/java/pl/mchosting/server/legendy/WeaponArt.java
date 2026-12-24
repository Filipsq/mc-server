package pl.mchosting.server.legendy;

import net.kyori.adventure.text.format.TextColor;
import org.bukkit.NamespacedKey;
import pl.mchosting.server.legendy.combat.Perk;
import pl.mchosting.server.legendy.combat.Rarity;
import pl.mchosting.server.legendy.combat.WeaponKind;
import pl.mchosting.server.legendy.combat.WeaponSpec;

/**
 * The windows of the weapons and the pictures laid over them, all characters of the font {@code
 * mchosting:legendy_bron}. Every number here mirrors {@code resourcepack/legendy_gui_weapons.py}. Prices, strength and
 * the plates of the tiles are those of the companions ({@link SquadArt}).
 */
final class WeaponArt {
    /** The windows (area "team" of legendy_gui.py). */
    static final int CARD = 8, RACK = 9, EFFECTS = 10;

    /** The right end of the crystals in the title bar; the picture of one is painted behind it. */
    static final int CRYSTALS_END = 156;
    /** Pixels from the first place in the strip to the first move with a longer key, and from there to each next one. */
    static final int MOVE_FIRST = 29, MOVE_STEP = 32;
    /** Weapons of the game, and the moves each of them learns: the first kinds of {@link Perk}. */
    static final int WEAPONS = 20, MOVES = 4;
    /** What a weapon can get next: its moves, two gifts that are the same for all, and nothing more. */
    private static final int NEXT = WEAPONS * MOVES + 3;

    private static final Pictures.Font FONT = new Pictures.Font("legendy_bron");

    private WeaponArt() {}

    /** The sheets of the font in their order. Weapons come in the order of their file (walka/bronie.yml). */
    enum Sheet implements Pictures.Sheet {
        // The title bar.
        NAME(9, 60, WEAPONS),
        TITLE(9, 120, WEAPONS),
        // The upgrade: the level as a number and as a bar.
        LEVEL(9, 51, WeaponSpec.MAX_LEVEL),
        BAR(9, 51, WeaponSpec.MAX_LEVEL),
        FREE(9, 50, 1),
        HITS_OR(0, 14, 1),
        HITS_DIGIT(0, 6, 13),
        HITS_WORD(9, 51, Hits.values().length),
        // The weapon.
        /** White lights behind the weapon and, a smaller one, behind its next move. */
        LIGHT(8, 53, 2),
        /** In hand, and as strong as the one in hand. */
        STATE(9, 51, 2),
        /** Stronger and weaker. */
        STATE_WORD(0, 34, 2),
        STATE_DIGIT(0, 6, 13),
        // What it learns next.
        /** A move, another gift, and a weapon that has everything. */
        NEXT_HEAD(9, 51, 3),
        /** Each of these: the moves of every weapon, the other gifts, and once for everything ({@link #next}). */
        NEXT_ICON(19, 31, NEXT),
        NEXT_NAME(9, 51, NEXT),
        NEXT_LEVEL(9, 51, Perk.values().length),
        /** In the strip: the combo of every weapon, then each of its moves, open and shut ({@link #move}). */
        MOVE(10, 32, WEAPONS + 2 * MOVES * WEAPONS),
        /** The last row for the weapon in hand and for another one. */
        LAST(25, 126, 2),
        // Tiles; the heights are the rows of the window.
        /** Every weapon, then the dark shape of every weapon. */
        TILE_ICON(7, 18, 2 * WEAPONS, 4),
        TILE_NAME(25, 35, WEAPONS, 4),
        TILE_KIND(25, 35, WeaponKind.values().length, 4),
        TILE_RARITY(25, 35, Rarity.values().length, 4),
        /** In the strip under the tiles: where new weapons come from, and that the player has all. */
        WORDS(7, 163, 2),
        // Effects and sound: what is chosen, everything drawn in the first place.
        QUALITY(7, 54, 3),
        OTHERS(7, 54, 3),
        VOLUME(61, 18, 5);

        private final Pictures pictures;

        Sheet(int left, int width, int rows) {
            this(left, width, rows, 1);
        }

        Sheet(int left, int width, int rows, int heights) {
            pictures = FONT.sheet(left, width, rows, heights);
        }

        @Override
        public Pictures pictures() {
            return pictures;
        }
    }

    /** The word that goes with a number of hits. */
    enum Hits {
        ONE("trafienie"),
        FEW("trafienia"),
        MANY("trafień");

        final String word;

        Hits(String word) {
            this.word = word;
        }

        static Hits of(int count) {
            if (count == 1) return ONE;
            int ten = count % 10, hundred = count % 100;
            return ten >= 2 && ten <= 4 && (hundred < 12 || hundred > 14) ? FEW : MANY;
        }
    }

    /** The row of a weapon in the sheets that have one for each. */
    static int row(WeaponSpec weapon) {
        return CombatData.armory().all().indexOf(weapon);
    }

    /** The row of what a weapon learns next, or of "everything" for null. */
    static int next(WeaponSpec weapon, Perk perk) {
        if (perk == null) return NEXT - 1;
        return perk.slot != null ? row(weapon) * MOVES + perk.ordinal() : WEAPONS * MOVES + perk.ordinal() - MOVES;
    }

    /** The row of a move in the strip. */
    static int move(WeaponSpec weapon, Perk perk, boolean open) {
        return WEAPONS + 2 * (row(weapon) * MOVES + perk.ordinal()) + (open ? 0 : 1);
    }

    /** The model of a weapon that fills the middle of its card. */
    static NamespacedKey portrait(WeaponSpec weapon) {
        return new NamespacedKey("mchosting", "legendy/big/bron/" + weapon.id());
    }

    /** The colour of a name: that of companions of the same rank; only one rarity has no such rank. */
    static TextColor color(Rarity rarity) {
        return rarity == Rarity.DIVINE ? TextColor.color(rarity.color) : SquadArt.tone(rarity.ordinal());
    }
}
