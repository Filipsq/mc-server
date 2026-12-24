package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Fray.vec;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.WyrmFight.Act;
import pl.mchosting.server.legendy.WyrmFight.Blow;
import pl.mchosting.server.legendy.WyrmFight.Fall;
import pl.mchosting.server.legendy.WyrmFight.Heart;
import pl.mchosting.server.legendy.WyrmFight.Mark;
import pl.mchosting.server.legendy.WyrmFight.Part;
import pl.mchosting.server.legendy.WyrmFight.Prey;
import pl.mchosting.server.legendy.WyrmFight.Swoop;
import pl.mchosting.server.legendy.combat.Targeting;
import pl.mchosting.server.legendy.rig.Rig;
import pl.mchosting.server.legendy.rig.Stance;

/**
 * Skeld's fight in his {@link Lair} as the party lives through it. {@link WyrmFight} says what happens, {@link WyrmMotion}
 * and {@link WyrmBody} move him and {@link WyrmProps} puts the rest on the floor; this class lets the blows count, makes
 * the noise, and tells the weapons which part of him they reach.
 */
final class WyrmStage implements Duel {
    /** Ticks between two poses, and how long the client blends into one: a little longer, which hides a late packet. */
    private static final int EVERY = 2, BLEND = 3;
    /** Both players of a party share their health: what hits everybody at once takes this much from each of them. */
    private static final double SHARED = .65;
    /** The share of his whole health that one heart of the armour stands. */
    private static final double HEART = .028;
    /** How fast a blow throws somebody, and how fast he makes room for himself: gently, and when he comes down on them. */
    private static final double THROW = .85, NUDGE = .24, SHOVE = .7;

    private static final int FROST = 0x9fe6ff, SHOCK = 0xd8f4ff;
    /** The time of day in the blizzard. */
    private static final long MIDNIGHT = 18000;

    private final Expedition room;
    private final World world;
    private final Location middle;
    private final WyrmFight fight;
    private final WyrmMotion motion;
    private final WyrmBody body;
    private final WyrmProps props;
    private final ItemDisplay mark;
    private final List<Piece> pieces = new ArrayList<>();
    private final Map<Heart, Core> cores = new IdentityHashMap<>();

    private int clock, allowed;
    private Act act = Act.ENTER;
    /** Ticks since he died. */
    private int dead;

    private boolean night;

    /** A part of his body: a cylinder round the head or a paw. */
    private final class Piece implements Limb {
        final Part part;
        final double radius, height;
        final ItemDisplay stand;
        Location feet;

        Piece(Part part, double radius, double height) {
            this.part = part;
            this.radius = radius;
            this.height = height;
            stand = stand(middle);
            feet = middle.clone();
        }

        /** Looks where it is by now. */
        void follow() {
            Vector3f at = switch (part) {
                case HEAD -> body.point("head", 0, -1, 10);
                case RIGHT -> body.point("paw_r", 0, -1, 4);
                case LEFT -> body.point("paw_l", 0, -1, 4);
            };
            // What lies on the ice stands on it.
            double y = at.y - height / 2;
            feet = middle.clone().add(at.x, y < 1.2 ? 0 : y, at.z);
            if (stand.getLocation().distanceSquared(feet) > .04) stand.teleport(feet);
        }

        Targeting.Body shape() {
            return new Targeting.Body(vec(feet), radius, height);
        }

        @Override
        public Entity mark() {
            return stand;
        }

        @Override
        public Entity bearer() {
            return mark;
        }

        @Override
        public boolean flesh() {
            return true;
        }

        @Override
        public Location feet() {
            return feet.clone();
        }

        @Override
        public double radius() {
            return radius;
        }

        @Override
        public double height() {
            return height;
        }

        @Override
        public double share() {
            return motion.dying() ? 0 : fight.share(part);
        }
    }

    /** A heart of his armour. */
    private final class Core implements Limb {
        final Heart heart;
        final ItemDisplay stand;

