package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/** Rods: those one island sells, or all that a player owns. One is chosen on top and shown big below. */
final class RodWindow extends Window {

    private static final int FIRST = 9;

    /** Slots of the big picture; it hangs in the middle one. */
    private static final int[] BIG = {18, 19, 20, 27, 28, 29, 36, 37, 38};

    private static final int MIDDLE = 28;

    private final Island island;
    private final Window before;
    private final List<Rod> rods;
    private final Rod chosen;

    /**
     * @param island whose rods are sold here, or null for the rods the player owns
     * @param before the window to go back to, or null
     */
    RodWindow(LowiskoPlugin game, Player player, Journal journal, Island island, Rod wanted, Window before) {
        super(game, player, journal);
        this.island = island;
        this.before = before;
        List<Rod> all = Arrays.stream(Rod.values())
                .filter(rod -> island == null ? journal.rods.contains(rod) : rod.island == island && sold(rod))
                .toList();
        // Nine fit into the row; of more the best ones.
        this.rods = all.size() > 9 ? all.subList(all.size() - 9, all.size()) : all;
        this.chosen = wanted != null && rods.contains(wanted) ? wanted : first();
    }

    private static boolean sold(Rod rod) {
        return rod.price > 0;
    }

    /** What the player most likely came for: the first one they do not have, or the one in the hand. */
    private Rod first() {
        if (island == null && rods.contains(journal.rod)) {
            return journal.rod;
        }
        return rods.stream()
                .filter(rod -> !journal.rods.contains(rod))
                .findFirst()
                .orElse(rods.getFirst());
    }

    @Override
    Window back() {
        return before;
    }

    @Override
    String name() {
        return island == null ? "Moje wędki" : "Wędkarz";
    }

    @Override
    String under() {
        if (island != null) {
            return island.label;
        }
        int stars = journal.mastery.mastered();
        return stars == 0
                ? "Wybierz wędkę do ręki"
                : (journal.mastery.complete() ? Mastery.TITLE : "Mistrzowskie wędki") + ": " + stars + " z "
                        + Mastery.rods().size();
    }

    @Override
    void paint(WindowArt art) {
        int left = (9 - rods.size()) / 2;
        for (int i = 0; i < 9; i++) {
            boolean here = i >= left && i < left + rods.size();
            double x = 7.25 + i * 18;
            if (here) {
                Rod rod = rods.get(i - left);
                card(art, x, rod == chosen, rod == journal.rod, journal.rods.contains(rod));
            } else {
                art.picture("pusta", 35, x);
            }
        }
        art.picture("nisza", 54, 7).picture("opis", 54, 63);
        art.text(WindowArt.Size.M, 58, 68, chosen.label.replace("Wędka ", ""), chosen.island.colour);
        Rod now = journal.rod;
        trait(art, 69, "Szybkość", chosen.speed, now.speed, 65);
        trait(art, 78, "Szczęście", chosen.luck, now.luck, 60);
        trait(art, 87, "Kontrola", chosen.control, now.control, 45);
        art.text(WindowArt.Size.S, 96, 68, "Udźwig", WindowArt.SOFT);
        art.right(
                WindowArt.Size.S,
                96,
                165,
                chosen.carries >= 100_000 ? "bez końca" : "do " + Market.number(chosen.carries) + " kg",
                chosen.carries > now.carries
                        ? WindowArt.GREEN
                        : chosen.carries < now.carries ? WindowArt.RED : WindowArt.WHITE);
        art.picture(button(), 107, 79);
        if (island != null) {
            boolean better = journal.lure
                    .next()
                    .filter(lure -> journal.purse.minus(lure.price).isPresent())
                    .isPresent();
            art.picture(better ? "pol_zloty" : "pol_niebieski", 107, 25.25);
            art.middle(WindowArt.Size.M, 113, 51.5, "Przynęta", WindowArt.WHITE);
        }
        words(art);
        art.picture("notatka", 128, 7);
        if (trials()) {
            mastery(art);
            return;
        }
        boolean power = chosen.power != Power.BRAK;
        art.text(WindowArt.Size.M, 133, 13, power ? "Moc: " + chosen.power.label : "Zwykła wędka", WindowArt.GOLD);
        String told = power ? chosen.power.words : "Bez mocy, ale ryby i tak biorą.";
        int[] tops = {146, 156, 166};
        List<String> lines = WindowArt.lines(WindowArt.Size.S, told, 150);
        for (int i = 0; i < Math.min(tops.length, lines.size()); i++) {
            art.text(WindowArt.Size.S, tops[i], 13, lines.get(i), WindowArt.WHITE);
        }
        art.text(
                WindowArt.Size.S,
                176,
                13,
                chosen == now ? "Ta wędka jest teraz w ręce." : "Zielone: lepsza. Czerwone: gorsza.",
                WindowArt.SOFT);
        if (lines.size() < tops.length && !journal.rods.contains(chosen)) {
            missing(art, tops[2], chosen.price);
        }
    }

