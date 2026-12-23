package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import pl.mchosting.server.legendy.SfxPlan.Cue;
import pl.mchosting.server.legendy.SfxPlan.Layer;
import pl.mchosting.server.legendy.combat.Move;
import pl.mchosting.server.legendy.combat.WeaponSpec;
import pl.mchosting.server.legendy.combat.WeaponSpec.Slot;

/**
 * The sounds of attacks that have recordings of their own. {@link SfxPlan} builds an attack out of the weapon's
 * general sounds (a swing, a hit, an element); an attack listed in {@code walka/dzwieki.yml} instead plays what the
 * file says, on the ticks it says, so a hammer that falls on the ground is heard falling and breaking the ground.
 *
 * <p>A move names its entry with {@code sfx} in {@code bronie.yml}. Recordings live in the resource pack as {@code
 * mchosting:legendy.atak.<weapon>.<name>}.
 */
final class SfxBook {
    /** The moment a note belongs to; its {@code start} counts ticks from there. */
    enum Beat {
        /** The attack begins. */
        PREPARE,
        /** The weapon is released. */
        MOVE,
        /** A hit of the attack comes down, whether or not an enemy stands there. */
        CONTACT,
        /** An enemy was really hit. */
        HIT,
        /** The projectile of the attack burst. */
        BURST,
        /** The projectile of the attack bounced off a wall or turned back. */
        TURN,
        /** The projectile of the attack stuck in a wall or in the floor. */
        STUCK,
        /** The projectile of the attack flew as far as it could and went out in the air. */
        SPENT,
        /** The weapon that was thrown is about to be caught: {@link Sfx#CATCH} ticks before it is in the hand. */
        BACK,
        /** The attack leaps to the next enemy; {@code hit} is the number of the leap. */
        LEAP
    }

    /** Which of an attack's hits a note belongs to: every one, the last one, or one by its number. */
    private static final int EACH = -1, LAST = -2;

    /**
     * One recording of an attack.
     *
     * @param start ticks after the beat; for {@link Beat#MOVE} and {@link Beat#CONTACT} it may be negative: a
     *     whoosh that must already be loud when the blow lands
     * @param hit index of the hit a {@link Beat#CONTACT} note belongs to (of the leap for {@link Beat#LEAP}),
     *     {@link #EACH} or {@link #LAST}
     */
    record Note(String play, Beat beat, int start, int hit, double volume, double pitch, double spread) {
        String key() {
            return PREFIX + play;
        }

        private boolean plays(Move move, int index) {
            return hit == EACH || hit == index || hit == LAST && index == move.hits() - 1;
        }
    }

    static final String PREFIX = SfxPlan.PACK + "atak.";
    /** Following hits of one attack, on enemies, are heard this much quieter than the first. */
    private static final double FOLLOWING = 0.65;

    private final Map<String, List<Note>> book;

    private SfxBook(Map<String, List<Note>> book) {
        this.book = book;
    }

    /** Reads the parsed file: name of an attack to its list of notes. */
    @SuppressWarnings("unchecked")
    static SfxBook parse(Map<String, Object> raw) {
        Map<String, List<Note>> book = new LinkedHashMap<>();
        for (var entry : raw.entrySet()) {
            List<Note> notes = new ArrayList<>();
            try {
                for (Object note : (List<Object>) entry.getValue()) notes.add(note((Map<String, Object>) note));
            } catch (RuntimeException e) {
                throw new IllegalArgumentException("Sounds of " + entry.getKey() + ": " + e.getMessage(), e);
            }
            book.put(entry.getKey(), List.copyOf(notes));
        }
        return new SfxBook(book);
    }

    private static Note note(Map<String, Object> raw) {
        Beat beat = Beat.valueOf(raw.getOrDefault("beat", "move").toString().toUpperCase(Locale.ROOT));
        Object which = raw.getOrDefault("hit", "each");
        int hit = switch (which.toString()) {
            case "each" -> EACH;
            case "last" -> LAST;
            default -> ((Number) which).intValue();
        };
        Note note = new Note(
                raw.get("play").toString(),
                beat,
                (int) number(raw, "start", 0),
                hit,
                number(raw, "volume", 1),
                number(raw, "pitch", 1),
                number(raw, "spread", 0.04));
        if (note.start < 0 && beat != Beat.MOVE && beat != Beat.CONTACT)
            throw new IllegalArgumentException(note.play + ": only move and contact notes may start before their beat");
        // Only the first hit of an attack comes at a tick known in advance; later ones wait for the hit-stop.
        if (note.start < 0 && beat == Beat.CONTACT && hit != 0)
            throw new IllegalArgumentException(note.play + ": a contact note that starts early needs hit: 0");
        if (note.pitch < 0.5 || note.pitch > 2) throw new IllegalArgumentException(note.play + ": pitch is 0.5 to 2");
        return note;
    }

