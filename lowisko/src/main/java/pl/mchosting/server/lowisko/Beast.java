package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.random.RandomGenerator;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/**
 * One big fish of the sea. It always exists as numbers and roams its waters; only near players it also has a
 * {@link GiantBody}: a dark shadow on the water, and its back when that comes out of it. A float beside it makes it turn and come,
 * and then the fight goes in rounds: on the bar the angler tires it out while it tows the boat, after every won round it leaps out
 * of the water, and only then one sees it in its colours. In the end it comes to the boat for a word and a picture, see
 * {@link Finale}, and swims away.
 */
final class Beast {

    enum State {
        ROAMS,
        /** Shows its back, or leaps without anybody having called it. */
        SHOWS,
        COMES,
        BITES,
        FIGHTS,
        LEAPS,
        POSES,
        LEAVES
    }

    /** How high the water stands. */
    static final double SURFACE = Sea.LEVEL + 0.9;

    /** Its shadow is moved only so often, also when it leaps. */
    private static final int SLOW = 4;

    /** Its back is there when the highest fin is not deeper than this, and gone again when it is below that. */
    private static final double COMES_OUT = 0.1;

    private static final double GOES_DOWN = 0.3;

    /** The part of the way down that it makes in a tick when a boat comes over it. */
    private static final double DIVES = 0.25;

    /** How far it turns at once when nothing is free ahead, only the next 12 blocks, or 24. */
    private static final double[] TURNS = {0.25, 0.16, 0.07};

    /** The leaps it tries, one after another. */
    private static final double[] LEAPS = {1.05, 0.6, 0.25, -1.05, -0.6};

    /** How far below the water the hook hangs in its mouth. */
    private static final double HOOK = 1.2;

    /** Ticks to click after it took the hook: it is a big moment, nobody may miss it by a blink. */
    static final int BITE = 50;

    /** So much higher than the others is its last leap. */
    private static final double HIGHEST = 1.35;

    /** When it speaks: how far its nose points up, how high that is over the water, and how far from the eyes of the angler. */
    private static final double HEAD = 0.55;

    private static final double EYES = 2.4;

    /** Its nose comes so far over the eyes of an angler who sits high, on a ship with walls. */
    private static final double OVER = 0.5;

    private static final double NEAR = 3.6;

    /** It does not look straight at the angler then, so that one sees more of it than its mouth. */
    private static final double ASIDE = 0.5;

    /** Its words hang so far before its nose. */
    private static final double BEFORE = 0.7;

    /** The longest that leaves with a little leap. */
    private static final double LITTLE = 9;

    /** Ticks after a fight in which it does not bite. */
    private static final int TIRED = 20 * 100;

    /** The longest line in blocks. */
    private static final double LINE = 26;

    /** Blocks it can be seen from. */
    static final double SEEN = 112;

    /** Blocks from which somebody under the water sees more than its shadow. */
    private static final double CLEAR = 56;

    private final Giants giants;
    final Giant giant;
    private final GiantRig rig;
    private final RandomGenerator random;
    private final Swim swim;
    private final Clearance clearance;
    private final World world;
    private final List<Duel> duels = new ArrayList<>();
    private final BossBar bar;

    /** Everybody who has won a round of this fight, also those whose line is gone. */
    private final Set<UUID> helpers = new HashSet<>();

    /** Those who were on the line when it was tired out and have not seen yet what they got. */
    private final List<Player> crowd = new ArrayList<>();

    private State state = State.ROAMS;

    /** It has no strength left: the leap that comes is its last one. */
    private boolean beaten;

    private Finale finale;
    private Speech speech;

    /** How far over the eyes of the first of the anglers its words begin, see {@link Speech#over}. */
    private double over;

    /** Its shadow on the water; there as long as somebody is near. */
    private GiantBody shade;

    /** The fish itself: for everybody when something of it is out of the water, else only for those who are in there with it. */
    private GiantBody body;

    private boolean bare;

    /** It swims where it is night. */
    private boolean night;

    private final Set<UUID> divers = new HashSet<>();
    private Bout bout;
    private int age;
    /** Ticks in this state. */
    private int clock;

    private int rest;
    private int show;

    private double y;
    private double pitch;
    private double roll;
    private double arch;
    private double beat;
    private double effort = 1;

    /** Where it is seen from the anglers during a fight: the direction, and how far away. */
    private double bearing;

    private double away;

    /** Where the middle of the anglers was a tick ago, in a fight. */
    private Vector lastMiddle;

    /** A leap: from, to, how high, how long. */
    private double fromX;

    private double fromZ;
    private double toX;
    private double toZ;

    /** How high its nose is over the water when it speaks. */
    private double eyes = EYES;

    private double high;
    private int flight;
    private boolean out;

    Beast(Giants giants, World world, Giant giant, Swim swim, RandomGenerator random) {
        this.giants = giants;
        this.world = world;
        this.giant = giant;
        this.swim = swim;
        this.random = random;
        this.rig = GiantRig.of(giant);
        this.clearance = new Clearance(giant, (x, z, room) -> giants.deck().above(x, z, room));
        this.y = deep();
        this.show = random.nextInt(100, 500);
        this.beat = random.nextDouble() * 6;
        this.bar = BossBar.bossBar(Texts.text(giant.label), 1, BossBar.Color.BLUE, BossBar.Overlay.NOTCHED_12);
    }

    State state() {
        return state;
    }

    double x() {
        return swim.x;
    }

    double z() {
        return swim.z;
    }

    List<Duel> duels() {
        return duels;
    }

    Set<UUID> helpers() {
        return helpers;
    }

