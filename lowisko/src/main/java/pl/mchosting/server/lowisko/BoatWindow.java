package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/** The shipwright: boats, and on a second page what can be fitted to them. */
final class BoatWindow extends Window {

    private static final int FIRST = 9;
    private static final int[] BIG = {18, 19, 20, 27, 28, 29, 36, 37, 38};
    private static final int MIDDLE = 28;

    /** The fastest boat with the best engine, for the length of the bar. */
    private static final double FASTEST = 15;

    private static final Material[] TOOLS = {
        Material.PRISMARINE_SHARD, Material.BARREL, Material.LANTERN, Material.HEART_OF_THE_SEA, Material.LEAD
    };

    /** Either a boat or an upgrade is chosen. */
    private final Boat boat;

    private final Upgrade upgrade;

    /** Those one can buy, and those the player was given. */
    private final List<Boat> fleet;

    private BoatWindow(LowiskoPlugin game, Player player, Journal journal, Boat boat, Upgrade upgrade) {
        super(game, player, journal);
        this.boat = boat;
        this.upgrade = upgrade;
        this.fleet = Arrays.stream(Boat.values())
                .filter(one -> boat == null || one.kind == boat.kind)
                .filter(one -> one.price > 0 || journal.boats.contains(one))
                .toList();
    }

    static BoatWindow boats(LowiskoPlugin game, Player player, Journal journal) {
        Boat next = Arrays.stream(Boat.values())
                .filter(boat -> boat.price > 0 && !journal.boats.contains(boat))
                .findFirst()
                .orElse(journal.boat);
        return new BoatWindow(game, player, journal, next, null);
    }

    private BoatWindow with(Boat other) {
        return new BoatWindow(game, player, journal, other, null);
    }

    private BoatWindow with(Upgrade other) {
        return new BoatWindow(game, player, journal, null, other);
    }

    @Override
    String name() {
        return "Szkutnik";
    }

    @Override
    String under() {
        return boat != null ? "Łódki na każde morze" : "Ulepszenia łódki";
    }

    @Override
    void paint(WindowArt art) {
        int count = boat != null ? fleet.size() : Upgrade.values().length;
        int left = (9 - count) / 2;
        for (int i = 0; i < 9; i++) {
            int place = i - left;
            boolean here = place >= 0 && place < count;
            double x = 7.25 + i * 18;
            boolean chosen = here && (boat != null ? fleet.get(place) == boat : Upgrade.values()[place] == upgrade);
            if (!here) {
                art.picture("pusta", 35, x);
            } else if (boat != null) {
                Boat one = fleet.get(place);
                RodWindow.card(art, x, chosen, one == journal.boat, journal.boats.contains(one));
            } else {
                Upgrade one = Upgrade.values()[place];
                RodWindow.card(art, x, chosen, false, journal.level(one) == one.most());
            }
        }
        art.picture("nisza", 54, 7).picture("opis", 54, 63).picture("pol_niebieski", 107, 25);
        art.middle(WindowArt.Size.M, 113, 51.5, boat != null ? "Dodatki" : "Łódki", WindowArt.WHITE);
        art.picture("notatka", 128, 7);
        if (boat != null) {
            boat(art);
        } else {
            upgrade(art);
        }
    }

