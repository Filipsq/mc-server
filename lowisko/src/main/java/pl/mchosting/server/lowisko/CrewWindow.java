package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** The first page of a {@link Crew}: its flag, its level and its chest. Somebody without one gets a {@link LonerWindow}. */
final class CrewWindow extends CrewTab {

    /** Pixels of the bar that shows how far it is to the next level. */
    private static final int BAR = 94;

    /** So many of the last things that have happened are told. */
    private static final int NEWS = 4;

    private static final Button.Place[] STEPS = {
        Button.Place.FIRST, Button.Place.SECOND, Button.Place.THIRD, Button.Place.FOURTH
    };

    /** The player puts shells into the chest: instead of two of the buttons there are four amounts. */
    private final boolean pays;

    CrewWindow(
            LowiskoPlugin game, Player player, Journal journal, Crew crew, Set<UUID> playing, int page, boolean pays) {
        super(game, player, journal, crew, playing, page);
        this.pays = pays;
    }

    /** Whatever the player has to see now: they may have left their crew a moment ago. */
    static TabWindow of(LowiskoPlugin game, Player player, Journal journal) {
        return of(game, player, journal, false);
    }

    /** @param pays whether the four amounts are there at once */
    static TabWindow of(LowiskoPlugin game, Player player, Journal journal, boolean pays) {
        Crews crews = game.crews();
        return crews.of(player.getUniqueId())
                .<TabWindow>map(crew -> new CrewWindow(game, player, journal, crew, crews.playing(crew), 0, pays))
                .orElseGet(() -> LonerWindow.of(game, player, journal));
    }

    @Override
    Window back() {
        return pays ? of(game, player, journal) : null;
    }

    @Override
    boolean chosen(UUID one) {
        return false;
    }

    @Override
    CrewTab turn(int to) {
        return new CrewWindow(game, player, journal, crew, playing, to, pays);
    }

    /** The others pay into the chest too. */
    @Override
    String numbers() {
        return super.numbers() + " " + crew.shells();
    }

    @Override
    void plate(WindowArt art) {
        art.text(WindowArt.Size.M, 39, 68, WindowArt.cut(WindowArt.Size.M, crew.name(), 97), WindowArt.GOLD);
        int level = crew.level();
        art.text(WindowArt.Size.S, 50, 68, "Poziom " + level, WindowArt.WHITE);
        art.picture("tor_zalogi", 58, 68);
        if (level == Crew.HIGHEST) {
            art.right(WindowArt.Size.S, 50, 165, "najwyższy", WindowArt.GOLD);
            art.bar("pasek", 59, 69.5, BAR, WindowArt.GOLD);
        } else {
            long low = Crew.begins(level);
            long high = Crew.begins(level + 1);
            art.right(
                    WindowArt.Size.S,
                    50,
                    165,
                    "jeszcze " + Market.number(high - crew.points()) + " pkt",
                    WindowArt.SOFT);
            art.bar("pasek", 59, 69.5, (int) (BAR * (crew.points() - low) / (high - low)), 0x5FD06A);
        }
        art.picture("skrzynia", 71, 68);
        art.text(WindowArt.Size.S, 69, 85, "Skarbiec", WindowArt.SOFT);
        art.text(WindowArt.Size.M, 77, 85, Market.number(crew.shells()), WindowArt.GOLD);
    }

    @Override
    void note(WindowArt art) {
        if (pays) {
            art.text(WindowArt.Size.S, 130, 13, "Ile wpłacasz? Tego nie da się wyjąć.", WindowArt.GOLD);
            return;
        }
        art.text(
                WindowArt.Size.S,
                130,
                13,
                "W załodze: " + crew.members().size() + " z " + crew.places(),
                WindowArt.GOLD);
        art.right(WindowArt.Size.S, 130, 163, "W grze: " + playing.size(), WindowArt.GREEN);
    }

