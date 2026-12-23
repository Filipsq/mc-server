package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.combat.Vec;

final class CompanionFlankTest {
    /** The player looks south at the enemy; the right hand is west (-x). */
    private static final Vec OWNER = new Vec(0, 0, 0), ENEMY = new Vec(0, 0, 7);

    @Test
    void everyCompanionHasAWayToFightAndBirdsFly() {
        for (int id = 0; id < Roster.NAMES.length; id++)
            assertEquals(CompanionOrbit.flies(id), CompanionStyle.of(id) == CompanionStyle.FLYING, Roster.NAMES[id]);
        assertEquals(CompanionStyle.TANK, CompanionStyle.of(0));
        assertEquals(CompanionStyle.ASSASSIN, CompanionStyle.of(15 + 5));
        assertEquals(CompanionStyle.RANGED, CompanionStyle.of(150 + 13));
    }

    @Test
    void noTwoOfATeamShareAPost() {
        for (int a = 0; a < Roster.NAMES.length; a++)
            for (int b = a + 1; b < Roster.NAMES.length; b += 7)
                for (int c = b + 1; c < Roster.NAMES.length; c += 11) {
                    var posts = CompanionStyle.posts(List.of(a, b, c));
                    int left = 0;
                    for (int i = 0; i < 3; i++) {
                        assertEquals(CompanionStyle.of(List.of(a, b, c).get(i)), posts[i].style());
                        if (posts[i].side() < 0) left++;
                        for (int k = 0; k < i; k++) {
                            boolean bird = posts[i].style() == CompanionStyle.FLYING,
                                    other = posts[k].style() == CompanionStyle.FLYING;
                            assertFalse(bird == other
                                    && posts[i].side() == posts[k].side()
                                    && posts[i].rank() == posts[k].rank());
                        }
                    }
                    assertEquals(1, left, "both sides are taken");
                }
    }

    @Test
    void aTankLeavesTheWholeBossInView() {
        for (int side : new int[] {1, -1})
            for (double half : new double[] {.5, 1, 1.75}) {
                Vec at = CompanionFlank.beside(OWNER, ENEMY, 2, half, side, false);
                assertTrue(-side * at.x() - half > 2, "next to it: " + at);
                Vec back = CompanionFlank.beside(OWNER, ENEMY, 2, half, side, true);
                assertEquals(1.5, Math.abs(back.x()) - Math.abs(at.x()), 1e-9);
            }
    }

    @Test
    void thoseWhoShootGiveWay() {
        Vec far = new Vec(4, 0, 0);
        assertEquals(far, CompanionFlank.clear(far, ENEMY));
        Vec near = CompanionFlank.clear(new Vec(3, 0, 0), new Vec(1, 0, 0));
        assertEquals(new Vec(6, 0, 0), near);
    }

    @Test
    void itStrikesFromTheFlankOfItsOwnSide() {
        for (CompanionStyle style : CompanionStyle.values())
            for (int side : new int[] {1, -1}) {
                Vec from = new Vec(-side * 3, 0, 0);
                double angle = CompanionFlank.angle(OWNER, ENEMY, from, side, style.flank);
                assertEquals(style.flank, angle, 1e-3);
                Vec to = CompanionFlank.direction(OWNER, ENEMY, side, angle);
                assertTrue(-side * to.x() > .7, style + " beside the enemy: " + to);
                assertEquals(style.flank > 90, to.z() > 0, style + " behind it");
            }
        // One that is further round already goes straight on, also from behind.
        assertEquals(90, CompanionFlank.angle(OWNER, ENEMY, new Vec(-5, 0, 7), 1, 60), 1e-3);
        assertEquals(190, CompanionFlank.angle(OWNER, ENEMY, new Vec(.8816, 0, 12), 1, 60), .1);
    }

    @Test
    void itRunsInABowAwayFromItsPlayersView() {
        Vec from = new Vec(-3, 0, 0), to = new Vec(-1.5, 0, 7);
        assertEquals(0, CompanionFlank.bow(from, to, 1, 0).length(), 1e-9);
        assertEquals(0, CompanionFlank.bow(from, to, 1, 1).length(), 1e-9);
        assertTrue(CompanionFlank.bow(from, to, 1, .5).x() < -1.5, "outwards");
        assertTrue(CompanionFlank.bow(from, to, -1, .5).x() > 1.5);
        assertEquals(0, CompanionFlank.bow(from, from, 1, .5).length());
    }

    @Test
    void sparksOfCompanionsKeepOffTheCamera() {
        assertEquals(0, VfxStage.clearance(1.5));
        assertEquals(.5, VfxStage.clearance(3.5), 1e-9);
        assertEquals(1, VfxStage.clearance(9));
    }

    @Test
    void theSmallLettersAreInThePack() throws Exception {
        var file = java.nio.file.Path.of("../resourcepack/pack/assets/mchosting/font/legendy_szept.json");
        var font = com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(file))
                .getAsJsonObject();
        var known = new StringBuilder(" ");
        for (var line :
                font.getAsJsonArray("providers").get(1).getAsJsonObject().getAsJsonArray("chars"))
            known.append(line.getAsString().replace("\0", ""));
        for (char c : LegendsHud.WHISPERS.toCharArray())
            assertTrue(known.indexOf(String.valueOf(c)) >= 0, "missing: " + c);
        assertTrue(font.toString().contains("legendy_guild/text_s.png"));
    }
}
