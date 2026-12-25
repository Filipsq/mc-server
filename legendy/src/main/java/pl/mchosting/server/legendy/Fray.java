package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendMenu.text;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import net.kyori.adventure.bossbar.BossBar;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.TextDisplay;
import org.bukkit.util.Vector;
import org.joml.Matrix4f;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.act.Act;
import pl.mchosting.server.legendy.combat.Afflictions;
import pl.mchosting.server.legendy.combat.ArmorStat;
import pl.mchosting.server.legendy.combat.Damage;
import pl.mchosting.server.legendy.combat.Element;
import pl.mchosting.server.legendy.combat.Fighter;
import pl.mchosting.server.legendy.combat.Flight;
import pl.mchosting.server.legendy.combat.Loadout;
import pl.mchosting.server.legendy.combat.Move;
import pl.mchosting.server.legendy.combat.Perk;
import pl.mchosting.server.legendy.combat.Reaction;
import pl.mchosting.server.legendy.combat.Status;
import pl.mchosting.server.legendy.combat.StrikePath;
import pl.mchosting.server.legendy.combat.Targeting;
import pl.mchosting.server.legendy.combat.Vec;
import pl.mchosting.server.legendy.combat.WeaponSpec;
import pl.mchosting.server.legendy.combat.WeaponSpec.Slot;
import pl.mchosting.server.legendy.vfx.Beats;
import pl.mchosting.server.legendy.vfx.Pose;
import pl.mchosting.server.legendy.vfx.Timeline;

/**
 * The fight of one room, run every server tick: it turns button presses into attacks, attacks into hits on the
 * room's enemies, and hits into effects, sounds and damage numbers. The rules themselves live in the
 * {@code combat} package; this class only connects them to the world.
 */
final class Fray {
    /** Scales weapon damage to the health of the dungeon's enemies. */
    static final double TUNING = 0.6;
    /** Ticks between two dodges. */
    static final int DODGE_COOLDOWN = 24;
    /** Two presses of a movement key this close together are a dodge. */
    private static final int DOUBLE_TAP = 6;
    /** After a boss was stunned or frozen it cannot be stopped again for this long. */
    private static final int BOSS_GUARD = 160;

    /** How long the same attack leaves nothing more on an enemy it has just marked. */
    private static final int MARKED = 4;

    /** How far below the eyes projectiles start. */
    private static final double MUZZLE = .22;
    /** A projectile that is seen to leave the weapon has joined its real flight after this many blocks at the most. */
    private static final double JOIN = 8;

    /** An enemy as the fight sees it: a unit of a wave, the boss, a part of one ({@link Duel}), or the training dummy. */
    private final class Foe {
        final Pack.Unit unit;
        final Entity entity;
        final Duel.Limb limb;

        Foe(Pack.Unit unit, Entity entity) {
            this(unit, entity, null);
        }

        Foe(Duel.Limb limb) {
            this(null, limb.mark(), limb);
        }

        private Foe(Pack.Unit unit, Entity entity, Duel.Limb limb) {
            this.unit = unit;
            this.entity = entity;
            this.limb = limb;
        }

        boolean dummy() {
            return unit == null && entity == null;
        }

        boolean boss() {
            return unit == null && entity != null && (limb == null || limb.flesh());
        }

        Location feet() {
            if (dummy()) return dummySpot();
            if (limb != null) return limb.feet();
            return unit != null ? unit.model.getLocation() : entity.getLocation();
        }

        double radius() {
            if (limb != null) return limb.radius();
            return unit != null ? unit.size * 0.35 : boss() ? 1.3 : 0.6;
        }

        double height() {
            if (limb != null) return limb.height();
            return unit != null ? unit.size * 1.2 : boss() ? 3 : 2;
        }

        boolean intersects(Location at, double reach) {
            Location base = feet();
            double dy = Math.clamp(at.getY() - base.getY(), 0, height());
            return base.add(0, dy, 0).distance(at) <= reach + radius();
        }

        Location chest() {
            return feet().add(0, height() * 0.55, 0);
        }

        /**
         * The same object for the same enemy every time, also for all parts of one body; this record of it is made anew in
         * every tick.
         */
        Object id() {
            return dummy() ? Fray.this : unit != null ? unit : bearer();
        }

        private Entity bearer() {
            return limb != null ? limb.bearer() : entity;
        }

        /** Whether companions leave it alone. */
        boolean riddle() {
            return limb != null && limb.riddle();
        }

        Afflictions state() {
            if (dummy()) return dummyState;
            return states.computeIfAbsent(unit != null ? unit.model : bearer(), e -> new Afflictions(boss() ? 0.7 : 0));
        }

        boolean alive() {
            if (dummy()) return true;
            if (unit != null) return unit.hp > 0 && room.pack != null && room.pack.units.contains(unit);
            if (limb != null && limb.share() <= 0) return false;
            return entity.isValid() && room.battle != null && room.battle.enemy > 0;
        }

        Targeting.Body body() {
            return new Targeting.Body(vec(feet()), radius(), height());
        }
    }

    private final class Missile implements VfxStage.Rider {
        final Member owner;
        final Move move;
        final Slot slot;
        final int step;
        final Location at;
        final Set<Object> struck = new HashSet<>();
        Vector velocity;
        double left;
        final int lane;
        final double focus;
        final Vec initial;
        boolean redirected;
        int pierce;
        boolean dead;
        /** True when the player needed the weapon for another attack before it was back. */
        private boolean recalled;
        /** True when its return has been heard. */
        private boolean announced;
        /** From where the missile really starts, below the eyes, to the weapon it is seen to leave. */
        private Vector aside;
        /** Where its model is, and the way that model goes. */
        private Location seen;

        private Vector way;

        Missile(Member owner, Move move, Slot slot, int step, Location at, Vector velocity, int lane, double focus) {
            this.owner = owner;
            this.move = move;
            this.slot = slot;
            this.step = step;
            this.at = at;
            this.velocity = velocity;
            this.initial = vec(velocity).unit();
            this.lane = lane;
            this.focus = focus;
            left = move.range();
            pierce = move.pierce();
            aside = hand().toVector().subtract(eyes().toVector());
            way = velocity;
            seen = at.clone().add(aside);
        }

        /**
         * Moves the model after the missile: it leaves the weapon and joins the real flight on the way to the enemy.
         * One that returns goes back into the weapon in the same way.
         */
        void show() {
            boolean back = back();
            double join = Math.min(focus, JOIN), away = back ? left : move.range() - left;
            // The player may have walked on since the missile turned back to where the hand was.
            if (back) {
                Vector end = velocity.clone().normalize().multiply(left).add(at.toVector());
                aside = hand().toVector().subtract(end);
            }
            double apart = back || !redirected && !dead ? Math.max(0, 1 - away / join) : 0;
            Location next = at.clone().add(aside.clone().multiply(apart));
            Vector step = next.toVector().subtract(seen.toVector());
            if (step.lengthSquared() > 1e-4) way = step;
            seen = next;
        }

        private boolean back() {
            return redirected && move.flight().returns();
        }

        /** Where missiles really start. */
        private Location eyes() {
            return owner.player.getEyeLocation().add(0, -MUZZLE, 0);
        }

        /** Its rope pulls a harpoon back with the points still ahead of the player. */
        @Override
        public Location at() {
            boolean pulled = back() && move.flight() == Flight.HARPOON;
            return seen.clone().setDirection(pulled ? way.clone().multiply(-1) : way);
        }

        @Override
        public Location hand() {
            Vector muzzle = Hands.muzzle(owner, move, lane);
            return muzzle == null ? eyes() : owner.player.getEyeLocation().add(muzzle);
        }

        @Override
        public boolean alive() {
            return !dead;
        }

        @Override
        public boolean recalled() {
            return recalled;
        }
    }

    /** A damage number on screen. In a flurry every enemy has one of them, and each hit adds to it. */
    private static final class Popup {
        final TextDisplay label;
        final Sum sum;
        final String style;
        Location spot;
        int row;
        int total;
        int born;
        float size;

        Popup(TextDisplay label, Sum sum, String style) {
            this.label = label;
            this.sum = sum;
            this.style = style;
        }
    }

    /** What the hits that go into one number have in common. */
    private record Sum(Member by, Object on, Object attack) {}

    /** A sum stays on screen for the whole flurry, so it is smaller than a number that only flashes by. */
    private static final float SUM_SIZE = 0.8f;

    private record Later(int at, Runnable action) {}

    private record Mark(Member by, Move move, Afflictions on) {}

    /** How a damage number looks. */
    private enum Tone {
        NORMAL("<white>", 1.1f),
        CRITICAL("<gold><bold>✦ ", 1.8f),
        SKILL("", 1.3f),
        ULTIMATE("<bold>", 1.7f),
        LINGER("<gray>", 0.8f),
        HEAL("<green>+", 1.1f),
        HERO("<light_purple>", 0.85f),
        REACTION("<yellow><bold>", 1.6f);

        final String style;
        final float size;

        Tone(String style, float size) {
            this.style = style;
            this.size = size;
        }
    }

