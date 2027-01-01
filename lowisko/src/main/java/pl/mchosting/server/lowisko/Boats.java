package pl.mchosting.server.lowisko;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Input;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.block.Block;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDismountEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import pl.mchosting.server.api.UnderConstruction;

/** The boats of the players: how they sail, what they look like and how one fishes from them. */
final class Boats implements Part, Deck, Listener {

    /** So far from an empty boat its owner has left it for good; it may lie at a pier they still have to walk to. */
    private static final double LEFT = 70;

    /** An own boat that is so near, in blocks, is one step away: a click with it in the hand leads into it. */
    private static final double STEP = 6;

    /** So high over the water an arrow shows the own boat, unless the boat is lower. */
    private static final double MARK = 3.4;

    /** So far away, in blocks, one sees how the own boat comes up. */
    private static final double SEEN = 24;

    /** Whoever is so near to their boat goes aboard if it cannot come any nearer. */
    private static final double NEAREST = 16;

    /** Ticks between two clicks, at the most, while somebody only holds the mouse button down. */
    private static final int PRESSED = 6;

    /** Ticks in which the owner of a boat that waits farther away sees a light above it. */
    private static final int BEACON = 20 * 8;

    /** Ticks for the second click that calls the tug. */
    private static final int SURE = 60;

    /** Before so many ticks are over the clock is sent again: a line above the hotbar fades by itself. */
    private static final int FADES = 30;

    /** So many ticks after somebody has sat down their game is kept from saying in English how to stand up again. */
    private static final int HUSH = 4;

    /** Ticks a key is held until the line comes in: less is a slip of the finger. */
    private static final int PUSH = 8;

    /** Blocks a tick a big fish makes with a boat. */
    private static final double TOW = 0.35;

    /** So much faster a boat turns that turns nearly on the spot, see {@link Trait#START}. */
    private static final double PIROUETTE = 2;

    private static final String STEP_IN = "<yellow>Kliknij łódkę prawym<white>, żeby wsiąść.";

    private static final String TUG = "<yellow>Kliknij jeszcze raz, a holownik zabierze Cię do Portu.";

    /** The tug does not carry fish to the market for nothing: of those without a star it takes every so many. */
    private static final int FEE = 2;

    /** Whoever only sits there this long, in ticks, does not count as one of the crew any more, see {@link Crew}. */
    private static final int IDLE = 5 * 60 * 20;

    /** Ticks until a boat that is far enough from its berth is brought to the sea once more, if it did not work. */
    private static final int LEAVES = 60;

    /** After the captain has let the keys go, others have to wait this long, in ticks, before the boat listens to them. */
    private static final int CAPTAIN = 20;

    /** The crew reads at most this often, in ticks, that it sails together. */
    private static final int TOLD = 10 * 60 * 20;

    /** The owner can let somebody in who knocks from so far away, in blocks. */
    private static final double NEAR = 48;

    /** Whoever was let in and stands so near sits down at once. */
    private static final double BESIDE = 16;

    /** The sea hurts nobody here, so a reach over the rail is worth more than the usual three blocks. */
    private static final double REACH = 3;

    /** So near a big fish has to be until the sonar calls, in blocks. */
    private static final double LOUD = 110;

    /** So far a hand goes with it, in blocks from the eyes. */
    private static final double ARM = 3 + REACH;

    /** What this part knows about a player. */
    private static final class Sailor {
        private Vessel vessel;

        /** What decides how the boat of the player looks and sails, to see when something of it changes. */
        private Boat boat;

        private Dress dress;
        private int wind;
        private int speed;
        private boolean line;

        /** When the player has done something aboard: come in, cast, fought or steered. */
        private int active;

        /** When they have to be out of the boat at the latest, whatever they do; 0 if they may stay. */
        private int leaves;

        private int asked = -1000;
        private int warned = -1000;

        /** The current at the end of the map has turned them round, and they have not come back from there yet. */
        private boolean turned;

        private int quiet;

        /** What is written above the hotbar, and what the clock beside it shows; nothing while the boat stands. */
        private Component words = Component.empty();

        private Dial dial;

        /** Until when {@link #HUSH} lasts. */
        private int hush;

        private boolean taught;
        private final Sprint sprint = new Sprint();

        /** The space bar was down in the last tick. */
        private boolean space;

        /** When they have clicked last with the boat in the hand. */
        private int clicked = -1000;

        /** They have another boat now, and it comes to them as soon as they look at the world again. */
        private boolean brings;

        /** It is a new one. */
        private boolean bought;

        /** Shows them where their boat is, until {@link #dark}. */
        private Display beacon;

        private int dark;
    }

    /** Somebody who is put back by the anticheat lands on their boat or at most so far from it, in blocks. */
    private static final double SETBACK = 2;

    private final LowiskoPlugin game;
    private final NamespacedKey reach;
    private final Map<UUID, Sailor> sailors = new HashMap<>();
    private final Map<UUID, Vessel> fleet = new HashMap<>();

    /** Who asks whom to come aboard; kept for as long as the owner of the boat plays. */
    private final Map<UUID, Guests> guests = new HashMap<>();

    /** The boats of those who race right now, see {@link Races}; the own boat of a player is never among them. */
    private final Map<UUID, Vessel> lent = new HashMap<>();

    private World world;
    private Depths depths;
    private Pilot pilot;
    private Feats feats;
    private Drowning drowning;
    private int ticks;

    /** Who is taken out of a boat by this class right now, so that nothing stops it. */
    private UUID moving;

    /** The boats are being moved right now, see {@link #onCarried}. */
    private boolean carrying;

    /** Whoever steers the boat that is moved right now instead of its captain; null most of the time. */
    private Player helmsman;

    Boats(LowiskoPlugin game) {
        this.game = game;
        this.reach = new NamespacedKey(game, "siegniecie");
    }

    @Override
    public void open(World world) {
        this.world = world;
        this.depths = new Depths(world);
        this.pilot = new Pilot(game, world, depths);
        this.feats = new Feats(game, this, depths);
        this.drowning = new Drowning(game, this, world, depths);
    }

    @Override
    public void join(Player player, Journal journal) {
        sailors.put(player.getUniqueId(), new Sailor());
        var range = player.getAttribute(Attribute.ENTITY_INTERACTION_RANGE);
        if (range != null) {
            range.removeModifier(reach);
            range.addTransientModifier(new AttributeModifier(reach, REACH, AttributeModifier.Operation.ADD_NUMBER));
        }
    }

    @Override
    public void leave(Player player) {
        Sailor sailor = sailors.get(player.getUniqueId());
        if (sailor == null) {
            return;
        }
        if (sailor.vessel != null) {
            leaveSeat(player);
        }
        takeBack(player);
        darken(sailor);
        drowning.leave(player);
        sailors.remove(player.getUniqueId());
        guests.remove(player.getUniqueId());
        Vessel own = fleet.get(player.getUniqueId());
        if (own != null) {
            scrap(own);
        }
        pilot.forget(player.getUniqueId());
        var range = player.getAttribute(Attribute.ENTITY_INTERACTION_RANGE);
        if (range != null) {
            range.removeModifier(reach);
        }
    }

    @Override
    public void close() {
        sailors.values().forEach(Boats::darken);
        List.copyOf(fleet.values()).forEach(Vessel::remove);
        fleet.clear();
        List.copyOf(lent.values()).forEach(Vessel::remove);
        lent.clear();
        if (pilot != null) {
            drowning.close();
        }
    }

    // ---------------------------------------------------------------- sailing

    @Override
    public void tick() {
        ticks++;
        apart();
        for (Vessel vessel : List.copyOf(fleet.values())) {
            Player owner = game.getServer().getPlayer(vessel.owner);
            List<Player> crew = vessel.crew();
            boolean waits = vessel.moored() && crew.isEmpty();
            if (owner == null || crew.isEmpty() && left(vessel, owner) || !vessel.whole() && !waits || lost(vessel)) {
                scrap(vessel);
            } else if (vessel.whole()) {
                sail(vessel, crew);
            } else if (ticks % 20 == 0) {
                // The land was forgotten for a while and the boat at its berth with it.
                again(owner);
            }
        }
        lent.values().stream().filter(Vessel::whole).forEach(vessel -> sail(vessel, vessel.crew()));
    }

    /** Puts the boat of a player to its berth again, if the land there is loaded. */
    private void again(Player owner) {
        double x = owner.getX();
        int middle = Lagoon.middle(Lagoon.number(x));
        pilot.berth(owner.getUniqueId(), x, owner.getZ())
                .filter(berth -> world.isChunkLoaded(
                        (int) (middle + berth.boatX(Berth.LONG)) >> 4, (int) Math.floor(berth.boatZ(Berth.LONG)) >> 4))
                .ifPresent(berth -> berthed(owner, game.journal(owner).orElseThrow(), middle, berth));
    }

    /**
     * Whether a boat without its captain cannot get back to its berth by itself, because it lies askew between the quays. It is there
     * again as soon as they want to go aboard.
     */
    private boolean lost(Vessel vessel) {
        if (!Lagoon.here(vessel.hull.x()) || vessel.moored() || vessel.captain().isPresent() || pilot.back(vessel)) {
            return false;
        }
        world.spawnParticle(Particle.SPLASH, vessel.middle(), 60, 2, 0.5, 2, 0);
        return true;
    }

    /** Whether the owner of an empty boat does not come back to it: in a settlement it waits as long as they are there. */
    private static boolean left(Vessel vessel, Player owner) {
        Location at = owner.getLocation();
        if (Lagoon.here(vessel.hull.x())) {
            return !Lagoon.here(at.getX()) || Lagoon.number(at.getX()) != Lagoon.number(vessel.hull.x());
        }
        return at.distanceSquared(vessel.middle()) > LEFT * LEFT;
    }

    /** Boats that touch push each other away softly; what lies at its berth stays there. */
    private void apart() {
        List<Vessel> all = List.copyOf(fleet.values());
        for (int i = 0; i < all.size(); i++) {
            for (int j = i + 1; j < all.size(); j++) {
                Hull one = all.get(i).hull;
                Hull other = all.get(j).hull;
                double x = one.x() - other.x();
                double z = one.z() - other.z();
                double room = all.get(i).look.room() + all.get(j).look.room();
                double away = Math.hypot(x, z);
                if (all.get(i).dive.down() || all.get(j).dive.down()) {
                    continue; // one is under the other
                }
                if (all.get(i).under() || all.get(j).under()) {
                    continue; // it would keep all the pushes and jump away with them as soon as it is up
                }
                if (away < room && away > 0.01 && one.near(other, Slipway.BESIDE / 2)) {
                    double push = (room - away) / room * 0.03 / away;
                    if (!all.get(i).moored()) {
                        one.nudge(x * push, z * push);
                    }
                    if (!all.get(j).moored()) {
                        other.nudge(-x * push, -z * push);
                    }
                }
            }
        }
    }

