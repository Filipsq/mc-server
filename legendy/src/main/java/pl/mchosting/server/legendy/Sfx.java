package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Location;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.SfxPlan.Cue;
import pl.mchosting.server.legendy.SfxPlan.Source;
import pl.mchosting.server.legendy.act.Act;
import pl.mchosting.server.legendy.combat.Element;
import pl.mchosting.server.legendy.combat.Move;
import pl.mchosting.server.legendy.combat.WeaponSpec;
import pl.mchosting.server.legendy.combat.WeaponSpec.Slot;

/**
 * Plays the sounds of one room. What an attack sounds like is decided by {@link SfxPlan} (five layers: wind-up,
 * motion, contact, element, ring-out); how much of it each player hears is decided by one {@link SfxLimiter} per
 * listener. This class only connects them to Bukkit.
 *
 * <p>The egg hatching sounds are static: they are heard by one player on the plaza, outside any fight.
 */
final class Sfx {
    /** How long before a thrown weapon is caught its sound begins: a recording of it coming takes this long. */
    static final int CATCH = 4;

    /** A cue waiting for its tick. */
    private record Pending(int at, Member source, Source kind, Cue cue, Location where) {}

    /** The last hit or miss of a player, to tell a flurry from a new attack. */
    private static final class Streak {
        Move move;
        int tick;
        int count = -1;
    }

    /** One listener: their limiter and what they were already sent this tick. */
    private static final class Ear {
        final SfxLimiter limiter = new SfxLimiter();
        final Set<String> heard = new HashSet<>();
    }

    private final Expedition room;
    private final Map<Member, Ear> ears = new HashMap<>();
    private final Map<Member, Streak> hits = new HashMap<>();
    private final Map<Member, Streak> misses = new HashMap<>();
    private final List<Pending> pending = new ArrayList<>();
    private int now;

    Sfx(Expedition room) {
        this.room = room;
    }

    /** Call once per tick: starts the delayed layers and lets the same sound be heard again. */
    void tick() {
        now++;
        ears.keySet().retainAll(room.party);
        hits.keySet().retainAll(room.party);
        misses.keySet().retainAll(room.party);
        for (Ear ear : ears.values()) ear.heard.clear();
        if (pending.isEmpty()) return;
        List<Pending> due = new ArrayList<>();
        Iterator<Pending> all = pending.iterator();
        while (all.hasNext()) {
            Pending p = all.next();
            if (p.at <= now) {
                all.remove();
                due.add(p);
            }
        }
        for (Pending p : due) send(p.source, p.kind, p.cue, p.where);
    }

    // ------------------------------------------------------------------ attacks

    /** Layer 1: an attack began. */
    void start(Member m, Move move, Slot slot, Location at) {
        SfxBook own = CombatData.sounds();
        play(m, own.has(move) ? own.start(move, slot) : SfxPlan.start(m.fighter.weapon(), move, slot), at);
    }

    /** Layer 2: the weapon is released. */
    void release(Member m, Move move, Slot slot, int step, Location at) {
        SfxBook own = CombatData.sounds();
        play(m, own.has(move) ? own.release(move, slot) : SfxPlan.release(m.fighter.weapon(), move, slot, step), at);
    }

    /** The attack a player began was called off before it landed: its swing is not heard any more. */
    void recall(Member m) {
        pending.removeIf(
                p -> p.source == m && (p.cue.layer() == SfxPlan.Layer.PREP || p.cue.layer() == SfxPlan.Layer.MOTION));
    }

    /**
     * Hit number {@code index} of an attack comes down, whether or not an enemy stands there: a hammer breaks the
     * ground all the same. Only attacks with recordings of their own have a sound for it (see {@link SfxBook}).
     */
    void contact(Member m, Move move, Slot slot, int index, Location at) {
        SfxBook own = CombatData.sounds();
        if (own.has(move)) play(m, own.contact(move, slot, index), at);
    }

    /** Layers 3-5: the attack hit an enemy. Call it in the tick the damage is dealt. */
    void hit(Member m, Move move, Slot slot, boolean critical, Location at) {
        int repeat = streak(hits, m, move);
        SfxBook own = CombatData.sounds();
        WeaponSpec weapon = m.fighter.weapon();
        play(
                m,
                own.has(move)
                        ? own.hit(weapon, move, slot, critical, repeat)
                        : SfxPlan.hit(weapon, move, slot, critical, repeat),
                at);
    }

