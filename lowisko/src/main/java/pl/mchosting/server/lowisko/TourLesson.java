package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/**
 * Everything after {@link ArrowLesson}: the first house, a fish in the aquarium, everybody at the market, the first dish for the cook
 * with a trip out of the settlement and back, and the bell to the port. What to say and where to lead is in {@link Tour}; here it
 * comes into the world.
 */
final class TourLesson extends Lesson {

    private static final double GROUND = Harbour.DECK + 1;

    /** So near to somebody there are no arrows any more, and so near to a post or a pane of glass. */
    private static final double NEAR = 6.3;

    private static final double BESIDE = 7;

    /** From the middle of somebody behind a counter to where one stands before it. */
    static final double BEFORE = 3.3;

    /** The big arrow hangs before the roof of a stall and not under it. */
    private static final double OVER = 67.8;

    /** From the sellers of the port along the pier, past the place where the boats lie, to the portal at its head. */
    private static final List<Vector> TO_PORTAL = toPortal();

    /** The big arrow over that portal, and the one over the pier for whoever comes back over the sea. */
    private static final double PORTAL = 72;

    private static final double OVER_PIER = 74;

    /** The shipwright of the port, for the last sentence. */
    private static final Isle.Stand SHIPWRIGHT = Sea.stands().stream()
            .filter(stand -> stand.island() == Island.PORT && stand.role() == Isle.Role.SZKUTNIK)
            .findFirst()
            .orElseThrow();

    /** The post in front of a plot, in the blocks of the plot. */
    private static final double[] POST = {2.5, -3.5};

    /** The place on the street where one stands before it. */
    private static final double[] BEFORE_POST = {2.5, -5.5};

    /** The middle of the glass of the first house. */
    private static final double[] GLASS = {-1.5, 0.9};

    /** The most shells on one way. */
    private static final int SHELLS = 14;

    /** Ticks for each of the last sentences, and until the lesson is over. */
    private static final int KNOWS = 90;

    private static final int LAST = 330;

    /** The same for whoever can buy the first real boat: they have time to look for the shipwright, who is so near. */
    private static final int BUYS = 700;

    private static final double BY = 14;

    /** So many lost fights with one fish are enough: then it comes last. */
    private static final int TIRED = 2;

    /** Ways that had their shells already. */
    private final Set<Tour.Goal> strewn = EnumSet.noneOf(Tour.Goal.class);

    private Course.Step step;
    private int since;

    /** The window that is open, and for how long there has been nothing left to click in it. */
    private Tour.Page page = Tour.Page.NONE;

    private int open;

    /** Whom the arrows lead to while several have to be met. */
    private Course.Step chosen;

    private Tour.Goal goal = Tour.Goal.HERE;
    private ArrowShells shells;
    private boolean points;

    /** Shells for somebody who was met, told when the window is closed. */
    private long owed;

    private boolean fights;
    private int won;
    private int lost;

    /** Whether the player has heard of the bell. */
    private boolean bell;

    /** Ticks since there is nothing more to learn. */
    private int done;

    TourLesson(LowiskoPlugin game, Player player, Journal journal, boolean fresh) {
        super(game, player, journal, fresh);
    }

    private static List<Vector> toPortal() {
        return List.of(
                new Vector(14.5, GROUND, -4.5),
                new Vector(8.5, GROUND, 0.5),
                new Vector(Portals.PLANKS.x(), GROUND, Portals.PLANKS.z()),
                new Vector(Portals.PIER.door().x(), GROUND, Portals.PIER.door().z()));
    }

    @Override
    boolean board() {
        return true;
    }

    @Override
    boolean points() {
        return points;
    }

    /** While the player fishes for the cook every bite is something new, as long as the fish of the port live there. */
    @Override
    Optional<Species> wants() {
        return step == Course.Step.POLOW && portWaters() ? Course.wants(journal, lost >= TIRED) : Optional.empty();
    }

    /** Whether the fish of the port live here; they do in the settlements, too. */
    private boolean portWaters() {
        return Sea.zone(player.getX(), player.getZ()) == Island.PORT;
    }

    @Override
    void met(Course.Step person) {
        Sounds.good(player);
        owed += person.shells;
    }