    private void sail(Vessel vessel, List<Player> crew) {
        if (vessel.rising.on()) {
            Feats.rises(vessel, vessel.rise());
            Player owner = game.getServer().getPlayer(vessel.owner);
            if (!vessel.rising.on()
                    && owner != null
                    && !aboard(owner)
                    && vessel.hull.over(owner.getX(), owner.getZ(), STEP)) {
                tell(owner, STEP_IN);
            }
            return;
        }
        if (vessel.sinking.on()) {
            carrying = true;
            try {
                vessel.founder();
            } finally {
                carrying = false;
            }
            drowning.tick(vessel, crew);
            return;
        }
        boolean fight = crew.stream().anyMatch(this::busy);
        boolean line = crew.stream().anyMatch(rider -> sailors.get(rider.getUniqueId()).line);
        singers(vessel, crew);
        boolean fishing = line || fight;
        boolean settled = Lagoon.here(vessel.hull.x());
        Hull.Helm helm = hand(vessel, crew, !fishing && !settled);
        vessel.pushing = line && helm.steers() ? vessel.pushing + 1 : 0;
        if (vessel.pushing > PUSH && !fight) {
            crew.forEach(rider -> game.angler(rider).ifPresent(Angler::reelIn));
        }
        Pilot.Order order = settled && (vessel.moored() || !fishing)
                ? pilot.order(vessel, fishing ? Hull.Helm.NONE : helm)
                : new Pilot.Order.Steer(helm);
        boolean steered = order instanceof Pilot.Order.Steer && !fishing;
        if (!vessel.lent) {
            feats.tick(vessel, crew, space(vessel) && steered, steered && helm.power() > 0);
        }
        if (order instanceof Pilot.Order.Steer(Hull.Helm wished)) {
            order = new Pilot.Order.Steer(sprint(vessel, wished, !fishing));
        }
        carrying = true;
        try {
            switch (order) {
                case Pilot.Order.Steer steer -> vessel.tick(steer.helm(), fishing);
                case Pilot.Order.Lead lead -> vessel.lead(lead.pose());
                case Pilot.Order.Rest rest -> vessel.rest();
            }
        } finally {
            carrying = false;
        }
        if (settled) {
            if (pilot.landed(vessel)) {
                welcome(vessel, crew);
            } else if (pilot.left(vessel)) {
                toSea(vessel, crew);
            }
        } else if (!vessel.lent) {
            Optional<Edge> edge = Edge.at(vessel.hull.x(), vessel.hull.z(), vessel.boat);
            Player steers = helmsman != null ? helmsman : vessel.captain().orElse(null);
            crew.stream()
                    .filter(rider -> rider.getUniqueId().equals(vessel.owner) || rider.equals(helmsman))
                    .forEach(rider -> {
                        turnRound(rider, edge.filter(one -> rider.equals(steers) && helm.steers()));
                        edge.filter(one -> one.ends() || vessel.peril.quiet()).ifPresent(one -> warn(one, rider));
                    });
            if (steers != null) {
                drowning.watch(vessel, crew, steers, fishing ? Hull.Helm.NONE : helm);
            } else {
                // Whoever it swam after has got out.
                drowning.forget(vessel);
            }
        }
        if (!vessel.moored()) {
            Wake.of(vessel, crew.isEmpty());
        }
    }

    /** The boat lies at its berth again, and everybody goes ashore. */
    private void welcome(Vessel vessel, List<Player> crew) {
        for (Player rider : crew) {
            boolean captain = rider.getUniqueId().equals(vessel.owner);
            ashore(rider);
            game.cheers()
                    .word(
                            rider,
                            "<#8dff6b><b>Zacumowano!",
                            captain ? "<white>Twoja łódka czeka tu na Ciebie" : "<white>Witaj w osadzie",
                            50);
        }
    }

    /** A few boat lengths from its berth a boat is on the sea near the port, with everybody in it. */
    private void toSea(Vessel vessel, List<Player> crew) {
        if (ticks < vessel.leaves) {
            return;
        }
        // The land there has to be loaded first, and somebody who holds a line now may have let it go then.
        vessel.leaves = ticks + LEAVES;
        Player captain = vessel.captain().orElse(null);
        if (captain == null) {
            return;
        }
        if (crew.stream().anyMatch(this::busy)) {
            tell(captain, "<yellow>Najpierw wyciągnijcie rybę.");
            return;
        }
        world.playSound(captain.getLocation(), Sound.BLOCK_BELL_USE, SoundCategory.PLAYERS, 1, 1.3f);
        world.spawnParticle(Particle.SPLASH, vessel.middle(), 60, 2, 0.5, 2, 0);
        crew.forEach(game.portals()::veil);
        UUID id = captain.getUniqueId();
        Isle.Dock out = Ports.OUT;
        game.kept().around(out.boatX(), out.boatZ(), 16, () -> {
            Player here = game.getServer().getPlayer(id);
            boolean goes = here != null && game.isPlaying(id) && Lagoon.here(here.getX()) && ferry(here, out);
            for (Player rider : crew) {
                if (goes) {
                    game.portals().through(rider, "<#ffd36b>Morze koło Portu", 40);
                } else {
                    game.portals().lift(rider);
                }
            }
        });
    }

    /** Whether the captain has pressed the space bar just now; holding it does nothing more. */
    private boolean space(Vessel vessel) {
        return vessel.captain()
                .filter(captain -> {
                    Sailor sailor = sailors.get(captain.getUniqueId());
                    boolean before = sailor.space;
                    sailor.space = captain.getCurrentInput().isJump();
                    return sailor.space && !before;
                })
                .isPresent();
    }

    /** The captain may tap the key for it, see {@link Sprint}. Without another key the boat goes where they look. */
    private Hull.Helm sprint(Vessel vessel, Hull.Helm helm, boolean clear) {
        Player captain = vessel.captain().orElse(null);
        vessel.sprints = false;
        if (captain == null || vessel.lent) {
            return helm;
        }
        Sprint sprint = sailors.get(captain.getUniqueId()).sprint;
        int seconds =
                game.journal(captain).map(journal -> journal.value(Skill.ZRYW)).orElse(0);
        Input keys = captain.getCurrentInput();
        if (sprint.tick(seconds, vessel.boat.trait.takesSpace() ? keys.isSprint() : keys.isJump(), clear)) {
            vessel.sprint();
            Wake.sprint(vessel);
        }
        vessel.sprints = sprint.on();
        return vessel.sprints && !helm.steers() ? Hull.Helm.ahead(captain.getYaw()) : helm;
    }

    /**
     * What the boat has to do: what its captain wants, always. Somebody else steers only if the owner has allowed it, see
     * {@link Rights}, while the captain sits there and holds no key.
     *
     * @param clear nobody fishes, or the first key of a guest would bring in the lines of everybody
     */
    private Hull.Helm hand(Vessel vessel, List<Player> crew, boolean clear) {
        helmsman = null;
        Player captain = vessel.captain().orElse(null);
        if (captain == null || vessel.held) {
            return Hull.Helm.NONE;
        }
        Hull.Helm own = helm(vessel, captain);
        if (own.steers()) {
            vessel.steered = ticks;
            sailors.get(captain.getUniqueId()).active = ticks;
            return own;
        }
        if (vessel.lent || !clear || ticks - vessel.steered < CAPTAIN) {
            return own;
        }
        for (Player rider : crew) {
            Hull.Helm theirs = helm(vessel, rider);
            if (!rider.equals(captain) && theirs.steers() && may(vessel, rider, Rights.Doing.STEROWAC)) {
                sailors.get(rider.getUniqueId()).active = ticks;
                helmsman = rider;
                return theirs;
            }
        }
        return own;
    }

    /** Whether the owner of a boat lets somebody do something on it. */
    private boolean may(Vessel vessel, Player rider, Rights.Doing doing) {
        UUID id = rider.getUniqueId();
        return id.equals(vessel.owner)
                || vessel.lent
                || rights(vessel).may(doing, game.crews().kin(vessel.owner, id));
    }

    /** The table of the owner of a boat. A boat is only there while its owner plays. */
    private Rights rights(Vessel vessel) {
        return Optional.ofNullable(game.getServer().getPlayer(vessel.owner))
                .flatMap(game::journal)
                .map(journal -> journal.rights)
                .orElseGet(Rights::new);
    }

    /** Counts who of the crew of the owner is aboard and does something: some upgrades of a crew need two of them. */
    private void singers(Vessel vessel, List<Player> crew) {
        if (vessel.lent) {
            return;
        }
        int before = vessel.singers;
        int count = 0;
        for (Player rider : crew) {
            Sailor sailor = sailors.get(rider.getUniqueId());
            if (game.angler(rider).filter(Angler::fights).isPresent()) {
                sailor.active = ticks;
            }
            if (ticks - sailor.active < IDLE && game.crews().together(vessel.owner, rider.getUniqueId())) {
                count++;
            }
        }
        vessel.singers = count;
        if (before < Perks.TOGETHER && count >= Perks.TOGETHER && ticks - vessel.told > TOLD) {
            vessel.told = ticks;
            game.crews().sailTogether(crew, vessel.owner);
        }
    }

    private static Hull.Helm helm(Vessel vessel, Player captain) {
        Input keys = captain.getCurrentInput();
        return Hull.Helm.of(
                keys.isForward(),
                keys.isBackward(),
                keys.isLeft(),
                keys.isRight(),
                captain.getYaw(),
                vessel.hull.yaw());
    }

    /** Whether a player cannot do anything else right now: they fight with a fish, or their boat goes down. */
    private boolean busy(Player player) {
        return sinks(player)
                || game.angler(player)
                        .filter(angler -> angler.busy() || angler.away())
                        .isPresent();
    }

    private boolean sinks(Player player) {
        return vessel(player).filter(vessel -> vessel.sinking.on()).isPresent();
    }

    /**
     * At the end of the map the current turns the boat round. The bow goes where the one who steers looks, so without their eyes it
     * would only stand there for as long as they hold W.
     *
     * @param edge where they steer the boat into right now, if there is something
     */
    private void turnRound(Player steers, Optional<Edge> edge) {
        Sailor sailor = sailors.get(steers.getUniqueId());
        if (edge.isEmpty()) {
            sailor.turned = false;
        } else if (edge.get().ends() && edge.get().depth() > Edge.TURNS && !sailor.turned && !busy(steers)) {
            sailor.turned = true;
            float back = edge.get().back();
            if (Math.abs(Math.IEEEremainder(steers.getYaw() - back, 360)) > 60) {
                steers.setRotation(back, Math.clamp(steers.getPitch(), -10, 20));
                world.playSound(steers, Sound.ENTITY_PLAYER_SPLASH_HIGH_SPEED, SoundCategory.PLAYERS, 0.4f, 0.8f);
            }
        }
    }

