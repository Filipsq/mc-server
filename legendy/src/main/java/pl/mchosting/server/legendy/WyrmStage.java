package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Lair.SHELF;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.boss.BarColor;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.DuelBody.Solid;
import pl.mchosting.server.legendy.DuelFight.Part;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.WyrmFight.Act;
import pl.mchosting.server.legendy.WyrmFight.Heart;
import pl.mchosting.server.legendy.WyrmFight.Swoop;
import pl.mchosting.server.legendy.rig.Rig;

/**
 * Skeld's fight on his {@link Lair#SHELF} as the party lives through it: the ice that bursts, the wings, the blizzard and
 * all the noise he makes. The models and the table of his bones are made by {@code resourcepack/legendy_lair.py}.
 */
final class WyrmStage extends DuelStage<Act, WyrmFight, WyrmMotion, WyrmProps> {
    static final String KEY = "wyrm";
    /** The bones a plate of ice grows on when he shuts himself in. */
    private static final DuelBody.Look LOOK = new DuelBody.Look(
            KEY,
            "ice",
            List.of("chest", "neck2", "neck4", "head", "upper_r", "upper_l", "lower_r", "lower_l", "paw_r", "paw_l"),
            Map.of(
                    Part.HEAD, List.of("head", "jaw", "horn_r", "horn_l", "horn2_r", "horn2_l"),
                    Part.RIGHT, List.of("paw_r", "lower_r"),
                    Part.LEFT, List.of("paw_l", "lower_l")));

    /** The share of his whole health that one heart of the armour stands. */
    private static final double HEART = .028;

    private static final int FROST = 0x9fe6ff, SHOCK = 0xd8f4ff;
    /** The outline by which he is seen in the dark. */
    private static final int LOOMING = 0x8fdcff;
    /** The time of day in the blizzard. */
    private static final long MIDNIGHT = 18000;

    private final Map<Heart, Core> cores = new IdentityHashMap<>();
    private boolean night;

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

    /** @param first the word of the feat he shows as soon as he has come, or null (tests) */
    WyrmStage(Expedition room, String first) {
        this(room, RigBoss.load(KEY), fight(room.battle, first));
    }

    private WyrmStage(Expedition room, Rig rig, WyrmFight fight) {
        super(room, fight, rig, new WyrmMotion(rig, fight), LOOK, new WyrmProps(room.center(), fight));
        parts(2.6, 4, 2.1, 3.4);
    }

    private static WyrmFight fight(Battle battle, String first) {
        WyrmFight fight = new WyrmFight(
                ThreadLocalRandom.current(), (double) battle.threshold() / battle.maxEnemy(), battle.awakened);
        if (first != null) fight.next(first);
        return fight;
    }

    // ---------------------------------------------------------------- his body

    @Override
    Vector3f spot(Part part) {
        return switch (part) {
            case HEAD -> body.point("head", 0, -1, 10);
            case RIGHT -> body.point("paw_r", 0, -1, 4);
            case LEFT -> body.point("paw_l", 0, -1, 4);
        };
    }

    /** From where to where his head reaches, in the units of its model, and half its width there in blocks. */
    private static final double NAPE = -4, SNOUT = 21, NAPE_WIDE = 3.9, SNOUT_WIDE = 2.1;

    @Override
    List<Solid> solids() {
        boolean collapses = collapses();
        return List.of(
                new Solid(
                        collapses ? lying(NAPE) : body.point("head", 0, -1, NAPE),
                        NAPE_WIDE,
                        collapses ? lying(SNOUT) : body.point("head", 0, -1, SNOUT),
                        SNOUT_WIDE),
                paw("paw_r"),
                paw("paw_l"));
    }

    private Solid paw(String bone) {
        return new Solid(body.point(bone, 0, -2, -3), 2.4, body.point(bone, 0, -2, 8), 2.4);
    }

    /** Whether his head comes down in a moment, stunned or dead: too fast to push anybody then, so it begins before. */
    private boolean collapses() {
        return motion.dying() ? dead > 6 && dead < 24 : act == Act.STUN && fight.at() < 10;
    }

    /** Where a point of the middle of his head is when it lies there. */
    private Vector3f lying(double z) {
        double far = z * body.unit();
        double x = WyrmMotion.LIES_X + Math.sin(WyrmMotion.LIES_YAW) * far;
        double south = WyrmMotion.LIES_Z + Math.cos(WyrmMotion.LIES_YAW) * far;
        return new Vector3f((float) x, 0, (float) south);
    }

    @Override
    boolean quick() {
        int t = fight.at(), impact = fight.impact();
        return switch (act) {
            case SLAM -> near(t, impact) || fight.twice() && near(t, impact + WyrmFight.ECHO);
            case SWEEP -> t >= impact - 3 && t <= impact + WyrmFight.ACROSS + 2;
            case BITE -> near(t, impact);
            case AVALANCHE -> near(t, STOMP);
            default -> false;
        };
    }

    // ---------------------------------------------------------------- what weapons reach

