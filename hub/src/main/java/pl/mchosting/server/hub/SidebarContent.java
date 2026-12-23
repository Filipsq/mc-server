package pl.mchosting.server.hub;

import java.util.ArrayList;
import java.util.List;
import pl.mchosting.server.api.LevelProgress;
import pl.mchosting.server.api.SidebarPanel;
import pl.mchosting.server.api.SidebarPanel.Icon;
import pl.mchosting.server.api.SidebarPanel.Picture;

/**
 * Lines of the hub sidebar, top to bottom, as MiniMessage text, in the shared frame of {@link
 * SidebarPanel}. Only numbers from our own data go in, never text typed by players.
 */
final class SidebarContent {

    private SidebarContent() {}

    /**
     * @param dailyReady today's reward still waits for /nagroda
     * @param dailyStreak days in a row with a claimed reward
     * @param pack the player has the resource pack (frame and icons), else plain text
     */
    static List<String> lines(
            LevelProgress progress, long mcoins, boolean dailyReady, int dailyStreak, int online, boolean pack) {
        String xp = progress.isMaxLevel()
                ? SidebarPanel.GOLD + "MAX"
                : SidebarPanel.WHITE + SidebarPanel.number(progress.xpIntoLevel()) + SidebarPanel.LABEL + "/"
                        + SidebarPanel.number(progress.xpForLevel()) + " XP";
        List<String> lines = new ArrayList<>();
        lines.add(SidebarPanel.row(
                SidebarPanel.picture(Picture.CREST, pack) + SidebarPanel.LABEL + "Poziom konta " + SidebarPanel.GOLD
                        + progress.level(),
                pack));
        lines.add(SidebarPanel.row(SidebarPanel.indent(pack) + SidebarPanel.bar(progress.fraction(), pack), pack));
        lines.add(SidebarPanel.row(SidebarPanel.indent(pack) + xp, pack));
        lines.add(SidebarPanel.divider(pack));
        lines.add(SidebarPanel.row(
                SidebarPanel.icon(Icon.MCOIN, pack) + SidebarPanel.LABEL + "Mcoiny " + SidebarPanel.BLUE
                        + SidebarPanel.number(mcoins),
                pack));
        lines.add(SidebarPanel.row(
                dailyReady
                        ? SidebarPanel.dailyReady(pack)
                        : SidebarPanel.icon(Icon.STREAK, pack) + SidebarPanel.LABEL + "Seria " + SidebarPanel.GOLD
                                + dailyStreak + " " + days(dailyStreak),
                pack));
        lines.add(SidebarPanel.row(
                SidebarPanel.icon(Icon.ONLINE, pack) + SidebarPanel.LABEL + "Online " + SidebarPanel.GREEN + online,
                pack));
        lines.add(SidebarPanel.divider(pack));
        lines.add(SidebarPanel.row(SidebarPanel.LABEL + "XP za grę i /nagroda", pack));
        lines.add(SidebarPanel.bottom(pack));
        return lines;
    }

    /** Polish plural of "dzień". */
    static String days(int count) {
        return count == 1 ? "dzień" : "dni";
    }
}