    /** Whether a float at this place makes it curious. */
    boolean notices(double x, double z) {
        boolean calm = state == State.ROAMS || state == State.SHOWS && out == false;
        boolean joins = giant == Giant.LEWIATAN && state == State.FIGHTS;
        return (calm && rest == 0 || joins) && Math.hypot(x - swim.x, z - swim.z) <= giant.length + 5;
    }

    /** It has seen the float of an angler. */
    void lure(Duel duel) {
        duels.add(duel);
        if (state == State.FIGHTS) {
            // Somebody fights it already: the next line goes straight into the fight.
            duel.struck = true;
            duel.player.showBossBar(bar);
            round(duel, false);
            if (duel.journal.giants.isEmpty()) {
                hangs(duel);
            }
            return;
        }
        turnTo(State.COMES);
        whispers(duel);
        Sounds.deep(duel.player, 0);
    }

    /** While it comes, the line can still be pulled out: now it is time to know how strong it is. */
    private void whispers(Duel duel) {
        duel.player.sendActionBar(Texts.text("<#8fe9ff><b>Płynie coś wielkiego!</b> <white>Siła <yellow>" + giant.needs
                + "</yellow>, a Ty masz " + duel.odds().coloured(duel.might())));
    }

    /** An angler goes. Without anybody on the line the fish swims off. */
    void drop(Duel duel) {
        if (!duels.remove(duel)) {
            return;
        }
        duel.word = Duel.Word.OVER;
        duel.player.hideBossBar(bar);
        if (crowd.remove(duel.player)) {
            // Whoever does not wait for the end gets everything without the fish.
            giants.hands(duel.player, null);
            giants.flash(duel.player);
        }
        if (duels.isEmpty() && state != State.ROAMS && state != State.SHOWS && state != State.LEAVES) {
            rest = state == State.COMES ? 100 : TIRED;
            turnTo(State.LEAVES);
        }
    }

    private void turnTo(State next) {
        state = next;
        clock = 0;
        lastMiddle = null;
        if (next != State.POSES && speech != null) {
            speech.close();
        }
    }

    void tick() {
        age++;
        clock++;
        rest = Math.max(0, rest - 1);
        double before = y;
        switch (state) {
            case ROAMS -> roam();
            case SHOWS -> shows();
            case COMES -> come();
            case BITES -> bite();
            case FIGHTS -> fight();
            case LEAPS -> leap();
            case POSES -> pose();
            case LEAVES -> leave();
        }
        beat += (0.55 / Math.sqrt(giant.length)) * (0.55 + 0.45 * effort);
        if (state != State.LEAPS && state != State.POSES && !(state == State.SHOWS && flight > 0)) {
            pitch += (Math.clamp((y - before) * 2.2, -0.5, 0.5) - pitch) * 0.2;
            arch *= 0.85;
        }
        if (speech != null && !speech.tick(words())) {
            speech = null;
        }
        draw(y - before);
    }

    // ---------------------------------------------------------------- the calm life

    /** The height of its middle when the highest fin is a good bit under the water. */
    private double deep() {
        return SURFACE - 0.7 - rig.top;
    }

    /** The height of its middle when its back cuts the water. */
    private double back() {
        return SURFACE - rig.top * 0.45;
    }

    /** Whether a boat lies over it. Then it stays below the water, or its back would come through the planks. */
    private boolean covered() {
        return clearance.covered(swim.x, swim.z, swim.heading, 0);
    }

    private void roam() {
        effort += (1 - effort) * 0.05;
        swim.glide(0.075 + 0.012 * Math.sqrt(giant.length));
        y += (deep() - y) * 0.06;
        roll *= 0.9;
        double far = 5 + giant.length * 0.9;
        if (--show <= 0 && shade != null && !clearance.covered(swim.x, swim.z, swim.heading, far)) {
            show = random.nextInt(260, 700);
            turnTo(State.SHOWS);
            boolean leaps = (giant.length <= 9 || giant == Giant.LEWIATAN)
                    && giant != Giant.KALAMARNICA
                    && random.nextInt(3) > 0;
            if (leaps) {
                aim(swim.x + Math.sin(swim.heading) * far, swim.z + Math.cos(swim.heading) * far, 0.6);
            } else {
                flight = 0;
            }
        }
    }

    /** Once in a while it comes up, so that one sees from far where it is. */
    private void shows() {
        if (flight > 0) {
            if (fly()) {
                flight = 0;
                turnTo(State.ROAMS);
            }
            return;
        }
        swim.glide(0.075 + 0.012 * Math.sqrt(giant.length));
        boolean covered = covered();
        y += ((clock < 70 && !covered ? back() : deep()) - y) * (covered ? DIVES : 0.07);
        boolean dry = y + rig.top > SURFACE + 0.1;
        if (dry != out) {
            out = dry;
            foam(1);
        }
        if (dry && clock % 3 == 0) {
            wake();
        }
        boolean blows = giant == Giant.PLETWAL || giant == Giant.ORKA || giant == Giant.NARWAL;
        if (blows && clock >= 34 && clock < 48) {
            blow();
        }
        if (blows && clock == 34) {
            Sounds.blow(world, here(SURFACE), giant.length);
        }
        if (clock >= 120 && !dry) {
            out = false;
            turnTo(State.ROAMS);
        }
    }

    // ---------------------------------------------------------------- the hook

