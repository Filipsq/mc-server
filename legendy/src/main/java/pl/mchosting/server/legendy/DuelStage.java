package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Fray.vec;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.util.Vector;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.DuelFight.Blow;
import pl.mchosting.server.legendy.DuelFight.Fall;
import pl.mchosting.server.legendy.DuelFight.Mark;
import pl.mchosting.server.legendy.DuelFight.Part;
import pl.mchosting.server.legendy.DuelFight.Prey;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.combat.Targeting;
import pl.mchosting.server.legendy.rig.Rig;
import pl.mchosting.server.legendy.rig.Stance;

/**
 * A fight in a {@link Lair} as the party lives through it. The {@link DuelFight} says what happens, a {@link DuelMotion}
 * and a {@link DuelBody} move the boss and {@link DuelProps} put the rest on the floor; this class lets the blows count
 * and tells the weapons which part of him they reach. What is heard and what flies about is up to each boss.
 *
 * @param <A> what the boss can do
 */
abstract class DuelStage<
                A extends Enum<A> & DuelFight.Step,
                F extends DuelFight<A>,
                M extends DuelMotion<A>,
                P extends DuelProps>
        implements Duel {
    /** Ticks between two poses, and how long the client blends into one: a little longer, which hides a late packet. */
    static final int EVERY = 2;

    private static final int BLEND = 3;
    /** Both players of a party share their health: what hits everybody at once takes this much from each of them. */
    private static final double SHARED = .65;
    /** How fast a blow throws somebody, and how fast he makes room for himself: gently, and when he comes down on them. */
    private static final double THROW = .85, NUDGE = .24, SHOVE = .7;

    final Expedition room;
    final World world;
    final Location middle;
    final F fight;
    final M motion;
    final DuelBody body;
    final P props;
    private final ItemDisplay mark;
    private final List<Piece> pieces = new ArrayList<>();

    int clock;
    private int allowed;
    A act;
    /** Ticks since he died. */
    int dead;

    /** The hour of the day here, and the one everybody sees now. */
    final long day;

    private long hour;

    /** A part of his body: a cylinder round the head or a hand. */
    final class Piece implements Limb {
        final Part part;
        final double radius, height;
        private final ItemDisplay stand;
        private Location feet;

        Piece(Part part, double radius, double height) {
            this.part = part;
            this.radius = radius;
            this.height = height;
            stand = stand(middle);
            feet = middle.clone();
        }

        /** Looks where it is by now. */
        private void follow() {
            Vector3f at = spot(part);
            // What lies on the floor stands on it.
            double y = at.y - height / 2;
            feet = middle.clone().add(at.x, y < 1.2 ? 0 : y, at.z);
            if (stand.getLocation().distanceSquared(feet) > .04) stand.teleport(feet);
        }

        private Targeting.Body shape() {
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

    DuelStage(Expedition room, F fight, Rig rig, M motion, DuelBody.Look look, P props) {
        this.room = room;
        middle = room.center();
        world = middle.getWorld();
        this.fight = fight;
        this.motion = motion;
        this.props = props;
        act = fight.act();
        day = hour = Wilds.time(room.battle.zone);
        body = new DuelBody(rig, look, middle, motion.tick(), motion);
        Battle battle = room.battle;
        if (battle.awakened) body.rage();
        mark = stand(middle);
        battle.held = battle.enemy;
    }

    /** What weapons can reach of him: a cylinder round the head and one round each hand. */
    final void parts(double head, double tall, double hand, double thick) {
        whole(head, tall);
        pieces.add(new Piece(Part.RIGHT, hand, thick));
        pieces.add(new Piece(Part.LEFT, hand, thick));
        pieces.forEach(Piece::follow);
    }

    /** For somebody who is no larger than that: one cylinder round all of him, which counts as his head. */
    final void whole(double radius, double height) {
        pieces.add(new Piece(Part.HEAD, radius, height));
        pieces.forEach(Piece::follow);
    }

    /** Nothing to be seen: a place that others can look at. */
    private static ItemDisplay stand(Location at) {
        return at.getWorld().spawn(at, ItemDisplay.class, e -> {
            e.setPersistent(false);
            e.setTeleportDuration(0);
        });
    }

    // ---------------------------------------------------------------- what each boss says for himself

    /** The middle of a part, in blocks from the middle of the arena. */
    abstract Vector3f spot(Part part);

    /** Where he is solid: whoever stands there is pushed out. */
    abstract List<DuelBody.Solid> solids();

    /** One act is over: nothing of it stays. */
    abstract void ends(A before);

    abstract void begins();

    /** The sounds, the dust and the weather of the tick, each at the moment the body gets there. */
    abstract void cues();

    /** Whether something comes down so fast that the client has to follow it every tick. */
    abstract boolean quick();

    /** What is drawn after he has moved, for whatever comes out of his mouth or his hands. */
    void moved() {}

    /** Whether nothing of him is there now, so that no blow can glance off him either. */
    boolean gone() {
        return false;
    }

    /** A part of him was hit; its bones flash by themselves. */
    void bruised(Part part) {}

    /** Things his strength hangs on, which can be hit now. */
    abstract List<Limb> things();

    /** One of them is hit. */
    abstract void struck(Limb thing, double share);

    /** A blow glances off something hard of his. */
    abstract void glances(Location spot);

    /** Frost holds him. */
    abstract void frozen();

    /** The sound of somebody who is hurt. */
    abstract Sound hurt();

    /** The colour of the bar during an act that is not a common blow, or null. */
    abstract BarColor color();

    /** He has just been beaten. */
    abstract void dies();

    /** A tick after that; {@link #dead} says which. */
    abstract void dying();

    // ---------------------------------------------------------------- the clock

    @Override
    public final void frame() {
        Battle battle = room.battle;
        // Frost holds him in his blows, but nothing stops a feat that has begun.
        if (battle.freeze > 0 && battle.enemy > 0 && !fight.steady()) {
            frozen();
            return;
        }
        allowed = Math.min(allowed + 5, 10);
    }

    @Override
    public final void tick() {
        Battle battle = room.battle;
        if (allowed == 0 || battle == null) return;
        allowed--;
        clock++;
        props.settle();
        if (battle.enemy <= 0) falls(battle);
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
        moved();
        heed();
    }

    private void fights(Battle battle) {
        List<Prey> party = new ArrayList<>();
        for (Member m : room.party) {
            Vector at = m.player.getLocation().subtract(middle).toVector();
            party.add(new Prey(at.getX(), at.getY(), at.getZ(), m.fallen == null));
        }
        List<Blow> blows = fight.tick(party, (double) battle.enemy / battle.maxEnemy());
        if (fight.act() != act) {
            A before = act;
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
    }

    private void falls(Battle battle) {
        if (!motion.dying()) {
            motion.die();
            battle.held = 0;
            props.clear();
            body.shed(body.plated());
            for (Part part : Part.values()) body.open(part, false);
            dies();
        }
        props.fade();
        dead++;
        dying();
    }

    /** Whether a blow in tick {@code blow} is just coming down in tick {@code t}. */
    static boolean near(int t, int blow) {
        return t >= blow - 6 && t <= blow + 2;
    }

    private void land(Battle battle, Blow blow) {
        Member m = room.party.get(blow.who());
        // Whoever has just been helped up is left alone for a moment; no roll lasts that long.
        if (m.chain.evade > room.frame + 2) return;
        if (blow.dodge() && room.frame <= m.chain.evade) {
            // Several blows may miss him in one roll.
            if (m.chain.perfect != m.chain.evade) room.flawless(m);
            m.chain.perfect = m.chain.evade;
            return;
        }
        boolean shared = !blow.dodge() && room.party.size() > 1;
        int hurts = shared ? (int) Math.ceil(blow.damage() * SHARED) : blow.damage();
        m.damage(battle, hurts, room.frame, room.party.size());
        m.player.playHurtAnimation(0);
        m.player.playSound(m.player, hurt(), 1, .8f);
        if (blow.pushX() != 0 || blow.pushZ() != 0 || blow.lift() != 0)
            m.player.setVelocity(new Vector(blow.pushX() * THROW, blow.lift(), blow.pushZ() * THROW));
    }

    // ---------------------------------------------------------------- what weapons reach

    @Override
    public final List<Limb> limbs() {
        List<Limb> open = new ArrayList<>();
        for (Piece piece : pieces) if (piece.share() > 0) open.add(piece);
        open.addAll(things());
        return open;
    }

    @Override
    public final int struck(Limb limb, int amount) {
        for (Piece piece : pieces) {
            if (piece != limb) continue;
            motion.hurt();
            body.flash(piece.part);
            bruised(piece.part);
            return Math.max(1, (int) Math.round(amount * piece.share()));
        }
        struck(limb, (double) amount / room.battle.maxEnemy());
        return 0;
    }

    @Override
    public final boolean wards(Location from, Location to, double radius) {
        if (gone()) return false;
        for (Piece piece : pieces) {
            if (piece.share() > 0
                    || Targeting.sweep(vec(from), vec(to), radius, List.of(piece.shape()))
                            .isEmpty()) continue;
            Location spot = piece.feet().add(0, piece.height / 2, 0);
            Vector out = from.toVector().subtract(spot.toVector());
            if (out.lengthSquared() > .01) spot.add(out.normalize().multiply(piece.radius));
            glances(spot);
            world.spawnParticle(Particle.CRIT, spot, 8, .15, .15, .15, .3);
            world.playSound(spot, Sound.ITEM_SHIELD_BLOCK, .8f, 1.5f);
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
                .min(Comparator.comparingDouble(near::distanceSquared))
                .orElseGet(this::face);
        if (mark.getLocation().distanceSquared(goal) > .04) mark.teleport(goal);
    }

    /** The place under his head. */
    final Location face() {
        return pieces.getFirst().feet();
    }

    @Override
    public final Entity mark() {
        return mark;
    }

    @Override
    public final int blow() {
        if (fight.immune() && limbs().isEmpty()) return fight.length() - fight.at();
        int next = Integer.MAX_VALUE;
        for (Mark blow : fight.marks) next = Math.min(next, blow.hit() - fight.now());
        for (Fall fall : fight.falls) next = Math.min(next, fall.hit() - fight.now());
        return next == Integer.MAX_VALUE ? -1 : Math.max(0, next);
    }

    @Override
    public final boolean threatens(double x, double z) {
        return fight.threatens(x, z);
    }

    @Override
    public final boolean leaping() {
        return fight.leaping();
    }

    /** What is down on the floor of him pushes away whoever is where it is. */
    private void makeRoom() {
        List<DuelBody.Solid> solids = solids();
        for (Member m : room.party) {
            Location at = m.player.getLocation();
            if (m.fallen != null || at.getY() > middle.getY() + 2.5) continue;
            double x = at.getX() - middle.getX(), z = at.getZ() - middle.getZ();
            Vector3f out = null;
            for (DuelBody.Solid solid : solids) {
                Vector3f way = solid.wayOut(x, z);
                if (way == null) continue;
                // Between two of them the way is away from him, or each would push into the other.
                double fromX = x - motion.x, fromZ = z - motion.home - motion.z;
                double far = Math.max(1, Math.hypot(fromX, fromZ));
                out = out == null ? way : out.add(way).add((float) (fromX / far), 0, (float) (fromZ / far));
            }
            // Somebody who only leans on him is left alone, or the view would tremble.
            if (out == null || out.length() < .15) continue;
            double fast = Math.clamp(out.length() * .5, NUDGE, SHOVE);
            out = fight.lair.along(x, z, out, motion.x, motion.home + motion.z).normalize((float) fast);
            m.player.setVelocity(new Vector(out.x, m.player.getVelocity().getY(), out.z));
        }
    }

    // ---------------------------------------------------------------- what is seen and heard

    final void noise(double x, double y, double z, Sound sound, double volume, double pitch) {
        world.playSound(props.at(x, y, z), sound, (float) volume, (float) pitch);
    }

    final void head(Sound sound, double volume, double pitch) {
        world.playSound(face(), sound, (float) volume, (float) pitch);
    }

    /** The sun moves on or back to an hour, by no more than {@code fast} of its ticks. */
    final void turns(long to, long fast) {
        if (hour == to) return;
        hour = hour < to ? Math.min(to, hour + fast) : Math.max(to, hour - fast);
        for (Member m : room.party) m.player.setPlayerTime(hour, false);
    }

    @Override
    public final boolean over() {
        return motion.gone();
    }

    @Override
    public final void tell(BossBar gauge) {
        Battle battle = room.battle;
        String hint = motion.dying() ? null : fight.hint();
        double time = motion.dying() ? -1 : fight.clock();
        gauge.setTitle(
                hint != null
                        ? hint
                        : (battle.awakened ? "II • " + Hazard.FORMS[battle.zone] : battle.name()) + "  HP "
                                + Math.max(0, battle.enemy) + " / " + battle.maxEnemy());
        gauge.setProgress(time >= 0 ? time : Math.clamp((double) battle.enemy / battle.maxEnemy(), 0, 1));
        BarColor color = color();
        gauge.setColor(color == null ? BarColor.RED : color);
    }

    @Override
    public void remove() {
        if (room.battle != null) room.battle.held = 0;
        turns(day, Long.MAX_VALUE / 2);
        body.remove();
        props.remove();
        mark.remove();
        for (Piece piece : pieces) piece.stand.remove();
    }
}
