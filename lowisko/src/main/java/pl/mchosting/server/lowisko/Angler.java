package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.random.RandomGenerator;
import net.kyori.adventure.text.Component;
import org.bukkit.Color;
import org.bukkit.Input;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.block.data.type.Light;
import org.bukkit.entity.Entity;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import pl.mchosting.server.api.FishingGame;

/** One player with a rod: waiting for a bite, the bite, the fight and the caught fish. */
final class Angler {

    private enum Phase {
        IDLE,
        WAITING,
        BITE,
        FIGHT,
        /** A big fish has seen the float, see {@link Duel}. */
        BIG,
        /** Somebody in another boat hangs on the line, see {@link Theft}. */
        SNAG
    }

    private static final int WAIT_MIN = 60;
    private static final int WAIT_MAX = 160;

    /** Ticks in which the trail of a fish comes to the float. */
    private static final int TRAIL = 28;

    /** Ticks to click after the float went under. */
    private static final int BITE = 32;

    /** Where between the lightest and the heaviest of its kind a fish of a lesson lies. */
    private static final double LIGHT = 0.1;

    /** Ticks after a fish has gone in which a click was still meant for it. */
    private static final int LATE = 10;

    /** For whoever knows already that a click is wanted: over the hotbar, and later nothing at all. */
    static final Component CLICK = Texts.text("<yellow>Prawy przycisk!");

    /** A click this fast gives a better start. */
    private static final int QUICK = 13;

    /** A click this fast pulls out the fish at once, for whoever has learned {@link Skill#ZACIECIE}. */
    private static final int SNAP = 7;

    /** Ticks until a fish of a shoal bites. */
    private static final int SHOAL = 10;

    /** What the first fights explain on the screen. */
    private static final List<String> LESSONS = List.of(
            // Only for whoever does not see our pictures, see Coach.
            "<white>Trzymaj <yellow><b>SPACJĘ</b></yellow>: w prawo, puść: w lewo",
            "<white>Ryba <yellow>mruga</yellow>, zanim skoczy",
            "<white>Nie zgub jej ani razu: <#8fe9ff>idealny hol");

    /** Ticks in which a picture explains the hard pull. */
    private static final int PULLS = 40;

    /** In so many first fights a picture shows all the time what the thumb has to do. */
    private static final int COACHED = 2;

    /** The colour in which a fish blinks before it dashes. */
    private static final int NERVOUS = 0x5A6472;

    /** The colour of a fish frozen by {@link Power#MROZ}. */
    private static final int FROZEN = 0x7DE8FF;

    /** How far to each side a fish pulls the float, in blocks. */
    private static final double SWAY = 2.6;

    /** How bright the light over the float is in dark waters. */
    private static final int LAMP = 8;

    /** Ticks until the player can stroke an animal again. */
    private static final int PATS = 60;

    /** Ticks between two times that somebody is told what would make them stronger. */
    private static final int ADVICE = 20 * 60 * 5;

    /** What a step back wins with a fish in the field, as a part of the bar for every block. */
    private static final double TUG = 0.025;

    /** So many times somebody reads why they do not get any farther. */
    private static final int HELD = 3;

    /** Whoever has caught so many fish has found out about the steps back. */
    private static final int KNOWS = 40;

    private final LowiskoPlugin game;
    private final Player player;
    private final Journal journal;
    private final RandomGenerator random = RandomGenerator.getDefault();
    private final NamespacedKey still;

    /** Takes the hands off everything else while the line is out. */
    private final NamespacedKey line;

    private Phase phase = Phase.IDLE;
    private FishHook hook;

    /** What is seen of it. */
    private Bob bob;

    private int left;
    private double trailAngle;
    private Fish fish;

    /** What bites next, to try it out. */
    private Knack.Bite ordered;

    private Reel reel;

    /** Keeps whoever fights on foot near the water; null for somebody who sits in a boat. */
    private Leash leash;

    /** How often the line has held them, and whether they have read what a step back does. */
    private int held;

    private boolean stepped;
    private Tussle tussle;
    private Duel duel;
    private Vector cast;
    private FightLevel level = FightLevel.SREDNI;
    private int fights;
    private boolean baited;
    private int ticks;
    private int dry;
    private boolean landed;
    private int titled;

    /** When the last fish went away because nobody clicked. */
    private int slipped = -LATE;

    /** Where the light over the float is; null without one. */
    private Location lamp;

    /** The flag on the float, if the side of the ship hides the float itself; null without one. */
    private Pennant pennant;

    /** When the player stroked an animal last. */
    private int patted = -PATS;

    /** The event the float fell into, null anywhere else; it counts for all that this cast brings. */
    private Almanac.Entry feast;

    /** The number of the last event of which the player has read here what it does. */
    private long greeted = -1;

    /** The float lies in the light of a star, or did so while it waited. */
    private boolean lit;

    /** What the place where the float lies did for the fish on the line. */
    private Grounds grounds = Grounds.of(Reach.BRZEG);

    private boolean pressed;
    private boolean grounded;

    /** What one hears of the fight on the bar. */
    private ReelSounds sounds = new ReelSounds();

    private boolean called;
    private boolean snapped;

    /** How strong the angler was when the fish on the line took the hook, see {@link Might}. */
    private int might;

    /** When it was told last what would make the angler stronger. */
    private int advised = -ADVICE;

    /** Where the float was a tick ago while it flies; null before that. */
    private Location flew;

    /** Who hangs on the line, whether the angler has pulled or lets them go, and whether this cast could not hook on to somebody. */
    private Player snagged;

    private boolean jerked;
    private boolean released;
    private boolean refused;
    private final Knack knack = new Knack();

    /** What takes the hook next, as soon as it is on its way to it, and what the rod had counted before. */
    private Knack.Bite bite;

    private Knack.Count before;

    /** Its shadow; a fish that has not been caught swims away with it. */
    private Lurker lurker;

    private FishShow show;

    /** The second fish of two hooks is shown when the first one is gone. */
    private Supplier<FishShow> next;

    private ChestShow chest;

    /** A skull from the bottom before the eyes of the angler. */
    private TrophyShow skull;

    /** The fight with a better fish, and for a moment after it the way back into the head. */
    private TussleShow scene;

    /** What the hand has to do now. */
    private final Prompt prompt;

    /** In a fight on the bar: a picture says when to press. Null without that. */
    private Coach coach;

    /** What stands below that picture first. */
    private TussleBar.Line praise = TussleBar.Line.EMPTY;

    /** For so many ticks more a picture explains the hard pull whenever it would work. */
    private int pulls;

    /** Until then the words of somebody else are on the screen. */
    private int yields;

    Angler(LowiskoPlugin game, Player player, Journal journal) {
        this.game = game;
        this.player = player;
        this.journal = journal;
        this.still = new NamespacedKey(game, "hol");
        this.line = new NamespacedKey(game, "zylka");
        this.prompt = new Prompt(player);
        // Whoever has caught fish before knows the fight and gets no more help with it.
        this.fights = Math.min(journal.caught, LESSONS.size());
        // Left behind when the server stopped in the middle of a fight.
        jumping(true);
    }