    final Expedition room;
    final VfxStage stage;
    final Sfx sfx;
    final Hands hands;
    int now;
    private final Map<Entity, Afflictions> states = new HashMap<>();
    private final Afflictions dummyState = new Afflictions();
    private final List<Missile> missiles = new ArrayList<>();
    private final List<Popup> popups = new ArrayList<>();
    private final List<Later> later = new ArrayList<>();
    private final List<WeaponReveal> reveals = new ArrayList<>();
    private final List<Fanfare> fanfares = new ArrayList<>();
    private int bossGuard;
    /** True while the room's tick runs: attacks started by a button press begin between two ticks. */
    private boolean ticking;
    /** Per player: the tick of their last full hit effect. */
    private final Map<Member, Integer> flashed = new HashMap<>();
    /** What an attack has just left on an enemy: arrows of one volley that meet on it leave it once. */
    private final Map<Mark, Integer> marks = new HashMap<>();

    Fray(Expedition room) {
        this.room = room;
        stage = new VfxStage(room);
        sfx = new Sfx(room);
        hands = new Hands(room);
    }

    // ------------------------------------------------------------------ buttons

    /** A player pressed an attack button. */
    void press(Member m, Slot slot) {
        if (m.fallen != null) return;
        if (room.battle != null && !room.engaged() && !room.resting()) return;
        if (slot == Slot.ULTIMATE && room.resting() && Perk.ULTIMATE.open(m.weaponLevel())) {
            hint(m, "<light_purple>Zachowaj ultimate na walkę");
            return;
        }
        if (slot == Slot.ULTIMATE && m.chain.energy >= 100 && shut()) {
            LegendsHud.whisper(m.player, "<light_purple>Zachowaj ultimate, teraz nic go nie zrani", 24);
            return;
        }
        if (slot != Slot.ULTIMATE && m.player.getInventory().getHeldItemSlot() != 0) return;
        boolean open = Perk.open(slot, m.weaponLevel());
        if (!open && room.battle != null) {
            locked(m, slot);
            return;
        }
        Fighter.Answer answer = m.fighter.request(slot, now, m.chain.energy >= 100);
        switch (answer) {
            case STARTED -> {
                started(m, m.fighter.current(), slot);
                if (!open) trial(m, slot);
            }
            case COOLDOWN ->
                hint(
                        m,
                        "<aqua>" + m.fighter.weapon().move(slot, 0).name() + " • "
                                + seconds(m.fighter.cooldownLeft(slot, now)) + " s");
            case NO_ENERGY -> hint(m, "<blue>Za mało energii");
            case NOT_CHARGED -> hint(m, "<light_purple>Ultimate " + m.chain.energy + "%");
            default -> {}
        }
    }

    /** Whether the boss has a moment in which nothing can hurt him. */
    private boolean shut() {
        return room.duel != null
                && room.battle != null
                && room.battle.enemy > 0
                && room.duel.limbs().isEmpty();
    }

    /** How often at most a player hears that a move is still locked, in ticks: the button may be held. */
    private static final int LOCKED = 12;

    /** The weapon has not learned this move yet: a word about when it will, and nothing happens. */
    private void locked(Member m, Slot slot) {
        Perk.of(slot)
                .ifPresent(perk -> hint(
                        m,
                        "<gray>" + perk.title(m.weapon()) + " <white>• od poziomu " + perk.level + " broni <gray>(masz "
                                + m.weaponLevel() + ")"));
        if (now - m.refused < LOCKED) return;
        m.refused = now;
        m.player.playSound(m.player, Sound.BLOCK_CHEST_LOCKED, SoundCategory.PLAYERS, .5f, 1.5f);
    }

    /** On the plaza every move can be tried (Fiq 2026-12-23); the player is told when it works in a fight too. */
    private void trial(Member m, Slot slot) {
        Perk.of(slot).ifPresent(perk -> hint(m, "<gray>Próba <white>• w walce od poziomu " + perk.level + " broni"));
    }

    /**
     * A weapon went up from level {@code before}: what it can do now counts at once, and the player gets to know it.
     * The big show ({@link Fanfare}) waits for a quiet moment, a small word comes right away.
     */
    void grown(Member m, WeaponSpec weapon, int before) {
        if (weapon == m.weapon()) m.hurry();
        for (Perk perk : Perk.between(before, m.loadout.state(weapon.id()).level())) {
            m.news.add(Fanfare.News.of(weapon, perk));
            m.tell("<gold>✦ " + weapon.name() + " • " + Fanfare.title(perk) + " <white>" + perk.line(weapon));
            if (room.battle != null && !Fanfare.quiet(m, room))
                hint(m, "<gold>" + Fanfare.title(perk) + " <white>" + (perk.slot == null ? "" : perk.key));
        }
    }

    /** Movement keys changed: two quick presses of left, right or back are a dodge that way. */
    void input(Member m, boolean left, boolean right, boolean back) {
        boolean[] pressed = {left, right, back};
        for (int key = 0; key < 3; key++) {
            if (pressed[key] && !m.keys[key]) {
                if (now - m.tapped[key] <= DOUBLE_TAP) dodge(m, key + 1);
                m.tapped[key] = now;
            }
            m.keys[key] = pressed[key];
        }
    }

    /**
     * Dodge. {@code direction}: 0 the way the player is moving (forward when standing), 1 left, 2 right, 3 back.
     * A dodge may cut the recovery of an attack short, never its windup or the hits themselves.
     */
    void dodge(Member m, int direction) {
        if (m.fallen != null || now < m.dodgeReady) return;
        if (room.battle != null && !room.engaged() && !room.resting()) return;
        Fighter fighter = m.fighter;
        if (fighter.current() != null) {
            if (!fighter.cancellable(now)) {
                if (!fighter.stray(now)) return;
                // A swing that never lands leaves nothing behind: no blow to see and no sound of it.
                stage.recall(m);
                hands.recall(m);
                sfx.recall(m);
            }
            fighter.cancel(now);
        }
        int rest = dodgeRest(m);
        m.dodgeReady = now + rest;
        m.look.stir(ArmorStat.DODGE);
        if (Tutorial.active(m)) m.tutorial.dodged();
        room.evade(m, rest);
        if (direction == 0) direction = m.keys[0] ? 1 : m.keys[1] ? 2 : m.keys[2] ? 3 : 0;
        Location here = m.player.getLocation();
        Vec forward = Vec.ofYaw(here.getYaw());
        Vec way = switch (direction) {
            case 1 -> forward.turn(-90);
            case 2 -> forward.turn(90);
            case 3 -> forward.mul(-1);
            default -> forward;
        };
        m.player.setVelocity(new Vector(way.x(), 0, way.z()).multiply(1.15).setY(0.14));
        Location base = here.clone();
        base.setDirection(new Vector(way.x(), 0, way.z()));
        stage.play(CombatData.effect("step"), base, null, 1, palette(m), m);
        sfx.shared(m, "dash", here, 0.8, 1);
    }

    /** Ticks a player waits between two dodges; armour makes them fewer. */
    private static int dodgeRest(Member m) {
        return (int) Math.round(DODGE_COOLDOWN * (1 - m.wardrobe.bonus().get(ArmorStat.DODGE)));
    }

    /** Puts the member's equipped weapon in their hand and readies the fighter for it. */
    void equip(Member m, boolean show) {
        WeaponSpec weapon = CombatData.armory().get(m.loadout.equipped());
        m.fighter.equip(weapon);
        m.hurry();
        m.equip();
        if (show) {
            stage.play(CombatData.effect("equip"), m.player.getLocation(), null, 1, palette(m), m);
            sfx.weapon(m, weapon, "equip", m.player.getLocation(), 0.9);
        }
    }

    // ------------------------------------------------------------------ clock

    void tick() {
        now++;
        ticking = true;
        marks.values().removeIf(since -> now - since >= MARKED);
        sfx.tick();
        room.tickAttacks();
        Iterator<Later> due = later.iterator();
        List<Runnable> run = new ArrayList<>();
        while (due.hasNext()) {
            Later l = due.next();
            if (l.at <= now) {
                due.remove();
                run.add(l.action);
            }
        }
        run.forEach(Runnable::run);
        for (Member m : List.copyOf(room.party)) {
            for (Fighter.Event event : m.fighter.tick(now)) {
                switch (event) {
                    case Fighter.Event.Start e -> started(m, e.move(), e.slot());
                    case Fighter.Event.Release e -> release(m, e.move(), e.slot(), e.step());
                    case Fighter.Event.Impact e -> {
                        boolean reached = impact(m, e.move(), e.slot(), e.step(), e.index());
                        if (!reached && e.index() == 0) missed(m, e.move());
                    }
                    case Fighter.Event.End e -> {
                        if (e.slot() == Slot.ULTIMATE) sfx.ultimateEnded(m, m.player.getLocation());
                    }
                }
            }
            // The lobby is where weapons are tried out; a fight starts with a new, empty bar.
            // Neither a hint nor sparks of the weapon come between a player and the eggs they are hatching.
            boolean watching = room.watching(m);
            if (room.battle == null && !room.arriving() && !watching && m.chain.rest(now) && !Tutorial.active(m))
                hint(m, "<light_purple><bold>Ultimate gotowy</bold> <white>• naciśnij F");
            if (now % 2 == 0) hud(m);
            if (now % 12 == 0
                    && !watching
                    && m.fighter.current() == null
                    && m.player.getInventory().getHeldItemSlot() == 0) idle(m);
            if (now % 4 == 0
                    && !watching
                    && Perk.GLOW.open(m.weaponLevel())
                    && m.player.getInventory().getHeldItemSlot() == 0) shine(m);
            if (m.reveal != null && room.battle == null && !room.arriving() && !watching && now >= m.revealAt) {
                reveals.add(new WeaponReveal(this, m, m.reveal, m.revealFresh));
                m.reveal = null;
            }
            if (!m.news.isEmpty()
                    && m.reveal == null
                    && fanfares.stream().noneMatch(f -> f.member == m)
                    && Fanfare.quiet(m, room)) fanfares.add(new Fanfare(this, m, m.news.poll()));
        }
        fly();
        linger();
        reveals.removeIf(r -> !r.tick());
        fanfares.removeIf(f -> !f.tick());
        popups.removeIf(this::float_);
        stage.tick();
        hands.tick();
        ticking = false;
    }

