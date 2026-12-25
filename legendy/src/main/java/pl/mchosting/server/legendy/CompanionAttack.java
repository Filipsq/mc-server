package pl.mchosting.server.legendy;

import java.util.HashSet;
import java.util.Set;
import org.bukkit.Location;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.util.Vector;
import org.joml.Matrix4f;
import pl.mchosting.server.legendy.act.Act;
import pl.mchosting.server.legendy.act.Shot;
import pl.mchosting.server.legendy.act.Size;
import pl.mchosting.server.legendy.act.Track.Channel;
import pl.mchosting.server.legendy.combat.Targeting;
import pl.mchosting.server.legendy.combat.Vec;
import pl.mchosting.server.legendy.vfx.Easing;

/**
 * One cast of a companion's attack, run on the combat clock: it moves the body, throws what the attack throws and lets
 * the blows land. What happens and when is written in its {@link Act}. It moves the displays of the companion that
 * follows the player, also in the lobby, where the attack is only a show.
 */
final class CompanionAttack implements VfxStage.Performer {
    /** What is seen of a blow begins this long before it lands, so from then on the attack is about that enemy. */
    private static final int LEAD = 2;
    /** Most degrees the companion turns in a tick when it goes on to another enemy. */
    private static final float TURN = 40;
    /** Ticks in which a plain blow has not left its place yet. */
    private static final int FRESH = 2;
    /** Blocks a tick at which its legs run as fast as they can. */
    private static final double SPRINT = .4;
    /** Ticks in which it begins to keep out of its player's view and, on its way home, stops to. */
    private static final double YIELD = 6;
    /** Degrees it goes round its enemy in a tick at most when its player does. */
    private static final double ROUND = 12;
    /** How fast it notices that its place has moved, and how far away that is nobody goes back to in one leap. */
    private static final double HOMING = .3, AWAY = 14;

    /** Something it has thrown, on its way. */
    private final class Flying implements VfxStage.Rider {
        final Shot shot;
        final int hit;
        final Vec out;

        Flying(Shot shot) {
            this.shot = shot;
            hit = blow(shot.end());
            out = end(shot.from(), shot.pos(), hit);
        }

        private Vec at(double tick) {
            return shot.at(shot.done(tick), out, end(shot.to(), shot.aim(), hit), Vec.ofYaw(yaw + 90));
        }

        @Override
        public Location at() {
            Vec now = at(age), ahead = at(age + .5).sub(at(age - .5));
            Location at = place(now);
            if (ahead.length() > 1e-4) at.setDirection(new Vector(ahead.x(), ahead.y(), ahead.z()));
            return at;
        }

        /** Where a rope to it begins: the spot it left, on the companion as it stands by now. */
        @Override
        public Location hand() {
            return place(end(Shot.Place.BODY, shot.from() == Shot.Place.BODY ? shot.pos() : shot.aim(), hit));
        }

        @Override
        public boolean alive() {
            return !over && age < shot.end();
        }

        @Override
        public boolean recalled() {
            return false;
        }
    }

    private final Expedition room;
    private final Expedition.Member owner;
    private final ItemDisplay model;
    private final Expedition.Walk walk;
    private final Battle battle;
    private final int scene, stars, damage;
    private final Act act;
    /** Its full size; {@link #grown} is the share of it that is shown by now, {@link #usual} the one beside its player. */
    private final Size full;

    private final double usual, most;
    private double grown;
    /** Its size as it is shown by now. */
    private Size size;

    private final boolean flies;
    private final int hero;
    private final CompanionStyle style;
    /** On which side of the line from its player to the enemy it stays, and how far round the enemy it strikes. */
    private final int flank;

    private double round = Double.NaN;
    private final CompanionPose pose;
    private final VfxStage.Palette palette;
    private final Location home;
    /** Its feet at home, and where its player stood then. */
    private final Vec rest, side;
    /** The enemy of every blow, chosen when the attack gets to it. */
    private final Fray.Focus[] enemies;

    private final Set<Object> struck = new HashSet<>();
    private Vec feet;
    /** Where it is on its way, without the moves of the attack itself. */
    private Vec spot;
    /** The place beside its player it goes back to. */
    private Vec returns;