    private void boat(WindowArt art) {
        art.text(WindowArt.Size.M, 58, 68, boat.label, WindowArt.WHITE);
        art.text(WindowArt.Size.S, 69, 68, "Prędkość", WindowArt.SOFT);
        art.picture("tor", 69, 107);
        int now = (int) Math.round(journal.boat.speed * 40 / FASTEST);
        int own = (int) Math.round(boat.speed * 40 / FASTEST);
        art.bar("pasek", 70, 108, Math.min(now, own), 0x4FC4F5);
        art.bar("pasek", 70, 108 + Math.min(now, own), Math.abs(own - now), own > now ? 0x5FE06B : 0x8A3A34);
        art.text(WindowArt.Size.S, 78, 68, "Załoga", WindowArt.SOFT);
        art.picture("osoba", 77, 107);
        art.text(WindowArt.Size.S, 78, 118, String.valueOf(boat.seats), WindowArt.WHITE);
        String hold = Words.fish(journal.hold(boat));
        art.right(
                WindowArt.Size.S,
                78,
                165,
                hold,
                journal.hold(boat) > journal.hold(journal.boat) ? WindowArt.GREEN : WindowArt.WHITE);
        art.picture("rybka", 77, 154 - WindowArt.width(WindowArt.Size.S, hold));
        for (Water water : Water.values()) {
            String sign = "woda_" + water.name().toLowerCase(Locale.ROOT) + (boat.sails(water) ? "_tak" : "_nie");
            art.picture(sign, 89, 68 + water.ordinal() * 24);
        }
        boolean mine = journal.boats.contains(boat);
        boolean rich = journal.purse.minus(boat.price).isPresent();
        art.picture(
                mine
                        ? boat == journal.boat ? "guzik_szary" : "guzik_niebieski"
                        : rich ? "guzik_zielony" : "guzik_szary",
                107,
                79);
        if (mine) {
            art.middle(WindowArt.Size.M, 113, 124, boat == journal.boat ? "Pływasz nią" : "Wybierz", WindowArt.WHITE);
        } else {
            RodWindow.price(art, 124, "Kup", boat.price, rich);
        }
        art.text(WindowArt.Size.M, 133, 13, "Dokąd dopłynie?", WindowArt.GOLD);
        List<String> where = new ArrayList<>();
        for (Island island : Island.values()) {
            if (boat.sails(island.water)) {
                where.add(island.label);
            }
        }
        List<String> lines = WindowArt.lines(WindowArt.Size.S, String.join(", ", where) + ".", 150);
        int[] tops = {146, 156, 166, 176};
        for (int i = 0; i < Math.min(tops.length, lines.size()); i++) {
            art.text(WindowArt.Size.S, tops[i], 13, lines.get(i), WindowArt.WHITE);
        }
    }

    private void upgrade(WindowArt art) {
        int level = journal.level(upgrade);
        art.text(WindowArt.Size.M, 58, 68, upgrade.label, WindowArt.WHITE);
        art.text(WindowArt.Size.S, 69, 68, "Poziom " + level + " z " + upgrade.most(), WindowArt.SOFT);
        for (int i = 0; i < upgrade.most(); i++) {
            art.picture(i < level ? "stopien_tak" : "stopien_nie", 79, 68 + i * 19.5);
        }
        boolean full = level == upgrade.most();
        if (upgrade == Upgrade.LADOWNIA) {
            int now = journal.boat.holds(level);
            art.text(WindowArt.Size.S, 96, 68, "Ryby w łódce", WindowArt.SOFT);
            art.right(
                    WindowArt.Size.S,
                    96,
                    165,
                    full ? String.valueOf(now) : now + ", potem " + journal.boat.holds(level + 1),
                    full ? WindowArt.GOLD : WindowArt.GREEN);
        }
        boolean rich = !full && journal.purse.minus(upgrade.price(level + 1)).isPresent();
        art.picture(rich ? "guzik_zielony" : "guzik_szary", 107, 79);
        if (full) {
            art.middle(WindowArt.Size.M, 113, 124, "Komplet", WindowArt.WHITE);
        } else {
            RodWindow.price(art, 124, "Kup", upgrade.price(level + 1), rich);
        }
        art.text(WindowArt.Size.M, 133, 13, "Co daje?", WindowArt.GOLD);
        List<String> lines = WindowArt.lines(WindowArt.Size.S, upgrade.words, 150);
        int[] tops = {146, 156};
        for (int i = 0; i < Math.min(tops.length, lines.size()); i++) {
            art.text(WindowArt.Size.S, tops[i], 13, lines.get(i), WindowArt.WHITE);
        }
        String step = upgrade.step(full ? level : level + 1);
        if (!step.isEmpty()) {
            art.text(WindowArt.Size.S, 166, 13, (full ? "Masz: " : "Następna: ") + step + ".", WindowArt.GREEN);
        }
        art.text(WindowArt.Size.S, 176, 13, "Zostaje, gdy zmienisz łódkę.", WindowArt.SOFT);
    }

