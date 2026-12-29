package pl.mchosting.server.kosmetyki;

/**
 * How the players' games hold the trunk and the arms of a player at one moment, the angles being those of the game's own
 * figure in radians: x forwards (minus is up in front), y around the body, z to the side. Plain maths, taken from the way
 * the game moves its figures: something that hangs on an arm goes exactly where the arm goes.
 *
 * @param twist how far the trunk turns with a swing
 */
record Posture(float twist, Arm right, Arm left) {

    record Arm(float x, float y, float z) {}

    /** What a hand does with what is in it. */
    enum Grip {
        EMPTY,
        HOLDS,
        /** Draws a bow, or aims with a loaded crossbow: both arms are up in front of the eyes. */
        DRAWS,
        AIMS,
        /** Holds a trident over the head, ready to throw it. */
        THROWS,
        LOOKS_THROUGH;

        private boolean aims() {
            return this != EMPTY && this != HOLDS;
        }

        private boolean both() {
            return this == DRAWS || this == AIMS;
        }
    }

    /**
     * What a player does.
     *
     * @param raised whether a hand is up for something else than the {@link Grip}s say, like a shield
     * @param headYaw how far the head is turned from the body to the right, and {@code headPitch} down, degrees
     */
    record Doing(
            boolean sneaking, boolean seated, Grip right, Grip left, boolean raised, double headYaw, double headPitch) {

        /** Whether the arms are held up for something, so that nothing can be held at them like at arms that hang. */
        boolean busy() {
            return raised || right.aims() || left.aims();
        }

        /** The same player with arms that hang, whatever is in their hands. */
        Doing hanging() {
            return new Doing(sneaking, seated, Grip.EMPTY, Grip.EMPTY, false, headYaw, headPitch);
        }
    }

    /** Somebody who stands with nothing in their hands. */
    static final Posture REST = new Posture(0, new Arm(0, 0, 0.05f), new Arm(0, 0, -0.05f));

    /** The arms never hang quite straight: they breathe in and out around this far from the body. */
    private static final float OUT = 0.05f;

    private static final float UP = (float) Math.PI / 2;
    private static final float SEATED = (float) Math.PI / 5;
    private static final float HOLDING = (float) Math.PI / 10;
    private static final float SNEAKING = 0.4f;

    /** @param over how much of the swing is over, 0 to 1 (see {@link Swing#over}) */
    static Posture of(Doing doing, Steps.Stride stride, Swing swing, float over) {
        float headYaw = (float) Math.toRadians(doing.headYaw());
        float headPitch = (float) Math.toRadians(doing.headPitch());
        float right = -cos(stride.phase()) * stride.wide() - (doing.seated() ? SEATED : 0);
        float left = cos(stride.phase()) * stride.wide() - (doing.seated() ? SEATED : 0);
        float rightYaw = 0;
        float leftYaw = 0;
        if (doing.right().both() || doing.left().both()) {
            boolean byRight = doing.right().both();
            int side = byRight ? 1 : -1;
            boolean draws = (byRight ? doing.right() : doing.left()) == Grip.DRAWS;
            float holding = -UP + headPitch + (draws ? 0 : 0.1f);
            float other = draws ? holding : -1.5f + headPitch;
            float holdingYaw = headYaw - side * (draws ? 0.1f : 0.3f);
            float otherYaw = headYaw + side * (draws ? 0.5f : 0.6f);
            right = byRight ? holding : other;
            left = byRight ? other : holding;
            rightYaw = byRight ? holdingYaw : otherYaw;
            leftYaw = byRight ? otherYaw : holdingYaw;
        } else {
            right = held(doing.right(), right, headPitch, doing.sneaking());
            left = held(doing.left(), left, headPitch, doing.sneaking());
            rightYaw = doing.right() == Grip.LOOKS_THROUGH ? headYaw - (float) Math.PI / 12 : 0;
            leftYaw = doing.left() == Grip.LOOKS_THROUGH ? headYaw + (float) Math.PI / 12 : 0;
        }
        float rightOut = OUT;
        float leftOut = -OUT;
        float twist = 0;
        if (over > 0) {
            twist = sin((float) Math.sqrt(over) * 2 * (float) Math.PI) * 0.2f * (swing.right() ? 1 : -1);
            rightYaw += twist;
            leftYaw += twist;
            left += twist;
            if (swing.strikes()) {
                float rest = 1 - over;
                float down = sin((1 - rest * rest * rest * rest) * (float) Math.PI) * 1.2f
                        - sin(over * (float) Math.PI) * (headPitch - 0.7f) * 0.75f;
                float across = sin(over * (float) Math.PI) * -0.4f;
                if (swing.right()) {
                    right -= down;
                    rightYaw += twist * 2;
                    rightOut += across;
                } else {
                    left -= down;
                    leftYaw += twist * 2;
                    leftOut += across;
                }
            }
        }
        float bent = doing.sneaking() ? SNEAKING : 0;
        return new Posture(twist, new Arm(right + bent, rightYaw, rightOut), new Arm(left + bent, leftYaw, leftOut));
    }

    private static float held(Grip grip, float swinging, float headPitch, boolean sneaking) {
        return switch (grip) {
            case HOLDS -> swinging * 0.5f - HOLDING;
            case THROWS -> swinging * 0.5f - (float) Math.PI;
            case LOOKS_THROUGH ->
                Math.clamp(headPitch - 1.9198622f - (sneaking ? (float) Math.PI / 12 : 0), -2.4f, 3.3f);
            default -> swinging;
        };
    }

    /** The same arms when the body has just bent for a sneak, or stood up again. */
    Posture bent(boolean sneaking) {
        float by = sneaking ? SNEAKING : -SNEAKING;
        return new Posture(twist, new Arm(right.x + by, right.y, right.z), new Arm(left.x + by, left.y, left.z));
    }

    /** @param side 1 for the right arm, -1 for the left one */
    Arm arm(int side) {
        return side > 0 ? right : left;
    }

    private static float sin(float angle) {
        return (float) Math.sin(angle);
    }

    private static float cos(float angle) {
        return (float) Math.cos(angle);
    }
}
