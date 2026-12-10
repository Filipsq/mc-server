package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/**
 * The helper team in the player's own inventory (key E): the team on top, the other animals under
 * it and arrows on the right to scroll them. A click puts an animal into the team or takes it out.
 * Kept up to date by {@link #tick()}, which redraws only when something changed.
 */
final class TeamPanel {

    private static final Sound PAGE_SOUND = Sound.sound(Key.key("ui.button.click"), Sound.Source.MASTER, 0.6f, 1.2f);

    private final Plugin plugin;
    private final HuntGame game;
    private final Menus menus;
    private final NamespacedKey key;
    private final Map<UUID, Integer> pages = new HashMap<>();
    /** What each player's panel shows now; a different value means it must be drawn again. */
    private final Map<UUID, String> shown = new HashMap<>();

    TeamPanel(Plugin plugin, HuntGame game, Menus menus) {
        this.plugin = plugin;
        this.game = game;
        this.menus = menus;
        this.key = new NamespacedKey(plugin, "panel_druzyny");
    }

    /** Twice a second: draws the panel of every player whose team or animals changed. */
    void tick() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            UUID playerId = player.getUniqueId();
            if (!game.playing(player)) {
                pages.remove(playerId);
                shown.remove(playerId);
                continue;
            }
            game.hunter(player).ifPresent(hunter -> {
                // The inventory is cleared when the player enters or is reborn: draw it again then too.
                if (!isPanelItem(player.getInventory().getItem(TeamPages.INFO_SLOT))
                        || !state(player, hunter).equals(shown.get(playerId))) {
                    draw(player, hunter);
                }
            });
        }
    }

    /** One of the panel's items, which stay where they are. */
    boolean isPanelItem(ItemStack stack) {
        return stack != null
                && stack.hasItemMeta()
                && stack.getItemMeta().getPersistentDataContainer().has(key, PersistentDataType.BYTE);
    }

    /**
     * A click in the player's own inventory. True if it was on the panel; the click is cancelled
     * by the caller either way.
     */
    boolean click(Player player, int slot) {
        if (!game.playing(player)) {
            return false;
        }
        var found = game.hunter(player);
        if (found.isEmpty()) {
            return false;
        }
        Hunter hunter = found.get();
        UUID playerId = player.getUniqueId();
        List<OwnedAnimal> team = hunter.team();
        List<OwnedAnimal> candidates = TeamPages.candidates(hunter.animals(), ids(team));
        int page = TeamPages.clamp(pages.getOrDefault(playerId, 0), candidates.size());
        int place = TeamPages.teamPlace(slot);
        int position = TeamPages.listPosition(slot);
        if (place >= 0) {
            if (place >= team.size()) {
                return true;
            }
            menus.toggleTeam(player, hunter, team.get(place).id());
        } else if (position >= 0) {
            List<OwnedAnimal> shownAnimals = TeamPages.page(candidates, page);
            if (position >= shownAnimals.size()) {
                return true;
            }
            menus.toggleTeam(player, hunter, shownAnimals.get(position).id());
        } else if (slot == TeamPages.UP_SLOT || slot == TeamPages.DOWN_SLOT) {
            int next = TeamPages.clamp(page + (slot == TeamPages.UP_SLOT ? -1 : 1), candidates.size());
            if (next == page) {
                return true;
            }
            pages.put(playerId, next);
            player.playSound(PAGE_SOUND);
        } else {
            return false;
        }
        draw(player, hunter);
        return true;
    }

    private static Set<Long> ids(List<OwnedAnimal> animals) {
        Set<Long> ids = new HashSet<>();
        animals.forEach(animal -> ids.add(animal.id()));
        return ids;
    }

    /** A short text of everything the panel shows. */
    private String state(Player player, Hunter hunter) {
        StringBuilder state = new StringBuilder();
        state.append(pages.getOrDefault(player.getUniqueId(), 0))
                .append('/')
                .append(hunter.teamSize())
                .append('|');
        hunter.team().forEach(animal -> state.append(animal.id()).append(','));
        state.append('|');
        hunter.animals()
                .forEach(animal -> state.append(animal.id())
                        .append(animal.placed() ? 'p' : '-')
                        .append(','));
        return state.toString();
    }

    private void draw(Player player, Hunter hunter) {
        UUID playerId = player.getUniqueId();
        PlayerInventory inventory = player.getInventory();
        List<OwnedAnimal> team = hunter.team();
        List<OwnedAnimal> candidates = TeamPages.candidates(hunter.animals(), ids(team));
        int pageCount = TeamPages.pages(candidates.size());
        int page = TeamPages.clamp(pages.getOrDefault(playerId, 0), candidates.size());
        pages.put(playerId, page);

        inventory.setItem(TeamPages.INFO_SLOT, info(hunter, team.size()));
        for (int place = 0; place < TeamPages.TEAM_PLACES; place++) {
            ItemStack item;
            if (place < team.size()) {
                item = member(team.get(place));
            } else if (place < hunter.teamSize()) {
                item = mark(Menus.icon(
                        Material.PURPLE_STAINED_GLASS_PANE,
                        "<light_purple>Wolne miejsce w drużynie",
                        List.of("<gray>Kliknij zwierzę niżej,", "<gray>a dołączy do drużyny.")));
            } else {
                item = mark(Menus.icon(
                        Material.IRON_BARS,
                        "<dark_gray>Zamknięte miejsce",
                        List.of("<gray>Więcej miejsc w drużynie", "<gray>dają odrodzenia.")));
            }
            inventory.setItem(TeamPages.teamSlot(place), item);
        }
        List<OwnedAnimal> onPage = TeamPages.page(candidates, page);
        for (int position = 0; position < TeamPages.PAGE_SIZE; position++) {
            inventory.setItem(
                    TeamPages.listSlot(position),
                    position < onPage.size() ? candidate(onPage.get(position), hunter) : null);
        }
        inventory.setItem(TeamPages.UP_SLOT, arrow(true, page, pageCount));
        inventory.setItem(TeamPages.DOWN_SLOT, arrow(false, page, pageCount));
        shown.put(playerId, state(player, hunter));
    }

    private ItemStack info(Hunter hunter, int members) {
        List<String> lore = new ArrayList<>();
        boolean any = false;
        for (Helper role : Helper.values()) {
            int percent = hunter.helperPercent(role);
            if (percent > 0) {
                lore.add("<light_purple>+" + percent + "% " + role.genitive());
                any = true;
            }
        }
        if (!any) {
            lore.add("<gray>Na razie bez bonusów.");
        }
        lore.add("");
        lore.add("<gray>Kompani chodzą za Tobą i dają bonusy.");
        lore.add("<gray>Rzadsze zwierzę = większy bonus.");
        lore.add("<yellow>Kliknij zwierzę niżej: dołącza.");
        lore.add("<yellow>Kliknij kompana obok: wraca na listę.");
        ItemStack stack =
                Menus.icon(Material.LEAD, "<light_purple>Drużyna <white>" + members + "/" + hunter.teamSize(), lore);
        stack.setAmount(Math.max(1, members));
        return mark(stack);
    }

    private ItemStack member(OwnedAnimal animal) {
        Specimen specimen = animal.specimen();
        ItemStack stack = Menus.icon(
                SpeciesLook.egg(specimen.species()),
                Text.paint(specimen.finish().color(), specimen.displayName()),
                List.of(
                        Text.paint(specimen.rarity().color(), specimen.rarity().displayName()),
                        Menus.helperLine(specimen),
                        "<light_purple>W drużynie (chodzi za Tobą)",
                        "",
                        "<yellow>Kliknij: zabierz z drużyny"));
        stack.editMeta(meta -> meta.setEnchantmentGlintOverride(true));
        return mark(stack);
    }

    private ItemStack candidate(OwnedAnimal animal, Hunter hunter) {
        Specimen specimen = animal.specimen();
        List<String> lore = new ArrayList<>();
        lore.add(Text.paint(specimen.rarity().color(), specimen.rarity().displayName()));
        lore.add(Menus.helperLine(specimen));
        lore.add(animal.placed() ? "<green>W zagrodzie (zarabia)" : "<gray>Poza zagrodą");
        lore.add("");
        if (hunter.team().size() >= hunter.teamSize()) {
            lore.add("<red>Drużyna jest pełna: najpierw zabierz kogoś.");
        } else {
            lore.add("<yellow>Kliknij: weź do drużyny");
            if (animal.placed()) {
                lore.add("<dark_gray>Zejdzie z zagrody i przestanie zarabiać.");
            }
        }
        return mark(Menus.icon(
                SpeciesLook.egg(specimen.species()),
                Text.paint(specimen.finish().color(), specimen.displayName()),
                lore));
    }

    private ItemStack arrow(boolean up, int page, int pageCount) {
        int left = up ? page : pageCount - 1 - page;
        String label = up ? "▲ Wyżej" : "▼ Niżej";
        if (left <= 0) {
            return mark(Menus.icon(
                    Material.GRAY_STAINED_GLASS_PANE,
                    "<dark_gray>" + label,
                    List.of(up ? "<gray>To początek listy." : "<gray>To koniec listy.")));
        }
        ItemStack stack = Menus.icon(
                Material.LIME_STAINED_GLASS_PANE,
                "<green>" + label,
                List.of("<gray>Strona <white>" + (page + 1) + "/" + pageCount, "<yellow>Kliknij, aby przewinąć listę"));
        stack.setAmount(Math.min(left, stack.getMaxStackSize()));
        return mark(stack);
    }

    private ItemStack mark(ItemStack stack) {
        stack.editMeta(meta -> meta.getPersistentDataContainer().set(key, PersistentDataType.BYTE, (byte) 1));
        return stack;
    }
}