    private float yaw;
    private int age;
    private boolean over;
    /** Whether it is a plain blow ({@link Strikes}), and whether its companion is wanted for something bigger by now. */
    private final boolean plain;

    private boolean hurried;

    /**
     * @param outcome what the ability did, for those that do something else each time
     * @param damage of the whole attack, before what the stars add; 0 for a show
     */
    CompanionAttack(
            Expedition room,
            Expedition.Member owner,
            ItemDisplay model,
            Expedition.Walk walk,
            int hero,
            int outcome,
            int damage) {
        this(
                room,
                owner,
                model,
                walk,
                hero,
                CombatData.acts().of(hero, owner.roster.stars[hero], outcome),
                room.fray.focus(
                        owner,
                        room.middle(model),
                        CombatData.acts().range(hero, owner.roster.stars[hero]),
                        1.35
                                + CombatData.acts()
                                                .of(hero, owner.roster.stars[hero], outcome)
                                                .radius()
                                        * .55),
                damage,
                false);
    }

    /** A plain blow at {@code enemy}: only the moves, what it does is counted by whoever calls for it. */
    static CompanionAttack plain(
            Expedition room,
            Expedition.Member owner,
            ItemDisplay model,
            Expedition.Walk walk,
            int hero,
            Act strike,
            Fray.Focus enemy) {
        return new CompanionAttack(room, owner, model, walk, hero, strike, enemy, 0, true);
    }

    private CompanionAttack(
            Expedition room,
            Expedition.Member owner,
            ItemDisplay model,
            Expedition.Walk walk,
            int hero,
            Act act,
            Fray.Focus enemy,
            int damage,
            boolean plain) {
        this.act = act;
        this.plain = plain;
        this.room = room;
        this.owner = owner;
        this.model = model;
        this.walk = walk;
        battle = room.battle;
        scene = room.scene;
        stars = owner.roster.stars[hero];
        this.damage = (int) Math.round(damage * (1 + .04 * stars));
        full = Size.of(hero, stars);
        most = owner.settings.bulk().share;
        usual = grown = CompanionScale.of(hero, stars, battle != null, most);
        size = full.times(grown);
        flies = CompanionOrbit.flies(hero);
        this.hero = hero;
        style = CompanionStyle.of(hero);
        float scale = walk == null ? 1.3f + .18f * stars : CompanionGait.size(hero, stars);
        pose = new CompanionPose(walk == null ? null : walk.rig, full, scale, act);
        if (walk != null) pose.alive(walk.seconds(), walk.strides(), walk.motion);
        palette = Fray.palette(hero, act);
        home = room.middle(model);
        if (walk != null) walk.roam(model);
        rest = new Vec(home.getX(), home.getY() + size.foot(), home.getZ());
        side = vec(owner.player.getLocation());
        feet = spot = returns = rest;
        enemies = new Fray.Focus[act.hits().size()];
        enemies[0] = enemy;
        Vec line = enemies[0].ground().sub(side).flat();
        flank = line.length() > .3 && rest.sub(side).dot(line.unit().turn(90)) < 0 ? -1 : 1;
        yaw = home.getYaw() - 180;
        if (!plain) yaw = towards(rest, enemies[0].ground());
        duration(1);
        if (!plain) room.fray.stage.perform(act.show(), this, palette, owner);
        sounds();
    }

    /**
     * One tick on; false when the companion is back with its player. When the last enemy falls meanwhile, often to this
     * very attack, it still ends as it should: its other blows hurt nobody. Whether the model is valid does not matter:
     * right after the way to another room it is not, for as long as the server still loads the place it stands in.
     */
    boolean tick() {
        if (owner.fallen != null
                || !owner.player.isOnline()
                || !room.party.contains(owner)
                || room.battle != battle
                || room.scene != scene) {
            cancel();
            return finish(home);
        }
        age += hurried && age + 1 < act.end() ? 2 : 1;
        if (!plain) grow();
        homing();
        int hit = act.hitAt(age, 0);
        enemy(hit);
        for (Fray.Focus enemy : enemies) if (enemy != null) enemy.follow();
        // Its enemy fell to someone else: the blow goes to another one close by, while there is time to turn there.
        if (act.hits().get(hit).tick() - age > LEAD) enemies[hit].pass();
        if (age >= act.end()) {
            over = true;
            // Beside its player it is as small as before.
            size = full.times(usual);
            return finish(entity(back()));
        }
        move();
        for (Shot shot : act.shots())
            if (shot.start() == age) room.fray.stage.hurl(act.flights(), shot.lane(), new Flying(shot), palette, owner);
        for (Act.Beam beam : act.beams()) if (beam.layer().start() == age) shine(beam);
        sounds();
        for (int i = 0; i < enemies.length; i++) if (!plain && act.hits().get(i).tick() == age) land(i);
        return true;
    }

