package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendStyle.*;

import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import pl.mchosting.server.legendy.Expedition.Member;

/** The window "Ustawienia kompanów": every choice is one click, what is chosen lights up. */
final class CompanionSettingsScreen extends MenuScreen {
    /** Number of the window in the area "team", and the lit picture of the first button (legendy_gui_companions.py). */
    private static final int WINDOW = 6, CHOSEN = 0xE500;

    private static final int[] RESET = {48, 49, 50};

    private final PaintedScreen.Way out;

    CompanionSettingsScreen(Menus menus, Member member, PaintedScreen.Way out) {
        super(menus, member);
        this.out = out;
    }

    @Override
    Component title() {
        var title = new MenuArt.Title(TEAM + 4 * WINDOW, true);
        for (CompanionChoice choice : CompanionChoice.values())
            if (on(choice)) title.overlay((char) (CHOSEN + choice.ordinal()), choice.width(), choice.left());
        return title.build(player, "<white><bold>Ustawienia kompanów</bold>");
    }

    private boolean on(CompanionChoice choice) {
        return choice.on(member.settings, VfxStage.quality(member));
    }

    @Override
    void fill() {
        for (CompanionChoice choice : CompanionChoice.values()) {
            boolean on = on(choice);
            var button = item(on ? Material.LIME_DYE : Material.GRAY_DYE)
                    .name((on ? SUCCESS + "✓ " : TURQUOISE) + choice.label);
            choice.says.forEach(button::line);
            if (choice.switches()) button.action("LPM", on ? "wyłącz" : "włącz");
            else if (!on) button.action("LPM", "wybierz");
            area(
                    choice.slots(),
                    button.hidden(player).build(),
                    on && !choice.switches() ? null : () -> choose(choice.press(member.settings)));
        }
        area(
                RESET,
                item(Material.CLOCK)
                        .name(GOLD + "Przywróć ustawienia standardowe")
                        .line("Tylko te z tego okna.")
                        .action("LPM", "przywróć")
                        .hidden(player)
                        .build(),
                () -> choose(CompanionSettings.USUAL));
        back(out.where(), out.open());
        close();
    }

    private void choose(CompanionSettings next) {
        if (!next.equals(member.settings)) {
            member.settings(next);
            member.sight(true);
            menus.room(member).companionsChanged(member);
        }
        ping();
        open();
    }
}
