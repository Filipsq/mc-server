package pl.mchosting.server.legendy;

import java.time.Duration;
import java.util.Arrays;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.combat.Fighter;
import pl.mchosting.server.legendy.combat.WeaponSpec.Slot;

/**
 * The combat HUD. The game's own bars carry the numbers every player already reads: hearts are the team's health,
 * the experience bar is the ultimate's charge and its level the combo. Companion cooldowns lie on their hotbar
 * slots as item cooldowns. The weapon's skills are three pictures right of the hotbar.
 *
 * <p>Hearts and experience are only told to the client, the player's real health and experience stay untouched.
 */
final class LegendsHud {
    /** What the client was told last, so that packets go out only when something changed. */
    static final class Shown {
        private int hearts = -1, charge = -1, combo = -1, sentAt = -100;
        private final int[] ready = new int[4];
        private final int[] helpers = new int[4];

        Shown() {
            Arrays.fill(ready, Integer.MIN_VALUE);
        }
    }

    /** Distance of the first skill picture from the middle of the screen; the hotbar ends at 91. */
    private static final int LEFT = 97;
    /** What the PPM, Shift+PPM and F pictures advance the text by: their width in the pack and one pixel. */
    private static final int[] ADVANCE = {25, 41, 25};

    private static final int WIDTH = ADVANCE[0] + 1 + ADVANCE[1] + 1 + ADVANCE[2];
    /** Glyphs of the font {@code mchosting:legends_ui}, drawn by {@code resourcepack/legends_hud.py}. */
    private static final int SKILL = 0xE400, ULTIMATE = 0xE408, CHARGE = 0xE40C, SECONDS = 0xE420;

    private static final int CHARGE_ROWS = 18;
    /** The client forgets what it was told when the server sends the real values, so they are repeated. */
    private static final int REPEAT = 20;
    /** Ticks of one room frame; companion cooldowns are counted in frames. */
    private static final int FRAME = 5;

    private LegendsHud() {}

    /** Hearts, experience bar and companion cooldowns; works without the resource pack too. */
    static void bars(Member m, Expedition room, int now) {
        Player player = m.player;
        Shown shown = m.shown;
        int hearts = HudFace.halfHearts(room.battle == null ? 100 : room.battle.health);
        int charge = Math.clamp(m.chain.energy, 0, 100);
        int combo = HudFace.combo(m.fighter.streak(now));
        boolean repeat = now - shown.sentAt >= REPEAT;
        if (repeat || hearts != shown.hearts) {
            var max = player.getAttribute(Attribute.MAX_HEALTH);
            player.sendHealthUpdate((max == null ? 20 : max.getValue()) * hearts / 20, 20, 5);
        }
        if (repeat || charge != shown.charge || combo != shown.combo) player.sendExperienceChange(charge / 100f, combo);
        if (repeat) shown.sentAt = now;
        shown.hearts = hearts;
        shown.charge = charge;
        shown.combo = combo;
        helpers(m, room.frame);
    }

    /** Lays the cooldown of every companion over its hotbar slot, with the seconds left as the item count. */
    private static void helpers(Member m, int frame) {
        var inventory = m.player.getInventory();
        for (int i = 0; i < m.shown.ready.length && i < m.roster.team.size(); i++) {
            ItemStack item = inventory.getItem(i + 1);
            if (item == null) continue;
            int hero = m.roster.team.get(i);
            int left = Math.max(0, m.ready[i] - frame) * FRAME;
            if (m.ready[i] != m.shown.ready[i] || hero != m.shown.helpers[i]) {
                m.player.setCooldown(item, left);
                m.shown.ready[i] = m.ready[i];
                m.shown.helpers[i] = hero;
            }
            int count = Math.max(1, HudFace.seconds(left));
            if (item.getAmount() != count) {
                item.setAmount(count);
                inventory.setItem(i + 1, item);
            }
        }
    }

    /** The weapon's skills right of the hotbar; needs the resource pack. */
    static void skills(Member m, int now) {
        Fighter fighter = m.fighter;
        int charge = Math.clamp(m.chain.energy, 0, 100);
        char ultimate = charge >= 100
                ? (char) (ULTIMATE + now / 6 % 2)
                : (char) (CHARGE + HudFace.chargeRows(charge, CHARGE_ROWS));
        m.player.sendActionBar(LegendsUi.glyphs(LegendsUi.move(LEFT)
                + skill(0, fighter, Slot.SKILL1, now)
                + LegendsUi.move(1)
                + skill(1, fighter, Slot.SKILL2, now)
                + LegendsUi.move(1)
                + ultimate
                + LegendsUi.move(-LEFT - WIDTH)));
    }

    private static String skill(int index, Fighter fighter, Slot slot, int now) {
        int left = fighter.cooldownLeft(slot, now);
        boolean affordable = fighter.energy() >= fighter.weapon().move(slot, 0).cost();
        String picture = Character.toString(
                SKILL + index * 4 + HudFace.mark(left, affordable).ordinal());
        if (left <= 0) return picture;
        return picture + LegendsUi.move(-ADVANCE[index]) + (char) (SECONDS + index * 0x40 + HudFace.seconds(left) - 1);
    }

    /** Gives the player's real hearts and experience back when they leave the game. */
    static void reset(Player player) {
        player.sendHealthUpdate();
        player.sendExperienceChange(player.getExp(), player.getLevel());
        var inventory = player.getInventory();
        for (int slot = 1; slot <= 4; slot++) {
            ItemStack item = inventory.getItem(slot);
            if (item != null) player.setCooldown(item, 0);
        }
    }

    static void notice(Player player, Component message, int ticks) {
        if (player.hasResourcePack())
            player.showTitle(Title.title(
                    Component.empty(),
                    message,
                    Title.Times.times(Duration.ZERO, Duration.ofMillis(ticks * 50L), Duration.ofMillis(200))));
        else player.sendActionBar(message);
    }
}
