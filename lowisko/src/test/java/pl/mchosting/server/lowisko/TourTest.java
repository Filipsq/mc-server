package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;

/** What the plate says on the way from the first house to the bell, wherever the player is and whatever they do instead. */
final class TourTest {

    private static final Course.Now PORT = new Course.Now(false, true, false, false);
    private static final Course.Now ISLAND = new Course.Now(false, false, false, false);
    private static final Course.Now COAST = new Course.Now(false, false, true, false);
    private static final Course.Now SEA = new Course.Now(false, false, true, true);
    private static final Course.Now SETTLEMENT = new Course.Now(true, false, false, false);
    private static final Course.Now HARBOUR = new Course.Now(true, false, true, false);

    /** The longest sentence that fits on the plate also with the biggest interface. */
    private static final int LONGEST = 32;

    /** What is right here, or wherever the player has left it. */
    private static final Set<Tour.Goal> ANYWHERE = EnumSet.of(Tour.Goal.HERE, Tour.Goal.BOAT);

    private static final Set<Tour.Goal> OUTSIDE = EnumSet.of(Tour.Goal.PORTAL, Tour.Goal.PIER, Tour.Goal.SEA);

    private static List<Course.Step> steps() {
        return Arrays.stream(Course.Step.values())
                .filter(step -> step.compareTo(Course.Step.OSADA) >= 0)
                .toList();
    }

    private static Journal at(Course.Step step) {
        Journal journal = new Journal();
        Course.skip(journal, step);
        return journal;
    }

    /** On their own way: not in the boat of somebody else, and in no other settlement than their own. */
    private static Tour.View seen(
            Course.Now now,
            Tour.Page page,
            int hand,
            Tour.Lies lies,
            Tour.Own own,
            boolean athome,
            boolean builds,
            boolean near,
            boolean waters,
            int since) {
        return new Tour.View(now, page, hand, lies, false, own, false, athome, builds, near, waters, since);
    }

    /** The same for a guest in a boat, or for somebody who visits others. */
    private static Tour.View with(Tour.View view, boolean guest, boolean abroad) {
        return new Tour.View(
                view.now(),
                view.page(),
                view.hand(),
                view.lies(),
                guest,
                view.own(),
                abroad,
                view.athome() && !abroad,
                view.builds(),
                view.near(),
                view.waters(),
                view.since());
    }

    private static Tour.View view(Course.Now now, int hand) {
        return seen(now, Tour.Page.NONE, hand, Tour.Lies.FREE, Tour.Own.AWAY, false, false, false, true, 200);
    }

    /** Right where the arrows have led. */
    private static Tour.View near(Course.Now now) {
        return seen(now, Tour.Page.NONE, 0, Tour.Lies.FREE, Tour.Own.AWAY, false, false, true, true, 200);
    }

    private static Tour.View window(Tour.Page page) {
        return window(page, 0);
    }

    private static Tour.View window(Tour.Page page, int since) {
        return seen(SETTLEMENT, page, Hotbar.ROD, Tour.Lies.FREE, Tour.Own.AWAY, false, false, true, true, since);
    }

