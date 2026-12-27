package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Colours a player tries on a boat at the painter's, before anything is painted or paid. Only one of them can be a paint the
 * player does not have: whoever turns to another coat leaves it behind.
 *
 * @param coat the one that gets the next colour
 * @param coats what the boat would look like
 */
record PaintTrial(Boat boat, int coat, List<Optional<Paint>> coats) {

    /** What the big button does. */
    enum Step {
        PAINT,
        BUY,
        /** The paint has to be earned. */
        LOCKED,
        /** The boat looks like this already. */
        DONE
    }

    static PaintTrial of(Journal journal, Boat boat) {
        return new PaintTrial(boat, 0, journal.paintwork.on(boat));
    }

    Optional<Paint> paint() {
        return coats.get(coat);
    }

    PaintTrial with(Paint paint) {
        List<Optional<Paint>> next = new ArrayList<>(coats);
        next.set(coat, Optional.of(paint));
        return new PaintTrial(boat, coat, List.copyOf(next));
    }

    PaintTrial turn(Journal journal, int other) {
        List<Optional<Paint>> next = new ArrayList<>(coats);
        if (paint().filter(paint -> !Paintwork.has(journal, paint)).isPresent()) {
            next.set(coat, journal.paintwork.on(boat).get(coat));
        }
        return new PaintTrial(boat, other, List.copyOf(next));
    }

    /** All colours from the shipyard. */
    PaintTrial plain() {
        return new PaintTrial(boat, coat, Collections.nCopies(Paintwork.COATS, Optional.empty()));
    }

    boolean isPlain() {
        return coats.stream().allMatch(Optional::isEmpty);
    }

    List<Integer> colours() {
        return Paintwork.colours(boat, coats);
    }

    Step step(Journal journal) {
        Optional<Paint> missing = paint().filter(paint -> !Paintwork.has(journal, paint));
        if (missing.isPresent()) {
            return missing.get().deed.isPresent() ? Step.LOCKED : Step.BUY;
        }
        return coats.equals(journal.paintwork.on(boat)) ? Step.DONE : Step.PAINT;
    }

    /** Buys the paint that is missing and paints the boat. */
    Shop.Answer paint(Journal journal) {
        switch (step(journal)) {
            case LOCKED -> {
                return Shop.Answer.NOT_SOLD;
            }
            case DONE -> {
                return Shop.Answer.OWNED;
            }
            case BUY -> {
                Shop.Answer answer = Shop.buy(journal, paint().orElseThrow());
                if (answer != Shop.Answer.DONE) {
                    return answer;
                }
            }
            case PAINT -> {}
        }
        journal.paintwork.put(boat, coats);
        return Shop.Answer.DONE;
    }
}
