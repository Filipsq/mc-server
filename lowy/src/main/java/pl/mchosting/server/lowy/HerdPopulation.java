package pl.mchosting.server.lowy;

/** Keep both viewpoints populated during the flight and catch animation. */
final class HerdPopulation {
    private HerdPopulation() {}

    static void include(int[] targets, int last, double origin, double camera, int extra) {
        int start = Layout.zoneAt(0, origin).orElse(Zone.LAKA).ordinal();
        int view = Layout.zoneAt(0, camera).map(Zone::ordinal).orElse(start);
        for (int i = 0; i <= last; i++) {
            boolean near = Math.abs(i - start) <= 1 || Math.abs(i - view) <= 1;
            targets[i] = Math.max(targets[i], near ? Herd.PER_ZONE + extra : 5);
        }
    }
}
