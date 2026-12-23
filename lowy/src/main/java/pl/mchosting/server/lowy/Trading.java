package pl.mchosting.server.lowy;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

/**
 * Trading animals between two players: {@code /handel <nick>} asks, {@code /handel akceptuj}
 * opens a window for both. Each picks animals from their own list, both press "Gotowe" and the
 * animals change owners at once. Any change takes "Gotowe" back; closing the window cancels.
 */
final class Trading {

    private static final Duration REQUEST_TIME = Duration.ofSeconds(60);
    private static final int OFFER_SLOTS = 12;
    private static final int[] MINE = {0, 1, 2, 3, 9, 10, 11, 12, 18, 19, 20, 21};
    private static final int[] THEIRS = {5, 6, 7, 8, 14, 15, 16, 17, 23, 24, 25, 26};
    private static final int[] DIVIDER = {4, 13, 22, 28, 30, 32, 34};
    private static final int CANCEL = 27;
    private static final int READY = 29;
    private static final int INFO = 31;
    private static final int THEIR_READY = 33;
    private static final int NEXT_PAGE = 35;
    private static final int LIST_START = 36;
    private static final int LIST_SIZE = 18;

    private record Request(UUID from, long atMillis) {}

    /** One side of a trade. */
    private static final class Side {
        final UUID playerId;
        final Set<Long> offer = new LinkedHashSet<>();
        boolean ready;
        int page;
        Menu menu;

        Side(UUID playerId) {
            this.playerId = playerId;
        }
    }

    private final class Session {
        final Side a;
        final Side b;
        boolean over;

        Session(UUID a, UUID b) {
            this.a = new Side(a);
            this.b = new Side(b);
        }

        Side side(UUID playerId) {
            return a.playerId.equals(playerId) ? a : b;
        }

        Side other(Side side) {
            return side == a ? b : a;
        }
    }

    private final Plugin plugin;
    private final Server server;
    private final HuntGame game;
    /** Open requests, by the asked player. */
    private final Map<UUID, Request> requests = new HashMap<>();

    private final Map<UUID, Session> sessions = new HashMap<>();

    Trading(Plugin plugin, HuntGame game) {
        this.plugin = plugin;
        this.server = plugin.getServer();
        this.game = game;
    }

    void ask(Player from, Player to) {
        if (from.equals(to)) {
            from.sendMessage(Text.text("<red>Nie możesz handlować sam ze sobą."));
            return;
        }
        if (!game.playing(from) || !game.playing(to)) {
            from.sendMessage(Text.text("<red>Obaj musicie grać teraz w Łowców Okazów."));
            return;
        }
        if (sessions.containsKey(from.getUniqueId()) || sessions.containsKey(to.getUniqueId())) {
            from.sendMessage(Text.text("<red>Któryś z Was już handluje."));
            return;
        }
        requests.put(to.getUniqueId(), new Request(from.getUniqueId(), System.currentTimeMillis()));
        from.sendMessage(Text.text(
                "<gray>Wysłano prośbę o handel do <white><name></white>. Ma minutę na odpowiedź.",
                Placeholder.unparsed("name", to.getName())));
        Component accept = Text.text("<green><b>[Akceptuj]</b>").clickEvent(ClickEvent.runCommand("/handel akceptuj"));
        to.sendMessage(Text.text(
                "<light_purple><name></light_purple> <gray>chce wymienić się zwierzętami. Kliknij <accept>"
                        + " <gray>albo wpisz <white>/handel akceptuj</white>.",
                Placeholder.unparsed("name", from.getName()),
                Placeholder.component("accept", accept)));
    }

    void accept(Player player) {
        Request request = requests.remove(player.getUniqueId());
        if (request == null || System.currentTimeMillis() - request.atMillis() > REQUEST_TIME.toMillis()) {
            player.sendMessage(Text.text("<red>Nikt nie prosi Cię teraz o handel."));
            return;
        }
        Player from = server.getPlayer(request.from());
        if (from == null || !game.playing(from) || !game.playing(player)) {
            player.sendMessage(Text.text("<red>Ten gracz już nie gra w Łowców Okazów."));
            return;
        }
        if (sessions.containsKey(from.getUniqueId()) || sessions.containsKey(player.getUniqueId())) {
            player.sendMessage(Text.text("<red>Któryś z Was już handluje."));
            return;
        }
        Session session = new Session(from.getUniqueId(), player.getUniqueId());
        sessions.put(from.getUniqueId(), session);
        sessions.put(player.getUniqueId(), session);
        open(session, session.a, from, player.getName());
        open(session, session.b, player, from.getName());
    }

