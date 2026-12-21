package pl.mchosting.server.legendy;

import java.time.Duration;
import java.util.Arrays;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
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
 * slots as item cooldowns. The weapon's skills are three pictures right of the hotbar, under their energy bar.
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
    /** A skill picture and the gap after it. */
    private static final int SLOT = 25, WIDTH = SLOT * 3 + 2;

    private static final int SKILL = 0xE400, SECONDS = 0xE410, PERCENT = 0xE450, ENERGY = 0xE4C0;
    private static final TextColor[] BRIGHT = {
        TextColor.color(0xFFB347), TextColor.color(0x5FD8FF), TextColor.color(0xD08BFF)
    };
    private static final TextColor DRY = TextColor.color(0x6F7A94), COOLING = TextColor.color(0x8A8A99);
    private static final TextColor CHARGING = TextColor.color(0x8D6BB0), WHITE = TextColor.color(0xFFFFFF);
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
    static void skills(Member m, Expedition room, int now) {
        Fighter fighter = m.fighter;
        int step = HudFace.energyStep(fighter.energy(), Fighter.ENERGY_MAX);
        boolean charged = m.chain.energy >= 100;
        Component hud = LegendsUi.glyphs(LegendsUi.move(LEFT))
                .append(skill(0, fighter, Slot.SKILL1, now))
                .append(LegendsUi.glyphs(LegendsUi.move(1)))
                .append(skill(1, fighter, Slot.SKILL2, now))
                .append(LegendsUi.glyphs(LegendsUi.move(1)))
                .append(LegendsUi.glyphs(Character.toString(SKILL + 2))
                        .color(charged ? (now / 6 % 2 == 0 ? WHITE : BRIGHT[2]) : CHARGING))
                .append(LegendsUi.glyphs(
                        charged ? "" : LegendsUi.move(-SLOT) + (char) (PERCENT + Math.clamp(m.chain.energy, 0, 99))))
                .append(LegendsUi.glyphs(
                        LegendsUi.move(-WIDTH) + (char) (ENERGY + step) + LegendsUi.move(-LEFT - WIDTH)));
        m.player.sendActionBar(hud);
    }

    private static Component skill(int index, Fighter fighter, Slot slot, int now) {
        int left = fighter.cooldownLeft(slot, now);
        boolean affordable = fighter.energy() >= fighter.weapon().move(slot, 0).cost();
        Component picture = LegendsUi.glyphs(Character.toString(SKILL + index))
                .color(
                        switch (HudFace.mark(left, affordable)) {
                            case READY -> BRIGHT[index];
                            case DRY -> DRY;
                            case COOLING -> COOLING;
                        });
        if (left <= 0) return picture;
        return picture.append(LegendsUi.glyphs(LegendsUi.move(-SLOT) + (char) (SECONDS + HudFace.seconds(left) - 1)));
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