    /** Removes everything the fight put in the world. The place changes, so an attack that was running ends here too. */
    void clear() {
        for (Member m : room.party) {
            m.fighter.cancel(now);
            sfx.recall(m);
        }
        stage.clear();
        hands.clear();
        missiles.forEach(m -> m.dead = true);
        missiles.clear();
        popups.forEach(p -> p.label.remove());
        popups.clear();
        reveals.forEach(WeaponReveal::remove);
        reveals.clear();
        fanfares.forEach(Fanfare::interrupted);
        fanfares.clear();
        later.clear();
        states.clear();
        marks.clear();
    }

    /** Whether a won weapon is being shown to the player right now. */
    boolean revealing(Member m) {
        return reveals.stream().anyMatch(r -> r.member == m);
    }

    void later(int ticks, Runnable action) {
        later.add(new Later(now + ticks, action));
    }

    // ------------------------------------------------------------------ attacks

    private void started(Member m, Move move, Slot slot) {
        if (slot != Slot.BASIC) m.look.stir(ArmorStat.DAMAGE);
        if (slot != Slot.BASIC && slot != Slot.HEAVY) m.look.stir(ArmorStat.POWER);
        for (Missile missile : missiles)
            if (missile.owner == m && missile.move.flight().returns()) missile.recalled = true;
        cast(m, move);
        WeaponSpec weapon = m.fighter.weapon();
        Location here = m.player.getLocation();
        if (slot == Slot.ULTIMATE && move == weapon.ultimate()) {
            m.chain.spend();
            // An ultimate of the weapon's own has its whole wind-up in its effect.
            if (!CombatData.motifs().own(weapon.id()))
                stage.play(CombatData.effect("ult_charge"), here, null, 1, palette(m), m);
            for (Member ally : room.party) hint(ally, "<" + weapon.rarity().tag + ">" + move.name());
        }
        sfx.start(m, move, slot, here);
    }

    private void release(Member m, Move move, Slot slot, int step) {
        WeaponSpec weapon = m.fighter.weapon();
        Location here = m.player.getLocation();
        List<Foe> foes = foes();
        m.spot = aimSpot(m, move, foes);
        if (slot != Slot.BASIC && !Hands.swings(weapon)) m.player.swingMainHand();
        sfx.release(m, move, slot, step, here);
        Vector look = here.getDirection();
        Vector flat = look.clone().setY(0);
        if (flat.lengthSquared() < 1e-4) flat = new Vector(0, 0, 1);
        flat.normalize();
        switch (move.shape()) {
            case DASH -> {
                m.dashFrom = here.clone();
                m.player.setVelocity(flat.clone()
                        .multiply(Math.min(2.4, move.range() * 0.21))
                        .setY(0.12));
            }
            case BLINK -> blink(m, move, foes, here);
            default -> {
                // A lunge would end the leap of whoever strikes in the air, and pull him down into what he leaps over.
                if (move.lunge() > 0 && (room.duel == null || !room.duel.leaping()))
                    m.player.setVelocity(
                            flat.clone().multiply(move.lunge() * 0.5).setY(0.08));
            }
        }
        if (room.battle != null
                && room.pack == null
                && weapon.kind().melee
                && (slot == Slot.BASIC || slot == Slot.HEAVY)
                && room.cutShade(m.player.getEyeLocation(), move.range())) {
            m.chain.charge(8);
            hint(m, "<aqua>Sługa cienia zniszczony • +8% ultimate");
        }
        stage.aim(m, m.player.getLocation(), m.spot);
    }

    private void blink(Member m, Move move, List<Foe> foes, Location here) {
        Location eye = m.player.getEyeLocation();
        int aimed = Targeting.aimed(vec(eye), vec(eye.getDirection()), move.range(), 30, bodies(foes));
        if (aimed < 0) return;
        Foe foe = foes.get(aimed);
        Vector past = foe.feet().toVector().subtract(here.toVector()).setY(0);
        if (past.lengthSquared() < 1e-4) return;
        past.normalize();
        Location behind = foe.feet().add(past.clone().multiply(foe.radius() + 1.3));
        behind.setY(here.getY());
        behind.setDirection(past.multiply(-1));
        if (!behind.getBlock().isPassable()
                || !behind.clone().add(0, 1, 0).getBlock().isPassable()) return;
        room.world.spawnParticle(Particle.SMOKE, here.clone().add(0, 1, 0), 18, .3, .5, .3, .02);
        m.player.teleport(behind);
    }

    /** Applies one hit of an attack; false when a melee swing reached nobody. */
    private boolean impact(Member m, Move move, Slot slot, int step, int indexInMove) {
        Location here = m.player.getLocation();
        Vec origin = vec(here);
        Vec look = vec(here.getDirection());
        List<Foe> foes = foes();
        List<Targeting.Body> bodies = bodies(foes);
        List<Integer> reached;
        Location middle = here;
        double pulse = m.fighter.weapon().pulse(move, indexInMove);
        if (indexInMove > 0) stage.strike(m, indexInMove, here);
        sfx.contact(m, move, slot, indexInMove, move.shape() == Move.Shape.BLAST && m.spot != null ? m.spot : here);
        if (move.path() != StrikePath.CLASSIC) {
            if (move.shape() == Move.Shape.BLAST && m.spot != null) middle = m.spot;
            if (move.shape() == Move.Shape.DASH && m.dashFrom != null) {
                origin = vec(m.dashFrom);
                look = vec(m.dashFrom.getDirection());
            }
            var zones = move.path().zones(move, origin, look, vec(middle), indexInMove, pulse);
            reached = StrikePath.resolve(zones, bodies);
            // Attacks of a weapon's own already show where they strike.
            if (!CombatData.motifs().own(m.fighter.weapon().id())) stage.trace(m, zones, palette(m), indexInMove);
        } else
            switch (move.shape()) {
                case SHOT -> {
                    volley(m, move, slot, step, bodies);
                    return true;
                }
                case GUARD -> {
                    // Between two fights it would be free health for the next one.
                    if (room.battle != null && !room.resting()) {
                        room.battle.shield = Math.min(35, room.battle.shield + move.shield());
                        heal(m, (int) move.heal(), null);
                    }
                    return true;
                }
                case ARC -> reached = Targeting.cone(origin, look, move.range(), move.angle(), bodies);
                case LINE -> reached = Targeting.line(origin, look, move.range() * pulse, move.width(), bodies);
                case DASH -> {
                    Location from = m.dashFrom == null ? here : m.dashFrom;
                    reached = Targeting.line(vec(from), vec(from.getDirection()), move.range(), move.width(), bodies);
                }
                case BLAST -> {
                    middle = m.spot == null ? here : m.spot;
                    reached = Targeting.circle(vec(middle), move.radius() * pulse, bodies);
                }
                case CHAIN -> reached = chain(m, move, slot, foes, bodies);
                default -> reached = Targeting.circle(origin, move.radius() * pulse, bodies);
            }
        int hits = 0;
        boolean critical = false;
        reached = once(reached, foes);
        for (int index : reached) {
            Foe foe = foes.get(index);
            if (!foe.alive()) continue;
            critical |= strike(m, foe, move, slot, step, hits == 0, middle);
            hits++;
        }
        // A swing that only reached the hard scales of a boss is heard on them.
        if (hits == 0 && !glances(m, move)) sfx.miss(m, move, here);
        landed(
                m,
                move,
                slot,
                hits,
                critical,
                hits > 0 ? foes.get(reached.getFirst()).chest() : here);
        return hits > 0 || move.shape() == Move.Shape.BLAST || move.shape() == Move.Shape.CHAIN;
    }

    /** A blow that reaches several parts of one body hurts it once, where it feels it the most. */
    private static List<Integer> once(List<Integer> reached, List<Foe> foes) {
        if (reached.size() < 2 || foes.getFirst().limb == null) return reached;
        Map<Object, Integer> best = new java.util.LinkedHashMap<>();
        for (int index : reached)
            best.merge(
                    foes.get(index).id(),
                    index,
                    (one, other) ->
                            foes.get(other).limb.share() > foes.get(one).limb.share() ? other : one);
        return List.copyOf(best.values());
    }

    private boolean glances(Member m, Move move) {
        if (room.duel == null || !m.fighter.weapon().kind().melee) return false;
        Location eye = m.player.getEyeLocation();
        Location end = eye.clone().add(eye.getDirection().multiply(Math.max(2, move.range())));
        return room.duel.wards(eye, end, .8);
    }

