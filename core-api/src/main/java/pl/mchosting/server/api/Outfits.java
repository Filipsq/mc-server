package pl.mchosting.server.api;

import java.util.Optional;
import java.util.UUID;

/**
 * Draws suits of armour on players. What a game puts on them shows together with the cosmetics they bought, and a
 * bought cosmetic always wins the place both want, unless the game hides it. Only looks: what a suit gives is the
 * game's business. Implemented by the cosmetics plugin. Main thread only.
 */
public interface Outfits {

    /** Puts a suit on the player instead of the last one; {@link Outfit#NONE} takes it off. */
    void wear(UUID player, Outfit outfit);

    /**
     * Moves a part of the player's suit. A part that was never moved is not shown.
     *
     * @param part its index in {@link Outfit#parts()}
     */
    void move(UUID player, int part, Outfit.Pose pose);

    /**
     * The gloves that show on the player's arms, bought or just tried on, by the name of their model in the resource
     * pack. Nothing else should cover the arms then.
     */
    Optional<String> gloves(UUID player);

    /**
     * Whether armour shows on the player's body that they bought or are just trying on. It has shoulders of its own, so
     * a game should not hang those of its suit on the arms then.
     */
    boolean armour(UUID player);

    /**
     * Takes off everything the player bought, so that only the suit shows, or puts it on again. Their account keeps
     * what they wear. It shows again by itself once they wear something else in the shop or leave the server.
     */
    void hideBought(UUID player, boolean hidden);

    /** Whether {@link #hideBought} hides what the player bought now. */
    boolean boughtHidden(UUID player);

    /** Whether the player wears anything they bought, hidden or not. */
    boolean wearsBought(UUID player);
}
