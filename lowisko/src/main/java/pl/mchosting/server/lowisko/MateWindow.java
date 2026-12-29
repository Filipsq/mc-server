package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/** Somebody of the own {@link Crew}, or the player themselves: what they have done for it, and what can be done with them. */
final class MateWindow extends CrewTab {

    private static final String SURE = "Na pewno?";

    private final UUID who;
    private final Crew.Member mate;

    /** The button that was clicked once and asks whether it was meant so; null for none. */
    private final Button.Place asks;

    /** Why the player cannot leap onto their boat, in words for them; empty if they can. */
    private final Optional<String> stays;

    MateWindow(
            LowiskoPlugin game,
            Player player,
            Journal journal,
            Crew crew,
            Set<UUID> playing,
            int page,
            UUID who,
            Button.Place asks,
            Optional<String> stays) {
        super(game, player, journal, crew, playing, page);
        this.who = who;
        this.mate = crew.member(who).orElseThrow();
        this.asks = asks;
        this.stays = stays;
    }

    /** The page about somebody, or about the whole crew if they are not in it any more. */
    static TabWindow of(LowiskoPlugin game, Player player, Journal journal, UUID who, int page) {
        return of(game, player, journal, who, page, null);
    }

    private static TabWindow of(
            LowiskoPlugin game, Player player, Journal journal, UUID who, int page, Button.Place asks) {
        Crews crews = game.crews();
        return crews.of(player.getUniqueId())
                .filter(crew -> crew.has(who))
                .<TabWindow>map(crew -> {
                    Player other = game.getServer().getPlayer(who);
                    Optional<String> stays = other == null
                            ? Optional.of("Tej osoby nie ma teraz w grze.")
                            : crews.hindersLeap(player, journal, other);
                    return new MateWindow(game, player, journal, crew, crews.playing(crew), page, who, asks, stays);
                })
                .orElseGet(() -> CrewWindow.of(game, player, journal));
    }

    @Override
    Window back() {
        return CrewWindow.of(game, player, journal);
    }

    @Override
    boolean chosen(UUID one) {
        return one.equals(who);
    }

    @Override
    CrewTab turn(int to) {
        return new MateWindow(game, player, journal, crew, playing, to, who, null, stays);
    }

    @Override
    void plate(WindowArt art) {
        boolean here = playing.contains(who);
        art.text(WindowArt.Size.M, 39, 68, WindowArt.cut(WindowArt.Size.M, mate.nick(), 97), WindowArt.GOLD);
        art.text(
                WindowArt.Size.S,
                50,
                68,
                mate.rank().label + ", " + (here ? "teraz w grze" : ago(Crews.seconds() - mate.seen())),
                here ? WindowArt.GREEN : WindowArt.SOFT);
        art.text(WindowArt.Size.S, 64, 68, "Punkty dla załogi:", WindowArt.SOFT);
        art.right(WindowArt.Size.S, 64, 164, Market.number(mate.points()), WindowArt.WHITE);
        art.text(WindowArt.Size.S, 74, 68, "Do Skarbca:", WindowArt.SOFT);
        art.right(WindowArt.Size.S, 74, 164, Market.number(mate.given()), WindowArt.GOLD);
    }

    @Override
    void note(WindowArt art) {
        art.text(
                WindowArt.Size.S,
                130,
                13,
                asks != null
                        ? "Na pewno? Kliknij jeszcze raz."
                        : player.getUniqueId().equals(who) ? "To Ty." : "Kliknij kogoś, żeby zobaczyć więcej.",
                asks != null ? WindowArt.RED : WindowArt.GOLD);
    }

    @Override
    void niche() {
        niche(big(head(game.crews().face(who, mate.nick()), mate.nick(), List.of())), null);
    }

    @Override
    List<Button> buttons() {
        return player.getUniqueId().equals(who) ? mine() : theirs();
    }