    /** Lightning: picks the aimed enemy, jumps on to its neighbours and draws the bolts between them. */
    private List<Integer> chain(Member m, Move move, Slot slot, List<Foe> foes, List<Targeting.Body> bodies) {
        Location eye = m.player.getEyeLocation();
        int first = Targeting.aimed(vec(eye), vec(eye.getDirection()), move.range(), 35, bodies);
        if (first < 0) {
            List<Integer> near = Targeting.cone(vec(eye), vec(eye.getDirection()), move.range(), 120, bodies);
            if (near.isEmpty()) return near;
            first = near.getFirst();
        }
        // Lightning that leapt on from one of many who look the same would solve a riddle all by itself.
        List<Integer> struck = foes.get(first).riddle()
                ? List.of(first)
                : Targeting.chain(first, move.pierce() > 0 ? move.pierce() : 4, move.radius() + 3, bodies);
        Vector muzzle = Hands.muzzle(m, move, 0);
        Location from = eye.clone().add(muzzle == null ? new Vector(0, -0.4, 0) : muzzle);
        Timeline drawn = CombatData.leap(move);
        for (int leap = 0; leap < struck.size(); leap++) {
            Location to = foes.get(struck.get(leap)).chest();
            if (drawn == null) zap(from, to, palette(m));
            else stage.leap(drawn, leap, from, to, palette(m), m);
            sfx.leap(m, move, slot, leap, to);
            from = to;
        }
        return struck;
    }

    /** A lightning bolt stretched between two points for a few ticks. */
    private void zap(Location from, Location to, VfxStage.Palette palette) {
        stage.link("bolt", from, to, palette.color(pl.mchosting.server.legendy.vfx.Layer.Tint.CORE), 4);
        room.world.spawnParticle(Particle.ELECTRIC_SPARK, to, 10, .3, .4, .3, .1);
    }

    private void volley(Member m, Move move, Slot slot, int step, List<Targeting.Body> bodies) {
        Location eye = m.player.getEyeLocation();
        Location muzzle = eye.clone().add(0, -MUZZLE, 0);
        Vec aim = Targeting.assist(vec(muzzle), vec(eye.getDirection()), move.range(), move.radius(), bodies);
        double focus = move.range();
        var inLine = Targeting.sweep(vec(muzzle), vec(muzzle).add(aim.mul(move.range())), move.radius(), bodies);
        if (!inLine.isEmpty()) {
            var body = bodies.get(inLine.getFirst());
            focus = Math.clamp(
                    body.feet()
                            .add(new Vec(0, body.height() / 2, 0))
                            .sub(vec(muzzle))
                            .dot(aim),
                    1,
                    move.range());
        }
        for (int i = 0; i < move.count(); i++) {
            double turn = move.count() == 1 ? 0 : -move.spread() / 2 + move.spread() * i / (move.count() - 1);
            Vector way = new Vector(aim.x(), aim.y(), aim.z())
                    .rotateAroundY(-Math.toRadians(turn))
                    .normalize();
            Location from = muzzle.clone();
            Missile missile = new Missile(m, move, slot, step, from, way.multiply(move.speed()), i, focus);
            missiles.add(missile);
            stage.ride(CombatData.attack(m.fighter.weapon(), move), i, missile, move.radius() * 1.5, palette(m), m);
        }
    }

    private void fly() {
        if (missiles.isEmpty()) return;
        List<Foe> foes = foes();
        List<Targeting.Body> bodies = bodies(foes);
        for (Missile missile : missiles) {
            Move move = missile.move;
            if (move.homing()) steer(missile, foes);
            double progress = move.range() - missile.left;
            Flight flight = move.flight();
            double advance = Math.min(missile.left, move.speed() * flight.speed(progress / move.range()));
            Vec delta = vec(missile.velocity).unit().mul(advance);
            if (!missile.redirected) {
                // Add only the change in offset, never the offset itself. The whole curved segment is swept below.
                Vec before = flight.offset(missile.initial, progress / missile.focus, missile.lane, missile.focus);
                Vec after = flight.offset(
                        missile.initial, (progress + advance) / missile.focus, missile.lane, missile.focus);
                delta = delta.add(after.sub(before));
            }
            Vector path = new Vector(delta.x(), delta.y(), delta.z());
            Location from = missile.at.clone();
            var wall = room.world.rayTraceBlocks(from, path, path.length(), org.bukkit.FluidCollisionMode.NEVER, true);
            Location to = wall == null
                    ? from.clone().add(path)
                    : wall.getHitPosition().toLocation(room.world);
            int hits = 0;
            boolean critical = false;
            boolean stopped = room.duel != null && !missile.redirected && room.duel.wards(from, to, move.radius());
            if (stopped) {
                missile.pierce = -1;
                missile.dead = true;
            }
            for (int index :
                    stopped ? List.<Integer>of() : Targeting.sweep(vec(from), vec(to), move.radius(), bodies)) {
                Foe foe = foes.get(index);
                if (!foe.alive() || !missile.struck.add(foe.id())) continue;
                critical |= strike(missile.owner, foe, move, missile.slot, missile.step, hits == 0, to);
                hits++;
                if (--missile.pierce < 0) {
                    to = foe.chest();
                    missile.dead = true;
                    break;
                }
            }
            if (hits > 0) landed(missile.owner, move, missile.slot, hits, critical, to);
            missile.at.setX(to.getX());
            missile.at.setY(to.getY());
            missile.at.setZ(to.getZ());
            missile.left -= advance;
            if (!missile.dead
                    && wall != null
                    && !missile.redirected
                    && flight == Flight.RICOCHET
                    && wall.getHitBlockFace() != null
                    && missile.left > .1) {
                Vec normal = vec(wall.getHitBlockFace().getDirection());
                Vec reflected = flight.reflect(vec(missile.velocity), normal);
                missile.velocity = new Vector(reflected.x(), reflected.y(), reflected.z());
                missile.at.add(normal.x() * .05, normal.y() * .05, normal.z() * .05);
                missile.redirected = true;
                turned(missile, new Vector(normal.x(), normal.y(), normal.z()));
            } else if (wall != null || missile.left <= 0) missile.dead = true;
            if (missile.dead && !missile.redirected && flight.returns()) {
                Location hand = missile.owner.player.getEyeLocation().add(0, -MUZZLE, 0);
                Vector back = hand.toVector().subtract(missile.at.toVector());
                if (back.lengthSquared() > .36) {
                    missile.left = Math.min(move.range(), back.length());
                    missile.velocity = back.normalize().multiply(move.speed());
                    missile.at.add(missile.velocity.clone().normalize().multiply(.05));
                    missile.struck.clear();
                    missile.pierce = move.pierce();
                    missile.redirected = true;
                    missile.dead = false;
                    turned(missile, back);
                }
            }
            missile.show();
            if (missile.back() && !missile.announced && missile.left <= move.speed() * Sfx.CATCH) {
                missile.announced = true;
                sfx.back(missile.owner, move, missile.slot, missile.hand());
            }
            // Its model needs one more tick to get there (see VfxStage#advance).
            if (missile.dead && flight.returns()) later(1, () -> hands.caught(missile.owner));
            if (missile.dead && move.explode() > 0) explode(missile, foes, bodies);
            // One that stopped in an enemy already has the effect of its hit.
            else if (missile.dead && !flight.returns() && missile.pierce >= 0) ended(missile, wall != null);
        }
        missiles.removeIf(m -> m.dead);
    }

    /** A bolt bounces off a wall, a harpoon starts back to the hand; {@code way} leads away from that spot. */
    private void turned(Missile missile, Vector way) {
        Location at = missile.at.clone().setDirection(way);
        var effect = CombatData.turn(missile.owner.fighter.weapon());
        if (effect != null) stage.play(effect, at, null, missile.move.radius(), palette(missile.owner), missile.owner);
        sfx.turn(missile.owner, missile.move, missile.slot, at);
    }

    /** A projectile that does not burst is over: it sticks in the {@code wall}, or goes out in the air. */
    private void ended(Missile missile, boolean wall) {
        Location at = missile.seen.clone().setDirection(missile.way);
        var effect = CombatData.end(missile.owner.fighter.weapon(), wall);
        stage.playAlong(effect, at, missile.move.radius(), palette(missile.owner), missile.owner);
        sfx.end(missile.owner, missile.move, missile.slot, wall, at);
    }

    private void steer(Missile missile, List<Foe> foes) {
        Foe best = null;
        double nearest = 14 * 14;
        for (Foe foe : foes) {
            Vector to = foe.chest().toVector().subtract(missile.at.toVector());
            if (!foe.alive() || to.dot(missile.velocity) <= 0 || to.lengthSquared() > nearest) continue;
            nearest = to.lengthSquared();
            best = foe;
        }
        if (best == null) return;
        double speed = missile.velocity.length();
        Vector wanted = best.chest().toVector().subtract(missile.at.toVector()).normalize();
        missile.velocity = missile.velocity
                .normalize()
                .multiply(0.72)
                .add(wanted.multiply(0.28))
                .normalize()
                .multiply(speed);
    }

    private void explode(Missile missile, List<Foe> foes, List<Targeting.Body> bodies) {
        Move move = missile.move;
        int hits = 0;
        boolean critical = false;
        for (int index : once(Targeting.circle(vec(missile.at), move.explode(), bodies), foes)) {
            Foe foe = foes.get(index);
            if (!foe.alive() || !missile.struck.add(foe.id())) continue;
            critical |= strike(missile.owner, foe, move, missile.slot, missile.step, false, missile.at);
            hits++;
        }
        Location ground = missile.at.clone();
        if (room.battle != null) ground.setY(room.center().getY());
        ground.setDirection(missile.velocity.clone().setY(0));
        stage.play(
                CombatData.burst(missile.owner.fighter.weapon()),
                ground,
                null,
                move.explode(),
                palette(missile.owner),
                missile.owner);
        sfx.burst(missile.owner, move, missile.slot, missile.at);
        if (hits > 0) landed(missile.owner, move, missile.slot, hits, critical, missile.at);
        else if (move.shake()) shake(missile.at);
    }

