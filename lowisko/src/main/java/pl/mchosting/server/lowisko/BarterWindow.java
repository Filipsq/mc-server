package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import pl.mchosting.server.lowisko.Barter.Caught;
import pl.mchosting.server.lowisko.Barter.Tame;
import pl.mchosting.server.lowisko.Barter.Thing;

/**
 * A {@link Barter} as one of the two sees it: on the left what they give, on the right what the other one gives, and in the rows
 * of the own inventory everything they could give.
 */
final class BarterWindow extends Window {

    /** From a slot on my side to the same one on the other side, and the same in pixels. */
    private static final int BESIDE = 5;

    private static final int COLUMN = 18;
    private static final double LEFT = 7.25;

    /** The first slots: of the things, of the shells and of the answers. */
    private static final int THINGS = 9;

    private static final int SHELLS = 27;
    private static final int ANSWERS = 36;

    /** Things in one row of a side. */
    private static final int ROW = 4;

    private static final int[] TOPS = {35, 53};
    private static final int[] BELOWS = {138, 156, 174};

    /** What fits into the rows below. */
    private static final int SHOWN = 27;

    /** Two players sit at it, see {@link Barters}. */
    interface Table {

        Barter barter();

        int now();

        /** Both see what is different. For the one who has clicked nothing is too early afterwards. */
        void paint(BarterWindow clicked);

        /** Something was clicked: both hear it, everybody sees it. */
        void changed(BarterWindow clicked, Sound sound, float pitch);
    }

    private final Table table;
    private final Barter barter;
    private final Barter.Side mine;
    private final Barter.Side theirs;
    private final String partner;
    private final List<Thing> rest;
    private final int now;
    private int page;

    BarterWindow(LowiskoPlugin game, Player player, Journal journal, Table table, Barter.Side mine, String partner) {
        super(game, player, journal);
        this.table = table;
        this.barter = table.barter();
        this.mine = mine;
        this.theirs = barter.other(mine);
        this.partner = partner;
        this.rest = mine.rest();
        this.now = table.now();
    }

    /** The same window as it looks now. */
    BarterWindow next(boolean clicked) {
        BarterWindow next = new BarterWindow(game, player, journal, table, mine, partner);
        next.page = Math.min(page, next.pages() - 1);
        if (clicked) {
            next.follow(this);
        } else {
            next.open();
        }
        return next;
    }

    private int pages() {
        return Math.max(1, Math.ceilDiv(rest.size(), SHOWN));
    }

    @Override
    String name() {
        return "Wymiana";
    }

    @Override
    String under() {
        return "Ty dajesz:";
    }

    /** Both windows of a trade are painted anew by their table. */
    @Override
    String numbers() {
        return "";
    }

    // ---------------------------------------------------------------- what one sees

    @Override
    void paint(WindowArt art) {
        art.text(WindowArt.Size.S, 23, half(BESIDE) + 2, cut(partner, 58) + " daje:", WindowArt.GOLD);
        side(art, mine, 0);
        side(art, theirs, BESIDE);
        Optional<Integer> seconds = barter.seconds(now);
        double middle = half(ROW) + 8.75;
        if (seconds.isPresent()) {
            art.picture("zamiana_zegar", 44, middle - 8.75);
            art.middle(WindowArt.Size.L, 47, middle, String.valueOf(seconds.get()), WindowArt.WHITE);
        } else {
            art.picture("zamiana", 45, middle - 8.25);
        }
        long[] steps = steps(journal.purse.shells());
        for (int i = 0; i < steps.length; i++) {
            boolean can = steps[i] <= journal.purse.shells();
            art.picture("dorzuc_" + (can ? "tak" : "nie"), 89, half(i));
            int colour = can ? WindowArt.WHITE : WindowArt.SOFT;
            String[] words = step(steps[i]).split(" ");
            art.narrow(WindowArt.Size.S, words.length > 1 ? 91 : 95, half(i) + 8.75, 14.5, words[0], colour);
            if (words.length > 1) {
                art.narrow(WindowArt.Size.S, 98, half(i) + 8.75, 14.5, words[1], colour);
            }
        }
        art.picture("odpowiedz_" + (theirs.agreed() ? "tak" : "nie"), 89, half(BESIDE));
        art.middle(
                WindowArt.Size.M,
                95,
                half(BESIDE) + 35.75,
                theirs.agreed() ? "Zgadza się!" : "Wybiera...",
                theirs.agreed() ? WindowArt.WHITE : WindowArt.SOFT);
        button(art);
        art.picture("notatka", 128, 7);
        hint(art);
        for (int i = 0; i < SHOWN; i++) {
            int at = page * SHOWN + i;
            art.picture(at < rest.size() ? card(rest.get(at)) : "nizej_pusta", BELOWS[i / 9], LEFT + i % 9 * COLUMN);
        }
    }

