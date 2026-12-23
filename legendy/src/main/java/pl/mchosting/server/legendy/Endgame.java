package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendMenu.text;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.event.ClickCallback;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import pl.mchosting.server.legendy.Expedition.Member;

/**
 * "Co dalej w Legendach": tells a player who has finished the first region how the game goes on and what waits after
 * the last dungeon (Fiq 2026-12-23: "po ukończeniu pierwszego segmentu, żeby człowiek wiedział, jak endgame działa").
 * It opens by itself once; later it is behind the counter of the Masters' Trials.
 */
final class Endgame {
    /** Dungeons of the first region. */
    static final int FIRST_REGION = 5;

    private static final String SEEN = "endgame_seen";
    private static final int WIDTH = 300;

    record Topic(Material icon, String text) {}

    private Endgame() {}

    /** Whether the window should open by itself now. */
    static boolean due(Member m) {
        return m.completedDungeons() >= FIRST_REGION && Plaza.get(m, SEEN) == 0;
    }

    /** What the window says, with the real numbers of the game. */
    static List<Topic> topics(int completed) {
        List<Topic> topics = new ArrayList<>();
        topics.add(new Topic(
                Material.FILLED_MAP,
                completed >= UltimateEgg.DUNGEON
                        ? "<gold>Wszystkie lochy ukończone</gold><newline>Próby Mistrzów są już otwarte."
                        : "<gold>Lochy: " + completed + " z " + UltimateEgg.DUNGEON + "</gold><newline>"
                                + Atlas.REGIONS.length + " krain po 5 lochów. Każda ma swoich wrogów, bossa i jajka."));
        topics.add(new Topic(
                Material.NETHER_STAR,
                "<gold>Potem Próby Mistrzów</gold><newline>Otwierają się po lochu " + UltimateEgg.DUNGEON + "."));
        for (Challenge trial : Challenge.TRIALS)
            topics.add(new Topic(icon(trial), "<aqua>" + trial.title + "</aqua><newline>" + trial.tagline()));
        topics.add(new Topic(
                Material.TURTLE_EGG,
                "<light_purple>Jajko Ultimate</light_purple><newline>Próby dają tęczowe skorupki. " + UltimateEgg.SHELLS
                        + " skorupek otwiera jajko z najsilniejszymi postaciami."));
        topics.add(new Topic(
                Material.OAK_DOOR,
                "<white>Zawsze możesz wyjść</white><newline>Między mapami wybierasz portal Dalej albo Wyjdź."
                        + " To, co zdobyte, zostaje."));
        return topics;
    }

    private static Material icon(Challenge trial) {
        return switch (trial) {
            case NIGHTMARE -> Material.WITHER_SKELETON_SKULL;
            case RUSH -> Material.DRAGON_HEAD;
            case TOWER -> Material.LADDER;
            default -> Material.BELL;
        };
    }

    static void show(Member m) {
        Plaza.set(m, SEEN, 1);
        List<DialogBody> body = new ArrayList<>();
        for (Topic topic : topics(m.completedDungeons()))
            body.add(DialogBody.item(
                    new ItemStack(topic.icon),
                    DialogBody.plainMessage(text("<gray>" + topic.text), WIDTH),
                    false,
                    false,
                    16,
                    16));
        ActionButton trials = ActionButton.create(
                text("<gold>Zobacz Próby Mistrzów"),
                null,
                150,
                DialogAction.customClick(
                        (answer, audience) -> LegendyPlugin.menus().trials(m),
                        ClickCallback.Options.builder().uses(1).build()));
        ActionButton close = ActionButton.create(text("<white>Gram dalej"), null, 150, null);
        m.player.showDialog(Dialog.create(factory -> factory.empty()
                .base(DialogBase.builder(text("<gold>Co dalej w Legendach?"))
                        .body(body)
                        .build())
                .type(DialogType.confirmation(close, trials))));
    }
}
