package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Lair.SUMMIT;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.WeatherType;
import org.bukkit.boss.BarColor;
import org.bukkit.util.Vector;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.DuelBody.Solid;
import pl.mchosting.server.legendy.DuelFight.Part;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.VeyraFight.Act;
import pl.mchosting.server.legendy.VeyraFight.Lane;
import pl.mchosting.server.legendy.VeyraFight.Mast;
import pl.mchosting.server.legendy.VeyraFight.Rock;
import pl.mchosting.server.legendy.rig.Rig;

/**
 * Veyra's fight on her {@link Lair#SUMMIT} as the party lives through it: her wings on the marble, the storm that pushes
 * them to the edge, the lightning she sends after them and the night it brings with it. The models and the table of her
 * bones are made by {@code resourcepack/legendy_summit.py}.
 */
final class VeyraStage extends DuelStage<Act, VeyraFight, VeyraMotion, VeyraProps> {
    static final String KEY = "tempest";
    private static final DuelBody.Look LOOK = new DuelBody.Look(
            KEY,
            "",
            List.of(),
            Map.of(
                    Part.HEAD, List.of("head", "jaw"),
                    Part.RIGHT, List.of("paw_r", "lower_r"),
                    Part.LEFT, List.of("paw_l", "lower_l")));

    private static final int DUST = 0xf2f4ff;
    /** The hour of a storm by day and of the one the lightning brings, and how fast it gets dark, in ticks of the sun. */
    private static final long DUSK = 13000, NIGHT = 18000, FALLS = 260;
    /** How fast the storm pushes somebody who stands on the floor, and how much of their speed is left a tick later. */
    private static final double WIND = .068, SLIDES = .546;

    /** Where everybody was a tick ago, for the storm that pushes them. */
    private final Map<UUID, Vector> last = new HashMap<>();

    private final long day;
    /** The hour everybody sees now. */
    private long hour;

    private boolean rains;
    /** The tick of the fight in which lightning is seen in the clouds next. */
    private int flashes;

    /** @param first the word of the feat she shows as soon as she has come, or null (tests) */
    VeyraStage(Expedition room, String first) {
        this(room, RigBoss.load(KEY), fight(room.battle, first));
    }

    private VeyraStage(Expedition room, Rig rig, VeyraFight fight) {
        super(room, fight, rig, new VeyraMotion(rig, fight), LOOK, new VeyraProps(room.center(), fight));
        day = hour = Wilds.time(room.battle.zone);
        parts(2.7, 6.4, 2.8, 4.4);
    }

    private static VeyraFight fight(Battle battle, String first) {
        VeyraFight fight = new VeyraFight(
                ThreadLocalRandom.current(), (double) battle.threshold() / battle.maxEnemy(), battle.awakened);
        if (first != null) fight.next(first);
        return fight;
    }

    // ---------------------------------------------------------------- her body

    @Override
    Vector3f spot(Part part) {
        return switch (part) {
            case HEAD -> body.point("head", 0, 1, 10);
            case RIGHT -> body.point("paw_r", 0, -1, 2);
            case LEFT -> body.point("paw_l", 0, -1, 2);
        };
    }

    @Override
    List<Solid> solids() {
        List<Solid> out = new ArrayList<>();
        // Nobody walks through what they hide behind.
        for (Rock rock : fight.rocks) out.add(stands(rock.x, rock.z, Rock.RADIUS - .1));
        for (Mast mast : fight.masts) out.add(stands(mast.x, mast.z, .8));
        if (fight.airborne()) return out;
        out.add(new Solid(body.point("head", 0, 1, -5), 2.9, body.point("head", 0, 0, 9), 2.4));
        out.add(new Solid(body.point("head", 0, 0, 9), 2.4, body.point("head", 0, -2, 21), 1.7));
        out.add(new Solid(body.point("chest", 0, -6, -12), 4.4, body.point("chest", 0, -6, 9), 4));
        out.add(new Solid(body.point("hips", 0, -3, -10), 4, body.point("hips", 0, -3, 14), 4));
        for (String side : List.of("_r", "_l")) {
            out.add(new Solid(body.point("paw" + side, 0, -1, -3), 2.6, body.point("paw" + side, 0, -1, 9), 2.4));
            out.add(new Solid(body.point("lower" + side, 0, -20, 0), 2.2, body.point("lower" + side, 0, 0, 0), 2.2));
            out.add(new Solid(body.point("upper" + side, 0, -20, 0), 2.4, body.point("upper" + side, 0, 0, 0), 2.6));
        }
        return out;
    }

