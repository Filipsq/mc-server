package pl.mchosting.server.legendy.combat;

import java.util.ArrayList;
import java.util.List;
import pl.mchosting.server.legendy.combat.WeaponSpec.Slot;

/**
 * The attack state of one player: which move is running and in which phase, the combo chain, cooldowns and
 * energy. It only keeps time; the caller turns its events into hits, effects and sounds.
 */
public final class Fighter {
    /** Ticks after a basic attack ends during which the next one continues the combo. */
    public static final int COMBO_WINDOW = 16;
    /** A button pressed this many ticks before a move ends is remembered and played right after it. */
    public static final int BUFFER = 8;
    /** Ticks a hit streak survives without a new hit. */
    public static final int STREAK_WINDOW = 70;

    public static final int ENERGY_MAX = 100;
    /** Energy regained per tick: a full bar in 12.5 seconds. */
    public static final double ENERGY_REGEN = 0.4;

    public enum Answer {
        STARTED,
        /** Remembered; starts when the running move ends. */
        QUEUED,
        BUSY,
        COOLDOWN,
        NO_ENERGY,
        NOT_CHARGED
    }

    /** What happened this tick. */
    public sealed interface Event {
        Move move();

        Slot slot();

        /** A move begins its windup without a new button press (a buffered press or a follow-up attack). */
        record Start(Move move, Slot slot, int step) implements Event {}

        /** The swing or cast starts: play the release effect and sound. */
        record Release(Move move, Slot slot, int step) implements Event {}

        /** Hit number {@code index} lands (or volley {@code index} is fired, for projectiles). */
        record Impact(Move move, Slot slot, int step, int index) implements Event {}

        /** The player may act again. */
        record End(Move move, Slot slot, int step) implements Event {}
    }

    private WeaponSpec weapon;
    private Move current;
    private Slot slot;
    private int step, started, hitsDone, pause;
    private boolean released;
    private int comboStep, comboUntil;
    private Slot buffered;
    private int bufferedAt;
    private boolean bufferedCharged;
    private final int[] ready = new int[2];
    private double energy = ENERGY_MAX;
    private int streak, streakUntil;
    /** Share of skill cooldowns removed (0..0.5). */
    private double haste;

    public Fighter(WeaponSpec weapon) {
        this.weapon = weapon;
    }

    public WeaponSpec weapon() {
        return weapon;
    }

    /**
     * Switches weapon: the running move stops and the combo starts over. Skill cooldowns stay, so swapping
     * weapons back and forth cannot be used to skip them.
     */
    public void equip(WeaponSpec next) {
        weapon = next;
        current = null;
        buffered = null;
        comboStep = 0;
    }

    public void haste(double share) {
        haste = Math.clamp(share, 0, 0.5);
    }

    public Move current() {
        return current;
    }

    public Slot slot() {
        return slot;
    }

    /** Ticks since the running move started, not counting hit-stop pauses. */
    public int elapsed(int now) {
        return now - started;
    }

    /** Asks to start a move. {@code charged} tells whether the ultimate bar is full. */
    public Answer request(Slot wanted, int now, boolean charged) {
        Answer check = allowed(wanted, now, charged);
        if (check != Answer.STARTED) return check;
        if (current != null) {
            if (now - started < current.end() - BUFFER) return Answer.BUSY;
            buffered = wanted;
            bufferedAt = now;
            bufferedCharged = charged;
            return Answer.QUEUED;
        }
        begin(wanted, now);
        return Answer.STARTED;
    }

    private Answer allowed(Slot wanted, int now, boolean charged) {
        Move move = weapon.move(wanted, 0);
        if (wanted == Slot.ULTIMATE && !charged) return Answer.NOT_CHARGED;
        if (wanted == Slot.SKILL1 && now < ready[0] || wanted == Slot.SKILL2 && now < ready[1]) return Answer.COOLDOWN;
        if (energy < move.cost()) return Answer.NO_ENERGY;
        return Answer.STARTED;
    }

