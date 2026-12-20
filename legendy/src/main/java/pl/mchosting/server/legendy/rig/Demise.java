package pl.mchosting.server.legendy.rig;

/** How a creature dies; each region's creature has its own way. */
public enum Demise {
    /** Goblin: falls on its back. */
    TOPPLE,
    /** Mummy: spins and unravels into a heap. */
    UNRAVEL,
    /** Yeti: crashes forward. */
    CRASH,
    /** Fish-man: flops on its side and twitches. */
    FLOP,
    /** Mushroom: goes flat like a pancake. */
    DEFLATE,
    /** Imp: burns down to an ember that rises. */
    EMBER,
    /** Frog: jumps into a backflip and lands on its back. */
    FLIP,
    /** Golem: breaks into pieces that fly apart. */
    SHATTER,
    /** Harpy: spirals down with its wings up. */
    SPIRAL,
    /** Wraith: stretches upwards and fades. */
    DISSOLVE;

    public static Demise ofRegion(int region) {
        return values()[Math.floorMod(region, values().length)];
    }
}
