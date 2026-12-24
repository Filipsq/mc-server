package pl.mchosting.server.legendy;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.entity.Player;

/**
 * The painted windows of the guild and the pictures laid over them, all characters of the font {@code
 * mchosting:legendy_gildia}. Every number here mirrors {@code resourcepack/legendy_gui_guild.py}.
 */
final class GuildArt {
    /** The windows (area "guild" of legendy_gui.py). */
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

    private static final Pictures.Font FONT = new Pictures.Font("legendy_gildia");

    /** The sheets of the font in their order. */
    enum Sheet implements Pictures.Sheet {
        /** The line under a row of a list, for rows 0 to 3. */
        LINE(10, 156, 1, 4),
        /** The ground of the row of the player, for rows 0 to 4. */
        MINE(7, 162, 1, 5),
        /** What an empty list shows ({@link Nobody}), each height a row lower. */
        NOBODY(68, 40, 4, 3),
        /** The button at the end of a row ({@link RowButton}), for rows 0 to 4. */
        BUTTON(116, 52, 3, 5),
        /** The small "no" before it, for rows 2 to 4. */
        REFUSE(98, 16, 1, 3),
        /** The chosen filter of the chronicle, at the left edge. */
        TAB(7, 54, 4, 1),
        /** The sign of a kind of event ({@link Chronicle.Type}), for rows 1 to 4. */
        EVENT(8, 16, 13, 4),
        /** The medals of the first three places, for rows 0 to 2. */
        MEDAL(8, 16, 3, 3),
        /** The button "Zaproś" in the last row. */
        INVITE(79, 54, 1, 1),
        // The upgrades of the tree, a sheet for every row of it ({@link #node}).
        NODE_0(7, 18, 12, 1),
        NODE_1(7, 18, 24, 1),
        NODE_2(7, 18, 12, 1),
        NODE_3(7, 18, 24, 1),
        NODE_4(7, 18, 12, 1),
        /** A lit line between two upgrades, falling and rising, from the lowest up. */
        EDGE(14, 22, 2, 4),
        /** The small flag of the upgrade the guild saves for, for rows 0 to 4. */
        GOAL_FLAG(15, 11, 1, 5),
        /** The signs of the branches in the title bar. */
        BRANCH(7, 20, 3, 1),
        /** An upgrade, large. */
        UPGRADE(62, 52, GuildTree.SIZE, 1),
        /** What a branch makes better, under the number on the left card. */
        BONUS(9, 50, 3, 1),
        /** In place of the right card: bought. */
        BOUGHT(115, 54, 1, 1),
        /** The button of the common goal ({@link Goal}). */
        GOAL(7, 54, 3, 1),
        /** The ground of the button that buys ({@link Buy}). */
        BUY(61, 108, 4, 1),
        /** The upgrade the guild saves for, in the treasury. */
        TARGET(82, 20, GuildTree.SIZE, 1),
        /** The sums the player does not have and, last, one to type in, all in grey, for two rows of buttons. */
        AMOUNT_OFF(7, 54, 6, 2),
        /** Pieces of what fills a bar: 1, 2, 4 … 64 pixels long ({@link Bar}). */
        FILL(0, 64, 7, 2),
        /** What one can do with a member ({@link Act}). */
        ACT(7, 54, 11, 1),
        /** The picture of a question and the button that says yes ({@link Ask}). */
        QUESTION(8, 52, 5, 1),
        YES(97, 72, 5, 1),
        /** The two duties somebody does not have: the leader buys, the leader cannot leave. */
        DUTY_OFF(7, 54, 2, 1),
        /** The button of the world raid ({@link Raid}). */
        RAID(116, 52, 5, 1);

        private final Pictures pictures;

        Sheet(int left, int width, int rows, int heights) {
            pictures = FONT.sheet(left, width, rows, heights);
        }

        @Override
        public Pictures pictures() {
            return pictures;
        }
    }

    enum Nobody {
        INVITATIONS,
        RANKING,
        PLAYERS,
        CHRONICLE
    }

    enum RowButton {
        JOIN,
        INVITE,
        SENT
    }

    enum Goal {
        SET,
        IS_SET,
        OFF
    }