    /** The current turns the boat back: says why, and which boat helps. */
    private void warn(Edge edge, Player captain) {
        Sailor sailor = sailors.get(captain.getUniqueId());
        if (edge.depth() < 0.12 || ticks - sailor.warned < 160 || busy(captain)) {
            return;
        }
        sailor.warned = ticks;
        Optional<Water> water = edge.water();
        if (water.isEmpty()) {
            game.cheers().word(captain, "<#8fe9ff><b>Koniec mapy!", "<white>" + edge.words(), 70);
            return;
        }
        Boat helps = Edge.helps(water.get());
        boolean has = game.journal(captain)
                .filter(journal -> journal.boats.stream().anyMatch(boat -> boat.sails(water.get())))
                .isPresent();
        game.cheers()
                .word(
                        captain,
                        water.get().says(water.get().hard),
                        has
                                ? "<white>Popłyń tu swoją mocniejszą łódką."
                                : "<white>Tu da radę <#ffd36b>" + helps.label + "</#ffd36b> ze szkutni.",
                        70);
    }

    // ---------------------------------------------------------------- the deck

    @Override
    public boolean aboard(Player player) {
        return vessel(player).isPresent();
    }

    /** Where no boat can float. */
    Hull.Land land() {
        return depths;
    }

    /** All boats in the water. */
    List<Vessel> afloat() {
        return List.copyOf(fleet.values());
    }

    /** Whether the player is under the water with a submarine. */
    boolean below(Player player) {
        return vessel(player).filter(vessel -> vessel.dive.below()).isPresent();
    }

    /** The boat of their own that a player steers. */
    Optional<Vessel> steered(Player player) {
        return vessel(player).filter(vessel -> vessel.owner.equals(player.getUniqueId()) && !vessel.lent);
    }

    /** Whether a player sits in the boat of somebody else, who is the one that steers. */
    boolean guest(Player player) {
        return vessel(player)
                .filter(vessel -> !vessel.lent && !vessel.owner.equals(player.getUniqueId()))
                .isPresent();
    }

    /** The berth of a boat in a settlement; nothing out on the sea. */
    Optional<Berth> berth(Vessel vessel) {
        Hull hull = vessel.hull;
        return Lagoon.here(hull.x()) ? pilot.berth(vessel.owner, hull.x(), hull.z()) : Optional.empty();
    }

    /** Where the boat in which a player sits has to go from its berth to be on the sea. */
    Optional<Location> line(Player player) {
        return vessel(player).flatMap(this::berth).map(berth -> {
            double[] at = berth.at(Berth.LINE);
            return new Location(
                    world, Lagoon.middle(Lagoon.number(player.getX())) + at[0], Vessel.WATER, at[1], berth.yaw(), 0);
        });
    }

    /** How the boat lies in which a player sits; only in the harbour of a settlement that is more than one thing. */
    Tour.Lies lies(Player player) {
        return vessel(player)
                .map(vessel ->
                        vessel.moored() ? Tour.Lies.MOORED : pilot.leads(vessel) ? Tour.Lies.LED : Tour.Lies.FREE)
                .orElse(Tour.Lies.FREE);
    }

    /** What the own boat of a player does while they stand on land. */
    Tour.Own own(Player player) {
        Vessel own = fleet.get(player.getUniqueId());
        if (own == null || aboard(player)) {
            return Tour.Own.AWAY;
        }
        return own.rising.on() && own.hull.over(player.getX(), player.getZ(), SEEN)
                ? Tour.Own.RISES
                : own.hull.over(player.getX(), player.getZ(), STEP) ? Tour.Own.NEAR : Tour.Own.FAR;
    }

    /** Over that end of the own boat of a player that is nearer to them: the mast stands in the middle. */
    Optional<Location> mark(Player player) {
        return Optional.ofNullable(fleet.get(player.getUniqueId())).map(own -> {
            double[] end = own.hull.end(player.getX(), player.getZ());
            Location at = own.middle();
            return new Location(at.getWorld(), end[0], at.getY() + Math.min(MARK, own.look.height()), end[1]);
        });
    }

    /** Where a player can stand on the boat they sit in and fight with a fish; nowhere for somebody on land. */
    List<Footing> footings(Player player) {
        return vessel(player).map(Vessel::footings).orElse(List.of());
    }

    /** Everybody who sits in the same boat, or the player alone. */
    List<Player> mates(Player player) {
        return vessel(player).map(Vessel::crew).orElse(List.of(player));
    }

    /** The animals on their boat are glad about a fish. */
    void enjoy(Player player) {
        vessel(player).ifPresent(Vessel::cheer);
    }

    /** The player strokes an animal on the boat; false if they look at none. */
    boolean pat(Player player) {
        return vessel(player).filter(one -> one.pat(player)).isPresent();
    }

    /** A player stands up on their boat to fight with a fish: nobody else may be there then. */
    void makeWay(Player player, Location feet) {
        vessel(player).ifPresent(vessel -> vessel.makeWay(player, feet));
    }

    /**
     * The player sits again.
     *
     * @param now they see that already, and nothing may leap through their eyes
     */
    void settleDown(Player player, boolean now) {
        vessel(player).ifPresent(vessel -> vessel.settleDown(now));
    }

    /** Whether a player sits so high, or so deep, in their ship that its side hides a float on the water. */
    boolean hides(Player player) {
        return vessel(player).filter(vessel -> Pennant.needed(vessel.boat)).isPresent();
    }

    @Override
    public double blocks(Player player, double towards) {
        return vessel(player)
                .map(vessel -> vessel.blocks(player.getUniqueId(), towards))
                .orElse(0.0);
    }

    /** The boat a player sits in. */
    private Optional<Vessel> vessel(Player player) {
        return Optional.ofNullable(sailors.get(player.getUniqueId())).map(sailor -> sailor.vessel);
    }

    @Override
    public void hold(Player player) {
        line(player, true);
        Sailor sailor = sailors.get(player.getUniqueId());
        if (sailor != null) {
            sailor.active = ticks;
        }
    }

    @Override
    public void free(Player player) {
        line(player, false);
    }

    private void line(Player player, boolean out) {
        Sailor sailor = sailors.get(player.getUniqueId());
        if (sailor != null) {
            sailor.line = out;
        }
    }

    @Override
    public void tow(Player player, double x, double z, double strength) {
        vessel(player).ifPresent(vessel -> vessel.tow(x, z, Math.clamp(strength, 0, 1) * TOW));
    }

    @Override
    public boolean broadside(Player player) {
        return vessel(player).filter(Vessel::broadside).isPresent();
    }

    @Override
    public boolean above(double x, double z, double room) {
        return fleet.values().stream().anyMatch(vessel -> vessel.hull.over(x, z, room));
    }

    // ---------------------------------------------------------------- in and out

    @Override
    public void tick(Player player, Journal journal) {
        Sailor sailor = sailors.get(player.getUniqueId());
        drowning.tick(player, journal);
        Dress dress = Dress.of(journal, journal.boat);
        int wind = journal.level(Skill.WIATR);
        if (journal.boat != sailor.boat || wind != sailor.wind || !dress.equals(sailor.dress)) {
            sailor.brings |= sailor.boat != null && journal.boat != sailor.boat;
            sailor.boat = journal.boat;
            sailor.dress = dress;
            sailor.wind = wind;
            player.getInventory().setItem(Hotbar.BOAT, item(journal));
            refit(player, journal);
        }
        journal.mates = sailor.vessel != null
                        && !sailor.vessel.lent
                        && game.crews().together(sailor.vessel.owner, player.getUniqueId())
                ? sailor.vessel.singers
                : 0;
        if (journal.speed(journal.boat) != sailor.speed) {
            sailor.speed = journal.speed(journal.boat);
            Vessel own = fleet.get(player.getUniqueId());
            if (own != null && own.boat == journal.boat) {
                tune(own, journal);
            }
        }
        if (sailor.brings && player.getOpenInventory().getType() == InventoryType.CRAFTING && !busy(player)) {
            bring(player, journal, sailor.bought);
            sailor.brings = false;
            sailor.bought = false;
        }
        if (sailor.beacon != null && ticks >= sailor.dark) {
            darken(sailor);
        }
        if (sailor.vessel == null) {
            if (!fleet.containsKey(player.getUniqueId())) {
                if (!Lagoon.here(player.getX())) {
                    pilot.forget(player.getUniqueId());
                } else if (ticks % 10 == 0 && game.homes().waits(player)) {
                    again(player);
                }
            }
            return;
        }
        if (ticks % 5 == 0) {
            pastBoats(player);
        }
        if (sailor.leaves > 0 && (ticks >= sailor.leaves || !busy(player))) {
            setAshore(sailor.vessel, player, PUT_ASHORE);
            return;
        }
        if (!sailor.vessel.seated(player)) {
            sailor.vessel.seatAgain(player);
            sailor.hush = ticks + HUSH;
        }
        if (ticks <= sailor.hush && ticks >= sailor.quiet) {
            player.sendActionBar(Component.empty());
        }
        if (!sailor.vessel.lent
                && !sailor.line
                && !busy(player)
                && !game.keepsakes().holds(player)
                && !game.lessons().points(player)) {
            if (ticks % 5 == 0 && ticks >= sailor.quiet) {
                sailor.words = Texts.text(reading(player, journal, sailor.vessel));
                write(player, sailor);
            } else if (ticks % 2 == 0 && !Objects.equals(sailor.dial, dial(player, sailor))
                    || ticks % FADES == 0 && sailor.dial != null) {
                write(player, sailor);
            }
        }
    }

    /** The clock for the speed; nothing while the boat stands, and for whoever has no pictures of it. */
    private static Dial dial(Player player, Sailor sailor) {
        return sailor.vessel == null ? null : dial(player, sailor.vessel);
    }

    static Dial dial(Player player, Vessel vessel) {
        Dial dial = Dial.of(vessel.hull.pace(), vessel.speed);
        return dial.knots() == 0 || !player.hasResourcePack() ? null : dial;
    }

    /** Writes what a player reads aboard. */
    private void write(Player player, Sailor sailor) {
        Dial dial = dial(player, sailor);
        sailor.dial = dial;
        player.sendActionBar(dial == null ? sailor.words : Texts.clock(sailor.words, dial));
    }

    /** The sonar calls faster the nearer the big fish is; from far away it only shows the arrow. */
    private void ping(Player player, double away) {
        if (away > LOUD) {
            return;
        }
        int every = Math.clamp(5 * Math.round(away / 14), 10, 60);
        if (ticks % every == 0) {
            player.playSound(player, Sound.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 0.25f, 1.6f);
        }
    }

    /** What is written above the hotbar: in a harbour sometimes what the pilot says. */
    private String reading(Player player, Journal journal, Vessel vessel) {
        Optional<String> pilots = Lagoon.here(vessel.hull.x())
                ? pilot.words(vessel, player.getUniqueId().equals(vessel.owner))
                : Optional.empty();
        return pilots.orElseGet(() -> instruments(player, journal, vessel));
    }