    /** Bookkeeping after an attack connected: streak, ultimate charge, healing, sound, weapon experience. */
    private void landed(Member m, Move move, Slot slot, int hits, boolean critical, Location at) {
        if (hits <= 0) return;
        WeaponSpec weapon = m.fighter.weapon();
        m.fighter.landed(now, hits, move.hitstop());
        stage.hold(m, move.hitstop());
        hands.hold(m, move.hitstop());
        m.chain.charge(Damage.charge(slot, hits));
        if (critical && m.momentum) m.chain.charge(10);
        if (critical) m.look.stir(ArmorStat.CRIT);
        if (move.heal() > 0) heal(m, (int) Math.round(move.heal()), move.flurry() ? new Sum(m, m, move) : null);
        sfx.hit(m, move, slot, critical, at);
        if (move.shake()) shake(at);
        if (room.battle == null && Tutorial.active(m)) m.tutorial.hit();
        int before = m.weaponLevel();
        // The tutorial ends at the anvil with the first level: nobody gets there with a level already.
        boolean counts = room.battle != null && !room.battle.lesson();
        if (counts && m.loadout.train(weapon.id(), 1)) {
            m.tell("<gold>" + weapon.name() + " • poziom " + m.weaponLevel() + " <gray>(+4% obrażeń)");
            sfx.shared(m, "poziom", m.player.getLocation(), 1, 1);
            m.equip();
            grown(m, weapon, before);
        }
    }

    /**
     * One hit on one enemy: damage, number, status, reaction, knockback.
     *
     * @param first true for the first enemy of an attack; only that hit counts for the room's weapon rules
     * @return true when the hit was critical
     */
    private boolean strike(Member m, Foe foe, Move move, Slot slot, int step, boolean first, Location middle) {
        WeaponSpec weapon = m.fighter.weapon();
        Afflictions state = foe.state();
        Damage.Hit hit = Damage.roll(
                weapon,
                move,
                slot,
                step,
                m.loadout.state(weapon.id()).level(),
                m.fighter.streak(now),
                state.vulnerability(now),
                bonus(m),
                m.wardrobe.bonus(),
                ThreadLocalRandom.current().nextDouble());
        Location chest = foe.chest();
        int dealt = deal(m, foe, m.blows.add(hit.amount(), m.satchel.weapon()), first);
        Tone tone = hit.critical() && !move.flurry()
                ? Tone.CRITICAL
                : slot == Slot.ULTIMATE
                        ? Tone.ULTIMATE
                        : slot == Slot.BASIC || slot == Slot.HEAVY ? Tone.NORMAL : Tone.SKILL;
        number(chest, dealt, tone, weapon.element().primary, move.flurry() ? new Sum(m, foe.id(), move) : null);
        VfxStage.Palette palette = palette(m);
        Location mark = chest.clone();
        mark.setDirection(m.player.getLocation().getDirection());
        struck(m, foe, move, hit.critical(), first);
        Reaction reaction =
                Reaction.of(state, now, weapon.element(), weapon.kind(), slot == Slot.HEAVY || slot == Slot.ULTIMATE);
        if (reaction != null) react(m, foe, reaction, dealt, palette);
        if (move.status() != null && foe.alive()) afflict(foe, move.status(), move.statusTicks(), dealt);
        if (foe.unit != null && foe.alive()) push(foe, move, m.player.getLocation(), middle);
        if (!foe.dummy() && !foe.alive() && foe.unit != null) {
            stage.play(CombatData.effect("kill"), mark, null, 1, palette, m);
            sfx.kill(m, chest);
        }
        return hit.critical();
    }

    /** Takes health from an enemy through the room's own rules and returns what was really dealt. */
    private int deal(Member m, Foe foe, int amount, boolean weaponRules) {
        if (foe.dummy()) {
            // The tutorial counts blows, not damage.
            if (m != null && !Tutorial.active(m)) {
                if (m.practice == 0) {
                    m.practice = room.frame + 40;
                    m.score = 0;
                }
                m.score += amount;
            }
            return amount;
        }
        Battle battle = room.battle;
        if (battle == null || !foe.alive()) return 0;
        if (foe.limb != null) {
            int felt = room.duel.struck(foe.limb, amount);
            // A thing of his was hit and not he himself: the number shows that the blow counted.
            if (felt == 0) return amount;
            amount = felt;
        }
        int before = battle.enemy;
        if (weaponRules) battle.weaponHit(amount, false);
        else battle.enemy -= amount;
        if (foe.unit != null) room.target = room.pack.resolve(foe.unit.model, 0);
        else if (room.bossModel != null) room.bossModel.hit();
        battle.atThreshold();
        if (battle.enemy <= 0 && battle.boss()) {
            Location end = foe.chest();
            room.world.spawnParticle(Particle.TOTEM_OF_UNDYING, end, 110, 1, 2, 1, .25);
            room.world.playSound(end, Sound.UI_TOAST_CHALLENGE_COMPLETE, 1, .6f);
        }
        return Math.max(0, Math.min(before, before - battle.enemy));
    }

    private double bonus(Member m) {
        double bonus = TUNING;
        if (room.battle != null)
            bonus *= (room.battle.level / 5 + 1) * (1 + .03 * m.fury) * (room.countering() ? 1.5 : 1);
        return bonus;
    }

    private void afflict(Foe foe, Status status, int ticks, int damage) {
        Afflictions state = foe.state();
        if (status.stops() && foe.boss()) {
            if (now < bossGuard) return;
            bossGuard = now + BOSS_GUARD;
        }
        Status took = state.apply(status, now, ticks, damage);
        if (took == Status.FROZEN) {
            Location feet = foe.feet();
            room.world.spawnParticle(Particle.SNOWFLAKE, foe.chest(), 30, .5, .8, .5, .02);
            room.world.playSound(feet, Sound.BLOCK_GLASS_BREAK, .7f, 1.6f);
        }
    }

    /** An element combination went off: bonus damage around the enemy and a show to match. */
    private void react(Member m, Foe foe, Reaction reaction, int base, VfxStage.Palette palette) {
        Afflictions state = foe.state();
        reaction.consume(state);
        Location feet = foe.feet();
        int bonus = (int) Math.round(base * reaction.power);
        List<Foe> all = foes();
        for (int index : once(Targeting.circle(vec(feet), reaction.radius, bodies(all)), all)) {
            Foe other = all.get(index);
            if (!other.alive()) continue;
            boolean main = other.id() == foe.id();
            int dealt = deal(m, other, main ? bonus : bonus / 2, false);
            if (dealt > 0) number(other.chest(), dealt, Tone.REACTION, 0);
            if (reaction.leaves != null && other.alive()) afflict(other, reaction.leaves, 80, dealt);
        }
        stage.play(
                CombatData.effect("react_" + reaction.name().toLowerCase(Locale.ROOT)),
                feet,
                null,
                reaction.radius,
                palette,
                m);
        sfx.shared("reakcja", feet, 1, 1);
        for (Member ally : room.party) hint(ally, "<yellow>★ " + reaction.label);
    }

    /** Knocks a wave unit away from the player or pulls it towards the middle of the attack. */
    private void push(Foe foe, Move move, Location player, Location middle) {
        if (move.knock() <= 0 && move.pull() <= 0 || foe.unit.nest) return;
        Location at = foe.feet();
        Vector way;
        double distance;
        if (move.pull() > 0) {
            way = middle.toVector().subtract(at.toVector()).setY(0);
            distance = Targeting.drawn(vec(at), vec(middle), vec(player), move.pull());
        } else {
            way = at.toVector().subtract(player.toVector()).setY(0);
            distance = move.knock();
        }
        if (way.lengthSquared() < 1e-4 || distance <= 0) return;
        Location next = at.clone().add(way.normalize().multiply(distance));
        if (room.pack.outside(next)
                || !next.getBlock().isPassable()
                || !next.clone().add(0, 1, 0).getBlock().isPassable()) return;
        foe.unit.moveTo(next);
    }

    private void heal(Member m, int amount, Sum sum) {
        if (room.battle == null || amount <= 0) return;
        room.battle.heal(amount);
        // Low on the left of the player's own view: on the player itself the number would fill the whole screen.
        Location eye = m.player.getEyeLocation();
        double yaw = Math.toRadians(eye.getYaw());
        double ahead = 1.9, left = 0.9;
        number(
                eye.add(
                        -Math.sin(yaw) * ahead + Math.cos(yaw) * left,
                        -0.9,
                        Math.cos(yaw) * ahead + Math.sin(yaw) * left),
                amount,
                Tone.HEAL,
                0,
                sum);
    }

    private void shake(Location at) {
        for (Member m : room.party)
            if (m.player.getLocation().distanceSquared(at) < 16 * 16)
                m.player.playHurtAnimation(ThreadLocalRandom.current().nextBoolean() ? 90 : -90);
    }

    // ------------------------------------------------------------------ statuses over time