    /** Far from the eyes of everybody in the party it shows its full size, close to them it is as small as usual. */
    private void grow() {
        double away = Double.MAX_VALUE;
        for (Expedition.Member m : room.party)
            away = Math.min(away, vec(m.player.getLocation()).sub(feet).flat().length());
        grown = CompanionScale.attacking(grown, usual, most, away - full.width() / 2);
        size = full.times(grown);
    }

    /** Whose companion it is. */
    Expedition.Member owner() {
        return owner;
    }

    /** How big it is by now. */
    Size size() {
        return size;
    }

    /** Whether it is only a plain blow, which makes way for the ability of its companion. */
    boolean plain() {
        return plain;
    }

    /** Whether it goes to the enemy for it. */
    boolean runs() {
        return act.charges();
    }

    /** Ticks after its beginning at which the first blow lands, or what it throws leaves its hand. */
    int lands() {
        return act.hits().getFirst().tick();
    }

    /** The enemy it is about. */
    Fray.Focus enemy() {
        return enemies[0];
    }

    /** Where what it throws comes from. */
    Location muzzle() {
        return at().add(0, size.height() * .6, 0);
    }

    /**
     * The spot of the enemy it strikes, looking the way of the blow.
     *
     * @param side 0 for its middle, 1 for the side the companion is on
     */
    Location mark(double side) {
        Fray.Focus enemy = enemies[0];
        Vec way = enemy.ground().sub(feet).flat();
        Vec out = way.length() < .3 ? Vec.ofYaw(yaw) : way.unit();
        Location mark = place(enemy.ground().add(new Vec(0, enemy.middle(), 0)).sub(out.mul(side * enemy.radius())));
        return mark.setDirection(new Vector(out.x(), 0, out.z()));
    }

    /** Whether it is still in its place, so that something else can begin from there. */
    boolean fresh() {
        return age <= FRESH;
    }

    /** Its companion is wanted: it gets it over with in half of the time. */
    void hurry() {
        hurried = true;
    }

    /** Stops it at once: what it shows goes, and so does what it has thrown. */
    void cancel() {
        over = true;
        room.fray.stage.quit(this);
    }

    // ------------------------------------------------------------------ where things are

    @Override
    public Location at() {
        return place(feet);
    }

    @Override
    public Location target(int hit) {
        return place(about(hit).ground());
    }

    @Override
    public double grown() {
        return grown;
    }

    @Override
    public Targeting.Body body(int hit) {
        return about(hit).body();
    }

    /** The enemy of a blow, or for 0 the one the attack is about by now. */
    private Fray.Focus about(int hit) {
        return enemy(hit > 0 ? Math.min(hit, enemies.length - 1) : act.hitAt(age, LEAD));
    }

    /** The blow something that arrives at a tick belongs to: the one that lands next to that moment. */
    private int blow(int tick) {
        int nearest = 0;
        for (int i = 1; i < enemies.length; i++)
            if (Math.abs(act.hits().get(i).tick() - tick)
                    < Math.abs(act.hits().get(nearest).tick() - tick)) nearest = i;
        return nearest;
    }

    private Fray.Focus enemy(int hit) {
        if (enemies[hit] != null) return enemies[hit];
        Fray.Focus last = enemy(hit - 1);
        Object had = last.enemy();
        if (had != null) struck.add(had);
        return enemies[hit] = act.hits().get(hit).next() ? room.fray.next(last, struck) : last;
    }

