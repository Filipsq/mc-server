package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.UUID;
import java.util.random.RandomGenerator;
import java.util.stream.Stream;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3f;

/**
 * One boat in the world: the {@link Hull} on the water, the displays that show it and who sits in it.
 *
 * <p>The captain rides the display of the hull, and every other piece rides it too, so nothing of the boat can shake
 * against anything else. That display is sent to a new place every tick and never turned: turning, rocking and leaning
 * are transformations, which have exact angles. Both are made so that the players' games show them with the same delay.
 */
final class Vessel {

    /** The top of still water. */
    static final double WATER = Sea.LEVEL + 0.889;

    /** Ticks in which the games of the players follow the place and the pose. */
    private static final int GLIDE = 3;

    /** A new pose is sent this often. */
    private static final int BEAT = 2;

    /** The same for a boat at its berth, which only rocks: fifty of them lie in a harbour. */
    private static final int REST = 20;

    /**
     * The same for a boat that lies still on the sea, as it does while its crew fishes: it only rocks, so slowly that nobody can
     * tell the difference. Its flag and its animals keep to the usual beat.
     */
    private static final int DRIFT = 10;

    /** The same for an animal on such a boat while it only breathes and looks around. */
    private static final int DOZE = 6;

    /** Ticks without any way or turn until it drifts. */
    private static final int STILL = 40;

    /** Ticks at the berth until it lies still. */
    private static final int CALM = 60;

    /**
     * Degrees a screw turns in a tick at most. The games of the players draw the shorter way from pose to pose, so with half a
     * turn between two of them it would seem to run backwards.
     */
    private static final double WHIRL = 45;

    /** How far away a boat is seen, as a part of the usual 64 blocks. */
    private static final float SIGHT = 2.5f;

    /** The same for what hangs on it: nobody could tell it from the boat from farther away. */
    private static final float NEAR = 1;

    /** Blocks above the seat of the captain that the highest flag needs. */
    private static final float MASTHEAD = 14;

    /** Blocks around somebody who fights with a fish that have to be free of animals. */
    private static final double ROOM = 1;

    /** A trophy, or whatever else is fixed to the boat, with its place. */
    private record Fixed(ItemDisplay display, Mount mount) {}

    private final Plugin plugin;
    private final World world;
    private final List<ItemDisplay> pieces = new ArrayList<>();
    private final List<Fixed> trophies = new ArrayList<>();
    private final List<Mascot> mascots = new ArrayList<>();

    /** The flag of the crew of its owner, or a black one, or null. */
    private ItemDisplay flag;

    /** Blocks from the eyes to an animal that can be stroked, and how far beside it one may look, in radians. */
    private static final double PAT = 5;

    private static final double NEAR_ENOUGH = 0.3;

    /** Degrees in a tick, at most, that a ship turns with a fish that leaps. */
    private static final double TURNS = 4.5;

    /** What the boat shows now. */
    private Dress dress;

    private final ItemDisplay[] seats;
    private final Interaction[] boxes;
    private final UUID[] riders;

    final UUID owner;
    final Boat boat;
    final BoatLook look;
    final Hull hull;

    /** Where its captain sees a big fish on the line. */
    private final Hull.View view;

    /** How fast it is with everything that is fitted to it, in blocks a tick, and how quickly it turns, in degrees. */
    double speed;

    double turn;

    private final Foam foam = new Foam();

    /** Whether it sprints now, see {@link Sprint}. */
    boolean sprints;

    /** Times its speed with what only this boat can do, see {@link Feats}. */
    double boost = 1;

    /** How far its oars swing, as a part of the most they can. */
    double swing = 1;

    /** What the {@link Trait}s of the boats remember; each boat uses only its own. */
    final Leap leap = new Leap();

    final Turbo turbo = new Turbo();
    final Net net = new Net(RandomGenerator.getDefault());
    final Dive dive = new Dive();
    final Salute salute = new Salute();

    /** How it comes up when its owner has just put it into the water. */
    final Rising rising;

    /** What it gets into where it cannot sail, and how it goes down there. */
    final Peril peril = new Peril();

    Sinking sinking = Sinking.none();

    /** Nobody has sat in it yet since it is there: its bow shows the way out to the sea. */
    boolean fresh = true;

    /** Ticks until the next run of its {@link Engine} and of the water along its hull. */
    int hums;

    int splashes;