    @Override
    boolean tick() {
        count();
        points = false;
        // The picture of a fight has its own moment.
        if (angler().away()) {
            bar.hide();
            return true;
        }
        Course.advance(journal, now()).forEach(this::finished);
        if (journal.schooling.course().over()) {
            return farewell();
        }
        Course.Step next = target();
        if (next != step) {
            step = next;
            since = 0;
            enter();
        }
        since++;
        Tour.Page now = page();
        open = now == page && !Tour.asks(journal, now) ? open + 1 : 0;
        page = now;
        pay();
        Tour.Cue cue = Tour.cue(journal, step, view());
        uses = cue.uses();
        lead(cue.goal());
        say(cue);
        if (shells != null) {
            shells.tick();
        }
        return true;
    }

    /** What the player has to do now; at the market the nearest of those they have not met, and the same one until they have. */
    private Course.Step target() {
        List<Course.Step> open = Course.open(journal);
        if (chosen == null || !open.contains(chosen)) {
            chosen = open.stream()
                    .min(Comparator.comparingDouble(each ->
                            person(Tour.Goal.of(each).role).map(this::away).orElse(0.0)))
                    .orElseThrow();
        }
        return chosen;
    }

    private void enter() {
        switch (step) {
            case AKWARIUM ->
                game.cheers()
                        .say(
                                player,
                                "<#ffd36b><b>Powrót do domu",
                                "<white>Masz go zawsze: <yellow>" + Tour.key(Hotbar.HOME),
                                80,
                                Cheers.Size.BIG);
            case ZANETA -> {
                if (journal.pantry.empty()) {
                    journal.pantry.add(Groundbait.OKRUSZKI, 1);
                }
            }
            case DZWON -> bell();
            default -> {}
        }
    }

    private void bell() {
        bell = true;
        game.cheers()
                .say(
                        player,
                        "<#ffd36b><b>Dzwon do Portu",
                        "<white>Jest Twój: <yellow>" + Tour.key(Hotbar.BELL),
                        80,
                        Cheers.Size.BIG);
    }

    /** The way is laid anew afterwards. */
    @Override
    void pause() {
        super.pause();
        points = false;
        goal = Tour.Goal.HERE;
        if (shells != null) {
            shells.remove();
            shells = null;
        }
    }

    private void finished(Course.Step what) {
        Sounds.good(player);
        game.save(player);
    }

    // ---------------------------------------------------------------- what the player sees

    private Tour.View view() {
        Course.Now now = now();
        boolean abroad = now.settlement()
                && plot().filter(plot -> plot.settlement() == Lagoon.number(player.getX()))
                        .isEmpty();
        return new Tour.View(
                now,
                page,
                player.getInventory().getHeldItemSlot(),
                game.boats().lies(player),
                game.boats().guest(player),
                game.boats().own(player),
                abroad,
                game.homes().athome(player),
                game.homes().grows(player),
                near(),
                portWaters(),
                page == Tour.Page.NONE ? since : open);
    }

    /** Whether the player is where the arrows have led them. */
    private boolean near() {
        return switch (goal) {
            case PORTAL -> away(Portals.PIER.door().x(), Portals.PIER.door().z()) < NEAR;
            case PIER -> away(PIER.boatX(), PIER.boatZ()) < BERTH;
            default -> person(goal.role).filter(stand -> away(stand) < NEAR).isPresent();
        };
    }

    private Tour.Page page() {
        return switch (player.getOpenInventory().getTopInventory().getHolder(false)) {
            case HomeWindow window -> Tour.Page.HOUSE;
            case TankWindow window -> Tour.Page.TANK;
            // The same ones open from the inventory, and there nobody sells or buys anything.
            case NetWindow window when window.counter.sells() -> Tour.Page.FISHERMAN;
            case RodWindow window when window.counter.sells() -> Tour.Page.RODS;
            case BoatWindow window when window.counter.sells() -> Tour.Page.BOATS;
            case AlbumWindow window -> Tour.Page.ALBUM;
            case TabWindow window -> Tour.Page.CREW;
            case TavernWindow window -> Tour.Page.TAVERN;
            case Window window -> Tour.Page.OTHER;
            case null, default -> Tour.Page.NONE;
        };
    }