        Core(Heart heart) {
            this.heart = heart;
            stand = props.heart(heart);
        }

        @Override
        public Entity mark() {
            return stand;
        }

        @Override
        public Entity bearer() {
            return stand;
        }

        @Override
        public boolean flesh() {
            return false;
        }

        @Override
        public Location feet() {
            return props.at(heart.x, 0, heart.z);
        }

        @Override
        public double radius() {
            return .95;
        }

        @Override
        public double height() {
            return 2.8;
        }

        @Override
        public double share() {
            return heart.whole() && fight.hearts.contains(heart) ? 1 : 0;
        }
    }

    /** @param first the feat he shows as soon as he has come, or null (tests) */
    WyrmStage(Expedition room, Act first) {
        this.room = room;
        middle = room.center();
        world = middle.getWorld();
        Battle battle = room.battle;
        fight = new WyrmFight(
                ThreadLocalRandom.current(), (double) battle.threshold() / battle.maxEnemy(), battle.awakened);
        fight.next(first);
        Rig rig = RigBoss.load(WyrmBody.KEY);
        motion = new WyrmMotion(rig, fight);
        body = new WyrmBody(rig, middle, motion.tick(), motion);
        if (battle.awakened) body.rage();
        props = new WyrmProps(middle, fight);
        mark = stand(middle);
        pieces.add(new Piece(Part.HEAD, 2.6, 4));
        pieces.add(new Piece(Part.RIGHT, 2.1, 3.4));
        pieces.add(new Piece(Part.LEFT, 2.1, 3.4));
        pieces.forEach(Piece::follow);
        battle.held = battle.enemy;
    }

    /** Nothing to be seen: a place that others can look at. */
    private static ItemDisplay stand(Location at) {
        return at.getWorld().spawn(at, ItemDisplay.class, e -> {
            e.setPersistent(false);
            e.setTeleportDuration(0);
        });
    }

    // ---------------------------------------------------------------- the clock

    @Override
    public void frame() {
        Battle battle = room.battle;
        // Frost holds him in his blows, but nothing stops a feat that has begun.
        if (battle.freeze > 0 && battle.enemy > 0 && !fight.immune()) {
            world.spawnParticle(Particle.SNOWFLAKE, pieces.getFirst().feet().add(0, 2, 0), 30, 2, 1.5, 2, .02);
            return;
        }
        allowed = Math.min(allowed + 5, 10);
    }

    @Override
    public void tick() {
        Battle battle = room.battle;
        if (allowed == 0 || battle == null) return;
        allowed--;
        clock++;
        props.settle();
        if (battle.enemy <= 0) falls();
        else fights(battle);
        Stance stance = motion.tick();
        if (motion.jumped()) body.show(stance, motion, 0);
        else if (quick()) body.show(stance, motion, EVERY);
        else if (clock % EVERY == 0) body.show(stance, motion, BLEND);
        body.tick();
        makeRoom();
        if (motion.dying()) return;
        for (Piece piece : pieces) {
            piece.follow();
            body.open(piece.part, piece.share() > 1);
        }
        breath();
        heed();
    }

    private void fights(Battle battle) {
        List<Prey> party = new ArrayList<>();
        for (Member m : room.party) {
            Location at = m.player.getLocation();
            party.add(new Prey(at.getX() - middle.getX(), at.getZ() - middle.getZ(), m.fallen == null));
        }
        List<Blow> blows = fight.tick(party, (double) battle.enemy / battle.maxEnemy());
        if (fight.act() != act) {
            Act before = act;
            act = fight.act();
            ends(before);
            begins();
        }
        props.tick();
        for (Blow blow : blows) land(battle, blow);
        battle.enemy = Math.min(battle.maxEnemy(), battle.enemy + (int) (fight.healed() * battle.maxEnemy()));
        battle.awakened |= fight.awakened();
        battle.held = fight.immune() ? battle.enemy : (int) (fight.hold() * battle.maxEnemy());
        cues();
        weather();
    }

