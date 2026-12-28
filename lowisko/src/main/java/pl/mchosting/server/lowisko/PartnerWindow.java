package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import pl.mchosting.server.api.FriendService;

/** Everybody one could swap something with: those who have asked already, then friends. A click asks. */
final class PartnerWindow extends Window {

    private static final int FIRST = 9;
    private static final int SHOWN = 36;

    static final List<String> WORDS = List.of(
            "Ma minutę na odpowiedź.", "Wymiana: zwierzaki, ryby, muszelki.", "Na lądzie: Shift i prawy na gracza.");

    private final Window before;
    private final Set<UUID> friends;
    private final List<Player> partners;

    PartnerWindow(LowiskoPlugin game, Player player, Journal journal, Window before) {
        super(game, player, journal);
        this.before = before;
        FriendService service = game.getServer().getServicesManager().load(FriendService.class);
        this.friends = service == null ? Set.of() : service.friends(player.getUniqueId());
        this.partners = game.barters().others(player).stream()
                .sorted(Comparator.<Player>comparingInt(
                                other -> asks(other) ? 0 : friends.contains(other.getUniqueId()) ? 1 : 2)
                        .thenComparing(Player::getName))
                .limit(SHOWN)
                .toList();
    }

    /** What may still come today, in shells. */
    static String limit(long left) {
        return "Dziś dostaniesz najwyżej " + Market.number(left) + ".";
    }

    private boolean asks(Player other) {
        return game.barters().asked(player, other);
    }

    @Override
    Window back() {
        return before;
    }

    @Override
    String name() {
        return "Wymiana";
    }

    @Override
    String under() {
        return partners.isEmpty() ? "Nikt inny teraz nie łowi" : "Z kim?";
    }

    @Override
    void paint(WindowArt art) {
        for (int i = 0; i < SHOWN; i++) {
            String card = i >= partners.size()
                    ? "pusta"
                    : asks(partners.get(i))
                            ? "wybrana"
                            : friends.contains(partners.get(i).getUniqueId()) ? "karta_legendarna" : "karta";
            art.picture(card, 35 + i / 9 * 18, 7.25 + i % 9 * 18);
        }
        art.picture("notatka", 128, 7);
        art.text(WindowArt.Size.M, 133, 13, "Kliknij głowę gracza", WindowArt.GOLD);
        WORDS.forEach(line -> art.text(WindowArt.Size.S, 146 + 10 * WORDS.indexOf(line), 13, line, WindowArt.WHITE));
        art.text(
                WindowArt.Size.S,
                176,
                13,
                limit(journal.allowance.left(Races.today(), journal.farthest())),
                WindowArt.SOFT);
    }

    @Override
    void fill() {
        for (int i = 0; i < partners.size(); i++) {
            Player other = partners.get(i);
            put(FIRST + i, head(other), () -> {
                player.closeInventory();
                game.barters().ask(player, other);
            });
        }
    }

    private ItemStack head(Player other) {
        ItemStack head = ItemStack.of(Material.PLAYER_HEAD);
        head.editMeta(SkullMeta.class, meta -> {
            meta.setPlayerProfile(other.getPlayerProfile());
            meta.customName(Texts.text("<#ffd36b><b><nick>", Placeholder.unparsed("nick", other.getName()))
                    .decoration(TextDecoration.ITALIC, false));
            List<String> lore = new ArrayList<>();
            if (asks(other)) {
                lore.add("<#ffc93c>⇄ Chce się z Tobą wymienić!");
            }
            if (friends.contains(other.getUniqueId())) {
                lore.add("<#ffc93c>★ Znajomy");
            }
            game.journal(other).ifPresent(theirs -> {
                String animals = theirs.companions.order.all().stream()
                        .sorted(Comparator.comparing(Animal::rare).reversed())
                        .limit(4)
                        .map(animal -> animal.label
                                + (theirs.companions.count(animal) > 1 ? " ×" + theirs.companions.count(animal) : ""))
                        .collect(Collectors.joining(", "));
                lore.add(
                        animals.isEmpty()
                                ? "<gray>Nie ma jeszcze zwierzaków"
                                : "<gray>Zwierzaki: <white>" + animals + (theirs.companions.kinds() > 4 ? "..." : ""));
            });
            lore.add(asks(other) ? "<#6beb6b>Kliknij, żeby zacząć" : "<#6beb6b>Kliknij, żeby zaprosić");
            meta.lore(lore.stream().map(Texts::item).toList());
        });
        return head;
    }
}
