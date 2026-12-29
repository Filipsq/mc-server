package pl.mchosting.server.lowisko;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/** The pirate on his raft: treasure maps for a lot of shells, the collection, and who wears the crown. */
final class PirateWindow extends Window {

    private static final int FIRST = 12;
    private static final int[] BIG = {18, 19, 20, 27, 28, 29, 36, 37, 38};
    private static final int MIDDLE = 28;

    static final String RULE = "Należy się temu, kto ma najwięcej.";
    static final String TIP = "Taniej wyłowisz mapę z butelki na evencie.";

    private static final String MAP = "lowisko/ikona_mapa_skarbu";

    PirateWindow(LowiskoPlugin game, Player player, Journal journal) {
        super(game, player, journal);
    }

    @Override
    String name() {
        return "Pirat";
    }

    @Override
    String under() {
        return "Mapy skarbów i ploteczki";
    }

    static String wears(Fortune.Rich one) {
        return "Nosi ją " + one.name() + ".";
    }

    static String lacks(Optional<Fortune.Rich> holder, long shells) {
        return holder.map(one -> "Ma " + purse(one.shells()) + ", brakuje Ci " + Market.number(shells) + ".")
                .orElseGet(() -> "Brakuje Ci " + Words.lacking(shells) + ".");
    }

    private long price() {
        return Loot.worth(journal, Loot.PRICE);
    }

    private boolean rich() {
        return journal.purse.minus(price()).isPresent();
    }

    @Override
    void paint(WindowArt art) {
        for (int i = 0; i < 9; i++) {
            int place = i - FIRST % 9;
            boolean mine = place >= 0 && place < journal.hoard.maps.size();
            boolean room = place >= 0 && place < Hoard.MAPS;
            art.picture(mine ? "karta_legendarna" : room ? "karta" : "pusta", 35, 7.25 + i * 18);
        }
        art.picture("nisza", 54, 7).picture("opis", 54, 63);
        art.text(WindowArt.Size.M, 58, 68, "Mapa skarbu", WindowArt.WHITE);
        List<String> about = WindowArt.lines(
                WindowArt.Size.S,
                "Prowadzi do skrzyni na wyspie, którą już znasz. W środku muszelki i często skarb.",
                95);
        int[] tops = {69, 78, 87, 96};
        for (int i = 0; i < Math.min(tops.length, about.size()); i++) {
            art.text(WindowArt.Size.S, tops[i], 68, about.get(i), WindowArt.SOFT);
        }
        boolean full = journal.hoard.full();
        art.picture("pol_zloty", 107, 25);
        art.middle(WindowArt.Size.M, 113, 51.5, "Skarby", WindowArt.WHITE);
        art.picture(!full && rich() ? "guzik_zielony" : "guzik_szary", 107, 79);
        if (full) {
            art.middle(WindowArt.Size.M, 113, 124, "Masz 3 mapy", WindowArt.WHITE);
        } else {
            RodWindow.price(art, 124, "Kup", price(), rich());
        }
        art.picture("notatka", 128, 7);
        art.text(WindowArt.Size.M, 133, 13, "Korona Piratów", WindowArt.GOLD);
        Optional<Fortune.Rich> holder = game.crown().holder();
        boolean own =
                holder.filter(one -> one.id().equals(player.getUniqueId())).isPresent();
        art.text(
                WindowArt.Size.S,
                146,
                13,
                own
                        ? "Jest Twoja! Widać ją nad głową, w hubie też."
                        : holder.map(PirateWindow::wears).orElse("Leży i czeka na kogoś bogatego."),
                WindowArt.WHITE);
        if (!own) {
            art.text(WindowArt.Size.S, 156, 13, lacks(holder, game.crown().missing(player, journal)), WindowArt.GREEN);
        }
        art.text(WindowArt.Size.S, 166, 13, RULE, WindowArt.SOFT);
        art.text(WindowArt.Size.S, 176, 13, TIP, WindowArt.SOFT);
    }

    @Override
    void fill() {
        for (int i = 0; i < Hoard.MAPS; i++) {
            if (i < journal.hoard.maps.size()) {
                Spot spot = journal.hoard.maps.get(i);
                put(
                        FIRST + i,
                        icon(
                                MAP,
                                Material.FILLED_MAP,
                                "<#ffb35c><b>Mapa skarbu",
                                "<gray>Wyspa: <white>" + spot.island().label,
                                "<gray>Leży w Twoim miejscu na mapę."),
                        null);
            }
        }
        for (int slot : BIG) {
            if (slot == MIDDLE || pictures) {
                put(
                        slot,
                        icon(
                                slot == MIDDLE ? "lowisko/duza_mapa_skarbu" : "gui/blank",
                                Material.FILLED_MAP,
                                "<#ffb35c><b>Mapa skarbu",
                                "<gray>Dokąd prowadzi, okaże się po zakupie."),
                        null);
            }
        }
        button(
                46,
                48,
                Material.CHEST,
                "<#ffc93c><b>Twoje skarby",
                List.of("<gray>Zobacz, czego jeszcze brakuje."),
                () -> {
                    sound(Sound.UI_BUTTON_CLICK, 1);
                    new RelicWindow(game, player, journal, this).open();
                });
        button(
                49,
                53,
                Material.EMERALD,
                journal.hoard.full() ? "<gray><b>Masz już trzy mapy" : "<#6beb6b><b>Kup za " + Words.shells(price()),
                List.of(journal.hoard.full() ? "<gray>Najpierw wykop jeden ze skarbów." : "<gray>Arr! Bez zwrotów."),
                this::buy);
    }

    private void buy() {
        if (journal.hoard.full()) {
            sound(Sound.ENTITY_VILLAGER_NO, 0.7f);
            return;
        }
        Shop.Answer answer = Loot.buy(journal, ThreadLocalRandom.current());
        bought(answer, price());
        if (answer == Shop.Answer.DONE) {
            Spot spot = journal.hoard.maps.getLast();
            game.cheers()
                    .say(
                            player,
                            "<#ffb35c><b>Mapa skarbu!",
                            "<white>" + spot.island().label + ". <gray>Weź mapę do ręki i kliknij",
                            80,
                            Cheers.Size.BIG);
        }
    }
}
