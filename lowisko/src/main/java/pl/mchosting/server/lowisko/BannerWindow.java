package pl.mchosting.server.lowisko;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;

/**
 * Where a {@link Banner} is made: colours on the right, signs in the rows below and the flag itself, big. Nothing changes for the
 * crew before the green button is clicked.
 */
final class BannerWindow extends Window {

    /** The slots of the flag, five in a row, and the one in the middle of them. */
    private static final int[] BIG = {9, 10, 11, 12, 13, 18, 19, 20, 21, 22, 27, 28, 29, 30, 31, 36, 37, 38, 39, 40};

    private static final int MIDDLE = 20;

    /** The first slot of the colours and how many of them stand in a row. */
    private static final int FIRST = 14;

    private static final int ROW = 4;

    /** The slots and the words of the two tabs. */
    private static final int TABS = 5;

    private static final int WIDE = 2;

    static final String[] PARTS = {"Tło", "Pas"};

    private static final int[] BELOWS = {138, 156, 174};

    /** What the picture of a sign is coloured with: open, and still locked. */
    private static final int OPEN = 0xFFFFFF;

    private static final int LOCKED = 0x4D6B80;

    private final Crew crew;
    private final Banner now;

    /** The colours are for the band and not for the cloth. */
    private final boolean band;

    BannerWindow(LowiskoPlugin game, Player player, Journal journal, Crew crew, Banner now, boolean band) {
        super(game, player, journal);
        this.crew = crew;
        this.now = now;
        this.band = band;
    }

    private void show(Banner next, boolean onBand) {
        new BannerWindow(game, player, journal, crew, next, onBand).follow(this);
    }

    @Override
    Window back() {
        return CrewWindow.of(game, player, journal);
    }

    @Override
    String name() {
        return "Flaga załogi";
    }

    @Override
    String under() {
        return crew.name();
    }

    private int signs() {
        return Emblem.open(crew.perks());
    }

    @Override
    void paint(WindowArt art) {
        for (int i = 0; i < PARTS.length; i++) {
            double x = 7.25 + (TABS + i * WIDE) * 18;
            double left = x + (35.5 - WindowArt.width(WindowArt.Size.M, PARTS[i]) - 11.5) / 2;
            art.picture(band == (i == 1) ? "polka_tak" : "polka_nie", 21, x);
            art.picture("kropka", 23, left, (i == 0 ? now.cloth() : now.band()).colour);
            art.text(WindowArt.Size.M, 24, left + 11.5, PARTS[i], WindowArt.WHITE);
        }
        art.picture("nisza_flagi", 35, 7);
        for (Dye dye : Dye.values()) {
            int top = 35 + dye.ordinal() / ROW * 18;
            double x = 97.25 + dye.ordinal() % ROW * 18;
            art.picture(dye == (band ? now.band() : now.cloth()) ? "wybrana" : "karta", top, x);
            art.picture("farba", top + 2, x + 2.25, dye.colour).picture("polysk", top + 2, x + 2.25);
        }
        buttons().forEach(button -> button.paint(art));
        art.picture("notatka", 128, 7);
        art.text(WindowArt.Size.S, 130, 13, "Znak: " + now.emblem().label, WindowArt.GOLD);
        art.right(WindowArt.Size.S, 130, 163, "Masz " + signs() + " z " + Emblem.values().length, WindowArt.SOFT);
        for (Emblem emblem : Emblem.values()) {
            int top = BELOWS[emblem.ordinal() / 9];
            double x = 7.25 + emblem.ordinal() % 9 * 18;
            boolean open = emblem.open(signs());
            art.picture(emblem == now.emblem() ? "nizej_wybrana" : open ? "nizej_karta" : "nizej_pusta", top, x);
            if (!open) {
                art.picture("zamek", top + 9, x + 9.5);
            }
        }
    }

    List<Button> buttons() {
        return List.of(
                new Button(Button.Place.LEFT, Button.Look.NIEBIESKI, "Losuj", List.of("Losowe kolory i znak."), () -> {
                    sound(Sound.UI_BUTTON_CLICK, 1.2f);
                    show(Banner.any(signs(), ThreadLocalRandom.current()), band);
                }),
                fly());
    }

