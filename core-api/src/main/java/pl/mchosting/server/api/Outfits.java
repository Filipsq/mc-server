package pl.mchosting.server.api;

import java.util.Optional;
import java.util.UUID;

/**
 * Draws suits of armour on players. What a game puts on them shows together with the cosmetics they bought, and a
 * bought cosmetic always wins the place both want. Only looks: what a suit gives is the game's business. Implemented by
 * the cosmetics plugin. Main thread only.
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
}