    enum Buy {
        BUY,
        CONFIRM,
        SHORT,
        OFF
    }

    enum Act {
        PROMOTE,
        DEMOTE,
        RANK_OFF,
        LEADER,
        LEADER_OFF,
        KICK,
        KICK_OFF,
        RANKING,
        MEMBERS,
        LEAVE,
        LEAVE_OFF
    }

    enum Ask {
        LEAVE,
        KICK,
        LEADER,
        OFFICER,
        DEMOTE
    }

    enum Raid {
        JOIN,
        JOINED,
        REWARD,
        TAKEN,
        OVER
    }

    /** A painted trough and the pictures of {@link Sheet#FILL} that fill it, from {@code x} on. */
    enum Bar {
        GOAL(104, 62),
        RAID(11, 72);
        private final int x, width;

        Bar(int x, int width) {
            this.x = x;
            this.width = width;
        }

        /** Fills the bar with {@code part} of {@code whole}; more than nothing always shows. */
        void fill(GuildCanvas canvas, long part, long whole, TextColor color) {
            int left = fill(part, whole, width), at = x;
            for (int piece = 6; piece >= 0; piece--)
                if ((left >> piece & 1) != 0) {
                    canvas.draw(Sheet.FILL, piece, ordinal(), at, color);
                    at += 1 << piece;
                }
        }

        static int fill(long part, long whole, int width) {
            if (part <= 0 || whole <= 0) return 0;
            if (part >= whole) return width;
            return Math.clamp((long) ((double) part / whole * width), 1, width - 1);
        }
    }

    /** Gold, silver and bronze: the words of the first three places. */
    static final String[] MEDALS = {"#FFD873", "#D7E2F5", "#FFB27A"};

    /** The colours of the branches, light enough for words. */
    static final String[] BRANCH_COLORS = {"#FF9A5A", "#7DB4FF", "#6BE0A6"};

    private static final int[] COLUMN = {1, 0, 2, 1, 0, 2, 1}, ROW = {4, 3, 3, 2, 1, 1, 0};
    /** The place of an upgrade among those of its branch that stand in the same row. */
    private static final int[] BESIDE = {0, 0, 1, 0, 0, 1, 0};

    private GuildArt() {}

    /** The column of the window (0 to 8) an upgrade stands in. */
    private static int column(int index) {
        return 3 * GuildTree.branch(index) + COLUMN[GuildTree.node(index)];
    }

    static int row(int index) {
        return ROW[GuildTree.node(index)];
    }

    static int slot(int index) {
        return 9 * row(index) + column(index);
    }

    /** How an upgrade looks: bought, affordable, too expensive now, closed. */
    private static int look(GuildTree.State state) {
        return switch (state) {
            case OWNED, MAXED -> 0;
            case AVAILABLE -> 1;
            case SHORT -> 2;
            case LOCKED -> 3;
        };
    }

    static void node(GuildCanvas canvas, int index, GuildTree.State state) {
        int row = row(index), beside = row == 1 || row == 3 ? 2 : 1;
        int first = GuildTree.branch(index) * beside + BESIDE[GuildTree.node(index)];
        canvas.draw(Sheet.values()[Sheet.NODE_0.ordinal() + row], 4 * first + look(state), 0, 18 * column(index));
    }

    static void goalFlag(GuildCanvas canvas, int index) {
        canvas.draw(Sheet.GOAL_FLAG, 0, row(index), 18 * column(index));
    }

    /** The lit line between two upgrades of a branch. */
    static void edge(GuildCanvas canvas, int branch, int parent, int child, TextColor color) {
        int a = GuildTree.index(branch, parent), b = GuildTree.index(branch, child);
        boolean rising = column(b) > column(a);
        canvas.draw(Sheet.EDGE, rising ? 1 : 0, 3 - row(b), 18 * Math.min(column(a), column(b)), color);
    }

    /** The window title: the painted window with the live canvas, or the plain fallback without the pack. */
    static Component title(Player player, int window, GuildCanvas canvas, Component fallback) {
        if (!player.hasResourcePack()) return fallback;
        return LegendStyle.title(player, LegendStyle.GUILD + 4 * window, canvas.build(), -1);
    }
}
