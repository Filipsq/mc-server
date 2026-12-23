package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Technique.Motion.*;

import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.util.Vector;
import org.joml.Matrix4f;

/** One cast, advanced on the combat clock. Uses the follower's own displays, including in the plaza. */
final class CompanionAttack {
    private final Expedition room;
    private final Expedition.Member owner;
    private final ItemDisplay model;
    private final Expedition.Walk walk;
    private final Battle battle;
    private final Pack pack;
    private final int wave, tier, damage, hero;
    private final Technique skill;
    private final Technique.Motion motion;
    private final Particle.DustOptions dust;
    private final Location home;
    private Location start, focus;
    private int age, lastFunnel;
    private int bounces, recoil;
    private Vector velocity;
    private double distanceLeft;

    CompanionAttack(
            Expedition room, Expedition.Member owner, ItemDisplay model, Expedition.Walk walk, int hero, int damage) {
        this.room = room;
        this.hero = hero;
        this.owner = owner;
        this.model = model;
        this.walk = walk;
        this.damage = damage;
        battle = room.battle;
        pack = room.pack;
        wave = battle == null ? 0 : battle.wave;
        tier = owner.roster.stars[hero];
        skill = Technique.of(hero);
        motion = skill.motion();
        dust = new Particle.DustOptions(Color.fromRGB(skill.rgb()), 1.15f * skill.scale(tier));
        home = model.getLocation();
        start = home;
        if (motion == SHELL) steer(home);
        else focus = aim(home);
        duration(1);
    }

    private Location aim(Location from) {
        return room.fray.companionAim(owner, from, skill.range(tier), 1.35 + skill.radius(tier) * .55, motion.moves());
    }

    private void duration(int ticks) {
        model.setTeleportDuration(ticks);
        if (walk != null) for (ItemDisplay part : walk.legs) part.setTeleportDuration(ticks);
    }

    boolean tick() {
        if (!model.isValid()) return false;
        if (owner.fallen != null
                || !owner.player.isOnline()
                || !room.party.contains(owner)
                || room.battle != battle
                || room.pack != pack
                || (battle != null && (battle.wave != wave || !room.engaged()))) {
            return finish();
        }
        age++;
        if (age > skill.duration()) return finish();
        if (motion == SHELL) return rollShell();
        if (motion.moves()) {
            int index = (age - 1) / skill.beat();
            double t = (age - index * skill.beat()) / (double) skill.beat();
            if (index > 0 && age == skill.impact(index - 1) + 1) {
                start = model.getLocation();
            }
            Location at = point(index, t);
            pose(at, t);
            trail(at, t);
            if (age == skill.impact(index)) impact(at, index);
        } else {
            pose(home.clone(), (age % skill.beat()) / (double) skill.beat());
            for (int i = 0; i < skill.hits(); i++) {
                int remaining = skill.impact(i) - age;
                if (remaining < 0 || remaining >= skill.flight()) continue;
                double t = 1 - remaining / (double) skill.flight();
                Location at = point(i, t);
                trail(at, t);
                if (remaining == 0) impact(at, i);
            }
        }
        return true;
    }

    /** Re-aim from the actual shell after each rebound, never from the player. */
    private void steer(Location from) {
        focus = aim(from);
        velocity = focus.toVector().subtract(from.toVector());
        distanceLeft = velocity.length();
        if (distanceLeft < .001) velocity = owner.player.getEyeLocation().getDirection();
        velocity.normalize();
    }

    private boolean rollShell() {
        if (bounces >= skill.hits()) return finish();
        Location at = model.getLocation();
        if (recoil > 0) {
            at.add(velocity.clone().multiply(-.6));
            pose(at, 0);
            trail(at, 0);
            if (--recoil == 0) steer(at);
            return true;
        }
        // Sweep at sub-block intervals so even a small enemy between two server ticks is hit.
        double step = Math.min(distanceLeft, skill.range(tier) / (skill.beat() - 2));
        int samples = Math.max(1, (int) Math.ceil(step / .35));
        for (int i = 0; i < samples; i++) {
            at.add(velocity.clone().multiply(step / samples));
            distanceLeft -= step / samples;
            if (distanceLeft < .001 || room.fray.shellContact(at, skill.radius(tier) * .45)) {
                impact(at, bounces++);
                recoil = 2;
                break;
            }
        }
        pose(at, 0);
        trail(at, 0);
        return true;
    }