    /** What the captain and the crew read while they sail. */
    private String instruments(Player player, Journal journal, Vessel vessel) {
        Hull hull = vessel.hull;
        Journal owner = game.journal(Objects.requireNonNull(game.getServer().getPlayer(vessel.owner)))
                .orElse(journal);
        int level = owner.level(Upgrade.ECHOSONDA);
        Optional<Instruments.Fish> fish = level == 0
                ? Optional.empty()
                : game.shoal().near(hull.x(), hull.z(), Instruments.range(level)).stream()
                        .findFirst()
                        .map(shadow -> new Instruments.Fish(
                                level >= Instruments.NAMES ? shadow.giant().label : "wielka ryba",
                                shadow.x(),
                                shadow.z()));
        fish.ifPresent(found -> ping(player, Math.hypot(found.x() - hull.x(), found.z() - hull.z())));
        // An animal does not wait for ever; only for one more fish there has to be room.
        Optional<Errand> errand = game.strays().errand(player, journal);
        boolean full = journal.full()
                && errand.filter(task -> task.state() != Errand.State.CATCHES).isEmpty();
        Optional<Instruments.Fish> goal = Lagoon.here(hull.x())
                ? fish
                : (full ? fisherman(hull, vessel.boat) : Optional.<Instruments.Fish>empty())
                        .or(() -> errand.flatMap(task -> task.goal(hull.x(), hull.z())))
                        .or(() -> circle(vessel))
                        .or(() -> game.occasions().ahead(journal, vessel.boat, hull.x(), hull.z()))
                        // A good sonar nearly always hears a big fish somewhere, so everything else comes first.
                        .or(() -> Instruments.nearer(hull.x(), hull.z(), fish, birds(journal, hull, vessel.boat)));
        boolean captain = player.getUniqueId().equals(vessel.owner);
        // Nobody fishes below, so there it does not say how.
        boolean tips = captain && !vessel.dive.down();
        Map<Instruments.Part, String> parts = Instruments.parts(
                hull.x(),
                hull.z(),
                hull.yaw(),
                player.getYaw(),
                hull.pace(),
                journal.sights,
                goal,
                tips,
                player.hasResourcePack());
        if (level > 0 && goal.isEmpty()) {
            parts.put(Instruments.Part.SILENCE, "<#aeb9c7>Echosonda: cisza");
        }
        long flag = game.thieves().flag(player);
        if (flag > 0) {
            parts.put(Instruments.Part.FLAG, Instruments.black(flag));
        }
        if (captain) {
            Feats.words(vessel, vessel.crew().size()).ifPresent(words -> parts.put(Instruments.Part.FEAT, words));
        }
        if (captain && journal.can(Skill.ZRYW)) {
            parts.put(
                    Instruments.Part.SPRINT,
                    Instruments.sprint(
                            sailors.get(player.getUniqueId()).sprint,
                            vessel.boat.trait.takesSpace() ? "Ctrl" : "Spacja"));
        }
        return Instruments.line(parts);
    }

    /** Where all the fish can be sold: the nearest pier that the boat can sail to. */
    private static Optional<Instruments.Fish> fisherman(Hull hull, Boat boat) {
        return Sea.docks().stream()
                .filter(dock -> dock.island() != null && boat.sails(dock.island().water))
                .min(Comparator.comparingDouble(dock -> Math.hypot(dock.boatX() - hull.x(), dock.boatZ() - hull.z())))
                .map(dock -> new Instruments.Fish("Rybak", dock.boatX(), dock.boatZ()));
    }

    /** The groundbait of the captain, as long as the boat is not in it. */
    private Optional<Instruments.Fish> circle(Vessel vessel) {
        return game.groundbaits()
                .own(vessel.owner)
                .filter(patch -> !patch.over(vessel.hull.x(), vessel.hull.z()))
                .map(patch -> new Instruments.Fish("Twoja zanęta", patch.x(), patch.z()));
    }

    /** What the gull of {@link Skill#MEWA} has seen. */
    private Optional<Instruments.Fish> birds(Journal journal, Hull hull, Boat boat) {
        return Optional.of(journal)
                .filter(known -> known.can(Skill.MEWA))
                .flatMap(known -> game.birds().nearest(hull.x(), hull.z(), boat))
                .filter(flock -> !flock.over(hull.x(), hull.z()))
                .map(flock -> new Instruments.Fish("Ptaki", flock.x(), flock.z()));
    }

    /** The shipwright has worked: shows it on the boat, or takes the old boat away. */
    private void refit(Player player, Journal journal) {
        Vessel own = fleet.get(player.getUniqueId());
        if (own == null) {
            return;
        }
        if (own.boat == journal.boat) {
            tune(own, journal);
            own.fit(Dress.of(journal, own.boat));
        }
    }

    /** The house of a player stands somewhere else now, or it is their first one: their boat gets the berth that belongs to it. */
    void moved(Player player) {
        Vessel own = fleet.get(player.getUniqueId());
        if (own != null && Lagoon.here(own.hull.x())) {
            scrap(own);
        }
        pilot.forget(player.getUniqueId());
    }

    /** A player has bought a boat; it comes when they have closed the window. */
    void bought(Player player) {
        Sailor sailor = sailors.get(player.getUniqueId());
        sailor.brings = true;
        sailor.bought = true;
    }

    /** The boat that a player has bought or taken just now comes to them, so that they can try it out at once. */
    private void bring(Player player, Journal journal, boolean bought) {
        UUID id = player.getUniqueId();
        Boat boat = journal.boat;
        Location at = player.getLocation();
        boolean settlement = Lagoon.here(at.getX());
        Vessel own = fleet.get(id);
        boolean room = false;
        if (!aboard(player) && (own == null || own.crew().isEmpty())) {
            if (own != null && own.boat != boat) {
                scrap(own);
            }
            if (settlement) {
                room = pilot.berth(id, at.getX(), at.getZ()).isPresent();
                again(player);
            } else {
                List<Isle.Dock> docks = Sea.docks(at.getX()).stream()
                        .filter(dock -> Edge.at(dock.boatX(), dock.boatZ(), boat)
                                .flatMap(Edge::water)
                                .isEmpty())
                        .toList();
                Optional<Hull> pier = slipway(id, boat).pier(at.getX(), at.getZ(), docks);
                room = pier.isPresent();
                pier.ifPresent(place -> light(player, rise(player, journal, boat, place)));
            }
        }
        Delivery way = Delivery.of(aboard(player), settlement, room);
        if (bought) {
            game.cheers().say(player, "<#8fe9ff><b>" + boat.label, "<white>" + way.words, 90, Cheers.Size.BUILT);
        } else {
            tell(player, "<#8fe9ff>" + boat.label + "<white>: " + way.words);
        }
    }

    private static void tune(Vessel vessel, Journal journal) {
        vessel.speed = vessel.boat.speed / 20 * journal.speed(vessel.boat) / 100;
        // A long boat turns slowly, a small one nearly on the spot.
        vessel.turn = (6.4 - vessel.look.length() * 0.32) * journal.turning(vessel.boat) / 100;
        if (vessel.boat.trait == Trait.START) {
            vessel.turn *= PIROUETTE;
        }
    }

    /** What everybody aboard the boat a player sits in gives them for luck, see {@link Stat#ZALOGA}; 0 on land. */
    int cheer(Player player) {
        return vessel(player)
                .filter(vessel -> !vessel.lent)
                .flatMap(vessel -> Optional.ofNullable(game.getServer().getPlayer(vessel.owner))
                        .flatMap(game::journal)
                        .map(journal -> journal.cheer(vessel.crew().size(), vessel.singers)))
                .orElse(0);
    }

    private ItemStack item(Journal journal) {
        ItemStack item = Vessel.item(game, "lodka_" + journal.boat.id());
        Vessel.colour(item, journal.paintwork.colours(journal.boat));
        item.editMeta(meta -> {
            meta.customName(Texts.item("<#ffd36b><b>" + journal.boat.label));
            meta.lore(List.of(
                    Texts.item("<white>Kliknij przy wodzie: <gray>łódka wypływa"),
                    Texts.item("<white>Kliknij łódkę: <gray>wsiadasz"),
                    Texts.item("<white>Kliknij przy brzegu: <gray>wysiadasz"),
                    Texts.item("<white>Na morzu kliknij i po chwili znowu: <gray>holownik"),
                    Texts.item("<white>Lewy przycisk: <gray>trofea, zwierzaki, bonusy, załoga"),
                    Texts.item("<yellow>Kliknij ją w ekwipunku<white>: <gray>zmień łódkę")));
        });
        return item;
    }

    @Override
    public boolean click(Player player, Journal journal, int slot) {
        if (slot != Hotbar.BOAT) {
            return steps(player, player.getInventory().getItem(slot) != null);
        }
        Sailor sailor = sailors.get(player.getUniqueId());
        // Whoever holds the button down has not clicked again: else they would step in, out and in again.
        boolean held = ticks - sailor.clicked <= PRESSED;
        sailor.clicked = ticks;
        // Two clicks on the sea would call the tug: whoever is just being taught what the boat is would lose half of
        // the fish.
        if (held || busy(player) || sailor.vessel != null && game.lessons().teaches(player)) {
            return true;
        }
        if (sailor.vessel == null && Lagoon.here(player.getX())) {
            fetch(player);
        } else if (sailor.vessel == null && game.lessons().early(player, journal)) {
            game.cheers().word(player, "", "<yellow>Najpierw złów i sprzedaj ryby", 50);
        } else if (sailor.vessel == null) {
            launch(player, journal);
        } else if (sailor.vessel.moored()) {
            ashore(player);
        } else if (steered(player).isPresent() && Lagoon.here(player.getX()) && pilot.back(sailor.vessel)) {
            sailor.quiet = ticks;
        } else if (landing(sailor.vessel, player).isPresent()) {
            ashore(player);
        } else if (ticks - sailor.asked <= SURE) {
            int fee = fee(player, journal);
            if (towHome(player)) {
                charge(player, journal, fee);
            }
        } else {
            sailor.asked = ticks;
            int fee = fee(player, journal);
            tell(
                    player,
                    fee == 0
                            ? TUG
                            : "<yellow>Kliknij jeszcze raz: holownik zabierze Cię do Portu i weźmie za to " + fee + " "
                                    + Words.form(fee, "rybę", "ryby", "ryb") + ".");
        }
        return true;
    }

    /** The left button shows what hangs on the boat and who sails along. */
    @Override
    public boolean hit(Player player, Journal journal, int slot) {
        if (slot != Hotbar.BOAT) {
            return false;
        }
        if (!busy(player)) {
            game.trophies().show(player, TabWindow.Tab.TROFEA);
        }
        return true;
    }

    /**
     * How many fish the tug takes. Whoever still learns goes for nothing as long as the fish may be for the cook, but nobody brings
     * whole holds to the market like that.
     */
    private int fee(Player player, Journal journal) {
        boolean learns = game.lessons().guides(player) && Course.goesFree(journal);
        return learns
                ? 0
                : Math.ceilDiv(
                        (int) journal.net.stream().filter(fish -> !fish.star()).count(), FEE);
    }

    /** The tug takes its part. */
    private void charge(Player player, Journal journal, int fee) {
        if (fee == 0) {
            return;
        }
        take(player, journal, fee);
        player.sendMessage(Texts.text("<#8fe9ff>Holownik wziął za kurs " + fee + " "
                + Words.form(fee, "rybę", "ryby", "ryb") + ", " + (fee == 1 ? "najtańszą" : "te najtańsze")
                + ". <white>Resztę sprzedasz rybakowi."));
    }