    private void say(Tour.Cue cue) {
        // From the bite until the fish is in the middle of the screen says what to do.
        if (angler().busy()) {
            bar.hide();
            return;
        }
        boolean leads = page == Tour.Page.NONE && goal != Tour.Goal.HERE;
        bar.say(step.chapter.number(), leads ? orTurn(cue.words(), goal, beside()) : cue.words());
        if (cue.slot() != Tour.NO_SLOT) {
            points = true;
            player.sendActionBar(LessonBar.slot(cue.slot(), ticks));
        }
        if (step == Course.Step.POLOW || step == Course.Step.AKWARIUM) {
            angler().hasten(60);
        }
    }

    /** Whom or what the player has to click, as soon as they are right beside it. */
    private Optional<Location> beside() {
        return switch (goal) {
            case PLOT -> plot().map(plot -> spot(plot, POST)).filter(post -> away(post.getX(), post.getZ()) < BESIDE);
            case GLASS -> plot().map(plot -> spot(plot, GLASS));
            case BOAT -> game.boats().mark(player).filter(mark -> away(mark.getX(), mark.getZ()) < BESIDE);
            case RYBAK, WEDKARZ, SZKUTNIK, KRONIKARZ, BOSMAN, KARCZMARZ ->
                person(goal.role).filter(stand -> away(stand) < NEAR).map(stand -> at(stand.x(), GROUND, stand.z()));
            case PORTAL ->
                Optional.of(Portals.PIER.door())
                        .filter(door -> away(door.x(), door.z()) < NEAR)
                        .map(door -> at(door.x(), GROUND, door.z()));
            case HERE, PIER, OUT, SEA -> Optional.empty();
        };
    }

    private void pay() {
        if (owed > 0 && page == Tour.Page.NONE) {
            game.cheers().word(player, "", "<#ffc93c><b>+" + Words.shells(owed), 30);
            Sounds.treasure(player);
            owed = 0;
        }
    }

    /** Counts the fights that were lost, to be nice to whoever has had enough of one fish. */
    private void count() {
        boolean now = angler().fights();
        if (fights && !now) {
            lost = journal.tussles == won ? lost + 1 : 0;
        }
        fights = now;
        if (!now) {
            won = journal.tussles;
        }
    }

    // ---------------------------------------------------------------- the ways

    private void lead(Tour.Goal to) {
        if (to != goal) {
            goal = to;
            arrows.clear();
            finder.forget();
            if (shells != null) {
                shells.remove();
                shells = null;
            }
            point();
        }
        switch (goal) {
            case PLOT -> plot().map(plot -> spot(plot, BEFORE_POST)).ifPresent(post -> walk(post.getX(), post.getZ()));
            case RYBAK, WEDKARZ, SZKUTNIK, KRONIKARZ, BOSMAN ->
                person(goal.role).ifPresent(stand -> walk(stand.x(), stand.z() + BEFORE));
            case KARCZMARZ -> {
                Location guest = Innkeeper.guest(player.getWorld(), settlement());
                walk(guest.getX(), guest.getZ());
            }
            case OUT -> {
                if (ticks % 10 == 0) {
                    strew(ahead(leadOut()), ArrowLesson.SAIL, ArrowLesson.BIG);
                }
            }
            case BOAT -> toOwnBoat();
            case PIER -> sail(Fairway.Goal.PIER);
            case SEA -> sail(Fairway.Goal.SEA);
            case HERE, PORTAL, GLASS -> {}
        }
    }

    /** What is there from the first moment on: the big arrow. */
    private void point() {
        switch (goal) {
            case PORTAL -> {
                arrows.over(
                        at(Portals.PIER.door().x(), PORTAL, Portals.PIER.door().z()));
                arrows.lay(TO_PORTAL, 1);
            }
            case PIER -> arrows.over(at(PIER.boatX(), OVER_PIER, PIER.boatZ()));
            case OUT -> face(leadOut());
            case PLOT -> plot().ifPresent(plot -> arrows.over(spot(plot, POST).add(0, 4.8, 0)));
            case GLASS -> plot().ifPresent(plot -> arrows.over(spot(plot, GLASS).add(0, 3.4, 0)));
            case RYBAK, WEDKARZ, SZKUTNIK, KRONIKARZ, BOSMAN, KARCZMARZ ->
                person(goal.role).ifPresent(stand -> arrows.over(at(stand.x(), OVER, stand.z() + BEFORE)));
            case HERE, BOAT, SEA -> {}
        }
    }

