package pl.mchosting.server.legendy;

import java.util.function.IntFunction;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.event.inventory.InventoryType;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.combat.Perk;
import pl.mchosting.server.legendy.combat.WeaponSpec;

/**
 * The show of what a weapon has just learned (Fiq 2026-12-23): the picture of the new move from the HUD in the middle of
 * the screen, its button and name under it, a sound and sparks. A step of the {@link Tutorial} ends the same way. It
 * waits for a moment when it hides nothing: not in
 * a fight, not on the loading screen, not behind a window.
 */
final class Fanfare {
    /**
     * Something to show.
     *
     * @param picture characters of the HUD's font for a tick, since the light behind the picture turns
     * @param title what stands there for a player without the resource pack
     * @param below the line under it
     * @param lesson whether it is about a step of the tutorial
     */
    record News(IntFunction<String> picture, String title, String below, boolean lesson) {
        static News of(WeaponSpec weapon, Perk perk) {
            return new News(
                    now -> HudFace.learned(weapon.id(), perk, now), Fanfare.title(perk), line(weapon, perk), false);
        }

        /** The step before {@code next} is done; null when that was the last. */
        static News step(TutorialStep next) {
            String below = next == null
                    ? "Samouczek ukończony"
                    : LegendStyle.GOLD + next.number() + "/" + TutorialStep.COUNT + " " + LegendStyle.TEXT + next.title;
            return new News(now -> HudFace.medal(HudFace.Medal.DONE, now), "Brawo!", below, true);
        }
    }

    /** How long the picture stays, how often its light turns and how long it takes to go, in ticks. */
    private static final int TICKS = 50, TURN = 6, FADE = 8;

    final Member member;
    private final Fray fray;
    private final News news;
    private int age;

    Fanfare(Fray fray, Member member, News news) {
        this.fray = fray;
        this.member = member;
        this.news = news;
    }

    /** Whether nothing else asks for the player's attention. */
    static boolean quiet(Member m, Expedition room) {
        boolean fight = room.battle != null && !room.resting();
        return !fight
                && !room.arriving()
                && !room.plaza.hatchery.staged(m)
                && !room.fray.revealing(m)
                && m.fallen == null
                && !window(m);
    }

    private static boolean window(Member m) {
        InventoryType open = m.player.getOpenInventory().getType();
        return open != InventoryType.CRAFTING && open != InventoryType.CREATIVE;
    }

    /** Something came in between: what the player has hardly seen is shown again later. */
    void interrupted() {
        if (age < TICKS / 2) member.news.addFirst(news);
    }

    /** One tick of the show; false when it is over. */
    boolean tick() {
        if (!member.player.isOnline() || !fray.room.party.contains(member)) return false;
        if (!quiet(member, fray.room)) {
            interrupted();
            return false;
        }
        if (age == 0) begin();
        if (age % TURN == 0) draw(Math.min(TURN + 4, TICKS - age));
        if (age < 24 && age % 3 == 0) sparks();
        return ++age < TICKS;
    }

    private void begin() {
        Location at = member.player.getLocation();
        fray.sfx.shared(member, "poziom", at, 1, 1);
        fray.sfx.shared(member, "odkrycie_blysk", at, .8, 1.15);
        member.player.playSound(member.player, Sound.UI_TOAST_CHALLENGE_COMPLETE, .55f, 1.2f);
        fray.room.world.spawnParticle(Particle.TOTEM_OF_UNDYING, at.add(0, 1, 0), 26, .4, .6, .4, .28);
    }

    private void draw(int ticks) {
        Component below = LegendStyle.text(news.below);
        if (member.player.hasResourcePack())
            LegendsHud.show(member.player, news.picture.apply(fray.now), below, ticks + 2, FADE);
        else LegendsHud.plain(member.player, LegendStyle.text(LegendStyle.GOLD + news.title), below, ticks, FADE);
    }

    /** The line under the picture: the button and the move, or what the weapon does better now. */
    private static String line(WeaponSpec weapon, Perk perk) {
        return switch (perk) {
            case SWIFT -> LegendStyle.TEXT + "Umiejętności 15% szybciej";
            case GLOW -> LegendStyle.TEXT + "Twoja broń świeci";
            default -> LegendStyle.GOLD + "<bold>" + perk.key + "</bold> " + LegendStyle.TEXT + perk.title(weapon);
        };
    }

    static String title(Perk perk) {
        return switch (perk) {
            case SWIFT -> "Mistrzostwo broni";
            case GLOW -> "Mistrz broni";
            default -> "Nowy ruch!";
        };
    }

    /** Two sparks that climb around the player. */
    private void sparks() {
        Location at = member.player.getLocation();
        for (int side = 0; side < 2; side++) {
            double angle = age * .42 + side * Math.PI;
            fray.room.world.spawnParticle(
                    Particle.END_ROD,
                    at.clone().add(Math.cos(angle) * 1.1, .2 + age * .09, Math.sin(angle) * 1.1),
                    1,
                    0,
                    0,
                    0,
                    0);
        }
    }
}