    /** So many fish are gone, the cheapest first. */
    private void take(Player player, Journal journal, int count) {
        journal.net.stream()
                .filter(fish -> !fish.star())
                .sorted(Comparator.comparingLong(Catch::value))
                .limit(count)
                .toList()
                .forEach(journal.net::remove);
        game.save(player);
    }

    /** The boat of a captain has gone down: the sea takes as many fish as the tug would, so that nobody saves its fee like that. */
    int washes(Player captain) {
        Journal journal = game.journal(captain).orElseThrow();
        int fee = fee(captain, journal);
        take(captain, journal, fee);
        return fee;
    }

    /** A line above the hotbar that the instruments and the signpost leave alone for a while. */
    void tell(Player player, String words, TagResolver... with) {
        Sailor sailor = sailors.get(player.getUniqueId());
        sailor.quiet = ticks + SURE;
        sailor.words = Texts.text(words, with);
        write(player, sailor);
    }

    /** Whether a player may still be reading what {@link #tell} wrote. */
    boolean reads(Player player) {
        return ticks < sailors.get(player.getUniqueId()).quiet;
    }

    /**
     * The boat in the hand was clicked on land: it comes up out of the water beside its owner. When it is there, the next click leads
     * into it.
     */
    private void launch(Player player, Journal journal) {
        Location at = player.getLocation();
        Vessel own = fleet.get(player.getUniqueId());
        boolean near = own != null && own.middle().distance(at) < NEAREST;
        if (near && own.rising.on()) {
            return;
        }
        // It cannot come any nearer when it is only a few steps away, or when they have just read where it waits.
        boolean waits = near || own != null && sailors.get(player.getUniqueId()).beacon != null;
        Boat boat = sails(journal.boat, player)
                ? journal.boat
                : journal.boats.stream()
                        .filter(other -> sails(other, player))
                        .max(Comparator.naturalOrder())
                        .orElse(null);
        if (boat == null) {
            stranded(player);
            return;
        }
        boolean same = own != null && own.boat == boat;
        if (same
                && (own.hull.over(at.getX(), at.getZ(), STEP)
                        || waits && !own.crew().isEmpty())) {
            climb(player, own);
            return;
        }
        Slipway slipway = slipway(player.getUniqueId(), boat);
        List<Isle.Dock> docks = Sea.docks(at.getX());
        Optional<Hull> beside = slipway.beside(at.getX(), at.getZ(), at.getYaw(), docks);
        if (beside.isEmpty() && same && waits) {
            if (!own.rising.on()) {
                climb(player, own);
            }
            return;
        }
        Optional<Hull> place = beside.or(() -> slipway.away(at.getX(), at.getZ(), at.getYaw(), docks));
        if (place.isEmpty()) {
            boolean crowd =
                    docks.stream().anyMatch(dock -> Math.hypot(dock.x() - at.getX(), dock.z() - at.getZ()) < NEAREST);
            tell(
                    player,
                    crowd
                            ? "<yellow>Tłok przy pomoście! <white>Za chwilę kliknij jeszcze raz."
                            : "<yellow>Tu nie ma miejsca na łódkę. Podejdź do wody albo do pomostu.");
            return;
        }
        Vessel vessel = same && own.hull.over(place.get().x(), place.get().z(), 1)
                ? own // it waits there already
                : rise(player, journal, boat, place.get());
        if (beside.isEmpty()) {
            light(player, vessel);
            tell(
                    player,
                    "<yellow>Łódka czeka "
                            + Math.round(Math.hypot(vessel.hull.x() - at.getX(), vessel.hull.z() - at.getZ()))
                            + " m stąd. <white>Kliknij nią jeszcze raz, a wsiądziesz");
        }
    }

    /** A boat of a player comes up out of the water, and what they had there before is gone. */
    private Vessel rise(Player player, Journal journal, Boat boat, Hull place) {
        Vessel before = fleet.get(player.getUniqueId());
        if (before != null) {
            scrap(before);
        }
        Vessel vessel = launch(
                player.getUniqueId(),
                boat,
                journal,
                place,
                Rising.of(BoatLook.of(boat).height()));
        fleet.put(player.getUniqueId(), vessel);
        return vessel;
    }

    /** Where a boat of a player can lie: not where the boat of somebody else is. */
    private Slipway slipway(UUID owner, Boat boat) {
        return new Slipway(
                boat,
                depths,
                hull -> fleet.values().stream()
                        .filter(other -> !other.owner.equals(owner))
                        .noneMatch(other -> other.hull.near(hull, Slipway.BESIDE)));
    }

    /** A column of light over a boat that only its owner sees, for a while. */
    private void light(Player player, Vessel vessel) {
        Sailor sailor = sailors.get(player.getUniqueId());
        darken(sailor);
        sailor.beacon = Marks.column(vessel.middle(), Material.LIME_STAINED_GLASS);
        sailor.dark = ticks + BEACON;
        player.showEntity(game, sailor.beacon);
    }

    private static void darken(Sailor sailor) {
        if (sailor.beacon != null) {
            sailor.beacon.remove();
            sailor.beacon = null;
        }
    }

    /**
     * Somebody on foot clicks at a boat beside them, wherever they hit it: they step in. With something in their hand they may only
     * want to use that, for example to cast over it, so then it has to be one that lets them in without a question.
     *
     * @return whether the click belonged to a boat
     */
    boolean steps(Player player, boolean holds) {
        Sailor sailor = sailors.get(player.getUniqueId());
        if (sailor == null || sailor.vessel != null || busy(player)) {
            return false;
        }
        Location eye = player.getEyeLocation();
        Vessel vessel = fleet.values().stream()
                .filter(one -> !one.under() && one.hull.over(eye.getX(), eye.getZ(), ARM))
                .filter(one -> one.seen(eye).orElse(Double.MAX_VALUE) <= ARM)
                .min(Comparator.comparingDouble(one -> one.seen(eye).orElseThrow()))
                .orElse(null);
        if (vessel == null || holds && !open(player, vessel)) {
            return false;
        }
        double away = vessel.seen(eye).orElseThrow();
        if (away > 0.2
                && world.rayTraceBlocks(eye, eye.getDirection(), away - 0.1, FluidCollisionMode.NEVER, true) != null) {
            return false; // a wall or the edge of the pier is what they point at
        }
        climb(player, vessel);
        return true;
    }

    /** Whether somebody may step into a boat at once. */
    private boolean open(Player player, Vessel vessel) {
        UUID id = player.getUniqueId();
        return vessel.free(id).isPresent()
                && (id.equals(vessel.owner)
                        || guests(vessel.owner).welcomed(id)
                        || !guests(vessel.owner).banished(id, ticks) && may(vessel, player, Rights.Doing.WEJSC));
    }

    /** Somebody on foot wants to sit down in a boat. */
    private void climb(Player player, Vessel vessel) {
        if (vessel.under()) {
            return;
        }
        Optional<Integer> seat = vessel.free(player.getUniqueId());
        if (seat.isEmpty()) {
            tell(player, FULL);
        } else if (admits(player, vessel)) {
            board(player, vessel, seat.get());
        }
    }

    /** Whether the current lets a boat be where a player stands. */
    private static boolean sails(Boat boat, Player player) {
        return Edge.at(player.getX(), player.getZ(), boat).flatMap(Edge::water).isEmpty();
    }

    /** Somebody came here in the boat of a friend, and none of their own sails here: the tug fetches them. */
    private void stranded(Player player) {
        Sailor sailor = sailors.get(player.getUniqueId());
        if (ticks - sailor.asked <= SURE) {
            toPort(player);
            return;
        }
        sailor.asked = ticks;
        Boat helps = Edge.helps(Sea.zone(player.getX(), player.getZ()).water);
        game.cheers().word(player, "", "<white>Tu da radę dopiero <#ffd36b>" + helps.label, 50);
        tell(player, TUG);
    }

    private Hull hull(Boat boat, double x, double z, double yaw) {
        BoatLook look = BoatLook.of(boat);
        return new Hull(look.length(), look.width(), depths, x, z, yaw);
    }

    /** A new boat on the water. */
    private Vessel launch(UUID owner, Boat boat, Journal journal, Hull hull) {
        return launch(owner, boat, journal, hull, Rising.done());
    }

    private Vessel launch(UUID owner, Boat boat, Journal journal, Hull hull, Rising rising) {
        Vessel vessel = new Vessel(game, world, owner, boat, Dress.of(journal, boat), hull, rising);
        tune(vessel, journal);
        everyBoat().flatMap(other -> other.crew().stream()).forEach(player -> vessel.clickable(player, false));
        return vessel;
    }

    private Stream<Vessel> everyBoat() {
        return Stream.concat(fleet.values().stream(), lent.values().stream());
    }

    /**
     * Somebody has taken a seat. Until they get up they cannot click on any boat: the seats of the others would catch the cast
     * and the pull of whoever fishes beside them.
     */
    private void sits(Player player, Vessel vessel) {
        Sailor sailor = sailors.get(player.getUniqueId());
        sailor.vessel = vessel;
        sailor.hush = ticks + HUSH;
        everyBoat().forEach(one -> one.clickable(player, false));
    }

    /** The same for the boats around them, again and again, see {@link Vessel#clickable}. */
    private void pastBoats(Player player) {
        Location at = player.getLocation();
        everyBoat()
                .filter(one -> one.hull.over(at.getX(), at.getZ(), NEAREST))
                .forEach(one -> one.clickable(player, false));
    }

    private void board(Player player, Vessel vessel, int seat) {
        Sailor sailor = sailors.get(player.getUniqueId());
        game.angler(player).ifPresent(Angler::reelIn);
        if (!vessel.board(player, seat)) {
            return;
        }
        sits(player, vessel);
        sailor.active = ticks;
        sailor.leaves = 0;
        darken(sailor);
        if (seat == 0 && (vessel.fresh || vessel.moored())) {
            // The first press of W has to lead out to the sea.
            player.setRotation((float) vessel.hull.yaw(), 8);
        }
        vessel.fresh &= seat != 0;
        boolean knows = sailor.taught || seat == 0 && game.lessons().guides(player);
        sailor.taught = true;
        if (!knows) {
            game.cheers()
                    .word(
                            player,
                            "",
                            seat == 0
                                    ? "<white>Trzymaj <yellow><b>W</b></yellow> i patrz, dokąd płynąć"
                                    : "<white>Jesteś pasażerem. <yellow>Shift<white>: wysiadasz",
                            70);
        }
        if (!vessel.moored()) {
            tell(player, "<yellow>Shift<gray>: wysiadasz przy brzegu");
        }
        world.playSound(player.getLocation(), Sound.ENTITY_BOAT_PADDLE_WATER, 0.7f, 0.9f);
    }

    /** Out of the boat; the player hangs in the air until they are put somewhere. The clock and what is written beside it stay aboard. */
    private void leaveSeat(Player player) {
        Sailor sailor = sailors.get(player.getUniqueId());
        Vessel vessel = sailor.vessel;
        sailor.vessel = null;
        sailor.leaves = 0;
        sailor.dial = null;
        player.sendActionBar(Component.empty());
        moving = player.getUniqueId();
        try {
            vessel.unboard(player);
        } finally {
            moving = null;
        }
        everyBoat().forEach(one -> one.clickable(player, true));
        if (vessel.boat.trait == Trait.NUREK) {
            Feats.dry(player);
        }
    }

