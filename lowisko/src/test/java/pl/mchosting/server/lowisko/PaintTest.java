package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The painter: what paints cost, what a boat looks like with them, and that nothing of it is lost. */
final class PaintTest {

    private static final List<Boat> PAINTABLE =
            Arrays.stream(Boat.values()).filter(Paintwork::paintable).toList();

    private static Journal rich(Boat... boats) {
        Journal journal = new Journal();
        journal.purse = new Purse(1_000_000);
        journal.boats.addAll(List.of(boats));
        return journal;
    }

    private static Journal saved(Journal journal) {
        Journal.Read read = Journal.read(journal.write());
        assertFalse(read.damaged());
        return read.journal();
    }

    @Test
    void paintsGoFromFreeToDearToEarned() {
        assertEquals(24, Paint.values().length);
        long before = 0;
        for (Paint paint : Paint.values()) {
            if (paint.deed.isEmpty()) {
                assertTrue(paint.price == 0 || paint.price > before, paint.label);
                before = Math.max(before, paint.price);
            }
        }
        assertTrue(before >= 20_000 && before < 100_000);
        // One can start at once, and there is one paint for every great deed.
        assertEquals(
                6,
                Arrays.stream(Paint.values())
                        .filter(p -> Paintwork.has(new Journal(), p))
                        .count());
        for (Deed deed : Deed.values()) {
            assertEquals(
                    1,
                    Arrays.stream(Paint.values())
                            .filter(p -> p.deed.equals(Optional.of(deed)))
                            .count());
        }
    }

    /** Two paints that look the same would be money for nothing. */
    @Test
    void everyPaintLooksDifferent() {
        for (Paint one : Paint.values()) {
            for (Paint other : Paint.values()) {
                if (one != other) {
                    int far = 0;
                    for (int shift = 0; shift <= 16; shift += 8) {
                        far += Math.abs((one.colour >> shift & 255) - (other.colour >> shift & 255));
                    }
                    assertTrue(far >= 60, one.label + " and " + other.label + " are only " + far + " apart");
                }
            }
        }
    }

    @Test
    void everyBoatThatIsNotSoldSaysHowToGetIt() {
        for (Boat boat : Boat.values()) {
            assertEquals(boat.price == 0 && boat != Boat.TRATWA, Deed.of(boat).isPresent(), boat.label);
        }
    }

    @Test
    void earnedPaintsCannotBeBoughtAndComeWithTheDeed() {
        Journal journal = rich();
        for (Paint paint : List.of(Paint.ZLOTO, Paint.DUCH, Paint.BLYSKAWICA)) {
            assertEquals(Shop.Answer.NOT_SOLD, Shop.buy(journal, paint));
            assertFalse(Paintwork.has(journal, paint));
        }
        journal.hoard.relics.addAll(List.of(Relic.values()));
        assertTrue(Paintwork.has(journal, Paint.ZLOTO));
        journal.boats.add(Boat.WIDMO);
        assertTrue(Paintwork.has(journal, Paint.DUCH));
        assertFalse(Paintwork.has(journal, Paint.BLYSKAWICA));
        journal.boats.add(Boat.SCIGACZ);
        assertTrue(Paintwork.has(journal, Paint.BLYSKAWICA));
        assertEquals(1_000_000, journal.purse.shells());
    }

    @Test
    void everyCoatOfEveryBoatCanBePaintedAndSetBack() {
        assertFalse(PAINTABLE.isEmpty());
        for (Boat boat : PAINTABLE) {
            Journal journal = rich(boat);
            List<Integer> yard = BoatLook.of(boat).coats();
            assertTrue(yard.size() <= Paintwork.COATS, boat.label);
            assertEquals(yard, journal.paintwork.colours(boat));
            for (int coat = 0; coat < yard.size(); coat++) {
                PaintTrial trial =
                        PaintTrial.of(journal, boat).turn(journal, coat).with(Paint.MIETA);
                assertEquals(Paint.MIETA.colour, trial.colours().get(coat));
                assertEquals(Shop.Answer.DONE, trial.paint(journal));
                assertEquals(Paint.MIETA.colour, journal.paintwork.colours(boat).get(coat));
                for (int other = coat + 1; other < yard.size(); other++) {
                    assertEquals(
                            yard.get(other), journal.paintwork.colours(boat).get(other));
                }
                assertEquals(PaintTrial.Step.DONE, trial.step(journal));
            }
            assertEquals(1_000_000 - Paint.MIETA.price, journal.purse.shells(), "paid once");
            Journal back = saved(journal);
            assertEquals(journal.paintwork.colours(boat), back.paintwork.colours(boat));
            assertEquals(Shop.Answer.DONE, PaintTrial.of(back, boat).plain().paint(back));
            assertEquals(yard, back.paintwork.colours(boat));
            assertTrue(back.paintwork.bought.contains(Paint.MIETA));
        }
    }

