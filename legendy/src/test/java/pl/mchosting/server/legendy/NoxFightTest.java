package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static pl.mchosting.server.legendy.Lair.RUINS;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import pl.mchosting.server.legendy.DuelFight.Blow;
import pl.mchosting.server.legendy.DuelFight.Part;
import pl.mchosting.server.legendy.DuelFight.Prey;
import pl.mchosting.server.legendy.NoxFight.Act;
import pl.mchosting.server.legendy.NoxFight.Column;
import pl.mchosting.server.legendy.NoxFight.Hearth;
import pl.mchosting.server.legendy.NoxFight.Lane;
import pl.mchosting.server.legendy.NoxFight.Sickle;

/** The fight with Nox has to be fair: whoever does what a feat asks for walks out of it whole. */
class NoxFightTest {
    /** Blocks somebody covers in a tick who is too tired to run and who is not, and how long they take to see it. */
    private static final double WALK = .21, RUN = .27;

    private static final int NOTICES = 8;
    /** The height of a leap, tick by tick. */
    private static final double[] LEAP = {.42, .75, 1, 1.17, 1.25, 1.24, 1.15, .98, .74, .42, .02};

    /** Somebody who plays: does what a feat asks for, and else goes to the nearest spot where nothing hurts them. */
    private static final class Player {
        double x, z, y;
        private double goalX, goalZ;
        private int thinks, leaps = -1;
        /** Where they want to be, seen from the star, and how many dashes they have seen. */
        private double offX, offZ;

        private int seen;
        /** Which of the party they are. */
        private final int who;

        Player(double x, double z, int who) {
            this.x = goalX = x;
            this.z = goalZ = z;
            this.who = who;
        }

        void play(NoxFight fight) {
            switch (fight.act()) {
                case DARKNESS -> follows(fight);
                case BRAZIERS -> carries(fight);
                case EYE -> hides(fight);
                default -> watches(fight);
            }
            double[] to = step(fight, x, z, goalX, goalZ);
            x = to[0];
            z = to[1];
            if (leaps < 0 && glides(fight)) leaps = 0;
            y = leaps < 0 ? 0 : LEAP[leaps++];
            if (leaps == LEAP.length) leaps = -1;
        }

        private void stays() {
            goalX = x;
            goalZ = z;
        }

        private void watches(NoxFight fight) {
            if (whole(fight, goalX, goalZ, 60) || ++thinks < NOTICES) return;
            thinks = 0;
            plan(fight);
        }

        // ------------------------------------------------------------ the feats

        /** Goes along with the star, on that side of it where nothing comes through the light. */
        private void follows(NoxFight fight) {
            if (fight.at() < NoxFight.FALLS + NOTICES) {
                stays();
                offX = offZ = 0;
                return;
            }
            double[] star = fight.shine(1);
            int left = fight.impact() - fight.at();
            if (!fight.dashes.isEmpty() && left > 0 && left < NoxFight.LURKS - NOTICES && seen != fight.impact()) {
                seen = fight.impact();
                double[] then = fight.shine(left);
                double best = 99, wasX = x - star[0], wasZ = z - star[1];
                for (double ox = -3.4; ox <= 3.4; ox += .4)
                    for (double oz = -3.4; oz <= 3.4; oz += .4) {
                        if (Math.hypot(ox, oz) > 3.5 || Math.hypot(ox - wasX, oz - wasZ) >= best) continue;
                        double px = then[0] + ox, pz = then[1] + oz;
                        if (fight.dashes.stream().anyMatch(dash -> near(dash, px, pz, .4))) continue;
                        best = Math.hypot(ox - wasX, oz - wasZ);
                        offX = ox;
                        offZ = oz;
                    }
            }
            goalX = star[0] + offX;
            goalZ = star[1] + offZ;
        }

        private static boolean near(Lane lane, double px, double pz, double by) {
            return Math.abs(lane.aside(px, pz)) < lane.half() + by && lane.along(px, pz) > -by;
        }

