package pl.mchosting.server.lowisko;

import java.util.List;
import java.util.Optional;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/** The golden fish asks for a wish: one click on a wish shows what it brings, a second one makes it come true. */
final class WishWindow extends Window {

    /** The slots around the big picture of the fish, and the one in their middle. */
    private static final int[] BIG = {18, 19, 20, 27, 28, 29, 36, 37, 38};

    private static final int MIDDLE = 28;

    /** The first slot of the row of the first wish. */
    private static final int FIRST = 21;

    /** The upper edges of the rows of the wishes. */
    private static final int[] TOPS = {54, 73, 91};

    private static final int[] LINES = {146, 156, 166, 176};

    private final Wish chosen;

    WishWindow(LowiskoPlugin game, Player player, Journal journal, Wish wanted) {
        super(game, player, journal);
        this.chosen = wanted == null ? Wish.MUSZELKI : wanted;
    }

    private Island here() {
        return Sea.zone(player.getX(), player.getZ());
    }

    @Override
    String name() {
        return "Złota Rybka";
    }

    @Override
    String under() {
        return "Spełni " + journal.wishes + " "
                + Words.form(journal.wishes, "Twoje życzenie", "Twoje życzenia", "Twoich życzeń");
    }

    @Override
    void paint(WindowArt art) {
        paint(art, journal, here(), chosen);
    }

    static void paint(WindowArt art, Journal journal, Island here, Wish chosen) {
        art.picture("nisza", TOPS[0], 7);
        art.picture("mowi", 35, 7);
        art.middle(WindowArt.Size.S, 41, 88, "Wypuść mnie, a spełnię życzenie!", WindowArt.WHITE);
        for (Wish wish : Wish.values()) {
            int top = TOPS[wish.ordinal()];
            boolean possible = wish.possible(journal, here);
            String look = wish == chosen ? "wybrane" : possible ? "zwykle" : "brak";
            art.picture("zyczenie_" + look, top, 63);
            art.picture("znak_" + wish.id(), top + 1, 66, possible ? WindowArt.WHITE : 0x7F93A5);
            art.text(WindowArt.Size.M, top + 4, 82, wish.label, WindowArt.WHITE);
            art.right(
                    WindowArt.Size.S,
                    top + 5,
                    165,
                    brings(journal, wish, possible),
                    wish == chosen
                            ? WindowArt.WHITE
                            : wish == Wish.MUSZELKI ? WindowArt.GOLD : possible ? WindowArt.GREEN : WindowArt.RED);
        }
        boolean possible = chosen.possible(journal, here);
        art.picture(possible ? "szeroki_zielony" : "szeroki_szary", 107, 25);
        art.middle(WindowArt.Size.M, 113, 97, possible ? "Spełnij to życzenie" : "Wybierz inne", WindowArt.WHITE);
        art.picture("notatka", 128, 7);
        art.text(WindowArt.Size.M, 133, 13, chosen.label, WindowArt.GOLD);
        List<String> words = WindowArt.lines(WindowArt.Size.S, chosen.words, 150);
        for (int i = 0; i < words.size(); i++) {
            art.text(WindowArt.Size.S, LINES[i], 13, words.get(i), WindowArt.WHITE);
        }
        art.text(
                WindowArt.Size.S,
                LINES[LINES.length - 1],
                13,
                news(journal, chosen, here),
                possible ? WindowArt.GREEN : WindowArt.RED);
    }

    /** What stands on the right in the row of a wish. */
    private static String brings(Journal journal, Wish wish, boolean possible) {
        return switch (wish) {
            case MUSZELKI -> "+" + Market.number(Wish.shells(journal));
            case WIEDZA -> "+" + Market.number(Wish.practice(journal)) + " XP";
            case RYBA -> possible ? "" : "masz!";
        };
    }

    /** The last line: exactly what this wish brings this player here. */
    static String news(Journal journal, Wish wish, Island here) {
        return switch (wish) {
            case MUSZELKI -> "Dostaniesz " + Words.shells(Wish.shells(journal)) + ".";
            case WIEDZA -> "Dostaniesz " + Market.number(Wish.practice(journal)) + " XP.";
            case RYBA -> {
                int left = Island.SPECIES - journal.album.species(here);
                yield left == 0
                        ? "Z tych wód masz już wszystkie ryby."
                        : "Z tych wód brakuje Ci jeszcze " + left + (left == 1 ? " ryby." : " ryb.");
            }
        };
    }

    @Override
    void fill() {
        for (int slot : BIG) {
            if (pictures || slot == MIDDLE) {
                put(
                        slot,
                        icon(
                                slot == MIDDLE ? "lowisko/duza_zlota_rybka" : "gui/blank",
                                Material.TROPICAL_FISH,
                                "<#ffd257><b>Złota Rybka",
                                "<gray>Przypływa co " + Wish.EVERY + " złowionych ryb."),
                        null);
            }
        }
        for (Wish wish : Wish.values()) {
            button(
                    FIRST + 9 * wish.ordinal(),
                    FIRST + 9 * wish.ordinal() + 5,
                    switch (wish) {
                        case MUSZELKI -> Material.NAUTILUS_SHELL;
                        case WIEDZA -> Material.EXPERIENCE_BOTTLE;
                        case RYBA -> Material.COD;
                    },
                    "<#ffd257><b>" + wish.label,
                    List.of(
                            "<white>" + news(journal, wish, here()),
                            wish == chosen
                                    ? "<#8df07e><b>Kliknij, a się spełni"
                                    : "<yellow>Kliknij, żeby zobaczyć więcej"),
                    () -> press(wish, wish == chosen));
        }
        button(
                46,
                53,
                Material.LIME_DYE,
                "<#8df07e><b>Spełnij to życzenie",
                List.of("<gray>" + chosen.label + ": <white>" + news(journal, chosen, here())),
                () -> press(chosen, true));
    }

    private void press(Wish wish, boolean again) {
        if (!again) {
            sound(Sound.UI_BUTTON_CLICK, 1.2f);
            new WishWindow(game, player, journal, wish).open();
            return;
        }
        if (journal.wishes == 0 || !wish.possible(journal, here())) {
            sound(Sound.BLOCK_NOTE_BLOCK_BASS, 0.8f);
            return;
        }
        journal.wishes--;
        player.closeInventory();
        sound(Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.4f);
        Location at = player.getLocation().add(0, 1, 0);
        player.getWorld().spawnParticle(Particle.END_ROD, at, 40, 0.5, 0.7, 0.5, 0.06);
        player.getWorld().spawnParticle(Particle.WAX_ON, at, 30, 0.7, 0.8, 0.7, 4);
        grant(wish);
        game.save(player);
    }

    private void grant(Wish wish) {
        switch (wish) {
            case MUSZELKI -> {
                long shells = Wish.shells(journal);
                journal.purse = journal.purse.plus(shells);
                game.cheers()
                        .say(
                                player,
                                "<#ffc93c><b>+" + Words.shells(shells),
                                "<white>Złota Rybka spełniła życzenie",
                                54,
                                Cheers.Size.BIG);
            }
            case WIEDZA -> {
                int practice = Wish.practice(journal);
                game.cheers()
                        .say(
                                player,
                                "<#7beb80><b>+" + Market.number(practice) + " XP",
                                "<white>Złota Rybka spełniła życzenie",
                                54,
                                Cheers.Size.BIG);
                game.practise(player, practice);
            }
            case RYBA -> {
                Optional<Species> missing = Wish.missing(journal, here());
                missing.ifPresent(species -> game.angler(player).ifPresent(angler -> angler.gift(species)));
            }
        }
    }
}