    /** The attack reached nobody: soft air only. */
    void miss(Member m, Move move, Location at) {
        // An attack with its own recordings was already heard going past, or hitting the ground.
        if (CombatData.sounds().has(move)) return;
        // A flurry that already connected does not "miss" in between its hits.
        Streak landed = hits.get(m);
        if (landed != null && landed.move == move && SfxPlan.repeat(landed.count, now - landed.tick, move) > 0) return;
        int repeat = streak(misses, m, move);
        play(m, SfxPlan.miss(m.fighter.weapon(), move, repeat), at);
    }

    /** A projectile burst. */
    void burst(Member m, Move move, Slot slot, Location at) {
        SfxBook own = CombatData.sounds();
        play(m, own.has(move) ? own.burst(move, slot) : SfxPlan.burst(m.fighter.weapon(), slot), at);
    }

    /** A projectile bounced off a wall or turned back. */
    void turn(Member m, Move move, Slot slot, Location at) {
        play(m, CombatData.sounds().turn(move, slot), at);
    }

    /** A projectile that does not burst stuck in a wall or went out in the air. */
    void end(Member m, Move move, Slot slot, boolean wall, Location at) {
        play(m, CombatData.sounds().end(move, slot, wall), at);
    }

    /** A weapon that was thrown is on its way into the hand, {@link #CATCH} ticks from being there. */
    void back(Member m, Move move, Slot slot, Location at) {
        play(m, CombatData.sounds().back(move, slot), at);
    }

    /** Leap number {@code index} of an attack that goes from enemy to enemy reached the next one. */
    void leap(Member m, Move move, Slot slot, int index, Location at) {
        play(m, CombatData.sounds().leap(move, slot, index), at);
    }

    /** An enemy went down. */
    void kill(Member m, Location at) {
        play(m, List.of(SfxPlan.kill()), at);
    }

    /** A companion's shot landed. */
    void companion(Element element, Location at) {
        queue(null, Source.COMPANION, SfxPlan.companion(element), at);
    }

    /** One recording of a companion's attack; its player hears it like an attack of their own. */
    void companion(Member m, Act.Note note, Location at) {
        String key = SfxBook.PREFIX + note.play();
        queue(m, Source.OTHER, new Cue(key, SfxPlan.Layer.MOTION, note.volume(), note.pitch(), .03, 0, false), at);
    }

    /** The ring-out of an ultimate. Recordings of the attack's own have their ending in them. */
    void ultimateEnded(Member m, Location at) {
        WeaponSpec weapon = m.fighter.weapon();
        if (!CombatData.sounds().has(weapon.ultimate())) weapon(m, weapon, "ultimate_end", at, 0.8);
    }

    /** One of a weapon's own sounds outside an attack: equip, unequip. */
    void weapon(Member m, WeaponSpec weapon, String event, Location at, double volume) {
        play(m, List.of(new Cue(SfxPlan.key(weapon, event), SfxPlan.Layer.MOTION, volume, 1, 0.04, 0, false)), at);
    }

    /**
     * A shared sound: dash, reakcja, poziom, odkrycie_start, odkrycie_blysk, odkrycie_wielkie.
     *
     * @param m the player it belongs to; null when it belongs to the whole room (everyone hears it as an accent)
     */
    void shared(Member m, String event, Location at, double volume, double pitch) {
        Cue cue = new Cue(SfxPlan.shared(event), SfxPlan.Layer.MOTION, volume, pitch, 0.04, 0, m == null);
        queue(m, Source.OTHER, cue, at);
    }

    /** A shared sound of the whole room. */
    void shared(String event, Location at, double volume, double pitch) {
        shared(null, event, at, volume, pitch);
    }

    private int streak(Map<Member, Streak> streaks, Member m, Move move) {
        Streak streak = streaks.computeIfAbsent(m, k -> new Streak());
        streak.count = SfxPlan.repeat(streak.move == move ? streak.count : -1, now - streak.tick, move);
        streak.move = move;
        streak.tick = now;
        return streak.count;
    }

