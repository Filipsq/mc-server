package pl.mchosting.server.lowisko;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;

/**
 * Good news in the middle of the screen: big, short and one after another. They wait while a fish is on the line, while its
 * card is shown and while a window is open, so nothing is ever written over the bar of a fight.
 */
final class Cheers implements Part {

    /** How big the news is; the sound tells it too. */
    enum Size {
        SMALL(Sounds.Cue.FIRST.key, Sound.ENTITY_EXPERIENCE_ORB_PICKUP),
        BIG(Sounds.catchKey(Rarity.EPICKA), Sound.ENTITY_PLAYER_LEVELUP),
        HUGE(Sounds.catchKey(Rarity.MITYCZNA), Sound.UI_TOAST_CHALLENGE_COMPLETE);

        private final String key;
        private final Sound plain;

        Size(String key, Sound plain) {
            this.key = key;
            this.plain = plain;
        }
    }

    private record Cheer(String above, String below, int ticks, Size size) {}

    /** Ticks between two titles, so that the first is gone before the next comes. */
    private static final int PAUSE = 8;

    /** The most that waits; what a player misses is still in the album and on the board. */
    private static final int MOST = 8;

    private final LowiskoPlugin game;
    private final Map<UUID, Deque<Cheer>> waiting = new HashMap<>();
    private final Map<UUID, Integer> quiet = new HashMap<>();

    /** One line for the chat; the look of a fish that is not ordinary rings. */
    private record Note(Component words, boolean rings) {}

    /** What the chat says about a caught fish; it waits until the card of the fish has told the same. */
    private final Map<UUID, Deque<Note>> notes = new HashMap<>();

    Cheers(LowiskoPlugin game) {
        this.game = game;
    }

    /** Only our own words, as MiniMessage. */
    void say(Player player, String above, String below, int ticks, Size size) {
        Deque<Cheer> line = waiting.computeIfAbsent(player.getUniqueId(), key -> new ArrayDeque<>());
        if (line.size() < MOST) {
            line.add(new Cheer(above, below, ticks, size));
        }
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

    /** A fish in a look the player did not have yet: one line in the chat, so that it covers nothing. */
    void version(Player player, Klaser.Find find) {
        String name = Species.label(find.species());
        int colour = find.version().colour;
        String look = find.version().label.toLowerCase(Locale.forLanguageTag("pl"));
        note(
                player,
                Texts.text(String.format(
                                "<white><#%06x>◆</#%06x> Nowe w klaserze: <b>%s</b>, <#%06x>%s</#%06x>",
                                colour, colour, name, colour, look, colour)
                        + (find.paid() > 0 ? " <#ffc93c>+" + Words.shells(find.paid()) + "</#ffc93c>" : "")
                        + " <gray>(" + find.count() + " z " + Klaser.ALL + ")"),
                find.version() != Version.ZWYKLA);
    }

    /** One line for the chat that comes when the card of the fish has been read. */
    void note(Player player, Component words, boolean rings) {
        notes.computeIfAbsent(player.getUniqueId(), key -> new ArrayDeque<>()).add(new Note(words, rings));
    }

    /** Something else has the screen for a while, like the card of a caught fish. */
    void hush(Player player, int ticks) {
        quiet.merge(player.getUniqueId(), now() + ticks, Math::max);
    }

    private int now() {
        return game.getServer().getCurrentTick();
    }

    @Override
    public void tick(Player player, Journal journal) {
        if (now() < quiet.getOrDefault(player.getUniqueId(), 0)
                || game.angler(player).filter(Angler::away).isPresent()) {
            return;
        }
        Deque<Note> told = notes.remove(player.getUniqueId());
        if (told != null) {
            told.forEach(note -> player.sendMessage(note.words));
            if (told.stream().anyMatch(Note::rings)) {
                player.playSound(player, Sound.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 1, 1.4f);
            }
        }
        Deque<Cheer> line = waiting.get(player.getUniqueId());
        if (line == null
                || line.isEmpty()
                || game.angler(player).filter(Angler::busy).isPresent()
                || player.getOpenInventory().getType() != InventoryType.CRAFTING) {
            return;
        }
        show(player, line.remove());
    }

    /** News that cannot wait for a quiet moment: who fishes at an event has none. */
    void now(Player player, String above, String below, int ticks, Size size) {
        show(player, new Cheer(above, below, ticks, size));
    }

    private void show(Player player, Cheer cheer) {
        Texts.title(player, cheer.above, cheer.below, cheer.ticks);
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
    }
}