    private void come() {
        Duel duel = duels.getFirst();
        Location float_ = duel.hook.getLocation();
        double wayX = float_.getX() - swim.x;
        double wayZ = float_.getZ() - swim.z;
        double far = Math.hypot(wayX, wayZ);
        double off = Math.IEEEremainder(Math.atan2(wayX, wayZ) - swim.heading, Math.PI * 2);
        swim.heading += Math.clamp(off * 0.12, -0.075, 0.075);
        double speed = 0.24 * Math.max(0.2, Math.cos(off));
        double gap = far - rig.nose;
        if (gap > 0.4) {
            swim.x += Math.sin(swim.heading) * speed;
            swim.z += Math.cos(swim.heading) * speed;
        } else {
            // It came from too near: a little back, so that the mouth is at the float and not its belly.
            swim.x -= Math.sin(swim.heading) * 0.06;
            swim.z -= Math.cos(swim.heading) * 0.06;
        }
        effort += (1.5 - effort) * 0.08;
        y += (deep() + 0.35 - y) * 0.08;
        double near = Math.clamp(1 - gap / 14, 0, 1);
        int pulse = (int) (18 - 9 * near);
        if (clock % pulse == 0) {
            Sounds.deep(duel.player, near);
        }
        if (clock % 3 == 0) {
            Location at = float_.clone();
            at.setY(SURFACE);
            world.spawnParticle(Particle.BUBBLE_POP, at, 2 + (int) (6 * near), 0.5, 0.02, 0.5, 0.01);
            world.spawnParticle(Particle.BUBBLE, at.subtract(0, 0.6, 0), 4, 0.6, 0.3, 0.6, 0.02);
        }
        if (clock % 5 == 0) {
            // The float trembles.
            double shake = 0.05 + 0.08 * near;
            duel.hook.setVelocity(
                    new Vector((random.nextDouble() - 0.5) * shake, -0.04 * near, (random.nextDouble() - 0.5) * shake));
        }
        if (clock % 20 == 10) {
            whispers(duel);
        }
        if (gap < 1.1 && Math.abs(off) < 0.5 && clock > 30) {
            turnTo(State.BITES);
            foam(1.2);
            Sounds.bigBite(duel.player);
            Schooling.Call call = duel.journal.schooling.call();
            duel.player.sendActionBar(call == Schooling.Call.SMALL ? Angler.CLICK : Component.empty());
            String above = "<gradient:#ffe27a:#ff7a3c><b>WIELKA RYBA!";
            if (call != Schooling.Call.NONE) {
                duel.angler.shows(
                        Gestures.Kind.CLICK,
                        TussleWords.CLICK,
                        TussleWords.HUGE,
                        above,
                        call == Schooling.Call.BIG ? "<white>Kliknij <yellow><b>prawym przyciskiem" : "",
                        BITE - 6);
            } else {
                duel.angler.title(above, "", BITE - 6);
            }
        } else if (clock > 260) {
            miss(duel);
        }
    }

    private void miss(Duel duel) {
        duels.remove(duel);
        duel.word = Duel.Word.MISSED;
        rest = 200;
        turnTo(State.LEAVES);
    }

    private void bite() {
        Duel duel = duels.getFirst();
        effort = 2;
        duel.hook.setVelocity(new Vector(0, clock % 12 < 8 ? -0.16 : 0.1, 0));
        if (clock % 4 == 0) {
            Location at = duel.hook.getLocation();
            at.setY(SURFACE);
            world.spawnParticle(Particle.SPLASH, at, 20, 0.5, 0.1, 0.5, 0.1);
        }
        if (duel.struck) {
            bout = new Bout(giant);
            beaten = false;
            helpers.clear();
            bearing = Math.atan2(swim.x - duel.player.getX(), swim.z - duel.player.getZ());
            away = Math.hypot(swim.x - duel.player.getX(), swim.z - duel.player.getZ());
            duel.player.showBossBar(bar);
            Sounds.hooked(world, here(SURFACE), giant.length);
            giants.measure(duel);
            hangs(duel);
            fight(true);
        } else if (clock > BITE) {
            miss(duel);
        }
    }

    /** It hangs on the line: will it hold? Whoever has never tired one out reads as well what to do. */
    private void hangs(Duel duel) {
        Might.Odds odds = duel.odds();
        String above = odds.coloured("<b>" + odds.words + "</b>");
        if (duel.journal.giants.isEmpty()) {
            duel.angler.learns(
                    TussleBar.Line.big(new TussleBar.Word(odds.words, odds.colour)),
                    above,
                    "<white>Trzymaj <yellow><b>SPACJĘ</b></yellow> i zmęcz ją",
                    44);
            return;
        }
        duel.angler.title(
                above,
                "<white>" + giant.label + ": siła " + giant.needs + ", a Ty masz " + odds.coloured(duel.might()),
                44);
    }

    // ---------------------------------------------------------------- the fight

    /** The anglers begin a new round; who was in the middle of one goes on with it. */
    private void fight(boolean first) {
        turnTo(State.FIGHTS);
        for (Duel duel : duels) {
            if (duel.reel == null) {
                round(duel, first);
            }
        }
        tell();
    }

    private void round(Duel duel, boolean first) {
        int might = duel.might();
        Power power = duel.journal.rod.power;
        duel.reel = new Reel(
                giant.fight(bout.won(), might, power == Power.HARPUN),
                duel.level,
                giant.grip(duel.journal.grip(duel.level), might),
                first,
                false,
                power,
                random);
    }

    /** The bar on top: how much strength it has left, and in words how many rounds. */
    private void tell() {
        int left = bout.needed() - bout.won();
        String rounds =
                left == 1 ? "ostatnia runda!" : left < 5 ? "jeszcze " + left + " rundy" : "jeszcze " + left + " rund";
        bar.name(Texts.text("<white><b>" + giant.label + "</b> <gray>•</gray> <yellow>" + rounds));
        bar.progress((float) Math.clamp(bout.strength(), 0, 1));
        bar.color(left == 1 ? BossBar.Color.RED : BossBar.Color.BLUE);
    }

