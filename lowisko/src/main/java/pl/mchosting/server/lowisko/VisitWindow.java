package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import pl.mchosting.server.api.FriendService;

/** All houses one can look at now, those of friends first; one click brings the player there. */
final class VisitWindow extends Window {

    private static final int FIRST = 9;
    private static final int SHOWN = 36;

    private final int page;
    private final Set<UUID> friends;
    private final List<Tenant> hosts;

    VisitWindow(LowiskoPlugin game, Player player, Journal journal, int page) {
        super(game, player, journal);
        FriendService service = game.getServer().getServicesManager().load(FriendService.class);
        this.friends = service == null ? Set.of() : service.friends(player.getUniqueId());
        this.hosts = new ArrayList<>(game.homes().hosts());
        hosts.removeIf(host -> host.id.equals(player.getUniqueId()));
        hosts.sort(Comparator.<Tenant>comparingInt(host -> friends.contains(host.id) ? 0 : 1)
                .thenComparing(host -> -host.home.stage)
                .thenComparing(host -> host.name));
        this.page = Math.clamp(page, 0, Math.max(0, (hosts.size() - 1) / SHOWN));
    }

    @Override
    String name() {
        return "Odwiedź";
    }

    @Override
    String under() {
        return hosts.isEmpty() ? "Nikt nie ma jeszcze domu" : "Domy graczy: " + hosts.size();
    }

    @Override
    Window back() {
        return new HomeWindow(game, player, journal);
    }

    @Override
    void paint(WindowArt art) {
        for (int i = 0; i < SHOWN; i++) {
            int at = page * SHOWN + i;
            String card =
                    at >= hosts.size() ? "pusta" : friends.contains(hosts.get(at).id) ? "karta_legendarna" : "karta";
            art.picture(card, 35 + i / 9 * 18, 7.25 + i % 9 * 18);
        }
        art.picture("pol_niebieski", 107, 25);
        art.middle(WindowArt.Size.M, 113, 51.5, "Rynek", WindowArt.WHITE);
        art.picture("maly", 107, 133).picture("w_lewo", 109, 135.25);
        art.picture("maly", 107, 151).picture("w_prawo", 109, 153.25);
        art.picture("notatka", 128, 7);
        art.text(WindowArt.Size.M, 133, 13, "Kliknij głowę gracza", WindowArt.GOLD);
        art.text(WindowArt.Size.S, 146, 13, "Od razu znajdziesz się przed jego domem.", WindowArt.WHITE);
        art.text(WindowArt.Size.S, 156, 13, "Możesz wszystko obejrzeć.", WindowArt.WHITE);
        art.text(WindowArt.Size.S, 166, 13, "Znajomi mają złotą ramkę.", WindowArt.SOFT);
    }

    @Override
    void fill() {
        for (int i = 0; i < SHOWN && page * SHOWN + i < hosts.size(); i++) {
            Tenant host = hosts.get(page * SHOWN + i);
            put(FIRST + i, head(host), () -> game.homes().visit(player, host.id));
        }
        button(
                46,
                48,
                Material.BELL,
                "<#ffd36b><b>Rynek osady",
                List.of("<white>Tu wszyscy się spotykają.", "<#6beb6b>Kliknij, żeby tam iść"),
                () -> game.homes().meet(player));
        turn(52, "Wcześniejsze", page - 1, page > 0);
        turn(53, "Dalsze", page + 1, (page + 1) * SHOWN < hosts.size());
    }

    private void turn(int slot, String name, int to, boolean there) {
        put(
                slot,
                icon("gui/blank", Material.ARROW, "<#8fe9ff><b>" + name),
                there
                        ? () -> {
                            sound(Sound.UI_BUTTON_CLICK, 1.2f);
                            new VisitWindow(game, player, journal, to).open();
                        }
                        : null);
    }

    private ItemStack head(Tenant host) {
        ItemStack head = ItemStack.of(Material.PLAYER_HEAD);
        head.editMeta(SkullMeta.class, meta -> {
            meta.setPlayerProfile(host.face);
            meta.customName(Texts.text("<#ffd36b><b><nick>", Placeholder.unparsed("nick", host.name))
                    .decoration(TextDecoration.ITALIC, false));
            List<String> lore = new ArrayList<>();
            if (friends.contains(host.id)) {
                lore.add("<#ffc93c>★ Znajomy");
            }
            lore.add("<white>" + Stage.of(host.home.stage).label);
            lore.add("<gray>W akwarium: <white>" + Words.fish(host.home.fish.size()));
            lore.add("<gray>Zarobek: <#ffc93c>" + Aquarium.shown(Aquarium.rate(host.home)) + " muszelki na sekundę");
            lore.add("<#6beb6b>Kliknij, żeby odwiedzić");
            meta.lore(lore.stream().map(Texts::item).toList());
        });
        return head;
    }
}
