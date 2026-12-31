package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** The aquarium of somebody else, for guests who click at the glass: every fish with its name. Nothing can be taken out. */
final class GuestWindow extends Window {

    private static final int FIRST = 9;

    /** More than any aquarium holds. */
    static final int SHOWN = 36;

    private final Tenant host;
    private final List<Catch> fish;

    GuestWindow(LowiskoPlugin game, Player player, Journal journal, Tenant host) {
        super(game, player, journal);
        this.host = host;
        this.fish = new ArrayList<>(host.home.fish);
        fish.sort(Aquarium.DEAREST);
    }

    @Override
    String name() {
        return "Akwarium";
    }

    @Override
    String under() {
        return "Dom gracza " + host.name;
    }

    @Override
    void paint(WindowArt art) {
        art.right(WindowArt.Size.S, 23, 167, fish.size() + " z " + host.home.room(), 0x8FE9FF);
        for (int i = 0; i < SHOWN; i++) {
            String card =
                    i < fish.size() ? "karta_" + fish.get(i).rarity().name().toLowerCase(Locale.ROOT) : "pusta";
            art.picture(card, 35 + i / 9 * 18, 7.25 + i % 9 * 18);
        }
        art.picture("pol_niebieski", 107, 25);
        art.middle(WindowArt.Size.M, 113, 51.5, "Inne domy", WindowArt.WHITE);
        art.picture("pol_zielony", 107, 79);
        art.middle(WindowArt.Size.M, 113, 105.5, "Mój dom", WindowArt.WHITE);
        art.picture("notatka", 128, 7);
        art.text(
                WindowArt.Size.M,
                133,
                13,
                fish.isEmpty()
                        ? "To akwarium czeka na ryby"
                        : "Bilety: " + Aquarium.shown(Aquarium.rate(host.home)) + " muszelki na sekundę",
                WindowArt.GOLD);
        List<String> notes = notes();
        for (int i = 0; i < notes.size(); i++) {
            art.text(WindowArt.Size.S, 146 + i * 10, 13, notes.get(i), i < 3 ? WindowArt.WHITE : WindowArt.SOFT);
        }
    }

    private List<String> notes() {
        List<String> notes = new ArrayList<>();
        notes.add("Dom: " + Stage.of(Math.max(1, host.home.stage)).label);
        notes.add("Skarby: " + host.relics.size() + " z " + Relic.values().length);
        notes.add(
                fish.isEmpty()
                        ? "Jeszcze nic tu nie pływa."
                        : "Najcenniejsza: " + Species.label(fish.getFirst().species()));
        notes.add("Najedź na rybę, a przeczytasz o niej więcej.");
        return notes;
    }

    @Override
    void fill() {
        for (int i = 0; i < Math.min(SHOWN, fish.size()); i++) {
            put(FIRST + i, fish(fish.get(i)), null);
        }
        button(
                46,
                48,
                Material.SPYGLASS,
                "<#8fe9ff><b>Inne domy",
                List.of("<gray>Zobacz, jak mieszkają gracze."),
                () -> {
                    sound(Sound.UI_BUTTON_CLICK, 1.2f);
                    new VisitWindow(game, player, journal, 0).open();
                });
        button(
                49,
                51,
                Material.OAK_DOOR,
                "<#6beb6b><b>Mój dom",
                List.of("<gray>Od razu, bez łódki."),
                () -> game.homes().visit(player, player.getUniqueId()));
    }

    private ItemStack fish(Catch one) {
        Optional<Species> species = Species.of(one.species());
        List<String> lore = new ArrayList<>();
        lore.add(String.format("<#%06x>%s ryba", one.rarity().colour, one.rarity().label));
        lore.add("<gray>Waga: <white>" + Fish.weight(one.grams() / 1000.0));
        one.mutation().ifPresent(kind -> lore.add(String.format("<gray>Mutacja: <#%06x>%s", kind.colour, kind.label)));
        lore.add("<gray>Zarabia: <#ffc93c>" + Aquarium.shown(Aquarium.rate(one)) + " muszelki na sekundę");
        species.ifPresent(kind -> Quips.of(kind).forEach(row -> lore.add("<#8fa3b8><i>" + row)));
        return icon(
                Version.of(one.mutation()).icon(species.orElse(Species.PLOTKA), false),
                Material.COD,
                String.format("<#%06x><b>%s", one.rarity().colour, Species.label(one.species())),
                lore);
    }
}
