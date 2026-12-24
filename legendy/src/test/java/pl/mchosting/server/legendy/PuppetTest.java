package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.Puppet.Pose;
import pl.mchosting.server.legendy.Puppet.State;

final class PuppetTest {
    private static final double SIZE = 1.6;

    /** A goblin shield bearer that has finished appearing at frame 10. */
    private static Puppet ready() {
        Puppet puppet = new Puppet(0, 0, 3);
        puppet.step(10, 0, 0, SIZE, false);
        puppet.step(11, 0, 0, SIZE, false);
        return puppet;
    }

    @Test
    void growsOutOfTheFloorBeforeItMoves() {
        Puppet puppet = new Puppet(0, 0, 3);
        assertTrue(puppet.start().sy() < .1, "starts tiny");
        Pose first = puppet.step(10, .6, .6, SIZE, false);
        assertEquals(State.SPAWN, puppet.state());
        assertTrue(first.sy() > 1, "overshoots a little");
        puppet.step(11, .6, .6, SIZE, false);
        puppet.step(12, .6, .6, SIZE, false);
        assertEquals(State.WALK, puppet.state());
    }

    @Test
    void walkingBobsAndSwaysInsteadOfSliding() {
        Puppet puppet = ready();
        float lowest = 1, highest = -1, left = 0, right = 0;
        for (int now = 12; now < 24; now++) {
            Pose pose = puppet.step(now, .57, .57, SIZE, false);
            assertEquals(State.WALK, puppet.state());
            assertTrue(pose.pitch() > 0, "leans towards where it goes");
            lowest = Math.min(lowest, pose.y());
            highest = Math.max(highest, pose.y());
            left = Math.min(left, pose.roll());
            right = Math.max(right, pose.roll());
        }
        assertTrue(highest - lowest > .02, "the body goes up and down");
        assertTrue(left < -.02 && right > .02, "the body rolls to both sides");
    }

    @Test
    void runningLeansFurtherThanWalkingAndBackingOffLeansBack() {
        Puppet walker = ready(), runner = ready(), coward = ready();
        Pose walk = walker.step(12, .57, .57, SIZE, false);
        Pose run = runner.step(12, 1.2, 1.2, SIZE, false);
        Pose back = coward.step(12, .57, -.57, SIZE, false);
        assertEquals(State.RUN, runner.state());
        assertTrue(run.pitch() > walk.pitch());
        assertTrue(back.pitch() < 0);
    }

    @Test
    void standingStillBreathes() {
        Puppet puppet = ready();
        Pose a = puppet.step(12, 0, 0, SIZE, false), b = puppet.step(14, 0, 0, SIZE, false);
        assertEquals(State.IDLE, puppet.state());
        assertNotEquals(a.sy(), b.sy());
        assertTrue(Math.abs(a.sy() - 1) < .05 && Math.abs(a.pitch()) < .01, "breathing stays small");
    }

    @Test
    void aNewTargetGetsAHopAfterTheModelHasAppeared() {
        Puppet puppet = new Puppet(0, 0, 3);
        puppet.step(10, 0, 0, SIZE, false);
        puppet.alert(10);
        puppet.step(11, 0, 0, SIZE, false);
        assertEquals(State.SPAWN, puppet.state(), "appearing comes first");
        Pose hop = puppet.step(12, 0, 0, SIZE, false);
        assertEquals(State.TARGET_ACQUIRED, puppet.state());
        assertTrue(hop.y() > .1);
        puppet.step(13, 0, 0, SIZE, false);
        puppet.step(14, 0, 0, SIZE, false);
        assertEquals(State.IDLE, puppet.state());
    }

    @Test
    void windsUpLungesAndRecovers() {
        Puppet puppet = ready();
        puppet.windup(12, 17);
        Pose early = puppet.step(12, 0, 0, SIZE, false);
        Pose late = puppet.step(16, 0, 0, SIZE, false);
        assertEquals(State.ATTACK_WINDUP, puppet.state());
        assertTrue(late.pitch() < early.pitch(), "rears back more and more");
        puppet.strike(17);
        Pose blow = puppet.step(17, 0, 0, SIZE, false);
        assertEquals(State.ATTACK, puppet.state());
        assertTrue(blow.z() > .1 && blow.pitch() > .2, "lunges forward");
        Pose settling = puppet.step(18, 0, 0, SIZE, false);
        assertEquals(State.ATTACK_RECOVERY, puppet.state());
        assertTrue(settling.z() < blow.z() && settling.z() > 0);
        puppet.step(19, 0, 0, SIZE, false);
        puppet.step(20, 0, 0, SIZE, false);
        assertEquals(State.IDLE, puppet.state());
    }

