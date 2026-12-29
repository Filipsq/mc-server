package pl.mchosting.server.kosmetyki;

import com.destroystokyo.paper.event.server.ServerTickEndEvent;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.CustomModelData;
import io.papermc.paper.event.entity.EntityEquipmentChangedEvent;
import io.papermc.paper.event.player.PlayerTrackEntityEvent;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import net.kyori.adventure.key.Key;
import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MainHand;

/**
 * Hangs the pauldrons and the gloves of a player on what they hold, for everybody who looks at them. The players' games
 * swing the arms by rules of their own, and only the thing in a hand goes exactly along, whatever the arm does. So the
 * others are told that it looks a little different: like itself, with the pauldron and the glove on its arm ({@code
 * resourcepack/dressed_hands.py}). An empty hand holds a thing that shows nothing but those. What the player really has,
 * and what they see of it themselves, stays as it is. Main thread only.
 */
final class Hands implements Listener {

    /** The arm at the right or the left side of a player, whichever is their main one. */
    enum Side {
        RIGHT,
        LEFT;

        /** @param side 1 for the right one, -1 for the left one */
        static Side of(int side) {
            return side > 0 ? RIGHT : LEFT;
        }
    }

    private static final List<EquipmentSlot> HANDS = List.of(EquipmentSlot.HAND, EquipmentSlot.OFF_HAND);

    /** Which of the names on a thing are those of the armour and of the gloves; the ones before belong to the thing itself. */
    private static final int ARMOUR = 8;

    private static final String FOLDER = "kosmetyki/reka/";

    /** The looks of things that have one with a dressed arm. */
    private static final Set<String> KNOWN = load();

    /** What a player shows on their arms. */
    private static final class Arms {
        /** The names of their armour and their gloves; "" for one that has nothing on the arms. */
        List<String> names = List.of();

        Set<EquipmentSlot> dressed = Set.of();
        /** Whether everybody has to hear of it at the end of this tick, or only those who have just come. */
        boolean news;

        final Set<UUID> newcomers = new HashSet<>();
    }

    private final Server server;
    private final Map<UUID, Arms> arms = new HashMap<>();

    Hands(Server server) {
        this.server = server;
    }

    /**
     * Every tick: what a player wears on their arms.
     *
     * @param armour and {@code gloves} as they are seen now, or null
     * @return the arms that carry it themselves for everybody else, so that it must not be shown there a second time
     */
    Set<Side> wear(Player player, Cosmetic armour, Cosmetic gloves) {
        List<String> names = names(armour, gloves);
        Arms state = arms.get(player.getUniqueId());
        if (state == null) {
            if (names.isEmpty()) {
                return Set.of();
            }
            state = new Arms();
            arms.put(player.getUniqueId(), state);
        }
        Set<EquipmentSlot> dressed = EnumSet.noneOf(EquipmentSlot.class);
        Set<Side> sides = EnumSet.noneOf(Side.class);
        if (!names.isEmpty()) {
            for (EquipmentSlot hand : HANDS) {
                if (look(player.getInventory().getItem(hand)) != null) {
                    dressed.add(hand);
                    sides.add(side(player, hand));
                }
            }
        }
        if (!names.equals(state.names) || !dressed.equals(state.dressed)) {
            state.names = names;
            state.dressed = dressed;
            state.news = true;
        }
        return sides;
    }

    static Side side(Player player, EquipmentSlot hand) {
        return (hand == EquipmentSlot.HAND) == (player.getMainHand() == MainHand.RIGHT) ? Side.RIGHT : Side.LEFT;
    }

    private static List<String> names(Cosmetic armour, Cosmetic gloves) {
        String shoulders =
                GearPart.of(armour).stream().anyMatch(part -> part.hold().shoulder()) ? name(armour) : "";
        String fists = GearPart.of(gloves).stream().anyMatch(part -> part.hold().arm()) ? name(gloves) : "";
        return shoulders.isEmpty() && fists.isEmpty() ? List.of() : List.of(shoulders, fists);
    }

    private static String name(Cosmetic cosmetic) {
        return cosmetic.name().toLowerCase(Locale.ROOT);
    }

    /** The look of a thing with a dressed arm, or null for a thing that has none. */
    private static Key look(ItemStack held) {
        if (held.isEmpty()) {
            return Key.key(Pack.NAMESPACE, FOLDER + "pusta");
        }
        Key plain = held.getData(DataComponentTypes.ITEM_MODEL);
        return plain == null ? null : dressed(plain, KNOWN);
    }

