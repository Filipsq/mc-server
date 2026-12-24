"""Boots and gauntlets of a king: beaten gold over purple velvet, crowns for cuffs, the heads of lions with rubies."""

import math

import numpy as np

from gear3d_beasts import ear, orb
from gear3d_form import around, rope, skin, squircle, tube
from gear3d_kit import MATERIALS, Piece, turned, unit
from gear3d_parts import gilded, plume

MATERIALS.update({
    "royalvelvet": (("#1c0838", "#341060", "#541c94", "#7a34c8", "#a868f0", "#e0c0ff"), "cloth", 0.22, 0.4),
    "oldgold": (("#4c2004", "#7c400c", "#ac6814", "#dc9824", "#ffc850", "#fff0b0"), "metal", 0.26, 1.0),
    "face": (("#a85c10", "#d88c1c", "#ffc038", "#ffd860", "#fff098", "#ffffff"), "plain", 0.2, 0.5),
    "pearlwhite": (("#b8a8c8", "#dcd0e4", "#f4ecf8", "#ffffff", "#ffffff", "#ffffff"), "plain", 0.2, 0.3),
})
DARK = "#241004"
MANE = ("#5c1c04", "#a8480c", "#e88c1c")


def lion(seed=701):
    """The head of a golden lion that looks along -z, its zero is the middle of the skull: a mane like flames, ruby eyes, a
    ring in its mouth."""
    p = Piece(seed, DARK)
    rnd = p.rnd
    for n, r, long, z, wide in ((11, 1.0, 2.3, 0.4, 1.5), (9, 0.8, 1.7, -0.1, 1.3)):  # the mane
        for i in range(n):
            q = turned(0, 0, 360 / n * (i + 0.5 * (z < 0.3)))
            p.slice(plume(rnd, long, wide, MANE, "#2c0c02", "#ffd070", slits=0, blunt=1.2, power=1.4), q @ (0, r, z), q @ (0, 1, 0) + (0, 0, 0.28), (0, 0, -1), 0.3, sides="ns")
    orb(p, "face", (0, 0.1, 0), (1.35, 1.3, 1.0), 8, 4, 2.4)
    tube(p, "face", [(0, 0.35, -0.6), (0, 0.05, -1.35), (0, -0.1, -1.8)], [(0.62, 0.5), (0.5, 0.4), (0.42, 0.3)], 6)
    for s in (-1, 1):
        orb(p, "face", (s * 0.42, -0.45, -1.35), (0.5, 0.42, 0.55), 6, 3, 2.2)
        p.box("ruby", (s * 0.66, 0.42, -0.92), (0.55, 0.36, 0.25), (0, s * -18, s * 16), light=14, edge=0)
        p.box("face", (s * 0.62, 0.78, -0.9), (0.95, 0.34, 0.5), (0, s * -18, s * 18), edge=0.6)
        ear(p, "face", "royalvelvet", (s * 1.05, 1.0, 0.1), (s * 0.7, 1, 0), 0.9, 0.85, 0.4, (0, 0, -1), 0.24)
    p.box("leather", (0, 0.12, -1.9), (0.62, 0.4, 0.3), edge=0.4)
    p.box("oldgold", (0, -0.95, -1.0), (0.9, 0.35, 0.9), (10, 0, 0))
    return p


