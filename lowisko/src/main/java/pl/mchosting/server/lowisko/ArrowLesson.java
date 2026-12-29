package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Seven steps with a plate at the top and golden arrows on the planks and on the water, with shells over them to pick up.
 * Nobody tells anything: from the first second on the player fishes, runs and sails, and the arrows lead.
 */
final class ArrowLesson extends Lesson {

    /** Fish from the pier before the way goes to the fisherman; the first task wants as many. */
    private static final int FISH = 3;

    private static final double PLANKS = 64;

    /** Where the fisherman stands, and the arrow in front of the roof of his stall. */
    private static final double FISHERMAN_X = 15.5;

    private static final double FISHERMAN_Z = -6.5;

    /** The berth of the first boat, and how it lies there. */
    private static final double BERTH_X = -14.5;

    private static final double BERTH_Z = -9.5;
    private static final float BERTH_YAW = 135;

    /** How long the last sentence stays. */
    private static final int LAST = 210;

    private static final int GOLD = 0xFFC93C;

    private static final List<Vector> TO_FISHERMAN =
            List.of(new Vector(-36, PLANKS, 0.5), new Vector(8.5, PLANKS, 0.5), new Vector(14.5, PLANKS, -4.5));

    /** Ticks for which the great arrow stands over the sea where the Leviathan is, before the last sentence. */
    private static final int THERE = 90;

    /** Blocks between two shells on the planks and on the water. */
    private static final double RUN = 4.4;

    private static final double SAIL = 7.5;

    private int step;
    private int done;
    private int aboardFor;
    private ArrowShells shells;
    private ArrowGates gates;
    private ItemDisplay ghost;

    ArrowLesson(LowiskoPlugin game, Player player, Journal journal) {
        super(game, player, journal);
    }

    @Override
    void begin() {
        angler().welcome();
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
    boolean tick() {
        // The card of a fish and the picture after a fight have their own moment.
        if (angler().away()) {
            bar.hide();
            arrows.clear();
            return true;
        }
        if (angler().shows()) {
            bar.say(Math.max(1, step), "Masz ją!");
            return true;
        }
        int now = step();
        if (now != step) {
            if (step > 0) {
                Sounds.good(player);
            }
            step = now;
            enter();
        }
        guide();
        if (shells != null) {
            shells.tick();
        }
        if (gates != null) {
            gates.tick();
        }
        return step < 8 || ++done < LAST;
    }

    private int step() {
        if (journal.offshore > 0) {
            return 8;
        }
        if (journal.caught == 0) {
            return angler().idle() ? 1 : 2;
        }
        if (journal.caught < FISH && journal.sold == 0) {
            return 3;
        }
        if (journal.sold == 0) {
            return away(FISHERMAN_X, FISHERMAN_Z) > 4.5 ? 4 : 5;
        }
        return aboard() ? 7 : 6;
    }

    private void enter() {
        arrows.clear();
        switch (step) {
            case 1 -> arrows.over(at(-46, 64.6, 0.5));
            case 4 -> {
                arrows.over(at(FISHERMAN_X, 68.6, FISHERMAN_Z + 1.9));
                arrows.lay(TO_FISHERMAN, 1);
                shells = new ArrowShells(game, player, journal, TO_FISHERMAN, RUN, 1);
            }
            case 6 -> ghost = ghost();
            case 7 -> {
                vanish();
                gates = new ArrowGates(game, player);
                List<Vector> way = new ArrayList<>(ArrowGates.corners());
                arrows.lay(way, 2.6f);
                way.addFirst(new Vector(BERTH_X, way.getFirst().getY(), BERTH_Z));
                shells.remove();
                shells = new ArrowShells(game, player, journal, way, SAIL, 2.2f);
            }
            case 8 -> arrows.over(player.getLocation().add(-50, 4, -14));
            default -> {}
        }
    }

    private void guide() {
        switch (step) {
            case 1 -> {
                if (player.getInventory().getHeldItemSlot() == Hotbar.ROD) {
                    bar.say(1, "Zarzuć wędkę do morza");
                } else {
                    bar.say(1, "Naciśnij klawisz 1");
                    slot(Hotbar.ROD);
                }
            }
            case 2 -> {
                angler().hasten(50);
                waits(2, "Czekaj, aż spławik zniknie");
            }
            case 3 -> {
                angler().hasten(50);
                waits(3, journal.caught == FISH - 1 ? "Jeszcze jedna ryba!" : "Brawo! Złów jeszcze 2 ryby");
            }
            case 4 -> bar.say(4, looksBack() ? "Obróć się! Rybak kupi ryby" : "Biegnij i zbieraj muszelki!");
            case 5 ->
                bar.say(
                        5,
                        player.getOpenInventory().getTopInventory().getHolder(false) instanceof NetWindow
                                ? "Kliknij zielony przycisk"
                                : "Kliknij Rybaka");
            case 6 -> {
                if (player.getInventory().getHeldItemSlot() == Hotbar.BOAT) {
                    bar.say(6, "Teraz kliknij prawym");
                } else {
                    bar.say(6, "Masz łódkę! Naciśnij klawisz 3");
                    slot(Hotbar.BOAT);
                }
            }
            case 7 -> {
                if (++aboardFor == 20) {
                    player.getInventory().setHeldItemSlot(Hotbar.ROD);
                }
                if (offshore()) {
                    waits(7, "Tu są duże ryby! Zarzuć wędkę");
                    arrows.clear();
                    angler().hasten(50);
                } else {
                    bar.say(7, "Trzymaj W i zbieraj muszelki");
                }
            }
            default -> {
                if (done < THERE) {
                    bar.say(8, "Tam pływa Lewiatan!");
                } else {
                    arrows.over(null);
                    bar.say(8, "Brawo! Umiesz już łowić!");
                }
            }
        }
    }

    /** The plate is away from the bite until the fish is in: the middle of the screen says what to do then. */
    private void waits(int number, String words) {
        if (angler().bites() || angler().busy()) {
            bar.hide();
        } else {
            bar.say(number, words);
        }
    }

    /** Whether the way is behind the back. */
    private boolean looksBack() {
        return Math.abs(Lens.turn(player.getYaw(), -90)) > 60 && player.getX() < 0;
    }

    private void slot(int slot) {
        player.sendActionBar(LessonBar.slot(slot, ticks));
    }

    private Location at(double x, double y, double z) {
        return new Location(player.getWorld(), x, y, z);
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
        ItemDisplay made = player.getWorld().spawn(at(BERTH_X, Vessel.WATER, BERTH_Z), ItemDisplay.class, display -> {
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
        if (shells != null) {
            shells.remove();
        }
    }
}