    private static double half(int column) {
        return LEFT + column * COLUMN;
    }

    /** Everything one of the two gives. */
    private void side(WindowArt art, Barter.Side side, int column) {
        List<Thing> things = side.things();
        for (int i = 0; i < Barter.THINGS; i++) {
            String card = i >= things.size()
                    ? "pusta"
                    : side == theirs && barter.fresh(side, i, now) ? "wybrana" : card(things.get(i));
            art.picture(card, TOPS[i / ROW], half(column + i % ROW));
        }
        boolean news = side == theirs && barter.fresh(side, Barter.PAID, now);
        art.picture(news ? "suma_nowa" : "suma", 71, half(column));
        art.right(
                WindowArt.Size.M,
                77,
                half(column) + 67,
                purse(side.shells()),
                side.shells() > 0 ? WindowArt.GOLD : WindowArt.SOFT);
        if (side.agreed()) {
            art.picture("zgoda", 34, half(column) - 2);
        }
    }

    /** What stands behind a thing: how rare it is. */
    private static String card(Thing thing) {
        return switch (thing) {
            case Tame tame -> tame.animal().rare() ? "tlo_morze" : "tlo_wyspa";
            case Caught caught -> "karta_" + caught.fish().rarity().name().toLowerCase(Locale.ROOT);
        };
    }

    private void button(WindowArt art) {
        boolean more = pages() > 1;
        if (more) {
            art.picture("pol_niebieski", 107, 25);
            art.middle(WindowArt.Size.M, 113, 51.5, "Więcej", WindowArt.WHITE);
        }
        String look = mine.agreed() ? "zloty" : ready() ? "zielony" : "szary";
        art.picture((more ? "guzik_" : "szeroki_") + look, 107, more ? 79 : 25);
        art.middle(WindowArt.Size.M, 113, more ? 124 : 97, action(), WindowArt.WHITE);
    }

    private boolean ready() {
        return barter.problem().isEmpty() && !barter.news(theirs, now);
    }

    private String action() {
        return mine.agreed() ? "Cofnij zgodę" : "Zgadzam się";
    }

    /** What the line above the own things says. */
    enum Hint {
        RUNS(WindowArt.GREEN),
        NOTHING(WindowArt.GOLD),
        NEWS(WindowArt.GOLD),
        WAITS(WindowArt.GREEN),
        ASKS(WindowArt.GREEN),
        OPEN(WindowArt.WHITE),
        MY_ROOM(WindowArt.RED),
        THEIR_ROOM(WindowArt.RED),
        MY_MANY(WindowArt.RED),
        THEIR_MANY(WindowArt.RED),
        MY_LIMIT(WindowArt.RED),
        THEIR_LIMIT(WindowArt.RED);

        final int colour;

        Hint(int colour) {
            this.colour = colour;
        }

        /** @param number the seconds or the shells it is about */
        String words(String partner, long number) {
            return switch (this) {
                case RUNS -> "Zgoda! Wymiana za " + number + "...";
                case NOTHING -> "Kliknij, co chcesz dać";
                case NEWS -> "Nowa oferta! Sprawdź ją.";
                case WAITS -> "Czekasz na zgodę: " + cut(partner, 70);
                case ASKS -> cut(partner, 70) + " się zgadza. A Ty?";
                case OPEN -> "Pasuje? Kliknij: Zgadzam się";
                case MY_ROOM -> "Nie masz miejsca na te ryby";
                case THEIR_ROOM -> cut(partner, 50) + ": brak miejsca na ryby";
                case MY_MANY -> "Masz już 99 takich zwierzaków";
                case THEIR_MANY -> cut(partner, 50) + ": ma już 99 takich";
                case MY_LIMIT -> "Dziś dostaniesz najwyżej " + Market.number(number);
                case THEIR_LIMIT -> cut(partner, 50) + ": dziś najwyżej " + Market.number(number);
            };
        }
    }

