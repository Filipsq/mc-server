package pl.mchosting.server.lowy;

/**
 * The rebirth shop: lasting bonuses bought with rebirth points. They stay through every next
 * rebirth.
 */
enum RebirthPerk {
    MONETY("Więcej monet", "+10% monet z zagrody", 1, 20, 10),
    ZASIEG("Więcej zasięgu", "+10% zasięgu z treningu", 1, 20, 10),
    SZCZESCIE("Więcej szczęścia", "+5% szczęścia przy złapaniu", 1, 20, 5),
    KOMPAN("Miejsce w drużynie", "+1 pomocnik w drużynie", 3, 2, 1);

    private final String displayName;
    private final String description;
    private final int cost;
    private final int maxLevel;
    private final int perLevel;

    RebirthPerk(String displayName, String description, int cost, int maxLevel, int perLevel) {
        this.displayName = displayName;
        this.description = description;
        this.cost = cost;
        this.maxLevel = maxLevel;
        this.perLevel = perLevel;
    }

    String displayName() {
        return displayName;
    }

    String description() {
        return description;
    }

    /** Rebirth points for one level. */
    int cost() {
        return cost;
    }

    int maxLevel() {
        return maxLevel;
    }

    /** What one level gives: percent for coins, range and luck, helpers for the team. */
    int perLevel() {
        return perLevel;
    }
}
