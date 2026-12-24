package pl.mchosting.server.kosmetyki;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import pl.mchosting.server.api.Cosmetics;

/**
 * What comes with a rank instead of being sold: who has the rank has it at once, and nobody else does, also not
 * someone who had the rank once and whose account still remembers it. Plain logic, no Bukkit.
 */
final class RankGifts {

    /** The id of the owner's rank in the ranks plugin. */
    static final String OWNER = "wlasciciel";

    private static final Set<String> OF_OWNER = ids(Collection.WLASCICIEL.parts().stream());

    private static final Set<String> NOT_SOLD =
            ids(Arrays.stream(Cosmetic.values()).filter(cosmetic -> !cosmetic.forSale()));

    private RankGifts() {}

    /** The ids of everything a rank gives; {@code rank} is null for a player without one. */
    static Set<String> of(String rank) {
        return OWNER.equals(rank) ? OF_OWNER : Set.of();
    }

    /**
     * What a player with this rank has and wears: their account with the gifts of the rank and without all others.
     * Asked for every player on every tick; almost nobody has anything here, so for them it is a few lookups.
     */
    static Cosmetics seen(Cosmetics account, String rank) {
        Set<String> gifts = of(rank);
        if (account.owned().containsAll(gifts)
                && NOT_SOLD.stream().allMatch(id -> gifts.contains(id) || !account.owns(id))) {
            return account;
        }
        Set<String> owned = new HashSet<>(account.owned());
        owned.removeAll(NOT_SOLD);
        owned.addAll(gifts);
        Map<String, String> worn = new HashMap<>(account.equipped());
        worn.values().retainAll(owned);
        return new Cosmetics(owned, worn);
    }

    private static Set<String> ids(Stream<Cosmetic> cosmetics) {
        return cosmetics.map(Cosmetic::id).collect(Collectors.toUnmodifiableSet());
    }
}