    private static Solid stands(double x, double z, double wide) {
        Vector3f at = new Vector3f((float) x, 1, (float) z);
        return new Solid(at, wide, at, wide);
    }

    @Override
    boolean quick() {
        int t = fight.at(), impact = fight.impact();
        return switch (act) {
            case ENTER -> t < VeyraFight.ALIGHTS + 3;
            case PECK, WING, DIVE -> near(t, impact);
            case QUILLS -> near(t, VeyraFight.FLINGS);
            case PASSES -> fight.airborne();
            case GALE, THUNDER -> near(t, fight.lands);
            default -> false;
        };
    }

    @Override
    void moved() {
        props.right = body.point("paw_r", 0, 0, 0);
        props.left = body.point("paw_l", 0, 0, 0);
    }

    // ---------------------------------------------------------------- what weapons reach

    @Override
    List<Limb> things() {
        return List.of();
    }

    @Override
    void struck(Limb thing, double share) {}

    @Override
    void glances(Location spot) {
        world.spawnParticle(Particle.ELECTRIC_SPARK, spot, 10, .2, .2, .2, .3);
        world.playSound(spot, Sound.BLOCK_COPPER_HIT, 1.4f, .7f);
    }

    @Override
    void frozen() {
        world.spawnParticle(Particle.SNOWFLAKE, face().add(0, 2, 0), 30, 2, 1.5, 2, .02);
    }

    @Override
    Sound hurt() {
        return Sound.ENTITY_PLAYER_HURT;
    }

    @Override
    BarColor color() {
        return act.feat() ? BarColor.BLUE : act == Act.STUN ? BarColor.YELLOW : null;
    }

    // ---------------------------------------------------------------- what is seen and heard

    /** The cry of an eagle as large as a ship. */
    private void screech(double volume, double pitch) {
        head(Sound.ENTITY_ENDER_DRAGON_GROWL, volume, pitch + .15);
        head(Sound.ENTITY_PHANTOM_HURT, volume, pitch);
        head(Sound.ENTITY_PHANTOM_DEATH, volume * .7, pitch);
    }

    private void roar() {
        screech(4, .5);
        head(Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 3, .8);
    }

    /** Something as heavy as a house comes down on the marble. */
    private void thump(double x, double z, double size, int stays) {
        props.splash("shock", x, z, size * 1.5, 6, 12, DUST);
        props.splash("zima_pekniecia", x, z, size, 3, stays, 0xb9c4d8);
        props.rubble(x, z, 90, size * .2);
        Location spot = props.at(x, .3, z);
        for (int i = 0; i < 28; i++) {
            double angle = i * 2 * Math.PI / 28;
            world.spawnParticle(Particle.CLOUD, spot, 0, Math.cos(angle), .05, Math.sin(angle), .4);
        }
        noise(x, 0, z, Sound.ITEM_MACE_SMASH_GROUND_HEAVY, 2.6, .55);
        noise(x, 0, z, Sound.BLOCK_DEEPSLATE_BREAK, 2, .5);
        noise(x, 0, z, Sound.ENTITY_GENERIC_EXPLODE, .8, .6);
    }

    /** A spot before her place on the rim. */
    private Vector3f before(double aside, double ahead) {
        return before(fight.perch, aside, ahead);
    }

