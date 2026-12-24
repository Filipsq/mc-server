package pl.mchosting.server.kosmetyki;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import pl.mchosting.server.api.CosmeticPurchase;
import pl.mchosting.server.api.Cosmetics;
import pl.mchosting.server.api.PlayerProfile;
import pl.mchosting.server.api.ProfileService;
import pl.mchosting.server.api.RankService;

/**
 * What players have and wear, as all of this plugin sees it: their account (core) and what their rank gives them
 * ({@link RankGifts}). Main thread only.
 */
final class Accounts {

    private final ProfileService profiles;
    /** Gives null on a server without the ranks plugin; there nobody has a rank. */
    private final Supplier<RankService> ranks;

    Accounts(ProfileService profiles, Supplier<RankService> ranks) {
        this.profiles = profiles;
        this.ranks = ranks;
    }

    long mcoins(UUID player) {
        return profiles.profile(player).map(PlayerProfile::mcoins).orElse(0L);
    }

    /** {@link Cosmetics#NONE} for a player whose account is not loaded. */
    Cosmetics of(UUID player) {
        return profiles.profile(player)
                .map(profile -> RankGifts.seen(profile.cosmetics(), rank(player)))
                .orElse(Cosmetics.NONE);
    }

    /** Puts something the player has on, or takes off what is in the slot. */
    void wear(UUID player, Slot slot, Optional<String> id) {
        // An account wears only what is in it, so what comes with the rank goes there first.
        id.filter(RankGifts.of(rank(player))::contains).ifPresent(gift -> profiles.buyCosmetic(player, gift, 0));
        profiles.wearCosmetic(player, slot.id(), id);
    }

    /** Buys something for this price. What the shop does not sell cannot be bought at all. */
    CosmeticPurchase buy(UUID player, Cosmetic cosmetic, long price) {
        if (!cosmetic.forSale()) {
            throw new IllegalArgumentException(cosmetic + " is not for sale");
        }
        return profiles.buyCosmetic(player, cosmetic.id(), price);
    }

    private String rank(UUID player) {
        RankService service = ranks.get();
        return service == null ? null : service.rank(player).id();
    }
}
