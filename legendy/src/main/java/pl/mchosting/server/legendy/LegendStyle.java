package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * The shared look of the rebuilt Legends menus: palette (same values as {@code
 * resourcepack/legendy_gui.py}), window titles from the font {@code mchosting:legendy_gui}, and
 * items in one style: name, short description, then one line per click saying what it does.
 *
 * <p>Player data (nicks, guild names) goes through {@link Placeholder}s, never into tags.
 */
final class LegendStyle {
    // Palette as MiniMessage colour tags.
    static final String GOLD = "<#F6C453>";
    static final String TURQUOISE = "<#20D6C7>";
    static final String TEXT = "<#F1F5FF>";
    static final String MUTED = "<#9AA8C4>";
    static final String SUCCESS = "<#64E99B>";
    static final String WARNING = "<#FFB454>";
    static final String ERROR = "<#FF6464>";
    static final String LOCKED = "<#505A70>";
    static final String INFO = "<#5AA9FF>";

    /** First character of each area's block in the font (see the table in legendy_gui.py). */
    static final int MENU = 0xE000, TEAM = 0xE400, GUILD = 0xE800, COMMON = 0xEC00;

    private static final Key FONT = Key.key("mchosting", "legendy_gui");
    private static final Key DEFAULT = Key.key("minecraft", "default");
    private static final int TITLE_X = 8;

    private LegendStyle() {}

    static Component text(String miniMessage, TagResolver... resolvers) {
        return MiniMessage.miniMessage().deserialize(miniMessage, resolvers);
    }

    /**
     * Title of a 6 row window: with the pack the painted window {@code window} (first of the four
     * names of its quarters, e.g. {@code MENU + 4 * i}) followed by {@code label} written at {@code labelX}
     * pixels from the left edge; without the pack just the label.
     */
    static Component title(Player player, int window, Component label, int labelX) {
        if (!player.hasResourcePack()) return label;
        String panel = move(-TITLE_X) + panel(window) + move(-176 + labelX);
        return Component.text(panel, NamedTextColor.WHITE).font(FONT).append(label.font(DEFAULT));
    }

    /** The four quarters of window {@code window}, from its left edge; the pen ends 177 pixels to the right. */
    static String panel(int window) {
        return quarter(window)
                + move(-1)
                + quarter(window + 1)
                + move(-177)
                + quarter(window + 2)
                + move(-1)
                + quarter(window + 3);
    }

    /** First of the tiles of the windows and of the further parts of wide glyphs (legendy_gui.py, TILES, PARTS). */
    private static final int TILES = 0x4000, PARTS = 0x8000;

    /** Pixels of one part of a wide glyph (legendy_gui.py, PART_W). */
    static final int PART = 64;

    /**
     * A quarter of a window (88 pixels wide): the art is drawn at four times the size, and one glyph may not be
     * larger than 256 pixels, so each quarter is four tiles of 44 pixels, two on top and two below. The pen ends
     * 89 pixels to the right, like after one glyph of 88 pixels.
     */
    private static String quarter(int name) {
        int first = TILES + 4 * (name - 0xE000);
        return (char) first
                + move(-1)
                + (char) (first + 1)
                + move(-89)
                + (char) (first + 2)
                + move(-1)
                + (char) (first + 3);
    }

    /**
     * The characters of glyph {@code glyph}, {@code width} pixels wide: a glyph of more than {@link #PART} pixels is
     * cut into parts of that width (the first keeps its character). The pen ends {@code width + 1} to the right.
     */
    static String wide(char glyph, int width) {
        if (width <= PART) return String.valueOf(glyph);
        StringBuilder chars = new StringBuilder().append(glyph);
        for (int part = 1; part * PART < width; part++)
            chars.append(move(-1)).append((char) (PARTS + 4 * (glyph - 0xE000) + part - 1));
        return chars.toString();
    }

    /** A painted window with no live text in the title. */
    static Component title(Player player, int window, String fallback) {
        if (!player.hasResourcePack()) return text(fallback);
        return title(player, window, Component.empty(), 0);
    }

    /** Glyphs of the font {@code mchosting:legendy_gui} (overlays drawn in the title). */
    static Component glyphs(String value) {
        return Component.text(value, NamedTextColor.WHITE).font(FONT);
    }

    /** Characters that move the pen by {@code distance} pixels (negative: left). */
    static String move(int distance) {
        StringBuilder chars = new StringBuilder();
        int base = distance < 0 ? 0xF801 : 0xF811;
        for (int bit = 0, pixels = Math.abs(distance); pixels > 0; bit++, pixels >>= 1)
            if ((pixels & 1) != 0) chars.append((char) (base + bit));
        return chars.toString();
    }

    /** Item model of an icon of {@code area} ({@code mchosting:legendy/ui/<area>/<name>}). */
    static NamespacedKey icon(String area, String name) {
        return new NamespacedKey("mchosting", "legendy/ui/" + area + "/" + name);
    }