    /** Steps onto the nearest dry place, if there is one. */
    private void ashore(Player player) {
        Optional<Vessel> vessel = vessel(player);
        if (vessel.isEmpty() || busy(player)) {
            return;
        }
        if (vessel.get().dive.below()) {
            vessel.get().dive.surface();
            tell(player, "<#8fe9ff>Wypływamy na górę. <white>Potem wysiądziesz.");
            return;
        }
        Optional<Location> land = landing(vessel.get(), player);
        if (land.isEmpty()) {
            tell(player, "<yellow>Podpłyń bliżej brzegu, żeby wysiąść.");
            return;
        }
        game.angler(player).ifPresent(Angler::reelIn);
        leaveSeat(player);
        player.teleport(land.get());
    }

    /** Where one can step out: the pier the boat lies at, or the nearest safe place of the shore. */
    private Optional<Location> landing(Vessel vessel, Player player) {
        if (Lagoon.here(vessel.hull.x())) {
            // The boat goes back to its berth as soon as nobody steers it, so that is where everybody wants to be.
            Optional<Location> home = pilot.berth(vessel.owner, vessel.hull.x(), vessel.hull.z())
                    .map(berth -> shore(Lagoon.middle(Lagoon.number(vessel.hull.x())), berth));
            if (home.isPresent()) {
                return home;
            }
        }
        double reachOut = vessel.look.length() / 2 + 4.5;
        Location from = player.getLocation();
        Optional<Location> pier = Sea.docks(from.getX()).stream()
                .filter(dock -> Math.hypot(dock.boatX() - vessel.hull.x(), dock.boatZ() - vessel.hull.z()) < 7
                        || Math.hypot(dock.x() - vessel.hull.x(), dock.z() - vessel.hull.z()) < reachOut)
                .min(Comparator.comparingDouble(
                        dock -> Math.hypot(dock.x() - vessel.hull.x(), dock.z() - vessel.hull.z())))
                .map(dock -> new Location(world, dock.x(), dock.y(), dock.z(), player.getYaw(), player.getPitch()));
        if (pier.isPresent()) {
            return pier;
        }
        Location best = null;
        double least = Double.MAX_VALUE;
        int around = (int) Math.ceil(reachOut);
        for (int dx = -around; dx <= around; dx++) {
            for (int dz = -around; dz <= around; dz++) {
                double away = Math.hypot(dx, dz);
                if (away > reachOut || away >= least) {
                    continue;
                }
                int x = from.getBlockX() + dx;
                int z = from.getBlockZ() + dz;
                for (int y = Sea.LEVEL + 5; y >= Sea.LEVEL + 1; y--) {
                    Optional<Double> floor = floor(x, y, z);
                    if (floor.isPresent()) {
                        best = new Location(world, x + 0.5, floor.get(), z + 0.5, player.getYaw(), player.getPitch());
                        least = away;
                        break;
                    }
                }
            }
        }
        return Optional.ofNullable(best);
    }

    /** The height of the feet of somebody who stands safely in the block at {@code y} or on the one below. */
    private Optional<Double> floor(int x, int y, int z) {
        Block below = world.getBlockAt(x, y - 1, z);
        Block feet = world.getBlockAt(x, y, z);
        Block head = world.getBlockAt(x, y + 1, z);
        if (below.isPassable()
                || !below.getType().isSolid()
                || below.getType() == Material.MAGMA_BLOCK
                || !feet.isPassable()
                || feet.isLiquid()
                || !head.isPassable()
                || head.isLiquid()) {
            return Optional.empty();
        }
        double top = below.getBoundingBox().getMaxY();
        // A fence is higher than its block; nobody wants to stand on one.
        return top > y + 0.01 ? Optional.empty() : Optional.of(top);
    }

    /** The tug: everybody aboard is at the pier of the port again, unless one of them fights with a fish. */
    private boolean towHome(Player player) {
        return tow(player, Island.PORT);
    }

    /** The same to the pier of another island; the captain takes everybody along. */
    private boolean tow(Player player, Island to) {
        Vessel vessel = sailors.get(player.getUniqueId()).vessel;
        boolean captain = player.getUniqueId().equals(vessel.owner);
        List<Player> crew = captain ? vessel.crew() : List.of(player);
        if (crew.stream().anyMatch(this::busy)) {
            tell(player, "<yellow>Poczekaj chwilę. <white>Ktoś na pokładzie walczy z rybą.");
            return false;
        }
        for (Player rider : crew) {
            game.angler(rider).ifPresent(Angler::reelIn);
            leaveSeat(rider);
            ashore(rider, to);
        }
        if (captain) {
            scrap(vessel);
        }
        return true;
    }

    /**
     * From a settlement back to the island somebody has come from, with everybody in their boat. In the port they step out of the
     * portal there.
     */
    void back(Player player, Island to) {
        Location there = Portals.back(world, to);
        game.kept().around(there.getX(), there.getZ(), 32, () -> {
            if (game.journal(player).isEmpty()
                    || busy(player)
                    || fights(player)
                    || !Lagoon.here(player.getX())
                    || aboard(player) && !tow(player, to)) {
                game.portals().lift(player);
                return;
            }
            game.angler(player).ifPresent(Angler::reelIn);
            player.teleport(there);
            game.portals().through(player, there(to, "<#ffc93c>" + Island.PORT.label), 40);
        });
    }

    /**
     * The bell of a player brings them to an island, with everybody in their boat, see {@link Keepsakes}.
     *
     * @param leaves is run when they really go: until the land there is loaded much can happen
     */
    void ring(Player player, Island to, Runnable leaves) {
        if (to != Island.PORT) {
            player.sendActionBar(Texts.text("<#8fe9ff>Płyniemy..."));
        }
        Isle.Dock pier = Ports.pier(to);
        game.kept().around(pier.x(), pier.z(), 32, () -> {
            if (game.journal(player).isEmpty()
                    || busy(player)
                    || fights(player)
                    || lent.containsKey(player.getUniqueId())) {
                return;
            }
            leaves.run();
            if (aboard(player)) {
                tow(player, to);
            } else {
                game.angler(player).ifPresent(Angler::reelIn);
                ashore(player, to);
            }
            game.cheers().word(player, "", there(to, "<white>Dzwon zabrał Cię do <#ffc93c>Portu"), 50);
            Sounds.rang(player);
        });
    }

    /** Whether somebody in the boat of a player has a fish on the line, for whom everybody else has to wait. */
    boolean fights(Player player) {
        return vessel(player)
                .filter(vessel -> vessel.owner.equals(player.getUniqueId()))
                .filter(vessel -> vessel.crew().stream().anyMatch(this::busy))
                .isPresent();
    }

    /** The captain goes somewhere else at once: the boat goes too, and the guests step ashore. */
    void quit(Player captain) {
        steered(captain).ifPresent(vessel -> {
            leaveSeat(captain);
            scrap(vessel);
        });
    }

    /** How many fish it costs to be brought from here to land at once: as many as the tug takes. */
    int due(Player player, Journal journal) {
        return game.homes().laden(player) ? fee(player, journal) : 0;
    }

    void pay(Player player, Journal journal) {
        charge(player, journal, due(player, journal));
    }

    /**
     * Takes the boat of a player with everybody in it to another place at once. The displays of a boat do not live through such a
     * leap, so the old one goes and the same one is there again.
     *
     * @return whether they are there
     */
    private boolean ferry(Player captain, Isle.Dock to) {
        Sailor sailor = sailors.get(captain.getUniqueId());
        if (sailor == null
                || sailor.vessel == null
                || sailor.vessel.crew().stream().anyMatch(this::busy)) {
            return false;
        }
        Vessel before = sailor.vessel;
        Journal journal = game.journal(captain).orElseThrow();
        Location there = new Location(world, to.x(), to.y(), to.z(), to.boatYaw(), 8);
        List<Player> crew = new ArrayList<>(before.crew());
        crew.remove(captain);
        crew.addFirst(captain);
        fleet.remove(before.owner, before);
        pilot.forget(before.owner);
        for (Player rider : crew) {
            game.angler(rider).ifPresent(Angler::reelIn);
            leaveSeat(rider);
            rider.teleport(there);
        }
        before.remove();
        Optional<Hull> berth = slipway(before.owner, before.boat).around(to);
        if (berth.isEmpty()) {
            return true; // everybody stands on the pier, and the next click finds a place
        }
        Vessel vessel = launch(before.owner, before.boat, journal, berth.get());
        fleet.put(before.owner, vessel);
        for (int seat = 0; seat < crew.size(); seat++) {
            board(crew.get(seat), vessel, seat);
            crew.get(seat).setRotation((float) vessel.hull.yaw(), 8);
        }
        // Nobody has to read again how one gets out.
        crew.forEach(rider -> sailors.get(rider.getUniqueId()).quiet = ticks);
        return true;
    }

    /** A boat has gone down, see {@link Drowning}: everybody aboard stands on the pier of an island, and it lies beside it again. */
    void salvage(Vessel vessel, Island to) {
        Isle.Dock pier = Ports.pier(to);
        fleet.remove(vessel.owner, vessel);
        pilot.forget(vessel.owner);
        Player owner = game.getServer().getPlayer(vessel.owner);
        Journal journal = owner == null ? null : game.journal(owner).orElse(null);
        // Without room for it the next click finds a place.
        Optional<Hull> berth = journal == null
                ? Optional.empty()
                : slipway(vessel.owner, vessel.boat).around(pier);
        // What everybody wants to know first is where the boat is.
        float yaw = berth.map(hull -> (float) Math.toDegrees(Math.atan2(pier.x() - hull.x(), hull.z() - pier.z())))
                .orElseGet(() -> Ports.welcome(to));
        for (Player rider : vessel.crew()) {
            leaveSeat(rider);
            rider.teleport(new Location(world, pier.x(), pier.y(), pier.z(), yaw, 14));
        }
        vessel.remove();
        if (journal != null) {
            game.save(owner);
            berth.ifPresent(hull -> fleet.put(vessel.owner, launch(vessel.owner, vessel.boat, journal, hull)));
        }
    }

    /** In a settlement the boat waits at its berth: from everywhere there one comes to it, and the next click leads into it. */
    private void fetch(Player player) {
        double x = player.getX();
        Vessel own = fleet.get(player.getUniqueId());
        if (own != null && own.moored() && own.hull.over(x, player.getZ(), STEP)) {
            climb(player, own);
            return;
        }
        Berth berth = pilot.berth(player.getUniqueId(), x, player.getZ()).orElse(null);
        if (berth == null) {
            tell(player, "<yellow>W porcie nie ma teraz wolnego miejsca. Spróbuj za chwilę.");
            return;
        }
        int middle = Lagoon.middle(Lagoon.number(x));
        Location shore = shore(middle, berth);
        UUID id = player.getUniqueId();
        game.kept().around(shore.getX(), shore.getZ(), 16, () -> {
            Player here = game.getServer().getPlayer(id);
            Journal journal = here == null ? null : game.journal(here).orElse(null);
            if (journal != null
                    && sailors.get(id).vessel == null
                    && !busy(here)
                    && Lagoon.here(here.getX())
                    && Lagoon.middle(Lagoon.number(here.getX())) == middle) {
                game.angler(here).ifPresent(Angler::reelIn);
                here.teleport(shore);
                berthed(here, journal, middle, berth);
                tell(here, STEP_IN);
            }
        });
    }

