package pl.mchosting.server.lowisko;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import pl.mchosting.server.api.UnderConstruction;

/** The rod in the hand of every player: how it looks and what stands on it. What its {@link Power} does is in {@link Knack}. */
final class Tackle implements Part {

    /** Ticks between two looks at whether a new day has come. */
    private static final int DAY = 20 * 30;

    private final LowiskoPlugin game;

    /** A rod with its bait. */
    private record Hand(Rod rod, Lure lure, boolean star, boolean gold) {

        static Hand of(Journal journal) {
            Rod rod = journal.rod;
            return new Hand(rod, journal.lure, journal.mastery.mastered(rod), journal.mastery.shines(rod));
        }
    }

    /** What every player holds now, to see when something else was chosen. */
    private final Map<UUID, Hand> held = new HashMap<>();

    Tackle(LowiskoPlugin game) {
        this.game = game;
    }

    @Override
    public void join(Player player, Journal journal) {
        hand(player, Hand.of(journal));
        freshen(player, journal);
    }

    /** The fisherman gives everybody fresh bait on every new day, see {@link Bait}. */
    private static void freshen(Player player, Journal journal) {
        if (journal.sold == 0) {
            // Nobody has met the fisherman yet.
            return;
        }
        long today = Races.today();
        if (Bait.refresh(journal, today) > 0) {
            player.sendMessage(
                    Texts.text("<#6beb6b>★ <b>Prezent od rybaka!</b> <white>Przy następnych <yellow>" + journal.bait
                            + "</yellow> braniach na morzu rzadkie ryby biorą częściej. Jutro dostaniesz nowy."));
        }
    }

    @Override
    public void tick(Player player, Journal journal) {
        // The present waits until the lesson is over.
        if ((game.getServer().getCurrentTick() + player.getEntityId()) % DAY == 0
                && !game.lessons().guides(player)) {
            freshen(player, journal);
        }
        // A new rod waits until the fish of the old one is out of the water.
        Hand now = Hand.of(journal);
        Hand old = held.get(player.getUniqueId());
        if (!now.equals(old)
                && game.angler(player)
                        .filter(angler -> angler.busy() || angler.away())
                        .isEmpty()) {
            // Nobody casts with one rod and catches with another.
            game.angler(player).ifPresent(Angler::reelIn);
            hand(player, now);
            Sounds.rod(player);
            game.boats()
                    .tell(
                            player,
                            now.rod == old.rod && now.lure != old.lure
                                    ? "<white>Na haczyku: " + now.lure.coloured()
                                    : "<white>W ręce: " + coloured(now.rod));
        }
    }

    @Override
    public void leave(Player player) {
        held.remove(player.getUniqueId());
    }

    private void hand(Player player, Hand hand) {
        held.put(player.getUniqueId(), hand);
        player.getInventory().setItem(Hotbar.ROD, item(hand, game.getServer().isResourcePackRequired()));
    }

    /** In front of the name of a rod that is mastered, see {@link Mastery}. */
    static final String STAR = "<#ffc93c><b>★</b></#ffc93c> ";

    /** The name of a rod in the colour of the island it comes from. */
    static String coloured(Rod rod) {
        return "<#" + "%06x".formatted(rod.island.colour) + "><b>" + rod.label + "</b></#"
                + "%06x".formatted(rod.island.colour) + ">";
    }

    /** What the item of a rod looks like, in the hand and in the shop. */
    static NamespacedKey model(Rod rod, boolean gold) {
        return new NamespacedKey("mchosting", "lowisko/" + (gold ? "zlota_" : "") + "wedka_" + rod.id());
    }

    /** The same for a fight: whoever holds it does not see it with their own eyes. */
    static NamespacedKey unseen(Rod rod, boolean gold) {
        return new NamespacedKey("mchosting", model(rod, gold).getKey() + "_hol");
    }