    private Location point(int index, double t) {
        var path = skill.path(index, t);
        Vector line = focus.toVector().subtract(start.toVector());
        Vector forward = focus.toVector().subtract(home.toVector()).setY(0);
        if (forward.lengthSquared() < .001) forward.setZ(1);
        forward.normalize();
        Vector side = new Vector(-forward.getZ(), 0, forward.getX());
        Location at = start.clone()
                .add(line.multiply(path.along()))
                .add(side.multiply(path.side()))
                .add(0, path.up(), 0);
        if (motion.moves() && index > 0) {
            double rebound = switch (motion) {
                case ROLL -> 2.8;
                case DIVE, DASH -> 2;
                default -> .65;
            };
            at.subtract(forward.multiply(rebound * 4 * t * (1 - t)));
        }
        return at;
    }

    private void pose(Location at, double t) {
        float yaw = Facing.yaw(focus.getX() - home.getX(), focus.getZ() - home.getZ()) + 180;
        at.setYaw(motion == SHELL ? age * 54 : yaw);
        at.setPitch(0);
        model.teleport(at);
        float size = walk == null ? 1.3f + .18f * tier : walk.size;
        float lift = (float) Math.sin(t * Math.PI);
        boolean whole = walk != null && walk.whole();
        Matrix4f base = new Matrix4f().scale(size * skill.scale(tier) * (1 + .08f * lift));
        switch (motion) {
            case SLAM -> base.rotateX(.55f * lift - .25f);
            case ROLL -> base.rotateX(age * .65f);
            case LEAF, CUT -> base.rotateY((float) (t * Math.PI * 2));
            case DIVE, DASH -> base.rotateX(-.48f * lift);
            default -> {}
        }
        if (whole) {
            // Its bones hang on one another, so none is turned alone: they go on with their own moves, faster.
            for (ItemDisplay part : walk.legs) part.teleport(at);
            walk.base = base;
            walk.goal = motion.moves() ? 1 : .5f;
            walk.pace = motion.moves() ? 1 : 0;
            walk.live();
            walk.show(model, 1);
            return;
        }
        transform(model, base);
        if (walk == null) return;
        walk.sent = null;
        for (int i = 0; i < walk.legs.length; i++) {
            ItemDisplay part = walk.legs[i];
            part.teleport(at);
            Matrix4f matrix = CompanionGait.part(walk.rig, base, i, age / 3, lift);
            var bone = walk.rig.parts()[i];
            if (motion == SHELL) matrix = new Matrix4f().scale(.001f);
            else if (motion == SLAM && (bone == CompanionGait.Part.ARM || bone == CompanionGait.Part.WING)) {
                float[] joint = walk.rig.joints()[i];
                matrix = new Matrix4f(base).translate(-joint[0], joint[1], -joint[2]);
                if (bone == CompanionGait.Part.ARM) matrix.rotateX(1.9f * lift - .35f);
                else matrix.rotateZ(walk.rig.sides()[i] * (.85f * lift - .25f));
                matrix.translate(joint[0], -joint[1], joint[2]);
            }
            transform(part, matrix);
        }
    }

    private static void transform(ItemDisplay display, Matrix4f matrix) {
        display.setInterpolationDelay(0);
        display.setInterpolationDuration(1);
        display.setTransformationMatrix(matrix);
    }

    private boolean finish() {
        duration(5);
        model.teleport(home);
        if (walk != null) {
            walk.sent = null;
            for (ItemDisplay part : walk.legs) part.teleport(home);
        }
        room.heroPose(model, tier, false);
        return false;
    }

