package pl.mchosting.server.lowisko;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.title.Title;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;

/**
 * A dream of Lewiatan in a storm, and then the first fish with a stick and a line: the fisherman who wakes the player up buys it
 * on the spot and sends them out to the sea, and there it turns out that it was no dream.
 */
final class StormLesson extends Lesson {

    /** What the player does now; the number stands on the plate. */
    private enum Step {
        DREAMS(1),
        WAKES(1),
        CASTS(1),
        WAITS(2),
        SELLS(3),
        LAUNCHES(4),
        SAILS(5),
        FISHES(6),
        SEES(8),
        KNOWS(8);

        final int number;

        Step(int number) {
            this.number = number;
        }
    }

    /** Ticks for the words under the stick, before the fisherman goes on. */
    private static final int STICK = 44;

    /** Ticks that the back of the monster needs behind the float, and how it goes: from south to north, out of the shoulder of the fisherman. */
    private static final int PASSES = 84;

    private static final double BACK_X = -66;
    private static final double BACK_FROM = 12;
    private static final double BACK_TO = -22;

    /** Blocks of its highest fin over the water. */
    private static final double BACK_HIGH = 4.2;

    /** Ticks between the sale and the next words: there the shells are counted. */
    private static final int COUNTS = 46;

    /** How long the words about the signs of the dream stay in the first real fight. */
    private static final int KNOWN = 36;

    /** How long the last sentence stays. */
    private static final int LAST = 130;

    private StormDream dream;
    private StormFisher fisher;
    private StormBeast back;
    private StormFinale finale;
    private ArrowGates gates;
    private final List<StormSplash> splashes = new ArrayList<>();
    private Step step = Step.DREAMS;

    /** Ticks in this step. */
    private int clock;

    private int fights;
    private int rests;
    private boolean passed;
    private boolean told;
    private boolean lent;

    StormLesson(LowiskoPlugin game, Player player, Journal journal) {
        super(game, player, journal);
        dream = new StormDream(game, player);
    }

    @Override
    void begin() {
        dream.begin();
    }

    @Override
    boolean dreams() {
        return dream != null;
    }

    /** After a monster as long as a street the smallest fish of all; and out at sea one that fights with the signs of the dream. */
    @Override
    Optional<Species> wants() {
        return Optional.of(offshore() ? Species.REKIN : Species.CIERNIK);
    }

    @Override
    boolean uses() {
        if (step == Step.SELLS && fisher.seen()) {
            sell();
            return true;
        }
        // The same click must not cast as well, and neither must one that comes before the fisherman has seen the fish.
        return step == Step.LAUNCHES && clock < 10 || step == Step.WAITS && journal.caught > 0;
    }

    @Override
    boolean tick() {
        clock++;
        if (dream != null) {
            if (dream.tick()) {
                return true;
            }
            fisher = dream.fisher();
            dream = null;
            wakes();
        }
        if (fisher != null) {
            fisher.tick();
        }
        if (gates != null) {
            gates.tick();
        }
        splashes.removeIf(splash -> !splash.tick());
        return switch (step) {
            case DREAMS -> true;
            case WAKES -> stick();
            case CASTS -> casts();
            case WAITS -> waits();
            case SELLS -> sells();
            case LAUNCHES -> launches();
            case SAILS -> sails();
            case FISHES -> fishes();
            case SEES -> sees();
            case KNOWS -> knows();
        };
    }

    private void go(Step next) {
        if (next.number > step.number && step != Step.DREAMS) {
            Sounds.good(player);
        }
        step = next;
        clock = 0;
        told = false;
        bar.hide();
    }

    // ---------------------------------------------------------------- on the pier

    private void wakes() {
        player.getInventory().setHeldItemSlot(Hotbar.ROD);
        under("I masz tylko patyk z żyłką.", 1900);
        go(Step.WAKES);
    }

    /** The stick in the hand, and why it is good enough. */
    private boolean stick() {
        if (clock == STICK) {
            fisher.says("Złów rybę, a ja ją kupię!");
        }
        if (clock > STICK && fisher.said() || !angler().idle()) {
            go(Step.CASTS);
        }
        return true;
    }