    /** Whether something comes down so fast that the client has to follow it every tick. */
    private boolean quick() {
        int t = fight.at(), impact = fight.impact();
        return switch (fight.act()) {
            case SLAM -> near(t, impact) || fight.twice() && near(t, impact + WyrmFight.ECHO);
            case SWEEP -> t >= impact - 3 && t <= impact + WyrmFight.ACROSS + 2;
            case BITE -> near(t, impact);
            case AVALANCHE -> near(t, STOMP);
            default -> false;
        };
    }

    private static boolean near(int t, int blow) {
        return t >= blow - 6 && t <= blow + 2;
    }

    private void land(Battle battle, Blow blow) {
        Member m = room.party.get(blow.who());
        // Whoever has just been helped up is left alone for a moment; no roll lasts that long.
        if (m.chain.evade > room.frame + 2) return;
        if (blow.dodge() && room.frame <= m.chain.evade) {
            // Several shards may miss him in one roll.
            if (m.chain.perfect != m.chain.evade) room.flawless(m);
            m.chain.perfect = m.chain.evade;
            return;
        }
        boolean shared = !blow.dodge() && room.party.size() > 1;
        int hurts = shared ? (int) Math.ceil(blow.damage() * SHARED) : blow.damage();
        m.damage(battle, hurts, room.frame, room.party.size());
        m.player.playHurtAnimation(0);
        m.player.playSound(m.player, Sound.ENTITY_PLAYER_HURT_FREEZE, 1, .8f);
        if (blow.pushX() != 0 || blow.pushZ() != 0)
            m.player.setVelocity(new Vector(blow.pushX() * THROW, .36, blow.pushZ() * THROW));
    }

    // ---------------------------------------------------------------- what weapons reach

    @Override
    public List<Limb> limbs() {
        List<Limb> open = new ArrayList<>();
        for (Piece piece : pieces) if (piece.share() > 0) open.add(piece);
        for (Heart heart : fight.hearts)
            if (heart.whole() && props.heart(heart) != null) open.add(cores.computeIfAbsent(heart, Core::new));
        return open;
    }

    @Override
    public int struck(Limb limb, int amount) {
        if (limb instanceof Core core) {
            fight.crack(core.heart, amount / (HEART * room.battle.maxEnemy()));
            props.cracked(core.heart);
            return 0;
        }
        Piece piece = (Piece) limb;
        motion.hurt();
        body.flash(piece.part);
        return Math.max(1, (int) Math.round(amount * piece.share()));
    }

    @Override
    public boolean wards(Location from, Location to, double radius) {
        for (Piece piece : pieces) {
            if (piece.share() > 0
                    || Targeting.sweep(vec(from), vec(to), radius, List.of(piece.shape()))
                            .isEmpty()) continue;
            Location spot = piece.feet().add(0, piece.height / 2, 0);
            Vector out = from.toVector().subtract(spot.toVector());
            if (out.lengthSquared() > .01) spot.add(out.normalize().multiply(piece.radius));
            props.crumbs(spot, 6, .2);
            world.spawnParticle(Particle.CRIT, spot, 8, .15, .15, .15, .3);
            world.playSound(spot, Sound.ITEM_SHIELD_BLOCK, .8f, 1.5f);
            world.playSound(spot, Sound.BLOCK_GLASS_HIT, 1.2f, .7f);
            return true;
        }
        return false;
    }

    /** Points at what those who fight him should go for. */
    private void heed() {
        Member first =
                room.party.stream().filter(m -> m.fallen == null).findFirst().orElse(room.party.getFirst());
        Location near = first.player.getLocation();
        Location goal = limbs().stream()
                .map(Limb::feet)
                .min(java.util.Comparator.comparingDouble(near::distanceSquared))
                .orElseGet(() -> pieces.getFirst().feet());
        if (mark.getLocation().distanceSquared(goal) > .04) mark.teleport(goal);
    }

