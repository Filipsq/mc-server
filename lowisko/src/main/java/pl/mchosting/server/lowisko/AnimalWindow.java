package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** The {@link Companions} of a player and which of them sail along. */
final class AnimalWindow extends ShelfWindow<Animal> {

    private AnimalWindow(LowiskoPlugin game, Player player, Journal journal, Animal chosen) {
        super(game, player, journal, Tab.ZWIERZAKI, chosen, journal.companions.order, Mount.animals(journal.boat));
    }

    static AnimalWindow of(LowiskoPlugin game, Player player, Journal journal) {
        return of(
                game,
                player,
                journal,
                first(journal.companions.order, Mount.animals(journal.boat).size(), Animal.KOTEK));
    }

    static AnimalWindow of(LowiskoPlugin game, Player player, Journal journal, Animal chosen) {
        return new AnimalWindow(game, player, journal, chosen);
    }

    @Override
    ShelfWindow<Animal> with(Animal other) {
        return of(game, player, journal, other);
    }

    /** Those of the islands lie in the first row, those of the sea in the second one. */
    @Override
    Animal at(int place) {
        List<Animal> sea = Animal.ofTheSea();
        if (place < Island.values().length) {
            return Animal.of(Island.values()[place]);
        }
        return place >= ROW && place < ROW + sea.size() ? sea.get(place - ROW) : null;
    }

    @Override
    boolean has(Animal one) {
        return journal.companions.has(one);
    }

    @Override
    String label(Animal one) {
        return one.label;
    }

    @Override
    int colour(Animal one) {
        return one.colour();
    }

    @Override
    String card(Animal one) {
        return one.rare() ? "morze" : "wyspa";
    }

    @Override
    List<Boon> boons(Animal one) {
        return one.boons.stream()
                .map(boon -> new Boon(boon.stat(), boon.value()))
                .toList();
    }

    @Override
    ItemStack picture(Animal one, boolean big, String name, List<String> lore) {
        String look = has(one) ? big ? "duza_" : "mala_" : big ? "duzy_cien_" : "cien_";
        ItemStack item = icon("lowisko/" + look + "zwierz_" + one.id(), Material.BONE, name, lore);
        int count = journal.companions.count(one);
        if (!big && count > 1) {
            item.editMeta(meta -> meta.setMaxStackSize(Companions.MOST));
            item.setAmount(count);
        }
        return item;
    }

    @Override
    String title() {
        return "Twoje zwierzaki: " + count(Animal.values(), this::has) + " z " + Animal.values().length;
    }

    @Override
    void remarks(WindowArt art) {
        art.text(WindowArt.Size.S, 144, 101, "Z wysp", WindowArt.SOFT);
        art.text(WindowArt.Size.S, 162, 119, "Z morza", WindowArt.GOLD);
    }

    @Override
    List<BoatWindow.Line> about() {
        int count = journal.companions.count(chosen);
        String second = !chosen.rare()
                ? "Czasem przychodzi do " + chosen.island.of + "."
                : chosen.island == null
                        ? "Bardzo rzadki. Dryfuje po całym morzu."
                        : "Bardzo rzadki. Dryfuje koło " + chosen.island.of + ".";
        String first = count == 0
                ? "Najedź na niego myszką, a powie, co zje."
                : count == 1 ? "Masz jedno takie zwierzątko." : "Masz takich " + count + ". Drugie możesz wymienić.";
        return List.of(
                new BoatWindow.Line(first, WindowArt.WHITE),
                new BoatWindow.Line(second, chosen.rare() ? WindowArt.GOLD : WindowArt.SOFT));
    }

    @Override
    List<String> lore(Animal one) {
        List<String> lore = new ArrayList<>(does(one));
        int count = journal.companions.count(one);
        lore.add(
                count > 0
                        ? "<gray>Masz: <white>" + count
                        : one.island == null
                                ? "<#ffc93c>Szukaj na całym morzu"
                                : one.rare()
                                        ? "<#ffc93c>Szukaj na morzu koło " + one.island.of
                                        : "<#ffc93c>Szukaj na wyspie: " + one.island.label);
        return lore;
    }

    @Override
    String aboard() {
        return "Płynie";
    }

    @Override
    String take() {
        return "Weź na łódkę";
    }

    @Override
    String side() {
        return "Wymiana";
    }

    @Override
    void onSide() {
        sound(Sound.UI_BUTTON_CLICK, 1);
        game.barters().open(player, journal, this);
    }
}
