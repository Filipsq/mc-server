package pl.mchosting.server.legendy;

/**
 * Blocks of the Colosseum lobby. The builders below each write one part of it into a {@link LobbyCanvas}, in order
 * (ground, hatchery, ring wall, bastions, gate, halls, decoration, quick stands), then {@link LobbyConnect} joins walls,
 * fences and stairs the way the game would. The grid is built once, lazily, and shared by every lobby instance and
 * generation thread: {@link Islands} copies columns out of it. Everything stands on the layout of {@link Colosseum}.
 */
final class Lobby {
    /** Receives the blocks of one column; {@code y} is the world height. */
    interface Column {
        void set(int y, String block);
    }

    /** Radius of the grass island around the walls. */
    static final int ISLAND = 100;

    private static final class Holder {
        static final LobbyCanvas BLOCKS = build();
    }

    /** The finished blocks (built on first use). */
    static LobbyCanvas blocks() {
        return Holder.BLOCKS;
    }

    /** Writes the column at local {@code x, z} of one lobby instance. */
    static void column(int x, int z, Column out) {
        blocks().column(x, z, Colosseum.FLOOR, out);
    }

    static LobbyCanvas build() {
        LobbyCanvas canvas = new LobbyCanvas();
        LobbyGround.build(canvas);
        LobbyHatchery.build(canvas);
        LobbyWall.build(canvas);
        LobbyBastions.build(canvas);
        LobbyHatchery.greatTree(canvas);
        LobbyGate.build(canvas);
        LobbyHalls.build(canvas);
        LobbyDecor.build(canvas);
        LobbyTexture.build(canvas);
        LobbyStands.build(canvas);
        LobbyConnect.build(canvas);
        return canvas;
    }

    private Lobby() {}
}