    /** {@code /handel anuluj}, or the player left. */
    void cancel(Player player) {
        requests.remove(player.getUniqueId());
        Session session = sessions.get(player.getUniqueId());
        if (session != null) {
            end(session, "<red>Handel przerwany przez <white><name></white>.", player.getName());
        }
    }

    private void open(Session session, Side side, Player player, String otherName) {
        Menu menu = new Menu(
                6,
                WindowGlyphs.dynamicTitle(
                        server,
                        WindowGlyphs.Window.HANDEL,
                        Text.text("<aqua>Handel z <name>", Placeholder.unparsed("name", otherName))));
        side.menu = menu;
        menu.onClose(closed -> {
            if (!session.over) {
                end(session, "<red>Handel przerwany: <white><name></white> zamknął okno.", closed.getName());
            }
        });
        render(session, side);
        menu.open(player);
    }

    private void render(Session session, Side side) {
        Menu menu = side.menu;
        Side other = session.other(side);
        Optional<Hunter> mine = hunter(side.playerId);
        Optional<Hunter> theirs = hunter(other.playerId);
        if (menu == null || mine.isEmpty() || theirs.isEmpty()) {
            return;
        }
        menu.clear();
        ItemStack glass = Menus.icon(Material.PURPLE_STAINED_GLASS_PANE, " ", List.of());
        for (int slot : DIVIDER) {
            menu.set(slot, glass);
        }
        List<OwnedAnimal> offered = offered(mine.get(), side.offer);
        for (int i = 0; i < offered.size() && i < MINE.length; i++) {
            long id = offered.get(i).id();
            menu.set(MINE[i], animalIcon(offered.get(i), "<yellow>Kliknij, aby zabrać z oferty"), (player, click) -> {
                side.offer.remove(id);
                changed(session);
            });
        }
        List<OwnedAnimal> otherOffer = offered(theirs.get(), other.offer);
        for (int i = 0; i < otherOffer.size() && i < THEIRS.length; i++) {
            menu.set(THEIRS[i], animalIcon(otherOffer.get(i), "<gray>Oferta drugiego gracza"));
        }
        menu.set(
                CANCEL,
                Menus.icon(Material.BARRIER, "<red>Anuluj handel", List.of()),
                (player, click) ->
                        end(session, "<red>Handel przerwany przez <white><name></white>.", player.getName()));
        menu.set(
                READY,
                Menus.icon(
                        side.ready ? Material.LIME_DYE : Material.GRAY_DYE,
                        side.ready ? "<green><b>Gotowe ✔</b>" : "<yellow>Kliknij, gdy jesteś gotów",
                        List.of("<gray>Wymiana rusza, gdy obaj są gotowi.")),
                (player, click) -> {
                    side.ready = !side.ready;
                    if (session.a.ready && session.b.ready) {
                        finish(session);
                    } else {
                        renderBoth(session);
                    }
                });
        menu.set(
                INFO,
                Menus.icon(
                        Material.BOOK,
                        "<light_purple>Handel zwierzętami",
                        List.of(
                                "<gray>Na dole są Twoje zwierzęta: kliknij,",
                                "<gray>aby dodać je do oferty (po lewej).",
                                "<gray>Po prawej oferta drugiego gracza.",
                                "<gray>Każda zmiana cofa „Gotowe”.")));
        menu.set(
                THEIR_READY,
                Menus.icon(
                        other.ready ? Material.LIME_DYE : Material.GRAY_DYE,
                        other.ready ? "<green>Drugi gracz jest gotów" : "<gray>Drugi gracz jeszcze wybiera",
                        List.of()));
        List<OwnedAnimal> available = mine.get().animals().stream()
                .filter(animal -> !side.offer.contains(animal.id()))
                .toList();
        int pages = Math.max(1, (available.size() + LIST_SIZE - 1) / LIST_SIZE);
        side.page = Math.floorMod(side.page, pages);
        int start = side.page * LIST_SIZE;
        for (int i = 0; i < LIST_SIZE && start + i < available.size(); i++) {
            OwnedAnimal animal = available.get(start + i);
            long id = animal.id();
            menu.set(LIST_START + i, animalIcon(animal, "<yellow>Kliknij, aby dodać do oferty"), (player, click) -> {
                if (side.offer.size() >= OFFER_SLOTS) {
                    game.denied(player);
                    return;
                }
                side.offer.add(id);
                changed(session);
            });
        }
        if (pages > 1) {
            menu.set(
                    NEXT_PAGE,
                    Menus.icon(
                            Material.ARROW,
                            "<yellow>Następna strona <gray>(" + (side.page + 1) + "/" + pages + ")",
                            List.of()),
                    (player, click) -> {
                        side.page++;
                        render(session, side);
                    });
        }
    }