    /**
     * The next fish that bites, for trying them out.
     *
     * @param weight empty for whatever comes
     */
    void order(Species species, Optional<Mutation> mutation, Optional<Weight> weight) {
        Fish one = weight.map(heavy -> Fish.of(species, mutation, (heavy.from + heavy.to()) / 2.0 / Weight.WHOLE))
                .orElseGet(() -> Fish.of(species, mutation, random));
        ordered = Knack.Bite.of(one, market(species));
    }

    /** The next thing that bites is a skull from the bottom, to try it out. */
    void order(Trophy skull) {
        Fish shadow = Fish.of(Species.of(Island.PORT).getFirst(), Optional.empty(), random);
        ordered = new Knack.Bite(shadow, Optional.empty(), 0, Optional.of(skull), true, Island.PORT);
    }

    void level(FightLevel chosen) {
        level = chosen;
    }

    void welcome() {
        yields = ticks;
        // Not bold: with the biggest interface the letters of a title only just fit the screen.
        // Whoever comes back in the middle of the lessons may have something else to do than to cast.
        boolean goesOn =
                Course.next(journal).filter(step -> step != Course.Step.POMOST).isPresent();
        if (!goesOn && journal.caught == 0 && prompt.seen()) {
            title("<gradient:#8fe9ff:#4fb4ec>" + FishingGame.NAME, "", 50);
            return;
        }
        title(
                "<gradient:#8fe9ff:#4fb4ec>" + FishingGame.NAME,
                goesOn
                        ? "<white>Co teraz robić, czytasz <yellow>u góry"
                        : "<white>Zarzuć wędkę <yellow>prawym przyciskiem",
                110);
    }

    /** The event the line takes part in. */
    Optional<Almanac.Entry> feast() {
        return Optional.ofNullable(feast);
    }

    /** Whether the rod has to stay in the hand: without it the line would be gone together with the fish. */
    boolean busy() {
        return phase == Phase.BITE || phase == Phase.FIGHT || phase == Phase.BIG && !duel.loose();
    }

    /** Whether a fish holds the float under water and waits for the click. */
    boolean bites() {
        return phase == Phase.BITE;
    }

    /** Whoever is being taught does not wait longer than this for the next bite. */
    void hasten(int most) {
        if (phase == Phase.WAITING) {
            left = Math.min(left, most);
        }
    }

    /** Whether the player does something in a fight; a fish that only bites may be alone with the rod. */
    boolean fights() {
        return phase == Phase.FIGHT || phase == Phase.BIG && duel.struck;
    }

    /** Whether the rod is at rest: no line is in the water. */
    boolean idle() {
        return phase == Phase.IDLE;
    }

    /** Whether a fish turns in front of the player. */
    boolean shows() {
        return show != null;
    }

    /** The player looks through other eyes than their own: at a fight, or at what came of it. */
    boolean away() {
        return scene != null;
    }

    /** The keys that are down have changed; even a tap shorter than a tick counts. */
    void listens(Input input) {
        pressed |= input.isJump() || input.isSneak();
        if (scene != null) {
            scene.listens(input);
        }
    }

    /** The left button with the rod in the hand. */
    void hit() {
        if (phase == Phase.SNAG) {
            released = true;
        } else if (!busy()
                && scene == null
                && ticks >= patted + PATS
                && game.boats().pat(player)) {
            patted = ticks;
        }
    }

    /** Whether the player sits where a fight has put them, and may not get up. */
    boolean held(Entity vehicle) {
        return scene != null && scene.seats(vehicle);
    }

    /** A click while the eyes still fly back: they are there at once. True if there was something to skip. */
    boolean hurries() {
        if (scene == null || phase == Phase.FIGHT) {
            return false;
        }
        scene.remove();
        scene = null;
        endShow();
        return true;
    }

    void cast(FishHook thrown) {
        stop();
        endShow();
        hook = thrown;
        dry = 0;
        // The game's own fish never bite: everything that happens on the line comes from here.
        hook.setMaxWaitTime(Integer.MAX_VALUE / 2);
        hook.setMinWaitTime(Integer.MAX_VALUE / 2);
        hook.setApplyLure(false);
        landed = false;
        flew = player.getEyeLocation();
        refused = false;
        feast = null;
        game.deck().hold(player);
        // The next click pulls, whatever is in front of the eyes: the boat of a friend must not take it.
        Hands.off(player, line);
        Sounds.cast(player);
        wait(false);
    }

    /**
     * In dark waters the float has a little light, only on the screen of the angler: the server sends a light where the world has air.
     * Nothing has to be cleaned up if somebody leaves.
     */
    private void lamp(boolean on) {
        if (lamp != null) {
            player.sendBlockChange(lamp, lamp.getBlock().getBlockData());
            lamp = null;
        }
        Location over = on ? surface().getBlock().getLocation().add(0, 1, 0) : null;
        if (over != null
                && game.night(over.getX(), over.getZ())
                && over.getBlock().isEmpty()) {
            Light light = (Light) Material.LIGHT.createBlockData();
            light.setLevel(LAMP);
            player.sendBlockChange(over, light);
            lamp = over;
        }
    }

    private void wait(boolean again) {
        phase = Phase.WAITING;
        bite = null;
        lit = false;
        left = journal.wait(random.nextInt(WAIT_MIN, WAIT_MAX + 1)) + (again ? 20 : 0);
        if (again) {
            left = grounds().wait(left);
        }
        int shoal = again ? 0 : knack.swarm();
        called = !again && shoal == 0 && knack.calls(journal.rod.power);
        if (shoal > 0) {
            left = SHOAL;
            player.sendActionBar(Texts.text("<#7beb80><b>Ławica!</b> <white>"
                    + (shoal == 1
                            ? "To już ostatnia z niej"
                            : "Bierze od razu, a po niej jeszcze " + Words.fish(shoal - 1))));
        } else if (called) {
            left /= 2;
            Sounds.siren(player);
            player.sendActionBar(Texts.text("<#5fe0c8><b>Śpiew syreny</b> <white>woła następną rybę"));
        } else if (!again && !grounds().small()) {
            bait();
        }
        trailAngle = random.nextDouble() * Math.PI * 2;
    }

    /** Says how much fresh bait is left, and once that there is no more. The small fish near an island take none of it. */
    private void bait() {
        if (journal.bait > 0) {
            player.sendActionBar(Texts.text("<#6beb6b>Prezent od rybaka: <white>jeszcze " + Words.fish(journal.bait)));
        } else if (baited) {
            player.sendActionBar(Texts.text("<gray>Prezent od rybaka się skończył. Jutro da nowy."));
        }
        baited = journal.bait > 0;
    }