    /** What one can do with somebody else. */
    private List<Button> theirs() {
        UUID me = player.getUniqueId();
        List<Button> buttons = new ArrayList<>();
        buttons.add(
                stays.isPresent()
                        ? Button.closed(Button.Place.ABOVE_LEFT, "Szalupa", wrapped("", stays.get()))
                        : new Button(
                                Button.Place.ABOVE_LEFT,
                                Button.Look.ZLOTY,
                                "Szalupa",
                                List.of("Od razu jesteś na tej łódce."),
                                () -> {
                                    player.closeInventory();
                                    Player captain = game.getServer().getPlayer(who);
                                    if (captain != null) {
                                        game.crews().leap(player, journal, captain);
                                    }
                                }));
        if (crew.captain(me)) {
            boolean sailor = mate.rank() == Rank.MARYNARZ;
            buttons.add(new Button(
                    Button.Place.ABOVE_RIGHT,
                    Button.Look.NIEBIESKI,
                    sailor ? "Zrób Bosmanem" : "Zrób Marynarzem",
                    List.of("Co może Bosman, a co Marynarz,", "ustawiasz w „Kto co może”."),
                    () -> {
                        game.crews().promote(player, who);
                        sound(Sound.BLOCK_NOTE_BLOCK_CHIME, sailor ? 1.3f : 0.9f);
                        of(game, player, journal, who, page).follow(this);
                    }));
            buttons.add(sure(
                    Button.Place.RIGHT,
                    Button.Look.NIEBIESKI,
                    "Oddaj dowodzenie",
                    List.of("Ta osoba zostanie Kapitanem.", "Ty zostajesz w załodze jako Bosman."),
                    () -> game.crews().hand(player, who)));
        }
        if (crew.mayDismiss(me, who)) {
            buttons.add(sure(
                    Button.Place.LEFT,
                    Button.Look.CZERWONY,
                    "Wyrzuć",
                    List.of("Ta osoba nie będzie już w załodze.", "Jej muszelki zostają w Skarbcu."),
                    () -> game.crews().dismiss(player, who)));
        }
        return buttons;
    }

    /** What the player can do with themselves. */
    private List<Button> mine() {
        if (crew.alone(who)) {
            return List.of(
                    sure(
                            Button.Place.LEFT,
                            Button.Look.CZERWONY,
                            "Rozwiąż",
                            List.of("Załoga znika razem ze Skarbcem", "i ulepszeniami. Tego nie da się cofnąć."),
                            () -> game.crews().leave(player, journal)),
                    renaming());
        }
        if (crew.captain(who)) {
            return List.of(
                    Button.closed(Button.Place.LEFT, "Odejdź", List.of("Najpierw oddaj komuś dowodzenie.")),
                    renaming());
        }
        return List.of(sure(
                Button.Place.LEFT,
                Button.Look.CZERWONY,
                "Odejdź",
                List.of(
                        "Twoje muszelki zostają w Skarbcu.",
                        "Do innej załogi wejdziesz za " + Crew.PAUSE / 3600 + " godziny."),
                () -> game.crews().leave(player, journal)));
    }

    private Button renaming() {
        long waits = crew.renames(Crews.seconds());
        return waits > 0
                ? Button.closed(Button.Place.RIGHT, "Zmień nazwę", wrapped("", Crews.tooEarly(waits)))
                : new Button(
                        Button.Place.RIGHT,
                        Button.Look.NIEBIESKI,
                        "Zmień nazwę",
                        List.of("Raz na tydzień."),
                        () -> NameDialog.rename(game, player, crew.name()));
    }

    /** One that cannot be taken back: the first click only asks. */
    private Button sure(Button.Place place, Button.Look look, String words, List<String> about, Runnable action) {
        if (asks != place) {
            return new Button(place, look, words, about, () -> {
                sound(Sound.BLOCK_NOTE_BLOCK_BASS, 1);
                // Not follow(): the second half of a double click is no answer.
                of(game, player, journal, who, page, place).open();
            });
        }
        return new Button(place, Button.Look.CZERWONY, SURE, about, () -> {
            action.run();
            sound(Sound.UI_BUTTON_CLICK, 0.8f);
            of(game, player, journal, who, page).open();
        });
    }
}
