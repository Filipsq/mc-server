package pl.mchosting.server.lowisko;

import java.util.List;
import java.util.Optional;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/**
 * The first minutes: from the first cast over the fisherman and the first trip out to the sea to the first fight, with golden arrows
 * on the planks and on the water and shells over them to pick up. Nobody tells anything: from the first second on the player
 * fishes, runs and sails, and the arrows lead. {@link TourLesson} goes on from there.
 */
final class ArrowLesson extends Lesson {

    private static final double PLANKS = Harbour.DECK + 1;

    private static final Isle.Stand FISHERMAN = Sea.stands().stream()
            .filter(stand -> stand.island() == Island.PORT && stand.role() == Isle.Role.RYBAK)
            .findFirst()
            .orElseThrow();

    private static final List<Vector> TO_FISHERMAN =
            List.of(new Vector(-36, PLANKS, 0.5), new Vector(8.5, PLANKS, 0.5), new Vector(14.5, PLANKS, -4.5));

    /** So near to the fisherman there are no arrows any more. */
    private static final double BESIDE = 5.2;

    /** Ticks for which the great arrow stands over the sea where the Leviathan is, and those until all is said. */
    private static final int THERE = 80;

    private static final int LAST = 160;

    /** Blocks between two shells on the planks and on the water. */
    static final double RUN = 4.4;

    static final double SAIL = 7.5;

    /** How big the shells on the water are. */
    static final float BIG = 2.2f;

    /** So near to the pier the boat comes up right there with the bow to the sea, and not somewhere beside the player. */
    private static final double CALL = 3.8;

    private int step;
    private int done;
    private int aboardFor;
    private boolean inside;
    private boolean aboard;

    /** Whether the player has looked to where the way begins since they are in the boat. */
    private boolean faced;

    /** The shells on the way to the fisherman and those on the sea: each of them is laid once. */
    private ArrowShells ashore;

    private ArrowShells atSea;
    private ArrowGates gates;

    ArrowLesson(LowiskoPlugin game, Player player, Journal journal, boolean fresh) {
        super(game, player, journal, fresh);
    }

    /** Another one every time, so that three from one place are not the same thrice. */
    @Override
    Optional<Species> wants() {
        return Optional.of(
                offshore()
                        ? Species.REKIN
                        : switch (journal.caught) {
                            case 0 -> Species.SLEDZ;
                            case 1 -> Species.KRAB;
                            default -> Species.PSTRAG;
                        });
    }

    @Override
    boolean points() {
        return true;
    }

    @Override
    boolean tick() {
        if (!Course.advance(journal, now()).isEmpty()) {
            game.save(player);
        }
        // The card of a fish and the picture after a fight have their own moment.
        if (angler().away()) {
            if (angler().fights()) {
                // Which key it takes stands beside the fish, see TussleWords, and changes all the time.
                bar.say(2, "Duża ryba! Trzymaj ją w zielonym");
            } else {
                bar.hide();
            }
            finder.forget();
            arrows.clear();
            return true;
        }
        if (angler().shows()) {
            say("Masz ją!");
            return true;
        }
        int now = step();
        boolean here = Lagoon.here(player.getX());
        boolean sits = aboard();
        if (now != step || here != inside || sits != aboard) {
            if (step > 0 && now != step) {
                Sounds.good(player);
            }
            step = now;
            inside = here;
            aboard = sits;
            enter();
        }
        guide();
        if (ashore != null) {
            ashore.tick();
        }
        if (atSea != null) {
            atSea.tick();
        }
        if (gates != null) {
            gates.tick();
        }
        return step < 8 || ++done < LAST;
    }

    private int step() {
        if (!Course.before(journal, Course.Step.OSADA)) {
            return 8;
        }
        if (journal.sold > 0) {
            return aboard() ? 7 : 6;
        }
        if (journal.caught == 0) {
            return angler().idle() ? 1 : 2;
        }
        // Somebody may have nothing left that the fisherman would take.
        if (journal.caught < Course.FISH || Shop.worth(journal) == 0) {
            return 3;
        }
        Isle.Stand seller = seller();
        return away(seller.x(), seller.z()) > BESIDE ? 4 : 5;
    }

    /** The fisherman of the port, or the one of the settlement where a friend has brought the player. */
    private Isle.Stand seller() {
        return Lagoon.here(player.getX())
                ? Lagoon.stands(Lagoon.number(player.getX())).stream()
                        .filter(stand -> stand.role() == Isle.Role.RYBAK)
                        .findFirst()
                        .orElseThrow()
                : FISHERMAN;
    }

    /** The first two lights belong to this lesson: fishing, and the sea. */
    private void say(String words) {
        bar.say(step < 6 ? 1 : 2, words);
    }

    private void enter() {
        finder.forget();
        arrows.clear();
        switch (step) {
            case 1 -> arrows.over(at(-46, 64.6, 0.5));
            case 4 -> {
                Isle.Stand seller = seller();
                arrows.over(at(seller.x(), 68.6, seller.z() + 1.9));
                if (inside || aboard) {
                    return; // the wayfinder leads there, or there is water between
                }
                arrows.lay(TO_FISHERMAN, 1);
                if (fresh && ashore == null) {
                    ashore = new ArrowShells(game, player, journal, TO_FISHERMAN, RUN, 1);
                }
            }
            case 8 -> arrows.over(player.getLocation().add(-50, 4, -14));
            default -> {}
        }
    }