    /** The invisible model: the painted window shows through, the tooltip stays. */
    static final NamespacedKey EMPTY = new NamespacedKey("mchosting", "legendy/empty");

    /** Sets the names by which the model of an item chooses its parts (custom model data). */
    static void looks(ItemStack item, List<String> names) {
        item.editMeta(meta -> {
            var data = meta.getCustomModelDataComponent();
            data.setStrings(names);
            meta.setCustomModelDataComponent(data);
        });
    }

    /** Builds a menu item step by step. */
    static Builder item(Material fallback) {
        return new Builder(fallback);
    }

    static final class Builder {
        private final ItemStack item;
        private final List<Component> lore = new ArrayList<>();
        private final List<Component> actions = new ArrayList<>();
        private Component name = Component.empty();

        private Builder(Material fallback) {
            item = new ItemStack(fallback);
        }

        Builder name(String miniMessage, TagResolver... resolvers) {
            name = text("<!italic>" + miniMessage, resolvers);
            return this;
        }

        /** A description line (muted colour unless the line sets its own). */
        Builder line(String miniMessage, TagResolver... resolvers) {
            lore.add(text("<!italic>" + MUTED + miniMessage, resolvers));
            return this;
        }

        /** The skill of a companion: one line for each effect, its name and what it does. */
        Builder skills(int hero) {
            for (String skill : Roster.skills(hero)) line(skill);
            return this;
        }

        Builder blank() {
            lore.add(Component.empty());
            return this;
        }

        /** What a click does, e.g. {@code action("LPM", "zdejmij z drużyny")}. */
        Builder action(String button, String what) {
            actions.add(text("<!italic>" + GOLD + "» " + button + ": " + TEXT + what));
            return this;
        }

        /** Shows the icon {@code mchosting:legendy/ui/<area>/<name>} when the player has the pack. */
        Builder model(Player player, String area, String name) {
            if (player.hasResourcePack()) item.editMeta(meta -> meta.setItemModel(icon(area, name)));
            return this;
        }

        /** Any item model, e.g. a hero head; set regardless of the pack (vanilla shows the fallback). */
        Builder model(NamespacedKey key) {
            item.editMeta(meta -> meta.setItemModel(key));
            return this;
        }

        /** Invisible with the pack (the window art shows), the fallback material without it. */
        Builder hidden(Player player) {
            if (player.hasResourcePack()) item.editMeta(meta -> meta.setItemModel(EMPTY));
            return this;
        }

        /** What a model of several parts shows: the names it chooses its parts by. */
        Builder looks(List<String> names) {
            LegendStyle.looks(item, names);
            return this;
        }

        /** Another item that starts out like this one. */
        Builder copy() {
            Builder copy = new Builder(item.getType());
            copy.item.setItemMeta(item.getItemMeta());
            copy.lore.addAll(lore);
            copy.actions.addAll(actions);
            copy.name = name;
            return copy;
        }

        Builder glow(boolean glow) {
            if (glow) item.editMeta(meta -> meta.setEnchantmentGlintOverride(true));
            return this;
        }

        Builder amount(int amount) {
            item.setAmount(Math.clamp(amount, 1, 99));
            return this;
        }

        /** The finished item. Every call gives another one, so the builder can go on and never changes it. */
        ItemStack build() {
            List<Component> all = new ArrayList<>(lore);
            all.add(Component.empty());
            all.addAll(actions);
            List<Component> shown = Tooltip.lines(all);
            ItemStack built = item.clone();
            built.editMeta(meta -> {
                meta.displayName(name);
                meta.lore(shown);
                meta.setMaxStackSize(99);
            });
            return built;
        }
    }

    // Standard buttons of the bottom row (slot numbers of a 6 row chest).
    static final int BACK = 45, HOME = 49, CLOSE = 53, PREVIOUS = 47, NEXT = 51;

    static ItemStack back(Player player, String where) {
        return item(Material.ARROW)
                .name(GOLD + "Wróć")
                .action("Kliknij", "wróć do: " + where)
                .model(player, "common", "back")
                .build();
    }

    static ItemStack home(Player player) {
        return item(Material.NETHER_STAR)
                .name(GOLD + "Menu Legend")
                .action("Kliknij", "otwórz główne menu")
                .model(player, "common", "home")
                .build();
    }

    static ItemStack close(Player player) {
        return item(Material.BARRIER)
                .name(ERROR + "Zamknij")
                .action("Kliknij", "zamknij okno")
                .model(player, "common", "close")
                .build();
    }

    static ItemStack page(Player player, boolean next, int page, int pages) {
        return item(Material.ARROW)
                .name(TURQUOISE + (next ? "Następna strona" : "Poprzednia strona"))
                .line("Strona " + (page + 1) + " z " + pages)
                .action("Kliknij", next ? "dalej" : "wstecz")
                .model(player, "common", next ? "next" : "previous")
                .build();
    }
}