    /** The middle of the anglers. */
    private Vector anglers() {
        Vector sum = new Vector();
        duels.forEach(duel -> sum.add(duel.player.getLocation().toVector()));
        return sum.multiply(1.0 / duels.size());
    }

    private void fight() {
        double pull = 0;
        double side = 0;
        for (Duel duel : List.copyOf(duels)) {
            Reel reel = duel.reel;
            if (reel == null) {
                continue;
            }
            Reel.State now = reel.state();
            pull += 1 - reel.progress();
            side += reel.fish() - 0.5;
            if (now == Reel.State.CAUGHT) {
                helpers.add(duel.player.getUniqueId());
                bout.anglers(helpers.size());
                score(duel, bout.win());
                return;
            }
            if (now == Reel.State.LOST && !Bout.counts(helpers.contains(duel.player.getUniqueId()), duels.size())) {
                slips(duel);
                return;
            }
            if (now == Reel.State.LOST) {
                score(duel, bout.lose());
                return;
            }
        }
        pull /= duels.size();
        side /= duels.size();
        Vector middle = anglers();
        steer(middle);
        effort += (2.1 - effort) * 0.1;
        // Fresh it is far out, tired it comes closer; it swings to the side to which it swims on the bar.
        double seen = bearing - side * 0.85;
        double far = clearance.off(middle.getX(), middle.getZ(), seen, 6 + rig.nose * 0.9 + 2.4 * pull, seen);
        boolean covered = covered();
        // From below the boat it shoots away.
        away += Math.clamp(far - away, -0.12, covered ? 0.35 : 0.12);
        double goalX = middle.getX() + Math.sin(seen) * away;
        double goalZ = middle.getZ() + Math.cos(seen) * away;
        // The boat comes after it: without that way it would fall back, and be below the bow of a long one.
        Vector towed = lastMiddle == null ? new Vector() : middle.clone().subtract(lastMiddle);
        lastMiddle = middle;
        double stepX = Math.clamp((goalX - swim.x) * 0.14 + towed.getX(), -0.7, 0.7);
        double stepZ = Math.clamp((goalZ - swim.z) * 0.14 + towed.getZ(), -0.7, 0.7);
        swim.x += stepX;
        swim.z += stepZ;
        // It pulls away from the boat, and turns where it swims.
        double lookX = Math.sin(seen) * 0.16 + stepX;
        double lookZ = Math.cos(seen) * 0.16 + stepZ;
        double off = Math.IEEEremainder(Math.atan2(lookX, lookZ) - swim.heading, Math.PI * 2);
        swim.heading += Math.clamp(off * 0.09, -0.07, 0.07);
        y += covered ? (deep() - y) * DIVES : (back() + Math.sin(age * 0.09) * 0.18 - y) * 0.09;
        roll += (Math.clamp(-off * 0.5, -0.35, 0.35) - roll) * 0.08;
        double strength = 0.35 + 0.65 * pull;
        for (Duel duel : duels) {
            giants.deck().tow(duel.player, swim.x, swim.z, strength);
            lead(duel, SURFACE - HOOK);
        }
        if (clock % 2 == 0 && !covered) {
            wake();
        }
        if (clock % 26 == 0 && !covered) {
            foam(0.7);
            Sounds.thrash(world, here(SURFACE), giant.length);
        }
    }

    /** Pulls to the open sea: when land, rocks or strange waters lie ahead, it turns to the freer side, the sooner the nearer. */
    private void steer(Vector middle) {
        if (clock % 5 != 0) {
            return;
        }
        int ahead = open(middle, bearing);
        if (ahead < TURNS.length) {
            bearing += open(middle, bearing + 0.7) >= open(middle, bearing - 0.7) ? TURNS[ahead] : -TURNS[ahead];
        }
    }

    private int open(Vector from, double towards) {
        int steps = 0;
        while (steps < TURNS.length
                && swim.free(
                        from.getX() + Math.sin(towards) * (12 + steps * 12),
                        from.getZ() + Math.cos(towards) * (12 + steps * 12))) {
            steps++;
        }
        return steps;
    }

    /** The float goes where its mouth is. */
    private void lead(Duel duel, double height) {
        Vector mouth = new Vector(
                swim.x + Math.sin(swim.heading) * rig.nose * 0.85 * Math.cos(pitch),
                height,
                swim.z + Math.cos(swim.heading) * rig.nose * 0.85 * Math.cos(pitch));
        // The game takes a line away that is longer than 32 blocks.
        Vector rod = duel.player.getLocation().toVector();
        Vector line = mouth.clone().subtract(rod);
        if (line.lengthSquared() > LINE * LINE) {
            mouth = rod.add(line.normalize().multiply(LINE));
        }
        Vector way = mouth.subtract(duel.hook.getLocation().toVector()).multiply(0.45);
        if (way.lengthSquared() > 4) {
            way.normalize().multiply(2);
        }
        duel.hook.setVelocity(way);
    }

    /** Somebody who has not helped yet has lost a round: that costs the others nothing, and at last only their own line. */
    private void slips(Duel duel) {
        if (++duel.slipped >= Bout.CHANCES) {
            loses(duel);
            drop(duel);
            return;
        }
        Sounds.lost(duel.player);
        round(duel, false);
        // Whoever still learns it sees that in the picture.
        slipped(duel, "Trzymaj ją w swoim polu", "");
    }

