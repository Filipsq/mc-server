package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

/** The windows about a crew: all of them can be painted, their words fit, and everybody sees the buttons they may click. */
final class CrewWindowsTest {

    private static final long NOW = 1_798_500_000L;

    /** The longest nick and the widest name there can be. */
    private static final String NICK = "WWWWWWWWWWWWWWWW";

    private static final String NAME = "WWWWWWWWWWWWWWWW";

    /** The plate beside the niche and the one below the buttons. */
    private static final double PLATE = 97;

    private static final double BELOW = 150;

    private static UUID id(int number) {
        return new UUID(1, number);
    }

    /** A crew of so many people; the first one is the captain, every third of the others a boatswain. */
    private static Crew crew(Random random, int people) {
        Crew crew = Crew.found(
                UUID.randomUUID(), random.nextBoolean() ? NAME : "Wesołe Mewy", Banner.first(random), id(1), NICK, NOW);
        crew.earns(id(1), (int) Math.pow(10, random.nextDouble(5)));
        crew.give(id(1), (long) Math.pow(10, random.nextDouble(8)));
        for (int i = 0; i < 30; i++) {
            crew.buy(id(1), Perk.values()[random.nextInt(Perk.values().length)], NOW);
        }
        for (int i = 2; i <= people; i++) {
            crew.join(id(i), random.nextBoolean() ? NICK : "Zosia_2012", NOW - random.nextInt(9_000_000));
            if (i % 3 == 0) {
                crew.promote(id(i), NOW);
            }
        }
        if (random.nextBoolean()) {
            crew.rename("Nocne Kraby", Crews.seconds() - random.nextInt(900_000));
        }
        for (Duty duty : Duty.values()) {
            if (random.nextInt(3) == 0) {
                crew.turn(random.nextBoolean() ? Rank.BOSMAN : Rank.MARYNARZ, duty);
            }
        }
        return crew;
    }

    private static Set<UUID> playing(Random random, Crew crew) {
        Set<UUID> playing = new HashSet<>(crew.members().keySet());
        playing.removeIf(one -> random.nextInt(3) == 0);
        return playing;
    }

    /** Paints a window and looks whether the words of its buttons have room on them. */
    private static void seen(Window window, List<Button> buttons) {
        WindowTest.paint(window);
        assertEquals(
                buttons.size(), buttons.stream().map(Button::place).distinct().count());
        for (Button button : buttons) {
            double wide = button.cost() == null
                    ? WindowArt.width(WindowArt.Size.S, button.words())
                    : WindowArt.width(
                                    WindowArt.Size.M,
                                    button.words() + Market.number(button.cost().shells()))
                            + 16;
            assertTrue(wide <= button.place().room(), button.words());
            assertTrue(button.about().stream().allMatch(line -> line.length() <= 40), button.toString());
            assertTrue(button.about().size() <= 3, button.toString());
        }
    }

    @Test
    void everyPageOfEveryCrew() {
        for (int seed = 0; seed < 120; seed++) {
            Random random = new Random(seed);
            Journal journal = WindowTest.somebody(random);
            Crew crew = crew(random, random.nextInt(1, 14));
            Set<UUID> playing = playing(random, crew);
            for (int who = 1; who <= Math.min(4, crew.members().size()); who++) {
                Player player = WindowTest.player(id(who));
                for (int page = 0; page < 4; page++) {
                    for (boolean pays : new boolean[] {true, false}) {
                        CrewWindow window = new CrewWindow(null, player, journal, crew, playing, page, pays);
                        seen(window, window.buttons());
                    }
                }
                for (UUID other : crew.members().keySet()) {
                    List<Button.Place> asked = new ArrayList<>(Arrays.asList(Button.Place.values()));
                    asked.add(null);
                    for (Button.Place asks : asked) {
                        Optional<String> stays = random.nextBoolean()
                                ? Optional.empty()
                                : Optional.of("Na te wody trzeba mieć własną łódkę: Statek Piracki.");
                        MateWindow window = new MateWindow(null, player, journal, crew, playing, 0, other, asks, stays);
                        seen(window, window.buttons());
                    }
                }
                for (Perk perk : Perk.values()) {
                    PerkWindow window = new PerkWindow(null, player, journal, crew, perk);
                    seen(window, window.buttons());
                }
                for (int i = 0; i < 6; i++) {
                    Banner banner = i == 0 ? crew.banner() : Banner.any(Emblem.values().length, random);
                    BannerWindow window = new BannerWindow(null, player, journal, crew, banner, random.nextBoolean());
                    seen(window, window.buttons());
                }
            }
        }
    }