    @Override
    public Entity mark() {
        return mark;
    }

    @Override
    public int blow() {
        if (fight.immune() && limbs().isEmpty()) return fight.length() - fight.at();
        int next = Integer.MAX_VALUE;
        for (Mark blow : fight.marks) next = Math.min(next, blow.hit() - fight.now());
        for (Fall fall : fight.falls) next = Math.min(next, fall.hit() - fight.now());
        return next == Integer.MAX_VALUE ? -1 : Math.max(0, next);
    }

    @Override
    public boolean threatens(double x, double z) {
        return fight.threatens(x, z);
    }

    /** A head or a paw that is down on the ice pushes away whoever is where it is. */
    private void makeRoom() {
        for (Member m : room.party) {
            Location at = m.player.getLocation();
            if (m.fallen != null || at.getY() > middle.getY() + 2.5) continue;
            Vector3f out = body.wayOut(at.getX() - middle.getX(), at.getZ() - middle.getZ(), collapses());
            // Somebody who only leans on him is left alone, or the view would tremble.
            if (out == null || out.length() < .15) continue;
            double fast = Math.clamp(out.length() * .5, NUDGE, SHOVE);
            out.normalize((float) fast);
            m.player.setVelocity(new Vector(out.x, m.player.getVelocity().getY(), out.z));
        }
    }

    /** Whether his head comes down in a moment, stunned or dead: too fast to push anybody then, so it begins before. */
    private boolean collapses() {
        return motion.dying() ? dead > 6 && dead < 24 : act == Act.STUN && fight.at() < 10;
    }

    // ---------------------------------------------------------------- what is seen and heard

    /** The tick of an avalanche in which both paws come down. */
    private static final int STOMP = 29;

    private void noise(double x, double y, double z, Sound sound, double volume, double pitch) {
        world.playSound(props.at(x, y, z), sound, (float) volume, (float) pitch);
    }

    private void head(Sound sound, double volume, double pitch) {
        world.playSound(pieces.getFirst().feet(), sound, (float) volume, (float) pitch);
    }

    private void growl() {
        head(Sound.ENTITY_RAVAGER_ROAR, 1.6, .55);
    }

    private void roar() {
        head(Sound.ENTITY_ENDER_DRAGON_GROWL, 4, .6);
        head(Sound.ENTITY_WARDEN_ROAR, 1.6, .75);
        spray(60, .5);
    }

    private Vector3f mouth() {
        return body.point("head", 0, -4, 21);
    }

    /** Frost flies out of his mouth. */
    private void spray(int count, double wide) {
        Vector3f from = body.point("head", 0, -3, 8), mouth = mouth();
        Vector3f way = new Vector3f(mouth).sub(from).normalize();
        for (int i = 0; i < count; i++)
            world.spawnParticle(
                    i % 3 == 0 ? Particle.CLOUD : Particle.SNOWFLAKE,
                    props.at(mouth.x, mouth.y, mouth.z),
                    0,
                    way.x + wide * (Math.random() - .5),
                    way.y + wide * (Math.random() - .5),
                    way.z + wide * (Math.random() - .5),
                    .5 + .4 * Math.random());
    }

    /** Something as heavy as a house comes down on the ice. */
    private void thump(double x, double z, double size, int stays) {
        props.splash("shock", x, z, size * 1.5, 6, 12, SHOCK);
        props.splash("zima_pekniecia", x, z, size, 3, stays, FROST);
        Location spot = props.at(x, .3, z);
        props.crumbs(spot, 90, size * .2);
        for (int i = 0; i < 28; i++) {
            double angle = i * 2 * Math.PI / 28;
            world.spawnParticle(Particle.CLOUD, spot, 0, Math.cos(angle), .06, Math.sin(angle), .35);
        }
        noise(x, 0, z, Sound.ITEM_MACE_SMASH_GROUND_HEAVY, 2.4, .6);
        noise(x, 0, z, Sound.BLOCK_GLASS_BREAK, 1.6, .5);
        noise(x, 0, z, Sound.ENTITY_GENERIC_EXPLODE, .7, .5);
    }

