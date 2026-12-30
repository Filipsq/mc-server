package pl.mchosting.server.lowisko;

import com.destroystokyo.paper.profile.PlayerProfile;
import io.papermc.paper.datacomponent.DataComponentTypes;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

/**
 * A window with six rows of slots. Everything that changes is painted anew by opening it again. The lower left corner is
 * the same everywhere: a door leads back to the window before, a red cross closes the game's own windows.
 */
abstract class Window implements InventoryHolder {

    /** Clicks this soon after the window came belong to the one before: the second half of a double click. */
    private static final int EARLY = 5;

    private static final int CORNER = 45;

    /** The slots of the window; from here on it goes on with those of the player's own inventory, three more rows of nine. */
    static final int BELOW = 54;

    static final int SLOTS = BELOW + 27;

    /** Where these begin in an inventory, after the hotbar. */
    private static final int OWN = 9;

    /** The slots over a niche that begins in the second row, and the one that holds the big thing in it. */
    private static final int[] NICHE = {9, 10, 11, 18, 19, 20, 27, 28, 29};

    private static final int MIDDLE = 19;

    /** Pixels for the name, up to the shells. */
    static final int NAME = 100;

    final LowiskoPlugin game;
    final Player player;
    final Journal journal;
    final boolean pictures;

    private final Map<Integer, Runnable> clicks = new HashMap<>();

    /** What the right button does where that is something else. */
    private final Map<Integer, Runnable> others = new HashMap<>();

    /** What lies in the rows below. As long as a window is open, nothing else is there, see {@link Creel}. */
    private final Map<Integer, ItemStack> below = new HashMap<>();

    private final Refresh refresh = new Refresh();
    private Inventory inventory;
    private int opened;

    Window(LowiskoPlugin game, Player player, Journal journal) {
        this.game = game;
        this.player = player;
        this.journal = journal;
        this.pictures = player.hasResourcePack();
    }

    /** The name in the bar on top. */
    abstract String name();

    /** The small line under the name. */
    abstract String under();

    /** The shells one pays with here. */
    long money() {
        return journal.purse.shells();
    }

    /** The numbers in the picture that can change by themselves, as they are written; empty if there are none. */
    String numbers() {
        return purse(money());
    }

    /** Whether there is enough for a price in the picture. When that changes, the window is painted anew by itself. */
    final boolean enough(long price) {
        refresh.price(price);
        return money() >= price;
    }

    /**
     * A button that takes shells: green with the price, or grey and with what is still missing.
     *
     * @param about what one gets, told while there is enough for it
     */
    final Button buys(Button.Place place, String words, long price, List<String> about, Runnable action) {
        boolean rich = enough(price);
        return new Button(
                place,
                rich ? Button.Look.ZIELONY : Button.Look.SZARY,
                words,
                new Button.Cost(price, rich),
                rich ? about : List.of("Brakuje jeszcze " + Words.lacking(price - journal.purse.shells()) + "."),
                action);
    }

    /** Now and then while it is open. */
    final void look() {
        Refresh.Answer answer =
                refresh.look(money(), numbers(), game.getServer().getCurrentTick());
        if (answer != Refresh.Answer.NOTHING) {
            if (answer == Refresh.Answer.ENOUGH) {
                sound(org.bukkit.Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1.4f);
            }
            follow(this);
        }
    }

    /** The upper right corner: the shells of the player. */
    void corner(WindowArt art) {
        art.right(WindowArt.Size.M, 11, 165, purse(journal.purse.shells()), WindowArt.GOLD);
    }

    /** From a million on there is no room for every digit: "2,2 mln", never more than there is. */
    static String purse(long shells) {
        if (shells < 1_000_000) {
            return Market.number(shells);
        }
        long tenths = shells / 100_000;
        return shells < 100_000_000
                ? String.format("%d,%d mln", tenths / 10, tenths % 10)
                : Market.number(tenths / 10) + " mln";
    }