        /** Takes the flame from where the way is shortest, and out of the way of the shadow to a brazier. */
        private void carries(NoxFight fight) {
            if (fight.at() < NoxFight.GUARDS + NOTICES) {
                stays();
                return;
            }
            if (fight.lane != null && fight.crouches() > NOTICES && near(fight.lane, x, z, .5)) {
                double out = fight.lane.aside(x, z) < 0 ? -1 : 1;
                goalX = x + 3 * out * Math.cos(fight.lane.way());
                goalZ = z - 3 * out * Math.sin(fight.lane.way());
                return;
            }
            List<double[]> from = new ArrayList<>(List.of(new double[] {0, 0})), dark = new ArrayList<>();
            for (Hearth hearth : fight.hearths) (hearth.burns() ? from : dark).add(new double[] {hearth.x, hearth.z});
            double best = 999;
            for (double[] brazier : dark) {
                double way = Math.hypot(brazier[0] - x, brazier[1] - z) + danger(fight, brazier[0], brazier[1]);
                if (fight.bears[who]) {
                    if (way < best) {
                        best = way;
                        goalX = brazier[0];
                        goalZ = brazier[1];
                    }
                    continue;
                }
                for (double[] flame : from) {
                    way = Math.hypot(flame[0] - x, flame[1] - z)
                            + Math.hypot(brazier[0] - flame[0], brazier[1] - flame[1])
                            + danger(fight, flame[0], flame[1]);
                    if (way >= best) continue;
                    best = way;
                    goalX = flame[0];
                    goalZ = flame[1];
                }
            }
        }

        /** The way there is longer when the shadow is on it. */
        private double danger(NoxFight fight, double toX, double toZ) {
            double off =
                    Math.abs(FootFight.between(Math.atan2(toX - x, toZ - z), Math.atan2(fight.x - x, fight.z - z)));
            return Math.hypot(fight.x - x, fight.z - z) < Math.hypot(toX - x, toZ - z) ? 8 * Math.max(0, 1 - off) : 0;
        }

        /** Behind the pillar that is nearest, and away from it as soon as it is split. */
        private void hides(NoxFight fight) {
            if (fight.at() < NoxFight.LOOKS) {
                watches(fight);
                return;
            }
            if (!whole(fight, x, z, 40)) {
                watches(fight);
                return;
            }
            if (fight.since() < NOTICES || fight.impact() > fight.at() && fight.impact() < FootFight.NEVER) {
                stays();
                return;
            }
            double best = 999;
            for (Column column : fight.columns) {
                if (!column.stands(fight.now())) continue;
                double way = Math.atan2(column.x - fight.eyeX(), column.z - fight.eyeZ());
                double px = column.x + 3.6 * Math.sin(way), pz = column.z + 3.6 * Math.cos(way);
                double far = Math.hypot(px - x, pz - z);
                if (far >= best || RUINS.edge(px, pz) > -.4) continue;
                best = far;
                goalX = px;
                goalZ = pz;
            }
        }

        /** Whether a sickle is going to touch their feet in a moment. */
        private boolean glides(NoxFight fight) {
            for (Sickle sickle : fight.sickles) {
                double ahead = sickle.ahead(x, z, fight.now());
                if (fight.now() >= sickle.born && ahead > 0 && ahead < NoxFight.BAND + 2.6 * NoxFight.GLIDES)
                    return true;
            }
            return false;
        }

        // ------------------------------------------------------------ his blows

        private void plan(NoxFight fight) {
            List<double[]> spots = new ArrayList<>();
            for (double tx = -22; tx <= 22; tx++)
                for (double tz = -22; tz <= 22; tz++)
                    if (RUINS.edge(tx, tz) < -.6 && Math.hypot(tx - x, tz - z) < 14) spots.add(new double[] {tx, tz});
            spots.sort(Comparator.comparingDouble(spot -> Math.hypot(spot[0] - x, spot[1] - z)));
            spots.stream()
                    .filter(spot -> whole(fight, spot[0], spot[1], 60))
                    .findFirst()
                    .or(() -> spots.stream()
                            .filter(spot -> whole(fight, spot[0], spot[1], 20))
                            .findFirst())
                    // Too late, but nobody just stands there.
                    .or(() -> spots.stream()
                            .filter(spot -> !fight.threatens(spot[0], spot[1]))
                            .findFirst())
                    .ifPresent(spot -> {
                        goalX = spot[0];
                        goalZ = spot[1];
                    });
        }

