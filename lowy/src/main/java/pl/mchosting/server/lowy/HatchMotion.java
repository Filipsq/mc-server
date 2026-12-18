package pl.mchosting.server.lowy;

/** Time is relative to the already scheduled reveal. One game tick is 50 ms. */
record HatchMotion(float scale, float tilt, float spin, float separation, float rise) {
    static final int OPEN = 9;

    static HatchMotion frame(int age, int end) {
        int delta = age - end;
        double phase = Math.clamp((double) age / end, 0, 1);
        double wave = Math.sin(phase * phase * 24 + phase * 6);
        double launch = Math.min(1, age / 7.0);
        double close = Math.clamp((delta + 6) / 6.0, 0, 1);
        double split = Math.clamp(delta / (double) OPEN, 0, 1);
        double swell = 1 + .09 * wave + .24 * Math.sin(close * Math.PI);
        return new HatchMotion(
                (float) (launch * swell * (1 - split * split)),
                (float) ((.08 + phase * .18) * wave * (1 - close)),
                (float) (2 * Math.PI * phase * (2 - phase)),
                (float) (2 * split - split * split),
                (float) (.65 * split - 1.6 * split * split));
    }
}