    /** Where the look of a thing with a dressed arm is, if it is one of the {@code known} ones. */
    static Key dressed(Key plain, Set<String> known) {
        if (!known.contains(plain.asString())) {
            return null;
        }
        return Key.key(
                Pack.NAMESPACE,
                FOLDER + (plain.namespace().equals(Pack.NAMESPACE) ? "" : plain.namespace() + "/") + plain.value());
    }

    /** The names on a thing, with those of the armour and the gloves in their places. */
    static List<String> with(List<String> before, List<String> names) {
        List<String> all = new ArrayList<>(before.subList(0, Math.min(ARMOUR, before.size())));
        while (all.size() < ARMOUR) {
            all.add("");
        }
        all.addAll(names);
        return all;
    }

    private static ItemStack dress(ItemStack held, List<String> names) {
        ItemStack dressed = held.isEmpty() ? ItemStack.of(Material.PAPER) : held.clone();
        CustomModelData before = dressed.getData(DataComponentTypes.CUSTOM_MODEL_DATA);
        CustomModelData.Builder data = CustomModelData.customModelData();
        if (before != null) {
            data.addFloats(before.floats()).addFlags(before.flags()).addColors(before.colors());
        }
        dressed.setData(
                DataComponentTypes.CUSTOM_MODEL_DATA,
                data.addStrings(with(before == null ? List.of() : before.strings(), names)));
        dressed.setData(DataComponentTypes.ITEM_MODEL, Objects.requireNonNull(look(held)));
        return dressed;
    }

    /** What the others see in the hands of a player. */
    private static Map<EquipmentSlot, ItemStack> held(Player player, Arms state) {
        Map<EquipmentSlot, ItemStack> held = new EnumMap<>(EquipmentSlot.class);
        for (EquipmentSlot hand : HANDS) {
            ItemStack real = player.getInventory().getItem(hand);
            held.put(hand, state.dressed.contains(hand) ? dress(real, state.names) : real);
        }
        return held;
    }

    /** The server tells everybody what is new in a hand: what we say has to come after that. */
    @EventHandler(priority = EventPriority.MONITOR)
    void onChange(EntityEquipmentChangedEvent event) {
        Arms state = arms.get(event.getEntity().getUniqueId());
        if (state != null && HANDS.stream().anyMatch(event.getEquipmentChanges()::containsKey)) {
            state.news = true;
        }
    }

    /** Somebody comes into view: the server is about to tell of what is really in their hands. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    void onTrack(PlayerTrackEntityEvent event) {
        Arms state = arms.get(event.getEntity().getUniqueId());
        if (state != null) {
            state.newcomers.add(event.getPlayer().getUniqueId());
        }
    }

    /** After everything the server itself has to say in this tick. */
    @EventHandler
    void onTickEnd(ServerTickEndEvent event) {
        arms.entrySet().removeIf(entry -> {
            Arms state = entry.getValue();
            Player player = state.news || !state.newcomers.isEmpty() ? server.getPlayer(entry.getKey()) : null;
            if (player != null) {
                tell(player, state);
            }
            state.news = false;
            state.newcomers.clear();
            return state.names.isEmpty();
        });
    }

    private static void tell(Player player, Arms state) {
        Map<EquipmentSlot, ItemStack> held = held(player, state);
        for (Player viewer : player.getTrackedBy()) {
            UUID id = viewer.getUniqueId();
            if (!bedrock(id) && (state.news || state.newcomers.contains(id))) {
                viewer.sendEquipmentChange(player, held);
            }
        }
    }

    /**
     * Whether somebody plays the Bedrock edition, which has none of our looks: it would show the thing in an empty hand
     * as a sheet of paper. Floodgate gives such players ids that begin with zeros.
     */
    static boolean bedrock(UUID player) {
        return player.getMostSignificantBits() == 0;
    }

    void forget(UUID player) {
        arms.remove(player);
    }

    /** Everybody sees again what the players really hold (server stopping). */
    void clear() {
        arms.forEach((id, state) -> {
            Player player = server.getPlayer(id);
            if (player != null) {
                state.dressed = Set.of();
                state.news = true;
                tell(player, state);
            }
        });
        arms.clear();
    }

    private static Set<String> load() {
        try (var in = new BufferedReader(new InputStreamReader(
                Objects.requireNonNull(Hands.class.getResourceAsStream("/rece.txt")), StandardCharsets.UTF_8))) {
            return in.lines()
                    .filter(line -> !line.isBlank() && !line.startsWith("#"))
                    .collect(Collectors.toUnmodifiableSet());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