    /** Borrowed for a race: every water carries it, and nothing its captain has learned or bought makes it better. */
    boolean lent;

    /** Nobody can steer it yet: it waits for the start of a race. */
    boolean held;

    /** Ticks the captain has held a key while a line was out. */
    int pushing;

    /** When the captain has steered last: somebody else has to wait a moment after that. */
    int steered;

    /** In a settlement: when it can be brought to the sea at the earliest. */
    int leaves;

    /** How many of the crew of its owner are aboard and do something, see {@link Perks#TOGETHER}. */
    int singers;

    /** When they have read last that they sail together. */
    int told = Integer.MIN_VALUE / 2;

    private int ticks;
    private double lean;
    private double rise;
    private double lift;
    private double shake;
    private double sail;
    private double roll;
    private double stroke;
    private double screw;
    private double flown;
    private double pullX;
    private double pullZ;
    private double pull;
    private boolean towed;
    private boolean seating;
    private boolean moored;
    private int calm;
    private int still;
    private boolean drifts;
    private double headed;

    Vessel(Plugin plugin, World world, UUID owner, Boat boat, Dress dress, Hull hull, Rising rising) {
        this.plugin = plugin;
        this.world = world;
        this.owner = owner;
        this.boat = boat;
        this.look = BoatLook.of(boat);
        this.view = Trim.view(boat);
        this.hull = hull;
        this.rising = rising;
        if (boat.trait == Trait.START) {
            hull.lighten();
        }
        // Not all boats rock in step.
        this.ticks = (owner.hashCode() & 0xFF) * 2;
        seats = new ItemDisplay[look.seats().size()];
        boxes = new Interaction[seats.length];
        riders = new UUID[seats.length];
        for (BoatLook.Piece piece : look.pieces()) {
            pieces.add(show(piece));
        }
        seats[0] = pieces.getFirst();
        for (int i = 1; i < pieces.size(); i++) {
            seats[0].addPassenger(pieces.get(i));
        }
        for (int i = 0; i < seats.length; i++) {
            if (i > 0) {
                seats[i] = world.spawn(place(i), ItemDisplay.class, seat -> {
                    seat.setPersistent(false);
                    seat.setTeleportDuration(GLIDE);
                });
            }
            boxes[i] = world.spawn(place(i), Interaction.class, box -> {
                box.setPersistent(false);
                box.setInteractionWidth((float) Math.min(2.4, look.width()));
                box.setInteractionHeight(1.6f);
                box.setResponsive(true);
            });
            seats[i].addPassenger(boxes[i]);
        }
        fit(dress);
        pose(1);
    }

    private ItemDisplay show(BoatLook.Piece piece) {
        return world.spawn(place(0), ItemDisplay.class, display -> {
            display.setPersistent(false);
            display.setItemStack(item(plugin, piece.model()));
            display.setTeleportDuration(GLIDE);
            display.setInterpolationDuration(GLIDE);
            display.setViewRange(SIGHT);
            // Around the whole boat, measured from the captain's seat, so that it is not drawn behind the players.
            display.setDisplayWidth((float) look.length() * 2);
            display.setDisplayHeight((float) Math.max(8, look.height()));
        });
    }

    static ItemStack item(Plugin plugin, String model) {
        ItemStack item = new ItemStack(Material.OAK_BOAT);
        if (plugin.getServer().isResourcePackRequired()) {
            item.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", "lowisko/" + model)));
        }
        return item;
    }

    /** The colours a boat is painted with, for those of its models that can be painted; see {@link Paintwork}. */
    static void colour(ItemStack item, List<Integer> colours) {
        item.editMeta(meta -> {
            var data = meta.getCustomModelDataComponent();
            data.setColors(colours.stream().map(Color::fromRGB).toList());
            meta.setCustomModelDataComponent(data);
        });
    }