    /** Everything the game can see of a player, for every step and some journals that are not as they should be. */
    private static void everything(Consumer<Object[]> visitor) {
        for (Course.Step step : steps()) {
            Journal sold = at(step);
            sold.net.clear();
            Journal full = at(step);
            while (!full.full()) {
                full.land(Island.PORT, Fish.of(Species.SLEDZ, Optional.empty(), 0.1));
            }
            for (Journal journal : List.of(at(step), sold, full)) {
                for (Course.Now now : List.of(PORT, ISLAND, COAST, SEA, SETTLEMENT, HARBOUR)) {
                    for (Tour.Page page : Tour.Page.values()) {
                        for (int hand = 0; hand < 9; hand++) {
                            // In a window the hand matters only where the window has nothing to say.
                            if (page != Tour.Page.NONE && hand != Hotbar.ROD && hand != Hotbar.BOAT) {
                                continue;
                            }
                            int held = hand;
                            for (int bits = 0; bits < 32; bits++) {
                                boolean one = (bits & 1) != 0;
                                boolean two = (bits & 2) != 0;
                                boolean three = (bits & 4) != 0;
                                int since = (bits & 8) != 0 ? 0 : 200;
                                boolean waters = (bits & 16) == 0 || now.settlement();
                                // Only who is aboard has a boat that lies somehow, and only who is not has one that
                                // waits.
                                List<Tour.View> views = now.aboard()
                                        ? Arrays.stream(Tour.Lies.values())
                                                .map(lies -> seen(
                                                        now,
                                                        page,
                                                        held,
                                                        lies,
                                                        Tour.Own.AWAY,
                                                        one,
                                                        two,
                                                        three,
                                                        waters,
                                                        since))
                                                .toList()
                                        : Arrays.stream(Tour.Own.values())
                                                .map(own -> seen(
                                                        now,
                                                        page,
                                                        held,
                                                        Tour.Lies.FREE,
                                                        own,
                                                        one,
                                                        two,
                                                        three,
                                                        waters,
                                                        since))
                                                .toList();
                                for (Tour.View view : views) {
                                    visitor.accept(new Object[] {step, view, Tour.cue(journal, step, view)});
                                    if (now.aboard()) {
                                        Tour.View guest = with(view, true, false);
                                        visitor.accept(new Object[] {step, guest, Tour.cue(journal, step, guest)});
                                    }
                                    if (now.settlement()) {
                                        Tour.View abroad = with(view, false, true);
                                        visitor.accept(new Object[] {step, abroad, Tour.cue(journal, step, abroad)});
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    @Test
    void thereIsAlwaysOneShortSentence() {
        Set<String> all = new TreeSet<>();
        everything(one -> all.add(((Tour.Cue) one[2]).words()));
        List<String> wrong = all.stream()
                .filter(words -> words.isBlank() || words.length() > LONGEST)
                .toList();
        assertEquals(List.of(), wrong);
        assertTrue(all.size() > 40, "only " + all);
    }

    @Test
    void theArrowsOnlyLeadToWhereThePlayerCanGoFromThere() {
        List<String> wrong = new ArrayList<>();
        everything(one -> {
            Tour.View view = (Tour.View) one[1];
            Tour.Goal goal = ((Tour.Cue) one[2]).goal();
            if (!ANYWHERE.contains(goal) && OUTSIDE.contains(goal) == view.now().settlement()) {
                wrong.add(one[0] + " " + view + " -> " + goal);
            }
            // The arrow hangs over a boat that is there.
            if (goal == Tour.Goal.BOAT && view.own() != Tour.Own.NEAR && view.own() != Tour.Own.FAR) {
                wrong.add(one[0] + " " + view + " -> " + goal);
            }
            // On foot nobody follows arrows on the water, and in a boat nobody those on the streets.
            boolean water = goal == Tour.Goal.PIER || goal == Tour.Goal.SEA || goal == Tour.Goal.OUT;
            if (goal != Tour.Goal.HERE && water != view.now().aboard()) {
                wrong.add(one[0] + " " + view + " -> " + goal);
            }
        });
        assertEquals(List.of(), wrong.stream().limit(5).toList());
    }

    @Test
    void theArrowOverASlotIsGoneWhenItIsInTheHand() {
        everything(one -> {
            Tour.Cue cue = (Tour.Cue) one[2];
            assertNotEquals(((Tour.View) one[1]).hand(), cue.slot(), one[0] + ": " + cue);
            if (cue.slot() != Tour.NO_SLOT) {
                assertTrue(cue.words().endsWith(Tour.key(cue.slot())), cue.toString());
            }
        });
    }

    @Test
    void everybodyWhoHasToBeMetHasAPlace() {
        for (Course.Step step : steps()) {
            Tour.Goal goal = Tour.Goal.of(step);
            assertEquals(step.person(), goal != Tour.Goal.HERE, step.toString());
            if (step.person()) {
                assertEquals(
                        1,
                        Lagoon.stands(0).stream()
                                .filter(stand -> stand.role() == goal.role)
                                .count());
            }
        }
    }

    // ---- the way as it is meant

    private static void says(String words, Tour.Goal goal, Journal journal, Course.Step step, Tour.View view) {
        Tour.Cue cue = Tour.cue(journal, step, view);
        assertEquals(words, cue.words());
        assertEquals(goal, cue.goal());
    }

    @Test
    void toTheFirstHouse() {
        Journal journal = at(Course.Step.OSADA);
        says("Płyń do pomostu w Porcie", Tour.Goal.PIER, journal, Course.Step.OSADA, view(SEA, 0));
        says("Naciśnij Shift i wysiądź", Tour.Goal.PIER, journal, Course.Step.OSADA, near(SEA));
        says("Idź do portalu „Osada graczy”", Tour.Goal.PORTAL, journal, Course.Step.OSADA, view(PORT, 0));
        says("Wejdź w portal", Tour.Goal.PORTAL, journal, Course.Step.OSADA, near(PORT));
        journal = at(Course.Step.DOM);
        says(
                "Łódka wraca pod Twój dom",
                Tour.Goal.HERE,
                journal,
                Course.Step.DOM,
                seen(HARBOUR, Tour.Page.NONE, 0, Tour.Lies.LED, Tour.Own.AWAY, false, false, false, true, 9));
        says("Idź do swojej działki", Tour.Goal.PLOT, journal, Course.Step.DOM, view(SETTLEMENT, 0));
        says(
                "Kliknij tabliczkę i odbierz dom",
                Tour.Goal.PLOT,
                journal,
                Course.Step.DOM,
                seen(SETTLEMENT, Tour.Page.NONE, 0, Tour.Lies.FREE, Tour.Own.AWAY, true, false, false, true, 9));
        says("Kliknij zielony przycisk", Tour.Goal.HERE, journal, Course.Step.DOM, window(Tour.Page.HOUSE));
    }

    @Test
    void theFishOfTheFirstFightGoesIntoTheAquarium() {
        Journal journal = at(Course.Step.AKWARIUM);
        Tour.View grows =
                seen(SETTLEMENT, Tour.Page.NONE, 0, Tour.Lies.FREE, Tour.Own.AWAY, true, true, false, true, 9);
        says("Patrz, jak rośnie Twój dom!", Tour.Goal.HERE, journal, Course.Step.AKWARIUM, grows);
        Tour.View stands =
                seen(SETTLEMENT, Tour.Page.NONE, 0, Tour.Lies.FREE, Tour.Own.AWAY, true, false, false, true, 9);
        says("Kliknij szybę i wpuść rybę", Tour.Goal.GLASS, journal, Course.Step.AKWARIUM, stands);
        says("Kliknij „Najlepsze”", Tour.Goal.HERE, journal, Course.Step.AKWARIUM, window(Tour.Page.TANK));
        journal.net.clear();
        says("Zarzuć wędkę: złap rybę do domu", Tour.Goal.HERE, journal, Course.Step.AKWARIUM, stands);
    }

    @Test
    void theNextRodAndTheNextBoatHaveAPrice() {
        Journal journal = at(Course.Step.WEDKARZ);
        says("Następna wędka: 1 200 muszelek", Tour.Goal.HERE, journal, Course.Step.SZKUTNIK, window(Tour.Page.RODS));
        says("Następna łódka: 700 muszelek", Tour.Goal.HERE, journal, Course.Step.ZALOGA, window(Tour.Page.BOATS));
        assertEquals(Optional.of(Rod.PORTOWA), Tour.rod(journal));
    }

    /** Whoever does not know how to close a window is told, but not before they could read what it is good for. */
    @Test
    void aWindowThatHasSaidEverythingIsClosed() {
        Journal journal = at(Course.Step.KRONIKARZ);
        for (Tour.Page page : List.of(
                Tour.Page.TANK,
                Tour.Page.FISHERMAN,
                Tour.Page.RODS,
                Tour.Page.BOATS,
                Tour.Page.ALBUM,
                Tour.Page.CREW,
                Tour.Page.TAVERN)) {
            assertNotEquals("Zamknij okno: klawisz E", words(journal, window(page, 0)), page.toString());
            assertEquals("Zamknij okno: klawisz E", words(journal, window(page, 200)), page.toString());
        }
        // There is still something to click.
        assertEquals("Kliknij zielony przycisk", words(at(Course.Step.DOM), window(Tour.Page.HOUSE, 200)));
        assertEquals("Kliknij „Najlepsze”", words(at(Course.Step.AKWARIUM), window(Tour.Page.TANK, 200)));
        assertEquals("Kliknij „Oddaj ryby”", words(at(Course.Step.OBIAD), window(Tour.Page.TAVERN, 200)));
    }

    /** The time to read starts only when nothing is left to click, however long somebody looks for the button. */
    @Test
    void aWindowAsksUntilItsButtonIsClicked() {
        assertTrue(Tour.asks(at(Course.Step.DOM), Tour.Page.HOUSE));
        assertTrue(Tour.asks(at(Course.Step.AKWARIUM), Tour.Page.TANK));
        assertTrue(Tour.asks(at(Course.Step.OBIAD), Tour.Page.TAVERN));
        Journal later = at(Course.Step.KRONIKARZ);
        for (Tour.Page page : Tour.Page.values()) {
            assertFalse(Tour.asks(later, page), page.toString());
        }
    }

    private static String words(Journal journal, Tour.View view) {
        return Tour.cue(journal, Course.next(journal).orElseThrow(), view).words();
    }

    /** Whoever looks the other way hears what is behind them. */
    @Test
    void turnAround() {
        for (Tour.Goal goal : Tour.Goal.values()) {
            for (boolean near : new boolean[] {false, true}) {
                String words = Tour.turn(goal, near);
                assertTrue(words.startsWith("Obróć się! ") && words.length() <= LONGEST, words);
            }
        }
        assertEquals("Obróć się! Portal jest obok", Tour.turn(Tour.Goal.PORTAL, true));
        assertEquals("Obróć się! Strzałki są z tyłu", Tour.turn(Tour.Goal.PORTAL, false));
        assertEquals("Obróć się! Strzałki są z tyłu", Tour.turn(Tour.Goal.SEA, true));
    }

    /** With the boat in the hand a click is one with the boat, also in front of the cook who has just talked. */
    @Test
    void aClickWithTheThingInTheHand() {
        List<String> wrong = new ArrayList<>();
        everything(one -> {
            Tour.View view = (Tour.View) one[1];
            Tour.Cue cue = (Tour.Cue) one[2];
            boolean asked = cue.words().contains("liknij prawym") && cue.goal() == Tour.Goal.HERE;
            if (cue.uses() != asked
                    || cue.uses() && !List.of(Hotbar.BOAT, Hotbar.BAIT).contains(view.hand())) {
                wrong.add(one[0] + " " + view + " -> " + cue);
            }
        });
        assertEquals(List.of(), wrong.stream().limit(3).toList());
    }

    @Test
    void aDishForTheCook() {
        Journal journal = at(Course.Step.WYPRAWA);
        says("Karczmarz chce 5 ryb z Portu", Tour.Goal.HERE, journal, Course.Step.WYPRAWA, window(Tour.Page.TAVERN));
        says("Złów ryby na zupę: klawisz 3", Tour.Goal.HERE, journal, Course.Step.WYPRAWA, view(SETTLEMENT, 0));
        says("Trzymaj W, tam jest morze!", Tour.Goal.OUT, journal, Course.Step.WYPRAWA, view(HARBOUR, 2));
        // Just through the gate, and the step is not over yet.
        says("Płyń za strzałkami na morze", Tour.Goal.SEA, journal, Course.Step.WYPRAWA, view(COAST, 2));
        journal = at(Course.Step.ZANETA);
        says("Płyń za strzałkami na morze", Tour.Goal.SEA, journal, Course.Step.ZANETA, view(COAST, 2));
        says("Zanęta zwabi ryby: klawisz 2", Tour.Goal.HERE, journal, Course.Step.ZANETA, view(SEA, 2));
        says("Kliknij prawym i rzuć zanętę", Tour.Goal.HERE, journal, Course.Step.ZANETA, view(SEA, 1));
        journal = at(Course.Step.POLOW);
        says("Ryby dla Karczmarza: 0 z 5", Tour.Goal.HERE, journal, Course.Step.POLOW, view(SEA, 0));
        journal = at(Course.Step.POWROT);
        says("Wróć do domu: klawisz 5", Tour.Goal.HERE, journal, Course.Step.POWROT, view(SEA, 0));
        says("Przytrzymaj prawy przycisk", Tour.Goal.HERE, journal, Course.Step.POWROT, view(SEA, Hotbar.HOME));
        journal = at(Course.Step.OBIAD);
        says("Zanieś ryby do tawerny", Tour.Goal.KARCZMARZ, journal, Course.Step.OBIAD, view(SETTLEMENT, 0));
        says("Kliknij „Oddaj ryby”", Tour.Goal.HERE, journal, Course.Step.OBIAD, window(Tour.Page.TAVERN));
        journal = at(Course.Step.DZWON);
        says("Dzwon do Portu: klawisz 6", Tour.Goal.HERE, journal, Course.Step.DZWON, view(SETTLEMENT, 0));
    }

    private static Tour.View waits(Course.Now now, int hand, Tour.Own own) {
        return seen(now, Tour.Page.NONE, hand, Tour.Lies.FREE, own, false, false, false, true, 200);
    }

    /** One click puts the boat on the water, and the next one leads into it. */
    @Test
    void intoTheBoat() {
        Course.Step out = Course.Step.WYPRAWA;
        Journal journal = at(out);
        says("Zawołaj łódkę: klawisz 3", Tour.Goal.HERE, journal, out, waits(PORT, 0, Tour.Own.AWAY));
        says("Teraz kliknij prawym", Tour.Goal.HERE, journal, out, waits(PORT, 2, Tour.Own.AWAY));
        says("Patrz! Wypływa Twoja łódka", Tour.Goal.HERE, journal, out, waits(PORT, 2, Tour.Own.RISES));
        says("Kliknij łódkę prawym i wsiądź", Tour.Goal.BOAT, journal, out, waits(PORT, 2, Tour.Own.NEAR));
        says("Idź do swojej łódki", Tour.Goal.BOAT, journal, out, waits(PORT, 2, Tour.Own.FAR));
        // In a settlement the click with the boat leads to the berth from everywhere.
        says("Złów ryby na zupę: klawisz 3", Tour.Goal.HERE, journal, out, waits(SETTLEMENT, 0, Tour.Own.FAR));
        says("Teraz kliknij prawym", Tour.Goal.HERE, journal, out, waits(SETTLEMENT, 2, Tour.Own.FAR));
        says("Patrz! Wypływa Twoja łódka", Tour.Goal.HERE, journal, out, waits(SETTLEMENT, 2, Tour.Own.RISES));
        says("Kliknij łódkę prawym i wsiądź", Tour.Goal.BOAT, journal, out, waits(SETTLEMENT, 2, Tour.Own.NEAR));
    }

    /** Other fish live near other islands, and the cook does not want them. */
    @Test
    void theFishForTheSoupLiveNearThePort() {
        Course.Step step = Course.Step.POLOW;
        Tour.View far = seen(SEA, Tour.Page.NONE, 0, Tour.Lies.FREE, Tour.Own.AWAY, false, false, false, false, 200);
        says("Ryby na zupę żyją koło Portu", Tour.Goal.SEA, at(step), step, far);
        Tour.View ashore =
                seen(ISLAND, Tour.Page.NONE, 0, Tour.Lies.FREE, Tour.Own.AWAY, false, false, false, false, 200);
        says("Wróć do domu: klawisz 5", Tour.Goal.HERE, at(step), step, ashore);
    }

    /** In the boat of a friend nobody can steer, and a click with the own boat would only take them away. */
    @Test
    void theCaptainSteers() {
        Tour.View harbour = with(view(HARBOUR, Hotbar.BOAT), true, false);
        says("Poczekaj, aż kapitan zacumuje", Tour.Goal.HERE, at(Course.Step.OBIAD), Course.Step.OBIAD, harbour);
        says("Płyń z kapitanem na morze", Tour.Goal.HERE, at(Course.Step.WYPRAWA), Course.Step.WYPRAWA, harbour);
        says(
                "Płyń z kapitanem na morze",
                Tour.Goal.HERE,
                at(Course.Step.ZANETA),
                Course.Step.ZANETA,
                with(view(COAST, 0), true, false));
        says(
                "Płyńcie do pomostu w Porcie",
                Tour.Goal.PIER,
                at(Course.Step.OSADA),
                Course.Step.OSADA,
                with(view(SEA, 0), true, false));
        Tour.View moored = with(
                seen(HARBOUR, Tour.Page.NONE, 0, Tour.Lies.MOORED, Tour.Own.AWAY, false, false, false, true, 200),
                true,
                false);
        says("Naciśnij Shift i wysiądź", Tour.Goal.HERE, at(Course.Step.OBIAD), Course.Step.OBIAD, moored);
    }

    /** A friend lives in another settlement: from there no street leads home. */
    @Test
    void inTheSettlementOfOthers() {
        Tour.View abroad = with(view(SETTLEMENT, 0), false, true);
        says("Wpisz na czacie: /lowisko dom", Tour.Goal.HERE, at(Course.Step.DOM), Course.Step.DOM, abroad);
        says("Wróć do domu: klawisz 5", Tour.Goal.HERE, at(Course.Step.AKWARIUM), Course.Step.AKWARIUM, abroad);
        // The market is the same everywhere.
        says("Rybak: tu sprzedasz ryby", Tour.Goal.RYBAK, at(Course.Step.RYBAK), Course.Step.RYBAK, abroad);
    }

    /** The arrows lead to the fisherman because nothing more fits in, so in his window it is said what to click. */
    @Test
    void aFullBagIsSold() {
        Journal journal = at(Course.Step.POLOW);
        while (!journal.full()) {
            journal.land(Island.PORT, Fish.of(Species.SLEDZ, Optional.empty(), 0.1));
        }
        says("Pełny plecak! Sprzedaj ryby", Tour.Goal.RYBAK, journal, Course.Step.POLOW, view(SETTLEMENT, 0));
        says("Kliknij zielony przycisk", Tour.Goal.HERE, journal, Course.Step.POLOW, window(Tour.Page.FISHERMAN));
        Shop.sellAll(journal);
        says("Im rzadsza ryba, tym drożej", Tour.Goal.HERE, journal, Course.Step.POLOW, window(Tour.Page.FISHERMAN));
    }

    /** Whoever sold the fish for the cook has to catch others, and is not sent to him without any. */
    @Test
    void withoutFishNobodyIsSentToTheCook() {
        Journal journal = at(Course.Step.OBIAD);
        journal.net.clear();
        assertFalse(Tavern.ready(journal));
        says("Ryby dla Karczmarza: 0 z 5", Tour.Goal.HERE, journal, Course.Step.OBIAD, view(SETTLEMENT, 0));
    }
}