    /** One end of a throw or a beam in the world, as the companion and its enemy stand now. */
    private Vec end(Shot.Place place, double[] offset, int hit) {
        Vec forward = Vec.ofYaw(yaw), right = Vec.ofYaw(yaw + 90);
        if (place == Shot.Place.BODY) {
            double high = Double.isNaN(offset[1]) ? .5 : offset[1], h = size.height();
            return feet.add(right.mul(offset[0] * h))
                    .add(new Vec(0, high * h, 0))
                    .add(forward.mul(offset[2] * h));
        }
        Fray.Focus enemy = enemy(hit);
        double high = Double.isNaN(offset[1]) ? enemy.middle() : offset[1], r = act.radius();
        return enemy.ground()
                .add(right.mul(offset[0] * r))
                .add(new Vec(0, high, 0))
                .add(forward.mul(offset[2] * r));
    }

    /** Where it stands to strike a blow: just before the enemy, on its way there; a flyer in front of its chest. */
    private Vec stand(int hit) {
        Fray.Focus enemy = enemy(hit);
        double gap = enemy.radius() + Math.min(.9, .35 * size.height() + .25);
        double high = flies ? Math.max(0, enemy.middle() - size.height() / 2) : 0;
        // From the flank: in front of the enemy it would be in the way of its player's eyes.
        Vec eyes = vec(owner.player.getLocation());
        return enemy.ground()
                .add(CompanionFlank.direction(eyes, enemy.ground(), flank, round)
                        .mul(gap))
                .add(new Vec(0, high, 0));
    }

    /** Goes round the enemy of a blow, when its player does or when it comes from another one. */
    private void circle(int hit) {
        Fray.Focus enemy = enemy(hit);
        Vec from = hit > 0 && enemy(hit - 1) != enemy ? enemy(hit - 1).ground() : rest;
        Vec eyes = vec(owner.player.getLocation());
        double wanted = CompanionFlank.angle(eyes, enemy.ground(), from, flank, style.flank);
        round = Double.isNaN(round) ? wanted : round + Math.clamp(wanted - round, -ROUND, ROUND);
    }

    /** The place beside its player it goes back to; before it struck that is where it came from. */
    private Vec back() {
        return act.charges() && age > act.hits().getFirst().tick() ? returns : rest;
    }

    /** Keeps an eye on that place: the player may walk on and turn round while it is away. */
    private void homing() {
        if (!act.charges() || age <= act.hits().getFirst().tick()) return;
        Vec place = room.post(owner, hero);
        // On the square, where the attack is a show, the others wait where they are.
        if (place == null)
            place = rest.add(vec(owner.player.getLocation()).sub(side).flat());
        if (place.sub(rest).flat().length() > AWAY) place = rest;
        returns = returns.add(place.sub(returns).mul(HOMING));
    }

    private void move() {
        double way = act.body().at(Channel.WAY, age);
        int hit = act.hitAt(age, 0);
        // Between two blows it goes from one enemy to the other; the first one it reaches with its way from home.
        int next = age > act.hits().get(hit).tick() ? Math.min(hit + 1, enemies.length - 1) : hit;
        circle(next);
        Vec stand = stand(next);
        Vec looking = enemy(next).ground();
        if (next > hit && enemy(next) != enemy(hit)) {
            int since = act.hits().get(hit).tick();
            double t = (age - since) / (double) (act.hits().get(next).tick() - since);
            Vec last = stand(hit);
            stand = last.add(stand.sub(last).mul(Easing.SMOOTH.at(t)));
        }
        yaw = Facing.turn(
                yaw, towards(act.charges() ? spot : next > 0 && enemy(next) != enemy(0) ? stand : rest, looking), TURN);
        double unit = size.unit(), high = act.body().at(Channel.UP, age) * unit;
        int homeward = act.body().homeward();
        if (homeward >= 0 && age > homeward) {
            double t = (age - homeward) / (double) (act.end() - homeward);
            high += Math.min(1.1, stand.sub(rest).length() * .12) * 4 * t * (1 - t);
        }
        Vec base = back();
        Vec ground = base.add(stand.sub(base).mul(way));
        if (act.charges()) ground = ground.add(CompanionFlank.bow(base, stand, flank, way));
        spot = ground;
        Vec now = ground.add(Vec.ofYaw(yaw).mul(act.body().at(Channel.FWD, age) * unit))
                .add(Vec.ofYaw(yaw + 90).mul(act.body().at(Channel.SIDE, age) * unit))
                .add(new Vec(0, high, 0));
        now = now.add(aside(now, looking, stand));
        double speed = now.sub(feet).flat().length();
        feet = now;
        show(flies || high > .15 ? 0 : Math.min(1, speed / SPRINT));
    }

