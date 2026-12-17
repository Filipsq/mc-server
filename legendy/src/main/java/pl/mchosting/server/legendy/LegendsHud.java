package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendMenu.text;

import java.util.List;
import net.kyori.adventure.text.Component;
import pl.mchosting.server.legendy.Expedition.Member;

final class LegendsHud {
    private LegendsHud() {}

    static void append(List<Component> lines, Member member, Expedition room) {
        int hp = Math.clamp(room.battle.health, 0, 100);
        int filled = (hp + 4) / 5;
        String tint = hp <= 25 ? "<red>" : hp <= 50 ? "<gold>" : "<green>";
        lines.add(Component.empty());
        lines.add(text(tint + "<bold>❤ HP  " + hp + " / 100"));
        lines.add(text(tint + "▌".repeat(filled) + "<dark_gray>" + "▌".repeat(20 - filled)));
        lines.add(text("<white>PPM " + timer(Math.max(member.chain.skill, member.weaponReady), room.frame)
                + "  <light_purple>ULT <white>" + member.chain.energy + "%"));
        for (int i = 0; i < member.roster.team.size(); i++) {
            int id = member.roster.team.get(i);
            String name = Roster.NAMES[id].split(" • ")[0];
            lines.add(text("<aqua>" + (i + 2) + " <white>" + name + "  " + timer(member.ready[i], room.frame)));
        }
    }

    private static String timer(int ready, int frame) {
        int seconds = seconds(ready, frame);
        return seconds == 0 ? "<green>✔" : "<yellow>" + seconds + "s";
    }

    static int seconds(int ready, int frame) {
        return Math.max(0, (ready - frame + 3) / 4);
    }
}