    private static Vector3f before(double perch, double aside, double ahead) {
        return new Vector3f(
                (float) VeyraFight.east(perch, aside, ahead), 0, (float) VeyraFight.south(perch, aside, ahead));
    }

    /** She has come down on the rim. */
    private void alights(double size) {
        Vector3f middle = before(0, VeyraFight.CRASH_Z);
        thump(middle.x, middle.z, size, 50);
        for (int side = -1; side <= 1; side += 2) {
            Vector3f hand = before(side * 6.6, 3);
            props.rubble(hand.x, hand.z, 50, 1.2);
        }
        head(Sound.ENTITY_ENDER_DRAGON_FLAP, 4, .5);
    }

    /** Lightning far away in the clouds round the island, or a real one that lights up the sky. */
    private void lightning(double angle, double far, double y, boolean real) {
        Location spot = props.at(far * Math.sin(angle), y, far * Math.cos(angle));
        if (real) world.strikeLightningEffect(spot);
        else props.puff(spot, "klasyka_grom", 0xffffff, 12, 34, 1, 8, true);
    }

    @Override
    void ends(Act before) {
        if (before == Act.THUNDER) {
            body.rage();
            room.secondPhase();
        }
    }

    @Override
    void begins() {
        switch (act) {
            case PECK, WING -> screech(1.8, .7);
            case QUILLS -> screech(2.4, .9);
            case GALE, THUNDER, PASSES -> roar();
            default -> {}
        }
    }

    @Override
    void cues() {
        acts();
        beats();
        sky();
        storm();
    }

    private void acts() {
        int t = fight.at(), impact = fight.impact();
        switch (act) {
            case ENTER -> enters(t);
            case PECK -> pecks(t);
            case WING -> slams(t - impact);
            case QUILLS -> {
                if (t == 4) head(Sound.ENTITY_BREEZE_CHARGE, 3, .6);
                if (t == VeyraFight.FLINGS) {
                    head(Sound.ENTITY_ENDER_DRAGON_FLAP, 4, .7);
                    head(Sound.ENTITY_BREEZE_SHOOT, 3, .7);
                    head(Sound.ITEM_TRIDENT_THROW, 3, .6);
                }
            }
            case DIVE -> {
                if (t == VeyraFight.CROUCHES) leaps();
                if (t == impact - VeyraFight.CRASHES) screech(3, .8);
                if (t == impact - 14) noise(props.right.x, 8, props.right.z, Sound.ENTITY_PHANTOM_SWOOP, 4, .5);
                if (t == impact) alights(12);
            }
            case GALE -> gales(t);
            case THUNDER -> thunders(t);
            case PASSES -> passes(t);
            case STUN -> {
                if (t != 9) return;
                Vector3f at = before(VeyraMotion.LIES_X, VeyraMotion.LIES_Z + 4);
                thump(at.x, at.z, 9, 60);
            }
            default -> {}
        }
    }

    /** The wind of her wings. */
    private void beats() {
        if (!motion.beats() || motion.y < -8) return;
        double volume = motion.y < 16 ? 4 : 2.4;
        noise(motion.x, motion.y, motion.z, Sound.ENTITY_ENDER_DRAGON_FLAP, volume, .5);
        if (Math.hypot(motion.x, motion.z) < 30 && motion.y < 13)
            world.spawnParticle(Particle.CLOUD, props.at(motion.x * .7, .3, motion.z * .7), 30, 5, .2, 5, .2);
    }

    private void enters(int t) {
        if (t == 1) {
            Vector3f from = before(0, -13);
            noise(from.x, -20, from.z, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 4, .6);
            noise(from.x, -20, from.z, Sound.ENTITY_WARDEN_DIG, 3, .5);
        }
        if (t < 26 && t % 2 == 0) {
            // She tears the clouds with her on her way up.
            Vector3f at = body.point("chest", 0, -8, 0);
            world.spawnParticle(Particle.CLOUD, props.at(at.x, at.y, at.z), 26, 3, 2, 3, .12);
        }
        if (t == 7) noise(0, 0, -16, Sound.ENTITY_PHANTOM_SWOOP, 5, .5);
        if (t == 27) lightning(fight.perch, 34, -4, true);
        if (t == 29) screech(4, .7);
        if (t == VeyraFight.ALIGHTS) alights(13);
        if (t == VeyraFight.ROAR) roar();
    }

