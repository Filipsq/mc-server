package pl.mchosting.server.lowisko;

import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/**
 * The end of {@link CalfLesson}: something huge swims under the raft, leaps before the setting sun, comes up again with a boat
 * on its head and takes the little one home. The player keeps their own eyes.
 */
final class CalfMother {

    /** How many times as long as a grown Lewiatan she is. */
    private static final double SIZE = 1.25;

    private static final double LONG = Giant.LEWIATAN.length * SIZE;

    /** Blocks a tick of her shadow, where it begins behind the raft, and the tick in which it is under it. */
    private static final double PACE = 0.5;

    private static final int FROM = 22;
    private static final int UNDER = (int) (FROM / PACE);

    /** The horn, the leap and how long it is. */
    private static final int HORN = UNDER + 30;

    private static final int LEAP = HORN + 18;
    private static final int FLIES = 54;
    private static final double HIGH = 11.5;
    private static final double AWAY = 27;

    /** She lifts her head out of the water; what the little one says then, and when both of them go. */
    private static final int LIFTS = LEAP + FLIES + 6;

    private static final int HAT = LIFTS + 20;
    private static final int PLAYS = HAT + 44;
    private static final int LEAVES = PLAYS + 50;
    private static final int LEAPS = LEAVES + 40;
    private static final int OVER = LEAPS + 44;

    /** Where her head is then, and how deep it is before and after. */
    private static final double FORTH = 15;

    private static final double ASIDE = -4.2;
    private static final double DEEP = 11;

    private static final int BEAT = 2;

    private final LowiskoPlugin game;
    private final Player player;
    private final CalfFriend calf;
    private final World world;
    private final Location raft;

    /** Where the player looks, flat, and to the right of that. */
    private final Vector ahead;

    private final Vector right;
    private final double heading;
    private GiantBody shadow;
    private GiantBody body;
    private CaptainBeast head;
    private double beat;
    private int age;
    private double before;

    CalfMother(LowiskoPlugin game, Player player, CalfFriend calf) {
        this.game = game;
        this.player = player;
        this.calf = calf;
        this.world = player.getWorld();
        this.raft = player.getLocation();
        // To the sun, if the player looks there at all.
        double off = Math.IEEEremainder(raft.getYaw() - 90, 360);
        double yaw = Math.toRadians(Math.abs(off) < 50 ? 90 : raft.getYaw());
        this.ahead = new Vector(-Math.sin(yaw), 0, Math.cos(yaw));
        this.right = new Vector(-ahead.getZ(), 0, ahead.getX());
        this.heading = Math.atan2(ahead.getX(), ahead.getZ());
    }

    private Location at(double forth, double aside) {
        return raft.clone().add(ahead.clone().multiply(forth)).add(right.clone().multiply(aside));
    }

    /** False when she is gone and the little one with her. */
    boolean tick() {
        age++;
        hears();
        calf();
        if (age < 70) {
            // The mast and the ropes out of the picture.
            Location sun = at(40, 0);
            game.boats()
                    .steered(player)
                    .ifPresent(vessel -> vessel.hull.turn(sun.getX(), sun.getZ(), CalfLesson.CLEAR, 2));
        }
        shadow();
        leap();
        lifts();
        return age < OVER;
    }

    /** Her heart comes nearer. */
    private void hears() {
        double near = Math.clamp(1 - Math.abs(age - UNDER) / 60.0, 0, 1);
        int pause = (int) (22 - 10 * near);
        if (age < HORN && age >= 2 && (age - 2) % pause == 0) {
            Sounds.deep(player, Math.max(0.05, near));
        }
        if (age == HORN) {
            Sounds.horn(player);
        }
    }

