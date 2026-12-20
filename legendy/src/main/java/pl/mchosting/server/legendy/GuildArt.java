package pl.mchosting.server.legendy;

import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

/**
 * The painted guild windows and overlay glyphs of {@code resourcepack/legendy_gui_guild.py} (font
 * {@code mchosting:legendy_gui}, block {@link LegendStyle#GUILD}). Positions must match that file.
 */
final class GuildArt {
    static final int HOME_MANAGER = 0,
            HOME_MEMBER = 1,
            NO_GUILD = 2,
            TREE = 3,
            NODE = 4,
            TREASURY = 5,
            DEPOSIT = 6,
            RANKING = 7,
            CHRONICLE = 8,
            MEMBERS = 9,
            PROFILE = 10,
            INVITE = 11,
            STATS = 12,
            BOSSES = 13,
            CONFIRM = 14,
            MANAGE = 15;

    private static final int TOP = LegendStyle.GUILD + 0x3FF;
    /** Progress segments (2 px wide, advance 3) of the panel, the treasury goal and the world raid. */
    static final char SEG_HOME = (char) TOP, SEG_GOAL = (char) (TOP - 1), SEG_RAID = (char) (TOP - 2);

    static final int SEG_ADVANCE = 3;
    /** Lit lines of the tree: {@code EDGE + 2 * level + (rising ? 1 : 0)}, 20 px wide (advance 21). */
    static final int EDGE = TOP - 0x10, EDGE_ADVANCE = 21;

    static final String[] BRANCH_COLORS = {"#FF7A45", "#5AA9FF", "#2FBF8F"};
    /** Slot of node {@code n} of branch 0; +3 per branch. */
    static final int[] OFFSET = {37, 27, 29, 19, 9, 11, 1};

    private GuildArt() {}

    static int slot(int index) {
        return OFFSET[GuildTree.node(index)] + 3 * GuildTree.branch(index);
    }

    static int centerX(int slot) {
        return 16 + 18 * (slot % 9);
    }

    static int centerY(int slot) {
        return 26 + 18 * (slot / 9);
    }

    /** Top-left GUI pixel of a slot. */
    static int x(int slot) {
        return 7 + 18 * (slot % 9);
    }

    static int y(int slot) {
        return 17 + 18 * (slot / 9);
    }

    /** The lit line between two nodes of a branch: {x of the glyph, glyph char}. */
    static int[] edge(int branch, int parent, int child) {
        int a = slot(GuildTree.index(branch, parent)), b = slot(GuildTree.index(branch, child));
        int px = centerX(a), py = centerY(a), cx = centerX(b), cy = centerY(b);
        int level = (Math.min(py, cy) - 26) / 18;
        boolean rising = (cx - px) * (cy - py) < 0;
        return new int[] {Math.min(px, cx) - 1, EDGE + 2 * level + (rising ? 1 : 0)};
    }

    /** The window title: the painted window with the live canvas, or the plain fallback without the pack. */
    static Component title(Player player, int window, GuildCanvas canvas, Component fallback) {
        if (!player.hasResourcePack()) return fallback;
        return LegendStyle.title(player, LegendStyle.GUILD + 4 * window, canvas.build(), -1);
    }
}
