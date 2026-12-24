package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendStyle.*;

import org.bukkit.Material;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.SquadArt.Canvas;
import pl.mchosting.server.legendy.WeaponArt.Sheet;
import pl.mchosting.server.legendy.vfx.Others;
import pl.mchosting.server.legendy.vfx.Quality;

/** How the effects of weapons look and sound to the player. Every choice is one click, what is chosen lights up. */
final class EffectsScreen extends WeaponScreen {
    /** The first slots of the two rows of three buttons, and the first of the five for the volume. */
    private static final int QUALITY = 9, OTHERS = 27, VOLUME = 39;
    /** What the player can choose, from left to right; the buttons are painted in this order. */
    private static final Quality[] QUALITIES = {Quality.LOW, Quality.HIGH, Quality.ULTRA};

    private static final int[] VOLUMES = {0, 25, 50, 75, 100};

    EffectsScreen(Menus menus, Member member, Way out) {
        super(menus, member, out);
    }

    @Override
    String name() {
        return "Efekty i dźwięk";
    }

    @Override
    int window() {
        return WeaponArt.EFFECTS;
    }

    @Override
    void draw(Canvas canvas) {
        for (int k = 0; k < QUALITIES.length; k++)
            if (VfxStage.quality(member) == QUALITIES[k])
                canvas.right(SquadArt.STEP * k).draw(Sheet.QUALITY, k);
        int others = VfxStage.others(member).ordinal();
        canvas.right(SquadArt.STEP * others).draw(Sheet.OTHERS, others);
        for (int k = 0; k < VOLUMES.length; k++)
            if (loadout.volume == VOLUMES[k]) canvas.right(18 * k).draw(Sheet.VOLUME, k);
    }

    @Override
    void fill() {
        String[] quality = {
            "Najmniej ozdób, gra chodzi najpłynniej.", "Tyle ozdób, ile trzeba.", "Najwięcej ozdób i cząsteczek."
        };
        for (int k = 0; k < QUALITIES.length; k++) {
            Quality choice = QUALITIES[k];
            option(
                    rect(QUALITY + 3 * k, QUALITY + 3 * k + 2),
                    VfxStage.quality(member) == choice,
                    "Efekty Twojej broni: " + choice.label,
                    quality[k],
                    () -> loadout.quality = choice.stored());
        }
        String[] others = {
            "Ataki innych graczy trochę prostsze niż Twoje.",
            "Z ataków innych graczy widać tylko główny kształt.",
            "Z ataków innych graczy zostaje tylko to, co ważne w walce."
        };
        for (Others choice : Others.values()) {
            int k = choice.ordinal();
            option(
                    rect(OTHERS + 3 * k, OTHERS + 3 * k + 2),
                    VfxStage.others(member) == choice,
                    "Efekty innych graczy: " + choice.label,
                    others[k],
                    () -> loadout.others = k);
        }
        for (int k = 0; k < VOLUMES.length; k++) {
            int choice = VOLUMES[k];
            option(
                    new int[] {VOLUME + k},
                    loadout.volume == choice,
                    choice == 0 ? "Bez dźwięku" : "Głośność " + choice + "%",
                    "Dźwięki ataków i umiejętności.",
                    () -> loadout.volume = choice);
        }
        doors();
    }

    private void option(int[] slots, boolean on, String name, String line, Runnable choose) {
        Builder about = item(on ? Material.LIME_DYE : Material.GRAY_DYE)
                .name((on ? SUCCESS + "✓ " : TURQUOISE) + name)
                .line(line);
        if (!on) about.action("LPM", "wybierz");
        area(
                slots,
                about.hidden(player).build(),
                on
                        ? null
                        : () -> {
                            choose.run();
                            member.save();
                            ping();
                            open();
                        });
    }
}
