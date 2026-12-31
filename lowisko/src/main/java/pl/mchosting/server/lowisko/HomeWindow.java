package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/** The house of the player: the next stage to build, all ten of them and the ways to the aquarium and to other houses. */
final class HomeWindow extends Window {

    /** The ten stages lie in two rows of five. */
    private static final int FIRST = 27;

    private static final int WIDE = 5;

    /** Whether the player stands at their own plot. */
    private final boolean there;

    HomeWindow(LowiskoPlugin game, Player player, Journal journal) {
        this(game, player, journal, game.homes().athome(player));
    }

    HomeWindow(LowiskoPlugin game, Player player, Journal journal, boolean there) {
        super(game, player, journal);
        this.there = there;
    }

    @Override
    String name() {
        return "Mój dom";
    }

    @Override
    String under() {
        int stage = journal.home.stage;
        return stage == 0 ? "Działka czeka na dom" : Stage.of(stage).label;
    }

    private static int slot(int stage) {
        return FIRST + (stage - 1) / WIDE * 9 + (stage - 1) % WIDE;
    }

    @Override
    void paint(WindowArt art) {
        Home home = journal.home;
        Optional<Stage> next = home.next();
        boolean rich =
                next.filter(stage -> enough(Course.price(journal, stage))).isPresent();
        art.picture(rich ? "wielki_zielony" : "wielki_szary", 35, 7);
        if (Course.gift(journal)) {
            art.middle(WindowArt.Size.L, 40, 88, there ? "Odbierz dom" : "Idź po dom", WindowArt.WHITE);
            art.middle(WindowArt.Size.L, 56, 88, "Za darmo", 0xFFF3B0);
        } else if (next.isPresent()) {
            art.middle(WindowArt.Size.L, 40, 88, home.stage == 0 ? "Kup dom" : "Rozbuduj dom", WindowArt.WHITE);
            String price = Market.number(next.get().price);
            double width = WindowArt.width(WindowArt.Size.L, price) + 13;
            art.picture("muszelka", 55, 88 - width / 2);
            art.text(WindowArt.Size.L, 56, 88 - width / 2 + 13, price, rich ? 0xFFF3B0 : 0xBFCBD6);
        } else {
            art.middle(WindowArt.Size.L, 40, 88, "Pałac gotowy!", WindowArt.WHITE);
            art.middle(WindowArt.Size.L, 56, 88, "Pięknie", 0xFFF3B0);
        }
        for (int stage = 1; stage <= Stage.MOST; stage++) {
            int top = 71 + (stage - 1) / WIDE * 18;
            String card = stage == home.stage
                    ? "karta_legendarna"
                    : stage < home.stage ? "karta_niezwykla" : stage == home.stage + 1 ? "karta_rzadka" : "karta";
            art.picture(card, top, 7.25 + (stage - 1) % WIDE * 18);
        }
        art.text(WindowArt.Size.S, 78, 99, "Ryby", WindowArt.SOFT);
        art.right(
                WindowArt.Size.S,
                78,
                167,
                home.stage == 0 ? "-" : home.fish.size() + " z " + home.room(),
                WindowArt.WHITE);
        art.text(WindowArt.Size.S, 87, 99, "Zarobek", WindowArt.SOFT);
        art.right(
                WindowArt.Size.S,
                87,
                167,
                home.stage == 0 ? "-" : Aquarium.shown(Aquarium.rate(home)) + " na s",
                WindowArt.GOLD);
        art.text(WindowArt.Size.S, 96, 99, "Bez Ciebie", WindowArt.SOFT);
        art.right(
                WindowArt.Size.S,
                96,
                167,
                home.stage == 0 ? "-" : Stage.of(home.stage).minutes + " min",
                WindowArt.WHITE);
        art.picture("pol_niebieski", 107, 25);
        art.middle(WindowArt.Size.M, 113, 51.5, home.stage > 0 ? "Akwarium" : "Działki", WindowArt.WHITE);
        art.picture("pol_niebieski", 107, 79);
        art.middle(WindowArt.Size.M, 113, 105.5, "Odwiedź", WindowArt.WHITE);
        if (torn()) {
            art.picture("karta_niezwykla", 107, 133.25).picture("karta", 107, 151.25);
        } else {
            art.picture("dwa_zielony", 107, 133).picture("w_prawo", 109, 153.25);
        }
        art.picture("notatka", 128, 7);
        notes(art, next);
    }

    private void notes(WindowArt art, Optional<Stage> next) {
        Home home = journal.home;
        if (next.isEmpty()) {
            art.text(WindowArt.Size.M, 133, 13, "Najwspanialszy dom na morzu", WindowArt.GOLD);
            art.text(WindowArt.Size.S, 146, 13, "Zaproś znajomych, niech zobaczą", WindowArt.WHITE);
            art.text(WindowArt.Size.S, 156, 13, "Twoje najrzadsze ryby i skarby.", WindowArt.WHITE);
            return;
        }
        Stage stage = next.get();
        art.text(WindowArt.Size.M, 133, 13, stage.label, WindowArt.GOLD);
        art.text(
                WindowArt.Size.S,
                146,
                13,
                "Miejsca na ryby: " + stage.fish + (home.stage > 0 ? ", teraz " + home.room() : ""),
                WindowArt.WHITE);
        art.text(
                WindowArt.Size.S,
                156,
                13,
                "Goście płacą też do " + hours(stage.minutes) + " bez Ciebie",
                WindowArt.WHITE);
        art.text(WindowArt.Size.S, 166, 13, "Miejsca na skarby: " + stage.relics, WindowArt.WHITE);
        long missing = Course.price(journal, stage) - journal.purse.shells();
        art.text(
                WindowArt.Size.S,
                176,
                13,
                missing > 0 ? "Brakuje " + Words.lacking(missing) + "." : "Kliknij u góry, a dom urośnie.",
                missing > 0 ? WindowArt.SOFT : WindowArt.GREEN);
    }

