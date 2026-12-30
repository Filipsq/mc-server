package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/** What a {@link Crew} can buy together: eight cards, one of them is chosen and explained below. The chest of the crew pays. */
final class PerkWindow extends Window {

    private static final int COLUMNS = 2;

    /** The first slot of the cards, how many one takes and from one to the next in a row. */
    private static final int FIRST = 9;

    private static final int WIDE = 4;
    private static final int BESIDE = 5;

    /** On a card: where the words begin and end, from one little step to the next, and room for the shell before a price. */
    static final double LEFT = 19;

    static final double RIGHT = 77;
    static final double STEP = 4.5;
    static final double SHELL = 7.25;

    private final Crew crew;
    private final Perk chosen;

    PerkWindow(LowiskoPlugin game, Player player, Journal journal, Crew crew, Perk chosen) {
        super(game, player, journal);
        this.crew = crew;
        this.chosen = chosen;
    }

    /** What one sees first: something that can be bought now, else something the chest does not hold enough for yet. */
    static Perk first(Crew crew, UUID player) {
        return Arrays.stream(Perk.values())
                .filter(perk -> crew.check(player, perk) == Crew.Purchase.DONE)
                .findFirst()
                .or(() -> Arrays.stream(Perk.values())
                        .filter(perk -> crew.next(perk)
                                .filter(step -> step.level() <= crew.level())
                                .isPresent())
                        .findFirst())
                .orElse(Perk.KOJE);
    }

    @Override
    Window back() {
        return CrewWindow.of(game, player, journal);
    }

    @Override
    String name() {
        return "Ulepszenia";
    }

    @Override
    String under() {
        return "Załoga ma poziom " + crew.level();
    }

    /** Here the crew pays, so its chest is shown and not the shells of the player. */
    @Override
    long money() {
        return crew.shells();
    }

    @Override
    void corner(WindowArt art) {
        art.picture("skarbiec", 7, 112);
        art.right(WindowArt.Size.M, 11, 165, purse(money()), WindowArt.GOLD);
    }

    @Override
    void paint(WindowArt art) {
        for (Perk perk : Perk.values()) {
            card(art, perk);
        }
        buttons().forEach(button -> button.paint(art));
        art.picture("notatka", 128, 7);
        int level = crew.perks().level(chosen);
        Optional<Perk.Step> next = crew.next(chosen);
        art.text(WindowArt.Size.M, 133, 13, chosen.label, WindowArt.GOLD);
        art.right(WindowArt.Size.S, 132, 163, level + " z " + chosen.most(), WindowArt.SOFT);
        art.text(WindowArt.Size.S, 146, 13, now(chosen, level), WindowArt.WHITE);
        art.text(WindowArt.Size.S, 156, 13, next(chosen, level), next.isPresent() ? WindowArt.GREEN : WindowArt.GOLD);
        for (int i = 0; i < chosen.when.size(); i++) {
            art.text(WindowArt.Size.S, 166 + i * 10, 13, chosen.when.get(i), WindowArt.SOFT);
        }
    }

    static String now(Perk perk, int level) {
        return "Teraz: " + perk.words(level);
    }

    static String next(Perk perk, int level) {
        return level < perk.most() ? "Dalej: " + perk.words(level + 1) : "Lepiej już się nie da!";
    }

    private void card(WindowArt art, Perk perk) {
        int level = crew.perks().level(perk);
        Optional<Perk.Step> next = crew.next(perk);
        boolean locked = next.filter(step -> step.level() > crew.level()).isPresent();
        int top = 35 + perk.ordinal() / COLUMNS * 18;
        double x = 7.25 + perk.ordinal() % COLUMNS * 82.25;
        String look = perk == chosen ? "_wybrane" : next.isEmpty() ? "_pelne" : locked ? "_brak" : "";
        art.picture("ulepszenie" + look, top, x);
        art.picture("zaloga_" + perk.id(), top + 2, x + 2);
        art.text(
                WindowArt.Size.S,
                top + 2,
                x + LEFT,
                perk.brief,
                locked && perk != chosen ? WindowArt.SOFT : WindowArt.WHITE);
        for (int i = 0; i < perk.most(); i++) {
            art.picture(i < level ? "krok_tak" : "krok_nie", top + 10, x + LEFT + i * STEP);
        }
        double right = x + RIGHT;
        if (next.isEmpty()) {
            art.right(WindowArt.Size.S, top + 10, right, "Pełne!", WindowArt.GREEN);
            return;
        }
        String words =
                locked ? "poz. " + next.get().level() : Market.number(next.get().price());
        double left = right - WindowArt.width(WindowArt.Size.S, words);
        if (locked) {
            art.picture("mniejszy_zamek", top + 10, left - 8);
            art.text(WindowArt.Size.S, top + 10, left, words, WindowArt.SOFT);
        } else {
            art.picture("muszelka_mala", top + 10, left - SHELL);
            art.text(
                    WindowArt.Size.S,
                    top + 10,
                    left,
                    words,
                    enough(next.get().price()) ? WindowArt.GOLD : WindowArt.RED);
        }
    }