    /** Shows what the shipwright and the painter have done to it, and what hangs on it. */
    void fit(Dress now) {
        Dress before = dress;
        dress = now;
        Optional<String> gone = now.flag().flatMap(crew -> Flagpole.of(boat).instead());
        for (int i = 0; i < pieces.size(); i++) {
            String model = look.pieces().get(i).model();
            if (gone.filter(model::equals).isPresent()) {
                pieces.get(i).setItemStack(null);
                continue;
            }
            ItemStack item = item(plugin, model);
            colour(item, now.colours());
            if (i == 0) {
                item.editMeta(meta -> {
                    var data = meta.getCustomModelDataComponent();
                    data.setFloats(now.fitted());
                    meta.setCustomModelDataComponent(data);
                });
            }
            pieces.get(i).setItemStack(item);
        }
        // Some light of its own, so that it is not black at night, more with a better lamp; the sky gives the rest.
        int lamp = Math.min(
                15, 6 + 3 * now.fitted().get(Upgrade.LATARNIA.ordinal()).intValue());
        pieces.forEach(piece -> piece.setBrightness(new Display.Brightness(lamp, 15)));
        if (before == null
                || !before.trophies().equals(now.trophies())
                || !before.coming().equals(now.coming())) {
            hang(now);
        }
        trophies.forEach(one -> one.display.setBrightness(new Display.Brightness(lamp, 15)));
        if (before == null || !before.flag().equals(now.flag())) {
            hoist(now.flag());
        }
        if (flag != null) {
            flag.setBrightness(new Display.Brightness(lamp, 15));
        }
        wake();
        if (before == null || !before.animals().equals(now.animals())) {
            settle(now.animals());
        }
        mascots.forEach(
                mascot -> mascot.body.displays().forEach(one -> one.setBrightness(new Display.Brightness(lamp, 15))));
        pose(1);
    }

    /** These animals sail along now, and nobody else. */
    private void settle(List<Animal> now) {
        mascots.forEach(mascot -> mascot.body.remove());
        mascots.clear();
        List<Mount> places = Mount.animals(boat);
        for (int i = 0; i < now.size(); i++) {
            AnimalBody body = new AnimalBody(plugin, place(0), now.get(i), made -> {
                made.setInterpolationDuration(moored ? REST : GLIDE);
                made.setViewRange(NEAR);
                made.setDisplayWidth((float) look.length() * 2);
                made.setDisplayHeight(8);
            });
            body.displays().forEach(seats[0]::addPassenger);
            mascots.add(new Mascot(now.get(i), places.get(i), body));
        }
    }

    /** Somebody aboard has caught a fish: the animals jump for joy. */
    void cheer() {
        for (Mascot mascot : mascots) {
            mascot.cheer();
            Vector3f at = mascot.place();
            world.spawnParticle(Particle.NOTE, at(at.x, at.y + 1.1, at.z), 2, 0.25, 0.1, 0.25, 1);
        }
    }

    /**
     * Somebody aboard strokes an animal they look at. It enjoys that, and nothing else comes of it.
     *
     * @return false if there is none before their eyes
     */
    boolean pat(Player player) {
        Location eye = player.getEyeLocation();
        for (Mascot mascot : mascots) {
            Vector3f paws = mascot.place();
            Location middle = at(paws.x, paws.y + 0.4, paws.z);
            Vector way = middle.toVector().subtract(eye.toVector());
            if (way.length() < PAT && way.angle(eye.getDirection()) < NEAR_ENOUGH) {
                mascot.cheer();
                world.spawnParticle(Particle.HEART, middle.add(0, 0.6, 0), 3, 0.25, 0.15, 0.25, 0);
                Sounds.calls(middle, mascot.animal, 0.6f);
                return true;
            }
        }
        return false;
    }

    /**
     * Somebody aboard stands up to fight with a fish: an animal that sits where they will stand, or where they run along, takes
     * their seat, and all of them look on.
     */
    void makeWay(Player player, Location feet) {
        Vector3f seat = look.seats().get(seat(player.getUniqueId()));
        BoatLook.Place stand = look.places().stream()
                .min(Comparator.comparingDouble(
                        place -> at(place.at().x, place.at().y, place.at().z).distanceSquared(feet)))
                .orElseThrow();
        for (Mascot mascot : mascots) {
            if (stand.near(mascot.mount.at(), ROOM)) {
                mascot.leap(seat, stand.at());
            } else {
                mascot.watch(stand.at());
            }
        }
    }

    /** The fight is over, and everybody goes to their own place. */
    void settleDown(boolean now) {
        mascots.forEach(mascot -> mascot.back(now));
    }

