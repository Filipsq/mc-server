package pl.mchosting.server.legendy;

import java.time.Duration;
import java.util.Arrays;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.ShadowColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.kyori.adventure.title.Title;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.combat.Fighter;
import pl.mchosting.server.legendy.combat.Perk;
import pl.mchosting.server.legendy.combat.WeaponSpec.Slot;

/**
 * The combat HUD. The game's own bars carry the numbers every player already reads: hearts are the team's health,
 * the experience bar is the ultimate's charge and its level the combo. Companion cooldowns lie on their hotbar
 * slots as item cooldowns. The weapon's attacks are pictures with their buttons: the left
 * button's two left of the hotbar, both skills and the ultimate right of it.
 *
 * <p>Hearts and experience are only told to the client, the player's real health and experience stay untouched.
 */
final class LegendsHud {
    /** What the client was told last, so that packets go out only when something changed. */
    static final class Shown {
        private int hearts = -1, charge = -1, combo = -1, sentAt = -100;
        private final int[] ready = new int[Roster.TEAM_MAX];
        private final int[] helpers = new int[Roster.TEAM_MAX];
        private final HudFace.Clock[] clocks = {new HudFace.Clock(), new HudFace.Clock()};
        private final HudFace.Guard guard = new HudFace.Guard();
        private Battle battle;
        private String weapon = "";

        Shown() {
            Arrays.fill(ready, Integer.MIN_VALUE);
        }
    }

    /** Pictures of the weapon skills, drawn by {@code resourcepack/legends_hud.py}. */
    private static final Key FONT = Key.key("mchosting", "legendy_hud");

    /** The client forgets what it was told when the server sends the real values, so they are repeated. */
    private static final int REPEAT = 20;
    /** Ticks of one room frame; companion cooldowns are counted in frames. */
    private static final int FRAME = 5;
    /** In place of the frame a companion is ready on: it waits for its turn ({@link CastQueue}). */
    private static final int WAITING = -1;

    private static final Slot[] SKILLS = {Slot.SKILL1, Slot.SKILL2};

    private LegendsHud() {}

    /** Hearts, experience bar and companion cooldowns; works without the resource pack too. */
    static void bars(Member m, Expedition room, int now) {
        Player player = m.player;
        Shown shown = m.shown;
        int hearts = room.battle == null ? 20 : HudFace.halfHearts(room.battle.health, room.battle.vigor);
        // In a fight the bar of an ultimate the weapon has not learned yet stays empty; on the plaza it can be tried.
        boolean ultimate = room.battle == null || Perk.ULTIMATE.open(m.weaponLevel());
        int charge = ultimate ? Math.clamp(m.chain.energy, 0, 100) : 0;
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
        helpers(m, room);
    }

    /**
     * Lays the cooldown of every companion over its hotbar slot, with the seconds left as the item count; or, when it
     * was called for and waits for its turn, the time until then.
     */
    private static void helpers(Member m, Expedition room) {
        var inventory = m.player.getInventory();
        for (int i = 0; i < m.shown.ready.length && i < m.roster.team.size(); i++) {
            ItemStack item = inventory.getItem(i + 1);
            if (item == null) continue;
            int hero = m.roster.team.get(i);
            int turn = room.waiting(m, hero);
            int left = turn > 0 ? turn : Math.max(0, m.ready[i] - room.frame) * FRAME;
            int shown = turn > 0 ? WAITING : m.ready[i];
            if (shown != m.shown.ready[i] || hero != m.shown.helpers[i]) {
                m.player.setCooldown(item, left);
                m.shown.ready[i] = shown;
                m.shown.helpers[i] = hero;
            }
            int count = Math.max(1, HudFace.seconds(left));
            if (item.getAmount() != count) {
                item.setAmount(count);
                inventory.setItem(i + 1, item);
            }
        }
    }