    /**
     * The player pulls the line.
     *
     * @return true if the line has to stay in the water
     */
    boolean pull() {
        if (phase == Phase.WAITING && ticks < slipped + LATE) {
            // Meant for the fish that has just gone: the line stays for the next one.
            return true;
        }
        if (phase == Phase.WAITING && landed && left <= TRAIL && journal.schooling.learns()) {
            player.sendActionBar(Texts.text("<yellow>Jeszcze nie! <white>Czekaj, aż spławik zniknie"));
            return true;
        }
        if (phase == Phase.BITE) {
            // The click of a player with a slow connection comes later.
            int late = BITE - left - Math.min(4, player.getPing() / 50);
            if (late <= SNAP && journal.can(Skill.ZACIECIE) && !bite.better()) {
                // In the next tick: the game is still busy with this click and its own line.
                snapped = true;
                journal.schooling.hooked(true);
            } else {
                hooked(late <= QUICK);
            }
            return true;
        }
        if (phase == Phase.FIGHT) {
            if (tussle != null) {
                scene.reel();
            } else {
                yank(reel);
            }
            return true;
        }
        if (phase == Phase.BIG && !duel.loose()) {
            if (duel.struck && duel.pulls()) {
                yank(duel.reel);
            } else {
                strike();
            }
            return true;
        }
        if (phase == Phase.SNAG) {
            // In the next tick, as with a fast click.
            jerked = true;
            return true;
        }
        stop();
        return false;
    }

    /** Whether somebody hangs on the line. */
    boolean snags() {
        return phase == Phase.SNAG;
    }

    /** Who hangs on the line, if somebody does. */
    Optional<Player> snagged() {
        return Optional.ofNullable(snagged);
    }

    /** Where the float lies in the water and waits, if it does. */
    Optional<Location> floats() {
        return landed && (phase == Phase.WAITING || phase == Phase.BIG && duel.loose())
                ? Optional.of(hook.getLocation())
                : Optional.empty();
    }

    /**
     * A fish that nobody has to fight with any more comes out of the water at the float, see {@link Booty}.
     *
     * @param haul whether there was room for it on board, if it stays there
     * @param room whether there was some before
     */
    void lifts(Fish prize, FishCard card, Optional<Journal.Haul> haul, boolean room) {
        Location water = surface();
        hook.remove();
        stop();
        Sounds.caught(player, water, prize.species().rarity);
        wipe();
        player.sendActionBar(Texts.text(""));
        game.cheers().hush(player, 60);
        endShow();
        show = new FishShow(game, player, eyes(), prize, water, card);
        haul.ifPresent(came -> aboard(came, room));
    }

    /** One hard pull in the middle of a fight, see {@link Skill#SZARPNIECIE}. */
    private void yank(Reel round) {
        if (round.yank()) {
            journal.schooling.pulled();
            Sounds.yank(player);
            surface().getWorld().spawnParticle(Particle.SPLASH, surface(), 40, 0.5, 0.1, 0.5, 0.1);
            surface().getWorld().spawnParticle(Particle.CRIT, surface().add(0, 0.5, 0), 14, 0.3, 0.3, 0.3, 0.3);
        }
    }

    /** The golden fish brings one of this kind: it leaps out of the water in front of the player, wherever they are. */
    void gift(Species species) {
        reelIn();
        endShow();
        Location water = player.getLocation();
        double yaw = Math.toRadians(water.getYaw());
        water.add(-Math.sin(yaw) * 3, 0, Math.cos(yaw) * 3);
        water.setY(Harbour.SEA + 0.95);
        caught(Fish.of(species, Optional.empty(), random), water, false, Catch.PLAIN, market(species));
    }

    /** Takes the line out of the water by itself, unless a fish is on it: the boat wants to move. */
    void reelIn() {
        if (phase == Phase.WAITING || phase == Phase.SNAG || phase == Phase.BIG && duel.loose()) {
            boolean words = phase == Phase.SNAG;
            hook.remove();
            stop();
            if (words) {
                wipe();
            }
        }
    }

    /** Somebody takes the player away from the water, whatever they are doing: a fish on the line swims off. */
    void letGo() {
        boolean lost = busy();
        clear();
        if (lost) {
            escaped("Ryba odpływa");
        }
    }

    /** The strength that the better fish on the line needs. */
    private int needs() {
        return Might.needs(fish.species().rarity, bite.market());
    }

    private void hooked(boolean quick) {
        phase = Phase.FIGHT;
        journal.schooling.hooked(quick);
        prompt.ends();
        if (bite.better()) {
            Sounds.hook(player, quick);
            jumping(false);
            lands();
            might = game.might(journal, hook.getX(), hook.getZ());
            tussle = new Tussle(
                    fish,
                    level,
                    journal.grip(level),
                    journal.rod.power,
                    Might.lacks(needs(), might),
                    quick,
                    // Also somebody with a full album has to learn this first.
                    !journal.schooling.fought(),
                    journal.schooling.orders(),
                    random);
            scene = new TussleShow(
                    game,
                    player,
                    fish,
                    tussle,
                    hook,
                    journal.rod,
                    journal.mastery.shines(journal.rod),
                    journal.schooling);
            return;
        }
        Grip grip = journal.grip(level).pulls(Might.pull(journal.rod, bite.market()));
        reel = new Reel(bite.pulls(), level, grip, quick, fights == 0, journal.rod.power, random);
        cast = hook.getLocation().toVector();
        Location stands = player.getLocation();
        leash = game.deck().aboard(player) ? null : new Leash(stands.getX(), stands.getZ(), hook.getX(), hook.getZ());
        pressed = false;
        sounds = new ReelSounds();
        jumping(false);
        Sounds.hook(player, quick);
        coach = fights < COACHED && prompt.seen() ? new Coach() : null;
        if (coach != null) {
            clears();
        }
        praise = fights == 1 ? TussleWords.BLINKS : quick ? TussleWords.QUICK : TussleBar.Line.EMPTY;
        pulls = 0;
        if (coach == null) {
            explains(quick ? "<gradient:#6beb6b:#c9ffb0><b>Szybkie zacięcie!" : "");
        }
        fights++;
    }

    /**
     * What somebody reads at the beginning of a fight on the bar who sees no pictures, or needs none any more.
     *
     * @param above praise for a quick click, or nothing
     */
    private void explains(String above) {
        if (fights < LESSONS.size()) {
            title(above, LESSONS.get(fights), 60);
        } else if (journal.can(Skill.SZARPNIECIE) && journal.schooling.explainsPull()) {
            if (!prompt.seen()) {
                title(above, "<white>W polu kliknij <yellow><b>prawym</b></yellow>: <#ff8a76>szarpnięcie", 40);
                return;
            }
            pulls = PULLS;
            if (!above.isEmpty()) {
                title("", above, 16);
            }
        } else if (leash != null && !stepped && journal.caught < KNOWS) {
            stepped = true;
            title(above, "<white>Cofaj się i ciągnij, wyjdzie <#8fe9ff>szybciej", 50);
        } else if (!above.isEmpty()) {
            title("", above, 16);
        }
    }

