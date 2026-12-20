package pl.mchosting.server.legendy.combat;

/** Element combinations: a hit of the right kind on an enemy with the right status sets off a bonus effect. */
public enum Reaction {
    /** Ice + hammer, earth or a heavy blow of an ice weapon: the frozen enemy bursts. */
    SHATTER("Roztrzaskanie", 2.0, 3.0, Status.FROZEN, null),
    /** Water + electricity: lightning jumps through wet enemies. */
    CHAIN_SHOCK("Łańcuchowe porażenie", 0.7, 6.0, Status.WET, Status.SHOCK),
    /** Wind + fire: a burning whirlwind. */
    FIRE_TORNADO("Ogniste tornado", 1.2, 4.0, null, Status.BURN),
    /** Shadow + magic: the curse explodes. */
    ABYSS("Eksplozja otchłani", 1.8, 3.5, Status.CURSE, null);

    public final String label;
    /** Bonus damage as a multiple of the triggering hit. */
    public final double power;
    /** Radius in which other enemies are hit by the bonus. */
    public final double radius;
    /** Status removed from the enemy when the reaction fires. */
    public final Status consumes;
    /** Status left on everything the reaction hits. */
    public final Status leaves;

    Reaction(String label, double power, double radius, Status consumes, Status leaves) {
        this.label = label;
        this.power = power;
        this.radius = radius;
        this.consumes = consumes;
        this.leaves = leaves;
    }

    /**
     * The reaction a hit sets off, or null.
     *
     * @param kind family of the weapon, or null when a hero attacks
     * @param heavy true for heavy attacks and ultimates
     */
    public static Reaction of(Afflictions target, int now, Element element, WeaponKind kind, boolean heavy) {
        if (target.has(Status.FROZEN, now)
                && (element == Element.EARTH
                        || kind == WeaponKind.HAMMER
                        || heavy && (element == Element.ICE || kind != null && kind.heavy()))) return SHATTER;
        if (target.has(Status.WET, now) && (element == Element.STORM || element == Element.TECH)) return CHAIN_SHOCK;
        boolean fire = element == Element.FIRE || element == Element.DRAGON;
        if (target.has(Status.BURN, now) && element == Element.WIND || target.has(Status.GUST, now) && fire)
            return FIRE_TORNADO;
        if (target.has(Status.CURSE, now) && (element == Element.ARCANE || element == Element.RUNE)) return ABYSS;
        return null;
    }

    /** Removes what the reaction uses up, so it cannot fire again on the next hit. */
    public void consume(Afflictions target) {
        if (consumes != null) target.clear(consumes);
        if (this == FIRE_TORNADO) {
            target.clear(Status.GUST);
            target.clear(Status.BURN);
        }
    }
}