    private void linger() {
        if (states.isEmpty() && dummyState.active(now).isEmpty()) return;
        boolean frameTick = now % 5 == 0;
        Set<Object> done = new HashSet<>();
        for (Foe foe : foes()) {
            // Parts of one body burn and freeze together.
            if (foe.limb != null && !done.add(foe.id())) continue;
            Afflictions state = foe.state();
            int burn = state.tick(now);
            if (burn > 0 && foe.alive()) {
                int dealt = deal(null, foe, burn, false);
                if (dealt > 0) number(foe.chest(), dealt, Tone.LINGER, 0);
            }
            if (!frameTick || !foe.alive()) continue;
            Set<Status> active = state.active(now);
            if (active.isEmpty()) continue;
            if (foe.unit != null) {
                // The wave moves once per frame (5 ticks): a stopped unit skips every frame, a slowed one every other.
                if (state.stopped(now) || state.speed(now) < 1 && room.frame % 2 == 0) foe.unit.held = room.frame + 1;
            } else if (foe.boss() && state.stopped(now)) room.battle.freeze = Math.max(room.battle.freeze, 1);
            Location chest = foe.chest();
            for (Status status : active) {
                Particle particle = switch (status) {
                    case BURN -> Particle.FLAME;
                    case CHILL, FROZEN -> Particle.SNOWFLAKE;
                    case SHOCK -> Particle.ELECTRIC_SPARK;
                    case WET -> Particle.SPLASH;
                    case BLEED -> Particle.DAMAGE_INDICATOR;
                    case CURSE -> Particle.WITCH;
                    case MARK -> Particle.END_ROD;
                    case SLOW -> Particle.ENCHANT;
                    case STUN -> Particle.CRIT;
                    case GUST -> Particle.CLOUD;
                };
                room.world.spawnParticle(particle, chest, status == Status.FROZEN ? 5 : 2, .3, .5, .3, .01);
            }
        }
        states.keySet().removeIf(e -> !e.isValid());
    }

    // ------------------------------------------------------------------ heroes

    /** Ticks a shot flies that a companion fires on its own. */
    private static final int SHOT = 4;

    /** What a companion fires on its own, on its short way to the enemy. */
    private final class Pebble implements VfxStage.Rider {
        private final Location from, to;
        private final int since = now;

        Pebble(Location from, Location to) {
            this.from = from;
            this.to = to;
        }

        @Override
        public Location at() {
            double t = Math.clamp((now - since) / (double) SHOT, 0, 1);
            Vector way = to.toVector().subtract(from.toVector());
            return from.clone()
                    .add(way.clone().multiply(t))
                    .add(0, Math.sin(Math.PI * t) * .4, 0)
                    .setDirection(way);
        }

        @Override
        public Location hand() {
            return from.clone();
        }

        @Override
        public boolean alive() {
            return now - since < SHOT;
        }

        @Override
        public boolean recalled() {
            return false;
        }
    }

    /**
     * A companion shot at an enemy on its own, for {@code dealt} damage that is already taken; what is seen of it gets
     * there a moment later.
     *
     * @param from the muzzle of the shot, or null when the companion is busy with an attack and only the damage counts
     */
    void heroHit(Member m, int hero, int index, Entity victim, Location from, Location to, int dealt) {
        Foe foe = foe(victim);
        Element element = element(Affinity.of(hero));
        Location spot = to.clone();
        if (from == null) number(spot, dealt, Tone.HERO, 0);
        else {
            Act act = CombatData.acts().of(hero, m.roster.stars[hero]);
            VfxStage.Palette look = palette(act, element);
            spot.setDirection(to.toVector().subtract(from.toVector()));
            stage.hurl(act.basic(), 0, new Pebble(from, spot), look, m);
            Targeting.Body body = foe == null ? null : foe.body();
            later(SHOT, () -> {
                stage.touch(act.tap(), spot, body, 1, look, m);
                number(spot, dealt, Tone.HERO, 0);
                sfx.companion(element, spot);
            });
        }
        if (foe != null && foe.alive()) charge(m, index, foe, element, dealt);
    }

    /**
     * A companion has begun a plain blow ({@link pl.mchosting.server.legendy.act.Strikes}): {@code damage} is done when
     * it reaches the enemy, or when what it throws does, and there it can be seen.
     */
    void heroStrike(Member m, int hero, int index, CompanionAttack strike, int damage) {
        Element element = element(Affinity.of(hero));
        Act act = CombatData.acts().of(hero, m.roster.stars[hero]);
        VfxStage.Palette look = palette(act, element);
        Focus focus = strike.enemy();
        boolean runs = strike.runs();
        if (!runs)
            later(
                    strike.lands(),
                    () -> stage.hurl(act.basic(), 0, new Pebble(strike.muzzle(), strike.mark(0)), look, m));
        later(strike.lands() + (runs ? 0 : SHOT), () -> {
            // Someone else was faster: it goes to the next one close by.
            focus.pass();
            Foe foe = focus.foe;
            if (m.fallen != null || foe == null || !foe.alive() || !room.engaged()) return;
            int dealt = deal(m, foe, damage, false);
            // A blow leaves the mark of the companion on the side of the enemy it stands on.
            Location mark = strike.mark(runs ? 1 : 0);
            if (runs) stage.touch(act.struck(), mark, foe.body(), Math.clamp(foe.height() / 2, .7, 1.5), look, m);
            else stage.touch(act.tap(), mark, foe.body(), 1, look, m);
            number(mark, dealt, Tone.HERO, 0);
            sfx.companion(element, mark);
            if (foe.alive()) charge(m, index, foe, element, dealt);
        });
    }

    /**
     * Companions leave their element on the enemy every third shot and set off the same element combinations as weapons
     * do.
     */
    private void charge(Member m, int index, Foe foe, Element element, int dealt) {
        Reaction reaction = Reaction.of(foe.state(), now, element, null, false);
        if (reaction != null) react(m, foe, reaction, Math.max(dealt, 1) * 2, palette(element, 0xFFFFFF));
        else if ((room.frame / 4 + index) % 3 == 0 && element.status != null) afflict(foe, element.status, 60, dealt);
    }

    /** The colours of a companion's attack. */
    static VfxStage.Palette palette(int hero, Act act) {
        return palette(act, element(Affinity.of(hero)));
    }

    private static VfxStage.Palette palette(Act act, Element element) {
        return new VfxStage.Palette(act.color(), act.second(), act.second(), particle(element));
    }

    private static Element element(Affinity affinity) {
        return switch (affinity) {
            case FIRE -> Element.FIRE;
            case WIND -> Element.WIND;
            case WATER -> Element.WATER;
            case STORM -> Element.STORM;
            case ICE -> Element.ICE;
            case SHADOW -> Element.SHADOW;
        };
    }

    // ------------------------------------------------------------------ enemies

    private Location dummySpot() {
        var spot = Colosseum.PLAZA[4];
        return room.center().add(spot.x(), 0, spot.z());
    }

    /**
     * What a companion attacks: an enemy, followed for as long as it lives, or a spot on the ground. The enemies of a
     * wave move only every few ticks, so what is read here glides after them.
     */
    final class Focus {
        private Foe foe;
        private Vec ground;
        private double radius = .35, height = 1.8;

        private Focus(Foe foe, Vec ground) {
            this.ground = ground;
            take(foe);
        }

        private void take(Foe foe) {
            this.foe = foe;
            if (foe == null) return;
            radius = foe.radius();
            height = foe.height();
        }

        /** Call once per tick. */
        void follow() {
            if (foe == null || !foe.alive()) return;
            Vec way = vec(foe.feet()).sub(ground);
            double distance = way.length();
            if (distance > 1e-3) ground = ground.add(way.mul(Math.min(1, Math.max(.3, .12 / distance))));
        }

        /** Its enemy fell: another one close by takes its place, when there is one. */
        void pass() {
            if (foe == null || foe.alive()) return;
            Foe other = nearest(ground, Set.of(foe.id()));
            if (other != null) take(other);
        }

        /** The ground under it. */
        Vec ground() {
            return ground;
        }

        double radius() {
            return radius;
        }

        /** Which enemy it is, to tell those that had their blow from the others; null for a spot. */
        Object enemy() {
            return foe == null ? null : foe.id();
        }

        /** Its middle, over the ground. */
        double middle() {
            return height * .5;
        }

        /** It as the rules see it, or null for a spot on the ground. */
        Targeting.Body body() {
            return foe == null ? null : new Targeting.Body(ground, radius, height);
        }
    }

    /** An enemy a companion has already chosen, or null when it is none any more. */
    Focus focus(Entity victim) {
        Foe foe = foe(victim);
        return foe == null || !foe.alive() ? null : new Focus(foe, vec(foe.feet()));
    }

    /** How far a blow of a companion goes from one enemy to the next. */
    private static final double NEXT = 6;

    /**
     * What a companion attacks when its player calls it: the enemy closest to the line of sight, within reach of the
     * companion, or the spot the player looks at.
     *
     * @param assist blocks an enemy may be off that line
     */
    Focus focus(Member m, Location origin, double reach, double assist) {
        Location eye = m.player.getEyeLocation();
        Vector dir = eye.getDirection();
        var wall = room.world.rayTraceBlocks(eye, dir, reach + 6, org.bukkit.FluidCollisionMode.NEVER, true);
        double limit = wall == null ? reach + 6 : wall.getHitPosition().distance(eye.toVector());
        Foe aimed = null;
        double best = Double.MAX_VALUE;
        for (Foe foe : foes()) {
            if (!foe.alive()) continue;
            Location at = foe.chest();
            Vector delta = at.toVector().subtract(eye.toVector());
            double depth = delta.dot(dir);
            double off = Math.sqrt(Math.max(0, delta.lengthSquared() - depth * depth));
            double score = off + .035 * depth;
            if (depth < -1
                    || depth > limit + foe.radius()
                    || origin.distance(at) > reach
                    || off > foe.radius() + assist
                    || score >= best) continue;
            best = score;
            aimed = foe;
        }
        if (aimed != null) return new Focus(aimed, vec(aimed.feet()));
        Location spot = eye.clone().add(dir.clone().multiply(Math.max(0, Math.min(limit, reach) - .4)));
        spot.setY(Math.max(spot.getY(), m.player.getY()));
        return new Focus(null, vec(stage.floor(spot)));
    }