    /** She leaves the rim. */
    private void leaps() {
        Vector3f at = before(fight.leaves(), 0, 1);
        props.splash("shock", at.x, at.z, 16, 6, 12, DUST);
        world.spawnParticle(Particle.CLOUD, props.at(at.x, .4, at.z), 90, 5, .2, 4, .28);
        head(Sound.ENTITY_ENDER_DRAGON_FLAP, 5, .5);
        head(Sound.ENTITY_BREEZE_JUMP, 3, .5);
    }

    private void pecks(int t) {
        // The peck that has just landed: the next one is aimed in the same tick.
        if (t != fight.aimed && t != fight.impact() || t == 0 || fight.pecked == 0) return;
        Vector3f at = body.point("head", 0, -4, 22);
        boolean last = fight.pecked == fight.pecks;
        double x = last ? fight.goalX() : at.x, z = last ? fight.goalZ() : at.z;
        props.splash("zima_pekniecia", x, z, last ? 6.5 : 4.6, 2, last ? fight.open() + 12 : 26, 0xb9c4d8);
        props.splash("shock", x, z, last ? 9 : 6, 4, 9, DUST);
        props.rubble(x, z, last ? 80 : 44, last ? 1 : .7);
        noise(x, 0, z, Sound.BLOCK_DEEPSLATE_BREAK, 2.2, last ? .5 : .7);
        noise(x, 0, z, Sound.ITEM_TRIDENT_HIT_GROUND, 2, .5);
        noise(x, 0, z, Sound.ITEM_MACE_SMASH_GROUND, 1.6, last ? .5 : .8);
    }

    private void slams(int k) {
        if (k == -12) head(Sound.ENTITY_ENDER_DRAGON_FLAP, 3, .5);
        if (k == 0) {
            thump(fight.goalX(), fight.goalZ(), 9, fight.open() + 12);
            Vector3f tip = body.point(fight.side() > 0 ? "tip_r" : "tip_l", 0, -4, 0);
            props.rubble(tip.x, tip.z, 60, 2);
        }
        if (k == VeyraFight.SPARKS && fight.awakened()) sparks();
    }

    /** Lightning along both lanes beside her wing. */
    private void sparks() {
        for (double off : List.of(VeyraFight.BESIDE, VeyraFight.FARTHER))
            for (double along = 5; along < VeyraFight.WING; along += 4.4) {
                Vector3f at = fight.beside(-off, along);
                if (SUMMIT.inside(at.x, at.z)) props.bolt(at.x, at.z, 4.4);
            }
        head(Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 2, 1.4);
    }

    // ---------------------------------------------------------------- the feats

    private void gales(int t) {
        if (t == VeyraFight.CROUCHES) leaps();
        if (t == fight.lands) alights(12);
        if (fight.lands >= 0 || t < VeyraFight.BLOWS) return;
        if (t % 3 == 0) props.blows(2);
        if (t % 22 == 0) noise(motion.x, 6, motion.z, Sound.ITEM_ELYTRA_FLYING, .9, .9);
        if (t % 34 == 0) noise(motion.x, 6, motion.z, Sound.ENTITY_BREEZE_IDLE_AIR, 4, .5);
        if (fight.gust == null) return;
        int left = fight.gust.hit() - fight.now();
        if (left == VeyraFight.WARNS - 1) head(Sound.ENTITY_BREEZE_INHALE, 5, .5);
        if (left == 16) screech(4, .6);
        if (left > 0 && left % 13 == 0) head(Sound.ENTITY_WARDEN_HEARTBEAT, 4, 1.2);
    }

