package pl.mchosting.server.lowisko;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.GameRules;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import pl.mchosting.server.api.UnderConstruction;

/** The levels of the angler ({@link Practice}): the bar above the hotbar, the news of a new one and the tree of {@link Skills}. */
final class Levels implements Part {

    /** Ticks for the name of the game before other news comes. */
    private static final int WELCOME = 80;

    private final LowiskoPlugin game;

    /** What stands on the item of the tree now, to see when it has to change. */
    private final Map<UUID, List<Integer>> shown = new HashMap<>();

    Levels(LowiskoPlugin game) {
        this.game = game;
    }

    @Override
    public void open(World world) {
        // The bar of the game that shows where others are would lie over the bar of the level.
        world.setGameRule(GameRules.LOCATOR_BAR, false);
    }

    @Override
    public void join(Player player, Journal journal) {
        bar(player, journal);
        int points = Skills.points(journal);
        if (points > 0 && journal.skills.isEmpty()) {
            // Whoever fished before there was a tree comes in with points and has not seen it yet.
            game.cheers().hush(player, WELCOME);
            game.cheers()
                    .say(
                            player,
                            "<#8ff0dc><b>Drzewko postaci",
                            "<white>Masz <#7beb80>" + points + " " + Words.form(points, "punkt", "punkty", "punktów")
                                    + "</#7beb80>! Kliknij <#8ff0dc>drzewko</#8ff0dc> na pasku",
                            80,
                            Cheers.Size.BIG);
        }
    }

    @Override
    public void tick(Player player, Journal journal) {
        List<Integer> now = List.of(Practice.level(journal.practice), Skills.points(journal));
        if (!now.equals(shown.put(player.getUniqueId(), now))) {
            player.getInventory().setItem(Hotbar.TREE, item(journal));
        }
    }

    @Override
    public void leave(Player player) {
        shown.remove(player.getUniqueId());
        player.setLevel(0);
        player.setExp(0);
    }

    private static void bar(Player player, Journal journal) {
        player.setLevel(Practice.level(journal.practice));
        player.setExp((float) Math.clamp(Practice.share(journal.practice), 0, 1));
    }

    private ItemStack item(Journal journal) {
        int points = Skills.points(journal);
        ItemStack item = ItemStack.of(Material.TUBE_CORAL);
        item.editMeta(meta -> {
            meta.customName(Texts.item("<#8ff0dc><b>Drzewko postaci"));
            meta.lore(List.of(
                    Texts.item("<gray>Twój poziom: <white>" + Practice.level(journal.practice)),
                    Texts.item(
                            points > 0
                                    ? "<#7beb80>Do wydania: " + points + " "
                                            + Words.form(points, "punkt", "punkty", "punktów")
                                    : Skills.spent(journal) == Skills.ALL
                                            ? "<#ffc93c>Umiesz już wszystko! Za poziomy dostajesz muszelki."
                                            : "<gray>Każdy poziom to punkt na nową umiejętność.")));
            // It shines and counts while there is something to learn.
            meta.setEnchantmentGlintOverride(points > 0);
            meta.setMaxStackSize(99);
            if (game.getServer().isResourcePackRequired()) {
                meta.setItemModel(new NamespacedKey("mchosting", "lowisko/drzewko"));
            }
        });
        item.setAmount(Math.clamp(points, 1, 99));
        return item;
    }

    /** The player has done something that teaches. */
    void gain(Player player, Journal journal, int amount) {
        Optional<Practice.Rise> rise = Practice.gain(journal, amount);
        bar(player, journal);
        if (rise.isEmpty()) {
            return;
        }
        int points = rise.get().points();
        String brings = points == 0
                ? "<#ffc93c>+" + Texts.shells(rise.get().shells())
                : points == 1
                        ? "<white>Nowy punkt! Kliknij <#8ff0dc>drzewko</#8ff0dc> na pasku"
                        : "<white>Nowe punkty: <#7beb80>" + points + "</#7beb80>! Kliknij <#8ff0dc>drzewko";
        game.cheers().say(player, "<#7beb80><b>Poziom " + rise.get().level() + "!", brings, 60, Cheers.Size.BIG);
        game.save(player);
    }

    @Override
    public boolean click(Player player, Journal journal, int slot) {
        if (slot != Hotbar.TREE) {
            return false;
        }
        look(player, journal);
        return true;
    }

    private void look(Player player, Journal journal) {
        // With a fish on the line there is no time to read.
        if (game.angler(player).filter(Angler::busy).isEmpty()) {
            new SkillWindow(game, player, journal, null, null).open();
        }
    }

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> commands() {
        return List.of(
                Commands.literal("drzewko").executes(context -> {
                    if (context.getSource().getExecutor() instanceof Player player) {
                        game.journal(player)
                                .ifPresentOrElse(
                                        journal -> look(player, journal),
                                        () -> player.sendMessage(
                                                Texts.text("<red>Najpierw wejdź na łowisko: <yellow>/lowisko")));
                    }
                    return 1;
                }),
                Commands.literal("poziomy")
                        .requires(source -> source.getSender().hasPermission(UnderConstruction.ENTER))
                        .then(Commands.argument("ile", IntegerArgumentType.integer(1, 60))
                                .executes(context -> {
                                    if (context.getSource().getExecutor() instanceof Player player) {
                                        rise(player, IntegerArgumentType.getInteger(context, "ile"));
                                    }
                                    return 1;
                                })));
    }

    /** Levels for the staff, to try out the tree. */
    private void rise(Player player, int levels) {
        Optional<Journal> journal = game.journal(player);
        if (journal.isEmpty()) {
            player.sendMessage(Texts.text("<red>Najpierw wejdź na łowisko: <yellow>/lowisko"));
            return;
        }
        long now = journal.get().practice;
        long wanted = Practice.begins(Practice.level(now) + levels);
        gain(player, journal.get(), (int) Math.min(Integer.MAX_VALUE, wanted - now));
    }
}
