"""What the treasurer of a dungeon hall loses on his run (Fiq 2026-12-24: "co każde 5 sekund upuszcza część kasy"): a full
leather bag, tied with a golden cord, that has burst open at the top, with crystals and a few coins looking out. Sculpted
with the tools of the armour sets (legendy_armor_kit.py); one pixel is a sixteenth of a block, 0,0,0 is the floor under it.
Loot.java throws it and lets it float.

Built together with the armour (legendy_armor.py):

    cd resourcepack && python3 -c "import generator, legendy_armor; legendy_armor.build(generator)"
"""

import math

import numpy as np

import legendy_armor as armor
import legendy_armor_kit as kit
from legendy_armor_kit import Piece

kit.STILL.update({
    "sack": (kit._weave("a8703c", "7a4a24", "d09a5c", 5), .30),
    "sack_d": (kit._weave("7c4e28", "553216", "a87440", 5), .30),
    # the colour of the crystals players count (◆), and their tips
    "gem": (kit._forged("a452ff", "7a2ce4", "d8a6ff"), .10), "gem_l": (kit._forged("cc92ff", "a862ff", "fbeeff"), .06),
})
kit.SOFT.update(("sack", "sack_d"))

# The bag from the ground to the cord: how far its cloth is from the middle, and how high.
BELLY = ((3.9, .3), (6.1, 1.7), (6.4, 4.3), (5.2, 6.9), (2.9, 8.9))


def cloth(p, mat, i, low, high, thick=1.3, wide=1.):
    """One of eight strips around the middle, between two (radius, height)."""
    (r0, y0), (r1, y1) = low, high
    turn = kit._axis("y", 45 * i)
    lean = kit._axis("x", math.degrees(math.atan2(r0 - r1, y1 - y0)))
    size = 2 * max(r0, r1) * math.tan(math.pi / 8) * wide, math.hypot(r1 - r0, y1 - y0) + .5, thick
    return p.box(mat, tuple(turn @ (0, (y0 + y1) / 2, -(r0 + r1) / 2 + thick / 2)), size, turn @ lean, soft=True)


def coin(p, at, r, turn):
    m = kit.turned(*turn)
    p.round("brass", at, r, .8, m)
    return p.box("brass", tuple(np.array(at, float) + m @ (0, .35, 0)), (r * .7, .5, r * .7), m @ kit._axis("y", 45))


def crystal(p, at, way, long, wide, roll=0):
    return p.shard("gem", at, way, long, wide, tip="gem_l", roll=roll)


def mieszek():
    p = Piece()
    p.round("sack_d", (0, .5, 0), 4.2, 1)
    for low, high in zip(BELLY, BELLY[1:]):
        for i in range(8):
            cloth(p, "sack", i, low, high)
    # a patch and its stitches on one side, folds that run down from the cord
    p.box("sack_d", (-5.9, 3.6, -2.6), (3, 3, .9), kit._axis("y", 67), soft=True)
    for i in range(8):
        cloth(p, "sack_d", i + .5, (5.4, 6.4), (3, 8.9), 1.2, .32)
    # the cord, its knot and two ends with a coin on each
    p.round("brass", (0, 9.2, 0), 3.5, 1.1)
    p.box("brass", (0, 9.2, -3.7), (1.9, 1.9, 1.2), (0, 0, 45))
    for s in (-1, 1):
        p.box("brass", (1.2 * s, 7.3, -4.9), (.6, 3.4, .6), (-28, 0, 14 * s))
        coin(p, (1.8 * s, 5.2, -6.5), 1.25, (80, 0, 8 * s))
    # the mouth: cloth that folds out over the cord, every other strip a bit higher
    for i in range(8):
        up = .5 * (i % 2)
        cloth(p, "sack", i, (2.7, 9.6), (4.7 + up / 2, 11.6 + up), .8, .98)
    # crystals and coins look out of it
    p.round("sack_d", (0, 10, 0), 2.6, .8)
    crystal(p, (0, 9.8, .3), (.1, 1, -.05), 7, 2.7)
    crystal(p, (-1.5, 9.8, .9), (-.5, 1, .25), 5, 2, 30)
    crystal(p, (1.6, 9.8, .8), (.55, 1, .3), 4.7, 1.8, 50)
    crystal(p, (.3, 9.8, -1.4), (.15, 1, -.6), 4.2, 1.6, 15)
    coin(p, (2.5, 12, -1.9), 1.6, (50, -40, 0))
    coin(p, (-2.4, 11.9, -1.9), 1.5, (54, 38, 0))
    return p


FOLDER = "item/legendy/lup/"


def build(g):
    """The model and item legendy/lup/mieszek. Returns the names of the glowing pictures it uses."""
    piece = mieszek()
    quads, picture = kit.bake(piece, wide=128)
    ref = FOLDER + "mieszek"
    g.save(picture, "textures", *(ref + ".png").split("/"))
    g.write_json(armor.model("mieszek", piece, quads, "mchosting:" + ref, at=(np.zeros(3), 1)),
                 "models", *(ref + ".json").split("/"), compact=True)
    g.write_json({"model": armor.plain(ref)}, "items", *(ref[5:] + ".json").split("/"))
    return {q[3] for q in quads if q[3]}
