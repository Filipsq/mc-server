package pl.mchosting.server.legendy;

/**
 * What is laid over the painted map of the dungeons, all characters of the font {@code mchosting:legendy_mapa}. Every
 * number here mirrors {@code resourcepack/legendy_gui_maps.py}.
 */
final class MapArt {
    /** The middle of a dungeon in these pictures. */
    private static final int MIDDLE = 22;

    private static final Pictures.Font FONT = new Pictures.Font("legendy_mapa");

    private MapArt() {}

    /** The sheets of the font in their order. */
    enum Sheet implements Pictures.Sheet {
        /** The golden ring round a dungeon and the golden plate with its name; the heights are the rows 1 to 3. */
        RING(MIDDLE - 15, 30, 1, 3),
        CHOSEN(0, 2 * MIDDLE, DungeonMap.DUNGEONS, 3),
        ENTER(61, 54, Button.values().length, 1),
        /** The name of a dungeon on the button. */
        PLACE(75, 40, DungeonMap.DUNGEONS, 1),
        /** In the title bar: one picks the dungeon of a nightmare. */
        NIGHT(98, 73, 1, 1);

        private final Pictures pictures;

        Sheet(int left, int width, int rows, int heights) {
            pictures = FONT.sheet(left, width, rows, heights);
        }

        @Override
        public Pictures pictures() {
            return pictures;
        }
    }

    /** The button of the map; the painted window has a grey one for a region that is locked. */
    enum Button {
        START,
        NIGHTMARE,
        /** The partner has not come so far. */
        PARTNER
    }

    /** Lights up a dungeon on its map. */
    static void choose(SquadArt.Canvas map, int dungeon) {
        int slot = DungeonMap.slotOf(dungeon);
        map.right(16 + slot % 9 * 18 - MIDDLE)
                .lower(slot / 9 - 1)
                .draw(Sheet.RING, 0)
                .draw(Sheet.CHOSEN, dungeon);
    }
}