    /** Takes down what hung on it and hangs up these. */
    private void hang(Dress now) {
        trophies.forEach(one -> one.display.remove());
        trophies.clear();
        List<Mount> places = Mount.of(boat);
        for (int i = 0; i < now.trophies().size(); i++) {
            Trophies.Hung one = now.trophies().get(i);
            if (now.coming().filter(one.trophy()::equals).isPresent()) {
                continue;
            }
            ItemStack item = item(plugin, "trofeum_" + one.trophy().id());
            colour(item, List.of(one.grade().rim, one.grade().board));
            ItemDisplay display = world.spawn(place(0), ItemDisplay.class, made -> {
                made.setPersistent(false);
                made.setItemStack(item);
                made.setInterpolationDuration(moored ? REST : GLIDE);
                made.setViewRange(NEAR);
                // As for the pieces: measured from the seat of the captain.
                made.setDisplayWidth((float) look.length() * 2);
                made.setDisplayHeight(8);
            });
            seats[0].addPassenger(display);
            trophies.add(new Fixed(display, places.get(i)));
        }
    }

    /** This flag flies on it now, or none. */
    private void hoist(Optional<Dress.Flag> now) {
        if (flag != null) {
            flag.remove();
            flag = null;
        }
        if (now.isPresent()) {
            ItemStack item = item(plugin, "flaga_zalogi");
            flag(item, now.get(), Flagpole.of(boat).length());
            flag = world.spawn(place(0), ItemDisplay.class, made -> {
                made.setPersistent(false);
                made.setItemStack(item);
                made.setInterpolationDuration(moored ? REST : GLIDE);
                made.setViewRange(SIGHT);
                made.setDisplayWidth((float) look.length() * 2);
                made.setDisplayHeight(MASTHEAD);
            });
            seats[0].addPassenger(flag);
        }
    }

    /** What the model of a flag asks for. {@code pole} is which of the poles it has. */
    static void flag(ItemStack item, Dress.Flag flag, int pole) {
        item.editMeta(meta -> {
            var data = meta.getCustomModelDataComponent();
            data.setColors(flag.colours().stream().map(Color::fromRGB).toList());
            data.setFloats(List.of((float) flag.sign(), (float) pole));
            data.setFlags(List.of(flag.golden()));
            meta.setCustomModelDataComponent(data);
        });
    }

    /** Where a trophy hangs on it, or will when it has come, if it has a place there. */
    Optional<Location> nail(Trophy trophy) {
        for (int i = 0; i < dress.trophies().size(); i++) {
            if (dress.trophies().get(i).trophy() == trophy) {
                Vector3f at = Mount.of(boat).get(i).at();
                return Optional.of(at(at.x, at.y, at.z));
            }
        }
        return Optional.empty();
    }

    /** The place on it that an animal leaps to; {@code place} counts those who sail along, see {@link Mount#animals}. */
    Treat.Goal berth(Animal animal, int place) {
        Mount mount = Mount.animals(boat).get(place);
        Location at = at(mount.at().x, mount.at().y, mount.at().z);
        at.setYaw((float) hull.yaw());
        return new Treat.Goal(at, mount.scale() * animal.size());
    }

    /** Whether it turns its right side to a big fish, so that no mast hides it. */
    boolean broadside() {
        return view.beside() > 0;
    }

    /** A fish pulls the boat in the next tick, or leaps to there without a pull: then a ship only turns with it. */
    void tow(double x, double z, double blocks) {
        pullX = x;
        pullZ = z;
        pull = blocks;
        towed = true;
    }

    void tick(Hull.Helm helm, boolean hold) {
        if (towed && pull > 0) {
            hull.tow(pullX, pullZ, pull, view);
        } else if (towed && broadside()) {
            hull.turn(pullX, pullZ, view, TURNS);
        }
        towed = false;
        double fastest = speed * Math.max(boost, sprints ? Sprint.FAST : 1);
        leap.kick(hull, fastest);
        hull.sail(leap.helm(helm), fastest, turn, hold, edge());
        follow();
    }

    /** The current that turns it back here. The boats of the races come everywhere, like the one that sails all waters. */
    private Optional<Edge> edge() {
        return Edge.at(hull.x(), hull.z(), lent ? Boat.WIDMO : boat);
    }

    /** It does not sail in this tick, it is brought to a place. */
    void lead(Glide.Pose pose) {
        hull.lead(pose.x(), pose.z(), pose.yaw());
        follow();
    }

    /** It does not sail yet either: it is on its way up. True in the tick in which its hull breaks through the water. */
    boolean rise() {
        boolean breaks = rising.tick();
        follow();
        return breaks;
    }

    /** From now on it goes down where it is, and nobody can steer it any more. */
    void sinks(Sinking how) {
        sinking = how;
        wake();
    }