    /** One act is over: nothing of it stays. */
    private void ends(Act before) {
        if (before == Act.ARMOUR) {
            boolean broken = act == Act.STUN;
            for (String bone : WyrmBody.PLATES) {
                Vector3f at = body.point(bone, 0, 0, 4);
                props.crumbs(props.at(at.x, at.y, at.z), 50, 1);
            }
            body.shut(false);
            head(Sound.BLOCK_GLASS_BREAK, 3, .5);
            head(broken ? Sound.ENTITY_ENDER_DRAGON_HURT : Sound.ENTITY_ENDER_DRAGON_GROWL, 4, .6);
            if (!broken) nova();
        }
        if (before == Act.BLIZZARD) day();
        if (before == Act.BREATH) props.breathe(null);
    }

    private void begins() {
        switch (act) {
            case SLAM, SWEEP, BITE -> growl();
            case ARMOUR -> {
                body.shut(true);
                head(Sound.BLOCK_GLASS_PLACE, 3, .5);
                head(Sound.ENTITY_WARDEN_HEARTBEAT, 3, .6);
            }
            case RAGE -> {
                room.secondPhase();
                head(Sound.ENTITY_ENDER_DRAGON_HURT, 4, .6);
            }
            default -> {}
        }
    }

    /** The sounds and the dust of the tick, each at the moment the body gets there. */
    private void cues() {
        int t = fight.at(), impact = fight.impact();
        switch (act) {
            case ENTER -> {
                if (t == 3) noise(0, -8, WyrmMotion.EDGE - 4, Sound.ENTITY_WARDEN_DIG, 3, .5);
                if (t == 19) thump(REST, REST_Z, 7, 60);
                if (t == 31) thump(-REST, REST_Z, 7, 60);
                if (t == WyrmFight.ROAR) roar();
            }
            case SLAM -> {
                if (t == impact) thump(fight.goalX(), fight.goalZ(), 8, fight.open() + 12);
                if (fight.twice() && t == impact + WyrmFight.ECHO)
                    thump(fight.secondX(), fight.secondZ(), 8, fight.open() + 12);
            }
            case SWEEP -> sweeps(t - impact);
            case BITE -> {
                if (t != impact) return;
                thump(fight.goalX() * .86, fight.goalZ() - 2, 7, fight.open() + 12);
                noise(fight.goalX(), 1, fight.goalZ(), Sound.ENTITY_EVOKER_FANGS_ATTACK, 2.4, .5);
            }
            case SHARDS -> {
                if (t == 8) roar();
            }
            case BREATH -> breathes(t);
            case AVALANCHE -> {
                if (t == 10) roar();
                if (t != STOMP) return;
                thump(REST, REST_Z, 9, 40);
                thump(-REST, REST_Z, 9, 40);
            }
            case RAGE -> {
                if (t < WyrmFight.BURST && t % 3 == 0) curls(t);
                if (t == WyrmFight.BURST) bursts();
            }
            case ARMOUR -> armoured(t);
            case BLIZZARD -> flies(t);
            case STUN -> {
                if (t == 9) thump(-1.2, -2, 9, 60);
            }
            default -> {}
        }
    }

    /** Where his paws rest on the edge. */
    private static final double REST = 6.8, REST_Z = -7;