    abstract void paint(WindowArt art);

    /** The line that says how much is still missing for a price; nothing when there is enough. */
    final void missing(WindowArt art, int top, long price) {
        long missing = price - journal.purse.shells();
        if (missing > 0) {
            art.text(WindowArt.Size.S, top, 13, "Brakuje Ci " + Words.lacking(missing) + ".", WindowArt.RED);
        }
    }

    /** A longer sentence for the lines below a name, in pieces that fit beside a window also on a small screen. */
    static List<String> wrapped(String colour, String words) {
        return WindowArt.lines(WindowArt.Size.S, words, 130).stream()
                .map(line -> colour + line)
                .toList();
    }

    /** Puts things into the slots. */
    abstract void fill();

    /** The window to go back to, or null: then this one is closed. */
    Window back() {
        return null;
    }

    @Override
    public final Inventory getInventory() {
        return inventory;
    }

    final void open() {
        refresh.paint(money(), numbers(), game.getServer().getCurrentTick());
        WindowArt art = new WindowArt();
        if (pictures) {
            art.picture("okno", 0, 0);
            // Some fish have long names.
            boolean fits = WindowArt.width(WindowArt.Size.L, name()) <= NAME;
            art.text(fits ? WindowArt.Size.L : WindowArt.Size.M, fits ? 10 : 11, 10, name(), WindowArt.WHITE);
            art.text(WindowArt.Size.S, 23, 10, under(), 0xFFF3B0);
            corner(art);
            paint(art);
            art.picture("maly", 107, 7);
        }
        inventory = game.getServer().createInventory(this, 54, pictures ? art.title() : Texts.text("<b>" + name()));
        clicks.clear();
        others.clear();
        below.clear();
        fill();
        Window before = back();
        put(
                CORNER,
                icon(
                        before == null ? "gui/close" : "gui/back",
                        before == null ? Material.BARRIER : Material.OAK_DOOR,
                        before == null ? "<red><b>Zamknij" : "<yellow><b>Wróć"),
                () -> {
                    if (before == null) {
                        player.closeInventory();
                    } else {
                        before.open();
                    }
                });
        opened = game.getServer().getCurrentTick();
        // Before it opens, so that the rows below never blink when the same window is painted anew.
        if (pictures || !below.isEmpty()) {
            for (int slot = BELOW; slot < SLOTS; slot++) {
                player.getInventory().setItem(slot - BELOW + OWN, below.get(slot));
            }
        }
        player.openInventory(inventory);
    }

    /** The same window painted anew, a moment after the player clicked in the one before: here nothing is too early. */
    final void follow(Window before) {
        int since = before.opened;
        open();
        opened = since;
    }

    final void click(int slot, boolean right) {
        Runnable action = right && others.containsKey(slot) ? others.get(slot) : clicks.get(slot);
        refresh.click(game.getServer().getCurrentTick());
        if (action != null && game.getServer().getCurrentTick() - opened >= EARLY) {
            action.run();
        }
    }

    final void put(int slot, ItemStack item, Runnable action) {
        if (slot < BELOW) {
            inventory.setItem(slot, item);
        } else {
            below.put(slot, item);
        }
        if (action != null) {
            clicks.put(slot, action);
        }
    }

    /** Something big for the niche in the second row; its words are over all of it. */
    final void niche(ItemStack big, Runnable action) {
        for (int slot : NICHE) {
            if (slot == MIDDLE || pictures) {
                put(slot, slot == MIDDLE ? big : blank(big), action);
            }
        }
    }

    /** The right button does something else than the left one here. */
    final void right(int slot, Runnable action) {
        others.put(slot, action);
    }

    /** One painted button over several slots in a row. */
    final void button(int first, int last, Material plain, String name, List<String> lore, Runnable action) {
        button(first, last, icon("gui/blank", plain, name, lore), action);
    }

