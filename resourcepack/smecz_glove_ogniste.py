"""Fire: dark leather with glowing cracks, tongues of flame that grow out of the glove (smecz_gloves.py)."""

from gear3d_kit import MATERIALS, Piece
from gear3d_parts import cracks
from smecz_gloves import around, mitt, tongues

FIRE = ("#c81e06", "#ff5a0c", "#ff9a1a", "#ffd23c", "#fff6b8")

MATERIALS.update({
    "smecz_ash": (("#1a0806", "#30100a", "#4a1a0e", "#6c2814", "#8e3c1e", "#b45a30"), "cloth", 0.26, 0.6),
    "smecz_lava": (("#7c1404", "#c02c08", "#ee5410", "#ff8a20", "#ffc04a", "#fff0a8"), "lacquer", 0.2, 0.8),
})


def draw(own):
    p = Piece(41, "#1a0402")
    mitt(p, own, "smecz_ash", "smecz_lava", "gold")
    cracks(p, (1, -8.4, 2.38), (4.0, 3.0), (0, 180, 0), 5)
    cracks(p, (-1.33, -8.4, 0), (4.0, 3.0), (0, 90, 0), 9)
    around(p, own, [tongues(18, 20, FIRE, 11 + i) for i in range(3)])
    return p