    void tick() {
        ticks++;
        prompt.tick();
        Sounds.ambience(player);
        // Only when the space bar is up again, or the player would hop at the end of every fight.
        if (grounded
                && phase != Phase.FIGHT
                && phase != Phase.BIG
                && !player.getCurrentInput().isJump()) {
            jumping(true);
        }
        if (show != null && !show.tick()) {
            show = next == null ? null : next.get();
            next = null;
        }
        if (chest != null && !chest.tick()) {
            chest = null;
        }
        if (skull != null && !skull.tick()) {
            skull = null;
        }
        if (lurker != null && !lurker.tick()) {
            lurker = null;
        }
        if (scene != null && tussle == null && !scene.tick()) {
            if (scene.shows() != null && show != null) {
                show.leaves();
            }
            scene = null;
        }
        if (phase == Phase.IDLE) {
            casts();
            return;
        }
        // Not isValid: that is false also for a moment after the player arrived in this world.
        if (hook.isDead()) {
            boolean lost = busy() || phase == Phase.SNAG;
            if (tussle != null) {
                scene.ends(false);
            }
            stop();
            if (lost) {
                escaped("Żyłka wróciła do wędki");
            }
            return;
        }
        // Not in the moment of the cast: then the hook is not in the world yet.
        if (bob == null && hook.isInWorld()) {
            bob = new Bob(game, player, hook, journal);
        }
        switch (phase) {
            case WAITING -> waiting();
            case BITE -> biting();
            case FIGHT -> fighting();
            case BIG -> big();
            case SNAG -> snagging();
            case IDLE -> {}
        }
        flag();
    }

    /** The flag stands on the float for as long as somebody has to find it over the side of their ship. */
    private void flag() {
        boolean floats = hook != null
                && landed
                && tussle == null
                && (duel == null || !duel.struck)
                && game.boats().hides(player);
        if (pennant != null && !floats) {
            pennant.remove();
            pennant = null;
            // In a fight the angler looks at something else.
            if (scene == null && bob != null) {
                bob.shows(player, true);
            }
        } else if (pennant == null && floats) {
            pennant = new Pennant(game, player, hook.getLocation());
            // It has a float of its own.
            if (bob != null) {
                bob.shows(player, false);
            }
        }
        if (pennant != null) {
            pennant.tick(hook.getLocation(), busy());
        }
    }

    private void waiting() {
        if (hook.getState() != FishHook.HookState.BOBBING) {
            if (hook.isOnGround()) {
                if (++dry == 15) {
                    player.sendActionBar(
                            Texts.text("<yellow>Spławik musi wpaść do wody.</yellow> <gray>Kliknij i rzuć dalej."));
                    // Nothing bites there: a click at a seller or a boat is meant for them again.
                    Hands.on(player, line);
                }
            } else if (!landed) {
                flies();
            }
            return;
        }
        if (!landed) {
            landed = true;
            // It may have rolled off a pier, see above.
            Hands.off(player, line);
            Sounds.land(player, surface());
            lamp(true);
            arrive();
        }
        if (feast != null && ticks % 5 == 0) {
            hurry();
        }
        boolean whirl = feast != null && feast.occasion() == Occasion.WIR;
        if ((left > TRAIL || whirl) && ticks % 10 == 0) {
            duel = game.giants().tempt(this, player, journal, level, hook).orElse(null);
            if (duel != null) {
                turnsBack();
                phase = Phase.BIG;
                return;
            }
        }
        if (called && ticks % 8 == 0) {
            surface()
                    .getWorld()
                    .spawnParticle(Particle.NOTE, surface().add(0, 0.5, 0), 0, random.nextDouble(), 0, 0, 1);
        }
        if (--left > 0) {
            if (left == TRAIL) {
                Sounds.trail(player, surface());
            }
            if (left <= TRAIL) {
                double away = 0.3 + 4.2 * left / TRAIL;
                double angle = trailAngle + Math.sin(left * 0.35) * 0.35;
                Location at = surface().add(Math.cos(angle) * away, 0, Math.sin(angle) * away);
                comes(at, 1 - left / (double) TRAIL);
                at.getWorld().spawnParticle(Particle.FISHING, at, 3, 0.08, 0, 0.08, 0.01);
                at.getWorld().spawnParticle(Particle.BUBBLE, at.subtract(0, 0.15, 0), 1, 0.05, 0, 0.05, 0);
            }
            return;
        }
        if (bite == null) {
            decide();
        }
        fish = bite.fish();
        if (bite == ordered) {
            ordered = null;
        }
        phase = Phase.BITE;
        snapped = false;
        boolean told = true;
        if (feast != null && fish.species().occasion == feast.occasion() && !bite.sunken()) {
            spark(String.format("<#%06x><b>Gość!</b> <white>Taka ryba bierze tylko tutaj", feast.occasion().colour));
        } else if (bite.sign()) {
            spark(Knack.sign(journal.rod.power, bite));
        } else {
            told = false;
        }
        left = BITE;
        splash(14);
        Sounds.bite(player);
        call(told);
    }

    /**
     * Says that a fish bites, and what to click as long as the player still learns that.
     *
     * @param told whether the line above the hotbar says something about this bite already
     */
    private void call(boolean told) {
        Schooling.Call call = journal.schooling.call();
        boolean big = call == Schooling.Call.BIG;
        String colour = "";
        String what = "";
        if (journal.can(Skill.OKO)) {
            // The eye of the angler sees through the water.
            colour = String.format("<#%06x>", bite.colour());
            what = colour + kind();
        }
        // Somebody who nearly knows it does not lose the words that are there for it.
        if (prompt.seen() && (big || call == Schooling.Call.SMALL && !taken())) {
            TussleBar.Line words = big ? TussleWords.BITES : TussleBar.Line.EMPTY;
            prompt.shows(
                    Gestures.Kind.CLICK,
                    what.isEmpty() ? words : TussleWords.bites(kind(), bite.colour()),
                    TussleBar.Line.EMPTY,
                    BITE - 6);
            if (!big && !told) {
                player.sendActionBar(CLICK);
            }
            return;
        }
        if (big) {
            title(
                    (what.isEmpty() ? "<yellow>" : colour) + "<b>!",
                    (what.isEmpty() ? "<white>Bierze!" : what) + " <white>Kliknij <yellow><b>prawym",
                    BITE - 6);
            return;
        }
        if (!what.isEmpty()) {
            title("", what, BITE - 6);
        }
        if (call == Schooling.Call.SMALL && !told) {
            player.sendActionBar(CLICK);
        } else if (call == Schooling.Call.SMALL && what.isEmpty()) {
            title("", "<yellow>Prawy przycisk!", BITE - 6);
        }
    }

    /** What has taken the hook, for an eye that sees through the water. */
    private String kind() {
        return bite.skull().isPresent()
                ? "Coś z dna!"
                : bite.chest() > 0 ? "Skrzynia!" : fish.species().rarity.label + " ryba!";
    }