    /** The corners that are still ahead, with the place of the player before them. */
    private List<Vector> ahead(List<Vector> way) {
        Vector here = player.getLocation().toVector().setY(way.getFirst().getY());
        List<Vector> ahead = new ArrayList<>(way.subList(Arrows.next(here, way), way.size()));
        ahead.addFirst(here);
        return ahead;
    }

    /** Over the streets of the settlement where the player is. */
    private void walk(double x, double z) {
        if (!Lagoon.here(player.getX()) || Lagoon.number(player.getX()) != Lagoon.number(x)) {
            return;
        }
        List<Vector> way = finder.walk(new Paths.Point(x - Lagoon.middle(Lagoon.number(x)), z));
        if (!way.isEmpty()) {
            strew(way, ArrowLesson.RUN, 1);
        }
    }

    private void sail(Fairway.Goal to) {
        List<Vector> way = finder.sail(to);
        if (!way.isEmpty()) {
            strew(way, ArrowLesson.SAIL, ArrowLesson.BIG);
        }
    }

    /** Shells over a way, once for everybody who sees all this for the first time. */
    private void strew(List<Vector> way, double gap, float size) {
        if (!fresh || !strewn.add(goal)) {
            return;
        }
        double length = 0;
        for (int i = 1; i < way.size(); i++) {
            length += way.get(i).distance(way.get(i - 1));
        }
        shells = new ArrowShells(game, player, journal, way, Math.max(gap, length / SHELLS), size);
    }

    // ---------------------------------------------------------------- who and where

    /** The settlement where the player is, or else where they live. */
    private int settlement() {
        return Lagoon.here(player.getX())
                ? Lagoon.number(player.getX())
                : plot().map(Plot::settlement).orElse(0);
    }

    /** A place on the ground of a plot. */
    private Location spot(Plot plot, double[] at) {
        return at(plot.worldX(at[0], at[1]), GROUND, plot.worldZ(at[0], at[1]));
    }

    private Optional<Plot> plot() {
        return game.homes().plot(player.getUniqueId());
    }

    /** Where somebody of the settlement stands whom the arrows can lead to. */
    private Optional<Isle.Stand> person(Isle.Role role) {
        return Lagoon.stands(settlement()).stream()
                .filter(stand -> stand.role() == role)
                .findFirst();
    }

    private double away(Isle.Stand stand) {
        return away(stand.x(), stand.z());
    }

    // ---------------------------------------------------------------- the end

    /** Everything is learned: a feast, and what is worth to save for. */
    private boolean farewell() {
        if (done++ == 0) {
            goal = Tour.Goal.HERE;
            arrows.clear();
            game.save(player);
            game.cheers()
                    .now(
                            player,
                            "<#ffc93c><b>+" + Words.shells(Course.Step.DZWON.shells),
                            "<white>Umiesz już wszystko!",
                            80,
                            Cheers.Size.HUGE);
            Location over = player.getLocation().add(0, 3, 0);
            player.spawnParticle(Particle.FIREWORK, over, 90, 1.5, 1, 1.5, 0.16);
            player.spawnParticle(Particle.TOTEM_OF_UNDYING, over, 60, 1.5, 1, 1.5, 0.25);
        }
        if (done <= KNOWS) {
            bar.say(LessonBar.STEPS + 1, "Umiesz już wszystko!");
            return true;
        }
        if (!bell) {
            bell(); // whoever came back to the game in the port did not need it to get there
        }
        boolean rich = journal.boats.size() == 1 && journal.purse.shells() >= Boat.LODZ.price;
        if (!rich || away(SHIPWRIGHT) > BY) {
            arrows.clear();
            bar.say(LessonBar.STEPS + 1, "Łów dalej i zbieraj na łódkę");
            return done < LAST;
        }
        arrows.over(at(SHIPWRIGHT.x(), OVER, SHIPWRIGHT.z()));
        Location there = at(SHIPWRIGHT.x(), GROUND, SHIPWRIGHT.z());
        bar.say(
                LessonBar.STEPS + 1,
                done <= 2 * KNOWS
                        ? "Stać Cię na lepszą łódkę!"
                        : orTurn("Kliknij Szkutnika i kup Łódź", Tour.Goal.SZKUTNIK, Optional.of(there)));
        return done < BUYS && page() != Tour.Page.BOATS;
    }

    @Override
    void end() {
        super.end();
        if (shells != null) {
            shells.remove();
        }
    }
}
