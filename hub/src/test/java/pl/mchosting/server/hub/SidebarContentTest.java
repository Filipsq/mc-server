package pl.mchosting.server.hub;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.api.LevelCurve;
import pl.mchosting.server.api.SidebarPanel;

class SidebarContentTest {

    @Test
    void showsAccountAndOnlineCount() {
        List<String> lines = SidebarContent.lines(LevelCurve.progress(350), 65278, false, 3, 42, false);
        String all = String.join("\n", lines);
        assertTrue(all.contains("Poziom konta <white><bold>3"), all);
        assertTrue(all.contains("<white>50<gray>/300 XP"), all);
        assertTrue(all.contains("Mcoiny <aqua>65 278"), all);
        assertTrue(all.contains("Seria <gold>3 dni"), all);
        assertTrue(all.contains("Online <green>42"), all);
        assertTrue(!all.contains("Monety"), all);
    }

    @Test
    void remindsOfTheDailyReward() {
        String all = String.join("\n", SidebarContent.lines(LevelCurve.progress(0), 0, true, 0, 1, true));
        assertTrue(all.contains("/nagroda <gray>czeka!"), all);
    }

    @Test
    void sidebarFitsMinecraftLimitAndFrame() {
        for (boolean pack : new boolean[] {true, false}) {
            List<String> lines = SidebarContent.lines(
                    LevelCurve.progress(LevelCurve.totalXpFor(250) + 12345), 9_999_999, false, 365, 500, pack);
            assertTrue(lines.size() <= SidebarPanel.MAX_LINES);
            for (String line : lines) {
                assertTrue(SidebarPanel.width(line) <= SidebarPanel.WIDTH, line);
            }
        }
    }

    @Test
    void maxLevelHasNoXpTarget() {
        String all = String.join(
                "\n",
                SidebarContent.lines(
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