    private void sweeps(int k) {
        if (k == 0) {
            noise(0, 1, -4, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 3, .5);
            noise(0, 1, -4, Sound.ENTITY_ENDER_DRAGON_FLAP, 2, .6);
        }
        if (k < 0 || k > WyrmFight.ACROSS) return;
        double x = WyrmFight.sweeping(fight.side(), k);
        props.crumbs(props.at(x, .3, -4), 26, .9);
        world.spawnParticle(Particle.CLOUD, props.at(x, .3, -4), 8, .8, .2, 1.6, .08);
        if (k == WyrmFight.ACROSS) thump(x, -4, 6.5, fight.open() + 12);
    }

    private void breathes(int t) {
        if (t == 4) growl();
        int drawn = t - fight.inhale();
        if (Double.isNaN(fight.breath)) {
            if (drawn == 1) {
                head(Sound.ENTITY_BREEZE_INHALE, 4, .5);
                head(Sound.ENTITY_WARDEN_SONIC_CHARGE, 3, .6);
            }
            if (drawn < 1) return;
            Vector3f mouth = mouth();
            for (int i = 0; i < 5; i++) {
                double angle = 2 * Math.PI * Math.random(), wide = 2 + 3 * Math.random(), high = 3 * Math.random();
                Vector away = new Vector(wide * Math.cos(angle), high - 1, wide * Math.sin(angle));
                world.spawnParticle(
                        Particle.SNOWFLAKE,
                        props.at(mouth.x + away.getX(), mouth.y + away.getY(), mouth.z + away.getZ()),
                        0,
                        -away.getX(),
                        -away.getY(),
                        -away.getZ(),
                        .09);
            }
            return;
        }
        if (fight.now() % 6 == 0) {
            head(Sound.ENTITY_ENDER_DRAGON_SHOOT, 3, .5);
            head(Sound.ITEM_FIRECHARGE_USE, 2.5, .5);
        }
        if (fight.now() % 9 == 0) head(Sound.ENTITY_BREEZE_SHOOT, 3, .5);
    }

    /** The breath itself, drawn after the head has turned. */
    private void breath() {
        if (act != Act.BREATH) return;
        if (Double.isNaN(fight.breath)) props.breathe(null);
        else if (clock % EVERY == 0) props.breathe(mouth());
    }

    /** Frost gathers around him before it bursts. */
    private void curls(int t) {
        Vector3f chest = body.point("chest", 0, 2, 6);
        for (int i = 0; i < 16; i++) {
            double angle = i * Math.PI / 8 + t * .2, wide = 8 - t * .16;
            world.spawnParticle(
                    Particle.SNOWFLAKE,
                    props.at(chest.x + wide * Math.cos(angle), chest.y - 1, chest.z + wide * Math.sin(angle)),
                    0,
                    -Math.cos(angle),
                    .3,
                    -Math.sin(angle),
                    .25);
        }
        if (t % 9 == 0) head(Sound.BLOCK_BEACON_POWER_SELECT, 2, .5 + t * .02);
    }

    private void bursts() {
        body.rage();
        Vector3f chest = body.point("chest", 0, 2, 6);
        Location spot = props.at(chest.x, chest.y, chest.z);
        world.spawnParticle(Particle.FLASH, spot, 2, 1, 1, 1, 0, Color.fromRGB(FROST));
        world.spawnParticle(Particle.EXPLOSION, spot, 10, 3, 2, 2, .03);
        props.crumbs(spot, 160, 3);
        props.splash("shock", 0, WyrmMotion.EDGE + 2, 34, 9, 14, SHOCK);
        head(Sound.ENTITY_WITHER_SPAWN, 1, 1.2);
        roar();
    }