    @Test
    void theTablesAndTheGuests() {
        for (int seed = 0; seed < 200; seed++) {
            Random random = new Random(seed);
            Journal journal = WindowTest.somebody(random);
            for (int i = random.nextInt(12); i > 0; i--) {
                journal.rights.turn(
                        Rights.Doing.values()[random.nextInt(Rights.Doing.values().length)],
                        Kin.values()[random.nextInt(Kin.values().length)]);
            }
            Optional<Crew> crew = random.nextInt(4) == 0 ? Optional.empty() : Optional.of(crew(random, 3));
            List<RightsWindow.Visitor> visitors = Stream.generate(() -> new RightsWindow.Visitor(
                            id(random.nextInt(2, 90)),
                            NICK,
                            Kin.values()[random.nextInt(Kin.values().length)],
                            random.nextBoolean(),
                            random.nextInt(4) == 0))
                    .limit(random.nextInt(8))
                    .toList();
            Player player = WindowTest.player(id(random.nextInt(1, 4)));
            for (int page = 0; page < 3; page++) {
                for (boolean ranks : new boolean[] {true, false}) {
                    RightsWindow window = new RightsWindow(null, player, journal, crew, visitors, ranks, page);
                    seen(window, window.buttons());
                }
            }
        }
    }

    @Test
    void whoHasNoCrewAndWhoCouldCome() {
        for (int seed = 0; seed < 100; seed++) {
            Random random = new Random(seed);
            Journal journal = WindowTest.somebody(random);
            List<LonerWindow.Invited> invited = Stream.generate(
                            () -> new LonerWindow.Invited(crew(random, random.nextInt(1, 12)), NICK))
                    .limit(random.nextInt(7))
                    .toList();
            Player player = WindowTest.player(id(77));
            Optional<String> hinders =
                    random.nextBoolean() ? Optional.empty() : Optional.of("Najpierw kup łódkę dla dwóch osób.");
            LonerWindow first = new LonerWindow(null, player, journal, hinders, invited, null);
            seen(first, first.buttons());
            for (LonerWindow.Invited one : invited) {
                LonerWindow window = new LonerWindow(null, player, journal, hinders, invited, one);
                seen(window, window.buttons());
            }
            List<InviteWindow.Free> free = Stream.generate(
                            () -> new InviteWindow.Free(id(3), NICK, random.nextBoolean(), random.nextBoolean()))
                    .limit(random.nextInt(50))
                    .toList();
            WindowTest.paint(new InviteWindow(null, player, journal, crew(random, 4), free));
        }
    }

    // ---------------------------------------------------------------- who may click what

    private static List<String> buttons(Crew crew, int me, int who, Button.Place asks) {
        return new MateWindow(
                        null,
                        WindowTest.player(id(me)),
                        new Journal(),
                        crew,
                        Set.of(),
                        0,
                        id(who),
                        asks,
                        Optional.empty())
                .buttons().stream()
                        .map(button -> button.words() + (button.action() == null ? " (nie)" : ""))
                        .sorted()
                        .toList();
    }

    @Test
    void everybodyHasTheButtonsOfTheirRank() {
        Crew crew = Crew.found(UUID.randomUUID(), "Mewy", Banner.first(new Random(1)), id(1), "Kapitan", NOW);
        assertEquals(List.of("Rozwiąż", "Zmień nazwę"), buttons(crew, 1, 1, null));
        crew.join(id(2), "Bosman", NOW);
        crew.join(id(3), "Majtek", NOW);
        crew.promote(id(2), NOW);
        assertEquals(List.of("Odejdź (nie)", "Zmień nazwę"), buttons(crew, 1, 1, null));
        assertEquals(List.of("Oddaj dowodzenie", "Szalupa", "Wyrzuć", "Zrób Marynarzem"), buttons(crew, 1, 2, null));
        assertEquals(List.of("Oddaj dowodzenie", "Szalupa", "Wyrzuć", "Zrób Bosmanem"), buttons(crew, 1, 3, null));
        assertEquals(List.of("Szalupa"), buttons(crew, 2, 1, null));
        assertEquals(List.of("Szalupa", "Wyrzuć"), buttons(crew, 2, 3, null));
        assertEquals(List.of("Szalupa"), buttons(crew, 3, 2, null));
        assertEquals(List.of("Odejdź"), buttons(crew, 3, 3, null));
    }