    private static double number(Map<String, Object> raw, String key, double fallback) {
        return raw.get(key) instanceof Number n ? n.doubleValue() : fallback;
    }

    /** True for an attack with recordings of its own. */
    boolean has(Move move) {
        return move.sfx() != null && book.containsKey(move.sfx());
    }

    /** Names of the attacks in the book. */
    Set<String> names() {
        return book.keySet();
    }

    /** Every sound the book can ask for. */
    Set<String> keys() {
        Set<String> keys = new TreeSet<>();
        for (List<Note> notes : book.values()) for (Note note : notes) keys.add(note.key());
        return keys;
    }

    List<Note> notes(Move move) {
        return has(move) ? book.get(move.sfx()) : List.of();
    }

    /** What starts with the attack: its wind-up, and everything that has to be under way before a later beat. */
    List<Cue> start(Move move, Slot slot) {
        List<Cue> cues = new ArrayList<>();
        for (Note note : notes(move)) {
            if (note.beat == Beat.PREPARE) cues.add(cue(note, slot, Layer.PREP, note.start, 1));
            else if (note.start < 0) {
                int beat = note.beat == Beat.MOVE ? move.windup() : move.impactAt(0);
                cues.add(cue(note, slot, Layer.MOTION, Math.max(0, beat + note.start), 1));
            }
        }
        return cues;
    }

    /** The weapon is released. */
    List<Cue> release(Move move, Slot slot) {
        List<Cue> cues = new ArrayList<>();
        for (Note note : notes(move))
            if (note.beat == Beat.MOVE && note.start >= 0) cues.add(cue(note, slot, Layer.MOTION, note.start, 1));
        return cues;
    }

    /** Hit number {@code index} comes down. */
    List<Cue> contact(Move move, Slot slot, int index) {
        List<Cue> cues = new ArrayList<>();
        for (Note note : notes(move))
            if (note.beat == Beat.CONTACT && note.start >= 0 && note.plays(move, index))
                cues.add(cue(note, slot, Layer.CONTACT, note.start, 1));
        return cues;
    }

    /**
     * The attack hit an enemy; played in the tick the damage is dealt.
     *
     * @param repeat 0 for the first hit of a move, more for the hits that follow it closely
     */
    List<Cue> hit(WeaponSpec weapon, Move move, Slot slot, boolean critical, int repeat) {
        List<Cue> cues = new ArrayList<>();
        double fade = repeat == 0 ? 1 : FOLLOWING;
        for (Note note : notes(move))
            if (note.beat == Beat.HIT) cues.add(cue(note, slot, Layer.CONTACT, note.start, fade));
        if (critical) cues.add(new Cue(SfxPlan.key(weapon, "crit"), Layer.CONTACT, 0.8 * fade, 1, 0.04, 0, true));
        return cues;
    }

    /** A projectile of the attack burst. */
    List<Cue> burst(Move move, Slot slot) {
        return of(move, slot, Beat.BURST);
    }

    /** A projectile of the attack bounced off a wall or turned back. */
    List<Cue> turn(Move move, Slot slot) {
        return of(move, slot, Beat.TURN);
    }

    /** A projectile of the attack that does not burst is gone: it stuck in a wall, or its range was over. */
    List<Cue> end(Move move, Slot slot, boolean wall) {
        return of(move, slot, wall ? Beat.STUCK : Beat.SPENT);
    }

    /** The weapon that was thrown comes back to the hand. */
    List<Cue> back(Move move, Slot slot) {
        return of(move, slot, Beat.BACK);
    }

    /** Leap number {@code index} of an attack that goes from enemy to enemy. */
    List<Cue> leap(Move move, Slot slot, int index) {
        List<Cue> cues = new ArrayList<>();
        for (Note note : notes(move))
            if (note.beat == Beat.LEAP && note.plays(move, index))
                cues.add(cue(note, slot, Layer.ELEMENT, note.start, 1));
        return cues;
    }

    private List<Cue> of(Move move, Slot slot, Beat beat) {
        List<Cue> cues = new ArrayList<>();
        for (Note note : notes(move)) if (note.beat == beat) cues.add(cue(note, slot, Layer.ELEMENT, note.start, 1));
        return cues;
    }

    private static Cue cue(Note note, Slot slot, Layer layer, int delay, double fade) {
        // An ultimate is a moment for the whole room.
        return new Cue(note.key(), layer, note.volume * fade, note.pitch, note.spread, delay, slot == Slot.ULTIMATE);
    }
}