        private double[] step(NoxFight fight, double x, double z, double goalX, double goalZ) {
            double dx = goalX - x, dz = goalZ - z, far = Math.hypot(dx, dz);
            if (far < 1e-6) return new double[] {x, z};
            // Nobody has the breath for every blow, so the great feats must be fair to those who walk.
            double step = Math.min(fight.act().feat() ? WALK : RUN, far), way = Math.atan2(dx, dz);
            for (Hearth hearth : fight.hearths) way = round(x, z, hearth.x, hearth.z, Lair.HEARTH + .4, far, way);
            for (Column column : fight.columns)
                if (column.stands(fight.now())) way = round(x, z, column.x, column.z, NoxFight.COLUMN + .35, far, way);
            if (fight.act() == Act.BRAZIERS && fight.at() > NoxFight.GUARDS && fight.lane == null)
                way = round(x, z, fight.x, fight.z, NoxFight.TOUCHES + 2.2, far, way);
            if (fight.since() > NoxFight.OPENS && fight.held == null)
                way = round(x, z, fight.aimX, fight.aimZ, NoxFight.RAY + 1, far, way);
            return RUINS.within(x + step * Math.sin(way), z + step * Math.cos(way), .3);
        }

        /** Which way to go so as not to run into something round. */
        private static double round(double x, double z, double atX, double atZ, double wide, double far, double way) {
            double near = Math.hypot(atX - x, atZ - z), to = Math.atan2(atX - x, atZ - z);
            // Whoever is in it goes straight out.
            if (near < wide) return Math.cos(way - to) > 0 ? to + Math.PI : way;
            double off = Math.IEEEremainder(way - to, 2 * Math.PI), half = Math.asin(Math.min(1, wide / near));
            return near > far + wide || Math.abs(off) >= half ? way : to + Math.copySign(half, off);
        }

        /** Whether they get there unhurt and are not hurt there for so many ticks. */
        private boolean whole(NoxFight fight, double tx, double tz, int stay) {
            double[] at = {x, z};
            int there = -1;
            for (int later = 1; later < 160 && (there < 0 || later < there + stay); later++) {
                at = step(fight, at[0], at[1], tx, tz);
                if (there < 0 && Math.hypot(tx - at[0], tz - at[1]) < .3) there = later;
                if (hurts(fight, at[0], at[1], later)) return false;
            }
            return there >= 0;
        }

        /** Whether somebody who is there in so many ticks is hurt by what can be seen now. */
        private static boolean hurts(NoxFight fight, double x, double z, int later) {
            int then = fight.now() + later;
            // Nobody trusts the very edge of what is red.
            for (double[] off : new double[][] {{0, 0}, {.3, 0}, {-.3, 0}, {0, .3}, {0, -.3}})
                for (DuelFight.Mark mark : fight.marks)
                    if (then <= mark.hit() + 1
                            && then > mark.hit() - 2
                            && mark.ground().hits(x + off[0], z + off[1])) return true;
            return false;
        }

        Prey prey() {
            return new Prey(x, y, z, true);
        }
    }

    /** What happened while somebody lived through one act. */
    private record Tale(List<Blow> blows, Act after, double healed, int marks, boolean over) {}

    private static Tale live(Act what, boolean awakened, long seed, boolean plays, int players) {
        Random random = new Random(seed);
        NoxFight fight = new NoxFight(random, .5, awakened);
        List<Player> party = begins(fight, random, players);
        fight.begin(what);
        List<Blow> blows = new ArrayList<>();
        double healed = 0;
        int most = 0, t = 0, at = 0;
        // He may begin the same thing again as soon as it is over.
        for (; t < 1200 && fight.act() == what && fight.at() >= at; t++) {
            at = fight.at();
            if (plays) party.forEach(player -> player.play(fight));
            blows.addAll(fight.tick(party.stream().map(Player::prey).toList(), .5));
            healed += fight.healed();
            for (DuelFight.Mark mark : fight.marks)
                if (mark.born() == fight.now()) most = Math.max(most, displays(mark));
        }
        return new Tale(blows, fight.act(), healed, most, t < 1200);
    }

    /** Everybody somewhere in the temple, and he too. */
    private static List<Player> begins(NoxFight fight, Random random, int players) {
        fight.watch(1);
        List<Player> party = new ArrayList<>();
        while (party.size() < players) {
            Prey spot = spot(random);
            party.add(new Player(spot.x(), spot.z(), party.size()));
        }
        Prey his = spot(random);
        double[] free = fight.free(his.x(), his.z());
        fight.x = free[0];
        fight.z = free[1];
        fight.tick(party.stream().map(Player::prey).toList(), .5);
        return party;
    }

