"""Storm: a dark blue glove with a golden bolt, lightning that jumps from its coils (smecz_gloves.py)."""

from gear3d_kit import MATERIALS, Piece
from smecz_gloves import around, bolts, dots, emblem, mitt

SPARK = ("#1c6cff", "#7cd4ff", "#ffffff")
BOLT = dots((
    "....yyyyy.",
    "...yyyyo..",
    "..yyyyo...",
    ".yyyyo....",
    "yyyyyyyyy.",
    "ooowyyyo..",
    "...wyyo...",
    "..wyyo....",
    "..wyo.....",
    ".wyo......",
    ".yo.......",
    "yo........",
), {"y": "#ffd83c", "o": "#e08a10", "w": "#fff8c0"})

MATERIALS.update({
    "smecz_cloud": (("#060c24", "#0c1a40", "#142c64", "#1f448c", "#3464b4", "#6c9ce0"), "cloth", 0.26, 0.7),
    "smecz_volt": (("#0c2c80", "#1448c0", "#2470f0", "#4ca0ff", "#94d0ff", "#f0fcff"), "lacquer", 0.22, 0.9),
})


def draw(own):
    p = Piece(47, "#030818")
    mitt(p, own, "smecz_cloud", "smecz_volt", "gold")
    for z in (-1, 1):  # the coils the lightning jumps from
        p.round("silver", (1, -7.6, z * 2.75), 1.0, 0.5, (90, 0, 0))
        p.round("gold", (1, -7.6, z * 3.05), 0.6, 0.5, (90, 0, 0), light=6)
    emblem(p, BOLT, 2.6, (4.0, -8.0, 0), light=12)
    around(p, own, [bolts(18, 22, SPARK, 71 + i) for i in range(3)], wide=5.0, high=6.2, out=0.6, lean=14)
    return p
