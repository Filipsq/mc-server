package pl.mchosting.server.lowy;

/**
 * The shot trails that the mcoin shop sold before {@link ShotExtra#WSTEGA} took their place. Whoever bought one still
 * has it. The particles are in {@link TrailLook}.
 */
enum Trail {
    SERDUSZKA("Serduszka", "<red>"),
    NUTKI("Nutki", "<green>"),
    BANKI("Bańki", "<aqua>"),
    KONFETTI("Konfetti", "<yellow>"),
    DUSZE("Dusze", "<dark_aqua>"),
    MIOD("Krople miodu", "<gold>");

    private final String displayName;
    private final String color;

    Trail(String displayName, String color) {
        this.displayName = displayName;
        this.color = color;
    }

    String displayName() {
        return displayName;
    }

    /** Name in its colour, as MiniMessage. */
    String fancyName() {
        return color + displayName;
    }
}