    /** The plate below tells of the power of a rod in the shop, and of the trials of one the player has. */
    private boolean trials() {
        return journal.rods.contains(chosen) && Mastery.counts(chosen);
    }

    private void mastery(WindowArt art) {
        Mastery mastery = journal.mastery;
        boolean done = mastery.mastered(chosen);
        art.text(
                WindowArt.Size.M,
                133,
                13,
                mastery.gilded(chosen)
                        ? "Złota wędka"
                        : done ? "Mistrzowska wędka" : "Zadania, nagroda " + Market.number(Mastery.pays(chosen)),
                WindowArt.GOLD);
        int[] tops = {146, 156, 166};
        List<Mastery.Line> lines = mastery.lines(chosen);
        for (int i = 0; i < tops.length; i++) {
            Mastery.Line line = lines.get(i);
            int colour = line.full() ? WindowArt.GREEN : WindowArt.WHITE;
            art.text(WindowArt.Size.S, tops[i], 13, line.words(), colour);
            art.right(WindowArt.Size.S, tops[i], 163, line.done() + " z " + line.need(), colour);
        }
        art.text(WindowArt.Size.S, 176, 13, hint(), WindowArt.SOFT);
    }

    private String hint() {
        if (!journal.mastery.mastered(chosen)) {
            return Mastery.where(chosen);
        }
        if (journal.mastery.gilded(chosen)) {
            return "Złoto widzą wszyscy. Możesz je zdjąć.";
        }
        return chosen == journal.rod
                ? "Złoto niczego nie ułatwia, tylko błyszczy."
                : "Weź ją do ręki, żeby ją pozłocić.";
    }

    /** The rod in the hand is mastered: the big button is for its gold. */
    private boolean golden() {
        return chosen == journal.rod && journal.mastery.mastered(chosen);
    }

    /** The card behind a thing to choose: bright for the chosen one, green for what the player has, golden for what they use. */
    static void card(WindowArt art, double x, boolean chosen, boolean used, boolean owned) {
        art.picture(chosen ? "wybrana" : used ? "karta_legendarna" : owned ? "karta_niezwykla" : "karta", 35, x);
        if (used || owned) {
            art.picture(used ? "w_rece" : "mam", 45, x + 9.5);
        }
    }

    /** A bar with what the rod can do; green is what it does better than the one in the hand, red what is missing. */
    static void trait(WindowArt art, int top, String label, int value, int now, int most) {
        art.text(WindowArt.Size.S, top, 68, label, WindowArt.SOFT);
        art.picture("tor", top, 107);
        int both = Math.min(value, now) * 40 / most;
        int more = Math.max(value, now) * 40 / most;
        art.bar("pasek", top + 1, 108, both, 0x4FC4F5);
        art.bar("pasek", top + 1, 108 + both, more - both, value > now ? 0x5FE06B : 0x8A3A34);
        art.right(
                WindowArt.Size.S,
                top,
                165,
                value + "%",
                value > now ? WindowArt.GREEN : value < now ? WindowArt.RED : WindowArt.WHITE);
    }

    private String button() {
        if (golden()) {
            boolean rich = journal.mastery.gilded(chosen)
                    || journal.purse.minus(Mastery.price(chosen)).isPresent();
            return !rich ? "guzik_szary" : journal.mastery.gilded(chosen) ? "guzik_niebieski" : "guzik_zielony";
        }
        if (journal.rods.contains(chosen)) {
            return chosen == journal.rod ? "guzik_szary" : "guzik_niebieski";
        }
        return sold(chosen) && journal.purse.minus(chosen.price).isPresent() ? "guzik_zielony" : "guzik_szary";
    }

    private void words(WindowArt art) {
        if (golden()) {
            if (journal.mastery.gilded(chosen)) {
                String word = journal.mastery.shines(chosen) ? "Zdejmij złoto" : "Załóż złoto";
                art.middle(WindowArt.Size.M, 113, 124, word, WindowArt.WHITE);
            } else {
                long gold = Mastery.price(chosen);
                price(art, 124, "Pozłoć", gold, journal.purse.minus(gold).isPresent());
            }
            return;
        }
        if (journal.rods.contains(chosen)) {
            art.middle(WindowArt.Size.M, 113, 124, chosen == journal.rod ? "W ręce" : "Weź do ręki", WindowArt.WHITE);
            return;
        }
        boolean rich = journal.purse.minus(chosen.price).isPresent();
        price(art, 124, "Kup", chosen.price, rich);
    }

    /** "Kup", a shell and the price; red if it is too much. */
    static void price(WindowArt art, double middle, String word, long price, boolean rich) {
        String number = Market.number(price);
        double width = WindowArt.width(WindowArt.Size.M, word) + 16 + WindowArt.width(WindowArt.Size.M, number);
        double x = middle - width / 2;
        art.text(WindowArt.Size.M, 113, x, word, WindowArt.WHITE);
        x += WindowArt.width(WindowArt.Size.M, word) + 3;
        art.picture("muszelka", 110, x);
        art.text(WindowArt.Size.M, 113, x + 13, number, rich ? 0xFFF3B0 : WindowArt.RED);
    }