    private void thunders(int t) {
        if (t == VeyraFight.CROUCHES) leaps();
        if (fight.lands >= 0) {
            if (t == fight.lands - (fight.struck() ? VeyraFight.PLUNGES : VeyraFight.RETURNS)) strikes();
            if (t == fight.lands) alights(fight.struck() ? 16 : 12);
            return;
        }
        int left = VeyraFight.TIME - t;
        if (left == 0) {
            screech(5, .5);
            head(Sound.ENTITY_WARDEN_SONIC_CHARGE, 5, .5);
        }
        if (left > 0 && left < 100 && left % 10 == 0) noise(0, 4, 0, Sound.BLOCK_NOTE_BLOCK_BASEDRUM, 2, .8);
    }

    /** The masts have struck her, or nobody has charged them in time. */
    private void strikes() {
        Vector3f her = body.point("chest", 0, 0, 0);
        if (fight.struck()) {
            props.answers(her);
            world.strikeLightningEffect(props.at(her.x, her.y, her.z));
            head(Sound.ENTITY_ENDER_DRAGON_HURT, 5, .5);
            head(Sound.ENTITY_PHANTOM_DEATH, 5, .5);
            return;
        }
        props.splash("piorun_figura", 0, 0, 46, 3, 14, 0xffffff);
        props.splash("shock", 0, 0, 60, 10, 15, VeyraProps.SPARK);
        for (int i = 0; i < 9; i++) {
            double angle = i * 2 * Math.PI / 9 + Math.random(), far = 5 + 12 * Math.random();
            props.bolt(far * Math.sin(angle), far * Math.cos(angle), 9);
        }
        world.strikeLightningEffect(props.at(0, 0, 0));
        world.spawnParticle(Particle.FLASH, props.at(0, 4, 0), 3, 6, 1, 6, 0, Color.fromRGB(VeyraProps.SPARK));
        noise(0, 2, 0, Sound.ENTITY_GENERIC_EXPLODE, 4, .6);
    }

    private void passes(int t) {
        if (t == VeyraFight.CROUCHES) leaps();
        if (t == fight.lands) alights(12);
        Lane lane = fight.pass();
        if (lane == null) return;
        int now = fight.now();
        if (now == lane.born() + 1) {
            // One hears from where she comes, and sees the clouds light up there.
            double x = lane.x() - 30 * lane.wayX(), z = lane.z() - 30 * lane.wayZ();
            noise(x * .8, 2, z * .8, Sound.ENTITY_ENDER_DRAGON_GROWL, 5, .8);
            noise(x * .8, 2, z * .8, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 3, .9);
            lightning(Math.atan2(x, z), 33, -9, false);
        }
        if (now == lane.hit() - 16)
            noise(lane.x() - 20 * lane.wayX(), 4, lane.z() - 20 * lane.wayZ(), Sound.ENTITY_PHANTOM_SWOOP, 5, .5);
        double far = lane.flown(now);
        if (Math.abs(far) > 22) return;
        double x = lane.x() + far * lane.wayX(), z = lane.z() + far * lane.wayZ();
        // Little enough that whoever she flies over still sees her.
        props.rubble(x, z, 24, 1.8);
        if (now % 2 == 0) props.bolt(x, z, 5);
        if (now % 4 == 0) noise(x, 2, z, Sound.ENTITY_ENDER_DRAGON_FLAP, 4, .6);
    }

    // ---------------------------------------------------------------- the sky

    private void sky() {
        boolean dark = fight.awakened() || act == Act.THUNDER, stormy = act == Act.GALE && fight.lands < 0;
        turns(dark ? NIGHT : stormy ? DUSK : day);
        rains(dark || stormy);
        if (!rains || --flashes > 0) return;
        flashes = 50 + (int) (90 * Math.random());
        lightning(2 * Math.PI * Math.random(), 40 + 14 * Math.random(), -8, false);
        noise(0, 20, 0, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 1.4, .5 + .3 * Math.random());
    }