    @Test
    void aBoatThatCannotBePaintedBreaksNothing() {
        for (Boat boat : Boat.values()) {
            Journal journal = rich(boat);
            journal.paintwork.put(boat, List.of(Optional.of(Paint.MIETA), Optional.empty(), Optional.of(Paint.NOC)));
            assertEquals(
                    BoatLook.of(boat).coats().size(),
                    journal.paintwork.colours(boat).size());
            assertEquals(journal.paintwork.on(boat), saved(journal).paintwork.on(boat));
            Optional<Boat> canvas = Paintwork.canvas(journal, boat);
            assertTrue(canvas.isEmpty() || Paintwork.paintable(canvas.get()));
            if (Paintwork.paintable(boat)) {
                assertEquals(Optional.of(boat), canvas);
            }
        }
    }

    @Test
    void thePainterWorksOnlyOnOwnBoats() {
        Boat mine = PAINTABLE.getFirst();
        Journal journal = rich(mine);
        for (Boat other : PAINTABLE) {
            assertTrue(journal.boats.contains(Paintwork.canvas(journal, other).orElseThrow()), other.label);
        }
    }

    @Test
    void colourIsTriedOnBeforeItIsPaid() {
        Boat boat = PAINTABLE.stream()
                .filter(one -> BoatLook.of(one).coats().size() > 1)
                .findFirst()
                .orElseThrow();
        Journal journal = rich(boat);
        journal.purse = new Purse(999);
        PaintTrial trial = PaintTrial.of(journal, boat);
        assertEquals(PaintTrial.Step.DONE, trial.step(journal));
        assertTrue(trial.isPlain());
        assertEquals(PaintTrial.Step.LOCKED, trial.with(Paint.ZLOTO).step(journal));
        assertEquals(Shop.Answer.NOT_SOLD, trial.with(Paint.ZLOTO).paint(journal));
        assertEquals(PaintTrial.Step.BUY, trial.with(Paint.MIETA).step(journal));
        assertEquals(Shop.Answer.POOR, trial.with(Paint.MIETA).paint(journal));
        assertEquals(BoatLook.of(boat).coats(), journal.paintwork.colours(boat));
        // A free colour stays on when the player goes on to the next coat, one that is not theirs does not.
        PaintTrial both = trial.with(Paint.TRUSKAWKA).turn(journal, 1);
        assertEquals(Optional.of(Paint.TRUSKAWKA), both.coats().getFirst());
        assertTrue(trial.with(Paint.MIETA).turn(journal, 1).isPlain());
        assertEquals(Shop.Answer.DONE, both.with(Paint.GUMA).paint(journal));
        assertEquals(399, journal.purse.shells());
        assertEquals(
                List.of(Optional.of(Paint.TRUSKAWKA), Optional.of(Paint.GUMA), Optional.empty()),
                journal.paintwork.on(boat));
        assertEquals(Shop.Answer.OWNED, Shop.buy(journal, Paint.GUMA));
        assertEquals(Shop.Answer.OWNED, Shop.buy(journal, Paint.TRUSKAWKA));
    }

    @Test
    void aJournalFromBeforeThePainterIsReadAndADamagedOneLosesOnlyThePaint() {
        Journal journal = rich(Boat.MOTOROWKA);
        Shop.buy(journal, Paint.MIETA);
        journal.paintwork.put(
                Boat.MOTOROWKA, List.of(Optional.of(Paint.MIETA), Optional.of(Paint.NIEBO), Optional.empty()));
        String text = journal.write();
        Journal.Read old = Journal.read(text.replaceAll("\"paintwork\":\\{.*?}},", ""));
        assertFalse(old.damaged());
        assertEquals(Set.of(), old.journal().paintwork.bought);
        assertEquals(journal.purse, old.journal().purse);
        Journal.Read broken = Journal.read(text.replace("\"0\":\"mieta\"", "\"0\":\"teczowa\""));
        assertEquals(1, broken.repaired());
        assertEquals(
                List.of(Optional.empty(), Optional.of(Paint.NIEBO), Optional.empty()),
                broken.journal().paintwork.on(Boat.MOTOROWKA));
        assertEquals(Set.of(Paint.MIETA), broken.journal().paintwork.bought);
        assertEquals(journal.boats, broken.journal().boats);
    }

    @Test
    void theShipwrightOpensWhereThePlayerWantsToLook() {
        Journal journal = new Journal();
        // Whoever has only the raft sees what comes next, and not the raft.
        assertEquals(Boat.LODZ, BoatWindow.first(journal));
        journal.purse = new Purse(700);
        assertEquals(Boat.LODZ, BoatWindow.first(journal));
        journal.purse = new Purse(23_000);
        assertEquals(Boat.MOTOROWKA, BoatWindow.first(journal));
        assertEquals(Shop.Answer.DONE, Shop.buy(journal, Boat.MOTOROWKA));
        assertEquals(Boat.LODZ, BoatWindow.first(journal));
        journal.purse = Purse.EMPTY;
        assertEquals(Boat.MOTOROWKA, BoatWindow.first(journal));
        assertEquals(Boat.MOTOROWKA, BoatWindow.first(journal, Boat.Kind.MOTOROWKA));
        for (Boat.Kind kind : Boat.Kind.values()) {
            assertEquals(kind, BoatWindow.first(journal, kind).kind);
            assertTrue(Arrays.stream(Boat.values())
                            .filter(boat -> boat.kind == kind)
                            .count()
                    <= 9);
        }
        journal.boats.addAll(List.of(Boat.values()));
        assertEquals(Boat.WIDMO, BoatWindow.first(journal, Boat.Kind.STATEK));
    }
}