    private Button fly() {
        UUID me = player.getUniqueId();
        List<String> why = !crew.may(me, Duty.FLAGA)
                ? List.of("Flagę zmienia Kapitan albo ktoś,", "komu na to pozwala.")
                : now.equals(crew.banner())
                        ? List.of("Ta flaga już wisi.")
                        : !now.clear()
                                ? List.of("Tło i pas mają ten sam kolor.")
                                : !crew.open(now) ? List.of("Tego znaku jeszcze nie macie.") : null;
        String words = "Wywieś flagę";
        return why != null
                ? Button.closed(Button.Place.RIGHT, words, why)
                : new Button(
                        Button.Place.RIGHT,
                        Button.Look.ZIELONY,
                        words,
                        List.of("Zawiśnie na łódkach", "wszystkich osób z załogi."),
                        () -> {
                            boolean flies = game.crews().flies(player, now);
                            sound(flies ? Sound.ENTITY_ENDER_DRAGON_FLAP : Sound.ENTITY_VILLAGER_NO, flies ? 1.4f : 1);
                            show(now, band);
                        });
    }

    @Override
    void fill() {
        for (int i = 0; i < PARTS.length; i++) {
            boolean second = i == 1;
            int first = TABS + i * WIDE;
            button(
                    first,
                    first + WIDE - 1,
                    Material.BRUSH,
                    "<#8fe9ff><b>" + PARTS[i],
                    List.of("<gray>" + (second ? now.band() : now.cloth()).label),
                    () -> {
                        sound(Sound.UI_BUTTON_CLICK, 1);
                        show(now, second);
                    });
        }
        ItemStack flag = flag(
                "wielka_flaga",
                new Dress.Flag(now, crew.perks().golden()),
                Texts.item("<#ffd36b><b><name>", Placeholder.unparsed("name", crew.name())),
                List.of());
        for (int slot : BIG) {
            if (slot == MIDDLE || pictures) {
                put(slot, slot == MIDDLE ? flag : blank(flag), null);
            }
        }
        for (Dye dye : Dye.values()) {
            put(FIRST + dye.ordinal() / ROW * 9 + dye.ordinal() % ROW, pot(dye), () -> {
                sound(Sound.ITEM_BRUSH_BRUSHING_GENERIC, 1.2f);
                show(
                        band ? new Banner(now.cloth(), dye, now.emblem()) : new Banner(dye, now.band(), now.emblem()),
                        band);
            });
        }
        for (Emblem emblem : Emblem.values()) {
            boolean open = emblem.open(signs());
            put(BELOW + emblem.ordinal(), sign(emblem, open), () -> {
                sound(open ? Sound.UI_BUTTON_CLICK : Sound.ENTITY_VILLAGER_NO, open ? 1.2f : 1);
                if (open) {
                    show(new Banner(now.cloth(), now.band(), emblem), band);
                }
            });
        }
        buttons().forEach(button -> button.put(this));
    }

    private ItemStack sign(Emblem emblem, boolean open) {
        ItemStack item = icon(
                "lowisko/znak_flagi_" + emblem.id(),
                Material.PAPER,
                (open ? "<#8fe9ff><b>" : "<gray><b>") + emblem.label,
                open ? List.of() : List.of("<#ffc93c>Da go ulepszenie Bandera, stopień " + emblem.step() + "."));
        Vessel.colour(item, List.of(open ? OPEN : LOCKED));
        return item;
    }

    /** Without the pack a colour is a leather coat. */
    private ItemStack pot(Dye dye) {
        ItemStack item = icon(
                "gui/blank",
                Material.LEATHER_CHESTPLATE,
                String.format("<#%06x><b>%s", dye.colour, dye.label),
                "<gray>" + PARTS[band ? 1 : 0] + " flagi");
        item.editMeta(LeatherArmorMeta.class, meta -> meta.setColor(Color.fromRGB(dye.colour)));
        return item;
    }
}
