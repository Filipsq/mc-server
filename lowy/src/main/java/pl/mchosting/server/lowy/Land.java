package pl.mchosting.server.lowy;

/** The landscape of one zone of the tunnel: its ground, its walls and sky, and everything that stands in it. */
interface Land {

    /** Height of the ground over the floor of the tunnel at this place of the zone (see {@link LandCanvas}). */
    int height(int x, int z);

    /** Draws the whole zone. */
    void draw(LandCanvas canvas);

    /** Minecraft's biome of the zone: it colours grass, leaves, water, sky and fog. */
    String biome();
}
