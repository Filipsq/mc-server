package pl.mchosting.server.legendy;

import java.time.Duration;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.entity.Player;
import pl.mchosting.server.legendy.Expedition.Member;

final class LegendsHud {
    private static final int LEFT = 54, WIDTH = 105, MAX_SECONDS = 60;
    private static final int HP = 0xE400, WEAPON = 0xE480, ULT = 0xE4C0;
    private static final int FIRST_HELPER = 0xE540, HELPER_STRIDE = 0x40;

    private LegendsHud() {}

    static void send(Member member, Expedition room) {
        if (!member.player.hasResourcePack()) return;
        char hp = (char) (HP + Math.clamp(room.battle.health, 0, 100));
        int cooldown =
                member.fighter.cooldownLeft(pl.mchosting.server.legendy.combat.WeaponSpec.Slot.SKILL1, room.fray.now);
        char weapon = (char) (WEAPON + seconds(room.frame + (cooldown + 4) / 5, room.frame));
        char ultimate = (char) (ULT + Math.clamp(member.chain.energy, 0, 100));
        String rewind = LegendsUi.move(-WIDTH);
        String gap = LegendsUi.move(1);
        String hud = LegendsUi.move(LEFT)
                + hp
                + rewind
                + weapon
                + gap
                + ultimate
                + rewind
                + helper(member, 0, room.frame)
                + gap
                + helper(member, 1, room.frame)
                + rewind
                + helper(member, 2, room.frame)
                + gap
                + helper(member, 3, room.frame)
                + LegendsUi.move(-LEFT - WIDTH);
        member.player.sendActionBar(LegendsUi.glyphs(hud));
    }

    static void notice(Player player, Component message, int ticks) {
        if (player.hasResourcePack())
            player.showTitle(Title.title(
                    Component.empty(),
                    message,
                    Title.Times.times(Duration.ZERO, Duration.ofMillis(ticks * 50L), Duration.ofMillis(200))));
        else player.sendActionBar(message);
    }

    private static char helper(Member member, int index, int frame) {
        int seconds = index < member.roster.team.size() ? seconds(member.ready[index], frame) : MAX_SECONDS + 1;
        return (char) (FIRST_HELPER + index * HELPER_STRIDE + seconds);
    }

    static int seconds(int ready, int frame) {
        return Math.clamp((ready - frame + 3) / 4, 0, MAX_SECONDS);
    }
}
