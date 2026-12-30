package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/** The races: one track with its medals and the own best time, the way to the start, and the fastest three of the server. */
final class RaceWindow extends Window {

    /** The first of the tabs, one for every track, and the button of the ghost at the end of that row. */
    private static final int FIRST = 9;

    private static final int GHOST = 17;

    private static final int[] BIG = {18, 19, 20, 27, 28, 29, 36, 37, 38};
    private static final int MIDDLE = 28;

    /** The heights of the three lines of the medals, and of those with the fastest players. */
    private static final int[] LINES = {78, 87, 96};

    private static final int[] PLACES = {146, 156, 166};

    private static final int NONE = 0x5D7C90;

    /** So wide may a name in the table be. */
    static final double NAME = 103;

    private final Track track;
    private final Optional<RaceLock> lock;

    RaceWindow(LowiskoPlugin game, Player player, Journal journal, Track track) {
        super(game, player, journal);
        this.track = track;
        this.lock = RaceLock.of(journal, track);
    }

    @Override
    String name() {
        return "Wyścigi";
    }

    @Override
    String under() {
        return track.island.label;
    }

    @Override
    void paint(WindowArt art) {
        for (Track one : Track.values()) {
            double x = 7.25 + one.ordinal() * 18;
            art.picture(one == track ? "wybrana" : "karta", 35, x);
            art.picture("strona_znak_" + AlbumWindow.sign(Page.of(one.island)), 37, x + 1.75);
            gem(art, 41, x + 12, journal.races.medal(one));
            if (RaceLock.of(journal, one).isPresent()) {
                art.picture("zamek", 45, x + 9.5);
            }
        }
        double ghost = 7.25 + (GHOST - FIRST) * 18;
        art.picture(journal.races.ghosts ? "karta_rzadka" : "karta", 35, ghost);
        art.right(
                WindowArt.Size.S,
                41,
                149,
                journal.races.ghosts ? "Duch płynie" : "Duch śpi",
                journal.races.ghosts ? WindowArt.GREEN : WindowArt.SOFT);
        art.picture("nisza", 54, 7).picture("opis", 54, 63);
        if (!journal.boats.contains(Boat.SCIGACZ)) {
            art.middle(WindowArt.Size.S, 96, 34, "Nagroda", WindowArt.GOLD);
        }
        art.text(WindowArt.Size.M, 58, 68, track.label, WindowArt.WHITE);
        art.text(WindowArt.Size.S, 69, 68, best(), lock.isEmpty() ? WindowArt.GREEN : WindowArt.RED);
        for (RaceMedal medal : RaceMedal.values()) {
            int top = LINES[RaceMedal.values().length - 1 - medal.ordinal()];
            boolean has = has(medal);
            int colour = has ? medal.colour : NONE;
            art.picture("klejnot", top, 68, colour);
            art.text(
                    WindowArt.Size.S, top, 77, RaceRun.clock(medal.limit(track)), has ? medal.colour : WindowArt.WHITE);
            art.right(
                    WindowArt.Size.S,
                    top,
                    164,
                    has ? "zdobyty" : "+" + purse(journal.races.due(track, medal)),
                    has ? WindowArt.GREEN : WindowArt.GOLD);
        }
        art.picture("pol_zloty", 107, 25);
        art.narrow(WindowArt.Size.M, 113, 51.5, 47, "Najszybsi", WindowArt.WHITE);
        art.picture(lock.isEmpty() ? "guzik_zielony" : "guzik_szary", 107, 79);
        art.middle(WindowArt.Size.M, 113, 124, lock.isEmpty() ? "Na start!" : "Zamknięte", WindowArt.WHITE);
        art.picture("notatka", 128, 7);
        art.text(WindowArt.Size.M, 133, 13, "Najszybsi na serwerze", WindowArt.GOLD);
        List<RaceRecords.Entry> table = game.races().records().of(track);
        for (int i = 0; i < PLACES.length; i++) {
            if (i < table.size()) {
                line(art, PLACES[i], i + 1, table.get(i), player);
            }
        }
        if (table.isEmpty()) {
            art.text(WindowArt.Size.S, PLACES[0], 13, "Tu jeszcze nikt nie dopłynął do mety.", WindowArt.WHITE);
        }
        art.text(WindowArt.Size.S, 176, 13, golds(journal), WindowArt.SOFT);
    }

    /** One of the fastest players with the place and the time. */
    static void line(WindowArt art, int top, int place, RaceRecords.Entry entry, Player reader) {
        int colour = entry.id().equals(reader.getUniqueId())
                ? WindowArt.GREEN
                : place <= RaceMedal.values().length
                        ? RaceMedal.values()[RaceMedal.values().length - place].colour
                        : WindowArt.WHITE;
        art.text(WindowArt.Size.S, top, 13, place + ".", colour);
        art.text(WindowArt.Size.S, top, 27, whole(entry.name()), colour);
        art.right(WindowArt.Size.S, top, 163, RaceRun.clock(entry.time()), colour);
    }

    /** A name that ends before the time begins; only one of many wide letters loses its end. */
    static String whole(String name) {
        String shown = name;
        for (int length = name.length() - 1; WindowArt.width(WindowArt.Size.S, shown) > NAME; length--) {
            shown = name.substring(0, length) + "...";
        }
        return shown;
    }

