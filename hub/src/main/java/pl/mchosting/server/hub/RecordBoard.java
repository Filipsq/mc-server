package pl.mchosting.server.hub;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import pl.mchosting.server.api.ParkourCourses;

/** The board with the best times of the climb on the great tree, beside its start. */
final class RecordBoard {

    static final int ROWS = 5;

    private RecordBoard() {}

    static Component text(List<ParkourCourses.Best> best) {
        List<Component> rows = new ArrayList<>();
        rows.add(HubText.text("<#ffe27a><b>" + Climb.NAME + "</b>"));
        if (best.isEmpty()) {
            rows.add(HubText.text("<gray>Nikt jeszcze tam nie wszedł."));
            rows.add(HubText.text("<white>Bądź pierwszy!"));
        }
        for (int i = 0; i < Math.min(ROWS, best.size()); i++) {
            rows.add(HubText.text(
                    "<gray>" + (i + 1) + ". <white><name></white> <#ffe27a><time>",
                    Placeholder.unparsed("name", best.get(i).playerName()),
                    Placeholder.unparsed("time", time(best.get(i).millis()))));
        }
        return Component.join(JoinConfiguration.newlines(), rows);
    }

    /** For example {@code 1:02.345}, as in the Parkour game. */
    static String time(long millis) {
        return String.format(Locale.ROOT, "%d:%02d.%03d", millis / 60_000, millis / 1000 % 60, millis % 1000);
    }
}
