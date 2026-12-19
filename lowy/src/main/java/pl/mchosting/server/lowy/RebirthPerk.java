package pl.mchosting.server.lowy;

/**
 * The rebirth shop: lasting bonuses bought with rebirth points. They stay through every next
 * rebirth.
 */
enum RebirthPerk {
    MONETY("Więcej monet", "+10% monet z zagrody", 1, 20, 10),
    ZASIEG("Więcej zasięgu", "+10% zasięgu z treningu", 1, 20, 10),
    SZCZESCIE("Więcej szczęścia", "+5% szczęścia przy złapaniu", 1, 20, 5),
    KOMPAN("Miejsce w drużynie", "+1 pomocnik w drużynie", 3, 2, 1),
    ZLOBEK("Miejsce w żłobku", "+1 zwierzę w żłobku (maszyna w tunelu)", 2, 2, 1),
    /** The teleport compass of the hotbar ({@link Teleports}); bought once. */
    KOMPAS("Kompas teleportacji", "Teleport do handlarzy, zagrody, topek i skrzyń", 1, 1, 1);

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

    /**
     * Rebirth points for {@code level} (1 = the first one bought). The team place costs 3, then 5;
     * the nursery place 2;
     * the others 1 point for levels 1 to 5, 2 for 6 to 10 and 3 for 11 to 20.
     */
    int cost(int level) {
        if (this == KOMPAN) {
            return level <= 1 ? cost : cost + 2;
        }
        if (level <= 5) {
            return cost;
        }
        return level <= 10 ? cost + 1 : cost + 2;
    }

    int maxLevel() {
        return maxLevel;
    }

    /** What one level gives: percent for coins, range and luck, places for the team and the nursery, 1 for the compass. */
    int perLevel() {
        return perLevel;
    }
}