    /**
     * The fish has won a round.
     *
     * @param more what everybody reads after that
     * @param brief what follows for somebody who has the picture above it, and little time to read
     */
    private static void slipped(Duel duel, String more, String brief) {
        boolean weak = duel.odds() == Might.Odds.NONE;
        String what = weak ? "Za silna!" : "Wyrwała się!";
        int colour = weak ? 0xFF8A7A : 0xFF9E4A;
        duel.angler.tells(
                TussleBar.Line.big(new TussleBar.Word(what, colour), new TussleBar.Word(brief, TussleBar.WHITE)),
                String.format("<#%06x><b>%s</b> <white>%s", colour, what, more),
                40);
    }

    /** It is gone for good. Whoever was too weak reads how much is missing, and what helps most. */
    private void loses(Duel duel) {
        Sounds.lost(duel.player);
        Might.Odds odds = duel.odds();
        if (odds == Might.Odds.GOOD) {
            duel.angler.title("<#8fe9ff><b>" + giant.label, "<white>Uciekła, ale <green>masz dość Siły!", 60);
            return;
        }
        duel.angler.title(
                Might.Odds.NONE.coloured("<b>" + Might.Odds.NONE.words + "</b>"),
                "<white>" + giant.label + " ma <yellow>" + giant.needs + "</yellow>, a Ty "
                        + odds.coloured(duel.might()),
                80);
        duel.advice().ifPresent(words -> duel.player.sendMessage(Texts.text(Advice.giant(giant, duel.might(), words))));
    }

    private void score(Duel duel, Bout.Score score) {
        boolean won = duel.reel.state() == Reel.State.CAUGHT;
        duel.reel = null;
        tell();
        if (score == Bout.Score.AWAY) {
            // As long as they are all on the line, they are as strong as in the fight.
            duels.forEach(this::loses);
            for (Duel each : List.copyOf(duels)) {
                duels.remove(each);
                each.word = Duel.Word.OVER;
                each.player.hideBossBar(bar);
                each.player.sendActionBar(Texts.text(""));
            }
            rest = TIRED / 4;
            foam(2);
            turnTo(State.LEAVES);
            return;
        }
        if (score == Bout.Score.TIRED) {
            tired(duel);
            return;
        }
        if (!won) {
            Sounds.lost(duel.player);
            int left = bout.chances();
            String more = left == 1 ? "Ostatnia szansa!" : "Jeszcze " + left + " szanse";
            slipped(duel, more, " " + more);
            fight(false);
            return;
        }
        for (Duel each : duels) {
            each.player.sendActionBar(Texts.text(""));
            Sounds.round(each.player);
        }
        leaps(duel, 1);
    }

    // ---------------------------------------------------------------- the leap

    /** Out of the water, to where the angler who has just won the round looks. */
    private void leaps(Duel duel, double power) {
        Vector middle = anglers();
        double from = Math.atan2(swim.x - middle.getX(), swim.z - middle.getZ());
        // To the side on which the angler looks, so that nobody misses the leap. Beside a ship always to the right, or
        // it would leap through the bow and behind the mast.
        double look = Math.toRadians(-duel.player.getYaw());
        double swing = Math.IEEEremainder(look - from, Math.PI * 2);
        boolean ship = duels.stream().anyMatch(each -> giants.deck().broadside(each.player));
        bearing = from + around(middle, from, !ship && swing + (random.nextDouble() - 0.5) * 0.2 > 0 ? 1 : -1);
        // It comes down there with its side to the boat.
        double near =
                clearance.off(middle.getX(), middle.getZ(), bearing, 5.5 + giant.length * 0.5, bearing + Math.PI / 2);
        aim(middle.getX() + Math.sin(bearing) * near, middle.getZ() + Math.cos(bearing) * near, power);
        away = near;
        turnTo(State.LEAPS);
    }

    /** How far around the anglers it leaps: a sixth of a turn to that side, or less, or to the other one, as the rocks let it. */
    private double around(Vector middle, double from, int side) {
        double far = 5.5 + giant.length * 0.5;
        for (double turn : LEAPS) {
            double to = from + turn * side;
            if (swim.free(middle.getX() + Math.sin(to) * far, middle.getZ() + Math.cos(to) * far)) {
                return turn * side;
            }
        }
        return 0;
    }

    private void aim(double x, double z, double power) {
        fromX = swim.x;
        fromZ = swim.z;
        toX = x;
        toZ = z;
        high = (2.2 + giant.length * 0.42) * power + (SURFACE - deep());
        // Who leaps higher is in the air for longer.
        flight = (int) ((30 + giant.length * 1.1) * Math.max(1, Math.sqrt(power)));
        out = false;
    }

    /** One tick of a leap; true when it is over. */
    private boolean fly() {
        double part = Math.min(1, clock / (double) flight);
        double low = SURFACE - rig.top - 0.9;
        double wideX = toX - fromX;
        double wideZ = toZ - fromZ;
        double wide = Math.max(0.1, Math.hypot(wideX, wideZ));
        swim.x = fromX + wideX * part;
        swim.z = fromZ + wideZ * part;
        double off = Math.IEEEremainder(Math.atan2(wideX, wideZ) - swim.heading, Math.PI * 2);
        swim.heading += off * Math.min(1, 0.12 + part);
        // From where it was, down for the run-up, and then the arc.
        double arc = low + high * 4 * part * (1 - part);
        y += (arc - y) * Math.min(1, 0.25 + part * 3);
        double steep = Math.atan2(high * 4 * (1 - 2 * part), wide);
        pitch += (steep - pitch) * 0.45;
        arch = Math.sin(Math.PI * part) * 0.55;
        roll = Math.sin(Math.PI * part) * 0.25;
        effort = 1.4;
        double tip = y + Math.sin(Math.abs(pitch)) * rig.nose;
        if (!out && part < 0.5 && tip > SURFACE) {
            out = true;
            foam(2);
            Sounds.leap(world, here(SURFACE), giant.length);
        }
        if (out && part > 0.5 && y - Math.sin(Math.abs(pitch)) * rig.nose < SURFACE) {
            out = false;
            splash();
            Sounds.crash(world, here(SURFACE), giant.length);
        }
        if (out && clock % 2 == 0) {
            // Water runs off it.
            world.spawnParticle(
                    Particle.FALLING_WATER,
                    here(y),
                    (int) (6 + giant.length * 2),
                    giant.length * 0.25,
                    0.4,
                    giant.length * 0.25,
                    0,
                    null,
                    true);
        }
        return part >= 1;
    }

