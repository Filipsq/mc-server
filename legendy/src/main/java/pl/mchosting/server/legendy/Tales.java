package pl.mchosting.server.legendy;

import java.util.List;
import pl.mchosting.server.legendy.Tale.Boss;
import pl.mchosting.server.legendy.Tale.Growth;
import pl.mchosting.server.legendy.Tale.Moment;
import pl.mchosting.server.legendy.Tale.Night;
import pl.mchosting.server.legendy.Tale.Role;
import pl.mchosting.server.legendy.Tale.Shake;
import pl.mchosting.server.legendy.Tale.Sound;
import pl.mchosting.server.legendy.Tale.Trick;
import pl.mchosting.server.legendy.TaleCamera.Key;

/** The tales that are told already; a region without one begins as before. */
final class Tales {
    /** Eyes of the players when the tale is over: they stand where every dungeon begins and look north. */
    private static final double EYES = 1.62, START = 8;

    static final List<Tale> ALL = List.of(goblinKing());

    private Tales() {}

    /** Zielona Dolina: the smallest goblin of the valley got a crown. */
    private static Tale goblinKing() {
        // Where the goblin stands, who becomes the king; the Shadow comes up behind him.
        double z = -3.5, behind = z - 1.7;
        int cut = 213;
        return new Tale(
                0,
                Tale.read(0),
                List.of(
                        new Role("legendy/wedrowiec", -1.4, 4.4, -37, 1, 0, 300),
                        new Role(
                                "legendy/goblinek",
                                0,
                                z,
                                0,
                                .75f,
                                64,
                                158,
                                new Growth(64, 1, 8),
                                new Growth(134, 1.3f, 5),
                                new Growth(139, 1.2f, 3),
                                new Growth(142, 1.7f, 5),
                                new Growth(147, 1.55f, 3),
                                new Growth(150, 2.5f, 7)),
                        new Role("legendy/cien", 0, behind, 0, 1.5f, 82, 152, new Growth(80, 1, 0))),
                List.of(
                        new Moment(0, 60, Trick.FIREFLIES, -1.4, 1.5, 4),
                        new Moment(64, 70, Trick.WONDER, 0, .5, z),
                        new Moment(80, 102, Trick.SMOKE, 0, .2, behind),
                        new Moment(101, 102, Trick.GLINT, 0, 2.6, behind + 1),
                        new Moment(121, 122, Trick.GLINT, 0, 1.1, z),
                        new Moment(126, 152, Trick.SMOKE, 0, .2, behind),
                        new Moment(134, 135, Trick.JOLT, 0, .1, z),
                        new Moment(142, 143, Trick.JOLT, 0, .1, z),
                        new Moment(150, 151, Trick.JOLT, 0, .1, z),
                        new Moment(157, 158, Trick.BURST, 0, 1.2, z)),
                List.of(
                        new Shake(134, 23, .15, .8),
                        new Shake(157, 10, 2.2, 0),
                        new Shake(167, 14, 1.3, .3),
                        new Shake(212, 6, 2.5, 0)),
                List.of(
                        new Sound(0, SfxPlan.TALE_BEGINS),
                        new Sound(60, SfxPlan.TALE_SHADOW),
                        new Sound(134, SfxPlan.TALE_BOSS),
                        new Sound(cut, SfxPlan.TALE_ENDS)),
                new Night(58, 96),
                new Boss(0, z, 157, 166, 188),
                new TaleCamera(
                        new Key(0, .55, 1.72, 6.95, -.75, 1.78, 4.4),
                        new Key(52, .2, 1.82, 6.4, -.75, 1.74, 4.4),
                        new Key(64, .6, 2.6, 6, -.3, 2.8, 1),
                        new Key(77, 1.6, 4.4, 3.6, .5, 6.4, -9),
                        new Key(90, 1.7, 2.9, .6, 0, 1.1, -3.6),
                        new Key(102, 1, .75, -.9, 0, 1.55, -4.2),
                        new Key(121, .7, .85, -1.9, 0, .85, -3.5),
                        new Key(133, .75, .8, -1.5, 0, .95, -3.5),
                        new Key(156, .95, .6, .5, 0, 1.6, -3.6),
                        new Key(166, 1.05, .6, .95, 0, 2.2, -3.6),
                        new Key(212, .35, .75, 1.9, 0, 2.15, -3.6)),
                cut,
                new TaleCamera(
                        new Key(cut, .3, 1.75, 6.9, -.9, 1.85, 4.4),
                        new Key(256, .12, 1.8, 6.5, -.95, 1.8, 4.4),
                        new Key(284, 0, EYES, START, 0, EYES, START - 12),
                        new Key(300, 0, EYES, START, 0, EYES, START - 12)),
                291);
    }
}