    @Test
    void everyKindOfEnemyWindsUpDifferently() {
        java.util.Set<Pose> poses = new java.util.HashSet<>();
        for (int role = 0; role < Pack.NAMES.length; role++) {
            if (role == 6) continue;
            Puppet puppet = new Puppet(0, role, 3);
            puppet.step(10, 0, 0, SIZE, false);
            puppet.step(11, 0, 0, SIZE, false);
            puppet.windup(12, 13);
            poses.add(puppet.step(12, 0, 0, SIZE, false));
        }
        assertEquals(Pack.NAMES.length - 1, poses.size());
    }

    @Test
    void aSlowIsNoStunButAFreezeIs() {
        Puppet puppet = ready();
        puppet.step(12, 0, 0, SIZE, true);
        assertNotEquals(State.STUNNED, puppet.state(), "held for one frame, as a slow does every other frame");
        puppet.step(13, 0, 0, SIZE, true);
        assertEquals(State.STUNNED, puppet.state());
    }

    @Test
    void aHitFlinchesBackwards() {
        Puppet puppet = ready();
        puppet.step(12, .57, .57, SIZE, false);
        Pose flinch = puppet.hurt();
        assertEquals(State.HURT, puppet.state());
        assertTrue(flinch.pitch() < 0 && flinch.z() < 0 && flinch.sy() < 1);
        puppet.step(13, .57, .57, SIZE, false);
        assertEquals(State.WALK, puppet.state(), "walks on in the next frame");
    }

    @Test
    void anEnemyBetweenTwoPlayersDoesNotHopAllTheTime() {
        Puppet puppet = ready();
        puppet.alert(12);
        puppet.step(12, 0, 0, SIZE, false);
        assertEquals(State.TARGET_ACQUIRED, puppet.state());
        puppet.step(13, 0, 0, SIZE, false);
        puppet.step(14, 0, 0, SIZE, false);
        puppet.alert(15);
        puppet.step(15, 0, 0, SIZE, false);
        assertEquals(State.IDLE, puppet.state());
        puppet.alert(30);
        puppet.step(30, 0, 0, SIZE, false);
        assertEquals(State.TARGET_ACQUIRED, puppet.state());
    }

    @Test
    void everyCreatureDiesItsOwnWayAndVanishesAtTheEnd() {
        java.util.Set<Pose> falls = new java.util.HashSet<>();
        // The assassins of the ten regions are ten different creatures (goblin, scorpion, yeti... reaper).
        for (int region = 0; region < 10; region++) {
            Puppet puppet = new Puppet(region, 3, 3);
            puppet.step(10, 0, 0, SIZE, false);
            puppet.step(11, 0, 0, SIZE, false);
            puppet.die();
            assertEquals(State.DEATH, puppet.state());
            assertFalse(puppet.gone(11 + Puppet.DEATH_FRAMES - 1));
            falls.add(puppet.step(13, 0, 0, SIZE, false));
            Pose last = puppet.death(Puppet.DEATH_FRAMES - 1);
            assertTrue(last.sx() < .1 && last.sy() < .1 && last.sz() < .1, "shrinks away before it is removed");
            assertTrue(puppet.gone(11 + Puppet.DEATH_FRAMES));
        }
        assertEquals(10, falls.size());
    }

    @Test
    void noFrameTurnsHalfACircleOrMore() {
        // The client blends turns along the shortest way, so a jump of half a circle would spin the wrong way.
        for (int region = 0; region < 10; region++)
            for (int role = 0; role < 10; role++) {
                Puppet puppet = new Puppet(region, role, 3);
                Pose before = puppet.die();
                for (int k = 1; k < Puppet.DEATH_FRAMES; k++) {
                    Pose next = puppet.death(k);
                    assertTrue(Math.abs(next.pitch() - before.pitch()) < Math.PI * .9, "pitch, region " + region);
                    assertTrue(Math.abs(next.yaw() - before.yaw()) < Math.PI * .9, "yaw, region " + region);
                    before = next;
                }
            }
    }

    @Test
    void nobodyGoesFlatWhileDying() {
        for (int region = 0; region < 10; region++)
            for (int role = 0; role < 10; role++) {
                Puppet puppet = new Puppet(region, role, 3);
                puppet.step(10, 0, 0, SIZE, false);
                puppet.step(11, 0, 0, SIZE, false);
                Pose pose = puppet.die();
                for (int k = 0; k < Puppet.DEATH_FRAMES; k++) {
                    if (k > 0) pose = puppet.step(11 + k, 0, 0, SIZE, false);
                    String who = "enemy " + (region * 10 + role) + ", frame " + k;
                    assertEquals(pose.sx(), pose.sy(), 1e-4, who);
                    assertEquals(pose.sx(), pose.sz(), 1e-4, who);
                }
            }
    }
}