    /** One tick on its way down. */
    void founder() {
        sinking.tick();
        follow();
    }

    /** Something hits it from below. */
    void jolt() {
        shake = 2.4;
    }

    /** Everything that shows the boat comes to where the hull is now. */
    private void follow() {
        ticks++;
        double fast = Math.clamp(hull.ahead() / speed, -1, Sprint.FAST);
        lean += (Trim.lean(boat, hull.spin()) - lean) * 0.12;
        rise += (Trim.bow(boat, fast) - rise) * 0.08;
        lift += (Trim.lift(boat, fast) - lift) * 0.08;
        shake = hull.bump() > 0.08 ? Math.min(3, hull.bump() * 6) : shake * 0.88;
        sail += (Math.clamp(-hull.spin() * 9, -38, 38) + 7 * Math.sin(ticks * 0.021) - sail) * 0.06;
        roll += hull.ahead() * 38;
        stroke += row();
        screw += Math.clamp(hull.ahead() * 76, -WHIRL, WHIRL);
        flown += Math.abs(hull.ahead()) * 0.4;
        for (int i = 0; i < seats.length; i++) {
            // Whoever rides it stays on it. An empty seat is not seen: it only has to be near for a click.
            if (i == 0 || riders[i] != null || ticks % (drifts ? DRIFT : BEAT) == 0) {
                seats[i].teleport(place(i));
            }
        }
        settles();
        if (drifts && ticks % DRIFT == 0) {
            pose(DRIFT, Rhythm.SLOW);
        }
        if (ticks % BEAT == 0) {
            pose(1, drifts ? Rhythm.QUICK : Rhythm.ALL);
        }
    }

    /** Notices when it lies still and when it does not any more. */
    private void settles() {
        boolean quiet = floats()
                && !rushes()
                && Math.abs(hull.ahead()) < 0.01
                && Math.abs(hull.yaw() - headed) < 0.05
                && shake < 0.01;
        headed = hull.yaw();
        still = quiet ? still + 1 : 0;
        if (!quiet) {
            wake();
        } else if (still == STILL) {
            drifts = true;
            slow(DRIFT);
            pose(DRIFT, Rhythm.SLOW);
        }
    }

    /** It is about to move again: from now on all of it is shown at the usual beat. */
    private void wake() {
        still = 0;
        if (drifts) {
            drifts = false;
            slow(GLIDE);
        }
    }

    /** Ticks in which the games of the players follow whatever only rocks with the boat. */
    private void slow(int ticks) {
        for (int i = 0; i < pieces.size(); i++) {
            if (!flutters(i)) {
                pieces.get(i).setInterpolationDuration(ticks);
            }
        }
        trophies.forEach(one -> one.display.setInterpolationDuration(ticks));
    }

    private boolean flutters(int piece) {
        return look.pieces().get(piece).motion() == BoatLook.Motion.FLAG;
    }

    // ---------------------------------------------------------------- at the berth

    /** The boat is tied up where it is. */
    void moor() {
        moored = true;
        calm = 0;
    }

    boolean moored() {
        return moored;
    }

    /** One tick at the berth: after a moment it only rocks a little, and that is shown once a second. */
    void rest() {
        if (calm < CALM) {
            calm++;
            lead(new Glide.Pose(hull.x(), hull.z(), hull.yaw()));
            if (calm == CALM) {
                wake();
                pace(REST);
            }
            return;
        }
        ticks++;
        if (ticks % REST == 0) {
            pose(REST);
        }
    }

    /** The captain sails on. */
    void castOff() {
        moored = false;
        wake();
        pace(GLIDE);
    }

    private void pace(int ticks) {
        pieces.forEach(piece -> piece.setInterpolationDuration(ticks));
        trophies.forEach(one -> one.display.setInterpolationDuration(ticks));
        if (flag != null) {
            flag.setInterpolationDuration(ticks);
        }
        mascots.forEach(mascot -> mascot.pace(ticks));
    }

    /** A sprint begins: the bow lifts and the boat leaps ahead; with a turbo on it is not far to the speed of a sprint. */
    void sprint() {
        hull.push(Math.clamp(speed * Sprint.FAST - hull.ahead(), 0, speed * 0.45));
    }

    private double waves() {
        return switch (Sea.zone(hull.x(), hull.z()).water) {
            case STORM -> 2.1;
            case HOT, CALM -> 1;
            case ICE -> 0.7;
        };
    }

