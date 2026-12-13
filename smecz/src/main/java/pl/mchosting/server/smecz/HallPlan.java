package pl.mchosting.server.smecz;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;

/** The shared architecture of the lobby and match halls. Coordinates start at the centre of each hall. */
final class HallPlan {
    private final List<CourtPlan.Placement> plan = new ArrayList<>();
    private final int halfWidth;
    private final int halfLength;

    HallPlan(int halfWidth, int halfLength, BiFunction<Integer, Integer, String> floor) {
        this.halfWidth = halfWidth;
        this.halfLength = halfLength;
        shell(floor);
    }

    List<CourtPlan.Placement> blocks() {
        return plan;
    }

    void put(int x, int y, int z, String material) {
        plan.add(new CourtPlan.Placement(x, y, z, material));
    }

    /** The caller supplies the dimensions, so painted lines match the actual rules of play. */
    record Surface(int halfWidth, int halfLength, int attack, int surroundX, int surroundZ) {
        String floor(int dx, int dz) {
            if (dx <= halfWidth && dz <= halfLength) {
                if (dx == halfWidth || dz == halfLength || dz == attack || dz == 0) {
                    return "WHITE_CONCRETE";
                }
                return dz < attack ? "ORANGE_CONCRETE" : "ORANGE_TERRACOTTA";
            }
            if (dx == surroundX || dz == surroundZ) {
                return (dx + dz) % 4 == 0 ? "SEA_LANTERN" : "LIGHT_BLUE_CONCRETE";
            }
            return "CYAN_CONCRETE";
        }
    }

    static int roof(int x) {
        return 27 - Math.max(0, Math.abs(x) - 8) / 3;
    }

    private void shell(BiFunction<Integer, Integer, String> floor) {
        for (int x = -halfWidth; x <= halfWidth; x++) {
            int height = roof(x);
            int side = Math.abs(x);
            for (int z = -halfLength; z <= halfLength; z++) {
                put(x, -1, z, floor.apply(x, z));
                boolean rib = z % 8 == 0;
                boolean skylight = side < 7 || side > 14 && side < 20;
                put(x, height, z, rib ? "POLISHED_DEEPSLATE" : skylight ? "LIGHT_BLUE_STAINED_GLASS" : "GRAY_CONCRETE");
                boolean end = Math.abs(z) == halfLength;
                if (rib && side < halfWidth && !end) {
                    put(x, height - 1, z, side % 8 < 4 ? "SEA_LANTERN" : "IRON_BLOCK");
                    if (side % 6 == 0) {
                        put(x, height - 2, z, "POLISHED_BLACKSTONE");
                    }
                }
                if (side == halfWidth || end) {
                    int along = end ? x : z;
                    for (int y = 0; y < height; y++) {
                        String block = "GRAY_CONCRETE";
                        if (along % 8 == 0) {
                            block = y % 6 == 2 ? "SEA_LANTERN" : "SMOOTH_QUARTZ";
                        } else if (y == 0 || y == 7 || y == 16) {
                            block = y == 7 ? "OCHRE_FROGLIGHT" : "SMOOTH_QUARTZ";
                        } else if (y >= 9 && y <= 14) {
                            block = "LIGHT_BLUE_STAINED_GLASS";
                        } else if (y < 6 && y > 0) {
                            block = along < 0 ? "BLUE_CONCRETE" : "ORANGE_CONCRETE";
                        }
                        put(x, y, z, block);
                    }
                }
            }
        }
    }

    void stands(int side, int startX, int courtZ, int rows) {
        String team = side < 0 ? "LIGHT_BLUE_CONCRETE" : "ORANGE_CONCRETE";
        String seat = side < 0 ? "BLUE_CONCRETE" : "RED_CONCRETE";
        for (int row = 0; row < rows; row++) {
            int x = side * (startX + 2 * row);
            for (int z = courtZ - 23; z <= courtZ + 23; z++) {
                int lane = Math.abs(z - courtZ) % 12;
                boolean aisle = lane <= 1 || lane == 11;
                for (int y = 0; y <= row; y++) {
                    put(x, y, z, aisle && y == row && row % 3 == 0 ? "SEA_LANTERN" : "SMOOTH_QUARTZ");
                    put(x + side, y, z, "POLISHED_ANDESITE");
                }
                if (!aisle) {
                    put(x + side, row + 1, z, (lane + row) % 6 < 3 ? team : seat);
                }
            }
        }
        for (int z = courtZ - 18; z <= courtZ + 18; z += 12) {
            for (int i = -2; i <= 2; i++) {
                for (int y = 11 + Math.abs(i); y <= 18; y++) {
                    put(side * (halfWidth - 1), y, z + i, y == 14 + Math.abs(i) ? "WHITE_CONCRETE" : team);
                }
            }
        }
    }

    /** Rotate the lettering at the far end so both teams can read it. */
    void scoreboard(int end) {
        String[] letters = {
            "111100111001111", "101111111101101", "111100110100111", "111100100100111", "111001010100111"
        };
        for (int x = -13; x <= 13; x++) {
            for (int y = 5; y <= 15; y++) {
                String block = "BLACK_CONCRETE";
                if (Math.abs(x) == 13 || y == 5 || y == 15) {
                    block = x < 0 ? "LIGHT_BLUE_CONCRETE" : "ORANGE_CONCRETE";
                }
                put(x, y, end * (halfLength - 2), block);
            }
        }
        for (int i = 0; i < letters.length; i++) {
            for (int pixel = 0; pixel < 15; pixel++) {
                if (letters[i].charAt(pixel) == '1') {
                    put(-end * (i * 5 - 11 + pixel % 3), 12 - pixel / 3, end * (halfLength - 3), "SEA_LANTERN");
                }
            }
        }
    }
}