    /** The same, all of them with this thing in it. */
    final void button(int first, int last, ItemStack item, Runnable action) {
        for (int slot = first; slot <= last; slot++) {
            // Without the pack one thing in the middle is enough.
            if (pictures || slot == (first + last) / 2) {
                put(slot, item, action);
            }
        }
    }

    final ItemStack icon(String model, Material plain, String name, String... lore) {
        return icon(model, plain, name, List.of(lore));
    }

    final ItemStack icon(String model, Material plain, String name, List<String> lore) {
        return icon(pictures, model, plain, name, lore);
    }

    /** One thing in a slot, with its own model for players who have the pack. */
    static ItemStack icon(boolean pictures, String model, Material plain, String name, List<String> lore) {
        return thing(
                pictures,
                model,
                plain,
                Texts.item(name),
                lore.stream().map(Texts::item).toList());
    }

    private static ItemStack thing(
            boolean pictures, String model, Material plain, Component name, List<Component> lore) {
        ItemStack item = ItemStack.of(plain);
        item.editMeta(meta -> {
            meta.customName(name);
            meta.lore(lore);
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_DYE);
            meta.setMaxStackSize(1);
            if (pictures) {
                meta.setItemModel(new NamespacedKey("mchosting", model));
            }
        });
        // The game would write over our words that a bag of its own is empty.
        item.unsetData(DataComponentTypes.BUNDLE_CONTENTS);
        return item;
    }

    /** For words with something in them that a player has typed: that has to come in a place and is never read as tags. */
    final ItemStack thing(String model, Material plain, Component name, List<Component> lore) {
        return thing(pictures, model, plain, name, lore);
    }

    /** The flag of a crew; {@code model} is one of those for windows, see resourcepack/lowisko_crew.py. */
    final ItemStack flag(String model, Dress.Flag flag, Component name, List<Component> lore) {
        ItemStack item = thing("lowisko/" + model, Material.CYAN_BANNER, name, lore);
        Vessel.flag(item, flag, 0);
        return item;
    }

    /** Nothing to see, but the same words: for the slots beside a thing that is bigger than one. */
    final ItemStack blank(ItemStack thing) {
        ItemStack blank = thing.clone();
        blank.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", "gui/blank")));
        return blank;
    }

    /** The same head as big as the niche beside a plate. */
    final ItemStack big(ItemStack head) {
        if (pictures) {
            head.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", "lowisko/duza_glowa")));
        }
        return head;
    }

    /** The head of a player with their nick, which is never read as tags. */
    static ItemStack head(PlayerProfile face, String nick, List<Component> lore) {
        ItemStack head = ItemStack.of(Material.PLAYER_HEAD);
        head.editMeta(SkullMeta.class, meta -> {
            meta.setPlayerProfile(face);
            meta.customName(Texts.item("<#ffd36b><b><nick>", Placeholder.unparsed("nick", nick)));
            meta.lore(lore);
        });
        return head;
    }

    final void sound(org.bukkit.Sound sound, float pitch) {
        player.playSound(player, sound, SoundCategory.PLAYERS, 0.6f, pitch);
    }

    /** After something was bought: it is saved at once and the news is on the screen when the window is closed. */
    final void bought(Shop.Answer answer, long price) {
        switch (answer) {
            case DONE -> {
                sound(org.bukkit.Sound.ENTITY_PLAYER_LEVELUP, 1.4f);
                game.save(player);
            }
            case POOR -> {
                sound(org.bukkit.Sound.ENTITY_VILLAGER_NO, 1);
                player.sendMessage(Texts.text("<#ffc93c>Brakuje jeszcze <white>"
                        + Market.number(price - journal.purse.shells()) + "</white> muszelek."));
            }
            case OWNED, NOT_SOLD -> sound(org.bukkit.Sound.UI_BUTTON_CLICK, 0.8f);
        }
        open();
    }
}