    /** The enemy a blow goes on to from {@code last}; the same one again when no other is near. */
    Focus next(Focus last, Set<Object> had) {
        Foe foe = nearest(last.ground, had);
        return foe == null ? last : new Focus(foe, vec(foe.feet()));
    }

    private Foe nearest(Vec ground, Set<Object> but) {
        Foe nearest = null;
        double least = NEXT;
        for (Foe foe : foes()) {
            double distance = vec(foe.feet()).sub(ground).length() - foe.radius();
            if (!foe.alive() || but.contains(foe.id()) || distance > least) continue;
            least = distance;
            nearest = foe;
        }
        return nearest;
    }

    /**
     * A blow of a companion lands: everyone within {@code radius} of {@code at} gets {@code damage}, and shows it.
     *
     * @param attack the attack it belongs to: its many small hits on one enemy are one number that grows
     * @param from where the companion stands, for marks that point away from it
     */
    void companionBlow(
            Member owner, Object attack, Act act, Location at, int damage, Location from, VfxStage.Palette palette) {
        List<Foe> all = foes(), reached = new ArrayList<>();
        List<Integer> near = new ArrayList<>();
        for (int i = 0; i < all.size(); i++) {
            Foe foe = all.get(i);
            if (foe.alive() && !foe.riddle() && foe.intersects(at, act.radius())) near.add(i);
        }
        for (int index : once(near, all)) reached.add(all.get(index));
        reached.sort(java.util.Comparator.comparingDouble(foe -> foe.feet().distanceSquared(at)));
        int shown = 0;
        for (Foe foe : reached) {
            Location chest = foe.chest();
            Vector way = chest.toVector().subtract(from.toVector()).setY(0);
            if (way.lengthSquared() > 1e-4) chest.setDirection(way);
            if (shown++ < SHOWN)
                stage.touch(act.struck(), chest, foe.body(), Math.clamp(foe.height() / 2, .7, 1.5), palette, owner);
            if (damage <= 0 || !room.engaged()) continue;
            int dealt = deal(owner, foe, damage, false);
            boolean flurry = act.hits().size() > 3;
            if (dealt > 0) number(chest, dealt, Tone.HERO, 0, flurry ? new Sum(owner, foe.id(), attack) : null);
        }
    }

    /** On this many enemies at most the mark of a companion's blow is seen. */
    private static final int SHOWN = 5;

    /** Everything weapons and companions can hit now. */
    private List<Foe> foes() {
        if (room.battle != null && room.duel != null)
            return room.duel.limbs().stream().map(Foe::new).toList();
        List<Foe> wave = room.pack == null
                ? null
                : room.pack.units.stream()
                        .filter(room.pack::shows)
                        .map(unit -> new Foe(unit, unit.model))
                        .toList();
        Foe boss = room.target != null && room.target.isValid() ? new Foe(null, room.target) : null;
        return Targeting.targets(room.battle != null, wave, boss, new Foe(null, null));
    }

    private Foe foe(Entity entity) {
        for (Foe foe : foes()) if (foe.entity == entity) return foe;
        return null;
    }

    private static List<Targeting.Body> bodies(List<Foe> foes) {
        List<Targeting.Body> bodies = new ArrayList<>(foes.size());
        for (Foe foe : foes) bodies.add(foe.body());
        return bodies;
    }

    /** The spot on the ground a player aims at: the aimed enemy's feet, or where the view meets the floor. */
    private Location aimSpot(Member m, Move move, List<Foe> foes) {
        Location eye = m.player.getEyeLocation();
        double range = Math.max(move.range(), 1);
        int aimed = Targeting.aimed(vec(eye), vec(eye.getDirection()), range, 20, bodies(foes));
        if (aimed >= 0) return foes.get(aimed).feet();
        var wall = room.world.rayTraceBlocks(eye, eye.getDirection(), range);
        Location spot = wall == null
                ? eye.clone().add(eye.getDirection().multiply(range))
                : wall.getHitPosition().toLocation(room.world);
        spot.setY(m.player.getLocation().getY());
        return spot;
    }

    // ------------------------------------------------------------------ what the player sees

    VfxStage.Palette palette(Member m) {
        WeaponSpec weapon = m.fighter.weapon();
        WeaponSkin skin = WeaponSkin.of(m.loadout.state(weapon.id()).skin);
        return skin != null
                ? new VfxStage.Palette(skin.main, skin.second, weapon.rarity().color, particle(weapon.element()))
                : palette(weapon.element(), weapon.rarity().color);
    }

    static VfxStage.Palette palette(Element element, int rarity) {
        return new VfxStage.Palette(element.primary, element.secondary, rarity, particle(element));
    }

    /** The vanilla particle of an element; one that is unknown or needs extra data falls back to sparks. */
    private static Particle particle(Element element) {
        try {
            Particle particle = Particle.valueOf(element.particle);
            return particle.getDataType() == Void.class ? particle : Particle.CRIT;
        } catch (IllegalArgumentException unknown) {
            return Particle.CRIT;
        }
    }

    private void idle(Member m) {
        Location hand = m.player.getLocation().add(0, 0.9, 0);
        Vector side = hand.getDirection().setY(0).rotateAroundY(-Math.PI / 2);
        if (side.lengthSquared() > 1e-4) hand.add(side.normalize().multiply(0.45));
        Sight.sparks(m, particle(m.fighter.weapon().element()), hand, 1, new Vector(.1, .25, .1), .005, null);
    }

    /** A mastered weapon shines: gold sparks around the hand ({@link Perk#GLOW}). */
    private void shine(Member m) {
        Location hand = m.player.getLocation().add(0, 1, 0);
        Vector look = hand.getDirection().setY(0);
        if (look.lengthSquared() > 1e-4) {
            look.normalize();
            hand.add(look.clone().multiply(.55))
                    .add(look.rotateAroundY(-Math.PI / 2).multiply(.42));
        }
        Vector wide = new Vector(.12, .3, .12);
        Sight.sparks(m, Particle.DUST, hand, 1, wide, 0, SHINE);
        if (now % 16 == 0) Sight.sparks(m, Particle.WAX_ON, hand, 1, wide, 0, null);
    }

    private static final Particle.DustOptions SHINE = new Particle.DustOptions(Color.fromRGB(0xFFD45A), .7f);

    private void number(Location at, int amount, Tone tone, int color) {
        number(at, amount, tone, color, null);
    }

    /**
     * Shows a number.
     *
     * @param sum null for a number of its own; hits with the same sum that follow each other closely share one number,
     *     so that a flurry does not hide itself behind a cloud of them
     */
    private void number(Location at, int amount, Tone tone, int color, Sum sum) {
        if (amount <= 0) return;
        for (Popup popup : popups)
            if (sum != null && sum.equals(popup.sum)) {
                add(popup, at, amount, tone);
                return;
            }
        Location spot = sum != null ? above(at) : at.clone().add(scatter(-.5, .5), scatter(.2, .6), scatter(-.5, .5));
        String style = tone == Tone.SKILL || tone == Tone.ULTIMATE
                ? String.format("<#%06x>%s", color, tone.style)
                : tone.style;
        float size = tone.size * legible(spot) * (sum == null ? 1 : SUM_SIZE);
        int row = sum == null ? 0 : row(null, spot);
        TextDisplay label = room.world.spawn(raised(spot, row, size), TextDisplay.class, e -> {
            e.setPersistent(false);
            e.setBillboard(Display.Billboard.CENTER);
            e.setSeeThrough(true);
            e.setShadowed(true);
            e.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            e.setBrightness(new Display.Brightness(15, 15));
            e.setTeleportDuration(sum == null ? 0 : 2);
            e.text(text(style + amount));
            e.setTransformationMatrix(new Matrix4f().scale(size * 0.5f));
        });
        Popup popup = new Popup(label, sum, style);
        popup.spot = spot;
        popup.row = row;
        popup.total = amount;
        popup.born = now;
        popup.size = size;
        popups.add(popup);
    }

    /** The next hit of a flurry: the number jumps to the new total, goes after its enemy and stays up longer. */
    private void add(Popup popup, Location at, int amount, Tone tone) {
        popup.spot = above(at);
        popup.row = row(popup, popup.spot);
        popup.total += amount;
        popup.born = now;
        popup.size = tone.size * legible(popup.spot) * SUM_SIZE;
        popup.label.text(text(popup.style + popup.total));
        popup.label.teleport(raised(popup.spot, popup.row, popup.size));
        popup.label.setInterpolationDelay(0);
        popup.label.setInterpolationDuration(1);
        popup.label.setTransformationMatrix(
                new Matrix4f().translate(0, 0.35f, 0).scale(popup.size * 1.5f));
    }

