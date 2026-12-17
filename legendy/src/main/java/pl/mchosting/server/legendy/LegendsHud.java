package pl.mchosting.server.legendy;

import org.bukkit.entity.Player;
import pl.mchosting.server.legendy.Expedition.Member;

final class LegendsHud {
    private static final int MAX_SECONDS = 60;
    private static final int LEFT = 156;
    private static final int HP = 0xE400, WEAPON = 0xE480, ULT = 0xE4C0;
    private static final int FIRST_HELPER = 0xE540, HELPER_STRIDE = 0x40;

    private LegendsHud() {}

    static void send(Player player, Member member, int frame, int health) {
        char hp = (char) (HP + Math.clamp(health, 0, 100));
        char weapon = (char) (WEAPON + seconds(Math.max(member.chain.skill, member.weaponReady), frame));
        char ultimate = (char) (ULT + Math.clamp(member.chain.energy, 0, 100));
        String moveBack = LegendsUi.move(-65);
        String hud = LegendsUi.move(-LEFT)
                + hp
                + moveBack
                + weapon
                + LegendsUi.move(1)
                + ultimate
                + moveBack
                + helper(member, 0, frame)
                + LegendsUi.move(1)
                + helper(member, 1, frame)
                + moveBack
                + helper(member, 2, frame)
                + LegendsUi.move(1)
                + helper(member, 3, frame)
                + LegendsUi.move(LEFT - 65);
        player.sendActionBar(LegendsUi.glyphs(hud));
    }

    private static char helper(Member member, int index, int frame) {
        int seconds = index < member.roster.team.size() ? seconds(member.ready[index], frame) : MAX_SECONDS + 1;
        return (char) (FIRST_HELPER + index * HELPER_STRIDE + seconds);
    }

    static int seconds(int ready, int frame) {
        return Math.clamp((ready - frame + 3) / 4, 0, MAX_SECONDS);
    }
}
