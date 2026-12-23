package pl.mchosting.server.hub;

/**
 * The axes of one building: u goes to the right of a visitor in front of it, h up from its floor and
 * d into it. The visitor stands at negative d and looks to {@code into}.
 */
record Frame(BlockMap map, int x0, int h0, int z0, Side into) {

    double exactX(double u, double d) {
        return x0 - into.dz * u + into.dx * d;
    }

    double exactZ(double u, double d) {
        return z0 + into.dx * u + into.dz * d;
    }

    int x(int u, int d) {
        return x0 - into.dz * u + into.dx * d;
    }

    int z(int u, int d) {
        return z0 + into.dx * u + into.dz * d;
    }

    Vec at(double u, double h, double d) {
        return new Vec(exactX(u, d), h0 + h, exactZ(u, d));
    }

    void set(int u, int h, int d, String block) {
        map.set(x(u, d), h0 + h, z(u, d), block);
    }

    String get(int u, int h, int d) {
        return map.get(x(u, d), h0 + h, z(u, d));
    }

    void box(int u0, int h0, int d0, int u1, int h1, int d1, String block) {
        for (int u = Math.min(u0, u1); u <= Math.max(u0, u1); u++) {
            for (int h = Math.min(h0, h1); h <= Math.max(h0, h1); h++) {
                for (int d = Math.min(d0, d1); d <= Math.max(d0, d1); d++) {
                    set(u, h, d, block);
                }
            }
        }
    }

    /** The same axes with the middle moved. */
    Frame moved(int u, int h, int d) {
        return new Frame(map, x(u, d), h0 + h, z(u, d), into);
    }

    Side back() {
        return into;
    }

    Side front() {
        return into.opposite();
    }

    Side right() {
        return into.turned(1);
    }

    Side left() {
        return into.turned(3);
    }

    /** The world axis u runs along. */
    String axisU() {
        return into.dx == 0 ? "x" : "z";
    }

    /** The world axis d runs along. */
    String axisD() {
        return into.dx == 0 ? "z" : "x";
    }
}