    /** Beside a berth, looking at the boat there. */
    private Location shore(int middle, Berth berth) {
        return new Location(world, middle + berth.shoreX(), Harbour.DECK + 1, berth.shoreZ(), berth.shoreYaw(), 25);
    }

    /** The boat of a player at its berth: the one that is in this settlement already, or the same one made anew. */
    private Vessel berthed(Player player, Journal journal, int middle, Berth berth) {
        Vessel own = fleet.get(player.getUniqueId());
        // A friend may still sit in it far away from here.
        boolean here = own != null && Lagoon.here(own.hull.x()) && Lagoon.middle(Lagoon.number(own.hull.x())) == middle;
        if (here && own.whole() && own.boat == journal.boat) {
            return own;
        }
        if (own != null) {
            fleet.remove(own.owner, own);
            empty(own);
            own.remove();
        }
        BoatLook look = BoatLook.of(journal.boat);
        Glide.Pose pose = Glide.berthed(berth, look.length());
        Hull hull = new Hull(look.length(), look.width(), depths, middle + pose.x(), pose.z(), pose.yaw());
        Vessel vessel = launch(player.getUniqueId(), journal.boat, journal, hull);
        vessel.moor();
        fleet.put(player.getUniqueId(), vessel);
        return vessel;
    }

    private void toPort(Player player) {
        ashore(player, Island.PORT);
    }

    private void ashore(Player player, Island island) {
        Isle.Dock dock = Ports.pier(island);
        player.teleport(new Location(world, dock.x(), dock.y(), dock.z(), Ports.welcome(island), 8));
        game.cheers().word(player, "", there(island, "<white>Holownik odstawił Cię do Portu"), 50);
    }

    /** What somebody reads who is brought to an island: a whole sentence with its name would lie over the board. */
    private static String there(Island island, String port) {
        return island == Island.PORT ? port : String.format("<#%06x>%s", island.colour, island.label);
    }

    /** Takes a boat out of the world. */
    private void scrap(Vessel vessel) {
        fleet.remove(vessel.owner, vessel);
        pilot.forget(vessel.owner);
        drowning.forget(vessel);
        empty(vessel);
        vessel.remove();
    }

    /** Guests who are still in a boat that goes come to the nearest land or pier. */
    private void empty(Vessel vessel) {
        for (Player rider : vessel.crew()) {
            setAshore(vessel, rider, "<yellow>Kapitan odpływa, jesteś na brzegu.");
        }
    }

    /** Takes somebody out of a boat and to the nearest land or pier, whatever they are doing. */
    private void setAshore(Vessel vessel, Player rider, String words) {
        game.angler(rider).ifPresent(busy(rider) ? Angler::letGo : Angler::reelIn);
        Location to = landing(vessel, rider).orElseGet(() -> nearestDock(rider, vessel.middle()));
        leaveSeat(rider);
        rider.teleport(to);
        game.cheers().word(rider, "", words, 70);
        tell(rider, words);
    }

    private Location nearestDock(Player rider, Location from) {
        Isle.Dock dock = Ports.ashore(game.journal(rider).orElseGet(Journal::new), from.getX(), from.getZ());
        return new Location(world, dock.x(), dock.y(), dock.z(), dock.yaw(), 10);
    }

    // ---------------------------------------------------------------- borrowed boats

    /** Puts a player into a boat that is theirs only for a race; nobody can steer it before it is no longer held. */
    Vessel lend(Player player, Boat boat, Glide.Pose pose) {
        Sailor sailor = sailors.get(player.getUniqueId());
        game.angler(player).ifPresent(Angler::reelIn);
        if (sailor.vessel != null) {
            leaveSeat(player);
        }
        Journal nothing = new Journal();
        Vessel vessel = launch(player.getUniqueId(), boat, nothing, hull(boat, pose.x(), pose.z(), pose.yaw()));
        vessel.lent = true;
        vessel.held = true;
        lent.put(player.getUniqueId(), vessel);
        player.teleport(new Location(world, pose.x(), Vessel.WATER, pose.z(), (float) pose.yaw(), 8));
        if (vessel.board(player, 0)) {
            sits(player, vessel);
        }
        return vessel;
    }

    /** Takes the borrowed boat out of the world; where its captain stands then is up to the caller. */
    void takeBack(Player player) {
        Vessel vessel = lent.remove(player.getUniqueId());
        if (vessel == null) {
            return;
        }
        if (sailors.get(player.getUniqueId()).vessel == vessel) {
            leaveSeat(player);
        }
        vessel.remove();
    }

    /** Whether a player sits in this borrowed boat, and nothing of it is missing. */
    boolean races(Player player, Vessel vessel) {
        return vessel.whole()
                && vessel(player).filter(vessel::equals).isPresent()
                && lent.get(player.getUniqueId()) == vessel;
    }

    /** Whoever has left the game in the middle of a voyage sits in their boat again. False if there is no room for it any more. */
    boolean goesOn(Player player, Journal journal, Boat boat, Journal.Place place) {
        slipway(player.getUniqueId(), boat)
                .around(place.x() + 0.5, place.z() + 0.5, place.yaw())
                .ifPresent(hull -> aboardAgain(player, journal, boat, new Glide.Pose(hull.x(), hull.z(), hull.yaw())));
        return aboard(player);
    }

    /** After a race a player sits in their own boat again: it still waits, or the same one is there anew. */
    void aboardAgain(Player player, Journal journal, Boat boat, Glide.Pose pose) {
        Vessel own = fleet.get(player.getUniqueId());
        if (own == null || !own.whole()) {
            if (own != null) {
                scrap(own);
            }
            own = launch(player.getUniqueId(), boat, journal, hull(boat, pose.x(), pose.z(), pose.yaw()));
            fleet.put(player.getUniqueId(), own);
        }
        board(player, own, 0);
    }

    // ---------------------------------------------------------------- who may be aboard

    private static final String PUT_ASHORE = "<yellow>Kapitan wysadza Cię na brzeg. <white>Ryby zostają z Tobą.";

    private static final String FULL = "<yellow>W tej łódce nie ma wolnego miejsca.";

    private static final String REFUSED = "<yellow>Kapitan płynie teraz bez gości.";

    /** Whoever the owner of a boat has to do with, for as long as they play. */
    private Guests guests(UUID owner) {
        return guests.computeIfAbsent(owner, id -> new Guests());
    }

    /** Whether somebody may step into a boat. If not, they read why; if the owner has to decide, the question is asked. */
    private boolean admits(Player player, Vessel vessel) {
        UUID id = player.getUniqueId();
        Guests known = guests(vessel.owner);
        if (id.equals(vessel.owner) || known.welcomed(id)) {
            return true;
        }
        if (known.banished(id, ticks)) {
            tell(player, banished(known.minutes(id, ticks)));
            return false;
        }
        Rights rights = rights(vessel);
        return switch (rights.of(Rights.Doing.WEJSC, game.crews().kin(vessel.owner, id))) {
            case TAK -> true;
            case PYTA -> {
                knock(player, vessel, known);
                yield false;
            }
            case NIE -> {
                tell(
                        player,
                        rights.of(Rights.Doing.WEJSC, Kin.ZNAJOMY) == Rights.Answer.TAK
                                ? "<yellow>Na tę łódkę wchodzi tylko załoga i znajomi kapitana."
                                : rights.of(Rights.Doing.WEJSC, Kin.ZALOGA) == Rights.Answer.TAK
                                        ? "<yellow>Na tę łódkę wchodzi tylko załoga kapitana."
                                        : REFUSED);
                yield false;
            }
        };
    }

    private static String banished(int minutes) {
        return "<yellow>Na tę łódkę możesz wejść znowu za " + minutes + " "
                + Words.form(minutes, "minutę", "minuty", "minut") + ".";
    }

    /** Asks the owner of a boat whether somebody may come in. */
    private void knock(Player player, Vessel vessel, Guests known) {
        Player owner = game.getServer().getPlayer(vessel.owner);
        if (owner == null
                || steered(owner).isEmpty()
                        && (!owner.getWorld().equals(world)
                                || owner.getLocation().distanceSquared(vessel.middle()) > NEAR * NEAR)) {
            tell(player, "<yellow>Kapitana nie ma teraz przy łódce.");
            return;
        }
        switch (known.ask(player.getUniqueId(), ticks)) {
            case ASKED -> {
                tell(player, "<white>Pytanie poszło do kapitana. Ma minutę na odpowiedź.");
                TagResolver nick = Placeholder.unparsed("nick", player.getName());
                owner.sendMessage(Texts.text(
                        "<#ffc93c>⚓ <#ffd36b><b><nick></b></#ffd36b> <white>chce wejść na Twoją łódkę. <yes> <no>",
                        nick,
                        Placeholder.component("yes", button("<#8df07e><b>[Wpuść]", "wpusc", player)),
                        Placeholder.component("no", button("<#ff9a8a><b>[Nie]", "niewpuszczaj", player))));
                owner.playSound(owner, Sound.BLOCK_BELL_USE, SoundCategory.PLAYERS, 0.5f, 1.4f);
            }
            case WAITS -> tell(player, "<white>Pytanie już poszło. Czekaj na odpowiedź kapitana.");
            case REFUSED -> tell(player, REFUSED);
            case ASHORE -> tell(player, banished(known.minutes(player.getUniqueId(), ticks)));
        }
    }

    private static Component button(String label, String command, Player who) {
        return Texts.text(label).clickEvent(ClickEvent.runCommand("/lowisko " + command + " " + who.getName()));
    }

    /** Everybody who waits for an answer of this player, whoever has waited longest first. */
    List<Player> asking(Player owner) {
        return guests(owner.getUniqueId()).asking(ticks).stream()
                .map(game.getServer()::getPlayer)
                .filter(Objects::nonNull)
                .toList();
    }

    /** Everybody whom this player can let in by a command: whoever knocks, and whoever they have sent ashore before. */
    private List<Player> outside(Player owner) {
        return Stream.concat(
                        asking(owner).stream(),
                        guests(owner.getUniqueId()).ashore(ticks).stream()
                                .map(game.getServer()::getPlayer)
                                .filter(Objects::nonNull))
                .toList();
    }

    /** Everybody else who sits in the boat of this player, wherever it is. */
    List<Player> guestsOf(Player owner) {
        Vessel own = fleet.get(owner.getUniqueId());
        return own == null
                ? List.of()
                : own.crew().stream().filter(rider -> !rider.equals(owner)).toList();
    }

