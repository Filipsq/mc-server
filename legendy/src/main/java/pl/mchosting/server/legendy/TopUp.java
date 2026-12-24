package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendStyle.*;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.entity.Player;
import pl.mchosting.server.api.Mcoins;
import pl.mchosting.server.legendy.Alchemy.Money;
import pl.mchosting.server.legendy.Expedition.Member;

/**
 * The way from the mcoins of a player to the website where they are bought (Fiq 2026-12-24: "jak klikam mcoin, to powinno
 * mi dać linka, żebym mógł doładować, albo od razu do sklepu w internecie"). A server cannot open a page by itself, only a
 * click of the player can, so the window has one button that does. It stays open behind the browser and leads back to where
 * the player came from. The same link stands in the chat, as in the wardrobe, for games that do not show such windows.
 */
final class TopUp {
    /** The address as players read it. */
    static final String ADDRESS = Mcoins.SHOP_URL.replaceFirst("^https://", "");

    private static final int WIDTH = 260, BUTTON = 150;

    private TopUp() {}

    /**
     * Shows the window instead of the one that is open. {@code missing} mcoins are what the player lacks for the thing they
     * clicked, 0 when they only want more; {@code back} opens the window they came from.
     */
    static void open(Member m, long missing, Runnable back) {
        Player player = m.player;
        player.closeInventory();
        player.sendMessage(link());
        player.showDialog(dialog(
                words(player.getName(), Alchemy.purse(m, Money.MCOINS), missing),
                DialogAction.customClick(
                        (answer, audience) -> {
                            // First this window: nothing opens instead of it when a dungeon has begun meanwhile.
                            player.closeDialog();
                            back.run();
                        },
                        ClickCallback.Options.builder().uses(1).build())));
    }

    /** What the window says: how much there is and is missing, and how the mcoins get here. */
    static List<Component> words(String nick, long mcoins, long missing) {
        String purse = TEXT + "Masz " + GOLD + Alchemy.mcoins(Math.max(0, mcoins));
        if (missing > 0) purse += TEXT + ", brakuje Ci " + WARNING + Alchemy.mcoins(missing);
        return List.of(
                text(purse + TEXT + "."),
                text(
                        MUTED + "Sklep otworzy się w przeglądarce. Wpisz tam swój nick: " + TEXT + "<nick>" + MUTED
                                + ".",
                        Placeholder.unparsed("nick", nick)),
                text(MUTED + "Po zapłaceniu mcoiny dojdą same, zwykle w ciągu minuty. Nie musisz wychodzić z gry."));
    }

    private static Dialog dialog(List<Component> words, DialogAction back) {
        ActionButton shop = ActionButton.create(
                text(SUCCESS + "Otwórz sklep"),
                text(MUTED + ADDRESS),
                BUTTON,
                DialogAction.staticAction(ClickEvent.openUrl(Mcoins.SHOP_URL)));
        ActionButton leave = ActionButton.create(text(TEXT + "Wróć"), null, BUTTON, back);
        return Dialog.create(factory -> factory.empty()
                .base(DialogBase.builder(text(GOLD + "Doładuj mcoiny"))
                        .pause(false)
                        .afterAction(DialogBase.DialogAfterAction.NONE)
                        .body(words.stream()
                                .map(line -> DialogBody.plainMessage(line, WIDTH))
                                .toList())
                        .build())
                .type(DialogType.confirmation(shop, leave)));
    }

    /** The line in the chat. */
    static Component link() {
        return text(GOLD + "» Mcoiny doładujesz na " + TEXT + "<u>" + ADDRESS + "</u>" + MUTED + " (kliknij)")
                .clickEvent(ClickEvent.openUrl(Mcoins.SHOP_URL))
                .hoverEvent(HoverEvent.showText(text(MUTED + "Otwórz " + Mcoins.SHOP_URL)));
    }
}