    private static Prey spot(Random random) {
        double x, z;
        do {
            x = random.nextDouble() * 45 - 22.5;
            z = random.nextDouble() * 45 - 22.5;
        } while (RUINS.edge(x, z) > -.8);
        return new Prey(x, z, true);
    }

    private static int displays(DuelFight.Mark mark) {
        DangerShape shape = DangerShape.of(mark.ground(), mark.order(), RUINS.side, 6);
        return shape.fields().size() + shape.rim().size();
    }

    @ParameterizedTest
    @EnumSource(
            value = Act.class,
            names = {"DARKNESS", "BRAZIERS", "EYE"})
    void whoeverDoesWhatAFeatAsksForIsNotHurt(Act feat) {
        for (boolean awakened : new boolean[] {false, true})
            for (int players = 1; players <= 2; players++) {
                int hurt = 0, marks = 0, rounds = 40;
                for (int seed = 0; seed < rounds; seed++) {
                    Tale tale = live(feat, awakened, seed, true, players);
                    if (!tale.blows.isEmpty()) hurt++;
                    marks = Math.max(marks, tale.marks);
                    assertEquals(Act.STUN, tale.after, feat + " " + seed + ": he is worn out afterwards");
                    assertEquals(0, tale.healed, feat + " " + seed);
                }
                String who = feat + (awakened ? " awakened" : "") + " against " + players;
                assertTrue(marks <= DangerShape.MAX_DISPLAYS, who + " needs " + marks + " marks");
                assertTrue(hurt <= rounds * players / 10, who + " hurts " + hurt + " of " + rounds);
            }
    }

    @ParameterizedTest
    @EnumSource(
            value = Act.class,
            names = {"DARKNESS", "BRAZIERS", "EYE"})
    void whoeverStandsStillPays(Act feat) {
        int hurt = 0, lucky = 0, rounds = 60;
        for (int seed = 0; seed < rounds; seed++) {
            Tale tale = live(feat, false, seed, false, 1);
            assertTrue(tale.over, feat + " " + seed + " never ends");
            // The star may come to somebody by chance, just when it matters.
            if (tale.healed == 0) lucky++;
            if (tale.blows.stream().mapToInt(Blow::damage).sum() >= 40) hurt++;
        }
        assertEquals(rounds, hurt, feat + " hurts everybody who does nothing");
        assertTrue(lucky <= rounds / 5, feat + " went well " + lucky + " times without anybody doing anything");
    }

    @ParameterizedTest
    @EnumSource(
            value = Act.class,
            names = {"BACKSTAB", "KNIVES", "SICKLES", "STAR", "BOARD"})
    void aCommonBlowMissesWhoeverWatchesIt(Act blow) {
        for (boolean awakened : new boolean[] {false, true}) {
            int hurt = 0, still = 0, rounds = 60;
            for (int seed = 0; seed < rounds; seed++) {
                if (!live(blow, awakened, seed, true, 1).blows.isEmpty()) hurt++;
                if (!live(blow, awakened, seed, false, 1).blows.isEmpty()) still++;
            }
            String name = blow + (awakened ? " awakened" : "");
            assertTrue(hurt <= rounds / 8, name + " hurts " + hurt + " of " + rounds);
            assertTrue(still >= rounds * 3 / 5, name + " hurts only " + still + " of those who stand still");
        }
    }

    private static List<Act> feats(NoxFight fight, double health, int ticks) {
        List<Act> feats = new ArrayList<>();
        Player player = new Player(0, 12, 0);
        Act last = Act.ENTER;
        for (int t = 0; t < ticks && health > 0; t++) {
            player.play(fight);
            fight.tick(List.of(player.prey()), health);
            Act act = fight.act();
            if (act != last && act.feat()) feats.add(act);
            last = act;
            // The hardest blow there is, as often as he can be hurt.
            if (fight.share(Part.HEAD) > 0 && !fight.immune()) health = Math.max(fight.hold(), health - .2);
        }
        assertEquals(0, health);
        return feats;
    }