def crown_rim(p, at, r, m, mat="gold", n=8, high=1.5, base=0.8, deep=1.0, stones=("ruby", "azurite"), part=(0, 360), every=1):
    """The rim of a crown around a limb: a band between two cords, with points that carry pearls and stones between them."""
    at = np.array(at, float)
    ring = lambda q, y, k=n * 2: [at + m @ np.array((x, y, z)) for x, _, z in around(0, r * q, 3.4, k, long=deep, part=part)]  # noqa: E731
    closed = part == (0, 360)
    skin(p, mat, [ring(1.0, 0), ring(1.07, base)], closed, span=(0.8, 0.5), sides="ns", thick=0.3)
    rope(p, mat, ring(1.04, 0.05), 0.5, 0.5, m[:, 1], closed, edge=0.8)
    rope(p, mat, ring(1.1, base), 0.4, 0.45, m[:, 1], closed, edge=0.8)
    spots = ring(1.1, base)
    low = ring(1.06, base * 0.5)
    for i, (q, a) in enumerate(zip(spots, low)):
        out = unit((q - at) - m[:, 1] * ((q - at) @ m[:, 1]))
        k = np.stack([np.cross(m[:, 1], -out), m[:, 1], -out], 1)
        if i % 2 == 0:
            p.horn(mat, (q, q + m[:, 1] * high * 0.55 + out * 0.12, q + m[:, 1] * high + out * 0.3), 1.15, 0.5, 2, tip=False, face=out)
            p.box("pearlwhite", q + m[:, 1] * (high + 0.25) + out * 0.32, (0.62,) * 3, k @ turned(45, 0, 45), light=5, edge=0)
        elif i % 2 and i // 2 % every == 0:
            p.gem(a + out * 0.1, 0.95, k, stones[i // 2 % len(stones)], light=10)


def royal_gauntlet():
    """A king's gauntlet: purple velvet between golden bands, a crown for its cuff, the head of a lion on the forearm."""
    p = Piece(703, DARK)
    rnd = p.rnd
    ring = lambda y, r, n=12, long=1.12: around(y, r, 4.2, n, (1.25, 0), 1.0, long)  # noqa: E731
    # the forearm swells from the wrist to the elbow
    skin(p, "royalvelvet", [ring(-8.9, 2.75), ring(-6.9, 3.0), ring(-4.9, 3.3)], span=(0.7, 0.4))
    p.box("black", (1.25, -6.9, 0), (5.0, 3.6, 5.8), sides="")
    for a in (0, 180):  # golden straps down the front and the back
        line = [(1.25 + squircle(a, r + 0.12, 4.2, 1, 1.12)[0], y, squircle(a, r + 0.12, 4.2, 1, 1.12)[1]) for y, r in ((-8.9, 2.75), (-6.9, 3.0), (-4.9, 3.3))]
        rope(p, "gold", line, 1.7, 0.45, (0, 0, -1 if a == 0 else 1), edge=0.9)
        p.gem((1.25, -6.9, (-3.6 if a == 0 else 3.6)), 1.9, (0, a, 0), "ruby", light=12)
    rope(p, "gold", ring(-8.9, 2.95), 0.75, 0.6, (0, 1, 0), True, edge=0.9)
    crown_rim(p, (1.25, -5.0, 0), 3.5, turned(0, 0, 0), n=6, high=1.6, base=1.1, deep=1.1)
    skin(p, "royalvelvet", [ring(-4.2, 3.4), ring(-3.2, 3.6), ring(-2.7, 3.3)], span=(0.85, 0.5))
    # three plates like the crest of a helmet over the elbow
    for z, long, wide, out in ((0, 7.2, 3.0, 0.36), (-1.9, 5.4, 2.0, 0.42), (1.9, 5.4, 2.0, 0.42)):
        p.slice(plume(rnd, long, wide, ("#c88820", "#ffcc48", "#fff0b0"), "#5c2c04", "#ffffff", slits=0, blunt=1.2, power=1.4), (4.4, -6.2, z), (out, 1, z * 0.16), (1, -0.35, z * 0.2), 0.45, lift=8)
    # the hand: plates over the knuckles, rings with stones
    skin(p, "gold", [ring(-11.3, 2.7, 8), ring(-9.1, 2.8, 8)], span=(0.7, 0.45), lids="a", edge=0.9)
    for i, z in enumerate((-2.3, -0.77, 0.77, 2.3)):
        p.box("gold", (3.95, -11.5, z), (1.0, 1.7, 1.3), (0, 0, 6), edge=0.9)
        p.horn("gold", ((3.8, -12.2, z), (3.9, -13.1, z), (3.1, -14.2, z)), 1.1, 0.5, 3)
        p.box(("ruby", "azurite", "ruby", "azurite")[i], (4.5, -11.5, z), (0.4, 0.75, 0.75), (45, 0, 0), light=11, edge=0.3)
    p.box("gold", (0.4, -11.3, -3.3), (1.3, 1.7, 1.0), (14, 0, 0), edge=0.9)
    p.put(lion(), (4.7, -7.4, 0), turned(0, -90, 0), size=1.3)
    return p


def royal_boot():
    """A king's boot: a golden shoe drawn out to a point that turns up, purple velvet between golden bands, a crown around
    the calf, a lion on the shin, a spur with a star at the heel."""
    p = Piece(709, DARK)
    rnd = p.rnd
    ring = lambda y, r, n=12, long=1.12, z=0.0: around(y, r, 4.2, n, (0.6, z), 1.0, long)  # noqa: E731
    # the shoe
    p.box("leather", (0.65, 0.35, -0.8), (5.0, 0.7, 7.6))
    line = [(0.65, 1.95, 3.35), (0.65, 2.1, 1.8), (0.65, 2.0, -0.8), (0.65, 1.7, -3.0), (0.65, 1.4, -4.9), (0.65, 1.7, -6.5), (0.65, 3.0, -7.6), (0.65, 4.3, -7.4)]
    tube(p, lambda r, i: "gold", line, [(2.2, 1.4), (2.75, 1.65), (2.75, 1.55), (2.5, 1.3), (1.75, 0.95), (0.95, 0.6), (0.5, 0.4), (0.12, 0.12)], 10, (0, 1, 0.6), k=2.9, span=(0.6, 0.6), tone=lambda r, i: 0.14 * math.cos(2 * math.pi * (i - 4.5) / 10) + (0.05 if r % 2 else -0.05))
    p.box("black", (0.65, 1.8, -0.6), (4.4, 2.2, 6.6), sides="")
    for z, y, wide in ((-0.9, 3.62, 4.4), (-2.9, 3.08, 4.0), (-4.7, 2.4, 2.9)):  # its plates
        p.box("oldgold", (0.65, y, z), (wide, 0.45, 0.7), (-12, 0, 0), edge=0.9)
    p.gem((0.65, 3.35, -2.0), 1.7, turned(-76, 0, 0), "ruby", light=12)
    # the shaft
    skin(p, "royalvelvet", [ring(3.2, 2.8), ring(5.4, 2.72), ring(8.0, 3.0)], span=(0.72, 0.4))
    p.box("black", (0.6, 5.4, 0), (4.8, 5.0, 5.4), sides="")
    rope(p, "gold", ring(3.7, 2.98), 0.75, 0.6, (0, 1, 0), True, edge=0.9)
    crown_rim(p, (0.6, 7.2, 0), 3.05, turned(0, 0, 0), n=6, high=1.6, base=1.1, deep=1.12)
    skin(p, "royalvelvet", [ring(8.2, 3.0), ring(9.5, 3.25), ring(10.1, 2.9)], span=(0.88, 0.5))
    # the shin: wings of gold behind the lion
    for s in (-1, 1):
        for y, long, out, lift in ((4.6, 4.6, 0.5, 12), (4.4, 3.4, 1.05, 8)):
            p.slice(plume(rnd, long, 1.7, ("#c88820", "#ffcc48", "#fff0b0"), "#5c2c04", "#ffffff", slits=0, blunt=1.2, power=1.4), (0.9 + s * 0.8, y, -3.5), (s * out * 0.8, 1, 0.05), (s * 0.3, -0.05, -1), 0.35, sides="ns", lift=lift)
    p.put(lion(), (0.9, 5.6, -3.7), turned(4, 0, 0), size=1.02)
    # the outer side: a plate with a ruby
    for i in range(6):
        q = turned(0, -90, 0) @ turned(0, 0, 60 * i + 30)
        p.slice(gilded(rnd, 1.9, 1.4), np.array((3.45, 5.6, 0.3)) + q @ (0, 0.6, 0), q @ (0, 1, 0), (1, 0, 0), 0.3, sides="ns")
    p.gem((3.75, 5.6, 0.3), 2.0, (0, -90, 0), "ruby", light=12)
    # the spur
    p.horn(["gold", "gold"], ((0.65, 2.6, 3.0), (0.65, 2.9, 4.4), (0.65, 3.6, 5.2)), 1.1, 0.8, 3, tip=False)
    for i in range(3):
        p.box("gold", (0.65, 4.0, 5.7), (0.4, 3.0, 0.8), (60 * i, 0, 0), edge=0.9)
    p.box("ruby", (0.65, 4.0, 5.7), (0.7, 0.8, 0.8), (45, 0, 0), light=12, edge=0.3)
    return p


PIECES = {"rekawice_zlote": (royal_gauntlet, "arm"), "buty_zlote": (royal_boot, "leg")}