    List<Button> buttons() {
        return List.of(
                new Button(
                        Button.Place.LEFT,
                        Button.Look.NIEBIESKI,
                        "Wpłać",
                        List.of("Dorzuć swoje muszelki do Skarbca."),
                        () -> {
                            sound(Sound.UI_BUTTON_CLICK, 1);
                            CrewWindow.of(game, player, journal, true).open();
                        }),
                buy());
    }

    private Button buy() {
        Optional<Perk.Step> next = crew.next(chosen);
        if (next.isEmpty()) {
            return Button.closed(Button.Place.RIGHT, "Kupione", List.of("Lepiej już się nie da!"));
        }
        long price = next.get().price();
        List<String> why = switch (crew.check(player.getUniqueId(), chosen)) {
            case LEVEL -> null;
            case RANK -> List.of("Kupuje Kapitan albo ktoś,", "komu na to pozwala.");
            case SHELLS -> List.of("W Skarbcu brakuje", Words.lacking(price - crew.shells()) + ". Dorzućcie razem.");
            case DONE, FULL -> List.of("Zapłacicie ze Skarbca.", "Zadziała od razu dla całej załogi.");
        };
        if (why == null) {
            return Button.closed(
                    Button.Place.RIGHT,
                    "Od poziomu " + next.get().level(),
                    List.of("Punkty dla załogi daje każda ryba", "złowiona z dala od brzegu."));
        }
        boolean done = crew.check(player.getUniqueId(), chosen) == Crew.Purchase.DONE;
        return new Button(
                Button.Place.RIGHT,
                done ? Button.Look.ZIELONY : Button.Look.SZARY,
                "Kup",
                new Button.Cost(price, price <= crew.shells()),
                why,
                done ? this::pay : null);
    }

    private void pay() {
        if (game.crews().buy(player, chosen) != Crew.Purchase.DONE) {
            sound(Sound.ENTITY_VILLAGER_NO, 1);
        }
        // Somebody else of the crew may have been faster, so everything is looked at anew.
        game.crews()
                .of(player.getUniqueId())
                .ifPresentOrElse(
                        now -> new PerkWindow(game, player, journal, now, chosen).open(),
                        () -> CrewWindow.of(game, player, journal).open());
    }

    @Override
    void fill() {
        for (Perk perk : Perk.values()) {
            int first = FIRST + perk.ordinal() / COLUMNS * 9 + perk.ordinal() % COLUMNS * BESIDE;
            button(first, first + WIDE - 1, Material.PAPER, "<#8fe9ff><b>" + perk.label, lore(perk), () -> {
                sound(Sound.UI_BUTTON_CLICK, 1.2f);
                new PerkWindow(game, player, journal, crew, perk).follow(this);
            });
        }
        buttons().forEach(button -> button.put(this));
    }

    private List<String> lore(Perk perk) {
        int level = crew.perks().level(perk);
        List<String> lore = new ArrayList<>();
        lore.add("<white>" + now(perk, level));
        lore.add("<#8df07e>" + next(perk, level));
        crew.next(perk).ifPresent(step -> {
            lore.add("<gray>Cena: <#ffc93c>" + Words.shells(step.price()));
            if (step.level() > crew.level()) {
                lore.add("<gray>Załoga musi mieć poziom " + step.level() + ".");
            }
        });
        return lore;
    }
}