    @Override
    void fill() {
        int count = boat != null ? fleet.size() : Upgrade.values().length;
        int left = (9 - count) / 2;
        for (int i = 0; i < count; i++) {
            if (boat != null) {
                Boat one = fleet.get(i);
                put(
                        FIRST + left + i,
                        icon("lowisko/mala_lodz_" + one.id(), Material.OAK_BOAT, "<#8fe9ff><b>" + one.label, lore(one)),
                        () -> {
                            sound(Sound.UI_BUTTON_CLICK, 1.2f);
                            with(one).open();
                        });
            } else {
                Upgrade one = Upgrade.values()[i];
                put(
                        FIRST + left + i,
                        icon("lowisko/dodatek_" + one.id(), TOOLS[i], "<#8fe9ff><b>" + one.label, lore(one)),
                        () -> {
                            sound(Sound.UI_BUTTON_CLICK, 1.2f);
                            with(one).open();
                        });
            }
        }
        String big = boat != null ? "lowisko/duza_lodz_" + boat.id() : "lowisko/duzy_dodatek_" + upgrade.id();
        for (int slot : BIG) {
            if (slot == MIDDLE || pictures) {
                put(
                        slot,
                        icon(
                                slot == MIDDLE ? big : "gui/blank",
                                boat != null ? Material.OAK_BOAT : TOOLS[upgrade.ordinal()],
                                "<#8fe9ff><b>" + (boat != null ? boat.label : upgrade.label),
                                boat != null ? lore(boat) : lore(upgrade)),
                        null);
            }
        }
        button(
                46,
                48,
                Material.CHEST,
                boat != null ? "<#8fe9ff><b>Ulepszenia łódki" : "<#8fe9ff><b>Łódki",
                List.of(),
                () -> {
                    sound(Sound.UI_BUTTON_CLICK, 1);
                    (boat != null ? with(Upgrade.NAPED) : boats(game, player, journal)).open();
                });
        button(49, 53, Material.EMERALD, "<#6beb6b><b>" + action(), List.of(), this::press);
    }

    private String action() {
        if (upgrade != null) {
            int level = journal.level(upgrade);
            return level == upgrade.most()
                    ? "Najwyższy poziom"
                    : "Poziom " + (level + 1) + " za " + Words.shells(upgrade.price(level + 1));
        }
        return journal.boats.contains(boat)
                ? boat == journal.boat ? "Tą łódką teraz pływasz" : "Pływaj tą łódką"
                : "Kup za " + Words.shells(boat.price);
    }

    private void press() {
        if (upgrade != null) {
            int next = journal.level(upgrade) + 1;
            long price = next > upgrade.most() ? 0 : upgrade.price(next);
            bought(Shop.buy(journal, upgrade), price);
            return;
        }
        if (journal.boats.contains(boat)) {
            if (boat != journal.boat) {
                journal.boat = boat;
                game.save(player);
                sound(Sound.ENTITY_BOAT_PADDLE_WATER, 1);
            }
            with(boat).open();
            return;
        }
        Shop.Answer answer = Shop.buy(journal, boat);
        if (answer == Shop.Answer.DONE) {
            game.cheers()
                    .say(
                            player,
                            "<#8fe9ff><b>" + boat.label,
                            "<white>Nowa łódka czeka przy pomoście!",
                            60,
                            Cheers.Size.BIG);
        }
        bought(answer, boat.price);
    }

    private List<String> lore(Boat one) {
        List<String> lore = new ArrayList<>();
        List<String> waters = new ArrayList<>();
        for (Water water : Water.values()) {
            if (one.sails(water)) {
                waters.add(water.label);
            }
        }
        lore.add("<gray>Pływa po: <white>" + String.join(", ", waters));
        lore.add("<gray>Załoga: <white>" + one.seats + "<gray>, ładownia: <white>" + Words.fish(journal.hold(one)));
        lore.add(
                journal.boats.contains(one)
                        ? one == journal.boat ? "<#ffc93c>★ Pływasz nią" : "<#6beb6b>✔ Masz ją"
                        : "<#ffc93c>" + Words.shells(one.price));
        return lore;
    }

    private List<String> lore(Upgrade one) {
        int level = journal.level(one);
        return List.of(
                "<gray>" + one.words,
                "<gray>Poziom <white>" + level + " z " + one.most(),
                level == one.most() ? "<#6beb6b>✔ Komplet" : "<#ffc93c>" + Words.shells(one.price(level + 1)));
    }
}