    /** The float is in the air: far out it hooks on to people in other boats. */
    private void flies() {
        Location from = flew;
        flew = hook.getLocation();
        Optional<Thieves.Touch> touch = game.thieves().struck(player, journal, from, flew);
        if (touch.isEmpty()) {
            return;
        }
        if (touch.get().shield().isPresent()) {
            if (!refused) {
                refused = true;
                game.thieves().refuse(player, touch.get());
            }
            return;
        }
        phase = Phase.SNAG;
        left = Thieves.HOLDS;
        jerked = false;
        released = false;
        snagged = touch.get().other();
        hook.setHookedEntity(snagged);
        game.thieves().hooked(player, snagged);
    }

    /** Somebody hangs on the line: the angler pulls, or lets them go. */
    private void snagging() {
        Player other = snagged;
        boolean pulls = jerked;
        if (!pulls && !released && --left > 0 && game.thieves().holds(player, other)) {
            if (left % 20 == 0) {
                Sounds.slack(player);
            }
            return;
        }
        hook.remove();
        stop();
        wipe();
        if (pulls) {
            game.thieves().pull(player, journal, other);
        } else {
            game.boats().tell(player, "<gray>Żyłka puszcza. Nikt nic nie traci.");
        }
    }

    private void decide() {
        before = knack.count();
        if (ordered != null) {
            // What is caught out at sea counts as that, also when it was ordered.
            grounds = grounds();
            bite = ordered;
        } else {
            bite = game.lessons()
                    .wants(player)
                    .map(species -> {
                        grounds = grounds();
                        // A light one: the first fight with each kind is there to be won.
                        return Knack.Bite.of(Fish.of(species, Optional.empty(), LIGHT), market(species));
                    })
                    .orElseGet(this::swimming);
        }
    }

    /** What is going to take the hook is on its way, and so far it is only a shadow. What lies on the bottom has none. */
    private void comes(Location mouth, double near) {
        if (bite == null) {
            decide();
            lands();
            if (!bite.sunken()) {
                lurker = new Lurker(game, player, bite.fish(), mouth, ahead(), hook.getLocation());
            }
        }
        if (!bite.sunken()) {
            lurker.comes(mouth, hook.getLocation(), near);
        }
    }

    /** The way from the angler to the float, one block long and flat. */
    private Vector ahead() {
        Vector way =
                hook.getLocation().subtract(player.getLocation()).toVector().setY(0);
        return way.lengthSquared() < 0.01 ? new Vector(0, 0, 1) : way.normalize();
    }

    /** The fish that was on its way or on the line swims off: as if one that has not bitten had never been there. */
    private void turnsBack() {
        if (phase == Phase.WAITING && bite != null) {
            knack.back(before);
            bite = null;
        }
        if (lurker != null) {
            lurker.leaves();
        }
    }

    /** The fish is out of the water, or somebody else shows it from now on. */
    private void lands() {
        if (lurker != null) {
            lurker.remove();
            lurker = null;
        }
    }

    /** The float has fallen into the water: here it is decided whether it takes part in an event. */
    private void arrive() {
        Location at = hook.getLocation();
        Optional<Almanac.Entry> event = game.occasions().now();
        feast = event.filter(entry -> entry.reaches(at.getX(), at.getZ())).orElse(null);
        Grounds here = grounds();
        left = here.wait(left);
        if (!called && !refused) {
            event.flatMap(entry -> hint(entry, at)).ifPresentOrElse(player::sendActionBar, () -> {
                if (feast == null) {
                    tell(here, at);
                }
            });
        }
        // The bait falls into little pieces of its own colour.
        surface()
                .getWorld()
                .spawnParticle(
                        Particle.DUST,
                        surface().add(0, 0.15, 0),
                        12 + 4 * journal.lure.ordinal(),
                        0.35,
                        0.12,
                        0.35,
                        new Particle.DustOptions(Color.fromRGB(journal.lure.colour), 1.1f));
        hurry();
    }

    /** What this place does for the player right now. */
    private Grounds grounds() {
        Location at = hook.getLocation();
        return game.grounds(at.getX(), at.getZ()).crew(game.boats().cheer(player));
    }

    /** What an event does here, once, or that the float has fallen beside it. */
    private Optional<Component> hint(Almanac.Entry entry, Location at) {
        if (feast != null && entry.number() == greeted) {
            return Optional.empty();
        }
        greeted = feast == null ? greeted : entry.number();
        return Notices.cast(entry.occasion(), entry.away(at.getX(), at.getZ())).map(Texts::text);
    }

    /** What the angler can expect here. */
    private void tell(Grounds here, Location at) {
        if (here.small()) {
            // The first fish of all are caught from the pier.
            if (journal.sold > 0) {
                int more = Lagoon.here(at.getX()) ? 0 : Coast.farther(at.getX(), at.getZ());
                player.sendActionBar(Texts.text("<#ffd36b>Przy brzegu biorą tylko małe ryby. <white>"
                        + (more == 0
                                ? "Popłyń na otwarte morze!"
                                : "Dobre są <yellow>" + Coast.blocks(more) + "<white> dalej!")));
            }
            return;
        }
        List<String> why = new ArrayList<>();
        if (here.reach() == Reach.GLEBIA) {
            why.add("<#6fc6ff>głębina");
        }
        game.groundbaits()
                .at(at.getX(), at.getZ())
                .ifPresent(patch -> why.add(patch.kind().coloured()));
        if (game.birds().over(at.getX(), at.getZ())) {
            why.add("<#fff3b0>ptaki");
        }
        if (game.boats().cheer(player) > 0) {
            why.add("<#ffc93c>razem na łódce");
        }
        List<String> all = new ArrayList<>();
        if (!why.isEmpty()) {
            all.add(String.join(" <white>+ ", why) + "<white>: <#6beb6b>szczęście +" + here.luck() + "%");
        }
        game.groundbaits()
                .calm(at.getX(), at.getZ())
                .map(Patch::kind)
                .ifPresent(kind -> all.add(kind.coloured() + "<white>: <#6beb6b>Siła +" + kind.calm));
        if (!all.isEmpty()) {
            player.sendActionBar(Texts.text(String.join("<white>, ", all)));
        }
    }

    /** At some events fish come faster. A star may also fall on a float that waits already. */
    private void hurry() {
        if (feast == null) {
            return;
        }
        Location at = hook.getLocation();
        if (!lit
                && feast.occasion() == Occasion.GWIAZDY
                && Stars.lit(feast, game.occasions().clock() / 1000.0 - feast.begins(), at.getX(), at.getZ())) {
            lit = true;
            spark(String.format(
                    "<#%06x><b>Światło gwiazdy!</b> <white>Zaraz weźmie coś wyjątkowego", feast.occasion().colour));
        }
        left = Feast.wait(feast.occasion(), lit, left);
    }

    /** What takes the hook here: the luck of the player says how rare it is, the place says which fish. */
    private Knack.Bite swimming() {
        Location at = hook.getLocation();
        Island waters = Voyage.waters(journal, at.getX(), at.getZ());
        grounds = grounds();
        return feast == null
                ? knack.bite(waters, grounds, journal, random)
                : Feast.bite(feast.occasion(), lit, waters, grounds, journal, knack, random);
    }

