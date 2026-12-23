package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.api.PlayerProfile;
import pl.mchosting.server.api.SidebarPanel;

class LegendsSidebarTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 21);

    private static PlayerProfile profile() {
        return PlayerProfile.fresh(UUID.randomUUID(), Instant.EPOCH)
                .withMcoinsChanged(9_999_999)
                .withXpAdded(123_456_789);
    }

    @Test
    void showsChosenLevelTeamAndNoNetworkCoins() {
        Roster roster = new Roster();
        roster.unlocked = 6;
        String all = String.join(
                "\n",
                LegendsSidebar.lines(new LegendsSidebar.Progress(6, null), roster, 300, profile(), 4, TODAY, true));
        assertTrue(all.contains(Character.toString(0xF000)), all); // portrait of hero 0
        all = all.replaceAll("<[^>]*>|[\\uE000-\\uF8FF]", "");
        assertTrue(all.contains("Poziom 7 • Krypta"), all);
        assertTrue(all.contains("Złote Wydmy"), all);
        assertFalse(all.contains("Monety"), all);
    }

    @Test
    void everyLineFitsTheFrame() {
        Roster roster = new Roster();
        roster.gems = 99_999_999;
        for (int level = 0; level < 50; level++) {
            for (Battle battle : new Battle[] {null, new Battle(level, 2, Challenge.NIGHTMARE, 1)}) {
                for (boolean pack : new boolean[] {true, false}) {
                    List<String> lines = LegendsSidebar.lines(
                            new LegendsSidebar.Progress(level, battle), roster, 9_999_999, profile(), 500, TODAY, pack);
                    assertTrue(lines.size() <= SidebarPanel.MAX_LINES);
                    if (!pack) continue;
                    for (String line : lines) {
                        assertTrue(
                                line.indexOf(0xE173) >= 0 || line.indexOf(0xE177) >= 0 || SidebarPanel.fits(line),
                                line + " " + SidebarPanel.width(line));
                    }
                }
            }
        }
    }
}