    /** How much of the waves is left where it is: below the water it is calm. */
    private double swell() {
        return waves() / (1 + dive.depth());
    }

    /** How high it is over its place on still water: on the waves, on its own bow wave, in a leap or below. */
    private double height() {
        return swell() * (0.035 * Math.sin(ticks * 0.071) + 0.02 * Math.sin(ticks * 0.113 + 2))
                + lift
                + leap.height()
                + rising.height()
                + sinking.height()
                - dive.depth();
    }

    /** Whether it lies in the water as boats do, and neither flies nor dives. */
    boolean floats() {
        return !leap.flies() && !under();
    }

    /** Whether it is below the water, where nobody can step in: it dives, it goes down, or it is still on its way up. */
    boolean under() {
        return dive.below() || rising.on() || sinking.on();
    }

    /** Whether it goes faster than its engine alone can. */
    boolean rushes() {
        return sprints || turbo.on();
    }

    /** The turn of the boat with its rocking; {@code ahead} ticks from now. */
    private Quaternionf turned(int ahead) {
        double time = ticks + ahead;
        // The longer the boat, the calmer it lies.
        double small = swell() * 5 / (2 + look.length());
        double nose = small * (0.8 * Math.sin(time * 0.053 + 1) + 0.4 * Math.sin(time * 0.09))
                + rise
                + leap.nose()
                + rising.nose()
                + sinking.nose()
                + dive.nose()
                + shake * Math.sin(ticks * 1.1);
        double side = small * (1.2 * Math.sin(time * 0.061) + 0.5 * Math.sin(time * 0.1 + 0.7)) + lean + sinking.side();
        Quaternionf bow = new Quaternionf().rotateY((float) -Math.toRadians(hull.yaw() + hull.spin() * ahead));
        return Sinking.turned(bow, nose, side);
    }

    /** How much of it somebody aboard has before them who looks somewhere, see {@link Deck#blocks}. */
    double blocks(UUID rider, double towards) {
        return look.blocks(seat(rider), towards + Math.toRadians(hull.yaw()));
    }

    /** Where a seat is now. */
    private Location place(int seat) {
        Vector3f at = turned(0).transform(new Vector3f(look.seats().get(seat)));
        return new Location(world, hull.x() + at.x, WATER + height() + at.y, hull.z() + at.z, 0, 0);
    }

    /** Which parts get a new pose: those that only rock, those that move by themselves too, or both. */
    private enum Rhythm {
        ALL,
        SLOW,
        QUICK
    }

    private void pose(int ahead) {
        pose(ahead, Rhythm.ALL);
    }

    private void pose(int ahead, Rhythm which) {
        // The place is followed by a third of the way in every tick and the pose by thirds from beat to beat: one
        // tick ahead both are shown equally late.
        Quaternionf turned = turned(ahead);
        Vector3f captain = look.seats().getFirst();
        for (int i = 0; i < pieces.size(); i++) {
            if (which != Rhythm.ALL && flutters(i) != (which == Rhythm.QUICK)) {
                continue;
            }
            BoatLook.Piece piece = look.pieces().get(i);
            Vector3f joint = turned.transform(new Vector3f(piece.joint()).sub(captain));
            Quaternionf own = new Quaternionf(turned).mul(motion(piece.motion()));
            Vector3f size = new Vector3f(piece.scale());
            if (piece.motion() == BoatLook.Motion.FOAM) {
                Foam.Step step = foam.beat(floats(), hull.ahead());
                if (step == Foam.Step.NOTHING) {
                    continue;
                }
                pieces.get(i).setViewRange(step == Foam.Step.HIDDEN ? 0 : SIGHT);
                if (step == Foam.Step.HIDDEN) {
                    continue;
                }
                // It lies flat on the water and does not rock with the boat.
                own = new Quaternionf().rotateY((float) -Math.toRadians(hull.yaw() + hull.spin()));
                joint = own.transform(new Vector3f(piece.joint())).sub(turned.transform(new Vector3f(captain)));
                joint.y -= (float) height();
                double most = step == Foam.Step.LAST ? 0.001 : rushes() ? 1.35 : 1;
                float grown = (float) Math.clamp((hull.ahead() - 0.03) * 5, 0.001, most);
                size.mul(0.72f + 0.28f * grown, grown, grown * (1 + 0.06f * (float) Math.sin(ticks * 0.55)));
            }
            ItemDisplay display = pieces.get(i);
            display.setInterpolationDelay(0);
            display.setTransformation(new Transformation(joint, own, size, new Quaternionf()));
        }
        for (Fixed one : which == Rhythm.QUICK ? List.<Fixed>of() : trophies) {
            Mount mount = one.mount;
            one.display.setInterpolationDelay(0);
            one.display.setTransformation(new Transformation(
                    turned.transform(new Vector3f(mount.at()).sub(captain)),
                    new Quaternionf(turned).mul(mount.turn()),
                    new Vector3f(mount.scale()),
                    new Quaternionf()));
        }
        if (which == Rhythm.SLOW) {
            return;
        }
        if (flag != null) {
            Flagpole pole = Flagpole.of(boat);
            flag.setInterpolationDelay(0);
            flag.setTransformation(new Transformation(
                    turned.transform(new Vector3f(pole.at()).sub(captain)),
                    new Quaternionf(turned).mul(motion(BoatLook.Motion.FLAG)),
                    new Vector3f(pole.scale()),
                    new Quaternionf()));
        }
        int since = moored && calm >= CALM ? REST : BEAT;
        for (Mascot mascot : mascots) {
            // Beside a line that waits an animal mostly sits there and breathes: that needs fewer pictures.
            boolean dozes = drifts && since == BEAT && !mascot.lively();
            if (dozes && ticks % DOZE != 0) {
                continue;
            }
            mascot.pace(dozes ? DOZE : since == REST ? REST : GLIDE);
            mascot.pose(dozes ? turned(DOZE) : turned, captain, dozes ? DOZE : since);
        }
    }