    /** The sun moves on or back to an hour, a little every tick. */
    private void turns(long to) {
        if (hour == to) return;
        hour = hour < to ? Math.min(to, hour + FALLS) : Math.max(to, hour - FALLS);
        for (Member m : room.party) m.player.setPlayerTime(hour, false);
    }

    private void rains(boolean now) {
        if (rains == now) return;
        rains = now;
        for (Member m : room.party)
            if (now) m.player.setPlayerWeather(WeatherType.DOWNFALL);
            else m.player.resetPlayerWeather();
    }

    /** Pushes everybody whom no rock shelters towards the far edge. */
    private void storm() {
        boolean blows = fight.storming();
        for (Member m : room.party) {
            Location at = m.player.getLocation();
            Vector here = at.toVector(), was = last.put(m.player.getUniqueId(), here);
            // Not in a leap: what the storm gave somebody in the air would add up.
            if (!blows || was == null || m.fallen != null || clock % 2 != 0 || here.getY() != was.getY()) continue;
            double x = at.getX() - middle.getX(), z = at.getZ() - middle.getZ();
            if (fight.sheltered(x, z)) continue;
            // Whoever walks goes on walking: only what the storm adds to it is new.
            Vector goes = here.subtract(was).setY(0);
            if (goes.length() > .4) goes.normalize().multiply(.4);
            goes.multiply(SLIDES).add(new Vector(fight.windX() * WIND, 0, fight.windZ() * WIND));
            m.player.setVelocity(goes.setY(m.player.getVelocity().getY()));
        }
    }

    // ---------------------------------------------------------------- her end

    @Override
    void dies() {
        roar();
    }

    @Override
    void dying() {
        if (dead == VeyraMotion.STRUCK) {
            Vector3f her = body.point("chest", 0, 0, 0);
            world.strikeLightningEffect(props.at(her.x, her.y, her.z));
            props.puff(props.at(her.x, her.y, her.z), "piorun_blysk", 0xffffff, 20, 20, 2, 12, false);
            props.puff(props.at(her.x, her.y - 12, her.z), "klasyka_grom", 0xffffff, 16, 44, 1, 10, true);
            head(Sound.ENTITY_ENDER_DRAGON_HURT, 5, .5);
            head(Sound.ENTITY_PHANTOM_DEATH, 5, .5);
        }
        if (dead > VeyraMotion.STRUCK && dead < 70 && dead % 3 == 0) {
            // Feathers come off her on her way down.
            Vector3f at = body.point("chest", 0, 0, 0);
            world.spawnParticle(Particle.CLOUD, props.at(at.x, at.y, at.z), 14, 3, 2, 3, .05);
            world.spawnParticle(Particle.ELECTRIC_SPARK, props.at(at.x, at.y, at.z), 20, 4, 3, 4, .4);
        }
        if (dead == 62) {
            double angle = Math.atan2(motion.x, motion.z);
            lightning(angle, 36, -16, true);
            noise(motion.x, -10, motion.z, Sound.ENTITY_GENERIC_EXPLODE, 4, .5);
            world.spawnParticle(
                    Particle.CLOUD, props.at(34 * Math.sin(angle), -8, 34 * Math.cos(angle)), 160, 9, 4, 9, .2);
        }
        // The storm goes with her.
        if (dead > VeyraMotion.STRUCK) turns(day);
        if (dead == 50) rains(false);
    }

    @Override
    public void remove() {
        rains(false);
        if (hour != day) for (Member m : room.party) m.player.setPlayerTime(day, false);
        super.remove();
    }

    /** All models of this fight, for the check of the resource pack. */
    static List<String> models() {
        List<String> out = new ArrayList<>(LOOK.models());
        for (String prop : VeyraProps.MODELS) out.add("legendy/summit_" + prop);
        return out;
    }
}
