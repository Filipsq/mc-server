package pl.mchosting.server.lowy;

/** Timing and colours of the wave that rebuilds an upgraded pen, counted in frames of two ticks. */
final class PenWave {
    /** Frames a block spends turning before the new one stands. */
    static final int FLIP_FRAMES = 5;

    private PenWave() {}

    /** The frame a block starts turning: the wave walks a row per frame and leans back with height. */
    static int start(int rowsFromGate, int height) {
        return Math.abs(rowsFromGate) + Math.max(0, height) / 3;
    }

    /** The frame the block from {@link #start} is finished. */
    static int end(int start) {
        return start + FLIP_FRAMES;
    }

    /** A fully saturated rainbow colour as 0xRRGGBB, for {@code position} from 0 to 1 across the row. */
    static int rainbow(double position) {
        double hue = (position - Math.floor(position)) * 6;
        int rising = (int) Math.round(255 * (hue - Math.floor(hue)));
        int falling = 255 - rising;
        return switch ((int) hue) {
            case 0 -> rgb(255, rising, 0);
            case 1 -> rgb(falling, 255, 0);
            case 2 -> rgb(0, 255, rising);
            case 3 -> rgb(0, falling, 255);
            case 4 -> rgb(rising, 0, 255);
            default -> rgb(255, 0, falling);
        };
    }

    private static int rgb(int red, int green, int blue) {
        return red << 16 | green << 8 | blue;
    }
}