    /** "1 h 40 min". */
    static String hours(int minutes) {
        return minutes < 60
                ? minutes + " min"
                : minutes / 60 + " h" + (minutes % 60 == 0 ? "" : " " + minutes % 60 + " min");
    }

    @Override
    void fill() {
        Home home = journal.home;
        Optional<Stage> next = home.next();
        button(
                9,
                26,
                Material.EMERALD,
                next.map(stage -> "<#6beb6b><b>" + stage.label).orElse("<#ffc93c><b>Pałac gotowy"),
                next.map(stage -> List.of("<#ffc93c>" + price(stage))).orElse(List.of()),
                next.isEmpty() ? null : this::build);
        if (Course.gift(journal)) {
            String words = there ? "Odbierz dom" : "Idź po dom";
            put(4, icon("legendy/samouczek/strzalka", Material.ARROW, "<#6beb6b><b>" + words), this::build);
        }
        for (Stage stage : Stage.values()) {
            put(
                    slot(stage.number()),
                    icon("lowisko/dom_" + stage.number(), Material.OAK_DOOR, "<#ffd36b><b>" + stage.label, lore(stage)),
                    null);
        }
        boolean housed = home.stage > 0;
        button(
                46,
                48,
                housed ? Material.TROPICAL_FISH_BUCKET : Material.OAK_SIGN,
                housed ? "<#8fe9ff><b>Akwarium" : "<#8fe9ff><b>Wybierz działkę",
                List.of(
                        housed
                                ? "<gray>Wpuść ryby z plecaka, niech zarabiają."
                                : "<gray>Dom może stać, gdzie tylko chcesz."),
                () -> {
                    sound(Sound.UI_BUTTON_CLICK, 1.2f);
                    (housed ? new TankWindow(game, player, journal, 0, 0) : PlotsWindow.of(game, player, journal))
                            .open();
                });
        button(49, 51, Material.SPYGLASS, "<#8fe9ff><b>Odwiedź innych", List.of("<gray>Zobacz domy graczy."), () -> {
            sound(Sound.UI_BUTTON_CLICK, 1.2f);
            new VisitWindow(game, player, journal, 0).open();
        });
        if (torn()) {
            home(52, false);
            port(53, false);
        } else if (there) {
            port(52, false);
            port(53, true);
        } else {
            home(52, false);
            home(53, true);
        }
    }

    /** The first house costs nothing while one learns; no other stage is free. */
    private String price(Stage stage) {
        return stage.number() == 1 && Course.gift(journal) ? "Za darmo" : Words.shells(stage.price);
    }

    /** Whether there are two ways from here: somewhere in the settlement one can go home and back to the port. */
    private boolean torn() {
        return Lagoon.here(player.getX()) && !there;
    }

    /** @param rest the second half of a wide button, with the arrow on it */
    private void home(int slot, boolean rest) {
        if (rest && !pictures) {
            return;
        }
        put(
                slot,
                icon(
                        rest ? "gui/blank" : "lowisko/dom_" + Math.max(1, journal.home.stage),
                        Material.OAK_BOAT,
                        "<#6beb6b><b>Idź do domu",
                        "<gray>Od razu, bez łódki."),
                () -> game.homes().visit(player, player.getUniqueId()));
    }

    private void port(int slot, boolean rest) {
        if (rest && !pictures) {
            return;
        }
        Island from = game.homes().from(player);
        put(
                slot,
                icon(
                        rest ? "gui/blank" : "gui/back",
                        Material.OAK_DOOR,
                        from == Island.PORT ? "<yellow><b>Wróć do portu" : "<yellow><b>Wróć na wyspę",
                        "<white>" + from.label,
                        "<gray>Od razu, bez łódki.",
                        "<gray>Działa też komenda <white>/lowisko port"),
                () -> {
                    player.closeInventory();
                    game.homes().away(player);
                });
    }

    private void build() {
        if (Course.gift(journal) && !there) {
            // The first house stands before the eyes of its owner, or they would not know where it is.
            game.homes().visit(player, player.getUniqueId());
            return;
        }
        long price = Course.price(journal, journal.home.next().orElseThrow());
        if (journal.purse.shells() < price) {
            bought(Shop.Answer.POOR, price);
            return;
        }
        game.homes().build(player, journal);
        sound(Sound.ENTITY_PLAYER_LEVELUP, 1.2f);
        if (there) {
            // It grows now, and nobody should miss that behind a window.
            player.closeInventory();
        } else {
            new HomeWindow(game, player, journal).open();
        }
    }

    private List<String> lore(Stage stage) {
        List<String> lore = new ArrayList<>();
        lore.add("<gray>Miejsca na ryby: <white>" + stage.fish);
        lore.add("<gray>Miejsca na skarby: <white>" + stage.relics);
        lore.add("<gray>Zarabia bez Ciebie do: <white>" + hours(stage.minutes));
        lore.add(
                stage.number() == journal.home.stage
                        ? "<#ffc93c>★ Tu teraz mieszkasz"
                        : stage.number() < journal.home.stage ? "<#6beb6b>✔ Zbudowane" : "<#ffc93c>" + price(stage));
        return lore;
    }
}