    private void play(Member source, List<Cue> cues, Location at) {
        for (Cue cue : cues) queue(source, Source.OTHER, cue, at);
    }

    private void queue(Member source, Source kind, Cue cue, Location at) {
        if (cue.delay() <= 0) send(source, kind, cue, at);
        else pending.add(new Pending(now + cue.delay(), source, kind, cue, at.clone()));
    }

    /** Sends one cue to everyone in the room, each through their own limiter. */
    private void send(Member source, Source kind, Cue cue, Location at) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        float pitch = (float) (cue.pitch() * (1 + cue.spread() * random.nextDouble(-1, 1)));
        double volume = cue.volume() * (cue.spread() > 0 ? 1 + 0.08 * random.nextDouble(-1, 1) : 1);
        for (Member m : room.party) {
            Ear ear = ears.computeIfAbsent(m, k -> new Ear());
            // The same sound twice in one tick only gets louder.
            if (!ear.heard.add(cue.key())) continue;
            SfxPlan.Heard heard = SfxPlan.heard(cue, m == source ? Source.OWN : kind);
            double wanted = volume * heard.gain() * m.loadout.volume / 100.0;
            if (wanted <= 0.01) continue;
            double gain = ear.limiter.admit(now, heard.priority(), wanted);
            float loud = (float) (wanted * gain);
            if (loud <= 0.01) continue;
            Location from = m == source ? closer(m.player.getEyeLocation(), at) : at;
            m.player.playSound(from, cue.key(), SoundCategory.PLAYERS, loud, pitch);
        }
    }

    /** The spot from which a player hears their own attack: the same direction, see {@link SfxPlan#ownDistance}. */
    private static Location closer(Location ear, Location at) {
        Vector way = at.toVector().subtract(ear.toVector());
        double distance = way.length(), heard = SfxPlan.ownDistance(distance);
        return heard < distance ? ear.add(way.multiply(heard / distance)) : at;
    }

    // ------------------------------------------------------------------ eggs

    /** Hatching, phase 1: the egg lifts; a quiet shimmer. */
    static void eggActivate(Player player, Location at) {
        player.playSound(at, SfxPlan.EGG_ACTIVATE, SoundCategory.MASTER, 0.7f, 1);
    }

    /** Hatching, phase 2: energy grows for about 1.4 seconds. Play it once when the egg starts to rock. */
    static void eggTension(Player player, Location at) {
        player.playSound(at, SfxPlan.EGG_TENSION, SoundCategory.MASTER, 0.6f, 1);
    }

    /**
     * Hatching, phase 2: one rock of the egg to a side.
     *
     * @param progress 0 for the first rock, 1 for the last one before the crack; the knocks climb in pitch
     */
    static void eggWobble(Player player, Location at, double progress) {
        player.playSound(
                at, SfxPlan.EGG_WOBBLE, SoundCategory.MASTER, (float) (0.45 + 0.3 * Math.clamp(progress, 0, 1)), (float)
                        SfxPlan.eggWobblePitch(progress));
    }

    /** Hatching, phase 3: the shell breaks. The burst is 0.13 s (about 3 ticks) after the first crack. */
    static void eggCrack(Player player, Location at) {
        player.playSound(at, SfxPlan.EGG_CRACK, SoundCategory.MASTER, 1, 1);
    }

    /** Hatching, phase 4: the companion appears; {@code rank} is {@code Roster.rank} (0 common .. 6 secret). */
    static void eggReveal(Player player, Location at, int rank) {
        player.playSound(at, SfxPlan.eggReveal(rank), SoundCategory.MASTER, 1, (float) SfxPlan.eggPitch(rank));
    }

    /** A sound of the hatching stage. It is in the player's ears, not at a place: the recordings are stereo. */
    static void stage(Player player, String key, float volume) {
        player.playSound(player, key, SoundCategory.MASTER, volume, 1);
    }

    /** The crosshair landed on an egg: a tiny chime, heard by that player only. */
    static void eggHighlight(Player player) {
        player.playSound(player, SfxPlan.EGG_HIGHLIGHT, SoundCategory.MASTER, 0.35f, 1);
    }
}