    /** The power of the rod did something: a line for the angler and sparks over the water. */
    private void spark(String words) {
        player.sendActionBar(Texts.text(words));
        Sounds.power(player);
        if (hook != null) {
            surface()
                    .getWorld()
                    .spawnParticle(Particle.ELECTRIC_SPARK, surface().add(0, 0.4, 0), 24, 0.4, 0.4, 0.4, 0.3);
        }
    }

    /** A big fish took the hook and the player clicked. */
    private void strike() {
        if (duel.struck) {
            pressed = true;
            return;
        }
        duel.struck = true;
        prompt.ends();
        journal.schooling.hooked(true);
        pressed = false;
        sounds = new ReelSounds();
        jumping(false);
        Sounds.hook(player, true);
    }

    /** The {@link Beast} leads the fight; here is only the hand of the player on the bar. */
    private void big() {
        Input input = player.getCurrentInput();
        boolean held = pressed || input.isJump() || input.isSneak();
        pressed = false;
        duel.presses(held || input.isForward() || input.isBackward() || input.isLeft() || input.isRight());
        Reel round = duel.reel;
        if (duel.pulls()) {
            round.tick(held);
            showBar(round, duel.beast.giant.colour());
            if (round.begun()) {
                fightSounds(round);
            }
            coaches(round, held);
        }
        if (duel.word == Duel.Word.MISSED) {
            duel = null;
            wipe();
            journal.schooling.slipped();
            slipped = ticks;
            player.sendActionBar(Texts.text("<gray>Odpłynęła. Gdy spławik zniknie, klikaj od razu!"));
            wait(true);
        } else if (duel.word == Duel.Word.OVER) {
            hook.remove();
            stop();
        }
    }

    /** Whoever has never caught anything sees the click that throws out the line, until they do it. */
    private void casts() {
        if (journal.caught == 0
                && prompt.seen()
                && !taken()
                && game.boats().mayFish(player)
                && player.getInventory().getItemInMainHand().getType() == Material.FISHING_ROD) {
            prompt.shows(Gestures.Kind.CLICK, TussleWords.CAST, TussleBar.Line.EMPTY, 2);
        }
    }

    /** Whoever fights for the first time sees all the time whether the space bar has to be down. */
    private void coaches(Reel round, boolean held) {
        if (coach == null || !prompt.on() && taken()) {
            return;
        }
        Gestures.Kind kind = coach.says(round, !round.begun(), held, ticks);
        prompt.shows(kind, TussleWords.thumb(kind), praise, 2);
        praise = TussleBar.Line.EMPTY;
    }

    /** The click for the hard pull is on the screen only while it would work. */
    private void pullsNow() {
        if (pulls > 0 && reel.begun() && reel.inside() && reel.yankable() && !taken()) {
            pulls--;
            prompt.shows(Gestures.Kind.CLICK, TussleWords.YANK, TussleBar.Line.EMPTY, 3);
        }
    }

    /**
     * Somebody has their first big fish on the line and sees all the time what to do.
     *
     * @param first what stands below the picture at the beginning
     * @param above what somebody without our pictures reads instead, in big letters
     * @param below the same in smaller ones
     */
    void learns(TussleBar.Line first, String above, String below, int length) {
        if (!prompt.seen()) {
            title(above, below, length);
            return;
        }
        coach = new Coach();
        praise = first;
        clears();
    }

    /**
     * News in the middle of a fight; whoever still learns goes on seeing the picture above it.
     *
     * @param line what stands below the picture then
     * @param below what everybody else reads
     */
    void tells(TussleBar.Line line, String below, int length) {
        if (coach == null) {
            title("", below, length);
        } else {
            praise = line;
        }
    }

    /** Somebody else writes on the screen now, for so many ticks. */
    void yields(int length) {
        prompt.drops();
        yields = Math.max(yields, ticks + length);
    }

    /** Nobody reads any longer what stood there: somebody who learns needs the picture now. */
    private void clears() {
        titled = ticks;
        yields = ticks;
    }

    /** What somebody else wrote goes away already after so many ticks. */
    void lifts(int length) {
        yields = Math.min(yields, ticks + length);
    }

    /** Whether there are words in the middle of the screen that a picture would cover. */
    private boolean taken() {
        return ticks < Math.max(titled, yields);
    }

    private void showBar(Reel round, int colour) {
        boolean blink = round.nervous() && ticks / 2 % 2 == 0;
        Texts.bar(player, round, round.frozen() ? FROZEN : blink ? NERVOUS : colour);
    }

    private void biting() {
        if (snapped) {
            snapped = false;
            Location water = surface();
            Knack.Bite prize = bite;
            hook.remove();
            lands();
            stop();
            Sounds.hook(player, true);
            title("", "<#ff8a76><b>Błyskawiczne zacięcie!", 20);
            land(prize, water, true, Catch.PLAIN);
            return;
        }
        // The float is held under water, and lets go now and then.
        if (left % 9 > 2) {
            hook.setVelocity(new Vector(0, -0.12, 0));
        }
        if (lurker != null) {
            lurker.pulls(hook.getLocation(), 0);
        }
        if (--left <= 0) {
            fish = null;
            turnsBack();
            wipe();
            journal.schooling.slipped();
            slipped = ticks;
            player.sendActionBar(Texts.text("<gray>Ryba odpłynęła. Klikaj od razu, gdy spławik zniknie."));
            wait(true);
        }
    }

    private void fighting() {
        if (tussle != null) {
            tussling();
            return;
        }
        Input input = player.getCurrentInput();
        walks();
        boolean held = pressed || input.isJump() || input.isSneak();
        Reel.State state = reel.tick(held);
        pressed = false;
        showBar(reel, bite.colour());
        coaches(reel, held);
        pullsNow();
        drag();
        if (state == Reel.State.FIGHTING) {
            if (reel.begun()) {
                fightSounds(reel);
            }
            return;
        }
        Location water = surface();
        boolean caught = state == Reel.State.CAUGHT;
        boolean perfect = reel.perfect();
        Knack.Bite prize = bite;
        hook.remove();
        if (caught) {
            lands();
        }
        stop();
        if (caught) {
            land(prize, water, perfect, Catch.PLAIN);
        } else {
            escaped("Ryba się zerwała");
        }
    }

    /** Whoever goes back pulls the fish along, and nobody runs away with it: the line holds them. */
    private void walks() {
        if (leash == null) {
            return;
        }
        Location at = player.getLocation();
        double back = leash.back(at.getX(), at.getZ());
        if (back > 0 && reel.begun() && reel.inside()) {
            reel.wins(TUG * back);
        }
        leash.pull(at.getX(), at.getZ()).ifPresent(pull -> {
            // Whoever falls or swims goes on doing that.
            player.setVelocity(
                    new Vector(pull.x(), Math.min(0, player.getVelocity().getY()), pull.z()));
            if (ticks % 6 == 0) {
                Sounds.slack(player);
            }
            if (held < HELD && ticks >= titled) {
                held++;
                title("", "<white>Żyłka trzyma! <gray>Dalej nie pójdziesz", 30);
            }
        });
    }