    private void armoured(int t) {
        if (t <= 16 && t % 4 == 0) head(Sound.BLOCK_AMETHYST_CLUSTER_PLACE, 3, .5 + t * .02);
        int left = WyrmFight.ARMOUR - t;
        if (left <= 0) {
            if (left == 0) {
                head(Sound.ENTITY_WARDEN_SONIC_CHARGE, 4, .7);
                growl();
            }
            return;
        }
        // The closer the end, the faster they beat.
        if (t % (left < 100 ? 10 : 20) == 0) {
            for (Heart heart : fight.hearts)
                if (heart.whole())
                    noise(heart.x, 1, heart.z, Sound.ENTITY_WARDEN_HEARTBEAT, 1.8, left < 100 ? 1.1 : .8);
        }
        if (t % 2 == 0) {
            Vector3f chest = body.point("chest", 0, 0, 8);
            props.feed(props.at(chest.x, chest.y, chest.z));
        }
    }

    /** Nobody has broken the armour in time: it bursts over the whole arena. */
    private void nova() {
        props.splash("shock", 0, WyrmMotion.EDGE + 2, 60, 10, 15, SHOCK);
        for (int i = 0; i < 90; i++) {
            double x = Lair.SIDE * (2 * Math.random() - 1), z = Lair.NORTH + 26 * Math.random();
            if (Lair.inside(x, z)) world.spawnParticle(Particle.SNOWFLAKE, props.at(x, .4, z), 4, .4, .6, .4, .15);
        }
        world.spawnParticle(Particle.FLASH, props.at(0, 3, -4), 3, 6, 1, 4, 0, Color.WHITE);
        noise(0, 2, 0, Sound.ENTITY_GENERIC_EXPLODE, 3, .5);
        noise(0, 2, 0, Sound.ENTITY_WARDEN_SONIC_BOOM, 2, .6);
    }

    private void flies(int t) {
        if (t == 2) roar();
        if (motion.beats() && t < WyrmFight.LIFT + 10 || motion.beats() && t > fight.length() - WyrmFight.LANDING) {
            head(Sound.ENTITY_ENDER_DRAGON_FLAP, 4, .5);
            world.spawnParticle(Particle.CLOUD, props.at(0, .3, WyrmMotion.EDGE + 3), 60, 9, .2, 3, .25);
        }
        if (t == fight.length() - 14) {
            thump(REST, REST_Z, 9, 40);
            thump(-REST, REST_Z, 9, 40);
        }
        Swoop swoop = fight.swoop;
        body.loom(night && swoop != null);
        if (swoop == null) return;
        int now = fight.now();
        if (now == swoop.born() + 1)
            noise(swoop.x() - 24 * swoop.wayX(), 9, swoop.z(), Sound.ENTITY_ENDER_DRAGON_GROWL, 5, .7);
        if (now == swoop.hit() - 8)
            noise(swoop.x() - 20 * swoop.wayX(), 6, swoop.z(), Sound.ENTITY_PHANTOM_SWOOP, 4, .5);
        double far = swoop.flown(now);
        if (Math.abs(far) > 24) return;
        Location under = props.at(swoop.x() + far * swoop.wayX(), .4, swoop.z() + far * swoop.wayZ());
        // Little enough that whoever he flies over still sees him.
        props.crumbs(under, 24, 1.6);
        if (now % 2 == 0) world.spawnParticle(Particle.CLOUD, under, 10, 2.4, .1, 2.4, .2);
        if (now % 4 == 0) world.playSound(under, Sound.ENTITY_ENDER_DRAGON_FLAP, 3, .6f);
    }

    // ---------------------------------------------------------------- the blizzard

    private void weather() {
        if (act != Act.BLIZZARD) return;
        int t = fight.at();
        if (t < WyrmFight.LIFT - 14 || t > fight.length() - WyrmFight.LANDING + 6) {
            if (night) day();
            return;
        }
        for (int i = 0; i < room.party.size(); i++) {
            Member m = room.party.get(i);
            if (!night) m.player.setPlayerTime(MIDNIGHT, false);
            if (!night || t % 20 == 0)
                m.player.addPotionEffect(new PotionEffect(PotionEffectType.DARKNESS, 60, 0, false, false, false));
            m.player.setFreezeTicks((int) (fight.chill(i) * (m.player.getMaxFreezeTicks() - 5)));
            Location at = m.player.getLocation();
            for (int n = 0; n < 12; n++) {
                double x = 18 * (Math.random() - .6), z = 18 * (Math.random() - .5);
                // Not right before somebody's eyes.
                if (Math.hypot(x, z) < 3) continue;
                m.player.spawnParticle(
                        Particle.SNOWFLAKE, at.clone().add(x, 6 * Math.random(), z), 0, 1, -.12, .25, .55);
            }
            if (t % 24 == 0) m.player.playSound(at, Sound.ENTITY_BREEZE_IDLE_GROUND, 1.6f, .5f);
        }
        night = true;
    }

