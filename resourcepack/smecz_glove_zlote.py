"""Gold: a gilded glove with a star and small wings at the wrist, glints that flash around it (smecz_gloves.py)."""

from gear3d_kit import MATERIALS, Piece
from gear3d_parts import gilded, star
from smecz_gloves import around, dots, emblem, mitt, motes

MATERIALS.update({
    "smecz_silk": (("#8c7c64", "#b8a88c", "#dccfb4", "#f2e8d2", "#fdf8ea", "#ffffff"), "cloth", 0.22, 0.6),
})
KEY = {"y": "#ffd23c", "w": "#ffffff", "l": "#fff0a0"}
GLINTS = [dots(("...y...", "...l...", "..lwl..", "ylwwwly", "..lwl..", "...l...", "...y..."), KEY), dots((".y.", "ywy", ".y."), KEY), dots((".l.", "lwl", ".l."), KEY)]


def draw(own):
    p = Piece(53, "#3a1c02")
    mitt(p, own, "smecz_silk", "gold", "silver", "gold")
    emblem(p, star(13), 2.7, (4.0, -8.0, 0), light=9, thick=0.6)
    for z in (-1, 1):  # wings that spread from the strap
        for i, (up, long) in enumerate(((1.0, 3.2), (0.55, 3.6), (0.15, 3.0))):
            way = (0.75, up * (-0.35 if own else 1), z * (0.35 + 0.25 * i))
            p.slice(gilded(p.rnd, long, 1.2), (2.9, -6.2 - 0.35 * i, z * 2.4), way, (0, 0, 1), 0.3, light=4)
    around(p, own, [motes(20, 22, GLINTS, 131 + i, count=6, rise=0) for i in range(3)], wide=5.4, high=6.2, out=0.8, lean=8)
    return p