    private static Location above(Location at) {
        return at.clone().add(0, 0.45, 0);
    }

    /** The lowest free row for a sum: enemies pulled into one spot have theirs in a column, not one on another. */
    private int row(Popup popup, Location spot) {
        BitSet taken = new BitSet();
        for (Popup other : popups) {
            if (other == popup) break;
            if (other.sum == null) continue;
            double dx = other.spot.getX() - spot.getX(), dz = other.spot.getZ() - spot.getZ();
            if (dx * dx + dz * dz < 2.9) taken.set(other.row);
        }
        return taken.nextClearBit(0);
    }

    private static Location raised(Location spot, int row, float size) {
        return spot.clone().add(0, row * size * 0.34, 0);
    }

    private static double scatter(double from, double to) {
        return ThreadLocalRandom.current().nextDouble(from, to);
    }

    /** Numbers are sized for the player who stands nearest, because for that one they hide the most. */
    private float legible(Location at) {
        double nearest = Double.MAX_VALUE;
        for (Member m : room.party)
            if (at.getWorld().equals(m.player.getWorld()))
                nearest = Math.min(nearest, m.player.getEyeLocation().distance(at));
        return (float) Pose.legible(nearest);
    }

    /** Animates a damage number: it pops, floats up and shrinks away. Returns true when it is gone. */
    private boolean float_(Popup popup) {
        int age = now - popup.born;
        // A sum waits for the next hit before it starts to leave.
        int rise = popup.sum == null ? 4 : 7;
        TextDisplay label = popup.label;
        if (age == 1) {
            label.setInterpolationDelay(0);
            label.setInterpolationDuration(3);
            label.setTransformationMatrix(new Matrix4f().translate(0, 0.35f, 0).scale(popup.size * 1.25f));
        } else if (age == rise) {
            label.setInterpolationDelay(0);
            label.setInterpolationDuration(10);
            label.setTransformationMatrix(new Matrix4f().translate(0, 1.1f, 0).scale(popup.size * 0.7f));
        } else if (age >= rise + 11) {
            label.remove();
            return true;
        }
        return false;
    }

    /** A small word to a player; the warning of a boss stays where it is instead. */
    private void hint(Member m, String message) {
        if (!room.threatened()) LegendsHud.whisper(m.player, message, 24);
    }

    private static String seconds(int ticks) {
        return String.format(Locale.ROOT, "%.1f", ticks / 20.0).replace('.', ',');
    }

    /**
     * The fight's numbers on screen ({@link LegendsHud}). Without the resource pack the skill pictures cannot be
     * drawn, so those players keep a bar at the top: energy as the bar, weapon, both skills, ultimate and combo.
     */
    private void hud(Member m) {
        LegendsHud.bars(m, room, now);
        if (m.player.hasResourcePack()) {
            if (m.hud != null) m.player.hideBossBar(m.hud);
            m.hud = null;
            if (room.battle != null && !room.watching(m)) LegendsHud.skills(m, room.battle, now);
            return;
        }
        WeaponSpec weapon = m.fighter.weapon();
        int streak = m.fighter.streak(now);
        String title = "<" + weapon.rarity().tag + ">⚔ " + weapon.name() + " <gray>poz. "
                + m.loadout.state(weapon.id()).level()
                + "   " + (Perk.HEAVY.open(m.weaponLevel()) ? "<gray>Shift+LPM mocny" : shut(Perk.HEAVY))
                + "   " + skill(m, Slot.SKILL1, "PPM")
                + "   " + skill(m, Slot.SKILL2, "Shift+PPM")
                + "   "
                + (!Perk.ULTIMATE.open(m.weaponLevel())
                        ? shut(Perk.ULTIMATE)
                        : m.chain.energy >= 100
                                ? "<light_purple><bold>F • ULTIMATE!</bold>"
                                : "<dark_purple>F " + m.chain.energy + "%")
                + (room.battle != null && room.battle.shield > 0 ? "   <aqua>osłona " + room.battle.shield : "")
                + (streak > 1 ? "   <yellow><bold>×" + streak : "");
        float energy = Math.clamp(m.fighter.energy() / (float) Fighter.ENERGY_MAX, 0, 1);
        if (m.hud == null) {
            m.hud = BossBar.bossBar(text(title), energy, BossBar.Color.BLUE, BossBar.Overlay.NOTCHED_10);
            m.player.showBossBar(m.hud);
        } else {
            m.hud.name(text(title));
            m.hud.progress(energy);
        }
    }

    /** A move of the bar at the top that the weapon has not learned yet. */
    private static String shut(Perk perk) {
        return "<dark_gray>" + perk.key + " 🔒" + perk.level;
    }

    private String skill(Member m, Slot slot, String key) {
        if (!Perk.open(slot, m.weaponLevel()))
            return Perk.of(slot).map(Fray::shut).orElse("");
        int left = m.fighter.cooldownLeft(slot, now);
        Move move = m.fighter.weapon().move(slot, 0);
        boolean affordable = m.fighter.energy() >= move.cost();
        return left > 0 ? "<gray>" + key + " " + seconds(left) + "s" : (affordable ? "<aqua>" : "<blue>") + key + " ✔";
    }

    /**
     * Starts the effect of an attack on the tick the attack starts: the weapon's wind-up, the swing and what
     * follows it, all on the tick plan of the move ({@link Beats}), so they cannot drift from the damage.
     */
    private void cast(Member m, Move move) {
        double size = switch (move.shape()) {
            case ARC, LINE, DASH -> move.range();
            case GUARD -> 3;
            case SHOT -> move.radius() * 1.5;
            default -> move.radius();
        };
        // Where the attack would land if it were released now: only for the picture, the real aim is taken on release.
        Location expected = aimSpot(m, move, foes());
        stage.cast(
                CombatData.attack(m.fighter.weapon(), move),
                Beats.of(move),
                ticking ? 0 : 1,
                expected,
                size,
                palette(m),
                m);
        hands.begin(m, m.fighter.weapon(), move, ticking ? 0 : 1);
    }

    /** A swing that reached nobody: only a weak trace where it ended, never a hit effect. */
    private void missed(Member m, Move move) {
        if (CombatData.motifs().own(m.fighter.weapon().id())) return;
        Location here = m.player.getLocation();
        stage.play(CombatData.effect("miss"), Beats.onHit(move), here, null, move.range(), palette(m), m);
    }

    /**
     * The picture of a hit, started on the very tick the damage is applied and only for attacks that connected.
     * The first enemy of an attack gets the weapon's whole hit effect, the others a smaller one.
     */
    private void struck(Member m, Foe foe, Move move, boolean critical, boolean first) {
        WeaponSpec weapon = m.fighter.weapon();
        VfxStage.Palette palette = palette(m);
        Location mark = foe.chest();
        mark.setDirection(m.player.getLocation().getDirection());
        Location ground = foe.feet();
        double size = Math.clamp(foe.height() / 2, 0.8, 2.2)
                * Pose.nearby(m.player.getEyeLocation().distance(mark));
        // Fast multi-hit attacks would stack the full effect several times on one enemy.
        if ((first || critical) && now - flashed.getOrDefault(m, -100) >= 4) {
            flashed.put(m, now);
            stage.play(CombatData.hit(weapon), Beats.onHit(move), mark, ground, size, palette, m);
        } else stage.play(CombatData.glance(weapon), mark, ground, size, palette, m);
        if (CombatData.onEnemy(move) != null && marks.putIfAbsent(new Mark(m, move, foe.state()), now) == null)
            stage.play(CombatData.onEnemy(move), mark, ground, size, palette, m);
        if (critical) stage.play(CombatData.effect("hit_crit"), mark, ground, size, palette, m);
    }

    /** Takes the fight's bar away when a player leaves. */
    void forget(Member m) {
        stage.forget(m);
        hands.drop(m);
        flashed.remove(m);
        if (m.hud != null) m.player.hideBossBar(m.hud);
        m.hud = null;
        LegendsHud.reset(m.player);
    }

    // ------------------------------------------------------------------ rewards

    /** Rolls a weapon for a boss kill, saves it at once and queues the reveal for the plaza. */
    void reward(Member m, int level) {
        double chance = (1 + Math.min(1, level / 50.0)) * (1 + m.satchel.weapons());
        WeaponSpec weapon = CombatData.armory().roll(ThreadLocalRandom.current(), chance - 1);
        grant(m, weapon, 60);
    }

    /** Gives a weapon: saved first, shown afterwards, so a disconnect during the show cannot lose it. */
    void grant(Member m, WeaponSpec weapon, int delay) {
        Loadout.Grant grant = m.loadout.grant(weapon);
        m.save();
        m.reveal = weapon;
        m.revealFresh = grant.fresh();
        m.revealAt = now + delay;
        if (!grant.fresh())
            m.tell("<gray>Duplikat • " + weapon.name() + " +" + Loadout.DUPLICATE_XP + " doświadczenia"
                    + (grant.levelAfter() > grant.levelBefore() ? " • <gold>poziom " + grant.levelAfter() : ""));
        if (grant.levelAfter() > grant.levelBefore()) {
            if (weapon == m.weapon()) m.equip();
            grown(m, weapon, grant.levelBefore());
        }
    }

    static Vec vec(Location at) {
        return new Vec(at.getX(), at.getY(), at.getZ());
    }

    static Vec vec(Vector v) {
        return new Vec(v.getX(), v.getY(), v.getZ());
    }
}