    private void calf() {
        CalfSwim swim = calf.swim;
        if (age == 1) {
            Location before = at(6, 2.3);
            swim.dive(0);
            swim.stand(before.getX(), before.getZ(), 0.4);
            swim.feels(CalfSwim.Mood.GLAD);
        }
        // First it looks at whom it tells of her, then after her, and then at its friend again.
        if (age < UNDER + 20 || age >= HAT - 6) {
            swim.watch(raft.getX(), raft.getZ());
        } else {
            Location mum = at(AWAY, age < LEAP ? -10 : -14 + 28 * (age - LEAP) / (double) FLIES);
            swim.watch(mum.getX(), mum.getZ());
        }
        if (age == UNDER - 24) {
            calf.say(CalfFriend.Picture.MOTHER, 54, "To moja mama!");
        }
        if (age == LEAP) {
            swim.feels(CalfSwim.Mood.CALM);
        }
        if (age == HAT) {
            swim.feels(CalfSwim.Mood.GLAD);
            calf.say(CalfFriend.Picture.BOAT, 42, "Ma nową", "czapkę!");
        }
        if (age == PLAYS) {
            swim.feels(CalfSwim.Mood.ASKS);
            calf.say(CalfFriend.Picture.MOTHER, 48, "Lubi berka!", "Złapiesz ją?");
        }
        if (age == LEAVES) {
            swim.feels(CalfSwim.Mood.GLAD);
            calf.say(CalfFriend.Picture.SELF, 46, "Wrócę do Ciebie!", "Pa, pa!");
        }
        if (age == LEAPS) {
            Location over = at(9.5, 2);
            swim.leap(over.getX(), over.getZ(), 2.9, 26, 1);
            calf.enjoys(40);
        }
        if (age > LEAPS + 8 && !swim.leaps()) {
            Location far = at(60, -6);
            swim.swim(far.getX(), far.getZ(), 0.5);
            swim.dive(3);
        }
    }

    private void shadow() {
        if (age == 2) {
            shadow = body(GiantBody.Look.SHADOW, flat());
        }
        if (shadow == null) {
            return;
        }
        beat += 0.13;
        if (age % BEAT == 0) {
            shadow.pose(flat(), BEAT);
            // The water over her is not still.
            Location over = at(age * PACE - FROM, 0);
            over.setY(Vessel.WATER + 0.1);
            player.spawnParticle(Particle.BUBBLE_POP, over, 3, LONG * 0.2, 0.02, LONG * 0.2, 0.02);
        }
        if (age == LEAP - 4) {
            shadow.remove();
            shadow = null;
        }
    }

    private GiantRig.Pose flat() {
        Location at = at(age * PACE - FROM, 0);
        return new GiantRig.Pose(at.getX(), Beast.SURFACE - 2, at.getZ(), heading, 0, 0, 0, beat, 1.1);
    }

    private GiantBody body(GiantBody.Look look, GiantRig.Pose pose) {
        GiantBody made = new GiantBody(game, world, Giant.LEWIATAN, pose, look, false, SIZE);
        made.forAll(false);
        made.show(player, true);
        return made;
    }

    /** Across the sun, as {@link Beast} leaps. */
    private void leap() {
        int clock = age - LEAP;
        if (clock < 0 || clock > FLIES + 2) {
            return;
        }
        GiantRig rig = GiantRig.of(Giant.LEWIATAN);
        double part = Math.min(1, clock / (double) FLIES);
        double wide = 38;
        double low = Beast.SURFACE - rig.top * SIZE - 1.6;
        double y = low + (HIGH + rig.top * SIZE) * 4 * part * (1 - part);
        double steep = Math.atan2((HIGH + rig.top * SIZE) * 4 * (1 - 2 * part), wide);
        Location at = at(AWAY, (part - 0.5) * wide);
        beat += 0.12;
        GiantRig.Pose pose = new GiantRig.Pose(
                at.getX(),
                y,
                at.getZ(),
                Math.atan2(right.getX(), right.getZ()),
                steep,
                Math.sin(Math.PI * part) * -0.3,
                Math.sin(Math.PI * part) * 0.55,
                beat,
                1.3);
        if (clock == 0) {
            body = body(GiantBody.Look.BRIGHT, pose);
        } else if (body != null && age % BEAT == 0) {
            body.pose(pose, BEAT);
        }
        double nose = y + Math.sin(steep) * rig.nose * SIZE;
        if (before < Beast.SURFACE && nose >= Beast.SURFACE) {
            splash(at(AWAY, (part - 0.5) * wide + Math.cos(steep) * rig.nose * SIZE), 160, 2);
            sound(Sound.ENTITY_DOLPHIN_JUMP, 1, 0.55f);
            sound(Sound.ENTITY_PLAYER_SPLASH_HIGH_SPEED, 1, 0.6f);
        }
        before = nose;
        if (nose > Beast.SURFACE && clock % 2 == 0) {
            Location drops = at.clone();
            drops.setY(y);
            player.spawnParticle(Particle.FALLING_WATER, drops, 40, LONG * 0.22, 0.5, LONG * 0.22, 0, null, true);
        }
        if (clock == (int) (FLIES * 0.8)) {
            crash(at(AWAY, 0.36 * wide));
        }
        if (clock >= FLIES + 2 && body != null) {
            body.remove();
            body = null;
        }
    }

