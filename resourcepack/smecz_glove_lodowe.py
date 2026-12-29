"""Ice: frosted cloth, crystals on the back of the hand and at the fingers, snow that drifts around it (smecz_gloves.py)."""

import gear3d_glacier  # noqa: F401  the materials frost and ice
from gear3d_kit import MATERIALS, Piece
from gear3d_parts import shard, snowflake
from smecz_gloves import around, dots, mitt, motes

ICE = ("#2f78e4", "#80c4ff", "#e4f8ff", "#ffffff")

MATERIALS.update({
    "smecz_snow": (("#2c5c98", "#4c88c4", "#78b4e4", "#a4d4f6", "#d0ecff", "#ffffff"), "cloth", 0.24, 0.7),
})
FLAKES = [snowflake(7), dots((".a.", "aba", ".a."), {"a": "#bfe8ff", "b": "#ffffff"}), dots((".a.", "aaa", ".a."), {"a": "#7cc4f4"})]


def draw(own):
    p = Piece(45, "#0c2450")
    mitt(p, own, "smecz_snow", "ice", "silver", "frost")
    for at, way, length, width in (((3.5, -7.3, 0.1), (0.75, 1, 0.05), 3.8, 1.5), ((3.4, -8.1, -1.4), (0.9, 0.7, -0.5), 2.8, 1.2),
                                   ((3.4, -8.1, 1.4), (0.9, 0.7, 0.5), 3.0, 1.2), ((1.2, -7.4, 2.3), (0.25, 0.9, 0.8), 2.6, 1.1),
                                   ((1.2, -7.4, -2.3), (0.25, 0.9, -0.8), 2.4, 1.1)):
        if own:  # towards the fingers, which point up for the player
            at, way = (at[0], -15.0 - at[1], at[2]), (way[0], -way[1], way[2])
        shard(p, at, way, length, width, ICE, light=8, core=False)
    around(p, own, [motes(18, 22, FLAKES, 51 + i, count=6, rise=-1 if i % 2 else 1) for i in range(3)], wide=5.4, high=6.6, out=0.9, lean=10)
    return p
