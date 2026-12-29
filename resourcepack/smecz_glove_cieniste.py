"""Shadow: black cloth with claws, a violet rune on its back and dark smoke that rises from it (smecz_gloves.py)."""

from gear3d_kit import MATERIALS, Piece
from gear3d_parts import glow_lines
from smecz_gloves import around, mitt, tongues

SMOKE = ("#1c0a34", "#3c1470", "#6c24c4", "#a452ff", "#ecc8ff")
RUNE = ("#5a1cb0", "#9c4cff", "#d8a4ff", "#ffffff")

MATERIALS.update({
    "smecz_night": (("#07050c", "#100c1a", "#1b152a", "#2a2140", "#3d315c", "#5c4c84"), "cloth", 0.26, 0.7),
    "smecz_dusk": (("#160830", "#28104e", "#40187c", "#5e28ae", "#8646de", "#c89cff"), "lacquer", 0.22, 0.8),
    "smecz_claw": (("#1c0a34", "#38146a", "#6428b0", "#9850ec", "#c890ff", "#f4e0ff"), "enamel", 0.2, 0.6),
})


def draw(own):
    p = Piece(43, "#05020c")
    mitt(p, own, "smecz_night", "smecz_dusk", "smecz_claw")
    for z, y in ((-1.75, -11.9), (-0.58, -12.3), (0.58, -12.2), (1.75, -11.6)):
        p.horn("smecz_claw", ((1.0, y + 0.2, z), (0.9, y - 0.7, z), (0.2, y - 1.4, z)), 0.8, 0.2, 2, flat=0.8, light=6)
    # the rune: a ring with a cross
    ring = [(5, 0), (9, 0), (13, 4), (13, 9), (9, 13), (4, 13), (0, 9), (0, 4), (4, 0), (5, 0)]
    p.picture(glow_lines(14, 14, [ring, [(6, 1), (6, 12)], [(1, 6), (12, 6)]], RUNE), (3.82, -8.0, 0), (2.7, 2.7, 0.0), (0, 90, 0), light=15)
    around(p, own, [tongues(18, 22, SMOKE, 31 + i, high=1.05, thin=1.15) for i in range(3)], high=5.8, light=11)
    return p