    private void day() {
        night = false;
        body.loom(false);
        for (Member m : room.party) {
            m.player.removePotionEffect(PotionEffectType.DARKNESS);
            if (room.battle != null) m.player.setPlayerTime(Wilds.time(room.battle.zone), false);
        }
    }

    // ---------------------------------------------------------------- his end

    private void falls() {
        if (!motion.dying()) {
            motion.die();
            room.battle.held = 0;
            props.clear();
            body.shut(false);
            for (Part part : Part.values()) body.open(part, false);
            if (night) day();
        }
        props.fade();
        dead++;
        if (dead == 2) {
            head(Sound.ENTITY_ENDER_DRAGON_HURT, 5, .5);
            head(Sound.ENTITY_RAVAGER_DEATH, 3, .45);
        }
        if (dead == 21) thump(-1.2, -2, 11, 60);
        if (dead > 26 && dead < 52 && dead % 4 == 0)
            for (int side = -1; side <= 1; side += 2) {
                props.crumbs(props.at(side * REST, .2, -9), 24, .8);
                noise(side * REST, 0, -9, Sound.BLOCK_GLASS_BREAK, 1.4, .5);
            }
        if (dead == 60) {
            noise(0, -10, WyrmMotion.EDGE - 6, Sound.ENTITY_GENERIC_EXPLODE, 3, .5);
            world.spawnParticle(Particle.CLOUD, props.at(0, .5, WyrmMotion.EDGE - 3), 120, 8, 1, 2, .15);
        }
    }

    @Override
    public boolean over() {
        return motion.gone();
    }

    @Override
    public void tell(BossBar gauge) {
        Battle battle = room.battle;
        String hint = motion.dying() ? null : fight.hint();
        double time = motion.dying() ? -1 : fight.clock();
        gauge.setTitle(
                hint != null
                        ? hint
                        : (battle.awakened ? "II • " + Hazard.FORMS[battle.zone] : battle.name()) + "  HP "
                                + Math.max(0, battle.enemy) + " / " + battle.maxEnemy());
        gauge.setProgress(time >= 0 ? time : Math.clamp((double) battle.enemy / battle.maxEnemy(), 0, 1));
        gauge.setColor(
                act == Act.RAGE
                        ? BarColor.PURPLE
                        : act.feat() ? BarColor.BLUE : act == Act.STUN ? BarColor.YELLOW : BarColor.RED);
    }

    @Override
    public void remove() {
        if (night) day();
        if (room.battle != null) room.battle.held = 0;
        body.remove();
        props.remove();
        mark.remove();
        for (Piece piece : pieces) piece.stand.remove();
        cores.clear();
    }

    /** The bones that wear ice and all other models of this fight, for the check of the resource pack. */
    static List<String> models() {
        List<String> out = new ArrayList<>();
        for (var bone : RigBoss.load(WyrmBody.KEY).bones()) {
            out.add("legendy/wyrm_" + bone.name());
            out.add("legendy/wyrm_fury_" + bone.name());
        }
        for (String bone : WyrmBody.PLATES) out.add("legendy/wyrm_ice_" + bone);
        for (String prop : WyrmProps.MODELS) out.add("legendy/lair_" + prop);
        return out;
    }
}
