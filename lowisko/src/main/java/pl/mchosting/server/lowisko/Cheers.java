package pl.mchosting.server.lowisko;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;

/**
 * Good news in the middle of the screen: big, short and one after another. They wait while a fish is on the line, while its
 * card is shown, while a window is open and while somebody takes a fish from the player, so nothing is ever written over the bar
 * of a fight or over "Twoja ryba!".
 */
final class Cheers implements Part {

    /** How big the news is; the sound tells it too. */
    enum Size {
        SMALL(Sounds.Cue.FIRST.key, Sound.ENTITY_EXPERIENCE_ORB_PICKUP),
        BIG(Sounds.catchKey(Rarity.EPICKA), Sound.ENTITY_PLAYER_LEVELUP),
        HUGE(Sounds.catchKey(Rarity.MITYCZNA), Sound.UI_TOAST_CHALLENGE_COMPLETE),
        /** Something was built, or a rod turned to gold: as big as {@link #BIG}, with a sound of its own. */
        BUILT(Sounds.Cue.BUILT.key, Sound.BLOCK_WOOD_PLACE),
        GOLD(Sounds.Cue.GOLD.key, Sound.ENTITY_PLAYER_LEVELUP);

        private final String key;
        private final Sound plain;

        Size(String key, Sound plain) {
            this.key = key;
            this.plain = plain;
        }
    }

    /**
     * @param sum shells that are counted up first, 0 for none
     * @param last what stands below the whole sum
     */
    private record Cheer(String above, String below, int ticks, Size size, long sum, int steps, String last) {

        Cheer(String above, String below, int ticks, Size size) {
            this(above, below, ticks, size, 0, 0, below);
        }
    }

    private record Count(Cheer cheer, int from) {}

    private final Map<UUID, Count> counts = new HashMap<>();

    /** Ticks between two titles, so that the first is gone before the next comes. */
    private static final int PAUSE = 8;

    /** The board that had to give way comes back after so many ticks more, and not between two titles. */
    private static final int BACK = PAUSE + 6;

    /** Ticks for the lines in the chat before the next title comes. */
    private static final int READ = 25;

    /** The most that waits; what a player misses is still in the album and on the board. */
    private static final int MOST = 8;

    private final LowiskoPlugin game;
    private final Map<UUID, Deque<Cheer>> waiting = new HashMap<>();
    private final Map<UUID, Integer> quiet = new HashMap<>();

    /** One line for the chat; the look of a fish that is not ordinary rings. */
    private record Note(Supplier<Component> words, boolean rings) {}

    /** What the chat says about a caught fish; it waits until the card of the fish has told the same. */
    private final Map<UUID, Deque<Note>> notes = new HashMap<>();

    Cheers(LowiskoPlugin game) {
        this.game = game;
    }

    /** Only our own words, as MiniMessage. */
    void say(Player player, String above, String below, int ticks, Size size) {
        // One voice at a time: a lesson says itself what is next.
        if (game.lessons().teaches(player)) {
            return;
        }
        Deque<Cheer> line = waiting.computeIfAbsent(player.getUniqueId(), key -> new ArrayDeque<>());
        if (line.size() < MOST) {
            line.add(new Cheer(above, below, ticks, size));
        }
    }

    /** What a sale brought, counted up in front of the player as soon as the window is closed. */
    void sale(Player player, Shop.Receipt receipt, String below, String last) {
        Deque<Cheer> line = waiting.computeIfAbsent(player.getUniqueId(), key -> new ArrayDeque<>());
        if (line.size() < MOST) {
            line.add(new Cheer("", below, 40, Size.SMALL, receipt.shells(), Tally.steps(receipt.sold()), last));
        }
    }

