package pl.mchosting.server.legendy;

import java.util.Locale;
import pl.mchosting.server.legendy.act.Act;

/** What the menus say about the attack of a companion; the attack itself is an {@link Act}. */
record Technique(int hero) {
    static Technique of(int hero) {
        return new Technique(hero);
    }

    String name() {
        return CombatData.acts().of(hero, 0).name();
    }

    /** What it does with {@code stars} stars, how far it reaches and how wide it strikes. */
    String description(int stars) {
        Act act = CombatData.acts().of(hero, stars);
        return String.format(
                Locale.forLanguageTag("pl"),
                "%s • zasięg %.1f • promień %.1f",
                act.look(),
                CombatData.acts().range(hero, stars),
                act.radius());
    }
}
