package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import pl.mchosting.server.legendy.combat.Element;
import pl.mchosting.server.legendy.combat.Move;
import pl.mchosting.server.legendy.combat.WeaponSpec;
import pl.mchosting.server.legendy.combat.WeaponSpec.Slot;

/**
 * Decides which sounds an attack is made of. Every attack is up to five layers: the wind-up, the weapon moving
 * through air, the contact with the enemy, the signature of the element and a short ring-out. This class only
 * names the sounds, their loudness, pitch and delay; {@link Sfx} plays them and {@link SfxLimiter} thins them out.
 *
 * <p>Sound events live in the resource pack as {@code mchosting:legendy.bron.<weapon>.<event>} (made by
 * {@code resourcepack/legendy_sfx.py}); a few vanilla sounds are layered on top for skills and ultimates.
 */
final class SfxPlan {
    /** The five layers of an attack, in the order they are heard. */
    enum Layer {
        PREP,
        MOTION,
        CONTACT,
        ELEMENT,
        TAIL
    }

    /** Who a sound belongs to, from the point of view of one listener. */
    enum Source {
        /** The listener's own attack. */
        OWN,
        /** Another player's attack. */
        OTHER,
        /** A companion's shot. */
        COMPANION
    }

    /**
     * One sound to play.
     *
     * @param key full sound key, {@code mchosting:...} or {@code minecraft:...}
     * @param pitch 1 is the sound as recorded
     * @param spread how far pitch may wander at random, as a fraction (0.05 is 5% either way); loudness wanders too
     * @param delay ticks to wait before playing
     * @param accent a moment everyone should hear: a critical hit, a kill, an ultimate
     */
    record Cue(String key, Layer layer, double volume, double pitch, double spread, int delay, boolean accent) {}

    /** How one listener hears a cue: its priority in the limiter and how much quieter it gets. */
    record Heard(SfxLimiter.Priority priority, double gain) {}

    /** A wind-up sound fitted to the length of a wind-up. */
    record Fit(double pitch, int delay) {}

    /** A vanilla sound layered over an element: on skill hits and, a bigger one, on the ultimate. */
    record Vanilla(String skill, double skillPitch, String ultimate, double ultimatePitch) {}

    static final String PACK = "mchosting:legendy.";
    static final String EGG_ACTIVATE = PACK + "jajko.aktywacja";
    static final String EGG_TENSION = PACK + "jajko.napiecie";
    static final String EGG_WOBBLE = PACK + "jajko.kolysanie";
    static final String EGG_CRACK = PACK + "jajko.pekniecie";
    static final String EGG_HIGHLIGHT = PACK + "jajko.podswietlenie";
    /** The hatching stage ({@code resourcepack/legendy_scena_dzwieki.py}): up to the burst, from it on, and after it. */
    static final String STAGE = PACK + "scena.wstep";

    static final String STAGE_ULTIMATE = PACK + "scena.wstep_ultimate";
    static final String STAGE_BURST = PACK + "scena.odslona";
    static final String STAGE_BURST_RARE = PACK + "scena.odslona_rzadka";
    static final String STAGE_BURST_ULTIMATE = PACK + "scena.odslona_ultimate";
    static final String STAGE_RESULT = PACK + "scena.wynik";
    /** The tale of a region ({@code resourcepack/legendy_opowiesc_dzwieki.py}): the wanderer, the Shadow, the boss, the end. */
    static final String TALE_BEGINS = PACK + "opowiesc.wedrowiec";

    static final String TALE_SHADOW = PACK + "opowiesc.cien";
    static final String TALE_BOSS = PACK + "opowiesc.krol";
    static final String TALE_ENDS = PACK + "opowiesc.koniec";
    /** Reveal stingers, {@code odslona.0} (modest) to {@code odslona.4} (grand). */
    static final int EGG_TIERS = 5;

    /** Length of the weapon wind-up file in ticks at pitch 1. */
    static final int PREP_TICKS = 6;
    /** Lengths of the three ultimate charge files in ticks at pitch 1, with the suffix of their sound event. */
    private static final int[] CHARGE_TICKS = {10, 16, 25};

    private static final String[] CHARGE_NAMES = {"s", "m", "l"};
    /** The client plays pitches from 0.5 to 2; staying inside keeps the timing we computed. */
    private static final double LOWEST = 0.6, HIGHEST = 1.8;

