package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendMenu.text;

import java.time.Duration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.TextDisplay;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;
import org.joml.Matrix4f;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.combat.Rarity;
import pl.mchosting.server.legendy.combat.WeaponSpec;

/**
 * The show a player gets for a new weapon: the light dims, a circle opens on the ground, the weapon rises out of
 * it spinning, bursts into the colour of its rarity and hangs in the air with its name. The weapon is already
 * saved when the show starts, so nothing is lost if the player leaves halfway.
 */
final class WeaponReveal {
    private static final float REST = 1.9f;

    private final Fray fray;
    private final Member member;
    private final WeaponSpec weapon;
    private final boolean fresh;
    private final Location spot;
    private final VfxStage.Palette palette;
    /** Tick of the burst and of the end, counted from the start. */
    private final int burst, end;

    private ItemDisplay model;
    private TextDisplay label;
    private int age;

    WeaponReveal(Fray fray, Member member, WeaponSpec weapon, boolean fresh) {
        this.fray = fray;
        this.member = member;
        this.weapon = weapon;
        this.fresh = fresh;
        Rarity rarity = weapon.rarity();
        burst = rarity.grand() ? 70 : 40;
        end = burst + (rarity.grand() ? 50 : 40);
        Location here = member.player.getLocation();
        Vector forward = here.getDirection().setY(0);
        if (forward.lengthSquared() < 1e-4) forward = new Vector(0, 0, 1);
        spot = here.clone().add(forward.normalize().multiply(3));
        spot.setDirection(forward);
        palette = new VfxStage.Palette(rarity.color, weapon.element().primary, rarity.color, Particle.END_ROD);
    }

    /** Advances the show by one tick; false when it is over. */
    boolean tick() {
        if (!member.player.isOnline() || !fray.room.party.contains(member)) {
            remove();
            return false;
        }
        if (age == 0) open();
        else if (age < burst && (age - 1) % 10 == 0) rise();
        else if (age == burst) burst();
        else if (age > burst && (age - burst) % 10 == 0) turn();
        if (age < burst && age % 2 == 0)
            fray.room.world.spawnParticle(
                    Particle.ENCHANT,
                    spot.clone().add(0, 1.2, 0),
                    weapon.rarity().grand() ? 6 : 3,
                    .8,
                    .8,
                    .8,
                    .4);
        if (++age <= end) return true;
        remove();
        member.tell(
                fresh
                        ? "<green>Nowa broń czeka w Zbrojowni • kliknij ją, aby wziąć do ręki."
                        : "<gray>Tę broń już masz • zamieniona na doświadczenie.");
        return false;
    }

    private void open() {
        Rarity rarity = weapon.rarity();
        if (rarity.grand())
            member.player.addPotionEffect(
                    new PotionEffect(PotionEffectType.DARKNESS, burst + 10, 0, false, false, false));
        fray.stage.play(CombatData.effect("reveal_circle"), spot, null, 1, palette, null);
        fray.sfx.shared("odkrycie_start", spot, 1, rarity.grand() ? 0.85 : 1.1);
        model = fray.room.world.spawn(spot.clone().add(0, 0.2, 0), ItemDisplay.class, e -> {
            e.setPersistent(false);
            e.setItemStack(WeaponItems.model(weapon));
            e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            e.setBrightness(new Display.Brightness(15, 15));
            e.setTransformationMatrix(new Matrix4f().scale(0.15f));
        });
    }

    /** The weapon climbs out of the circle, growing and spinning; one third of a turn per step. */
    private void rise() {
        float next = Math.min(1, (age + 9) / (float) (burst - 1));
        float eased = 1 - (1 - next) * (1 - next);
        model.setInterpolationDelay(0);
        model.setInterpolationDuration(10);
        model.setTransformationMatrix(new Matrix4f()
                .translate(0, REST * eased, 0)
                .rotateY((float) Math.toRadians(120 * ((age + 9) / 10)))
                .scale(0.15f + 1.35f * eased));
    }

    private void burst() {
        Rarity rarity = weapon.rarity();
        fray.stage.play(CombatData.effect("reveal_burst"), spot, null, 1, palette, null);
        if (rarity.grand()) fray.stage.play(CombatData.effect("reveal_grand"), spot, null, 1, palette, null);
        fray.sfx.shared(rarity.grand() ? "odkrycie_wielkie" : "odkrycie_blysk", spot, 1, 1);
        fray.room.world.spawnParticle(
                Particle.FIREWORK, spot.clone().add(0, REST, 0), rarity.grand() ? 90 : 35, .3, .3, .3, .25);
        member.player.removePotionEffect(PotionEffectType.DARKNESS);
        String name = "<" + rarity.tag + "><bold>" + weapon.name();
        label = fray.room.world.spawn(spot.clone().add(0, REST + 1.5, 0), TextDisplay.class, e -> {
            e.setPersistent(false);
            e.setBillboard(Display.Billboard.CENTER);
            e.setShadowed(true);
            e.setBrightness(new Display.Brightness(15, 15));
            e.text(text(name + "<newline><reset>" + rarity.styled() + " <gray>• " + weapon.title()));
        });
        for (Member viewer : fray.room.party)
            viewer.player.showTitle(Title.title(
                    text(name),
                    text(rarity.styled() + " <gray>• " + weapon.title()),
                    Title.Times.times(Duration.ofMillis(100), Duration.ofMillis(2200), Duration.ofMillis(500))));
        if (rarity.announced())
            Bukkit.getServer()
                    .broadcast(MiniMessage.miniMessage()
                            .deserialize(
                                    "<gold>✦ <white><player></white> zdobywa w Legendach broń: <" + rarity.tag
                                            + "><bold>" + weapon.name() + "</bold> <gray>(" + rarity.label + ")",
                                    Placeholder.unparsed("player", member.player.getName())));
    }

    /** After the burst the weapon keeps turning slowly so it can be admired from every side. */
    private void turn() {
        model.setInterpolationDelay(0);
        model.setInterpolationDuration(10);
        model.setTransformationMatrix(new Matrix4f()
                .translate(0, REST, 0)
                .rotateY((float) Math.toRadians(120 * ((burst + 8) / 10) + 30 * ((age - burst) / 10)))
                .scale(1.5f));
    }

    void remove() {
        if (model != null) model.remove();
        if (label != null) label.remove();
        model = null;
        label = null;
    }
}