    private void leap() {
        boolean over = fly();
        for (Duel duel : duels) {
            giants.deck().tow(duel.player, toX, toZ, 0);
            lead(duel, y + Math.sin(pitch) * rig.nose * 0.85);
        }
        if (over && beaten) {
            approach();
        } else if (over) {
            for (Duel duel : duels) {
                int left = bout.needed() - bout.won();
                String words = left == 1 ? "Ostatnia runda!" : "Dobrze! Jeszcze " + left;
                duel.angler.tells(
                        TussleBar.Line.big(new TussleBar.Word(words, TussleBar.GOLD)), "<#ffc93c><b>" + words, 26);
            }
            fight(false);
        }
    }

    // ---------------------------------------------------------------- the end

    /** It has no strength left. What everybody gets is theirs at once, and they see it after its last and highest leap. */
    private void tired(Duel last) {
        beaten = true;
        giants.reward(this);
        crowd.clear();
        for (Duel duel : duels) {
            crowd.add(duel.player);
            duel.player.hideBossBar(bar);
            duel.player.sendActionBar(
                    Texts.text("<#ffc93c><b>★ Wygrana! ★</b> <white>" + giant.label + " nie ma już siły"));
            Sounds.round(duel.player);
        }
        leaps(last, HIGHEST);
    }

    /** After the last leap: around the boat, never under it, to where the first of the anglers looks. */
    private void approach() {
        Player first = duels.getFirst().player;
        double look = Math.toRadians(-first.getYaw());
        fromX = Math.atan2(swim.x - first.getX(), swim.z - first.getZ());
        fromZ = Math.hypot(swim.x - first.getX(), swim.z - first.getZ());
        double left = look + Math.PI + ASIDE;
        double right = look + Math.PI - ASIDE;
        bearing = Math.cos(left - swim.heading) > Math.cos(right - swim.heading) ? left : right;
        // Its mouth and the words over it come before the eyes, wherever that leaves its tail.
        double aside = Finale.aside(by -> giants.deck().blocks(first, look + by));
        Clearance.Place place =
                clearance.before(first.getX(), first.getZ(), look + aside, NEAR, Math.cos(HEAD) * rig.nose, bearing);
        toX = fromX + Math.IEEEremainder(place.towards() - fromX, Math.PI * 2);
        toZ = place.far();
        // From a high ship one looks at it over the side.
        eyes = Math.max(EYES, first.getEyeLocation().getY() - SURFACE + OVER);
        boolean trophy = crowd.stream().anyMatch(giants::waits);
        int comes = (int) Math.clamp((Math.abs(toX - fromX) * toZ + Math.abs(toZ - fromZ)) / 0.5, 22, 70);
        finale = new Finale(comes, giant.says(trophy).length(), trophy);
        turnTo(State.POSES);
        foam(1.5);
    }

    private void pose() {
        Finale.Cue cue = finale.tick(!duels.isEmpty() && duels.stream().allMatch(duel -> duel.enough));
        double way = finale.way();
        if (!duels.isEmpty() && !finale.stays()) {
            Player first = duels.getFirst().player;
            double angle = fromX + (toX - fromX) * way;
            double far = clearance.off(first.getX(), first.getZ(), angle, fromZ + (toZ - fromZ) * way, swim.heading);
            swim.x += Math.clamp(first.getX() + Math.sin(angle) * far - swim.x, -0.9, 0.9);
            swim.z += Math.clamp(first.getZ() + Math.cos(angle) * far - swim.z, -0.9, 0.9);
        }
        // In the end it turns its back to them.
        double off = Math.IEEEremainder((finale.leaves() ? toX : bearing) - swim.heading, Math.PI * 2);
        swim.heading += finale.leaves() ? Math.clamp(off * 0.3, -0.3, 0.3) : Math.clamp(off * 0.14, -0.12, 0.12);
        double raised = finale.raised();
        effort += (0.7 + 0.5 * raised - effort) * 0.1;
        // It nods while it stands in the water with its head at the height of the eyes, but never comes out of it as a
        // whole.
        double nose = HEAD + 0.05 * Math.sin(clock * 0.33);
        double stands = Math.min(SURFACE + eyes - Math.sin(HEAD) * rig.nose, SURFACE - giant.length * 0.03)
                + 0.06 * Math.sin(clock * 0.21);
        double lies = SURFACE + rig.bottom * 0.2 + Math.sin(age * 0.08) * 0.08;
        pitch += (nose * raised - pitch) * 0.25;
        y += (lies + (stands - lies) * raised - y) * 0.2;
        roll += (0.07 * Math.sin(clock * 0.17) * raised - roll) * 0.2;
        arch *= 0.85;
        for (Duel duel : duels) {
            lead(duel, y + Math.sin(pitch) * rig.nose * 0.85);
        }
        if (clock % 5 == 0) {
            wake();
        }
        switch (cue) {
            case SPEAKS -> {
                foam(1.2);
                Sounds.speaks(world, mouth(), giant.length);
                String said = giant.says(crowd.stream().anyMatch(giants::waits));
                double far = 0;
                if (!duels.isEmpty()) {
                    Location eye = duels.getFirst().player.getEyeLocation();
                    over = Speech.over(eye.getPitch(), said);
                    far = words().distance(eye);
                }
                speech = new Speech(words(), giant.label, said, Speech.size(far));
            }
            case GIVES -> {
                duels.forEach(duel -> duel.enough = false);
                crowd.forEach(player -> giants.hands(player, mouth()));
            }
            case FLASHES -> {
                if (speech != null) {
                    speech.close();
                }
                crowd.forEach(giants::flash);
                crowd.clear();
            }
            case FREES -> {
                for (Duel duel : List.copyOf(duels)) {
                    duels.remove(duel);
                    duel.word = Duel.Word.OVER;
                }
            }
            case GOES -> goes();
            case NOTHING -> {}
        }
    }

