"""Flowers: a pink glove with blossoms on its back, leaves around the wrist and petals in the wind (smecz_gloves.py)."""

import gear3d_capes  # noqa: F401  the material fir
from gear3d_kit import MATERIALS, Piece
from gear3d_parts import flower
from smecz_gloves import around, dots, mitt, motes

PINK, WHITE = ("#ff5c9c", "#ff9cc4", "#ffe0ee"), ("#ffc0d8", "#fff0f6", "#ffffff")

MATERIALS.update({
    "smecz_rose": (("#7c2048", "#ac3468", "#d85490", "#f080b0", "#ffacd0", "#ffe4f0"), "cloth", 0.24, 0.6),
    "smecz_blush": (("#b03c74", "#dc64a0", "#f890c0", "#ffb4d4", "#ffd8e8", "#ffffff"), "enamel", 0.2, 0.7),
})
KEY = {"p": "#ff84b8", "l": "#ffd0e4", "d": "#e04c8c", "g": "#58c864"}
PETALS = [dots((".pl.", "pplp", "dpp.", ".d.."), KEY), dots(("lp.", "ppd", ".d."), KEY), dots(("pp.", "dpl"), KEY), dots((".g", "gg"), KEY)]


def draw(own):
    p = Piece(49, "#40082c")
    mitt(p, own, "smecz_rose", "smecz_blush", "fir", "fir")
    flower(p, (3.75, -8.0, -0.1), 3.3, (1, 0.05, 0), WHITE, petals=6, cup=16, light=6)
    flower(p, (3.5, -6.5, 1.7), 2.1, (1, 0.35, 0.6), PINK, spin=20, light=6)
    flower(p, (3.5, -9.4, 1.9), 1.7, (1, -0.4, 0.7), PINK, spin=50, light=6)
    flower(p, (3.3, -6.5, -1.9), 1.7, (1, 0.3, -0.7), PINK, spin=10, light=6)
    for z, turn in ((2.55, 18), (-2.55, -18)):  # leaves at the strap
        for x, tilt in ((-0.2, 28), (1.4, -14), (2.8, -40)):
            p.box("fir", (x, -5.5, z), (0.9, 1.7, 0.3), (turn * 1.2, 0, tilt), rim=("smecz_blush", "", 1))
    around(p, own, [motes(18, 22, PETALS, 91 + i, count=7, rise=-1 if i % 2 else 1) for i in range(3)], wide=5.4, high=6.6, out=1.0, lean=12, light=12)
    return p