    @Override
    void fill() {
        int left = (9 - rods.size()) / 2;
        for (int i = 0; i < rods.size(); i++) {
            Rod rod = rods.get(i);
            put(
                    FIRST + left + i,
                    icon(
                            "lowisko/" + gold(rod) + "mala_wedka_" + rod.id(),
                            Material.FISHING_ROD,
                            title(rod),
                            lore(rod)),
                    () -> {
                        sound(Sound.UI_BUTTON_CLICK, 1.2f);
                        new RodWindow(game, player, journal, island, rod, before).open();
                    });
        }
        for (int slot : BIG) {
            if (slot == MIDDLE || pictures) {
                put(
                        slot,
                        icon(
                                slot == MIDDLE ? "lowisko/" + gold(chosen) + "duza_wedka_" + chosen.id() : "gui/blank",
                                Material.FISHING_ROD,
                                title(chosen),
                                lore(chosen)),
                        null);
            }
        }
        if (island != null) {
            button(
                    46,
                    48,
                    Material.BREAD,
                    "<#ffc93c><b>Przynęta",
                    List.of("<gray>Na haczyku: " + journal.lure.coloured(), "<gray>Na lepszą ryby biorą szybciej."),
                    () -> {
                        sound(Sound.UI_BUTTON_CLICK, 1.2f);
                        new LureWindow(game, player, journal, null, this).open();
                    });
        }
        boolean mine = journal.rods.contains(chosen);
        button(
                49,
                53,
                mine ? Material.LIME_DYE : Material.EMERALD,
                golden()
                        ? "<#ffc93c><b>"
                                + (journal.mastery.gilded(chosen)
                                        ? "Złoto na wędce"
                                        : "Pozłoć za " + Words.shells(Mastery.price(chosen)))
                        : mine
                                ? chosen == journal.rod ? "<gray><b>Ta wędka jest w ręce" : "<#8fe9ff><b>Weź do ręki"
                                : "<#6beb6b><b>Kup za " + Words.shells(chosen.price),
                List.of(),
                () -> press(mine));
    }

    private String gold(Rod rod) {
        return journal.mastery.shines(rod) ? "zlota_" : "";
    }

    /** Buys the gold, or takes it off and puts it on again. */
    private void gild() {
        if (journal.mastery.gilded(chosen)) {
            journal.mastery.turn(chosen);
            game.save(player);
            sound(Sound.ITEM_ARMOR_EQUIP_GOLD, 1.2f);
            again();
            return;
        }
        Shop.Answer answer = Mastery.gild(journal, chosen);
        if (answer == Shop.Answer.DONE) {
            game.cheers()
                    .say(
                            player,
                            "<#ffc93c><b>Złota wędka!",
                            Tackle.coloured(chosen) + " <white>błyszczy dla wszystkich",
                            70,
                            Cheers.Size.GOLD);
        }
        bought(answer, Mastery.price(chosen));
    }

    private void press(boolean mine) {
        if (golden()) {
            gild();
            return;
        }
        if (mine) {
            if (chosen != journal.rod) {
                journal.rod = chosen;
                game.save(player);
                sound(Sound.ITEM_ARMOR_EQUIP_LEATHER, 1.2f);
            }
            again();
            return;
        }
        Shop.Answer answer = Shop.buy(journal, chosen);
        if (answer == Shop.Answer.DONE) {
            game.cheers()
                    .say(
                            player,
                            String.format("<#%06x><b>%s", chosen.island.colour, chosen.label),
                            "<white>Nowa wędka!",
                            50,
                            Cheers.Size.BIG);
        }
        bought(answer, chosen.price);
    }

    private void again() {
        new RodWindow(game, player, journal, island, chosen, before).open();
    }

    private String title(Rod rod) {
        return (journal.mastery.mastered(rod) ? Tackle.STAR : "")
                + String.format("<#%06x><b>%s", rod.island.colour, rod.label);
    }

    private List<String> lore(Rod rod) {
        List<String> lore = new ArrayList<>();
        lore.add("<gray>Szybkość <white>" + rod.speed + "%</white>  Szczęście <white>" + rod.luck + "%");
        lore.add("<gray>Kontrola <white>" + rod.control + "%</white>  Udźwig <white>"
                + (rod.carries >= 100_000 ? "bez końca" : Market.number(rod.carries) + " kg"));
        if (rod.power != Power.BRAK) {
            lore.add("<#ffc93c>" + rod.power.label);
            lore.addAll(wrapped("<gray>", rod.power.words));
        }
        lore.add(
                journal.rods.contains(rod)
                        ? rod == journal.rod ? "<#ffc93c>★ W ręce" : "<#6beb6b>✔ Masz ją"
                        : "<#ffc93c>" + Words.shells(rod.price));
        return lore;
    }
}