    /** The fight with a better fish. */
    private void tussling() {
        Tussle.State state = scene.fight();
        if (tussle.won()) {
            pullUp();
        }
        if (state == Tussle.State.FIGHTING) {
            return;
        }
        Location water = scene.water();
        boolean perfect = tussle.perfect();
        int pays = tussle.pays();
        Knack.Bite prize = bite;
        boolean caught = state == Tussle.State.CAUGHT;
        if (!caught) {
            advises();
        }
        scene.ends(caught);
        hook.remove();
        stop();
        if (caught) {
            journal.tussles++;
            land(prize, water, perfect, pays);
        } else {
            // The scene says it itself.
            Sounds.lost(player);
            titled = ticks + 40;
        }
    }

    /** The fish was too strong: what would help? Not after every one of them. */
    private void advises() {
        int needs = needs();
        int lacks = Might.lacks(needs, might);
        if (lacks == 0 || ticks < advised + ADVICE) {
            return;
        }
        Advice.of(journal, lacks, Advice.calmed(journal, might), false).ifPresent(words -> {
            advised = ticks;
            player.sendMessage(Texts.text(Advice.fish(needs, might, words)));
        });
    }

    /** The chest that hung on the line beside the fish. */
    private void pullUp() {
        long shells = Knack.sunken(bite.market(), random);
        journal.purse = journal.purse.plus(shells);
        Sounds.treasure(player);
        scene.chest(shells);
        game.save(player);
    }

    /** From where the player looks at what they have caught: after a fight their eyes are still on the way back. */
    private Location eyes() {
        return scene != null ? scene.eyesAfter() : player.getEyeLocation();
    }

    /**
     * Whatever was on the line is out of the water.
     *
     * @param pays percent of the price, after a good fight
     */
    private void land(Knack.Bite prize, Location water, boolean perfect, int pays) {
        Mastery.landed(journal, prize, !grounds.small(), perfect)
                .ifPresent(step -> game.cheers().mastery(player, step));
        if (!grounds.small()) {
            journal.trophies.landed(prize.skull().isPresent());
        }
        if (prize.skull().isPresent()) {
            if (skull != null) {
                skull.remove();
            }
            skull = game.trophies().found(player, journal, prize.skull().get(), water, prize.market());
            count(Feast.CHEST);
            return;
        }
        if (prize.chest() > 0) {
            treasure(prize.chest(), water);
            count(Feast.CHEST);
            return;
        }
        if (!grounds.small()) {
            journal.offshore++;
            game.crews().landed(player, journal, prize.fish().species().rarity);
            prize.second().ifPresent(other -> game.crews().landed(player, journal, other.species().rarity));
        }
        caught(prize.fish(), water, perfect, pays, prize.market());
        prize.second().ifPresent(other -> second(other, water, prize.market()));
        count(prize.second().isPresent() ? 2 : 1);
        if (knack.gathers(journal, perfect, random)) {
            spark("<#7beb80><b>Ławica!</b> <white>Pięć następnych ryb bierze od razu");
            water.getWorld().spawnParticle(Particle.FISHING, water, 60, 2.2, 0, 2.2, 0.05);
            water.getWorld().spawnParticle(Particle.BUBBLE_POP, water, 40, 2, 0.05, 2, 0.02);
        }
    }

    /** What was caught at an event counts for the treasure map. */
    private void count(int worth) {
        if (feast != null) {
            game.occasions().took(player, journal, feast, worth);
        }
    }

    /** The fight can be heard, and what happens to the fish is seen on the water. */
    private void fightSounds(Reel reel) {
        for (ReelSounds.Event event : sounds.tick(player, reel, ticks)) {
            Location at = surface();
            switch (event) {
                case WARNS -> {
                    if (journal.rod.power == Power.SWIATLO) {
                        at.getWorld().spawnParticle(Particle.END_ROD, at.add(0, 0.3, 0), 6, 0.2, 0.2, 0.2, 0.05);
                    }
                }
                case FREEZES ->
                    at.getWorld().spawnParticle(Particle.SNOWFLAKE, at.add(0, 0.2, 0), 30, 0.5, 0.2, 0.5, 0.05);
                case HOLDS -> title("", "<#b48cff><b>Obsydianowa żyłka</b> <white>trzyma!", 26);
            }
        }
    }

    /** The float follows the fish on the bar to both sides, deep under the water, and comes closer with the progress. */
    private void drag() {
        Vector way = cast.clone().subtract(player.getLocation().toVector()).setY(0);
        if (way.lengthSquared() < 1) {
            return;
        }
        Vector side = new Vector(-way.getZ(), 0, way.getX()).normalize().multiply((reel.fish() - 0.5) * 2 * SWAY);
        Vector goal = cast.clone()
                .subtract(way.clone().multiply(0.45 * reel.progress()))
                .add(side);
        goal.setY(Shade.WATER - Lurker.hangs(reel.progress()));
        Vector pull = goal.subtract(hook.getLocation().toVector()).multiply(0.22);
        hook.setVelocity(new Vector(
                Math.clamp(pull.getX(), -0.4, 0.4),
                Math.clamp(pull.getY(), -0.4, 0.4),
                Math.clamp(pull.getZ(), -0.4, 0.4)));
        if (lurker != null) {
            lurker.pulls(hook.getLocation(), reel.progress());
        }
        if (ticks % 3 == 0) {
            splash(2);
        }
        if (ticks % 14 == 0) {
            Sounds.struggle(player, surface());
        }
    }

    private void caught(Fish prize, Location water, boolean perfect, int pays, Island market) {
        Species species = prize.species();
        boolean strained = journal.rod.strains(prize);
        Fish landed = journal.rod.land(prize);
        boolean room = !journal.full();
        Journal.Haul haul = journal.land(market, prize, pays);
        Catch note = haul.fish();
        boolean first = note.first();
        Sounds.caught(player, water, species.rarity);
        player.sendActionBar(Texts.text(""));
        int learned = Practice.fish(species.rarity, first, perfect);
        FishCard card = new FishCard(landed, note, strained, perfect, Practice.learns(journal, learned));
        FishShow.Trophy trophy = scene == null ? null : scene.shows();
        if (trophy == null) {
            show = new FishShow(game, player, eyes(), landed, water, card);
        } else {
            show = new FishShow(game, player, trophy, landed, water, card);
            scene.celebrates(show.arrives());
        }
        game.practise(player, learned);
        reward(knack.caught(journal.rod.power, note, perfect));
        if (journal.rod.power == Power.ZAR) {
            water.getWorld().spawnParticle(Particle.FLAME, water, 30, 0.3, 0.3, 0.3, 0.06);
            water.getWorld().spawnParticle(Particle.LARGE_SMOKE, water, 8, 0.3, 0.2, 0.3, 0.02);
        }
        if (knack.storm(journal.rod.power)) {
            water.getWorld().strikeLightningEffect(water);
            title("<#c9b6ff><b>BURZA!", "<white>Rzuć znowu: czeka coś <#c77dff><b>epickiego", 60);
        }
        game.caught(player, note);
        aboard(haul, room);
        everything();
    }