    /** The next number of a sum; false when there is none to count. */
    private boolean counting(Player player) {
        Count count = counts.get(player.getUniqueId());
        if (count == null) {
            return false;
        }
        int since = now() - count.from;
        if (since == 0) {
            Cheer cheer = count.cheer;
            game.panel()
                    .gives(
                            player,
                            "<b>+" + Words.shells(cheer.sum),
                            cheer.last,
                            cheer.steps * Tally.BEAT + cheer.ticks + BACK);
        }
        // The first number is already something and not "+0".
        int step = 1 + since / Tally.BEAT;
        if (since % Tally.BEAT == 0) {
            Cheer cheer = count.cheer;
            String number = "+" + Words.shells(Tally.after(cheer.sum, step, cheer.steps));
            // As bold as the last number can be, or the letters would change on the way.
            String look = Texts.fits("+" + Words.shells(cheer.sum), true) ? "<#ffc93c><b>" : "<#ffc93c>";
            // Without fading in: the numbers follow each other.
            player.showTitle(Title.title(
                    Texts.text(look + number),
                    Texts.text(step >= cheer.steps ? cheer.last : cheer.below),
                    Title.Times.times(Duration.ZERO, Duration.ofMillis(cheer.ticks * 50L), Duration.ofMillis(300))));
            Sounds.tallies(player, step, cheer.steps);
            if (step >= cheer.steps) {
                counts.remove(player.getUniqueId());
                hush(player, cheer.ticks + PAUSE);
            }
        }
        return true;
    }

    /** "Złów 3 ryby" done, a page of the album paid and so on. */
    void prize(Player player, Tasks.Prize prize) {
        String below = "<white>" + prize.what();
        if (prize.portions() > 0) {
            say(
                    player,
                    "<#ffd36b><b>+" + prize.portions() + " zanęty",
                    "<white>Weź ją z paska i <yellow>kliknij prawym na wodę",
                    90,
                    Size.BIG);
        } else if (prize.rod().isPresent()) {
            say(player, "<#8fe9ff><b>" + prize.rod().get().label, below + " <#6beb6b>Nowa wędka!", 60, Size.BIG);
        } else if (prize.shells() > 0) {
            say(player, "<#ffc93c><b>+" + Market.number(prize.shells()) + " muszelek", below, 44, Size.SMALL);
        } else if (prize.luck() > 0) {
            say(player, "<#6beb6b><b>+" + prize.luck() + "% szczęścia", below, 60, Size.BIG);
        } else if (prize.title()) {
            say(player, "<#ffc93c><b>Nowy tytuł!", below, 70, Size.HUGE);
        }
    }

    /** A trial of a rod is done: one quiet line in the chat, and a word on the screen for the last of the three. */
    void mastery(Player player, Mastery.Step step) {
        String rod = Tackle.coloured(step.rod());
        if (!step.mastered()) {
            note(player, Texts.text(rod + " <white>" + step.line().words() + ": <#6beb6b>gotowe"), true);
            return;
        }
        say(
                player,
                "<#ffc93c><b>★ Mistrzowska wędka!",
                rod + (step.shells() > 0 ? " <#ffc93c>+" + Words.shells(step.shells()) : ""),
                70,
                Size.GOLD);
        note(
                player,
                Texts.text(
                        "<#ffc93c>★</#ffc93c> " + rod + " <white>jest mistrzowska. Pozłocisz ją w oknie „Moje wędki”."),
                false);
        if (step.all()) {
            say(player, "<#ffc93c><b>Nowy tytuł!", "<white>" + Mastery.TITLE + ": wszystkie wędki", 70, Size.HUGE);
        }
    }

    /**
     * A fish in a look the player did not have yet: one line in the chat, so that it covers nothing.
     *
     * @param first a kind the player has never had: with its funny line
     */
    void version(Player player, Klaser.Find find, boolean first) {
        String name = Species.label(find.species());
        int colour = find.version().colour;
        String look = String.format(
                ", <#%06x>%s</#%06x>", colour, find.version().label.toLowerCase(Texts.POLISH), colour);
        String words = first
                ? "<b>" + name + "</b>" + (find.version() == Version.ZWYKLA ? "" : look) + ": <#aeb9c7><i>"
                        + Species.of(find.species()).map(Quips::line).orElse("") + "</i></#aeb9c7>"
                : "Nowe w klaserze: <b>" + name + "</b>" + look;
        note(
                player,
                Texts.text(String.format("<white><#%06x>◆</#%06x> ", colour, colour)
                        + words
                        + (find.paid() > 0 ? " <#ffc93c>+" + Words.shells(find.paid()) + "</#ffc93c>" : "")
                        + " <gray>(" + find.count() + " z " + Klaser.ALL + ")"),
                find.version() != Version.ZWYKLA);
    }