    /** The step to the side, on which its own place is, that keeps it from hiding the enemy from its player. */
    private Vec aside(Vec now, Vec enemy, Vec stand) {
        Vec eyes = vec(owner.player.getLocation()), way = enemy.sub(eyes).flat();
        if (way.length() < 1) return new Vec(0, 0, 0);
        Vec line = way.unit(), beside = line.turn(90), from = now.sub(eyes);
        double along = from.dot(line);
        double step = CompanionOrbit.aside(
                along, stand.sub(eyes).dot(line) - along, from.dot(beside) * flank, from.y(), size.width());
        return beside.mul(flank * step * Math.min(1, Math.min(age, act.end() - age) / YIELD));
    }

    /** The way from one spot to another as a yaw; the one it has already when they are too close to tell. */
    private float towards(Vec from, Vec to) {
        Vec way = to.sub(from).flat();
        return way.length() < .3 ? yaw : Facing.yaw(way.x(), way.z());
    }

    // ------------------------------------------------------------------ what happens

    private void land(int hit) {
        Fray.Focus enemy = enemy(hit);
        Location at = place(enemy.ground().add(new Vec(0, Math.min(enemy.middle(), 1), 0)));
        room.fray.companionBlow(owner, this, act, at, act.damage(damage, hit), at(), palette);
    }

    private void shine(Act.Beam beam) {
        double[] pos = beam.pos();
        Vec from = feet.add(Vec.ofYaw(yaw + 90).mul(pos[0]))
                .add(new Vec(0, pos[1], 0))
                .add(Vec.ofYaw(yaw).mul(pos[2]));
        Vec to = end(Shot.Place.TARGET, beam.aim(), act.hitAt(age, LEAD));
        room.fray.stage.stretch(beam.layer(), place(from), place(to), palette, owner);
    }

    private void sounds() {
        for (Act.Note note : act.notes())
            if (note.tick() == age)
                room.fray.sfx.companion(owner, note, (note.far() ? target(0) : at()).add(0, size.height() / 2, 0));
    }

    private boolean finish(Location to) {
        duration(5);
        if (walk != null) {
            walk.resume(pose.seconds(), pose.strides(), pose.walking());
            walk.stand(model, to);
        } else model.teleport(to);
        room.heroPose(model, stars, false);
        return false;
    }

    // ------------------------------------------------------------------ displays

    private void show(double stride) {
        Matrix4f body = pose.body(age, stride).scaleLocal((float) grown);
        if (walk == null) {
            model.teleport(entity(feet));
            transform(model, body);
            return;
        }
        walk.stand(model, entity(feet));
        transform(model, walk.raised(body));
        for (int i = 0; i < walk.legs.length; i++)
            transform(walk.legs[i], walk.raised(pose.part(i).scaleLocal((float) grown)));
    }

    /** Where its middle is when its feet are at {@code feet}. Its models look the other way round. */
    private Location entity(Vec feet) {
        return new Location(room.world, feet.x(), feet.y() - size.foot(), feet.z(), Facing.wrap(yaw + 180), 0);
    }

    private static void transform(ItemDisplay display, Matrix4f matrix) {
        display.setInterpolationDelay(0);
        display.setInterpolationDuration(1);
        display.setTransformationMatrix(matrix);
    }

    private void duration(int ticks) {
        model.setTeleportDuration(ticks);
        if (walk != null) for (ItemDisplay part : walk.legs) part.setTeleportDuration(ticks);
    }

    private Location place(Vec at) {
        return new Location(room.world, at.x(), at.y(), at.z(), yaw, 0);
    }

    private static Vec vec(Location at) {
        return new Vec(at.getX(), at.getY(), at.getZ());
    }
}