    private void begin(Slot wanted, int now) {
        step = wanted == Slot.BASIC && now <= comboUntil ? comboStep : 0;
        current = weapon.move(wanted, step);
        slot = wanted;
        started = now;
        hitsDone = 0;
        pause = 0;
        released = false;
        energy -= current.cost();
        int cooldown = (int) Math.round(current.cooldown() * (1 - haste));
        if (wanted == Slot.SKILL1) ready[0] = now + cooldown;
        if (wanted == Slot.SKILL2) ready[1] = now + cooldown;
    }

    /** Advances one tick and reports what happened, in order. */
    public List<Event> tick(int now) {
        List<Event> events = new ArrayList<>(2);
        energy = Math.min(ENERGY_MAX, energy + ENERGY_REGEN);
        if (now > streakUntil) streak = 0;
        if (current == null) return events;
        if (pause > 0) {
            // Hit-stop: the move holds still for a moment so a heavy blow can be felt.
            pause--;
            started++;
            return events;
        }
        int t = now - started;
        if (!released && t >= current.windup()) {
            released = true;
            events.add(new Event.Release(current, slot, step));
        }
        while (hitsDone < current.hits() && t >= current.impactAt(hitsDone))
            events.add(new Event.Impact(current, slot, step, hitsDone++));
        if (t >= current.end() && current.then() != null) {
            // A follow-up attack starts at once: no new button press, cost or cooldown.
            current = current.then();
            started = now;
            hitsDone = 0;
            released = false;
            events.add(new Event.Start(current, slot, step));
            return events;
        }
        if (t >= current.end()) {
            events.add(new Event.End(current, slot, step));
            if (slot == Slot.BASIC) {
                comboStep = (step + 1) % weapon.combo().size();
                comboUntil = now + COMBO_WINDOW;
            } else if (slot == Slot.HEAVY) comboStep = 0;
            current = null;
            Slot next = buffered;
            buffered = null;
            if (next != null
                    && now - bufferedAt <= BUFFER + 2
                    && allowed(next, now, bufferedCharged) == Answer.STARTED) {
                begin(next, now);
                events.add(new Event.Start(current, slot, step));
            }
        }
        return events;
    }

    /** Records hits that landed: feeds the streak counter and, for heavy blows, the hit-stop. */
    public void landed(int now, int enemies, int hitstop) {
        if (enemies <= 0) return;
        streak += enemies;
        streakUntil = now + STREAK_WINDOW;
        pause = Math.max(pause, hitstop);
    }

    /** Hits in a row without a long break; shown as the combo counter. */
    public int streak(int now) {
        return now > streakUntil ? 0 : streak;
    }

    /** Step of the combo the next basic attack will play (0 = opener). */
    public int nextStep(int now) {
        return now <= comboUntil ? comboStep : 0;
    }

    /** True when a dash may cut the current move short: never during the windup or between hits. */
    public boolean cancellable(int now) {
        return current == null || hitsDone >= current.hits();
    }

    /**
     * True for a swing that has only just begun. The key that dodges also swings the arm, so it may be that swing and
     * a dodge may take it back. Skills and ultimates, second parts included, were paid for and are never taken back.
     */
    public boolean stray(int now) {
        return current != null && (slot == Slot.BASIC || slot == Slot.HEAVY) && elapsed(now) <= 1;
    }

    /** True when a button was pressed that will start another attack right after the running one. */
    public boolean waiting() {
        return buffered != null;
    }

    /** Drops the running move, e.g. when the player dashes out of its recovery. */
    public void cancel(int now) {
        if (current != null && slot == Slot.BASIC) {
            comboStep = (step + 1) % weapon.combo().size();
            comboUntil = now + COMBO_WINDOW;
        }
        current = null;
        buffered = null;
    }

    public int cooldownLeft(Slot which, int now) {
        int at = which == Slot.SKILL1 ? ready[0] : which == Slot.SKILL2 ? ready[1] : 0;
        return Math.max(0, at - now);
    }

    public int energy() {
        return (int) energy;
    }

    public void energize(double amount) {
        energy = Math.clamp(energy + amount, 0, ENERGY_MAX);
    }
}