    /**
     * A fish found its place with the others, or it did not.
     *
     * @param room whether there was room before
     */
    private void aboard(Journal.Haul haul, boolean room) {
        if (haul.gone().isPresent()) {
            String gone = Species.label(haul.gone().get().species());
            spark("<#ff9a8a><b>Brak miejsca!</b> <white>"
                    + (haul.lost() ? "Ryba odpłynęła." : "Odpłynęła tańsza: " + gone + ".")
                    + " <yellow>Popłyń do rybaka.");
        } else if (room && journal.full()) {
            game.cheers()
                    .say(
                            player,
                            "<#ffd36b><b>Pełno ryb!",
                            "<white>Sprzedaj je <yellow>rybakowi <white>na wyspie",
                            70,
                            Cheers.Size.BIG);
        }
    }

    /** Whose prices are paid for a fish: those of its island, for a guest those of the farthest waters the player knows. */
    private Island market(Species species) {
        return species.island == null ? journal.farthest() : species.island;
    }

    private void reward(Knack.Bonus bonus) {
        if (bonus.shells() > 0) {
            journal.purse = journal.purse.plus(bonus.shells());
        }
        if (!bonus.words().isEmpty()) {
            spark(bonus.words());
        }
    }

    /** The fish on the other of two hooks. */
    private void second(Fish other, Location water, Island market) {
        boolean strained = journal.rod.strains(other);
        Fish landed = journal.rod.land(other);
        boolean room = !journal.full();
        Journal.Haul haul = journal.land(market, other);
        Catch note = haul.fish();
        game.caught(player, note);
        boolean first = note.first();
        int learned = Practice.fish(landed.species().rarity, first, false);
        int taught = Practice.learns(journal, learned);
        game.practise(player, learned);
        next = () ->
                new FishShow(game, player, eyes(), landed, water, new FishCard(landed, note, strained, false, taught));
        spark((journal.rod.power == Power.DWA_HACZYKI
                        ? "<#ff7fa8><b>Dwa haczyki!</b>"
                        : feast != null && feast.occasion() == Occasion.LAWICA
                                ? "<#ffc93c><b>Ławica pełna ryb!</b>"
                                : "<#ff7fa8><b>Dwie naraz!</b>")
                + " <white>Druga ryba: <b>" + landed.species().label + "</b>, "
                + Fish.weight(landed.kilograms()));
        aboard(haul, room);
    }

    /** The magnetic rod or a lucky hand pulled out a chest. */
    private void treasure(long shells, Location water) {
        journal.purse = journal.purse.plus(shells);
        game.practise(player, Practice.CHEST);
        water.getWorld().spawnParticle(Particle.SPLASH, water, 40, 0.4, 0.1, 0.4, 0.1);
        player.sendActionBar(Texts.text(""));
        if (chest != null) {
            chest.remove();
        }
        chest = new ChestShow(game, player, water, shells);
        game.save(player);
    }

    /** Every fish of every island is in the album: the rainbow rod. */
    private void everything() {
        for (Island island : Island.values()) {
            if (journal.album.species(island) < Island.SPECIES) {
                return;
            }
        }
        if (journal.rods.contains(Rod.TECZOWA)) {
            return;
        }
        Shop.give(journal, Rod.TECZOWA);
        game.save(player);
        title("<rainbow><b>Cały album!", "<white>Nagroda: " + Tackle.coloured(Rod.TECZOWA), 90);
    }

    private void endShow() {
        if (show != null) {
            show.remove();
            show = null;
        }
        next = null;
        if (chest != null) {
            chest.remove();
            chest = null;
        }
        if (skull != null) {
            skull.remove();
            skull = null;
        }
    }

    private void escaped(String why) {
        Sounds.lost(player);
        player.sendActionBar(Texts.text(""));
        title("", "<#ff8a8a>" + why, 24);
    }

    /** The water right above the float. */
    private Location surface() {
        Location at = hook.getLocation();
        at.setY(Harbour.SEA + 0.95);
        return at;
    }

    private void splash(int drops) {
        surface().getWorld().spawnParticle(Particle.SPLASH, surface(), drops, 0.15, 0, 0.15, 0.05);
        if (journal.mastery.shines(journal.rod)) {
            surface().getWorld().spawnParticle(Particle.WAX_ON, surface(), 1 + drops / 3, 0.25, 0.1, 0.25, 0);
        }
    }

    void title(String above, String below, int length) {
        prompt.drops();
        Texts.title(player, above, below, length);
        titled = ticks + length + 8;
    }

    /**
     * Shows as a moving picture what the hand has to do now.
     *
     * @param words a few of them right below it
     * @param first what stands there for a moment before them, or nothing
     * @param above what somebody without our pictures reads instead in big letters, or nothing
     * @param below the same in smaller ones
     */
    void shows(Gestures.Kind kind, TussleBar.Line words, TussleBar.Line first, String above, String below, int length) {
        if (!prompt.seen()) {
            title(above, below, length);
            return;
        }
        prompt.shows(kind, words, first, length);
        titled = ticks + length + 8;
    }

    /** Nothing stands in the middle of the screen any more. */
    private void wipe() {
        prompt.drops();
        player.clearTitle();
    }

    /** Whether the space bar jumps; in a fight it only moves the field. */
    private void jumping(boolean on) {
        AttributeInstance jump = player.getAttribute(Attribute.JUMP_STRENGTH);
        if (jump == null) {
            return;
        }
        jump.removeModifier(still);
        grounded = !on;
        if (!on) {
            jump.addTransientModifier(new AttributeModifier(still, -1, AttributeModifier.Operation.MULTIPLY_SCALAR_1));
        }
    }

    private void stop() {
        lamp(false);
        turnsBack();
        phase = Phase.IDLE;
        if (hook != null) {
            game.deck().free(player);
            Hands.on(player, line);
        }
        if (duel != null) {
            duel.end();
            duel = null;
        }
        hook = null;
        if (bob != null) {
            bob.remove();
            bob = null;
        }
        snagged = null;
        fish = null;
        bite = null;
        reel = null;
        coach = null;
        prompt.ends();
        leash = null;
        tussle = null;
        if (pennant != null) {
            pennant.remove();
            pennant = null;
        }
    }

    /** The player leaves the game. */
    void leave() {
        boolean signs = clear();
        Sounds.silence(player);
        player.sendActionBar(Texts.text(""));
        if (signs || ticks < titled) {
            wipe();
        }
    }

    /**
     * Takes everything out of the world that belongs to this line.
     *
     * @return whether the signs of a fight may still be on the screen
     */
    private boolean clear() {
        if (hook != null) {
            hook.remove();
        }
        stop();
        lands();
        endShow();
        // The sign of the last order would stay for a second.
        boolean signs = scene != null;
        if (signs) {
            scene.remove();
            scene = null;
        }
        jumping(true);
        return signs;
    }
}
