package pl.mchosting.server.lowisko;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import pl.mchosting.server.api.SidebarPanel;
import pl.mchosting.server.api.SidebarPanel.Icon;

/**
 * What a player has to do for an animal that waits, and how they are told: in its {@link Bubble}, on the board at the right and
 * above the hotbar.
 *
 * @param fish what it wants from them; null as long as they have not asked
 * @param left seconds that it still waits
 */
record Errand(Stray stray, State state, Species fish, int left) {

    enum State {
        /** They have its fish and have to bring it. */
        BRINGS,
        /** They know what it wants and have to catch it. */
        CATCHES,
        /** They have heard of it and have to find it. */
        SEEKS
    }

    /** The most urgent one comes first. */
    static final Comparator<Errand> URGENT = Comparator.comparing(Errand::state).thenComparingInt(Errand::left);

    /** From here on the time is written in red, in seconds. */
    private static final int LATE = 120;

    /** Nothing if it does not wait for this player, or not any more. */
    static Optional<Errand> of(Stray stray, UUID player, Journal journal, int now) {
        if (!stray.waits(player)) {
            return Optional.empty();
        }
        Species wish = stray.wish(player).orElse(null);
        State state =
                wish == null ? State.SEEKS : stray.fish(player, journal).isPresent() ? State.BRINGS : State.CATCHES;
        return Optional.of(new Errand(stray, state, wish, stray.left(now)));
    }

    private boolean late() {
        return left < LATE;
    }

    /**
     * What stands in its cloud below the fish.
     *
     * @param near whether the player can give it the fish from where they are
     */
    List<Bubble.Line> lines(boolean near) {
        Bubble.Line name = new Bubble.Line(Bubble.fits(fish.label), fish.label, Bubble.INK, false);
        if (state == State.BRINGS) {
            return List.of(
                    name,
                    new Bubble.Line(WindowArt.Size.M, "Masz ją!", Bubble.GREEN, false),
                    new Bubble.Line(
                            WindowArt.Size.S,
                            near ? "Prawy przycisk: daj" : stray.animal.rare() ? "Podpłyń bliżej" : "Podejdź bliżej",
                            Bubble.GREEN,
                            false));
        }
        return List.of(
                name,
                new Bubble.Line(WindowArt.Size.S, fish.island.label, Bubble.SOFT, false),
                new Bubble.Line(WindowArt.Size.M, Groundbaits.clock(left), late() ? Bubble.RED : Bubble.INK, true));
    }

    /** Where the arrow of a captain points; nothing if they are where they have to be. */
    Optional<Instruments.Fish> goal(double x, double z) {
        return switch (state) {
            case BRINGS ->
                Optional.of(new Instruments.Fish(
                        stray.animal.label + " (" + Groundbaits.clock(left) + ")", stray.x, stray.z));
            case CATCHES ->
                Sea.zone(x, z) == fish.island
                        ? Optional.empty()
                        : Optional.of(new Instruments.Fish(
                                fish.label + ": " + fish.island.label, fish.island.x, fish.island.z));
            case SEEKS ->
                stray.animal.rare()
                        ? Optional.of(new Instruments.Fish("Coś dryfuje", stray.x, stray.z))
                        : Optional.empty();
        };
    }

    /** One line of the board at the right. */
    String row(boolean pack) {
        String time = (late() ? "<#ff8f7a>" : SidebarPanel.GREEN) + Groundbaits.clock(left);
        return switch (state) {
            case BRINGS ->
                SidebarPanel.labelled(Icon.PAW, time, pack, "Nakarm: " + stray.animal.label, stray.animal.label);
            case CATCHES -> SidebarPanel.labelled(Icon.PAW, time, pack, fish.label, stray.animal.label);
            case SEEKS -> {
                String near = stray.animal.rare() ? "Coś dryfuje!" : stray.animal.label + " na wyspie";
                String row = SidebarPanel.row(SidebarPanel.icon(Icon.PAW, pack) + SidebarPanel.GOLD + near, pack);
                yield SidebarPanel.fits(row)
                        ? row
                        : SidebarPanel.row(
                                SidebarPanel.icon(Icon.PAW, pack) + SidebarPanel.GOLD + stray.animal.label, pack);
            }
        };
    }

    /** The way back on foot, above the hotbar; {@code look} is where the player looks. */
    String way(double x, double z, double look) {
        return "<#8df07e><b>" + Instruments.arrow(x, z, look, stray.x, stray.z) + " " + stray.animal.label + "</b> "
                + Math.round(Math.hypot(stray.x - x, stray.z - z)) + " m   <white>czeka jeszcze "
                + (late() ? "<#ff8f7a>" : "<yellow>") + Groundbaits.clock(left);
    }

    /** Told once, when they see what it wants. */
    String told() {
        String wants = String.format(
                "<#%06x><b>%s</b></#%06x> <white>chce zjeść: <#%06x><b>%s</b></#%06x> <gray>(%s)</gray>.",
                stray.animal.colour(),
                stray.animal.label,
                stray.animal.colour(),
                fish.rarity.colour,
                fish.label,
                fish.rarity.colour,
                fish.island.label);
        return wants
                + (state == State.BRINGS
                        ? " <#8df07e>Masz ją! Kliknij prawym, a zwierzak popłynie z Tobą."
                        : " Czeka jeszcze <yellow>" + minutes(left) + "</yellow>."
                                + (stray.animal.rare() ? " <gray>Ta ryba bierze dalej od brzegu." : ""));
    }

    /** "10 minut", "2 minuty", "30 sekund". */
    static String minutes(int seconds) {
        long minutes = Math.round(seconds / 60.0);
        return seconds < 60
                ? seconds + " " + Words.form(seconds, "sekundę", "sekundy", "sekund")
                : minutes + " " + Words.form(minutes, "minutę", "minuty", "minut");
    }
}