    static final Map<Element, Vanilla> VANILLA = Map.ofEntries(
            vanilla(Element.WIND, "entity.phantom.flap", 1.3, "entity.breeze.wind_burst", 0.8),
            vanilla(Element.FIRE, "entity.blaze.shoot", 1.0, "entity.generic.explode", 0.8),
            vanilla(Element.ICE, "block.glass.break", 1.7, "block.glass.break", 0.8),
            vanilla(Element.STORM, "entity.lightning_bolt.impact", 1.4, "entity.lightning_bolt.thunder", 1.3),
            vanilla(Element.DARK, "entity.wither.shoot", 0.6, "entity.warden.sonic_boom", 0.8),
            vanilla(Element.EARTH, "block.deepslate.break", 0.7, "entity.generic.explode", 0.6),
            vanilla(Element.SHADOW, "entity.enderman.teleport", 0.7, "entity.wither.shoot", 0.5),
            vanilla(Element.LIGHT, "block.amethyst_block.chime", 1.4, "block.beacon.activate", 1.5),
            vanilla(Element.COSMOS, "block.amethyst_cluster.break", 0.8, "block.beacon.power_select", 0.7),
            vanilla(Element.ARCANE, "block.enchantment_table.use", 1.2, "entity.evoker.cast_spell", 1.0),
            vanilla(Element.DRAGON, "entity.blaze.shoot", 0.7, "entity.ender_dragon.growl", 1.2),
            vanilla(Element.NATURE, "block.cherry_leaves.break", 1.0, "block.azalea_leaves.break", 0.6),
            vanilla(Element.WATER, "item.bucket.empty", 1.1, "entity.generic.splash", 0.8),
            vanilla(Element.ENERGY, "entity.firework_rocket.blast", 1.3, "entity.firework_rocket.large_blast", 1.0),
            vanilla(Element.RUNE, "block.enchantment_table.use", 0.8, "block.beacon.power_select", 1.2),
            vanilla(Element.TECH, "block.piston.extend", 1.5, "entity.generic.explode", 1.4),
            vanilla(Element.BLOOD, "entity.warden.heartbeat", 1.2, "entity.warden.attack_impact", 0.8),
            vanilla(Element.TIME, "block.amethyst_block.hit", 0.6, "block.bell.resonate", 1.2),
            vanilla(Element.PRIMAL, "block.beacon.activate", 1.8, "block.beacon.power_select", 1.0));

    private SfxPlan() {}

    private static Map.Entry<Element, Vanilla> vanilla(
            Element element, String skill, double skillPitch, String ultimate, double ultimatePitch) {
        return Map.entry(
                element, new Vanilla("minecraft:" + skill, skillPitch, "minecraft:" + ultimate, ultimatePitch));
    }

    /** Key of one of a weapon's own sound events. */
    static String key(WeaponSpec weapon, String event) {
        return PACK + "bron." + weapon.id() + "." + event;
    }

    /** Key of a shared sound: dash, kill, pomocnik, reakcja, poziom, odkrycie_start, odkrycie_blysk, odkrycie_wielkie. */
    static String shared(String event) {
        return PACK + "walka." + event;
    }

    // ------------------------------------------------------------------ layer 1: the wind-up

    /** The attack began: its wind-up sound, timed to end exactly when the weapon is released. */
    static List<Cue> start(WeaponSpec weapon, Move move, Slot slot) {
        int windup = move.windup();
        if (slot == Slot.ULTIMATE && move.equals(weapon.ultimate())) {
            int best = 0;
            for (int i = 1; i < CHARGE_TICKS.length; i++)
                if (Math.abs(Math.log((double) CHARGE_TICKS[i] / windup))
                        < Math.abs(Math.log((double) CHARGE_TICKS[best] / windup))) best = i;
            Fit fit = fit(CHARGE_TICKS[best], windup, weapon.pitch());
            return List.of(new Cue(
                    key(weapon, "ultimate_charge_" + CHARGE_NAMES[best]),
                    Layer.PREP,
                    1,
                    fit.pitch,
                    0,
                    fit.delay,
                    true));
        }
        // A blade needs a real wind-up to be worth a sound; a bow creaks and a staff hums even on a short one.
        if (move.shape() == Move.Shape.GUARD || windup < (weapon.kind().melee ? 5 : 3)) return List.of();
        Fit fit = fit(PREP_TICKS, windup, weapon.pitch());
        double volume = slot == Slot.BASIC ? 0.45 : 0.7;
        return List.of(new Cue(key(weapon, "prep"), Layer.PREP, volume, fit.pitch, 0, fit.delay, false));
    }