    /** A place on the boat in the world: blocks to the left, up from the water, and ahead of the middle. */
    Location at(double left, double up, double ahead) {
        Vector3f at = turned(0).transform(new Vector3f((float) left, (float) up, (float) ahead));
        return new Location(world, hull.x() + at.x, WATER + height() + at.y, hull.z() + at.z);
    }

    /** Where somebody can stand on it and fight with a fish. */
    List<Footing> footings() {
        Quaternionf bow = new Quaternionf().rotateY((float) -Math.toRadians(hull.yaw()));
        return look.places().stream()
                .map(place -> {
                    Vector3f at = place.at();
                    Vector3f way = bow.transform(new Vector3f(place.way()));
                    Location feet = at(at.x, at.y, at.z);
                    feet.setDirection(new Vector(way.x, 0, way.z));
                    return new Footing(
                            feet,
                            place.eyes(),
                            place.entry(),
                            place.side(),
                            place.front(),
                            () -> at(at.x, at.y, at.z).toVector());
                })
                .toList();
    }

    /** Whether the oars go into the water in this tick. */
    boolean pulls() {
        double before = stroke - row();
        return Math.floor(stroke / (Math.PI * 2)) > Math.floor(before / (Math.PI * 2));
    }

    /** How far the oars turn in a tick, in radians; a long boat has long oars and needs fewer strokes. */
    private double row() {
        return Math.abs(hull.ahead()) * (boat == Boat.SMOCZA ? 0.3 : 0.55) + (Math.abs(hull.spin()) > 0.4 ? 0.06 : 0);
    }

    private Quaternionf motion(BoatLook.Motion motion) {
        Quaternionf own = new Quaternionf();
        double rows = Math.min(1, Math.abs(hull.ahead()) / Math.max(0.05, speed) * 1.6) * swing;
        return switch (motion) {
            case STILL, FOAM -> own;
            case SAIL -> own.rotateY((float) Math.toRadians(sail));
            case RUDDER ->
                own.rotateY((float) Math.toRadians(Math.clamp(hull.spin() * 14, -40, 40) + 3 * Math.sin(ticks * 0.05)))
                        .rotateX(-0.42f);
            case WHEEL -> own.rotateX((float) Math.toRadians(roll));
            case SCREW -> own.rotateZ((float) Math.toRadians(screw));
            case FLAG -> {
                // The faster the boat, the faster it flutters.
                double wind = ticks * 0.13 + flown;
                yield own.rotateY((float) (0.12 + 0.2 * Math.sin(wind) + 0.1 * Math.sin(wind * 2.4)));
            }
            case RADAR -> own.rotateY((float) (ticks * 0.06));
            // The blade goes back in the water and forward over it.
            case OAR_LEFT -> oar(own, 1, rows);
            case OAR_RIGHT -> oar(own, -1, rows);
        };
    }