    @Override
    List<Limb> things() {
        List<Limb> open = new ArrayList<>();
        for (Heart heart : fight.hearts)
            if (heart.whole() && props.heart(heart) != null) open.add(cores.computeIfAbsent(heart, Core::new));
        return open;
    }

    @Override
    void struck(Limb thing, double share) {
        Heart heart = ((Core) thing).heart;
        fight.crack(heart, share / HEART);
        props.cracked(heart);
    }

    @Override
    void glances(Location spot) {
        props.crumbs(spot, 6, .2);
        world.playSound(spot, Sound.BLOCK_GLASS_HIT, 1.2f, .7f);
    }

    @Override
    void frozen() {
        world.spawnParticle(Particle.SNOWFLAKE, face().add(0, 2, 0), 30, 2, 1.5, 2, .02);
    }

    @Override
    Sound hurt() {
        return Sound.ENTITY_PLAYER_HURT_FREEZE;
    }

    @Override
    BarColor color() {
        if (act == Act.RAGE) return BarColor.PURPLE;
        return act.feat() ? BarColor.BLUE : act == Act.STUN ? BarColor.YELLOW : null;
    }

    // ---------------------------------------------------------------- what is seen and heard

    /** The tick of an avalanche in which both paws come down. */
    private static final int STOMP = 29;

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

    @Override
    void ends(Act before) {
        if (before == Act.ARMOUR) {
            boolean broken = act == Act.STUN;
            for (String bone : LOOK.plates()) {
                Vector3f at = body.point(bone, 0, 0, 4);
                props.crumbs(props.at(at.x, at.y, at.z), 50, 1);
            }
            body.shed(LOOK.plates());
            head(Sound.BLOCK_GLASS_BREAK, 3, .5);
            head(broken ? Sound.ENTITY_ENDER_DRAGON_HURT : Sound.ENTITY_ENDER_DRAGON_GROWL, 4, .6);
            if (!broken) nova();
        }
        if (before == Act.BLIZZARD) day();
        if (before == Act.BREATH) props.breathe(null);
    }

    @Override
    void begins() {
        switch (act) {
            case SLAM, SWEEP, BITE -> growl();
            case ARMOUR -> {
                body.grow();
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

    @Override
    void cues() {
        acts();
        weather();
    }

    private void acts() {
        int t = fight.at(), impact = fight.impact();
        switch (act) {
            case ENTER -> {
                if (t == 3) noise(0, -8, motion.home - 4, Sound.ENTITY_WARDEN_DIG, 3, .5);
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
    @Override
    void moved() {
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
        props.splash("shock", 0, motion.home + 2, 34, 9, 14, SHOCK);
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
        props.splash("shock", 0, motion.home + 2, 60, 10, 15, SHOCK);
        for (int i = 0; i < 90; i++) {
            double x = SHELF.side * (2 * Math.random() - 1), z = SHELF.north + 26 * Math.random();
            if (SHELF.inside(x, z)) world.spawnParticle(Particle.SNOWFLAKE, props.at(x, .4, z), 4, .4, .6, .4, .15);
        }
        world.spawnParticle(Particle.FLASH, props.at(0, 3, -4), 3, 6, 1, 4, 0, Color.WHITE);
        noise(0, 2, 0, Sound.ENTITY_GENERIC_EXPLODE, 3, .5);
        noise(0, 2, 0, Sound.ENTITY_WARDEN_SONIC_BOOM, 2, .6);
    }

    private void flies(int t) {
        if (t == 2) roar();
        if (motion.beats() && t < WyrmFight.LIFT + 10 || motion.beats() && t > fight.length() - WyrmFight.LANDING) {
            head(Sound.ENTITY_ENDER_DRAGON_FLAP, 4, .5);
            world.spawnParticle(Particle.CLOUD, props.at(0, .3, motion.home + 3), 60, 9, .2, 3, .25);
        }
        if (t == fight.length() - 14) {
            thump(REST, REST_Z, 9, 40);
            thump(-REST, REST_Z, 9, 40);
        }
        Swoop swoop = fight.swoop;
        body.loom(night && swoop != null ? LOOMING : 0);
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
        body.loom(0);
        for (Member m : room.party) {
            m.player.removePotionEffect(PotionEffectType.DARKNESS);
            if (room.battle != null) m.player.setPlayerTime(Wilds.time(room.battle.zone), false);
        }
    }

    // ---------------------------------------------------------------- his end

    @Override
    void dies() {
        if (night) day();
    }

    @Override
    void dying() {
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
            noise(0, -10, motion.home - 6, Sound.ENTITY_GENERIC_EXPLODE, 3, .5);
            world.spawnParticle(Particle.CLOUD, props.at(0, .5, motion.home - 3), 120, 8, 1, 2, .15);
        }
    }

    @Override
    public void remove() {
        if (night) day();
        super.remove();
        cores.clear();
    }

    /** All models of this fight, for the check of the resource pack. */
    static List<String> models() {
        List<String> out = LOOK.models();
        for (String prop : WyrmProps.MODELS) out.add("legendy/lair_" + prop);
        return out;
    }
}