    /**
     * Fits a build-up sound that lasts {@code ticks} at pitch 1 into a wind-up of {@code windup} ticks: it is sped
     * up or slowed down so that it ends at the release, and when it is still too short it starts later.
     *
     * @param baked pitch the resource pack already applies to this weapon's sounds
     */
    static Fit fit(int ticks, int windup, double baked) {
        double wanted = (double) ticks / Math.max(1, windup);
        double pitch = Math.clamp(wanted / baked, LOWEST, HIGHEST);
        int lasts = (int) Math.round(ticks / (pitch * baked));
        return new Fit(pitch, Math.max(0, windup - lasts));
    }

    // ------------------------------------------------------------------ layer 2: the weapon in the air

    /** The weapon is released: the swing, shot or cast, and for skills the element gathering around it. */
    static List<Cue> release(WeaponSpec weapon, Move move, Slot slot, int step) {
        List<Cue> cues = new ArrayList<>();
        boolean guard = move.shape() == Move.Shape.GUARD;
        switch (slot) {
            case BASIC -> {
                boolean last = step % weapon.combo().size() == weapon.combo().size() - 1;
                // The combo climbs a little with every swing; its last, strongest swing drops below the first.
                double pitch = last ? 0.93 : 1 + 0.05 * (step % weapon.combo().size());
                cues.add(new Cue(key(weapon, "swing"), Layer.MOTION, last ? 0.9 : 0.8, pitch, 0.05, 0, false));
            }
            case HEAVY -> cues.add(new Cue(key(weapon, "swing_heavy"), Layer.MOTION, 1, 1, 0.04, 0, false));
            case SKILL1, SKILL2 -> {
                cues.add(new Cue(
                        key(weapon, slot == Slot.SKILL1 ? "skill_1" : "skill_2"), Layer.ELEMENT, 1, 1, 0.03, 0, false));
                if (!guard) cues.add(new Cue(key(weapon, "swing"), Layer.MOTION, 0.55, 0.96, 0.04, 0, false));
            }
            case ULTIMATE -> {
                cues.add(new Cue(key(weapon, "ultimate_release"), Layer.ELEMENT, 1, 1, 0, 0, true));
                cues.add(new Cue(key(weapon, "swing_heavy"), Layer.MOTION, 0.6, 0.9, 0.03, 0, true));
                Vanilla vanilla = VANILLA.get(weapon.element());
                cues.add(new Cue(vanilla.ultimate, Layer.TAIL, 0.3, vanilla.ultimatePitch, 0.03, 2, true));
            }
        }
        return cues;
    }

    // ------------------------------------------------------------------ layers 3-5: contact, element, ring-out

    /**
     * The attack hit at least one enemy; these play in the tick the damage is dealt.
     *
     * @param repeat 0 for the first hit of a move, 1, 2, ... for the following hits of the same move (a flurry, a
     *     storm, a piercing projectile): they get quieter and lose their extras so a long skill does not turn to noise
     */
    static List<Cue> hit(WeaponSpec weapon, Move move, Slot slot, boolean critical, int repeat) {
        List<Cue> cues = new ArrayList<>();
        boolean first = repeat == 0;
        boolean finisher = slot == Slot.BASIC && move.equals(weapon.combo().getLast());
        boolean weighty = slot == Slot.HEAVY || finisher || slot == Slot.ULTIMATE;
        double fade = first ? 1 : 0.7;
        if (slot == Slot.ULTIMATE)
            cues.add(new Cue(key(weapon, "ultimate_impact"), Layer.ELEMENT, fade, 1, 0.04, 0, first));
        double contact = slot == Slot.ULTIMATE ? 0.7 : slot == Slot.BASIC && !finisher ? 0.9 : 1;
        cues.add(new Cue(key(weapon, weighty ? "hit_heavy" : "hit"), Layer.CONTACT, contact * fade, 1, 0.06, 0, false));
        if (critical) cues.add(new Cue(key(weapon, "crit"), Layer.CONTACT, 0.9 * fade, 1, 0.04, 0, true));
        boolean skill = slot == Slot.SKILL1 || slot == Slot.SKILL2;
        if (slot != Slot.ULTIMATE && (first || repeat % 2 == 0)) {
            double element = skill ? 0.8 : slot == Slot.HEAVY ? 0.55 : finisher ? 0.45 : 0.3;
            cues.add(new Cue(key(weapon, "element"), Layer.ELEMENT, element * fade, 1, 0.05, 0, false));
        }
        if (first && (weighty || skill)) {
            cues.add(new Cue(key(weapon, "tail"), Layer.TAIL, skill ? 0.5 : 0.35, 1, 0.05, 2, false));
            if (skill) {
                Vanilla vanilla = VANILLA.get(weapon.element());
                cues.add(new Cue(vanilla.skill, Layer.ELEMENT, 0.25, vanilla.skillPitch, 0.05, 0, false));
            }
        }
        return cues;
    }