    /** The weapon's attacks on both sides of the hotbar; needs the resource pack. */
    static void skills(Member m, Battle battle, int now) {
        Fighter fighter = m.fighter;
        Shown shown = m.shown;
        String weapon = fighter.weapon().id();
        if (!weapon.equals(shown.weapon)) for (HudFace.Clock clock : shown.clocks) clock.restart();
        shown.weapon = weapon;
        boolean[] affordable = new boolean[SKILLS.length];
        for (int i = 0; i < SKILLS.length; i++) {
            shown.clocks[i].update(fighter.cooldownLeft(SKILLS[i], now), now);
            affordable[i] =
                    fighter.energy() >= fighter.weapon().move(SKILLS[i], 0).cost();
        }
        if (battle != shown.battle) shown.guard.restart();
        shown.battle = battle;
        shown.guard.update(battle.shield, now);
        Component beside = Tutorial.active(m) ? m.tutorial.beside(now) : Component.empty();
        m.player.sendActionBar(Component.text(
                        HudFace.skills(weapon, m.weaponLevel(), shown.clocks, affordable, m.chain.energy, now)
                                + HudFace.guard(shown.guard, now),
                        NamedTextColor.WHITE)
                .font(FONT)
                .shadowColor(ShadowColor.none())
                .append(beside));
    }

    /** Shows pictures of this font in the middle of the screen for a moment, with a line of text under them. */
    static void show(Player player, String pictures, Component below, int ticks, int fade) {
        plain(
                player,
                Component.text(pictures, NamedTextColor.WHITE).font(FONT).shadowColor(ShadowColor.none()),
                below,
                ticks,
                fade);
    }

    /** The same in plain letters, for a player without the resource pack. */
    static void plain(Player player, Component title, Component below, int ticks, int fade) {
        player.showTitle(Title.title(
                title,
                below,
                Title.Times.times(Duration.ZERO, Duration.ofMillis(ticks * 50L), Duration.ofMillis(fade * 50L))));
    }

    /** Gives the player's real hearts and experience back when they leave the game. */
    static void reset(Player player) {
        player.sendHealthUpdate();
        player.sendExperienceChange(player.getExp(), player.getLevel());
        var inventory = player.getInventory();
        for (int slot = 1; slot <= Roster.TEAM_MAX; slot++) {
            ItemStack item = inventory.getItem(slot);
            if (item != null) player.setCooldown(item, 0);
        }
    }

    /** Small letters under the crosshair, for what is good to know but must not hide the fight (Fiq 2026-12-23). */
    private static final Key WHISPER = Key.key("mchosting", "legendy_szept");

    /** Characters those letters have; anything else is written as usual. */
    static final String WHISPERS =
            " !\"#$%&'()*+,-./0123456789:;<=>?@ABCDEFGHIJKLMNOPQRSTUVWXYZ[\\]^_`abcdefghijklmnopqrstuvwxyz{|}~"
                    + "ąćęłńóśźżĄĆĘŁŃÓŚŹŻ•✓✗★…–—·→←×↑▸◆";

    /** Those of them with an even number of columns; spaces are not pictures and need nothing behind them. */
    static final String EVEN = "*,-;<>`cfklr~ć▸";
    /** Behind a letter they take back what the game moves its pen too far, so that one GUI pixel is left. */
    static final char AFTER_ODD = '\uE000', AFTER_EVEN = '\uE001';

    /** Like {@link #notice}, but small. */
    static void whisper(Player player, String message, int ticks) {
        Component text = LegendStyle.text(message);
        notice(player, player.hasResourcePack() && fits(text) ? small(text) : text, ticks);
    }

    /** The text in the small letters. Their shadow is in the picture, and bold would draw them twice, a letter apart. */
    private static Component small(Component text) {
        return spaced(text)
                .font(WHISPER)
                .shadowColor(ShadowColor.none())
                .decoration(TextDecoration.BOLD, TextDecoration.State.FALSE);
    }

    private static Component spaced(Component text) {
        Component own = text instanceof TextComponent words ? words.content(spaced(words.content())) : text;
        return own.decoration(TextDecoration.BOLD, TextDecoration.State.NOT_SET)
                .children(text.children().stream().map(LegendsHud::spaced).toList());
    }

    /** Puts the pen back behind every letter. */
    static String spaced(String words) {
        StringBuilder out = new StringBuilder(words.length() * 2);
        for (char c : words.toCharArray()) {
            out.append(c);
            if (c != ' ') out.append(EVEN.indexOf(c) >= 0 ? AFTER_EVEN : AFTER_ODD);
        }
        return out.toString();
    }

    private static boolean fits(Component text) {
        return PlainTextComponentSerializer.plainText().serialize(text).chars().allMatch(c -> WHISPERS.indexOf(c) >= 0);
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
