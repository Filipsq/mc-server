package pl.mchosting.server.lowy;

/**
 * The upgrade tree, separate from weapons. Each branch has levels bought one after another.
 *
 * <ul>
 *   <li>Luneta: a spyglass to aim through; every level shows animals farther away while aiming.
 *   <li>Szczęście: more luck on every catch.
 *   <li>Cięciwa: faster arrows.
 *   <li>Mnożnik monet and Mnożnik zasięgu: sold by the banker, +20% per level.
 * </ul>
 */
enum Upgrade {
    LUNETA("Luneta", "Widzisz dalej, gdy celujesz przez lunetę", 5, 1_500, 100),
    SZCZESCIE("Szczęście", "Więcej szczęścia przy każdym złapaniu", 10, 5_000, 8),
    CIECIWA("Cięciwa", "Szybsze strzały", 6, 3_000, 10),
    MONETY("Mnożnik monet", "+20% monet z zagrody za poziom", 10, 2_000, 6),
    ZASIEG("Mnożnik zasięgu", "+20% zasięgu z treningu za poziom", 10, 1_500, 6);

    /** Each level of the banker's multipliers adds this many percent. */
    static final int MULTIPLIER_PERCENT = 20;

    /** Animals farther than this are hidden unless the player aims through the spyglass. */
    static final int BASE_SIGHT = 70;
    /** Each spyglass level shows animals this much farther while aiming. */
    static final int SIGHT_PER_LEVEL = 60;
    /** Each luck level adds this share of the weapon's luck. */
    static final double LUCK_PER_LEVEL = 0.2;
    /** Each string level adds this share of the arrow speed. */
    static final double SPEED_PER_LEVEL = 0.1;

    private final String displayName;
    private final String description;
    private final int maxLevel;
    private final long firstPrice;
    private final long priceStep;

    Upgrade(String displayName, String description, int maxLevel, long firstPrice, long priceStep) {
        this.displayName = displayName;
        this.description = description;
        this.maxLevel = maxLevel;
        this.firstPrice = firstPrice;
        this.priceStep = priceStep;
    }

    /** True for the upgrades of the banker; the optician sells the others. */
    boolean atBanker() {
        return this == MONETY || this == ZASIEG;
    }

    String displayName() {
        return displayName;
    }

    String description() {
        return description;
    }

    int maxLevel() {
        return maxLevel;
    }

    /** Price of reaching {@code level} (1 to {@link #maxLevel()}). */
    long price(int level) {
        if (level < 1 || level > maxLevel) {
            throw new IllegalArgumentException("No level " + level + " of " + this);
        }
        long price = firstPrice;
        for (int i = 1; i < level; i++) {
            price = Money.times(price, priceStep);
        }
        return price;
    }

    /** How far a player sees animals: farther while aiming through a spyglass of this level. */
    static int sight(int spyglassLevel, boolean aiming) {
        return aiming && spyglassLevel > 0 ? BASE_SIGHT + spyglassLevel * SIGHT_PER_LEVEL : BASE_SIGHT;
    }
}