    /** Away from the boat: a little one with a leap, a big one along the ground. */
    private void goes() {
        rest = TIRED;
        flight = 0;
        double far = 7 + giant.length;
        double x = swim.x + Math.sin(toX) * far;
        double z = swim.z + Math.cos(toX) * far;
        if (giant.length <= LITTLE && swim.free(x, z)) {
            turnTo(State.SHOWS);
            aim(x, z, 0.6);
        } else {
            turnTo(State.LEAVES);
        }
    }

    /** Down and away. */
    private void leave() {
        roll *= 0.9;
        effort += (1.7 - effort) * 0.1;
        swim.glide(0.2);
        y += (deep() - 1.2 - y) * 0.05;
        if (clock == 1) {
            foam(1.3);
        }
        if (clock > 120) {
            turnTo(State.ROAMS);
        }
    }

    // ---------------------------------------------------------------- what is seen

    private Location here(double height) {
        return new Location(world, swim.x, height, swim.z);
    }

    /** White water along both sides of its back. */
    private void wake() {
        for (double part : new double[] {-0.35, 0, 0.35}) {
            Location at = here(SURFACE + 0.05)
                    .add(Math.sin(swim.heading) * giant.length * part, 0, Math.cos(swim.heading) * giant.length * part);
            world.spawnParticle(Particle.SPLASH, at, 5, 0.3 + giant.length * 0.05, 0, 0.3 + giant.length * 0.05, 0.05);
            world.spawnParticle(Particle.BUBBLE_POP, at, 2, 0.5, 0, 0.5, 0.01);
        }
    }

    /** A push of white water, from 1 for a back that comes up. */
    private void foam(double power) {
        foam(world, here(SURFACE), giant.length, power);
    }

    /** White water around something so long. */
    static void foam(World world, Location at, double length, double power) {
        double wide = 0.4 + length * 0.11;
        int much = (int) ((10 + length * 4) * power);
        Location over = at.clone().add(0, 0.1, 0);
        world.spawnParticle(Particle.SPLASH, over, much * 4, wide, 0.1, wide, 0.2, null, true);
        world.spawnParticle(Particle.CLOUD, over, much / 3, wide, 0.05, wide, 0.03, null, true);
    }

    private void splash() {
        splash(world, here(SURFACE), giant.length);
    }

    /** Something so long falls back into the sea: a wall of water and a ring that runs outwards. */
    static void splash(World world, Location at, double length) {
        foam(world, at, length, 4);
        double wide = 0.5 + length * 0.13;
        world.spawnParticle(
                Particle.DUST_PILLAR,
                at,
                (int) (30 + length * 9),
                wide,
                0.1,
                wide,
                0.25,
                org.bukkit.Material.WHITE_CONCRETE_POWDER.createBlockData(),
                true);
        world.spawnParticle(
                Particle.DUST_PILLAR,
                at,
                (int) (20 + length * 7),
                wide * 1.2,
                0.1,
                wide * 1.2,
                0.2,
                org.bukkit.Material.LIGHT_BLUE_CONCRETE_POWDER.createBlockData(),
                true);
        int ring = 28;
        for (int i = 0; i < ring; i++) {
            double angle = Math.PI * 2 * i / ring;
            world.spawnParticle(
                    Particle.CLOUD,
                    at.clone().add(Math.sin(angle) * wide, 0.1, Math.cos(angle) * wide),
                    0,
                    Math.sin(angle),
                    0.05,
                    Math.cos(angle),
                    0.16 + length * 0.012,
                    null,
                    true);
        }
    }

    /** A whale breathes out. */
    private void blow() {
        Location at = here(y + rig.top * 0.5)
                .add(Math.sin(swim.heading) * rig.nose * 0.55, 0, Math.cos(swim.heading) * rig.nose * 0.55);
        double up = 0.25 + giant.length * 0.03;
        for (int i = 0; i < 6; i++) {
            world.spawnParticle(
                    Particle.CLOUD,
                    at,
                    0,
                    (random.nextDouble() - 0.5) * 0.12,
                    up + random.nextDouble() * 0.12,
                    (random.nextDouble() - 0.5) * 0.12,
                    1,
                    null,
                    true);
        }
        world.spawnParticle(Particle.SPLASH, at.add(0, up * 5, 0), 20, 0.4, 0.8, 0.4, 0.1, null, true);
    }

