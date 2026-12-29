package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;

/** The painter: tabs for what can be painted, the boat as it would look, and all paints beside it. */
final class PaintWindow extends Window {

    /** The paints lie in rows of six, right of the picture. */
    private static final int ROW = 6;

    private static final int FIRST = 12;

    /** Slots of the big picture; it hangs in the middle one. */
    private static final int[] BIG = {9, 10, 11, 18, 19, 20, 27, 28, 29};

    private static final int MIDDLE = 19;

    private final PaintTrial trial;
    private final Window before;

    /** @param before the window to go back to, or null */
    PaintWindow(LowiskoPlugin game, Player player, Journal journal, PaintTrial trial, Window before) {
        super(game, player, journal);
        this.trial = trial;
        this.before = before;
    }

    /** Opens it for the boat the player sails, or for another one of theirs if that one cannot be painted. */
    static void open(LowiskoPlugin game, Player player, Journal journal) {
        Paintwork.canvas(journal, journal.boat)
                .ifPresentOrElse(
                        boat -> new PaintWindow(game, player, journal, PaintTrial.of(journal, boat), null).open(),
                        () -> player.sendMessage(
                                Texts.text("<yellow>Tej łódki nie da się pomalować. Inne kupisz u szkutnika.")));
    }

    @Override
    Window back() {
        return before;
    }

    @Override
    String name() {
        return "Malarz łódek";
    }

    @Override
    String under() {
        return "";
    }

    private int coats() {
        return Math.min(Paintwork.COATS, trial.colours().size());
    }

    @Override
    void paint(WindowArt art) {
        for (int coat = 0; coat < coats(); coat++) {
            double x = 7.25 + coat * 54;
            String word = Paintwork.name(trial.boat(), coat);
            double wide = WindowArt.width(WindowArt.Size.M, word) + 12;
            double left = x + (53.5 - wide) / 2;
            art.picture(coat == trial.coat() ? "polka_szeroka_tak" : "polka_szeroka_nie", 21, x);
            art.picture("kropka", 23, left, trial.colours().get(coat));
            art.text(WindowArt.Size.M, 24, left + 12, word, WindowArt.WHITE);
        }
        art.picture("nisza", 35, 7);
        for (Paint paint : Paint.values()) {
            swatch(art, paint);
        }
        boolean plain = trial.isPlain() && journal.paintwork.on(trial.boat()).equals(trial.coats());
        art.picture(plain ? "pol_szary" : "pol_niebieski", 89, 7);
        art.narrow(WindowArt.Size.M, 95, 33.5, 46, "Ze stoczni", WindowArt.WHITE);
        button(art);
        art.picture("notatka", 128, 7);
        art.text(WindowArt.Size.M, 133, 13, head(trial.paint()), WindowArt.GOLD);
        List<String> notes = notes(journal, trial.paint());
        for (int i = 0; i < notes.size(); i++) {
            art.text(WindowArt.Size.S, 146 + i * 10, 13, notes.get(i), WindowArt.WHITE);
        }
        art.text(WindowArt.Size.S, 166, 13, canvas(trial.boat()), WindowArt.SOFT);
        art.text(WindowArt.Size.S, 176, 13, "Twoje kolory widzą wszyscy na morzu.", WindowArt.SOFT);
    }

    private void swatch(WindowArt art, Paint paint) {
        int top = 35 + paint.ordinal() / ROW * 18;
        double x = 61.25 + paint.ordinal() % ROW * 18;
        boolean chosen = trial.paint().filter(paint::equals).isPresent();
        boolean used = journal.paintwork
                .on(trial.boat())
                .get(trial.coat())
                .filter(paint::equals)
                .isPresent();
        art.picture(chosen ? "wybrana" : "karta", top, x);
        art.picture("farba", top + 2, x + 2.25, paint.colour).picture("polysk", top + 2, x + 2.25);
        if (used) {
            art.picture("w_rece", top + 10, x + 9.5);
        } else if (!Paintwork.has(journal, paint)) {
            art.picture(paint.deed.isPresent() ? "zamek" : "cena", top + 10, x + 9.5);
        }
    }

    private void button(WindowArt art) {
        PaintTrial.Step step = trial.step(journal);
        if (step == PaintTrial.Step.BUY) {
            long price = trial.paint().orElseThrow().price;
            boolean rich = journal.purse.minus(price).isPresent();
            art.picture(rich ? "szeroki_zielony" : "szeroki_szary", 107, 25);
            RodWindow.price(art, 97, "Kup za", price, rich);
            return;
        }
        art.picture(step == PaintTrial.Step.PAINT ? "szeroki_zielony" : "szeroki_szary", 107, 25);
        art.middle(WindowArt.Size.M, 113, 97, word(step), WindowArt.WHITE);
    }