    @Test
    void everyFeatComesInTurnHoweverHardTheBlows() {
        NoxFight fight = new NoxFight(new Random(3), .5, false);
        assertEquals(List.of(Act.DARKNESS, Act.BRAZIERS, Act.EYE, Act.DARKNESS), feats(fight, 1, 12000));
        assertTrue(fight.awakened(), "the braziers end his first phase");
    }

    @Test
    void whoeverComesBackIntoALostFightGoesOnWhereItEnded() {
        assertEquals(List.of(Act.DARKNESS), feats(new NoxFight(new Random(2), .5, true), .1, 12000));
    }

    @Test
    void nothingHurtsHimBeforeAFeatIsDone() {
        NoxFight fight = new NoxFight(new Random(4), .5, false);
        Player player = new Player(0, 12, 0);
        for (Act feat : new Act[] {Act.DARKNESS, Act.BRAZIERS, Act.EYE}) {
            fight.next(feat);
            for (int t = 0; t < 1500 && fight.act() != feat; t++) turn(fight, player);
            while (fight.act() == feat) {
                assertEquals(0, fight.share(Part.HEAD));
                assertTrue(fight.immune());
                turn(fight, player);
            }
            assertEquals(Act.STUN, fight.act());
            assertTrue(fight.share(Part.HEAD) > 1 && !fight.immune(), "he is worn out");
        }
    }

    private static void turn(NoxFight fight, Player player) {
        player.play(fight);
        fight.tick(List.of(player.prey()), 1);
    }

    @ParameterizedTest
    @EnumSource(
            value = Act.class,
            names = {"BACKSTAB", "KNIVES", "SICKLES", "STAR", "BOARD", "DARKNESS", "BRAZIERS", "EYE"})
    void whateverHeDidHeIsThereWhenItIsOver(Act what) {
        for (boolean awakened : new boolean[] {false, true}) {
            Random random = new Random(5);
            NoxFight fight = new NoxFight(random, .5, awakened);
            Player player = begins(fight, random, 1).getFirst();
            fight.begin(what);
            for (int t = 0; t < 1500 && fight.act() == what; t++) turn(fight, player);
            Act rests = fight.act();
            assertEquals(what.feat() ? Act.STUN : Act.WATCH, rests);
            while (fight.act() == rests) {
                assertTrue(!fight.hidden() && fight.sunk(fight.at()) == 0, what + ": hidden at " + fight.at());
                assertEquals(rests == Act.STUN, fight.share(Part.HEAD) > 1, what + " at " + fight.at());
                turn(fight, player);
            }
        }
    }

    @Test
    void theMarksShowExactlyWhomABlowHits() {
        for (Act act : new Act[] {
            Act.BACKSTAB, Act.KNIVES, Act.SICKLES, Act.STAR, Act.BOARD, Act.DARKNESS, Act.BRAZIERS, Act.EYE
        })
            for (int seed = 0; seed < 30; seed++) {
                Random random = new Random(seed);
                NoxFight fight = new NoxFight(random, .5, seed % 2 == 0);
                begins(fight, random, 3);
                fight.begin(act);
                for (int t = 0; t < 900 && fight.act() == act; t++) {
                    // Everybody stands somewhere else in every tick, so nobody can be where the mark is by luck.
                    List<Prey> party = List.of(spot(random), spot(random), spot(random));
                    List<Boolean> warned = party.stream()
                            .map(p -> fight.threatens(p.x(), p.z()))
                            .toList();
                    for (Blow blow : fight.tick(party, 1))
                        assertTrue(warned.get(blow.who()), act + " without a warning at " + fight.at());
                }
            }
    }

    /** A sickle that has set out and glides towards somebody who stands so far before it and so far beside its way. */
    private static boolean hurts(double far, double aside, int leaps) {
        NoxFight fight = new NoxFight(new Random(1), .5, false);
        fight.watch(1000);
        fight.tick(List.of(new Prey(0, 20, true)), 1);
        fight.sickles.add(new Sickle(0, -14, 0, 0, fight.now() + 1));
        double z = -14 + NoxFight.SETS_OUT + far;
        for (int t = 0; !fight.sickles.isEmpty(); t++) {
            double y = t < leaps || t >= leaps + LEAP.length ? 0 : LEAP[t - leaps];
            if (!fight.tick(List.of(new Prey(aside, y, z, true)), 1).isEmpty()) return true;
        }
        return false;
    }

