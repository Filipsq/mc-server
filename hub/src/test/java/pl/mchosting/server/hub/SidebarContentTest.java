package pl.mchosting.server.hub;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.api.LevelCurve;
import pl.mchosting.server.api.SidebarPanel;

class SidebarContentTest {

    private static String plain(List<String> lines) {
        return String.join("\n", lines).replaceAll("<[^>]*>|[\\uE000-\\uF8FF]", "");
    }

    @Test
    void showsAccountAndOnlineCount() {
        List<String> lines = SidebarContent.lines(LevelCurve.progress(350), 65278, false, 3, 42, false);
        String all = plain(lines);
        assertTrue(all.contains("Poziom konta 3"), all);
        assertTrue(all.contains("50/300 XP"), all);
        assertTrue(all.contains("Mcoiny 65 278"), all);
        assertTrue(all.contains("Seria 3 dni"), all);
        assertTrue(all.contains("Online 42"), all);
        assertTrue(!all.contains("Monety"), all);
    }

    @Test
    void remindsOfTheDailyReward() {
        String all = plain(SidebarContent.lines(LevelCurve.progress(0), 0, true, 0, 1, true));
        assertTrue(all.contains("/nagroda czeka!"), all);
    }

    @Test
    void sidebarFitsMinecraftLimitAndFrame() {
        for (boolean pack : new boolean[] {true, false}) {
            List<String> lines = SidebarContent.lines(
                    LevelCurve.progress(LevelCurve.totalXpFor(250) + 12345), 9_999_999, false, 365, 500, pack);
            assertTrue(lines.size() <= SidebarPanel.MAX_LINES);
            for (String line : lines) {
                assertTrue(
                        line.indexOf(0xE173) >= 0 || line.indexOf(0xE177) >= 0 || SidebarPanel.fits(line),
                        line + " " + SidebarPanel.width(line));
            }
        }
    }

    @Test
    void maxLevelHasNoXpTarget() {
        String all = plain(SidebarContent.lines(
                LevelCurve.progress(LevelCurve.totalXpFor(LevelCurve.MAX_LEVEL)), 0, false, 0, 1, true));
        assertTrue(all.contains("MAX"), all);
    }

    @Test
    void polishDays() {
        assertEquals("dzień", SidebarContent.days(1));
        assertEquals("dni", SidebarContent.days(2));
        assertEquals("dni", SidebarContent.days(5));
        assertEquals("dni", SidebarContent.days(0));
    }
}