    private static void gem(WindowArt art, int top, double x, Optional<RaceMedal> medal) {
        medal.ifPresent(one -> art.picture("klejnot", top, x, one.colour));
    }

    private boolean has(RaceMedal medal) {
        return journal.races
                .medal(track)
                .filter(own -> own.compareTo(medal) >= 0)
                .isPresent();
    }

    private String best() {
        return lock.map(why -> why.line(track))
                .orElseGet(() -> journal.races
                        .best(track)
                        .map(best -> "Twój rekord: " + RaceRun.clock(best.time()))
                        .orElse("Płyń między bojami!"));
    }

    static String golds(Journal journal) {
        return journal.boats.contains(Boat.SCIGACZ)
                ? "Masz wszystkie złote medale i " + Boat.SCIGACZ.label + "!"
                : "Złote medale: " + journal.races.golds() + " z " + Track.values().length + ". Za wszystkie: "
                        + Boat.SCIGACZ.label;
    }

    @Override
    void fill() {
        for (Track one : Track.values()) {
            List<String> lore = new ArrayList<>();
            lore.add("<gray>" + one.island.label);
            journal.races
                    .best(one)
                    .ifPresent(best -> lore.add("<gray>Twój rekord: <white>" + RaceRun.clock(best.time())));
            lore.add(journal.races
                    .medal(one)
                    .map(medal -> String.format("<#%06x>● %s", medal.colour, medal.label))
                    .orElse("<gray>Jeszcze bez medalu"));
            RaceLock.of(journal, one).ifPresent(why -> lore.addAll(wrapped("<white>", why.words(one))));
            put(
                    FIRST + one.ordinal(),
                    icon("gui/blank", Material.OAK_BOAT, "<#ffc93c><b>" + one.label, lore),
                    () -> turn(one));
        }
        put(
                GHOST,
                icon(
                        "lowisko/lodka_" + Races.BOAT.id(),
                        Material.PHANTOM_MEMBRANE,
                        "<#a9e4ff><b>Duch: " + (journal.races.ghosts ? "<#6beb6b>płynie" : "<gray>śpi"),
                        "<white>Blada łódka powtarza Twój najlepszy przejazd.",
                        "<white>Widzisz ją tylko Ty.",
                        "<yellow>Kliknij: " + (journal.races.ghosts ? "wyłącz" : "włącz")),
                () -> {
                    journal.races.ghosts = !journal.races.ghosts;
                    turn(track);
                });
        for (int slot : BIG) {
            if (slot == MIDDLE || pictures) {
                put(
                        slot,
                        icon(
                                slot == MIDDLE ? "lowisko/duza_lodz_" + Boat.SCIGACZ.id() : "gui/blank",
                                Material.OAK_BOAT,
                                "<#ffc93c><b>" + Boat.SCIGACZ.label,
                                "<white>Nagroda za pięć złotych medali."),
                        null);
            }
        }
        List<String> medals = new ArrayList<>();
        for (int i = RaceMedal.values().length - 1; i >= 0; i--) {
            RaceMedal medal = RaceMedal.values()[i];
            medals.add(String.format(
                    "<#%06x>%s</#%06x><white>: %s  <#ffc93c>%s",
                    medal.colour,
                    medal.label,
                    medal.colour,
                    RaceRun.clock(medal.limit(track)),
                    has(medal) ? "<#6beb6b>✔" : "+" + Words.shells(journal.races.due(track, medal))));
        }
        if (!has(RaceMedal.ZLOTO)) {
            medals.add("<gray>Lepszy medal płaci od razu także za słabsze.");
        }
        for (int row = 2; row <= 4; row++) {
            for (int slot = row * 9 + 3; slot <= row * 9 + 8; slot++) {
                if (pictures || slot == 31) {
                    put(slot, icon("gui/blank", Material.CLOCK, "<white><b>" + track.label, medals), null);
                }
            }
        }
        button(
                46,
                48,
                Material.WRITABLE_BOOK,
                "<#ffc93c><b>Najszybsi na serwerze",
                List.of("<gray>Dziesięć najszybszych osób na tej trasie."),
                () -> {
                    sound(Sound.ITEM_BOOK_PAGE_TURN, 1.1f);
                    new RaceTableWindow(game, player, journal, track).open();
                });
        List<String> start = new ArrayList<>();
        if (lock.isEmpty()) {
            start.add("<white>Płyniesz pożyczoną łódką: <#ffd36b>" + Races.BOAT.label);
            start.add("<white>Twoja łódka i ryby poczekają.");
            start.add("<yellow>Shift<white>: koniec wyścigu, kiedy chcesz");
            if (journal.races.daily(Races.today())) {
                start.add("<gray>Pierwszy wyścig dnia: <#ffc93c>+" + Words.shells(RaceLog.daily(track)));
            }
        } else {
            start.addAll(wrapped("<white>", lock.get().words(track)));
            if (lock.get() == RaceLock.BEFORE) {
                start.add("<gray>Medal nie jest potrzebny.");
            }
        }
        button(
                49,
                53,
                Material.EMERALD,
                lock.isEmpty() ? "<#6beb6b><b>Na start!" : "<gray><b>Jeszcze zamknięte",
                start,
                () -> game.races().enter(player, track));
    }

    private void turn(Track to) {
        sound(Sound.UI_BUTTON_CLICK, 1);
        new RaceWindow(game, player, journal, to).follow(this);
    }
}
