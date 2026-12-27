package pl.mchosting.server.lowisko;

import java.util.Locale;
import java.util.Optional;

/** Which fish everybody in the game hears of: the oldest and rarest kinds, and a monster of any kind. */
final class Fame {

    private Fame() {}

    /** What is told about a fish, with the name of the angler left open as {@code <imie>}; empty for an ordinary one. */
    static Optional<String> of(Catch fish) {
        boolean old = fish.rarity().compareTo(Rarity.PRADAWNA) >= 0;
        boolean monster = fish.weight() == Weight.POTWOR;
        if (!old && !monster) {
            return Optional.empty();
        }
        String colour = "<#" + String.format("%06x", old ? fish.rarity().colour : fish.weight().colour) + ">";
        String what = !old
                ? fish.weight().label
                : fish.rarity().label + " ryba"
                        + (monster ? " i " + fish.weight().label.toLowerCase(Locale.ROOT) : "");
        return Optional.of(colour + "★ <white>Na wędkę gracza <#ffe27a><imie></#ffe27a> trafia " + colour + "<b>" + what
                + "</b><white>: <b>" + Species.label(fish.species()) + "</b>, " + Fish.weight(fish.grams() / 1000.0)
                + " <gray>(" + Words.shells(fish.value()) + ")");
    }
}