    /** Out to the sea, or first out of the harbour of a settlement. */
    private void sails() {
        if (!inside && gates == null) {
            gates = new ArrowGates(game, player);
        }
        List<Vector> way = !inside ? finder.sail(Fairway.Goal.SEA) : ticks % 10 == 0 ? leadOut() : List.of();
        if (way.isEmpty()) {
            return;
        }
        if (!faced) {
            faced = true;
            face(way);
        }
        if (!inside && fresh && atSea == null) {
            atSea = new ArrowShells(game, player, journal, way, SAIL, BIG);
        }
    }

    private void guide() {
        switch (step) {
            case 1 -> {
                if (player.getInventory().getHeldItemSlot() == Hotbar.ROD) {
                    say("Zarzuć wędkę do morza");
                } else {
                    say("Naciśnij klawisz 1");
                    slot(Hotbar.ROD);
                }
            }
            case 2 -> {
                angler().hasten(50);
                waits("Czekaj, aż spławik zniknie");
            }
            case 3 -> {
                angler().hasten(50);
                int left = Course.FISH - journal.caught;
                waits(
                        left == 2
                                ? "Brawo! Złów jeszcze 2 ryby"
                                : left == 1 ? "Jeszcze jedna ryba!" : "Złów jeszcze jedną rybę");
            }
            case 4 -> toSeller();
            case 5 -> {
                Isle.Stand seller = seller();
                say(
                        player.getOpenInventory().getTopInventory().getHolder(false) instanceof NetWindow
                                ? "Kliknij zielony przycisk"
                                : orTurn(
                                        "Kliknij Rybaka",
                                        Tour.Goal.RYBAK,
                                        Optional.of(at(seller.x(), PLANKS, seller.z()))));
            }
            case 6 -> toBoat();
            case 7 -> {
                if (++aboardFor == 20) {
                    player.getInventory().setHeldItemSlot(Hotbar.ROD);
                }
                if (offshore()) {
                    waits("Tu są duże ryby! Zarzuć wędkę");
                    finder.forget();
                    arrows.clear();
                    angler().hasten(50);
                } else if (game.boats().guest(player)) {
                    say(Tour.WITH_CAPTAIN);
                } else {
                    say(orTurn(
                            inside ? "Trzymaj W i płyń za strzałkami" : "Trzymaj W i zbieraj muszelki",
                            Tour.Goal.SEA,
                            Optional.empty()));
                    sails();
                }
            }
            default -> {
                if (done < THERE) {
                    say("Tam pływa Lewiatan!");
                } else {
                    if (done == THERE) {
                        arrows.over(null);
                        game.cheers()
                                .now(
                                        player,
                                        "<#ffc93c><b>+" + Words.shells(Course.Step.MYSZKA.shells),
                                        "<white>Umiesz już łowić!",
                                        50,
                                        Cheers.Size.SMALL);
                    }
                    say("Brawo! Umiesz już łowić!");
                }
            }
        }
    }

    /** With the first fish to the fisherman. A friend may have taken the player along in the meantime. */
    private void toSeller() {
        if (aboard) {
            say(inside ? "Wysiądź na brzegu: Shift" : "Wróć do Portu i wysiądź: Shift");
            return;
        }
        if (inside) {
            Isle.Stand seller = seller();
            finder.walk(new Paths.Point(
                    seller.x() - Lagoon.middle(Lagoon.number(player.getX())), seller.z() + TourLesson.BEFORE));
        }
        say(
                !inside && looksBack()
                        ? "Obróć się! Rybak kupi ryby"
                        : orTurn(
                                inside ? "Zanieś ryby do Rybaka" : "Biegnij i zbieraj muszelki!",
                                Tour.Goal.RYBAK,
                                Optional.empty()));
    }

    /** Into the boat: one click puts it on the water, and the next one leads into it. */
    private void toBoat() {
        aboardFor = 0;
        faced = false;
        Tour.Own own = game.boats().own(player);
        if (own == Tour.Own.AWAY || own == Tour.Own.FAR && inside) {
            callBoat();
            return;
        }
        toOwnBoat();
        say(orTurn(
                own == Tour.Own.RISES ? Tour.RISES : own == Tour.Own.NEAR ? Tour.STEP_IN : Tour.WALK,
                Tour.Goal.BOAT,
                game.boats().mark(player).filter(mark -> own != Tour.Own.FAR)));
    }

    /** At the pier the boat comes up right before the eyes; farther away one would have to look for it. */
    private void callBoat() {
        if (now().port() && away(PIER.x(), PIER.z()) > CALL) {
            say(orTurn("Masz łódkę! Biegnij na pomost", Tour.Goal.SEA, Optional.empty()));
            arrows.over(at(PIER.boatX(), 66.5, PIER.boatZ() + 3));
            arrows.lay(TO_PIER, 1);
            return;
        }
        arrows.clear();
        if (player.getInventory().getHeldItemSlot() == Hotbar.BOAT) {
            uses = true;
            say(Tour.CLICK);
        } else {
            say("Zawołaj łódkę: klawisz 3");
            slot(Hotbar.BOAT);
        }
    }

    /** The plate is away from the bite until the fish is in: the middle of the screen says what to do then. */
    private void waits(String words) {
        if (angler().bites() || angler().busy()) {
            bar.hide();
        } else {
            say(words);
        }
    }

    /** Whether the way is behind the back. */
    private boolean looksBack() {
        return Math.abs(Lens.turn(player.getYaw(), -90)) > 60 && player.getX() < 0;
    }

    private void slot(int slot) {
        player.sendActionBar(LessonBar.slot(slot, ticks));
    }

    @Override
    void end() {
        super.end();
        if (gates != null) {
            gates.remove();
        }
        if (ashore != null) {
            ashore.remove();
        }
        if (atSea != null) {
            atSea.remove();
        }
    }
}