    private boolean casts() {
        if (!angler().idle()) {
            go(Step.WAITS);
        } else if (fisher.silent()) {
            bar.say(1, "Zarzuć wędkę: prawy przycisk");
        }
        return true;
    }

    private boolean waits() {
        if (journal.caught > 0) {
            if (back != null) {
                back.remove();
                back = null;
            }
            if (rested(6)) {
                go(Step.SELLS);
            }
            return true;
        }
        if (angler().idle()) {
            go(Step.CASTS);
            return true;
        }
        if (angler().bites() || angler().busy()) {
            bar.hide();
            return true;
        }
        if (!passed) {
            passes();
            return true;
        }
        angler().hasten(45);
        bar.say(2, "Czekaj, aż spławik zniknie");
        return true;
    }

    /** Far behind the float a black back comes out of the water and goes down again. */
    private void passes() {
        if (clock < 18) {
            return;
        }
        int now = clock - 18;
        double part = Math.min(1, now / (double) PASSES);
        double z = BACK_FROM + (BACK_TO - BACK_FROM) * part;
        double pitch = 0.3 * Math.cos(Math.PI * part);
        if (back == null) {
            back = new StormBeast(
                    game, player, BACK_X, Vessel.WATER - 16, z, Math.PI, GiantBody.Look.DARK, false, StormBeast.SIZE);
            Sounds.deep(player, 0.5);
        }
        double low = Vessel.WATER - back.top();
        double up = low - 5 + (5 + BACK_HIGH) * Math.pow(Math.sin(Math.PI * part), 0.7);
        back.put(BACK_X, up, z, Math.PI, pitch);
        back.bend(Math.PI, pitch, 0, 0.35, 1);
        back.tick();
        if (now % 2 == 0 && part > 0.15 && part < 0.85) {
            back.wake();
        }
        if (now == 14 || now == 58) {
            splashes.add(new StormSplash(
                    game, player, new Location(player.getWorld(), BACK_X, Vessel.WATER, z - 6), 3, 4.5, 30, 13));
        }
        if (now == 30) {
            under("…albo nie?", 1500);
            Sounds.blow(player.getWorld(), new Location(player.getWorld(), BACK_X, Vessel.WATER, z), 25);
        }
        if (now >= PASSES) {
            back.remove();
            back = null;
            passed = true;
        }
    }

    private boolean sells() {
        fisher.listens();
        if (clock == 1) {
            fisher.says("Maleńka… Ale kupuję!");
        }
        if (fisher.clicked()) {
            sell();
            return true;
        }
        if (angler().busy() || angler().bites() || angler().away() || angler().shows()) {
            bar.hide();
        } else if (fisher.silent()) {
            bar.say(3, "Kliknij Rybaka i sprzedaj rybę");
        }
        return true;
    }

    /** As in {@link NetWindow}, without the window. */
    private void sell() {
        Shop.Receipt receipt = Shop.sellAll(journal);
        if (receipt.sold() > 0) {
            player.playSound(player, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 0.8f, 1);
            String fish = "<white>Sprzedane: " + Words.fish(receipt.sold());
            game.cheers().sale(player, receipt, fish, fish);
            Tasks.settle(journal).forEach(prize -> game.cheers().prize(player, prize));
            game.save(player);
        }
        fisher.deaf();
        go(Step.LAUNCHES);
    }

    private boolean launches() {
        if (aboard()) {
            go(Step.SAILS);
            gates = new ArrowGates(game, player);
            arrows.lay(ArrowGates.corners(), 2.6f);
            return true;
        }
        if (clock == COUNTS) {
            fisher.says("Duże ryby pływają daleko. Weź łódkę!");
            told = true;
        }
        if (told && fisher.silent()) {
            bar.say(4, "Naciśnij 3 i kliknij prawym");
            if (player.getInventory().getHeldItemSlot() != Hotbar.BOAT) {
                player.sendActionBar(LessonBar.slot(Hotbar.BOAT, ticks));
            }
        }
        return true;
    }