    @Test
    void aSickleLeavesTimeToLeapWhereverSomebodyStands() {
        for (double far = 4; far < 24; far += .7)
            for (double aside = -NoxFight.HORNS + .1; aside < NoxFight.HORNS; aside += .6) {
                assertTrue(hurts(far, aside, 999), "it goes through whoever does not leap");
                int longest = 0, run = 0;
                for (int leaps = 0; leaps < 70; leaps++) {
                    run = hurts(far, aside, leaps) ? 0 : run + 1;
                    longest = Math.max(longest, run);
                }
                assertTrue(longest >= 8, "only " + longest + " ticks to leap in at " + far + ", " + aside);
            }
    }

    @Test
    void nothingSpoilsALeapOverHisSickles() {
        NoxFight fight = new NoxFight(new Random(4), .5, true);
        Player player = new Player(0, 12, 0);
        for (Act act : new Act[] {Act.SICKLES, Act.KNIVES, Act.BOARD}) {
            fight.next(act);
            for (int t = 0; t < 1500 && fight.act() != act; t++) turn(fight, player);
            for (int t = 0; t < 60; t++) turn(fight, player);
            assertEquals(act, fight.act());
            assertEquals(act == Act.SICKLES, fight.steady(), "frost stops no sickle halfway");
            assertEquals(act == Act.SICKLES, fight.leaping(), "nor does a blow pull anybody down into one");
        }
    }

    @Test
    void theStarNeverRunsAwayFromAnybodyAndNeverIntoAWall() {
        for (int seed = 0; seed < 60; seed++) {
            Random random = new Random(seed);
            NoxFight fight = new NoxFight(random, .5, seed % 2 == 0);
            Player player = begins(fight, random, 1).getFirst();
            fight.begin(Act.DARKNESS);
            double strays = 0;
            for (double[] last = null; fight.act() == Act.DARKNESS; turn(fight, player)) {
                double[] star = fight.shine(0);
                if (last != null) strays += Math.hypot(star[0] - last[0], star[1] - last[1]);
                if (last != null)
                    assertTrue(Math.hypot(star[0] - last[0], star[1] - last[1]) < WALK, "at " + fight.at());
                assertTrue(RUINS.edge(star[0], star[1]) < -NoxFight.LIGHT, seed + ": its light falls on a wall");
                last = star;
            }
            assertTrue(strays > 8, seed + ": it only went " + strays);
        }
    }

    @Test
    void aBrazierThatBurnsKeepsTheShadowAway() {
        for (int seed = 0; seed < 40; seed++) {
            Random random = new Random(seed);
            NoxFight fight = new NoxFight(random, .5, seed % 2 == 0);
            List<Player> party = begins(fight, random, 1 + seed % 2);
            fight.begin(Act.BRAZIERS);
            while (fight.act() == Act.BRAZIERS) {
                party.forEach(player -> player.play(fight));
                fight.tick(party.stream().map(Player::prey).toList(), 1);
                if (fight.act() != Act.BRAZIERS || fight.at() < NoxFight.GUARDS || fight.at() >= NoxFight.TIME)
                    continue;
                assertTrue(Math.hypot(fight.x, fight.z) > NoxFight.CAMPFIRE - .01, seed + ": in the flame");
                for (Hearth hearth : fight.hearths)
                    // It has a moment to get out of the light.
                    if (hearth.burns() && fight.now() > hearth.lit + 60)
                        assertTrue(
                                Math.hypot(fight.x - hearth.x, fight.z - hearth.z) > NoxFight.HALO - .01,
                                seed + ": beside a brazier that burns");
            }
        }
    }

    @Test
    void aPillarStopsTheRayOnlyForWhoeverIsBehindIt() {
        NoxFight fight = new NoxFight(new Random(3), .5, false);
        Column column = new Column(6, 4, 0);
        double way = Math.atan2(column.x - fight.eyeX(), column.z - fight.eyeZ());
        for (double far = 2; far < 4.5; far += .5) {
            double dx = far * Math.sin(way), dz = far * Math.cos(way);
            assertTrue(fight.shades(column, column.x + dx, column.z + dz), "open " + far + " behind it");
            assertTrue(!fight.shades(column, column.x - dx, column.z - dz), "shade " + far + " before it");
            assertTrue(!fight.shades(column, column.x + dz, column.z - dx), "shade " + far + " beside it");
        }
    }
}