    private static String word(PaintTrial.Step step) {
        return switch (step) {
            case PAINT -> "Pomaluj";
            case BUY -> "Kup";
            case LOCKED -> "Do zdobycia";
            case DONE -> "Gotowe";
        };
    }

    static String head(Optional<Paint> paint) {
        return paint.map(one -> one.label).orElse("Kolor ze stoczni");
    }

    static String canvas(Boat boat) {
        return "Malujesz: " + boat.label + ".";
    }

    /** At most two lines about a paint. */
    static List<String> notes(Journal journal, Optional<Paint> paint) {
        String words = paint.map(one -> Paintwork.has(journal, one)
                        ? "Masz tę farbę na zawsze, na każdą łódkę."
                        : one.deed.map(deed -> deed.words).orElse("Kupujesz raz i malujesz każdą swoją łódkę."))
                .orElse("Kliknij farbę, a zobaczysz ją na łódce.");
        List<String> notes = new ArrayList<>(WindowArt.lines(WindowArt.Size.S, words, 150));
        paint.filter(one -> one.price > journal.purse.shells() && !Paintwork.has(journal, one))
                .ifPresent(one -> notes.add("Brakuje " + Words.lacking(one.price - journal.purse.shells()) + "."));
        return notes;
    }

    @Override
    void fill() {
        for (int coat = 0; coat < coats(); coat++) {
            int number = coat;
            button(
                    coat * 3,
                    coat * 3 + 2,
                    Material.BRUSH,
                    "<#8fe9ff><b>" + Paintwork.name(trial.boat(), coat),
                    List.of("<gray>" + head(trial.coats().get(coat))),
                    () -> {
                        sound(Sound.UI_BUTTON_CLICK, 1);
                        show(trial.turn(journal, number));
                    });
        }
        for (int slot : BIG) {
            if (slot == MIDDLE || pictures) {
                ItemStack item = icon(
                        slot == MIDDLE ? "lowisko/duza_lodz_" + trial.boat().id() : "gui/blank",
                        Material.OAK_BOAT,
                        "<#8fe9ff><b>" + trial.boat().label);
                Vessel.colour(item, trial.colours());
                put(slot, item, null);
            }
        }
        for (Paint paint : Paint.values()) {
            put(FIRST + paint.ordinal() / ROW * 9 + paint.ordinal() % ROW, pot(paint), () -> {
                sound(Sound.ITEM_BRUSH_BRUSHING_GENERIC, 1.2f);
                show(trial.with(paint));
            });
        }
        button(
                36,
                38,
                Material.WATER_BUCKET,
                "<#8fe9ff><b>Kolory ze stoczni",
                List.of("<gray>Zmywa farbę z całej łódki."),
                () -> {
                    sound(Sound.ITEM_BUCKET_EMPTY, 1.3f);
                    journal.paintwork.put(trial.boat(), trial.plain().coats());
                    game.save(player);
                    show(trial.plain());
                });
        PaintTrial.Step step = trial.step(journal);
        button(
                46,
                53,
                Material.EMERALD,
                "<#6beb6b><b>"
                        + (step == PaintTrial.Step.BUY
                                ? "Kup za " + Words.shells(trial.paint().orElseThrow().price)
                                : word(step)),
                List.of(),
                this::press);
    }

    /** Without the pack a paint is a leather coat of that colour. */
    private ItemStack pot(Paint paint) {
        ItemStack item = icon(
                "gui/blank",
                Material.LEATHER_CHESTPLATE,
                String.format("<#%06x><b>%s", paint.colour, paint.label),
                Paintwork.has(journal, paint)
                        ? "<#6beb6b>✔ Masz ją"
                        : "<#ffc93c>" + paint.deed.map(deed -> deed.words).orElse(Words.shells(paint.price)));
        item.editMeta(LeatherArmorMeta.class, meta -> meta.setColor(Color.fromRGB(paint.colour)));
        return item;
    }

    private void show(PaintTrial next) {
        new PaintWindow(game, player, journal, next, before).open();
    }

    private void press() {
        long price = trial.paint().map(paint -> paint.price).orElse(0L);
        Shop.Answer answer = trial.paint(journal);
        if (answer == Shop.Answer.DONE) {
            player.getWorld().playSound(player, Sound.ITEM_BRUSH_BRUSHING_GENERIC, 0.6f, 0.8f);
        }
        bought(answer, price);
    }
}
