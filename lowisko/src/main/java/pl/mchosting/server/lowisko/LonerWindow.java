package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** The tab of the crew for somebody who has none: they can found one, or go into one that wants them. */
final class LonerWindow extends TabWindow {

    /** A crew that wants the player, and who of it has asked them. */
    record Invited(Crew crew, String by) {}

    /** Invitations that are shown, two in a row. */
    static final int SHOWN = 4;

    private static final int COLUMNS = 2;
    private static final int WIDE = 4;
    private static final int BESIDE = 5;
    private static final int[] TOPS = {138, 156};

    /** A flag without any wind: the cloth, the band and the sign. */
    private static final Dress.Flag GREY =
            new Dress.Flag(List.of(0x5D7488, 0x8FA3B5, 0xC9D6E2), Emblem.KOTWICA.ordinal() + 1, false);

    static final List<String> WORDS =
            List.of("Płyńcie razem pod jedną", "flagą. Zaproś znajomych", "albo przyjmij zaproszenie.");

    /** Why the player cannot found a crew, in words for them; empty if they can. */
    private final Optional<String> hinders;

    private final List<Invited> invitations;

    /** The invitation that was clicked; null for none. */
    private final Invited chosen;

    LonerWindow(
            LowiskoPlugin game,
            Player player,
            Journal journal,
            Optional<String> hinders,
            List<Invited> invitations,
            Invited chosen) {
        super(game, player, journal, Tab.ZALOGA);
        this.hinders = hinders;
        this.invitations = invitations.stream().limit(SHOWN).toList();
        this.chosen = chosen;
    }

    static LonerWindow of(LowiskoPlugin game, Player player, Journal journal) {
        Crews crews = game.crews();
        return new LonerWindow(
                game, player, journal, crews.hindersFounding(player, journal), crews.invitations(player), null);
    }

    private LonerWindow with(Invited other) {
        return new LonerWindow(game, player, journal, hinders, invitations, other);
    }

    @Override
    Window back() {
        return chosen == null ? null : of(game, player, journal);
    }

    @Override
    void page(WindowArt art) {
        art.picture("nisza", 35, 7).picture("opis", 35, 63);
        if (chosen == null) {
            art.text(WindowArt.Size.M, 39, 68, "Nie masz załogi", WindowArt.GOLD);
            for (int i = 0; i < WORDS.size(); i++) {
                art.text(WindowArt.Size.S, 54 + i * 10, 68, WORDS.get(i), WindowArt.WHITE);
            }
        } else {
            Crew crew = chosen.crew;
            art.text(WindowArt.Size.M, 39, 68, WindowArt.cut(WindowArt.Size.M, crew.name(), 97), WindowArt.GOLD);
            art.text(WindowArt.Size.S, 54, 68, "Poziom " + crew.level(), WindowArt.WHITE);
            art.text(
                    WindowArt.Size.S,
                    64,
                    68,
                    "W załodze: " + crew.members().size() + " z " + crew.places(),
                    WindowArt.WHITE);
            art.text(
                    WindowArt.Size.S,
                    74,
                    68,
                    WindowArt.cut(WindowArt.Size.S, "Zaprasza " + chosen.by, 97),
                    WindowArt.SOFT);
        }
        buttons().forEach(button -> button.paint(art));
        art.picture("notatka", 128, 7);
        art.text(
                WindowArt.Size.S,
                130,
                13,
                invitations.isEmpty() ? "Nikt Cię teraz nie zaprasza." : "Zaproszenia. Kliknij, żeby zobaczyć:",
                invitations.isEmpty() ? WindowArt.SOFT : WindowArt.GOLD);
        for (int i = 0; i < invitations.size(); i++) {
            Invited one = invitations.get(i);
            int top = TOPS[i / COLUMNS];
            double x = 7.25 + i % COLUMNS * BESIDE * 18;
            art.picture(one.equals(chosen) ? "czlowiek_wybrana" : "czlowiek_tak", top, x);
            art.text(
                    WindowArt.Size.S,
                    top + 6,
                    x + 18.5,
                    WindowArt.cut(WindowArt.Size.S, one.crew.name(), 50),
                    WindowArt.WHITE);
        }
    }

    List<Button> buttons() {
        List<Button> buttons = new ArrayList<>(List.of(CrewWindow.rights(this)));
        if (chosen != null) {
            buttons.add(new Button(
                    Button.Place.ALL,
                    Button.Look.ZIELONY,
                    "Dołącz do załogi",
                    List.of("Nic nie kosztuje. Odejść można zawsze."),
                    () -> {
                        if (game.crews().accept(player, journal, chosen.crew)) {
                            player.closeInventory();
                        } else {
                            of(game, player, journal).open();
                        }
                    }));
            return buttons;
        }
        boolean rich = journal.purse.shells() >= Crew.PRICE;
        buttons.add(new Button(
                Button.Place.ALL,
                hinders.isEmpty() ? Button.Look.ZIELONY : Button.Look.SZARY,
                "Załóż załogę",
                new Button.Cost(Crew.PRICE, rich),
                hinders.map(why -> wrapped("", why)).orElse(List.of("Wymyślisz nazwę, a flagę", "od razu dostaniesz.")),
                hinders.isPresent() ? null : () -> NameDialog.found(game, player)));
        return buttons;
    }

    @Override
    void things() {
        niche(chosen == null ? grey() : picture("duza_flaga", chosen), null);
        buttons().forEach(button -> button.put(this));
        for (int i = 0; i < invitations.size(); i++) {
            Invited one = invitations.get(i);
            ItemStack flag = picture("mala_flaga", one);
            Runnable choose = () -> {
                sound(Sound.UI_BUTTON_CLICK, 1.2f);
                with(one.equals(chosen) ? null : one).follow(this);
            };
            int first = BELOW + i / COLUMNS * 9 + i % COLUMNS * BESIDE;
            put(first, flag, choose);
            for (int slot = first + 1; slot < first + WIDE && pictures; slot++) {
                put(slot, blank(flag), choose);
            }
        }
    }

    private ItemStack grey() {
        ItemStack flag = icon("lowisko/duza_flaga", Material.GRAY_BANNER, "<gray><b>Jeszcze bez flagi");
        Vessel.flag(flag, GREY, 0);
        return flag;
    }

    private ItemStack picture(String model, Invited one) {
        Component name = Texts.item("<#ffd36b><b><name>", Placeholder.unparsed("name", one.crew.name()));
        return flag(
                model,
                Dress.Flag.of(one.crew),
                name,
                List.of(
                        Texts.item("<gray>Zaprasza: <white><nick>", Placeholder.unparsed("nick", one.by)),
                        Texts.item(
                                "<gray>W załodze: <white>" + one.crew.members().size() + " z " + one.crew.places())));
    }
}