    private static List<OwnedAnimal> offered(Hunter hunter, Set<Long> ids) {
        List<OwnedAnimal> list = new ArrayList<>();
        for (OwnedAnimal animal : hunter.animals()) {
            if (ids.contains(animal.id())) {
                list.add(animal);
            }
        }
        return list;
    }

    private ItemStack animalIcon(OwnedAnimal animal, String action) {
        Specimen specimen = animal.specimen();
        Rarity rarity = specimen.rarity();
        List<String> lore = new ArrayList<>();
        lore.add(Text.paint(rarity.color(), rarity.displayName())
                + (specimen.odds() > 1 ? " <dark_gray>• 1 na " + Text.number(specimen.odds()) : ""));
        lore.add("<gold>+" + Money.format(specimen.income()) + " ⛁/s");
        lore.add("");
        lore.add(action);
        return Menus.animalIcon(server, specimen, lore);
    }

    /** An offer changed: both have to agree again. */
    private void changed(Session session) {
        session.a.ready = false;
        session.b.ready = false;
        renderBoth(session);
    }

    private void renderBoth(Session session) {
        render(session, session.a);
        render(session, session.b);
    }

    private void finish(Session session) {
        Player a = server.getPlayer(session.a.playerId);
        Player b = server.getPlayer(session.b.playerId);
        Optional<Hunter> hunterA = hunter(session.a.playerId);
        Optional<Hunter> hunterB = hunter(session.b.playerId);
        if (a == null || b == null || hunterA.isEmpty() || hunterB.isEmpty()) {
            end(session, "<red>Handel przerwany.", "");
            return;
        }
        Hunter.TradeResult result = Hunter.trade(hunterA.get(), session.a.offer, hunterB.get(), session.b.offer);
        switch (result) {
            case DONE -> {
                end(session, "<green>Wymiana udana! Nowe zwierzęta są w oknie <white>„Twoje zwierzęta”</white>.", "");
                game.bought(a);
                game.bought(b);
                game.refreshPen(a, hunterA.get());
                game.refreshPen(b, hunterB.get());
                game.store().save(a.getUniqueId());
                game.store().save(b.getUniqueId());
            }
            case TOO_MANY -> {
                session.a.ready = false;
                session.b.ready = false;
                tell(session, "<red>Ktoś miałby więcej niż " + Hunter.MAX_ANIMALS + " zwierząt. Zmieńcie oferty.");
                renderBoth(session);
            }
            case EMPTY -> {
                session.a.ready = false;
                session.b.ready = false;
                tell(session, "<red>Dodajcie coś do oferty.");
                renderBoth(session);
            }
            case MISSING -> end(session, "<red>Któregoś zwierzęcia już nie ma. Handel przerwany.", "");
        }
    }

    private void tell(Session session, String message) {
        for (Side side : List.of(session.a, session.b)) {
            Player player = server.getPlayer(side.playerId);
            if (player != null) {
                player.sendMessage(Text.text(message));
            }
        }
    }

    private void end(Session session, String message, String name) {
        if (session.over) {
            return;
        }
        session.over = true;
        sessions.remove(session.a.playerId);
        sessions.remove(session.b.playerId);
        for (Side side : List.of(session.a, session.b)) {
            Player player = server.getPlayer(side.playerId);
            if (player == null) {
                continue;
            }
            player.sendMessage(Text.text(message, Placeholder.unparsed("name", name)));
            Menu menu = side.menu;
            // Not while an inventory event of this window is still running.
            server.getScheduler().runTask(plugin, () -> {
                if (menu != null && player.getOpenInventory().getTopInventory().getHolder(false) == menu) {
                    player.closeInventory();
                }
            });
        }
    }

    private Optional<Hunter> hunter(UUID playerId) {
        Player player = server.getPlayer(playerId);
        return player == null ? Optional.empty() : game.hunter(player);
    }
}
