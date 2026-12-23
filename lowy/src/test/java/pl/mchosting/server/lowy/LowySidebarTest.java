package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.api.PlayerProfile;
import pl.mchosting.server.api.SidebarPanel;

class LowySidebarTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 21);

    @Test
    void worstCaseFitsTheFrameAndTheLineLimit() {
        Hunter hunter =
                Hunter.of(Long.MAX_VALUE / 3, 10_500_000, 1_234_567, Weapon.KUSZA_TRAPERSKA, TargetTier.SLOMA, 6);
        for (Boosts.Kind kind : Boosts.Kind.values()) {
            hunter.boosts().add(kind, 250, 59 * 60 + 59);
        }
        PlayerProfile profile = PlayerProfile.fresh(UUID.randomUUID(), Instant.EPOCH)
                .withMcoinsChanged(9_999_999)
                .withXpAdded(123_456_789);
        for (boolean pack : new boolean[] {true, false}) {
            List<String> lines = LowySidebar.lines(hunter, profile, 500, TODAY, pack);
            assertTrue(lines.size() <= SidebarPanel.MAX_LINES, lines.toString());
            if (pack) {
                for (String line : lines) {
                    assertTrue(
                            line.indexOf(0xE173) >= 0 || line.indexOf(0xE177) >= 0 || SidebarPanel.fits(line),
                            line + " " + SidebarPanel.width(line));
                }
            }
        }
    }

    @Test
    void showsTheSharedAccountPartWithoutNetworkCoins() {
        PlayerProfile profile =
                PlayerProfile.fresh(UUID.randomUUID(), Instant.EPOCH).withMcoinsChanged(65_278);
        String all = String.join("\n", LowySidebar.lines(Hunter.fresh(), profile, 3, TODAY, true))
                .replaceAll("<[^>]*>|[\\uE000-\\uF8FF]", "");
        assertTrue(all.contains("Mcoiny 65 278"), all);
        assertTrue(all.contains("Online 3"), all);
        assertTrue(all.contains("/nagroda"), all);
    }
}