    /**
     * The attack met nothing: only soft air after the swing, never a hit sound. Projectiles and shields have no
     * "miss" moment, and only the first empty hit of a move is heard.
     */
    static List<Cue> miss(WeaponSpec weapon, Move move, int repeat) {
        if (repeat > 0 || move.shape() == Move.Shape.SHOT || move.shape() == Move.Shape.GUARD) return List.of();
        return List.of(new Cue(key(weapon, "miss"), Layer.TAIL, 0.5, 1, 0.06, 0, false));
    }

    /** A projectile burst on the ground or on an enemy. */
    static List<Cue> burst(WeaponSpec weapon, Slot slot) {
        boolean ultimate = slot == Slot.ULTIMATE;
        return List.of(
                new Cue(key(weapon, ultimate ? "ultimate_impact" : "element"), Layer.ELEMENT, 1, 1, 0.04, 0, ultimate));
    }

    /** An enemy went down: a short finisher accent. */
    static Cue kill() {
        return new Cue(shared("kill"), Layer.CONTACT, 0.8, 1, 0.04, 0, true);
    }

    /** A companion's shot landed: quiet, and pitched by its element so a team does not sound like one voice. */
    static Cue companion(Element element) {
        return new Cue(shared("pomocnik"), Layer.CONTACT, 0.35, 0.8 + 0.08 * (element.ordinal() % 6), 0.06, 0, false);
    }

    // ------------------------------------------------------------------ who hears what

    /**
     * How a listener hears a cue. Their own attacks come first; accents (critical hits, kills, ultimates) come
     * through from anyone; other players' ordinary attacks are quieter, and their wind-ups and ring-outs rank with
     * companion shots: the first things to go when a fight gets loud.
     */
    static Heard heard(Cue cue, Source source) {
        if (source == Source.OWN) return new Heard(SfxLimiter.Priority.OWN, 1);
        if (source == Source.COMPANION) return new Heard(SfxLimiter.Priority.COMPANION, 1);
        if (cue.accent) return new Heard(SfxLimiter.Priority.ACCENT, 0.85);
        if (cue.layer == Layer.PREP || cue.layer == Layer.TAIL) return new Heard(SfxLimiter.Priority.COMPANION, 0.5);
        return new Heard(SfxLimiter.Priority.OTHER, 0.7);
    }

    /** Up to this many blocks a player hears their own attack from where it lands. */
    private static final double NEAR = 6;

    /**
     * How far away a player hears their own attack that lands {@code distance} blocks off. The client plays nothing
     * from beyond 16 blocks, while arrows, spells and a phoenix fly further than that: without this the shooter would
     * not hear their own hit. The sound keeps its direction and still gets quieter with distance, only slower.
     */
    static double ownDistance(double distance) {
        return distance <= NEAR ? distance : NEAR + (distance - NEAR) / 4;
    }

    /**
     * Counts hits of one move that follow each other closely.
     *
     * @param previous the count returned for the previous hit of the same move, or -1 when there was none
     * @param gap ticks since that hit
     * @return 0 when this hit starts a new attack, otherwise the previous count plus one
     */
    static int repeat(int previous, int gap, Move move) {
        return previous >= 0 && gap <= Math.max(move.every(), 1) + 2 ? previous + 1 : 0;
    }

    // ------------------------------------------------------------------ eggs

    /** Reveal stinger for a companion rank (0 common .. 6 secret): the key of {@code odslona.<tier>}. */
    static String eggReveal(int rank) {
        return PACK + "jajko.odslona." + eggTier(rank);
    }

    /** Seven ranks share five stingers: the two rarest pairs differ by pitch (see {@link #eggPitch}). */
    static int eggTier(int rank) {
        return switch (Math.clamp(rank, 0, 6)) {
            case 0 -> 0;
            case 1, 2 -> 1;
            case 3 -> 2;
            case 4 -> 3;
            default -> 4;
        };
    }

    /** Pitch of the reveal stinger: the higher rank of a shared tier sounds a tone brighter. */
    static double eggPitch(int rank) {
        int r = Math.clamp(rank, 0, 6);
        return r == 2 || r == 6 ? 1.12 : 1;
    }

    /** Pitch of a wobble knock; {@code progress} runs from 0 (first rock) to 1 (just before the crack). */
    static double eggWobblePitch(double progress) {
        return 0.85 + 0.5 * Math.clamp(progress, 0, 1);
    }
}
