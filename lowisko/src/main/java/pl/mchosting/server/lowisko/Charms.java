package pl.mchosting.server.lowisko;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import pl.mchosting.server.api.UnderConstruction;

/**
 * What the tree of skills puts into the hotbar: the horn that calls a big fish, the gull that carries fish to the market
 * and the golden fish with its wishes.
 */
final class Charms implements Part {

    /** Seconds until the horn can be blown again. */
    static final int HORN = 600;

    /** Ticks between two looks at the clock of the horn. */
    private static final int CLOCK = 20;

    private final LowiskoPlugin game;

    /** What lies in the slots now, to see when it has to change. */
    private final Map<UUID, List<Object>> shown = new HashMap<>();

    Charms(LowiskoPlugin game) {
        this.game = game;
    }

    private static long now() {
        return System.currentTimeMillis() / 1000;
    }

    @Override
    public void tick(Player player, Journal journal) {
        if ((game.getServer().getCurrentTick() + player.getEntityId()) % CLOCK != 0
                && shown.containsKey(player.getUniqueId())) {
            return;
        }
        // Minutes are exact enough for a line on an item.
        long minutes = Math.max(0, Math.ceilDiv(journal.horn - now(), 60));
        List<Object> look = List.of(journal.can(Skill.ROG), minutes, journal.can(Skill.MEWA), journal.wishes);
        List<Object> before = shown.put(player.getUniqueId(), look);
        if (look.equals(before)) {
            return;
        }
        if (journal.can(Skill.ROG)) {
            player.getInventory().setItem(Hotbar.HORN, horn(minutes));
        }
        if (journal.can(Skill.MEWA)) {
            player.getInventory().setItem(Hotbar.GULL, gull());
        }
        player.getInventory().setItem(Hotbar.WISH, journal.wishes == 0 ? null : golden(journal.wishes));
    }

    @Override
    public void leave(Player player) {
        shown.remove(player.getUniqueId());
    }

    private static ItemStack horn(long minutes) {
        // Not the horn of the game: that one would sound at every click, whatever the server says.
        ItemStack item = thing(Material.BONE, NamespacedKey.minecraft("goat_horn"), "<#6fc6ff><b>Róg mórz");
        item.editMeta(meta -> meta.lore(List.of(
                Texts.item("<gray>Zadmij na łódce, a przypłynie wielka ryba."),
                Texts.item(minutes == 0 ? "<#7beb80>Gotowy!" : "<gray>Odpoczywa jeszcze <white>" + minutes + " min"))));
        return item;
    }

    private ItemStack gull() {
        ItemStack item = thing(Material.FEATHER, own("mewa"), "<#ffd257><b>Mewa kurier");
        item.editMeta(
                meta -> meta.lore(List.of(Texts.item("<gray>Zaniesie Twoje ryby do rybaka, gdziekolwiek jesteś."))));
        return item;
    }

    private ItemStack golden(int wishes) {
        ItemStack item = thing(Material.TROPICAL_FISH, own("zlota_rybka"), "<#ffd257><b>Złota Rybka");
        item.editMeta(meta -> {
            meta.lore(List.of(
                    Texts.item("<white>Spełni " + wishes + " "
                            + Words.form(wishes, "Twoje życzenie", "Twoje życzenia", "Twoich życzeń") + "."),
                    Texts.item("<yellow>Kliknij i wybierz.")));
            meta.setEnchantmentGlintOverride(true);
        });
        item.setAmount(Math.clamp(wishes, 1, 99));
        return item;
    }

    /** The key of a model of ours, or null without the pack. */
    private NamespacedKey own(String model) {
        return game.getServer().isResourcePackRequired() ? new NamespacedKey("mchosting", "lowisko/" + model) : null;
    }

    private static ItemStack thing(Material plain, NamespacedKey model, String name) {
        ItemStack item = ItemStack.of(plain);
        item.editMeta(meta -> {
            meta.customName(Texts.item(name));
            meta.setMaxStackSize(99);
            if (model != null) {
                meta.setItemModel(model);
            }
        });
        return item;
    }

    @Override
    public boolean click(Player player, Journal journal, int slot) {
        boolean busy = game.angler(player).filter(Angler::busy).isPresent();
        if (slot == Hotbar.HORN && journal.can(Skill.ROG)) {
            if (!busy) {
                blow(player, journal);
            }
            return true;
        }
        if (slot == Hotbar.GULL && journal.can(Skill.MEWA)) {
            if (!busy) {
                Sounds.gull(player);
                new NetWindow(game, player, journal, false).open();
            }
            return true;
        }
        if (slot == Hotbar.WISH && journal.wishes > 0) {
            if (!busy) {
                new WishWindow(game, player, journal, null).open();
            }
            return true;
        }
        return false;
    }

    private void blow(Player player, Journal journal) {
        long left = journal.horn - now();
        if (left > 0) {
            tell(
                    player,
                    "<#6fc6ff>Róg odpoczywa. <white>Jeszcze "
                            + (left < 60 ? left + " s" : Math.ceilDiv(left, 60) + " min") + ".");
            return;
        }
        if (!game.deck().aboard(player)) {
            tell(player, "<yellow>Zadmij w róg na łódce, na otwartej wodzie.");
            return;
        }
        if (!game.giants().summon(player, journal)) {
            tell(player, "<yellow>Tu jest za płytko dla wielkiej ryby. Wypłyń dalej od brzegu.");
            return;
        }
        journal.horn = now() + HORN;
        game.save(player);
        for (Player near : player.getWorld().getPlayers()) {
            if (near.getLocation().distanceSquared(player.getLocation()) < 48 * 48) {
                Sounds.horn(near);
            }
        }
        Location at = player.getEyeLocation();
        player.getWorld().spawnParticle(Particle.NOTE, at.add(at.getDirection()), 12, 0.6, 0.4, 0.6, 1);
        Texts.title(
                player, "<#6fc6ff><b>Róg mórz", "<white>Coś wielkiego płynie. Rzuć spławik <yellow>blisko cienia", 70);
    }

    private static void tell(Player player, String words) {
        player.sendActionBar(Texts.text(words));
    }

    /** The golden fish has come: says so, as soon as nothing else is on the screen. */
    void golden(Player player) {
        game.cheers()
                .say(
                        player,
                        "<#ffd257><b>Złota Rybka!",
                        "<white>Spełni Twoje życzenie. Kliknij ją <yellow>na pasku",
                        80,
                        Cheers.Size.HUGE);
        game.save(player);
    }

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> commands() {
        return List.of(Commands.literal("rybka")
                .requires(source -> source.getSender().hasPermission(UnderConstruction.ENTER))
                .executes(context -> {
                    if (context.getSource().getExecutor() instanceof Player player) {
                        game.journal(player).ifPresent(journal -> {
                            journal.wishes++;
                            golden(player);
                        });
                    }
                    return 1;
                }));
    }
}