    private static ItemStack item(Hand hand, boolean pictures) {
        ItemStack item = new ItemStack(Material.FISHING_ROD);
        item.editMeta(meta -> {
            describe(meta, hand);
            meta.setUnbreakable(true);
            meta.addItemFlags(ItemFlag.HIDE_UNBREAKABLE);
            if (pictures) {
                meta.setItemModel(model(hand.rod, hand.gold));
            }
        });
        Bob.bait(item, hand.lure);
        return item;
    }

    private static void describe(ItemMeta meta, Hand hand) {
        Rod rod = hand.rod;
        Lure lure = hand.lure;
        meta.customName(Texts.item((hand.star ? STAR : "") + coloured(rod)));
        List<Component> lines = new ArrayList<>();
        lines.add(Texts.item("<white>Na haczyku: " + lure.coloured()));
        lines.add(Texts.item("<white>Siła <#ff8a76>" + rod.might + "</#ff8a76>   Kontrola <#ffc93c>+" + rod.control
                + "%</#ffc93c>"));
        lines.add(Texts.item("<white>Szybkość <#8fe9ff>+" + rod.speed + "%</#8fe9ff>   Szczęście <#6beb6b>+" + rod.luck
                + "%</#6beb6b>"));
        lines.add(Texts.item("<white>Udźwig <#ff9e4a>"
                + (rod.carries >= Rod.ANY ? "bez granic" : "do " + thousands(rod.carries) + " kg") + "</#ff9e4a>"));
        lines.add(Texts.item("<white>Łatwe ryby wyciąga <#8fe9ff>" + RodShelf.quick(rod) + "</#8fe9ff>"));
        if (rod.power != Power.BRAK) {
            lines.add(Component.empty());
            lines.add(Texts.item("<#ffc93c><b>" + rod.power.label));
            lines.add(Texts.item("<white>" + rod.power.words));
        }
        lines.add(Component.empty());
        lines.add(Texts.item("<yellow>Prawy przycisk</yellow><white>: zarzuć, a gdy spławik zniknie, zatnij."));
        lines.add(Texts.item("<white>W czasie holu trzymaj <yellow>spację</yellow>."));
        lines.add(Texts.item("<yellow>Kliknij ją w ekwipunku</yellow><white>: zmień wędkę."));
        meta.lore(lines);
    }

    /** "1 200" and not "1200": easier to read for a child. */
    static String thousands(long number) {
        return "%,d".formatted(number).replace(',', ' ').replace('\u00a0', ' ').replace('.', ' ');
    }

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> commands() {
        return List.of(Commands.literal("wedka")
                .requires(source -> source.getSender().hasPermission(UnderConstruction.ENTER))
                .then(Commands.argument("wedka", StringArgumentType.word())
                        .suggests((context, list) -> {
                            Arrays.stream(Rod.values())
                                    .map(Rod::id)
                                    .filter(id -> id.startsWith(list.getRemainingLowerCase()))
                                    .forEach(list::suggest);
                            return list.buildFuture();
                        })
                        .executes(context -> take(context, false))
                        .then(Commands.literal("zlota").executes(context -> take(context, true)))));
    }

    private int take(CommandContext<CommandSourceStack> context, boolean golden) {
        if (context.getSource().getExecutor() instanceof Player player) {
            take(player, StringArgumentType.getString(context, "wedka"), golden);
        }
        return 1;
    }

    /** Puts a rod into the hand to try it out. */
    private void take(Player player, String id, boolean golden) {
        Journal journal = game.journal(player).orElse(null);
        Rod rod = Arrays.stream(Rod.values())
                .filter(each -> each.id().equalsIgnoreCase(id))
                .findFirst()
                .orElse(null);
        if (journal == null) {
            player.sendMessage(Texts.text("<red>Najpierw wejdź na łowisko: <yellow>/lowisko"));
        } else if (rod == null) {
            player.sendMessage(Texts.text("<red>Nie ma takiej wędki. Wybierz z podpowiedzi."));
        } else {
            journal.rods.add(rod);
            journal.rod = rod;
            if (golden) {
                journal.mastery.finish(rod);
            }
            player.sendMessage(Texts.text("<white>W ręce: " + coloured(rod)
                    + (rod.power == Power.BRAK ? "" : "<white>. " + rod.power.words)));
        }
    }
}