    private Quaternionf oar(Quaternionf own, int side, double rows) {
        double swing = Math.sin(stroke) * 0.55 * rows;
        double dip = -0.3 - (Math.cos(stroke) * 0.15 + 0.03) * rows;
        return own.rotateY((float) (side * (swing - 0.12))).rotateZ((float) (side * dip));
    }

    /** Puts a player into a seat; false if that did not work. */
    boolean board(Player player, int seat) {
        riders[seat] = player.getUniqueId();
        if (!sit(player, seat)) {
            unboard(player);
            return false;
        }
        return true;
    }

    private boolean sit(Player player, int seat) {
        seating = true;
        try {
            return seats[seat].addPassenger(player);
        } finally {
            seating = false;
        }
    }

    /** Whether somebody is being put into a seat right now. */
    boolean seating() {
        return seating;
    }

    /** Takes a player out of the seat; where they stand then is up to the caller. */
    void unboard(Player player) {
        for (int i = 0; i < riders.length; i++) {
            if (player.getUniqueId().equals(riders[i])) {
                riders[i] = null;
                seats[i].removePassenger(player);
            }
        }
    }

    /**
     * Whether the clicks of a player land on this boat or go past it. The server forgets it when the player has been far away for a
     * moment, so for whoever sits in a boat it has to be asked again and again.
     */
    void clickable(Player player, boolean on) {
        for (Interaction box : boxes) {
            if (on) {
                player.showEntity(plugin, box);
            } else if (player.canSee(box)) {
                player.hideEntity(plugin, box);
            }
        }
    }

    /** How far away it is for a player who points at it, whatever part of it that is; nothing if they look past it. */
    OptionalDouble seen(Location eye) {
        Vector way = eye.getDirection();
        return hull.seen(
                new Vector3d(eye.getX(), eye.getY() - WATER, eye.getZ()),
                new Vector3d(way.getX(), way.getY(), way.getZ()),
                look.rail());
    }

    boolean aboard(Player player) {
        return Arrays.asList(riders).contains(player.getUniqueId());
    }

    boolean seated(Player player) {
        return seats[seat(player.getUniqueId())].getPassengers().contains(player);
    }

    /** Puts a player back who fell out of the seat by a mistake of the game. */
    void seatAgain(Player player) {
        sit(player, seat(player.getUniqueId()));
    }

    private int seat(UUID rider) {
        for (int i = 0; i < riders.length; i++) {
            if (rider.equals(riders[i])) {
                return i;
            }
        }
        throw new IllegalStateException("not aboard");
    }

    boolean isSeat(Entity entity) {
        return Arrays.asList(seats).contains(entity);
    }

    boolean isBox(Entity entity) {
        return entity instanceof Interaction && Arrays.asList(boxes).contains(entity);
    }

    /** The first seat nobody sits in; the captain's is only for the owner. */
    Optional<Integer> free(UUID player) {
        if (player.equals(owner)) {
            return riders[0] == null ? Optional.of(0) : Optional.empty();
        }
        for (int i = 1; i < riders.length; i++) {
            if (riders[i] == null) {
                return Optional.of(i);
            }
        }
        return Optional.empty();
    }

    Optional<Player> captain() {
        return Optional.ofNullable(riders[0]).map(plugin.getServer()::getPlayer);
    }

    List<Player> crew() {
        return Stream.of(riders)
                .filter(Objects::nonNull)
                .map(plugin.getServer()::getPlayer)
                .filter(Objects::nonNull)
                .toList();
    }

    /** Whether the entities are still there; a chunk that went away takes them along. */
    boolean whole() {
        return Stream.concat(pieces.stream(), Stream.of(seats)).noneMatch(Entity::isDead);
    }

    Location middle() {
        return new Location(world, hull.x(), WATER, hull.z());
    }

    int age() {
        return ticks;
    }

    void remove() {
        trophies.forEach(one -> one.display.remove());
        mascots.forEach(mascot -> mascot.body.remove());
        if (flag != null) {
            flag.remove();
        }
        Stream.of(seats).forEach(Entity::eject);
        Stream.concat(Stream.concat(pieces.stream(), Stream.of(seats)), Stream.of(boxes))
                .forEach(Entity::remove);
    }
}