    @Test
    void whatCannotBeTakenBackAsksOnce() {
        Crew crew = Crew.found(UUID.randomUUID(), "Mewy", Banner.first(new Random(1)), id(1), "Kapitan", NOW);
        crew.join(id(2), "Majtek", NOW);
        assertEquals(
                List.of("Na pewno?", "Oddaj dowodzenie", "Szalupa", "Zrób Bosmanem"),
                buttons(crew, 1, 2, Button.Place.LEFT));
        assertEquals(
                List.of("Na pewno?", "Szalupa", "Wyrzuć", "Zrób Bosmanem"), buttons(crew, 1, 2, Button.Place.RIGHT));
        assertEquals(List.of("Na pewno?"), buttons(crew, 2, 2, Button.Place.LEFT));
    }

    // ---------------------------------------------------------------- the words on the plates

    private static void fits(WindowArt.Size size, String words, double most) {
        words.codePoints().filter(code -> code != ' ').forEach(code -> assertTrue(WindowArt.knows(size, code), words));
        double width = WindowArt.width(size, words);
        assertTrue(width <= most, words + " is " + width + " pixels wide, the place has " + most);
    }

    @Test
    void allWordsFit() {
        LonerWindow.WORDS.forEach(line -> fits(WindowArt.Size.S, line, PLATE));
        InviteWindow.WORDS.forEach(line -> fits(WindowArt.Size.S, line, BELOW));
        RightsWindow.CAPTAIN.forEach(line -> fits(WindowArt.Size.S, line, BELOW));
        for (Rank rank : Rank.values()) {
            fits(WindowArt.Size.S, rank.label + ", " + CrewTab.ago(999 * 86_400L), PLATE);
            fits(WindowArt.Size.S, rank.label + ", " + CrewTab.ago(23 * 3_600L), PLATE);
        }
        for (int level = 1; level < Crew.HIGHEST; level++) {
            fits(
                    WindowArt.Size.S,
                    "Poziom " + level + "  jeszcze " + Market.number(Crew.begins(level + 1) - Crew.begins(level))
                            + " pkt",
                    PLATE);
        }
        for (Emblem emblem : Emblem.values()) {
            fits(WindowArt.Size.S, "Znak: " + emblem.label + "  Masz 24 z 24", BELOW);
        }
        for (Perk perk : Perk.values()) {
            fits(WindowArt.Size.M, perk.label, 122);
            fits(WindowArt.Size.S, perk.brief, 58);
            perk.when.forEach(line -> fits(WindowArt.Size.S, line, BELOW));
            for (int level = 0; level <= perk.most(); level++) {
                fits(WindowArt.Size.S, PerkWindow.now(perk, level), BELOW);
                fits(WindowArt.Size.S, PerkWindow.next(perk, level), BELOW);
            }
            for (int level = 1; level <= perk.most(); level++) {
                // Between the little steps on the left and the edge of the card, with a shell before it.
                fits(
                        WindowArt.Size.S,
                        Market.number(perk.step(level).price()),
                        PerkWindow.RIGHT - PerkWindow.SHELL - PerkWindow.LEFT - PerkWindow.STEP * perk.most() - 1);
            }
        }
    }

    @Test
    void timesAreToldInWords() {
        assertEquals("przed chwilą", CrewTab.ago(-5));
        assertEquals("przed chwilą", CrewTab.ago(3_599));
        assertEquals("1 godz. temu", CrewTab.ago(3_600));
        assertEquals("1 dzień temu", CrewTab.ago(86_400));
        assertEquals("12 dni temu", CrewTab.ago(12 * 86_400L));
    }
}