    /** Whether somebody has to leave the boat as soon as their fight is over. */
    boolean leaving(Player rider) {
        Sailor sailor = sailors.get(rider.getUniqueId());
        return sailor != null && sailor.leaves > 0;
    }

    /** The owner of a boat lets somebody in. Whoever stands there and does nothing sits down at once. */
    void welcome(Player owner, Player guest) {
        guests(owner.getUniqueId()).welcome(guest.getUniqueId());
        Vessel own = fleet.get(owner.getUniqueId());
        Sailor sailor = sailors.get(guest.getUniqueId());
        if (own != null && sailor != null && sailor.vessel == own) {
            // They had to go after their fight, and the owner has thought better of it.
            sailor.leaves = 0;
            tell(guest, "<#8df07e>Kapitan pozwala Ci zostać.");
            return;
        }
        if (own != null
                && sailor != null
                && sailor.vessel == null
                && !busy(guest)
                && !own.under()
                && guest.getWorld().equals(world)
                && guest.getLocation().distanceSquared(own.middle()) <= BESIDE * BESIDE) {
            Optional<Integer> seat = own.free(guest.getUniqueId());
            if (seat.isPresent()) {
                board(guest, own, seat.get());
                return;
            }
        }
        if (sailor != null) {
            // Only the leap of a crew asks from so far away.
            boolean near = own != null
                    && guest.getWorld().equals(world)
                    && guest.getLocation().distanceSquared(own.middle()) <= NEAR * NEAR;
            guest.sendMessage(Texts.text(
                    "<#ffc93c>⚓ <white>Możesz wejść na łódkę gracza <#ffd36b><nick></#ffd36b>: "
                            + (near ? "kliknij ją." : "użyj Szalupy jeszcze raz."),
                    Placeholder.unparsed("nick", owner.getName())));
        }
    }

    void refuse(Player owner, Player guest) {
        guests(owner.getUniqueId()).refuse(guest.getUniqueId(), ticks);
        if (sailors.containsKey(guest.getUniqueId())) {
            tell(guest, REFUSED);
        }
    }

    /** The owner sends somebody ashore: at once, or after the fight they are in. False if they are not aboard. */
    boolean dismiss(Player owner, Player guest) {
        Sailor sailor = sailors.get(guest.getUniqueId());
        if (owner.equals(guest)
                || sailor == null
                || sailor.vessel == null
                || sailor.vessel.lent
                || !sailor.vessel.owner.equals(owner.getUniqueId())) {
            return false;
        }
        guests(owner.getUniqueId()).banish(guest.getUniqueId(), ticks);
        if (sailor.leaves == 0) {
            sailor.leaves = ticks + Guests.PATIENCE;
        }
        if (busy(guest)) {
            tell(guest, "<yellow>Kapitan prosi, żeby wysiąść. <white>Dokończ jeszcze tę rybę.");
        }
        owner.sendMessage(Texts.text(
                "<#ffc93c>⚓ <#ffd36b><b><nick></b></#ffd36b> <white>wraca na brzeg i przez 10 minut tu nie wejdzie. <yes>",
                Placeholder.unparsed("nick", guest.getName()),
                Placeholder.component("yes", button("<#8df07e><b>[Wpuść znowu]", "wpusc", guest))));
        return true;
    }

    /** Why somebody cannot come aboard the boat of another player from far away, see {@link Skiff}; empty if they can. */
    Optional<String> hindersLeap(Player player, Journal journal, Player captain) {
        Vessel vessel = fleet.get(captain.getUniqueId());
        if (game.races().racing(captain)) {
            return Optional.of("Ta osoba jest teraz na wyścigu.");
        }
        if (vessel == null || vessel.captain().filter(captain::equals).isEmpty()) {
            return Optional.of("Ta osoba nie siedzi teraz w swojej łódce.");
        }
        if (vessel(player).filter(vessel::equals).isPresent()) {
            return Optional.of("Jesteś już na tej łódce.");
        }
        if (vessel.under()) {
            return Optional.of("Ta łódka jest pod wodą. Spróbuj za chwilę.");
        }
        return vessel.free(player.getUniqueId()).isEmpty()
                ? Optional.of("Ta łódka jest teraz pełna.")
                : Skiff.waters(journal, vessel.hull.x(), vessel.hull.z());
    }

    /**
     * Brings a player aboard the boat of somebody else, wherever both are; nothing may hinder it. Its captain sits there, so the
     * place is loaded. False if the owner has to be asked first or says no.
     */
    boolean leap(Player player, Player captain) {
        Vessel vessel = fleet.get(captain.getUniqueId());
        if (!admits(player, vessel)) {
            return false;
        }
        game.angler(player).ifPresent(Angler::reelIn);
        if (aboard(player)) {
            leaveSeat(player);
        }
        player.teleport(
                new Location(world, vessel.hull.x(), Vessel.WATER, vessel.hull.z(), (float) vessel.hull.yaw(), 8));
        board(player, vessel, vessel.free(player.getUniqueId()).orElseThrow());
        return aboard(player);
    }

    /** Whether a player may throw a line from where they sit. */
    boolean mayFish(Player player) {
        return vessel(player)
                .filter(vessel -> leaving(player)
                        || vessel.sinking.on()
                        || !vessel.lent && !may(vessel, player, Rights.Doing.LOWIC))
                .isEmpty();
    }

    /** Commands of a captain about somebody else in the game. */
    private LiteralArgumentBuilder<CommandSourceStack> about(
            String name, Function<Player, List<Player>> who, BiConsumer<Player, Player> then) {
        return Commands.literal(name)
                .then(Commands.argument("nick", StringArgumentType.word())
                        .suggests((context, list) -> {
                            if (context.getSource().getExecutor() instanceof Player player
                                    && sailors.containsKey(player.getUniqueId())) {
                                who.apply(player).stream()
                                        .map(Player::getName)
                                        .filter(nick ->
                                                nick.toLowerCase(Locale.ROOT).startsWith(list.getRemainingLowerCase()))
                                        .forEach(list::suggest);
                            }
                            return list.buildFuture();
                        })
                        .executes(context -> {
                            Player player = (Player)
                                    Objects.requireNonNull(context.getSource().getExecutor());
                            Player other =
                                    game.getServer().getPlayerExact(StringArgumentType.getString(context, "nick"));
                            if (!sailors.containsKey(player.getUniqueId())) {
                                player.sendMessage(Texts.text("<red>Najpierw wejdź na łowisko: <yellow>/lowisko"));
                            } else if (other == null || !who.apply(player).contains(other)) {
                                player.sendMessage(Texts.text("<yellow>Tej osoby już tu nie ma."));
                            } else {
                                then.accept(player, other);
                            }
                            return 1;
                        }));
    }

    // ---------------------------------------------------------------- events

    @EventHandler(ignoreCancelled = true)
    void onClick(PlayerInteractEntityEvent event) {
        Player player = event.getPlayer();
        Sailor sailor = sailors.get(player.getUniqueId());
        if (sailor == null || event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        Optional<Vessel> clicked = everyBoat()
                .filter(vessel -> vessel.isBox(event.getRightClicked()))
                .findFirst();
        if (clicked.isEmpty()) {
            return;
        }
        event.setCancelled(true);
        // While the button stays down the boat in the hand is used next, and that would take them out again.
        sailor.clicked = ticks;
        if (sailor.vessel != null) {
            // The server has forgotten that their clicks go past the boats.
            pastBoats(player);
        } else if (!clicked.get().lent && !busy(player)) {
            climb(player, clicked.get());
        }
    }

    /** Shift must not throw a player into the sea: the boat decides where they step out. */
    @EventHandler(priority = EventPriority.LOW)
    void onDismount(EntityDismountEvent event) {
        if (!(event.getEntity() instanceof Player player)
                || player.getUniqueId().equals(moving)) {
            return;
        }
        Optional<Vessel> vessel = vessel(player).filter(boat -> boat.isSeat(event.getDismounted()));
        if (vessel.isPresent()
                && event.isCancellable()
                && player.getCurrentInput().isSneak()) {
            event.setCancelled(true);
            if (vessel.get().lent) {
                game.getServer().getScheduler().runTask(game, () -> game.races().quit(player));
            } else if (!busy(player)) {
                game.getServer().getScheduler().runTask(game, () -> ashore(player));
            }
        }
    }

    /**
     * Whenever a seat is sent on, the server also wants to teleport whoever sits in it. Their game would have to confirm
     * that every tick, and until then the server would not listen where they look. They are carried along anyway.
     */
    @EventHandler(priority = EventPriority.LOWEST)
    void onCarried(PlayerTeleportEvent event) {
        if (carrying) {
            event.setCancelled(true);
        }
    }

    private boolean setBack(Vessel vessel, Location to) {
        return world.equals(to.getWorld()) && vessel.hull.over(to.getX(), to.getZ(), SETBACK);
    }

    /** Somebody else takes the player away, for example /spawn. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    void onTeleport(PlayerTeleportEvent event) {
        // Taking a seat is a teleport too, and it is not over yet.
        Optional<Vessel> vessel = vessel(event.getPlayer()).filter(one -> !one.seating());
        // When the game of a player stutters, the anticheat puts them back where they are. They stay aboard: tick()
        // seats them again.
        if (vessel.isPresent() && !setBack(vessel.get(), event.getTo())) {
            leaveSeat(event.getPlayer());
        }
    }

    // ---------------------------------------------------------------- to try them out

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> commands() {
        return List.of(
                about("wpusc", this::outside, this::welcome),
                about("niewpuszczaj", this::asking, this::refuse),
                about("wysadz", this::guestsOf, this::dismiss),
                Commands.literal("lodka")
                        .requires(source -> source.getSender().hasPermission(UnderConstruction.ENTER))
                        .then(Commands.argument("lodka", StringArgumentType.word())
                                .suggests((context, list) -> {
                                    Stream.of(Boat.values())
                                            .map(Boat::id)
                                            .filter(id -> id.startsWith(list.getRemainingLowerCase()))
                                            .forEach(list::suggest);
                                    return list.buildFuture();
                                })
                                .executes(context -> {
                                    if (context.getSource().getExecutor() instanceof Player player) {
                                        give(player, StringArgumentType.getString(context, "lodka"));
                                    }
                                    return 1;
                                })));
    }

    /** Any boat for nothing; whoever sails gets it when they have stepped out of the old one. */
    private void give(Player player, String id) {
        Journal journal = game.journal(player).orElse(null);
        Boat boat = Stream.of(Boat.values())
                .filter(each -> each.id().equalsIgnoreCase(id))
                .findFirst()
                .orElse(null);
        if (journal == null) {
            player.sendMessage(Texts.text("<red>Najpierw wejdź na łowisko: <yellow>/lowisko"));
        } else if (boat == null) {
            player.sendMessage(Texts.text("<red>Nie ma takiej łódki. Wybierz z podpowiedzi."));
        } else {
            journal.boats.add(boat);
            journal.boat = boat;
            player.sendMessage(Texts.text(
                    "<white>Twoja łódka: <#ffd36b><b>" + boat.label + "</b></#ffd36b>. " + boat.trait.words));
        }
    }
}