    /** One line for the chat that comes when the card of the fish has been read. */
    void note(Player player, Component words, boolean rings) {
        notes.computeIfAbsent(player.getUniqueId(), key -> new ArrayDeque<>()).add(new Note(() -> words, rings));
    }

    /**
     * News for the chat that the player has not asked for: at once, or as soon as no fish is on the line and no race is on. The
     * chat lies over the bar of a fight, and four lines about an event would cost somebody the best fish of the evening.
     *
     * @param words asked for when they are said, so that "za 2 minuty" is still true then
     */
    void news(Player player, Supplier<Component> words) {
        notes.computeIfAbsent(player.getUniqueId(), key -> new ArrayDeque<>()).add(new Note(words, false));
    }

    /** Words that are needed at once: whatever waits here comes when they are gone. */
    void word(Player player, String above, String below, int ticks) {
        Texts.title(player, above, below, ticks);
        game.panel().gives(player, above, below, ticks + BACK);
        hush(player, ticks + PAUSE);
    }

    /** Something else has the screen for a while, like the card of a caught fish. */
    void hush(Player player, int ticks) {
        yields(player, ticks);
        quiet.merge(player.getUniqueId(), now() + ticks, Math::max);
    }

    /** The little pictures of an angler do not lie on top of it. */
    private void yields(Player player, int ticks) {
        game.angler(player).ifPresent(angler -> angler.yields(ticks));
    }

    private int now() {
        return game.getServer().getCurrentTick();
    }

    @Override
    public void tick(Player player, Journal journal) {
        if (counting(player)) {
            return;
        }
        if (now() < quiet.getOrDefault(player.getUniqueId(), 0) || busy(player)) {
            return;
        }
        Deque<Note> told = notes.remove(player.getUniqueId());
        if (told != null) {
            told.forEach(note -> player.sendMessage(note.words.get()));
            // First one reads the chat, then comes the title: never both at the same moment.
            hush(player, READ);
            if (told.stream().anyMatch(Note::rings)) {
                player.playSound(player, Sound.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 1, 1.4f);
            }
            return;
        }
        Deque<Cheer> line = waiting.get(player.getUniqueId());
        if (line == null
                || line.isEmpty()
                || game.angler(player).filter(Angler::shows).isPresent()
                || player.getOpenInventory().getType() != InventoryType.CRAFTING
                || game.thieves().busy(player)) {
            return;
        }
        show(player, line.remove());
    }

    /** Whether the player needs the whole screen: a fish is on the line or its picture before the eyes, or a race is on. */
    boolean busy(Player player) {
        return game.races().racing(player)
                || game.giants().shows(player)
                || game.angler(player)
                        .filter(angler -> angler.busy() || angler.away())
                        .isPresent();
    }

    /** News that cannot wait for a quiet moment: who fishes at an event has none. */
    void now(Player player, String above, String below, int ticks, Size size) {
        show(player, new Cheer(above, below, ticks, size));
    }

    private void show(Player player, Cheer cheer) {
        if (cheer.sum > 0) {
            yields(player, cheer.steps * Tally.BEAT + cheer.ticks);
            counts.put(player.getUniqueId(), new Count(cheer, now() + 1));
            return;
        }
        Texts.title(player, cheer.above, cheer.below, cheer.ticks);
        game.panel().gives(player, cheer.above, cheer.below, cheer.ticks + BACK);
        if (cheer.size == Size.GOLD) {
            // Around the hand and not before the eyes, where the words are.
            Location eye = player.getEyeLocation();
            player.spawnParticle(
                    Particle.WAX_ON,
                    eye.add(eye.getDirection().multiply(1.6)).subtract(0, 0.8, 0),
                    18,
                    0.4,
                    0.2,
                    0.4,
                    0);
        }
        if (player.hasResourcePack()) {
            player.playSound(player, cheer.size.key, SoundCategory.PLAYERS, 0.7f, 1);
        } else {
            player.playSound(player, cheer.size.plain, SoundCategory.PLAYERS, 0.6f, 1);
        }
        hush(player, cheer.ticks + PAUSE);
    }

    @Override
    public void leave(Player player) {
        waiting.remove(player.getUniqueId());
        quiet.remove(player.getUniqueId());
        notes.remove(player.getUniqueId());
        counts.remove(player.getUniqueId());
    }
}