    private void crash(Location water) {
        splash(water, 420, 4);
        sound(Sound.ENTITY_PLAYER_SPLASH_HIGH_SPEED, 1, 0.5f);
        sound(Sound.ENTITY_GENERIC_SPLASH, 1, 0.5f);
        sound(Sound.ENTITY_GENERIC_EXPLODE, 0.3f, 0.5f);
        // The wave reaches the raft.
        game.boats().steered(player).ifPresent(vessel -> vessel.hull.nudge(-ahead.getX() * 0.16, -ahead.getZ() * 0.16));
    }

    /** Her head comes out of the water behind the little one, and there is a boat on it. */
    private void lifts() {
        if (age < LIFTS || age > LEAPS + 30) {
            return;
        }
        beat += 0.12;
        if (age == LIFTS) {
            head = new CaptainBeast(game, player, rears(), SIZE, true);
        } else if (head != null && age % BEAT == 0) {
            head.pose(rears(), BEAT);
        }
        Location neck = at(FORTH, ASIDE);
        if (age == LIFTS + 6) {
            splash(neck, 200, 2.2);
            sound(Sound.ENTITY_PLAYER_SPLASH_HIGH_SPEED, 0.8f, 0.7f);
        }
        if (age > LIFTS + 6 && age < LIFTS + 50 && age % 2 == 0 && head != null) {
            head.drips(rears(), 22);
        }
        if (age == LEAPS + 16) {
            splash(neck, 160, 2.2);
            sound(Sound.ENTITY_GENERIC_SPLASH, 0.8f, 0.6f);
        }
        if (age == LEAPS + 30 && head != null) {
            head.remove();
            head = null;
        }
    }

    private GiantRig.Pose rears() {
        double up = 1 - Math.pow(1 - Math.clamp((age - LIFTS) / 30.0, 0, 1), 3);
        double down = Math.clamp((age - LEAPS - 4) / 24.0, 0, 1);
        double looks = Math.sin((age - LIFTS) * 0.07);
        Location place = at(FORTH, ASIDE);
        double y = Vessel.WATER + 2.4 - DEEP * (1 - up + down * down) + 0.15 * Math.sin(age * 0.1);
        // Now at the little one, now at its friend.
        double towards = Math.atan2(raft.getX() - place.getX(), raft.getZ() - place.getZ());
        return CaptainBeast.rears(place.getX(), y, place.getZ(), towards + 0.2 * looks * up, 0.1 * looks, beat, SIZE);
    }

    private void splash(Location at, int drops, double wide) {
        at.setY(Vessel.WATER + 0.2);
        player.spawnParticle(Particle.SPLASH, at, drops, wide, 0.4, wide, 0.4, null, true);
        player.spawnParticle(Particle.CLOUD, at, drops / 8, wide * 0.8, 0.3, wide * 0.8, 0.12, null, true);
        player.spawnParticle(Particle.BUBBLE_POP, at, drops / 6, wide, 0.1, wide, 0.1, null, true);
    }

    private void sound(Sound sound, float volume, float pitch) {
        player.playSound(player, sound, SoundCategory.NEUTRAL, volume, pitch);
    }

    void remove() {
        if (shadow != null) {
            shadow.remove();
            shadow = null;
        }
        if (body != null) {
            body.remove();
            body = null;
        }
        if (head != null) {
            head.remove();
            head = null;
        }
    }
}