    /** The one line that says what to do now. */
    private void hint(WindowArt art) {
        Optional<Integer> seconds = barter.seconds(now);
        Optional<Barter.Problem> problem = barter.problem();
        Hint hint;
        if (seconds.isPresent()) {
            hint = Hint.RUNS;
        } else if (problem.isPresent()) {
            hint = hint(problem.get().snag(), problem.get().who() == mine);
        } else if (barter.news(theirs, now)) {
            hint = Hint.NEWS;
        } else {
            hint = mine.agreed() ? Hint.WAITS : theirs.agreed() ? Hint.ASKS : Hint.OPEN;
        }
        long number = seconds.map(Integer::longValue)
                .orElse(problem.map(Barter.Problem::most).orElse(0L));
        art.text(WindowArt.Size.S, 130, 13, hint.words(partner, number), hint.colour);
    }

    private static Hint hint(Barter.Snag snag, boolean me) {
        return switch (snag) {
            case NOTHING -> Hint.NOTHING;
            case ROOM -> me ? Hint.MY_ROOM : Hint.THEIR_ROOM;
            case MANY -> me ? Hint.MY_MANY : Hint.THEIR_MANY;
            case LIMIT -> me ? Hint.MY_LIMIT : Hint.THEIR_LIMIT;
        };
    }

    private static String cut(String name, double width) {
        return WindowArt.cut(WindowArt.Size.S, name, width);
    }

    // ---------------------------------------------------------------- what one can click

    @Override
    void fill() {
        lies(mine, 0);
        lies(theirs, BESIDE);
        sums();
        for (int i = 0; i < SHOWN && page * SHOWN + i < rest.size(); i++) {
            Thing thing = rest.get(page * SHOWN + i);
            put(BELOW + i, picture(thing, mine.spare(thing), "<#6beb6b>Kliknij, żeby to dać"), () -> {
                if (barter.lay(mine, thing, table.now())) {
                    table.changed(this, Sound.ENTITY_ITEM_FRAME_ADD_ITEM, 1.1f);
                } else {
                    sound(Sound.ENTITY_VILLAGER_NO, 1);
                }
            });
        }
        boolean more = pages() > 1;
        if (more) {
            button(
                    46,
                    48,
                    Material.ARROW,
                    "<#8fe9ff><b>Więcej rzeczy",
                    List.of("<gray>Pokaż resztę tego, co masz"),
                    () -> {
                        sound(Sound.UI_BUTTON_CLICK, 1.2f);
                        page = (page + 1) % pages();
                        table.paint(this);
                    });
        }
        button(
                more ? 49 : 46,
                53,
                mine.agreed() ? Material.GOLD_INGOT : ready() ? Material.EMERALD : Material.GRAY_DYE,
                (mine.agreed() ? "<#ffc93c><b>" : ready() ? "<#6beb6b><b>" : "<gray><b>") + action(),
                List.of(
                        "<gray>Wymiana rusza, gdy zgodzą się obie osoby.",
                        "<gray>Każda zmiana cofa zgodę, więc nic Ci nie zniknie."),
                () -> {
                    if (barter.agree(mine, !mine.agreed(), table.now())) {
                        table.changed(this, Sound.BLOCK_NOTE_BLOCK_PLING, mine.agreed() ? 1.5f : 0.7f);
                    } else {
                        sound(Sound.ENTITY_VILLAGER_NO, 1);
                    }
                });
    }

    private void lies(Barter.Side side, int column) {
        List<Thing> things = side.things();
        for (int i = 0; i < things.size(); i++) {
            int place = i;
            int slot = THINGS + i / ROW * 9 + column + i % ROW;
            if (side == theirs) {
                put(slot, picture(things.get(i), 1, null), null);
            } else {
                put(slot, picture(things.get(i), 1, "<#ff9a8a>Kliknij, żeby to zabrać"), () -> {
                    if (barter.take(mine, place, table.now())) {
                        table.changed(this, Sound.ENTITY_ITEM_FRAME_REMOVE_ITEM, 1);
                    }
                });
            }
        }
    }