    // ---------------------------------------------------------------- on the sea

    private boolean sails() {
        if (clock == 20) {
            player.getInventory().setHeldItemSlot(Hotbar.ROD);
        }
        if (offshore()) {
            arrows.clear();
            go(Step.FISHES);
        } else if (aboard()) {
            bar.say(5, "Trzymaj W i płyń za strzałkami");
        } else {
            bar.say(5, "Naciśnij 3 i kliknij prawym");
        }
        return true;
    }

    private boolean fishes() {
        if (journal.offshore > 0) {
            if (rested(24)) {
                go(Step.SEES);
                finale = new StormFinale(game, player, journal.rod);
            }
            return true;
        }
        if (angler().away()) {
            // The first fight with the signs from the dream.
            if (++fights <= KNOWN) {
                bar.say(7, "Znasz te znaki ze snu!");
            } else {
                bar.hide();
            }
            return true;
        }
        if (angler().bites() || angler().busy() || angler().shows()) {
            bar.hide();
        } else if (angler().idle()) {
            bar.say(6, "Zarzuć wędkę z łódki");
        } else {
            angler().hasten(45);
            bar.say(6, "Czekaj, aż spławik zniknie");
        }
        return true;
    }

    /** Whether nothing of a fish has been on the screen for so long. */
    private boolean rested(int least) {
        bar.hide();
        boolean calm = !angler().away() && !angler().shows() && !angler().busy();
        rests = calm ? rests + 1 : 0;
        return rests >= least;
    }

    private boolean sees() {
        game.cheers().hush(player, 40);
        boolean goes = finale.tick();
        if (finale.shown() && !told) {
            told = true;
            clock = 0;
        }
        if (told && clock == 14) {
            player.showTitle(Title.title(
                    Texts.text("<#ffd36b><b>To nie był sen!"),
                    Component.empty(),
                    Title.Times.times(Duration.ofMillis(150), Duration.ofMillis(2600), Duration.ofMillis(500))));
        }
        if (!goes) {
            finale = null;
            go(Step.KNOWS);
        }
        return true;
    }

    private boolean knows() {
        if (clock > 6) {
            bar.say(8, "Teraz złów go naprawdę!");
        }
        return clock < LAST;
    }

    private void under(String words, int stays) {
        player.showTitle(Title.title(
                Component.empty(),
                Component.text(words, NamedTextColor.WHITE),
                Title.Times.times(Duration.ofMillis(200), Duration.ofMillis(stays), Duration.ofMillis(300))));
    }

    // ---------------------------------------------------------------- to try it out

    @Override
    void skip(int number) {
        dream.remove();
        dream = null;
        fisher = new StormFisher(game, player);
        if (number <= 1) {
            wakes();
            return;
        }
        if (number <= 3) {
            step = Step.CASTS;
            go(Step.CASTS);
            passed = number == 3;
            return;
        }
        journal.caught = 1;
        journal.sold = 1;
        if (number == 4) {
            go(Step.LAUNCHES);
            return;
        }
        // On the open sea: 6 with the rod in the hand, 8 when the first big fish is in.
        lent = true;
        game.boats().lend(player, Boat.TRATWA, new Glide.Pose(-132, -60, Harbour.START_YAW));
        player.getInventory().setHeldItemSlot(Hotbar.ROD);
        go(Step.FISHES);
        if (number >= 8) {
            journal.offshore = 1;
        }
    }

    @Override
    void end() {
        super.end();
        if (dream != null) {
            dream.remove();
            dream = null;
        }
        if (fisher != null) {
            fisher.remove();
        }
        if (back != null) {
            back.remove();
        }
        splashes.forEach(StormSplash::remove);
        if (gates != null) {
            gates.remove();
        }
        if (finale != null) {
            finale.remove();
        }
        if (lent) {
            game.boats().takeBack(player);
        }
    }
}
