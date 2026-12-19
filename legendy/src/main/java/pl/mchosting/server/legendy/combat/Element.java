package pl.mchosting.server.legendy.combat;

/** The element of a weapon: its colours, the status it leaves and how its damage numbers look. */
public enum Element {
    WIND("Wiatr", 0x7DF2D0, 0xEEFAF6, Status.GUST, "CLOUD"),
    FIRE("Ogień", 0xFF7A1A, 0xFFD24A, Status.BURN, "FLAME"),
    ICE("Lód", 0x7CCBFF, 0xE8FBFF, Status.CHILL, "SNOWFLAKE"),
    STORM("Elektryczność", 0xFFE64A, 0xB48AF0, Status.SHOCK, "ELECTRIC_SPARK"),
    DARK("Ciemność", 0x8A4AE0, 0x2A1E4A, Status.CURSE, "WITCH"),
    EARTH("Ziemia", 0xC89A4A, 0x8A8478, null, "CRIT"),
    SHADOW("Cień", 0xA66AFF, 0x241C3C, Status.CURSE, "SMOKE"),
    LIGHT("Światło", 0xFFE680, 0xFFFBE0, Status.MARK, "END_ROD"),
    COSMOS("Kosmos", 0x8A7AFF, 0xFF8AE0, Status.SLOW, "END_ROD"),
    ARCANE("Magia", 0xC07AFF, 0x6AE8FF, Status.MARK, "ENCHANT"),
    DRAGON("Smoczy ogień", 0xFF5A1A, 0x8A2A22, Status.BURN, "FLAME"),
    NATURE("Natura", 0xFF9AC8, 0x7AD06A, Status.BLEED, "CHERRY_LEAVES"),
    WATER("Woda", 0x4AC8F0, 0xC8F8FF, Status.WET, "SPLASH"),
    ENERGY("Energia", 0xFFB020, 0xFFF0A0, null, "CRIT"),
    RUNE("Magia runiczna", 0x6AF0FF, 0x8A5AE0, Status.MARK, "ENCHANT"),
    TECH("Technologia", 0x4AF0FF, 0xAEB8C8, Status.SHOCK, "ELECTRIC_SPARK"),
    BLOOD("Karmazynowa energia", 0xE81E3A, 0x5A0818, Status.BLEED, "DAMAGE_INDICATOR"),
    TIME("Czas", 0x6AFFE0, 0xD8B46A, Status.SLOW, "END_ROD"),
    PRIMAL("Energia pierwotna", 0xFFFFFF, 0xFFE24A, Status.MARK, "END_ROD");

    public final String label;
    /** Main colour of effects, as 0xRRGGBB. */
    public final int primary;
    /** Second colour: cores, sparks and trims. */
    public final int secondary;
    /** Status left by skills of this element; null when it leaves none. */
    public final Status status;
    /** Name of the vanilla particle that fits the element. */
    public final String particle;

    Element(String label, int primary, int secondary, Status status, String particle) {
        this.label = label;
        this.primary = primary;
        this.secondary = secondary;
        this.status = status;
        this.particle = particle;
    }
}
