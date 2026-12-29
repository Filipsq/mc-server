package pl.mchosting.server.lowisko;

import java.util.List;
import java.util.Optional;
import org.bukkit.Color;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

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

    /** The pier with the berth of the first boat. */
    private static final Isle.Dock PIER = Sea.docks().stream()
            .filter(dock -> dock.island() == Island.PORT)
            .findFirst()
            .orElseThrow();

    /** The boat lies there with its bow to the sea. */
    private static final float BERTH_YAW = 135;

    private static final int GOLD = 0xFFC93C;

    private static final List<Vector> TO_FISHERMAN =
            List.of(new Vector(-36, PLANKS, 0.5), new Vector(8.5, PLANKS, 0.5), new Vector(14.5, PLANKS, -4.5));

    /** Ticks for which the great arrow stands over the sea where the Leviathan is, and those until all is said. */
    private static final int THERE = 80;

    private static final int LAST = 160;

    /** Blocks between two shells on the planks and on the water. */
    static final double RUN = 4.4;

    static final double SAIL = 7.5;

    /** How big the shells on the water are. */
    static final float BIG = 2.2f;

    private int step;
    private int done;
    private int aboardFor;
    private boolean inside;

    /** The shells on the way to the fisherman and those on the sea: each of them is laid once. */
    private ArrowShells ashore;

    private ArrowShells atSea;
    private ArrowGates gates;
    private ItemDisplay ghost;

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
        if (ticks % 4 == 0 && !Course.advance(journal, now()).isEmpty()) {
            game.save(player);
        }
        // The card of a fish and the picture after a fight have their own moment.
        if (angler().away()) {
            if (angler().fights()) {
                bar.say(2, "Duża ryba! Ruszaj MYSZKĄ");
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
        if (now != step || here != inside) {
            if (step > 0 && now != step) {
                Sounds.good(player);
            }
            step = now;
            inside = here;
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
        return away(FISHERMAN.x(), FISHERMAN.z()) > 4.5 ? 4 : 5;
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
                arrows.over(at(FISHERMAN.x(), 68.6, FISHERMAN.z() + 1.9));
                arrows.lay(TO_FISHERMAN, 1);
                if (fresh && ashore == null) {
                    ashore = new ArrowShells(game, player, journal, TO_FISHERMAN, RUN, 1);
                }
            }
            case 6 -> {
                vanish();
                ghost = ghost();
            }
            case 7 -> vanish();
            case 8 -> arrows.over(player.getLocation().add(-50, 4, -14));
            default -> {}
        }
    }

    /** Out to the sea, or first out of the harbour of a settlement. */
    private void sails() {
        if (inside) {
            if (ticks % 10 == 0) {
                leadOut();
            }
            return;
        }
        if (gates == null) {
            gates = new ArrowGates(game, player);
        }
        List<Vector> way = finder.sail(Fairway.Goal.SEA);
        if (!way.isEmpty() && fresh && atSea == null) {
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
            case 4 -> say(looksBack() ? "Obróć się! Rybak kupi ryby" : "Biegnij i zbieraj muszelki!");
            case 5 ->
                say(
                        player.getOpenInventory().getTopInventory().getHolder(false) instanceof NetWindow
                                ? "Kliknij zielony przycisk"
                                : "Kliknij Rybaka");
            case 6 -> {
                if (player.getInventory().getHeldItemSlot() == Hotbar.BOAT) {
                    say("Teraz kliknij prawym");
                } else {
                    say("Masz łódkę! Naciśnij klawisz 3");
                    slot(Hotbar.BOAT);
                }
            }
            case 7 -> {
                if (++aboardFor == 20) {
                    player.getInventory().setHeldItemSlot(Hotbar.ROD);
                }
                if (offshore()) {
                    waits("Tu są duże ryby! Zarzuć wędkę");
                    finder.forget();
                    arrows.clear();
                    angler().hasten(50);
                } else {
                    say(inside ? "Trzymaj W i płyń za strzałkami" : "Trzymaj W i zbieraj muszelki");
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

    /** The golden shape of the boat where it will lie. */
    private ItemDisplay ghost() {
        BoatLook.Piece hull = BoatLook.of(Boat.TRATWA).pieces().getFirst();
        ItemStack item = Vessel.item(game, hull.model());
        item.editMeta(meta -> {
            var data = meta.getCustomModelDataComponent();
            data.setColors(List.of(Color.fromRGB(0xFFE9A8), Color.fromRGB(GOLD)));
            meta.setCustomModelDataComponent(data);
        });
        Quaternionf turned = new Quaternionf().rotateY((float) -Math.toRadians(BERTH_YAW));
        ItemDisplay made = player.getWorld()
                .spawn(at(PIER.boatX(), Vessel.WATER, PIER.boatZ()), ItemDisplay.class, display -> {
                    display.setVisibleByDefault(false);
                    display.setPersistent(false);
                    display.setItemStack(item);
                    display.setViewRange(3);
                    display.setBrightness(new Display.Brightness(15, 15));
                    display.setGlowColorOverride(Color.fromRGB(GOLD));
                    display.setGlowing(true);
                    display.setTransformation(new Transformation(
                            turned.transform(new Vector3f(hull.joint())),
                            turned,
                            new Vector3f(hull.scale()),
                            new Quaternionf()));
                });
        player.showEntity(game, made);
        return made;
    }

    private void vanish() {
        if (ghost != null) {
            ghost.remove();
            ghost = null;
        }
    }

    @Override
    void end() {
        super.end();
        vanish();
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
