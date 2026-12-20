package pl.mchosting.server.legendy.combat;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/** The statuses currently on one enemy. */
public final class Afflictions {
    /** Stacks of chill that freeze an enemy solid. */
    public static final int FREEZE_STACKS = 3;

    public static final int FREEZE_TICKS = 50;
    /** After thawing an enemy cannot be frozen again for this long. */
    public static final int FREEZE_GUARD = 120;

    private static final class Entry {
        int until, stacks, damage, nextPulse;
    }

    private final Map<Status, Entry> active = new EnumMap<>(Status.class);
    private int frostProof;
    /** Bosses shrug off most of a stun or freeze. */
    private final double resistance;

    public Afflictions() {
        this(0);
    }

    /** @param resistance share of every stopping effect that is ignored (0 = none, 0.7 for bosses) */
    public Afflictions(double resistance) {
        this.resistance = resistance;
    }

    /**
     * Applies a status. {@code hitDamage} is the damage of the hit that caused it and sizes burn and bleed.
     *
     * @return the status that actually took hold: chill may come back as frozen, a guarded freeze as chill, and
     *     null means the enemy resisted
     */
    public Status apply(Status status, int now, int ticks, int hitDamage) {
        if (status == Status.CHILL) {
            Entry chill = entry(Status.CHILL, now);
            chill.stacks++;
            chill.until = now + ticks;
            if (chill.stacks < FREEZE_STACKS) return Status.CHILL;
            active.remove(Status.CHILL);
            status = Status.FROZEN;
            ticks = FREEZE_TICKS;
        }
        if (status == Status.FROZEN) {
            if (now < frostProof) return null;
            frostProof = now + FREEZE_GUARD;
            active.remove(Status.CHILL);
        }
        if (status.stops()) ticks = (int) Math.round(ticks * (1 - resistance));
        if (ticks <= 0) return null;
        Entry e = entry(status, now);
        e.until = Math.max(e.until, now + ticks);
        e.stacks = Math.max(1, e.stacks);
        if (status.pulse > 0) {
            e.damage = Math.max(e.damage, (int) Math.ceil(hitDamage * status.share));
            if (e.nextPulse <= now) e.nextPulse = now + status.pulse;
        }
        return status;
    }

    private Entry entry(Status status, int now) {
        Entry e = active.get(status);
        if (e == null || e.until <= now) {
            e = new Entry();
            active.put(status, e);
        }
        return e;
    }

    public boolean has(Status status, int now) {
        Entry e = active.get(status);
        return e != null && e.until > now;
    }

    public int stacks(Status status, int now) {
        return has(status, now) ? active.get(status).stacks : 0;
    }

    public void clear(Status status) {
        active.remove(status);
    }

    public Set<Status> active(int now) {
        Set<Status> found = EnumSet.noneOf(Status.class);
        for (var e : active.entrySet()) if (e.getValue().until > now) found.add(e.getKey());
        return found;
    }

    /** Damage from burn and bleed that is due this tick. */
    public int tick(int now) {
        int damage = 0;
        var it = active.entrySet().iterator();
        while (it.hasNext()) {
            var e = it.next();
            Entry entry = e.getValue();
            if (entry.until <= now) {
                it.remove();
                continue;
            }
            if (e.getKey().pulse > 0 && now >= entry.nextPulse) {
                damage += entry.damage;
                entry.nextPulse = now + e.getKey().pulse;
            }
        }
        return damage;
    }

    public boolean stopped(int now) {
        return has(Status.FROZEN, now) || has(Status.STUN, now);
    }

    /** Walking speed multiplier from all statuses. */
    public double speed(int now) {
        double speed = 1;
        for (Status s : active(now)) speed = Math.min(speed, s.speed());
        return speed;
    }

    /** Extra damage taken, e.g. 0.3 for +30%. */
    public double vulnerability(int now) {
        double sum = 0;
        for (Status s : active(now)) sum += s.vulnerability();
        return sum;
    }
}
