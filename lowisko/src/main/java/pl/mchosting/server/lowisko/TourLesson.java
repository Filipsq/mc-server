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

    /** So near to somebody one can click them. */
    private static final double NEAR = 5;

    /** From the middle of somebody behind a counter to where one stands before it. */
    private static final double BEFORE = 3.3;

    /** The big arrow hangs before the roof of a stall and not under it. */
    private static final double OVER = 67.8;

    /** From the place where new players arrive and from the pier with the boats to the host of the settlements in the port. */
    private static final List<Vector> TO_HOST = List.of(
            new Vector(14.5, GROUND, -4.5),
            new Vector(8.5, GROUND, 0.5),
            new Vector(Market.HOST.x(), GROUND, Market.HOST.z() - 1.6));

    /** The shipwright of the port, for the last sentence. */
    private static final Isle.Stand SHIPWRIGHT = Sea.stands().stream()
            .filter(stand -> stand.island() == Island.PORT && stand.role() == Isle.Role.SZKUTNIK)
            .findFirst()
            .orElseThrow();

    /** The glass of the first house, in the blocks of its plot: the middle of the pane and how high the arrow hangs. */
    private static final double[] GLASS = {-1.5, 67.4, 0.9};

    /** The most shells on one way. */
    private static final int SHELLS = 14;

    /** Ticks of the last two sentences. */
    private static final int KNOWS = 90;

    private static final int LAST = 330;

    /** So many lost fights with one fish are enough: then it comes last. */
    private static final int TIRED = 2;

    /** Ways that had their shells already. */
    private final Set<Tour.Goal> strewn = EnumSet.noneOf(Tour.Goal.class);

    private Course.Step step;
    private int since;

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

    /** Ticks since there is nothing more to learn. */
    private int done;

    TourLesson(LowiskoPlugin game, Player player, Journal journal, boolean fresh) {
        super(game, player, journal, fresh);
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
        return step == Course.Step.POLOW && Sea.zone(player.getX(), player.getZ()) == Island.PORT
                ? Course.wants(journal, lost >= TIRED)
                : Optional.empty();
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
        if (ticks % 4 == 0) {
            Course.advance(journal, now()).forEach(this::finished);
        }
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
        Tour.Page page = page();
        pay(page);
        Tour.Cue cue = Tour.cue(journal, step, view(page));
        say(cue);
        lead(cue.goal());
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
            case DZWON ->
                game.cheers()
                        .say(
                                player,
                                "<#ffd36b><b>Dzwon do Portu",
                                "<white>Jest Twój: <yellow>" + Tour.key(Hotbar.BELL),
                                80,
                                Cheers.Size.BIG);
            default -> {}
        }
    }

    private void finished(Course.Step what) {
        Sounds.good(player);
        game.save(player);
        if (what == Course.Step.POWROT) {
            player.getInventory().setHeldItemSlot(Hotbar.ROD);
        }
    }

    // ---------------------------------------------------------------- what the player sees

    private Tour.View view(Tour.Page page) {
        boolean athome = game.homes().athome(player);
        // Whoever has just come home from the sea still has the thing in the hand that brought them.
        if (step == Course.Step.AKWARIUM && athome && since == 1) {
            player.getInventory().setHeldItemSlot(Hotbar.ROD);
        }
        return new Tour.View(
                now(),
                page,
                player.getInventory().getHeldItemSlot(),
                game.boats().lies(player),
                athome,
                game.homes().grows(player),
                person(goal.role).filter(stand -> away(stand) < NEAR).isPresent(),
                since);
    }

    private Tour.Page page() {
        return switch (player.getOpenInventory().getTopInventory().getHolder(false)) {
            case HomeWindow window -> Tour.Page.HOUSE;
            case TankWindow window -> Tour.Page.TANK;
            case NetWindow window -> Tour.Page.FISHERMAN;
            case RodWindow window -> Tour.Page.RODS;
            case BoatWindow window -> Tour.Page.BOATS;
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
        bar.say(step.chapter.number(), cue.words());
        if (cue.slot() != Tour.NO_SLOT) {
            points = true;
            player.sendActionBar(LessonBar.slot(cue.slot(), ticks));
        }
        if (step == Course.Step.POLOW || step == Course.Step.AKWARIUM) {
            angler().hasten(60);
        }
    }

    private void pay(Tour.Page page) {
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
            case PLOT -> plot().ifPresent(plot -> walk(plot.worldX(0.5, -4.5), plot.worldZ(0.5, -4.5)));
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
            case GATE -> sail(Fairway.Goal.GATE);
            case SEA -> sail(Fairway.Goal.SEA);
            case HERE, HOST, GLASS -> {}
        }
    }

    /** What is there from the first moment on: the big arrow. */
    private void point() {
        switch (goal) {
            case HOST -> {
                arrows.over(at(Market.HOST.x(), OVER, Market.HOST.z() - BEFORE));
                arrows.lay(TO_HOST, 1);
            }
            case GATE -> arrows.over(at(Gates.PORT_X, 77, Gates.PORT_Z));
            case OUT -> leadOut();
            case PLOT ->
                plot().ifPresent(plot -> arrows.over(at(plot.worldX(2.5, -3.5), 68.8, plot.worldZ(2.5, -3.5))));
            case GLASS ->
                plot().ifPresent(plot ->
                        arrows.over(at(plot.worldX(GLASS[0], GLASS[2]), GLASS[1], plot.worldZ(GLASS[0], GLASS[2]))));
            case RYBAK, WEDKARZ, SZKUTNIK, KRONIKARZ, BOSMAN, KARCZMARZ ->
                person(goal.role).ifPresent(stand -> arrows.over(at(stand.x(), OVER, stand.z() + BEFORE)));
            case HERE, SEA -> {}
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

    private Optional<Plot> plot() {
        return game.homes().plot(player.getUniqueId());
    }

    /** Where somebody stands whom the arrows can lead to: the host in the port, all others in the settlement. */
    private Optional<Isle.Stand> person(Isle.Role role) {
        return role == Isle.Role.GOSPODARZ
                ? Optional.of(Market.HOST)
                : Lagoon.stands(settlement()).stream()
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
        boolean rich = journal.boats.size() == 1 && journal.purse.shells() >= Boat.LODZ.price;
        if (done <= KNOWS) {
            bar.say(LessonBar.STEPS + 1, "Umiesz już wszystko!");
        } else {
            bar.say(LessonBar.STEPS + 1, rich ? "Stać Cię na Łódź! Szkutnik obok" : "Łów dalej i zbieraj na łódkę");
            if (done == KNOWS + 1 && rich) {
                arrows.over(at(SHIPWRIGHT.x(), OVER, SHIPWRIGHT.z()));
            }
        }
        return done < LAST && page() != Tour.Page.BOATS;
    }

    @Override
    void end() {
        super.end();
        if (shells != null) {
            shells.remove();
        }
    }
}