    private void dot(Location at) {
        room.world.spawnParticle(Particle.DUST, at, 1, .02, .02, .02, 0, dust);
    }

    private void trail(Location at, double t) {
        dot(at);
        switch (motion) {
            case FOAM -> {
                room.world.spawnParticle(Particle.BUBBLE_POP, at, 3, .15, .15, .15, 0);
                for (int i = 0; i < 6; i++) {
                    double a = i * Math.PI / 3 + age * .15;
                    dot(at.clone().add(.24 * Math.cos(a), .24 * Math.sin(a), .12 * Math.cos(a)));
                }
            }
            case STORM, LEAF, ORBIT -> {
                // A sustained funnel is shared by the volleys in flight.
                if (motion == STORM && lastFunnel == age) return;
                lastFunnel = age;
                Location center = motion == STORM ? focus : at;
                for (int i = 0; i < 6; i++) {
                    double a = age * .55 + i * 2.4;
                    double radius = skill.radius(tier) * (.28 + i * .12);
                    dot(center.clone().add(Math.cos(a) * radius, i * .35 - .7, Math.sin(a) * radius));
                }
                if (motion == LEAF) room.world.spawnParticle(Particle.HAPPY_VILLAGER, at, 3, .5, .3, .5, 0);
            }
            case RAY -> {
                if (t == 1) for (int i = 1; i < 32; i++) dot(point(0, i / 32.));
            }
            case ROOT -> {
                for (int i = 1; i < 5; i++) dot(at.clone().add(0, .35 * i, 0));
            }
            case BREATH -> room.world.spawnParticle(Particle.DUST, at, 7, t, t, t, 0, dust);
            case CUT, DASH, DIVE -> room.world.spawnParticle(Particle.CRIT, at, 4, .3, .2, .3, .025);
            default -> room.world.spawnParticle(Particle.DUST, at, 3, .16, .15, .16, 0, dust);
        }
    }

    private void impact(Location at, int index) {
        double radius = skill.radius(tier);
        int sparks = skill.sparks(tier);
        for (int i = 0; i < sparks; i++) {
            double angle = 2 * Math.PI * i / sparks;
            dot(at.clone().add(Math.cos(angle) * radius, -.45, Math.sin(angle) * radius));
        }
        // The region leaves its material at the point of contact.
        Particle material = switch (hero / 15) {
            case 1 -> Particle.HAPPY_VILLAGER;
            case 2 -> Particle.FALLING_DUST;
            case 3 -> Particle.SNOWFLAKE;
            case 4 -> Particle.SPLASH;
            case 5 -> Particle.SPORE_BLOSSOM_AIR;
            case 6 -> Particle.FLAME;
            case 7 -> Particle.CHERRY_LEAVES;
            case 8 -> Particle.END_ROD;
            case 9 -> Particle.ELECTRIC_SPARK;
            case 10 -> Particle.REVERSE_PORTAL;
            default -> Particle.CRIT;
        };
        if (material == Particle.FALLING_DUST)
            room.world.spawnParticle(
                    material, at, sparks, .8, .55, .8, .02, org.bukkit.Material.SAND.createBlockData());
        else room.world.spawnParticle(material, at, sparks, .6, .35, .6, .04);
        Sound sound = switch (motion) {
            case SLAM, ROLL, SHELL -> Sound.BLOCK_ANVIL_LAND;
            case FOAM -> Sound.ENTITY_GENERIC_SPLASH;
            case STORM, DIVE, CUT, LEAF -> Sound.ENTITY_PLAYER_ATTACK_SWEEP;
            default -> Sound.BLOCK_AMETHYST_BLOCK_CHIME;
        };
        room.world.playSound(at, sound, .45f, .85f + index * .12f);
        if (battle != null) room.fray.companionImpact(owner, at, radius, skill.damage(damage, tier, index));
    }
}
