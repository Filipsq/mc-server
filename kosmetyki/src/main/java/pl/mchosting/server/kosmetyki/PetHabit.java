package pl.mchosting.server.kosmetyki;

/**
 * The way a pet of the shop moves ({@link PetMotion} does it). Angles are in radians, times in ticks.
 *
 * @param legs of a pet that walks, else null
 * @param wings null for a pet without them
 * @param wag how long its tail goes to one side and back
 * @param sway how far
 * @param round how long the things that circle it take for one way around
 */
record PetHabit(Legs legs, Wings wings, int wag, float sway, int round) {

    /** How a pet gets ahead. */
    enum Step {
        /** Four legs, the ones across go together; or two, one after the other. */
        WALK,
        /** Off the ground with all legs at once. */
        HOP
    }

    /**
     * @param reach how far a leg swings to the front and to the back
     * @param spring how high the whole pet goes with every step, in blocks
     * @param sits whether it sits down when its player stands still
     */
    record Legs(Step step, float reach, double spring, boolean sits) {}

    /**
     * @param beat how long one beat takes
     * @param flap how far they go up and down from where they are spread
     * @param spread how far they are raised in the middle of a beat
     * @param still whether they rest until the pet runs
     */
    record Wings(int beat, float flap, float spread, boolean still) {}

    /** The habit of a pet that has 3D parts. */
    static PetHabit of(Cosmetic pet) {
        return switch (pet) {
            case PET_KOTEK -> walks(.85f, .03, true, 56, .3f, 120);
            case PET_LISEK -> walks(.9f, .035, true, 48, .28f, 150);
            case PET_WILCZEK -> walks(.85f, .035, true, 24, .4f, 120);
            case PET_PANDA -> walks(.6f, .03, true, 30, .25f, 120);
            case PET_AKSOLOTL -> walks(.6f, .01, false, 36, .45f, 140);
            case PET_PANCERNIK -> walks(.7f, .015, false, 40, .2f, 160);
            case PET_DINOZAUR -> walks(.75f, .04, false, 44, .3f, 120);
            case PET_KURCZAK ->
                new PetHabit(new Legs(Step.WALK, .8f, .025, false), new Wings(8, .45f, .3f, true), 40, .12f, 120);
            case PET_KROLIK -> new PetHabit(new Legs(Step.HOP, .9f, .26, false), null, 24, .2f, 150);
            case PET_ZABKA -> new PetHabit(new Legs(Step.HOP, 1.1f, .34, false), null, 40, .1f, 120);
            case LATAJACY_NIETOPERZ -> flies(10, .6f, .1f, 40, .2f, 120);
            case LATAJACY_PSZCZOLKA -> flies(4, .4f, .25f, 40, .2f, 120);
            case LATAJACY_PAPUGA -> flies(12, .6f, .15f, 48, .12f, 120);
            case LATAJACY_ALLAY -> flies(12, .35f, .15f, 60, .12f, 180);
            case LATAJACY_AKWARIUM -> flies(12, .5f, .1f, 40, 0, 90);
            case LATAJACY_GHAST -> flies(40, 0, 0, 60, .1f, 160);
            case LATAJACY_SMOK -> flies(28, .5f, .12f, 70, .2f, 200);
            case LATAJACY_LODOWY_SMOK -> flies(30, .42f, .1f, 80, .2f, 200);
            case LATAJACY_FENIKS -> flies(24, .5f, .15f, 60, .15f, 160);
            case LATAJACY_WIELORYB -> flies(72, .22f, 0, 72, .22f, 400);
            default -> flies(20, .4f, .1f, 60, .15f, 200);
        };
    }

    private static PetHabit walks(float reach, double spring, boolean sits, int wag, float sway, int round) {
        return new PetHabit(new Legs(Step.WALK, reach, spring, sits), null, wag, sway, round);
    }

    private static PetHabit flies(int beat, float flap, float spread, int wag, float sway, int round) {
        return new PetHabit(null, new Wings(beat, flap, spread, false), wag, sway, round);
    }
}