    private void sums() {
        for (int i = 0; i < ROW; i++) {
            if (pictures || i == 0) {
                put(
                        SHELLS + i,
                        icon(
                                "gui/blank",
                                Material.NAUTILUS_SHELL,
                                "<#ffc93c><b>Dajesz: " + Words.shells(mine.shells()),
                                "<gray>Masz <white>" + Words.shells(journal.purse.shells()),
                                "<gray>Dodasz je guzikami poniżej.",
                                "<gray>Kliknij tu, żeby nic nie dawać."),
                        () -> pay(-mine.shells()));
                put(
                        SHELLS + BESIDE + i,
                        icon(
                                "gui/blank",
                                Material.NAUTILUS_SHELL,
                                "<#ffc93c><b>Dostajesz: " + Words.shells(theirs.shells())),
                        null);
                put(
                        ANSWERS + BESIDE + i,
                        icon(
                                "gui/blank",
                                theirs.agreed() ? Material.LIME_DYE : Material.CLOCK,
                                theirs.agreed() ? "<#6beb6b><b>Zgadza się na wymianę" : "<gray><b>Jeszcze wybiera"),
                        null);
            }
        }
        long[] steps = steps(journal.purse.shells());
        for (int i = 0; i < steps.length; i++) {
            long step = steps[i];
            put(
                    ANSWERS + i,
                    icon(
                            "gui/blank",
                            Material.GOLD_NUGGET,
                            "<#ffc93c><b>" + Words.shells(step),
                            "<#6beb6b>Lewy przycisk: dodaj",
                            "<#ff9a8a>Prawy przycisk: odejmij"),
                    () -> pay(step));
            right(ANSWERS + i, () -> pay(-step));
        }
    }

    private void pay(long more) {
        if (barter.pay(mine, more, table.now())) {
            table.changed(this, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, more > 0 ? 1.4f : 0.9f);
        } else {
            sound(Sound.ENTITY_VILLAGER_NO, 1);
        }
    }

    /**
     * What the four buttons add: a full purse has bigger steps. Nobody may be given more in one day than {@link Allowance#most},
     * so a step of a million would be of no use, and one wrong click would offer everything.
     */
    static long[] steps(long purse) {
        long most = purse < 100_000 ? 10_000 : 100_000;
        return new long[] {most / 1_000, most / 100, most / 10, most};
    }

    /** "100", "10 tys.": a number and, on a second line, the thousands. */
    static String step(long shells) {
        return shells >= 1_000 ? shells / 1_000 + " tys." : String.valueOf(shells);
    }

    /** @param click what a click does, or null */
    private ItemStack picture(Thing thing, int count, String click) {
        List<String> more = new ArrayList<>();
        switch (thing) {
            case Tame tame -> {
                Animal animal = tame.animal();
                animal.boons.forEach(boon -> more.add("<#8df07e>" + boon.stat().line(boon.value())));
                more.add(animal.rare() ? "<#ffc93c>Bardzo rzadki, z morza" : "<gray>Z wyspy: " + animal.island.label);
                int have = journal.companions.count(animal);
                more.add(have == 0 ? "<#8fe9ff>Jeszcze takiego nie masz!" : "<gray>Masz: <white>" + have);
                if (click != null) {
                    more.add(click);
                }
                ItemStack item = icon(
                        "lowisko/mala_zwierz_" + animal.id(),
                        Material.BONE,
                        String.format("<#%06x><b>%s", animal.colour(), animal.label),
                        more);
                if (count > 1) {
                    item.editMeta(meta -> meta.setMaxStackSize(Companions.MOST));
                    item.setAmount(count);
                }
                return item;
            }
            case Caught caught -> {
                if (click != null) {
                    more.add(click);
                }
                // What the other one has caught is no first one and no record for me.
                Catch fish = click == null ? caught.fish().given() : caught.fish();
                return NetWindow.fish(journal, pictures, fish, more.toArray(String[]::new));
            }
        }
    }
}