    /** @param rises how far it has come up in this tick */
    private void draw(double rises) {
        if (age % 10 == 0 || shade == null && !duels.isEmpty()) {
            night = giants.night(swim.x, swim.z);
            boolean seen = world.isChunkLoaded((int) Math.floor(swim.x) >> 4, (int) Math.floor(swim.z) >> 4)
                    && world.getPlayers().stream()
                            .anyMatch(player -> Math.hypot(player.getX() - swim.x, player.getZ() - swim.z) < SEEN);
            if (shade != null && (!seen || shade.broken() || body != null && body.broken())) {
                hide();
            }
            if (shade == null && seen) {
                shade = new GiantBody(giants.plugin(), world, giant, where(), GiantBody.Look.SHADOW, night);
                return;
            }
        }
        double tip = y + Math.max(rig.top, Math.sin(Math.abs(pitch)) * rig.nose);
        // In a leap it is there a blink earlier, or it would appear in the air.
        if (!bare && tip + Math.max(0, rises) * 2 > SURFACE - COMES_OUT) {
            bare(true);
        } else if (bare && tip < SURFACE - GOES_DOWN) {
            bare(false);
        }
        if (shade != null) {
            shade.wears(GiantBody.Look.SHADOW, night);
        }
        if (bare && state != State.LEAVES) {
            body.wears(look(), night);
        }
        int step = bare ? 2 : SLOW;
        if (body != null && age % step == 0) {
            body.pose(where(), step);
        }
        if (shade != null && age % SLOW == 0) {
            shade.pose(where(), SLOW);
        }
        if (shade != null && age % 10 == 0) {
            divers();
        }
    }

    /** So long as nobody has got it out of the water, its back is as dark as its shadow. */
    private GiantBody.Look look() {
        return state == State.LEAPS || state == State.POSES || state == State.SHOWS && flight > 0
                ? GiantBody.Look.BRIGHT
                : GiantBody.Look.DARK;
    }

    /** It comes out of the water, and everybody sees more than a shadow; or it goes back into it. */
    private void bare(boolean now) {
        if (now == bare || shade == null) {
            return;
        }
        bare = now;
        fade();
        if (now) {
            body = new GiantBody(giants.plugin(), world, giant, where(), look(), night);
        }
    }

    /** Who dives near the shadow sees the fish itself, see {@link Trait#NUREK}. */
    private void divers() {
        List<Player> near = bare
                ? List.of()
                : world.getPlayers().stream()
                        .filter(giants::below)
                        .filter(player -> Math.hypot(player.getX() - swim.x, player.getZ() - swim.z) < CLEAR)
                        .toList();
        if (near.isEmpty()) {
            if (!divers.isEmpty()) {
                fade();
            }
            return;
        }
        if (body == null) {
            body = new GiantBody(giants.plugin(), world, giant, where(), GiantBody.Look.BRIGHT, night);
            body.forAll(false);
        }
        for (Player player : near) {
            if (divers.add(player.getUniqueId())) {
                body.show(player, true);
                shade.show(player, false);
            }
        }
        divers.removeIf(id -> {
            Player player = world.getPlayers().stream()
                    .filter(each -> each.getUniqueId().equals(id))
                    .findFirst()
                    .orElse(null);
            if (player != null && near.contains(player)) {
                return false;
            }
            if (player != null) {
                body.show(player, false);
                shade.show(player, true);
            }
            return true;
        });
    }

    /** Nobody sees the fish itself any more, and everybody its shadow again. */
    private void fade() {
        if (body != null) {
            body.remove();
            body = null;
        }
        world.getPlayers().stream()
                .filter(player -> divers.contains(player.getUniqueId()))
                .forEach(player -> shade.show(player, true));
        divers.clear();
    }

    private GiantRig.Pose where() {
        return new GiantRig.Pose(swim.x, y, swim.z, swim.heading, pitch, roll, arch, beat, effort);
    }

    /** Takes away what is in the world; the fish swims on as numbers. */
    void hide() {
        if (shade != null) {
            fade();
            shade.remove();
            shade = null;
            bare = false;
        }
    }

    /** The end of the game, or a mistake: nothing of it stays anywhere. */
    void clear() {
        for (Duel duel : List.copyOf(duels)) {
            duels.remove(duel);
            duel.word = Duel.Word.OVER;
            duel.player.hideBossBar(bar);
        }
        crowd.forEach(player -> {
            giants.hands(player, null);
            giants.flash(player);
        });
        crowd.clear();
        if (speech != null) {
            speech.remove();
            speech = null;
        }
        hide();
    }

    /** The tip of its nose. */
    private Location mouth() {
        double flat = Math.cos(pitch) * rig.nose;
        return here(y + Math.sin(pitch) * rig.nose)
                .add(Math.sin(swim.heading) * flat, 0, Math.cos(swim.heading) * flat);
    }

    /** Where its words hang: before its head, over its mouth, but never so high that whoever caught it has to look up for them. */
    private Location words() {
        Location at = mouth().add(0, 0.4, 0);
        if (duels.isEmpty()) {
            return at;
        }
        Location eye = duels.getFirst().player.getEyeLocation();
        Vector way = eye.toVector().subtract(at.toVector()).setY(0);
        double far = way.length();
        if (far > BEFORE + 2) {
            at.add(way.multiply(BEFORE / far));
            far -= BEFORE;
        }
        at.setY(Math.min(at.getY(), eye.getY() + far * over));
        return at;
    }

    /** It comes up for everybody to see: a leap in the middle of its waters. */
    void appear() {
        turnTo(State.SHOWS);
        double far = 5 + giant.length * 0.9;
        aim(swim.x + Math.sin(swim.heading) * far, swim.z + Math.cos(swim.heading) * far, 0.9);
    }

    /** Whether it has been caught or has torn itself loose, and nobody sees it go any more. */
    boolean gone() {
        return state == State.ROAMS && rest > 0 && duels.isEmpty();
    }

    /** Puts it beside somebody, ready to bite. */
    void place(double x, double z, double heading) {
        swim.x = x;
        swim.z = z;
        swim.heading = heading;
        y = deep();
        rest = 0;
        show = 200;
        out = false;
        flight = 0;
        roll = 0;
        pitch = 0;
        turnTo(State.ROAMS);
        hide();
    }
}