    @Override
    List<Button> buttons() {
        UUID me = player.getUniqueId();
        List<Button> buttons = new ArrayList<>();
        boolean buys = crew.buys(me);
        buttons.add(new Button(
                Button.Place.ABOVE_LEFT,
                buys ? Button.Look.ZLOTY : Button.Look.NIEBIESKI,
                "Ulepszenia",
                List.of(buys ? "Coś już można kupić!" : "Kupujecie je razem ze Skarbca."),
                () -> {
                    sound(Sound.UI_BUTTON_CLICK, 1);
                    new PerkWindow(game, player, journal, crew, PerkWindow.first(crew, me)).open();
                }));
        buttons.add(rights(this));
        if (pays) {
            long[] steps = BarterWindow.steps(journal.purse.shells());
            for (int i = 0; i < steps.length; i++) {
                buttons.add(amount(STEPS[i], steps[i]));
            }
            return buttons;
        }
        if (!crew.may(me, Duty.ZAPRASZAC)) {
            buttons.add(Button.closed(
                    Button.Place.LEFT, "Zaproś", List.of("Zaprasza Kapitan albo ktoś,", "komu na to pozwala.")));
        } else if (crew.full()) {
            buttons.add(Button.closed(
                    Button.Place.LEFT, "Zaproś", List.of("Nie ma wolnej koi.", "Kupcie ulepszenie „Więcej koi”.")));
        } else {
            buttons.add(new Button(
                    Button.Place.LEFT,
                    Button.Look.NIEBIESKI,
                    "Zaproś",
                    List.of("Do załogi wejdzie każdy,", "kto jest w grze i nie ma innej."),
                    () -> {
                        sound(Sound.UI_BUTTON_CLICK, 1);
                        InviteWindow.of(game, player, journal, crew).open();
                    }));
        }
        buttons.add(new Button(
                Button.Place.RIGHT,
                Button.Look.ZIELONY,
                "Wpłać muszelki",
                List.of("Ze Skarbca kupujecie ulepszenia,", "które działają dla całej załogi."),
                () -> {
                    sound(Sound.UI_BUTTON_CLICK, 1);
                    of(game, player, journal, true).open();
                }));
        return buttons;
    }

    /** The button that leads to {@link RightsWindow}, for everybody the same. */
    static Button rights(TabWindow window) {
        return new Button(
                Button.Place.ABOVE_RIGHT,
                Button.Look.NIEBIESKI,
                "Kto co może",
                List.of("Kto wejdzie na Twoją łódkę,", "kto z niej łowi i kto trzyma ster."),
                () -> {
                    window.sound(Sound.UI_BUTTON_CLICK, 1);
                    RightsWindow.of(window.game, window.player, window.journal, false)
                            .open();
                });
    }

    private Button amount(Button.Place place, long shells) {
        String words = BarterWindow.step(shells);
        if (journal.purse.shells() < shells) {
            return Button.closed(
                    place, words, List.of("Brakuje Ci " + Words.lacking(shells - journal.purse.shells()) + "."));
        }
        return new Button(
                place,
                Button.Look.ZLOTY,
                words,
                List.of("Od razu trafia do Skarbca", "i nie da się tego wyjąć."),
                () -> {
                    boolean given = game.crews().give(player, journal, shells);
                    sound(given ? Sound.BLOCK_NOTE_BLOCK_CHIME : Sound.ENTITY_VILLAGER_NO, given ? 1.2f : 1);
                    // The second half of a double click must not pay once more, so this one waits a moment.
                    of(game, player, journal, true).open();
                });
    }

    @Override
    void niche() {
        Component name = Texts.item("<#ffd36b><b><name>", Placeholder.unparsed("name", crew.name()));
        ItemStack flag = flag(
                "duza_flaga", Dress.Flag.of(crew), name, List.of(Texts.item("<gray>Kliknij, żeby zobaczyć flagę")));
        niche(flag, () -> {
            sound(Sound.UI_BUTTON_CLICK, 1);
            new BannerWindow(game, player, journal, crew, crew.banner(), false).open();
        });
        ItemStack news = thing("gui/blank", Material.PAPER, name, news());
        for (int row = 0; row < 3; row++) {
            for (int slot = 12 + 9 * row; slot < 18 + 9 * row; slot++) {
                if (pictures || slot == 14) {
                    put(slot, news, null);
                }
            }
        }
    }

    /** Where points come from and what has happened lately. */
    private List<Component> news() {
        List<Component> lore = new ArrayList<>();
        lore.add(Texts.item("<gray>Punkty: <white>" + Market.number(crew.points())));
        lore.add(Texts.item("<gray>Daje je każda ryba złowiona z dala od brzegu."));
        lore.add(Texts.item("<gray>Pierwsze " + Dues.DOUBLED + " punktów dziennie liczy się podwójnie."));
        lore.add(Texts.item("<#ffc93c>Ostatnio:"));
        crew.notes().stream()
                .limit(NEWS)
                .forEach(note -> lore.add(Texts.item("<white>• <what>", Placeholder.unparsed("what", note.text()))));
        return lore;
    }
}
