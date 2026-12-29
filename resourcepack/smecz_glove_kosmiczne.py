"""Space: a glove cut out of the night sky, a ring with a small planet around it and stars that twinkle (smecz_gloves.py)."""

import math

import gear3d_galaxy  # noqa: F401  the materials cosmos and void
from gear3d_kit import MATERIALS, Piece, turned
from gear3d_parts import hoop
from smecz_gloves import around, dots, mitt, motes

MATERIALS.update({
    "smecz_orbit": (("#1c4cc0", "#2c84f0", "#58c4ff", "#98ecff", "#d8ffff", "#ffffff"), "plain", 0.1, 0.4),
    "smecz_planet": (("#a02c78", "#dc4c98", "#ff84b0", "#ffb4b8", "#ffdcc0", "#ffffff"), "cloth", 0.24, 0.3),
})
BIG = dots(("...w...", "...w...", "..wcw..", "wwcccww", "..wcw..", "...w...", "...w..."), {"w": "#a8e4ff", "c": "#ffffff"})
SMALL = dots((".v.", "vwv", ".v."), {"v": "#c890ff", "w": "#ffffff"})
TINY = dots((".c.", "ccc", ".c."), {"c": "#7cd8ff"})


def draw(own):
    p = Piece(51, "#04020e")
    mitt(p, own, "void", "cosmos", "smecz_orbit")
    lie = turned(16, 0, 14)
    hoop(p, (1, -7.6, 0), 4.0, lie, "smecz_orbit", 0.5, 0.18, light=13)
    for turn, size, mat in ((60, 1.5, "smecz_planet"), (205, 0.9, "smecz_orbit")):
        a = math.radians(turn)
        p.round(mat, (1, -7.6, 0) + lie @ (4.0 * math.sin(a), 0, 4.0 * math.cos(a)), size / 2, size, lie, light=10)
    around(p, own, [motes(20, 22, [BIG, SMALL, TINY], 111 + i, count=7, rise=0) for i in range(3)], wide=5.6, high=6.2, out=0.8, lean=8)
    return p
