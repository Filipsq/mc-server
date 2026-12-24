"""The set of the phoenix: red lacquer, gold and black stone under feathers of fire."""

import math

import numpy as np
from PIL import Image

from gear3d_kit import MATERIALS, Piece, ramp, rgb, turned, unit
from gear3d_parts import CAPE_JOINTS, cracks, drape, ember_frames, fan, gilded, plume

MATERIALS.update({
    "crimson": (("#3a0412", "#650917", "#93111b", "#c0221e", "#e3432a", "#ff8a58"), "lacquer", 0.3, 0.9),
    "scarlet": (("#5a0a10", "#8f1512", "#c42c16", "#e8501c", "#ff7e2e", "#ffc070"), "lacquer", 0.3, 0.9),
    "ember": (("#a82404", "#e04a08", "#ff7a14", "#ffa01c", "#ffc93c", "#fff4b0"), "cut", 0.1, 0.25),
})

FLAMES = (
    ("#5a0a0a", "#8e1410", "#c22a12"),
    ("#7c1009", "#c8340e", "#f46a14"),
    ("#9a1c0a", "#e85412", "#ffa024"),
    ("#b8360c", "#ff8418", "#ffcc3c"),
)


def flame(rnd, length, width, heat, **more):
    """A feather of the phoenix; heat 0..3 from dark red to gold."""
    look = {"tip": "#ffd848" if heat > 1 and rnd.random() < 0.6 else None, "tip_at": 0.86, "skew": 0.6, "slant": 0.5, "power": 1.35,
            "blunt": 1.7, "contrast": 1.0, "slits": 1, "root": 0.4}
    return plume(rnd, length, width, FLAMES[heat], "#4a0604", "#fff4a0", **{**look, **more})


def phoenix_helm():
    """A helmet with an open face: a phoenix lies over it, its beak above the brow, its wings swept back at the temples
    and a crest of flames from the forehead to the neck."""
    p = Piece(11)
    rnd = p.rnd
    # the skull: plates of red lacquer with slanted edges
    p.box("crimson", (0, 9.2, 0.7), (5.4, 1.3, 8.0))
    p.box("crimson", (3.75, 8.45, 0.7), (3.3, 1.2, 8.0), (0, 0, -36), True)
    p.box("crimson", (0, 8.35, 4.55), (6.8, 1.2, 2.9), (40, 0, 0))
    p.box("crimson", (0, 8.35, -3.9), (6.6, 1.1, 3.2), (-34, 0, 0))
    p.box("crimson", (0, 5.0, 5.05), (7.2, 5.6, 1.1), rim=("gold", "d", 2))
    p.box("crimson", (4.35, 5.0, 4.4), (1.9, 5.6, 1.1), (0, 45, 0), True, rim=("gold", "d", 2))
    p.box("crimson", (5.0, 5.3, 1.3), (1.1, 5.0, 5.6), (0, 0, 0), True, rim=("gold", "d", 2))
    # a golden brow that dips to the middle
    p.box("obsidian", (0, 6.9, -4.65), (8.4, 1.8, 0.9), (-6, 0, 0))
    p.box("gold", (2.55, 6.75, -5.1), (5.4, 1.3, 1.1), (0, 10, 13), True)
    p.box("gold", (5.25, 7.75, -1.6), (0.9, 1.3, 7.2), (-7, 0, 0), True)
    p.gem((0, 6.1, -5.6), 2.0, (0, 0, 0), "ember")
    # cheeks
    p.box("crimson", (5.0, 2.7, -2.0), (1.0, 5.2, 3.8), (0, 0, 0), True, rim=("gold", "dew", 1))
    p.box("crimson", (5.35, 1.4, -3.7), (0.8, 3.6, 2.3), (22, 0, 0), True, rim=("gold", "dew", 1))
    # the bird: a neck of feathers, a golden head, burning eyes
    p.box("scarlet", (0, 8.9, -5.0), (2.8, 2.8, 1.5), (-20, 0, 0))
    p.box("gold", (0, 10.4, -5.9), (2.3, 2.0, 3.0), (8, 0, 0))
    p.box("gold", (0, 11.3, -5.3), (1.5, 0.8, 2.6), (14, 0, 0))
    p.horn(["gold", "gold", "obsidian"], ((0, 10.3, -7.0), (0, 10.4, -8.6), (0, 8.7, -9.4)), 1.5, 0.55, 4)
    p.box("ember", (1.18, 10.6, -6.4), (0.2, 0.6, 0.9), (8, 0, 0), True, light=15)
    # wings at the temples
    for i, (way, long, wide, heat) in enumerate((
        ((0.36, 1.0, 0.42), 9.0, 2.3, 3), ((0.42, 0.72, 0.8), 9.2, 2.4, 3), ((0.46, 0.38, 1.0), 8.2, 2.4, 2), ((0.44, 0.04, 1.0), 6.6, 2.2, 2))):
        p.slice(flame(rnd, long, wide, heat), (5.75 + i * 0.12, 6.9 - i * 0.55, -1.4 + i * 0.3), way, (1, -0.2, -0.35), 0.4, curve=-14, pair=True,
                sides="nsewu", lift=6)
    for i, (way, long, wide, heat) in enumerate((((0.4, 0.9, 0.7), 4.6, 2.0, 1), ((0.44, 0.5, 1.0), 4.6, 2.0, 1), ((0.44, 0.1, 1.0), 4.0, 1.9, 0))):
        p.slice(flame(rnd, long, wide, heat), (6.3 + i * 0.1, 6.7 - i * 0.55, -1.5 + i * 0.25), way, (1, -0.2, -0.35), 0.4, curve=-10, pair=True,
                sides="ns", lift=6)
    p.gem((6.2, 6.1, -2.0), 2.5, (0, -90, 0), "ruby", pair=True)
    # the crest
    line = p.path(((0, 9.4, -4.2), (0, 11.0, 0.5), (0, 9.4, 6.4), (0, 4.6, 5.8)), 8)
    for i, spot in enumerate(line):
        t = i / 8
        out = unit((0, math.cos(t * 2.5 + 0.15), math.sin(t * 2.5 + 0.15)))
        way = unit(out + np.array((0, 0.15 - 0.5 * t, 0.75)))
        long = 4.6 + 3.6 * math.sin(math.pi * min(1, 0.22 + t * 0.9))
        p.slice(flame(rnd, long, 2.7, (3, 3, 3, 3, 2, 2, 2, 1, 1)[i]), spot, way, (1, 0, 0), 0.6, curve=(-1) ** i * 3 + 10, sides="nsewu")
        if 0 < i < 7:
            w2 = unit(way + np.array((0.42, 0, -0.1)))
            p.slice(flame(rnd, long * 0.72, 2.3, (2, 2, 1, 2, 1, 1, 1)[i - 1]), spot + (0.45, -0.1, 0), w2, (1, -0.4, 0), 0.4, curve=8, pair=True,
                    sides="nsewu")
    # feathers over the neck
    for x, y, long, heat, out in ((0, 3.0, 5.0, 2, 0.45), (2.6, 3.1, 4.6, 1, 0.42), (4.4, 3.2, 4.0, 1, 0.3)):
        p.slice(flame(rnd, long, 2.9, heat), (x, y, 5.6 - x * 0.12), (x * 0.05, -1, out), (x * 0.12, 0.3, 1), 0.4, pair=x > 0, sides="nsewu", lift=8)
    return p


def phoenix_armour():
    """A breastplate with a golden phoenix around a burning heart, winged shoulders, a belt and feathers on the hips."""
    p = Piece(23)
    rnd = p.rnd
    # the breast
    p.box("obsidian", (0, 18.4, -2.6), (8.4, 11.0, 1.0))
    p.box("crimson", (2.2, 21.0, -3.5), (4.6, 5.0, 1.4), (8, -14, 0), True, rim=("gold", "u", 2))
    p.box("gold", (2.35, 18.5, -3.85), (4.9, 0.9, 1.2), (8, -14, 13), True)
    for y, wide, out in ((16.9, 7.6, -3.35), (15.3, 7.2, -3.25), (13.8, 6.8, -3.15)):
        p.box("crimson", (0, y, out), (wide, 1.9, 1.1), (10, 0, 0), rim=("gold", "d", 1))
    # the phoenix: a heart of fire, golden wings over the breast, a tail over the belly
    for way, long, z in (((1, 0.62, 0.02), 4.7, 0.0), ((1, 0.24, 0.08), 4.6, 0.1), ((1, -0.12, 0.12), 4.0, 0.2), ((0.9, -0.5, 0.12), 3.0, 0.3)):
        p.slice(gilded(rnd, long, 1.5), (0.7, 20.5 - z * 2, -4.45 - z * 0.3), way, (0.24, 0.12, -1), 0.4, pair=True, sides="ns", curve=8)
    for x, long in ((0, 5.4), (0.55, 4.6), (1.0, 3.6)):
        p.slice(gilded(rnd, long, 1.4), (x * 0.6, 19.0, -4.5 + x * 0.12), (x * 0.42, -1, 0.02), (x * 0.1, -0.05, -1), 0.4, pair=x > 0, sides="ns")
    p.gem((0, 20.2, -4.9), 3.1, (4, 0, 0), "ember", deep=1.3, light=15)
    p.box("gold", (0, 22.6, -4.7), (1.1, 1.5, 1.1), (6, 0, 0))
    p.horn(["gold", "obsidian"], ((0, 23.0, -5.0), (0, 22.9, -5.9), (0, 22.0, -6.2)), 0.8, 0.35, 3)
    # collar
    p.box("gold", (2.35, 24.0, -3.55), (4.9, 1.3, 1.0), (22, -16, 7), True)
    p.box("crimson", (4.75, 24.7, 0), (1.0, 1.8, 6.4), (0, 0, -24), True, rim=("gold", "u", 1))
    p.box("crimson", (0, 24.3, 2.5), (8.6, 1.6, 0.8), (-12, 0, 0), rim=("gold", "u", 1))
    # shoulders: three plates over each other, golden lips between them
    for at, size, z in (((6.5, 25.0, 0), (4.4, 1.2, 6.4), -28), ((8.0, 23.7, 0), (4.2, 1.2, 7.4), -44), ((9.0, 21.9, 0), (3.6, 1.1, 7.8), -62)):
        m = turned(0, 0, z)
        p.box("crimson", at, size, (0, 0, z), True)
        p.box("gold", np.array(at) + m @ (size[0] / 2 - 0.1, 0.12, 0), (0.8, 1.4, size[2] + 0.5), (0, 0, z), True)
        for s in (-1, 1):
            p.box("gold", np.array(at) + m @ (0, 0.1, s * (size[2] / 2)), (size[0], 1.35, 0.5), (0, 0, z), True)
    for i, z in enumerate((-2.9, -0.95, 1.0, 2.95)):
        p.slice(flame(rnd, 5.6 - abs(z) * 0.3, 2.3, 3 - i % 2), (9.6, 21.3, z), (0.24, -1, z * 0.06), (1, 0.2, z * 0.05), 0.4, pair=True, lift=5)
    for z in (-1.9, 0.05, 2.0):
        p.slice(flame(rnd, 3.6, 2.2, 1), (9.95, 21.5, z), (0.3, -1, z * 0.06), (1, 0.25, z * 0.05), 0.4, pair=True, sides="ns", lift=5)
    p.gem((7.6, 23.6, -4.1), 2.4, (0, 0, 0), "ruby", pair=True)
    # a wing on every shoulder
    fan(p, (6.6, 24.9, 0.6), ((0.26, 1, 0), (0.56, 0.9, 0), (0.86, 0.62, 0), (1, 0.3, 0)),
        [flame(rnd, long, 2.4, heat) for long, heat in ((8.6, 3), (8.4, 2), (7.4, 3), (5.8, 2))], curve=-10)
    fan(p, (6.7, 24.9, -1.3), ((0.42, 1, 0), (0.78, 0.8, 0), (1, 0.46, 0)),
        [flame(rnd, long, 2.1, heat) for long, heat in ((5.4, 1), (5.2, 1), (4.4, 0))], curve=-10)
    # belt and hips
    p.box("obsidian", (0, 12.7, 0), (9.6, 1.6, 6.2))
    p.box("gold", (0, 13.4, 0), (9.9, 0.5, 6.5))
    p.box("gold", (0, 12.0, 0), (9.9, 0.5, 6.5))
    p.gem((0, 12.7, -3.6), 2.8, (0, 0, 0), "ruby", deep=1.2)
    for z, y in ((-1.9, 0), (0, 0.2), (1.9, 0)):
        p.slice(flame(rnd, 6.4, 2.6, 2), (4.9, 12.0 + y, z), (0.2, -1, z * 0.05), (1, 0.2, z * 0.06), 0.45, pair=True, lift=4)
    for z in (-0.95, 0.95):
        p.slice(flame(rnd, 4.2, 2.4, 0), (5.3, 12.1, z), (0.24, -1, z * 0.05), (1, 0.25, z * 0.06), 0.45, pair=True, sides="ns", lift=4)
    for x, long, heat in ((1.0, 4.6, 2), (2.9, 5.0, 1)):
        p.slice(flame(rnd, long, 2.5, heat), (x, 12.0, -3.25), (0.06, -1, -0.14), (x * 0.05, 0.1, -1), 0.45, pair=True)
        p.slice(flame(rnd, long + 1, 2.5, heat), (x, 12.0, 3.2), (0.06, -1, 0.05), (x * 0.05, 0.1, 1), 0.45, pair=True)
    # the back lies flat, so that a cape and wings fit over it
    p.box("obsidian", (0, 18.4, 2.35), (8.2, 10.4, 0.7))
    p.box("crimson", (2.2, 20.6, 2.62), (3.7, 5.4, 0.6), (0, 0, 0), True, rim=("gold", "udew", 1))
    p.box("gold", (0, 18.4, 2.72), (0.9, 9.6, 0.6))
    return p


def phoenix_gauntlet():
    """A gauntlet of red lacquer and black stone, its cuff open towards the elbow, feathers behind it and golden talons. It
    lies closely over the painted glove (a box from -2,-11,-3 to 4,-3,3), which shows alone while the arm swings."""
    p = Piece(31)
    rnd = p.rnd
    # the forearm
    p.box("obsidian", (1.3, -6.6, 0), (5.8, 3.6, 6.5))
    p.box("crimson", (1.6, -6.6, -3.4), (4.2, 3.2, 0.8), rim=("gold", "udew", 1))
    p.box("crimson", (1.6, -6.6, 3.4), (4.2, 3.2, 0.8), rim=("gold", "udew", 1))
    p.box("crimson", (4.4, -6.6, 0), (0.9, 3.4, 5.0), (0, 0, 3), rim=("gold", "udew", 1))
    p.gem((5.0, -6.6, 0), 2.8, (0, -90, 0), "ember", light=15)
    # the cuff opens towards the elbow
    p.box("scarlet", (4.55, -4.1, 0), (0.8, 2.6, 7.0), (0, 0, -20), rim=("gold", "u", 1))
    p.box("scarlet", (1.4, -4.1, -3.65), (6.0, 2.6, 0.8), (-18, 0, 0), rim=("gold", "u", 1))
    p.box("scarlet", (1.4, -4.1, 3.65), (6.0, 2.6, 0.8), (18, 0, 0), rim=("gold", "u", 1))
    for z, long, heat in ((-1.9, 5.0, 2), (0, 6.2, 3), (1.9, 5.0, 2)):
        p.slice(flame(rnd, long, 2.2, heat), (5.0, -4.9, z), (0.52, 1, z * 0.14), (1, -0.45, z * 0.1), 0.4, lift=6)
    # the wrist and the hand
    p.box("gold", (1.3, -8.75, 0), (6.2, 0.9, 6.9))
    p.box("obsidian", (1.25, -10.2, 0), (5.7, 2.4, 6.4))
    p.box("crimson", (4.2, -10.0, 0), (0.7, 2.0, 5.4), (0, 0, 3), rim=("gold", "d", 1))
    for z in (-2.3, -0.77, 0.77, 2.3):
        p.box("gold", (4.0, -11.35, z), (0.9, 1.4, 1.2), (0, 0, 8))
        p.horn(["gold", "gold"], ((3.3, -11.6, z), (3.9, -12.7, z), (3.1, -13.8, z)), 0.9, 0.35, 3)
    p.horn(["gold", "gold"], ((0.4, -10.9, -3.3), (0.4, -12.2, -3.9), (0.5, -12.9, -3.2)), 0.95, 0.35, 3)
    return p


def phoenix_boot():
    """A boot of black stone with burning cracks: a red collar with a gem, a little wing, talons on the toes. It lies closely
    over the painted boot (a box from -3,-1,-3 to 3,9,3), which shows alone while the leg swings; nothing of it reaches
    over to the other leg."""
    p = Piece(41)
    rnd = p.rnd
    # sole and foot
    p.box("obsidian", (0.7, 0.5, -0.9), (5.4, 1.0, 8.2), tone=0.05)
    p.box("ember", (0.7, 1.15, -0.9), (5.6, 0.4, 8.4), light=12)
    p.box("obsidian", (0.65, 2.5, 0.1), (5.3, 2.4, 6.5))
    p.box("obsidian", (0.65, 2.0, -3.9), (5.1, 1.5, 2.2))
    p.box("crimson", (0.65, 3.15, -4.0), (4.9, 0.8, 3.0), (-20, 0, 0), rim=("gold", "d", 1))
    p.box("gold", (0.65, 1.9, -5.1), (5.2, 0.9, 0.5))
    for x in (-1.1, 0.65, 2.4):
        p.horn(["gold", "gold"], ((x, 2.0, -4.8), (x, 2.2, -6.3), (x, 0.3, -7.0)), 1.15, 0.4, 4)
    # the shaft
    p.box("obsidian", (0.6, 5.8, 0), (5.2, 4.6, 6.4))
    cracks(p, (0.65, 5.7, 3.22), (4.4, 4.2), (0, 0, 0), 7, "s", branches=3)
    cracks(p, (3.23, 5.4, 0.2), (5.4, 4.4), (0, -90, 0), 8, "n", branches=3)
    p.box("crimson", (0.65, 5.6, -3.55), (3.9, 4.4, 0.9), (-5, 0, 0), rim=("gold", "udew", 1))
    p.box("gold", (0.65, 3.8, -3.3), (5.4, 0.7, 1.3), (12, 0, 0))
    p.box("gold", (0.65, 3.85, 0.6), (5.45, 0.6, 5.7))
    # the collar, higher outside
    p.box("scarlet", (0.7, 8.8, -3.5), (5.3, 2.4, 0.8), (-14, 0, 0), rim=("gold", "u", 1))
    p.box("scarlet", (0.7, 8.6, 3.5), (5.3, 2.1, 0.8), (14, 0, 0), rim=("gold", "u", 1))
    p.box("scarlet", (3.55, 8.8, 0), (0.8, 2.5, 6.9), (0, 0, -14), rim=("gold", "u", 1))
    p.gem((0.65, 8.1, -4.2), 2.6, (8, 0, 0), "ember", light=15)
    for z, way, long, heat in ((-2.0, (0.5, 1, -0.1), 3.6, 1), (0.1, (0.55, 1, 0.1), 4.8, 2), (2.2, (0.5, 1, 0.3), 3.8, 1)):
        p.slice(flame(rnd, long, 2.0, heat), (3.8, 8.9, z), way, (1, -0.5, 0), 0.4)
    # the little wing at the ankle
    for i, (way, long, heat) in enumerate((((0.5, 0.95, 0.75), 6.4, 3), ((0.5, 0.55, 1), 6.2, 2), ((0.45, 0.14, 1), 5.2, 2))):
        p.slice(flame(rnd, long, 2.0, heat), (3.6 + i * 0.1, 5.0 - i * 0.6, 0.8), way, (1, -0.3, -0.35), 0.4, curve=-12, lift=5)
    p.gem((3.7, 4.7, 0.2), 2.1, (0, -90, 0), "ruby")
    p.horn(["obsidian", "gold", "gold"], ((0.65, 2.6, 3.4), (0.65, 3.0, 5.2), (0.65, 5.2, 6.0)), 1.7, 0.45, 4)
    return p


def ash_cloth(rnd, w, h):
    """Black cloth that glows from below: embers in it, a golden border along the sides."""
    image = Image.new("RGBA", (w, h))
    px = image.load()
    sparks = {(rnd.randrange(4, w - 4), int(h * (0.25 + 0.75 * rnd.random() ** 0.6))) for _ in range(70)}
    grain = {(x // 2, y // 3): rnd.uniform(-1, 1) for x in range(w) for y in range(h)}
    for y in range(h):
        t = y / (h - 1)
        for x in range(w):
            c = ramp(("#1a1218", "#1c1016", "#2a0c12", "#4e0c10", "#7c160e"), max(0.0, t * 1.08 - 0.08))
            f = 1 + 0.1 * grain[x // 2, y // 3]
            d = min(x, w - 1 - x)
            if d in (1, 2):
                c = ramp(("#fff0a0", "#e8a628", "#a8640f"), t * 0.7 + (0.3 if d == 2 else 0) + 0.12 * grain[x // 2, y // 3])
                f = 1
            elif d in (0, 3):
                c, f = rgb("#5a2c08" if d == 0 else "#14090c"), 1
            elif (x, y) in sparks:
                c, f = rgb(("#ff8a1e", "#ffc84a", "#e0480e")[(x + y) % 3]), 1
            px[x, y] = tuple(int(max(0, min(255, v * f))) for v in c[:3]) + (255,)
    return image


def phoenix_cape():
    """Black cloth in deep folds under golden clasps: a phoenix of flames rises on it, its hem is a tail of fire. The zero is
    the middle of its upper edge, +z looks away from the back."""
    p = Piece(53)
    rnd = p.rnd
    # the tail feathers under the hem come first, so the cloth lies over them
    place, at = drape(p, ash_cloth(rnd, 60, 80))
    for deep, count, long, heats in ((-0.6, 7, 6.0, (1, 0)), (-0.1, 8, 4.6, (3, 2)), (0.5, 7, 3.2, (2, 3))):
        for i in range(count):
            u = 0.05 + 0.9 * i / (count - 1)
            spot, out = place(u, 0.955 if deep < 0.4 else 0.93, deep)
            side = u * 2 - 1
            stretch = 1 + 0.22 * math.cos(side * 1.4) + rnd.uniform(-0.08, 0.08)
            p.slice(flame(rnd, long * stretch, 2.5, heats[i % 2]), spot, (side * 0.32, -1, 0.42), (side * 0.15, 0.4, 1), 0.4, lift=-8, curve=6 if i % 2 else -6)
    # the phoenix
    for i, (way, long, heat) in enumerate((((0.42, 1), 6.2, 3), ((0.72, 0.9), 6.4, 2), ((0.95, 0.62), 6.0, 3), ((1, 0.3), 5.2, 2), ((1, -0.05), 4.2, 1))):
        spot, out = at(0.9 + i * 0.12, 9.6 + i * 0.35, 0.35 - i * 0.02)
        p.slice(flame(rnd, long, 1.9, heat), spot, (*way, 0.12), out, 0.45, pair=True, curve=12, sides="ns", lift=4)
    for i, (way, long, heat) in enumerate((((0.6, 1), 3.0, 1), ((0.95, 0.7), 3.0, 1), ((1, 0.25), 2.6, 0))):
        spot, out = at(0.8 + i * 0.1, 9.7 + i * 0.4, 0.7)
        p.slice(flame(rnd, long, 1.7, heat), spot, (*way, 0.12), out, 0.45, pair=True, curve=12, sides="ns", lift=4)
    for x, long, heat, bend in ((0, 7.6, 3, 0), (0.5, 7.0, 2, 26), (1.0, 6.0, 3, 52), (1.4, 4.4, 1, 70)):
        spot, out = at(x * 0.6, 12.0, 0.5 - x * 0.12)
        p.slice(flame(rnd, long, 1.5, heat, blunt=2.4), spot, (x * 0.22, -1, 0.16), out, 0.45, pair=x > 0, curve=bend, sides="nsewu")
    spot, out = at(0, 10.6, 0.7)
    p.box("scarlet", spot, (2.4, 4.0, 1.4), (-6, 0, 0))
    p.box("ember", spot + out * 0.5, (1.4, 2.6, 1.0), (-6, 0, 0), light=10)
    p.horn(["scarlet", "gold"], (at(0, 9.0, 0.7)[0], at(0.7, 7.6, 1.0)[0], at(0.1, 6.0, 1.2)[0]), 1.5, 1.2, 4, tip=False)
    head = at(0.1, 5.5, 1.3)[0]
    p.box("gold", head, (1.9, 1.6, 1.5), (0, 0, 8))
    p.horn(["ember", "gold"], (head + (0.8, 0.2, 0), head + (2.1, 0.3, 0), head + (2.5, -0.9, 0)), 0.9, 0.4, 3)
    p.box("obsidian", head + (0.35, 0.2, 0.7), (0.5, 0.5, 0.3))
    for way, long in (((-0.75, 0.8), 3.0), ((-1, 0.3), 3.2), ((-0.25, 1), 2.4)):
        p.slice(flame(rnd, long, 1.2, 3), head + (-0.4, 0.4, 0), (*way, 0.1), out, 0.4, sides="nsewu", curve=14)
    # clasps on the shoulders, cloth and a chain between them
    p.horn("crimson", ((-5.2, 0.2, 0.7), (-2.6, -1.2, 1.7), (2.6, -1.2, 1.7), (5.2, 0.2, 0.7)), 1.9, 1.9, 7, tip=False, flat=0.7)
    p.horn("gold", ((-4.6, -0.6, 1.8), (-2.0, -3.0, 2.3), (2.0, -3.0, 2.3), (4.6, -0.6, 1.8)), 0.6, 0.6, 9, tip=False)
    p.round("gold", (4.9, 0.2, 1.5), 1.9, 1.0, (90, 0, 0), True)
    p.gem((4.9, 0.2, 2.1), 2.0, (0, 180, 0), "ruby", pair=True)
    p.gem((0, -2.5, 2.7), 1.8, (0, 180, 0), "ember", light=15)
    ember = ember_frames()
    for x, y, off, size in ((-5.4, 17.6, 1.4, 1.5), (4.2, 18.4, 1.7, 1.7), (-1.8, 19.4, 1.9, 1.5), (6.2, 14.2, 1.3, 1.3), (-6.0, 11.4, 1.2, 1.2)):
        p.picture(ember, at(x, y, off)[0], (size, size * 9 / 7, 0.0), (0, 0, 0), sides="ns", light=15)
    return p


def phoenix_body():
    """The flying pet: a small phoenix of layered flames with golden talons and a long tail with burning eyes. It looks
    towards -z; the zero is the middle of its body."""
    p = Piece(61)
    rnd = p.rnd
    p.box("scarlet", (0, 0.1, 0.2), (3.0, 3.2, 4.6), (-12, 0, 0))
    p.box("ember", (0, -0.1, -2.2), (2.7, 2.9, 2.2), (-34, 0, 0), light=4)
    p.box("crimson", (0, 0.6, 2.9), (2.3, 1.9, 2.4), (-4, 0, 0))
    # feathers like tiles on a roof: golden on the breast, dark red on the back; those in front lie over the others
    for z, r, long, angles_, heats in ((2.0, 1.55, 3.6, (0, 46, 92, 138), (0, 1, 1, 2)), (0.5, 1.75, 3.6, (24, 70, 116, 160), (0, 1, 2, 3)),
                                       (-1.0, 1.75, 3.4, (0, 46, 92, 138, 180), (1, 1, 2, 3, 3)), (-2.4, 1.45, 3.2, (24, 70, 116, 160), (1, 2, 3, 3))):
        for a, heat in zip(angles_, heats):
            out = np.array((math.sin(math.radians(a)), math.cos(math.radians(a)), 0))
            down = 0.45 if z < -2 else 0.12
            p.slice(plume_small(rnd, long, 1.7, heat), out * r + (0, 0.1, z), out * 0.2 + (0, -down, 1), out + (0, 0, -0.25), 0.3,
                    pair=0 < a < 180, sides="nsewu", lift=-10)
    # neck and head
    p.horn(["scarlet", "scarlet", "ember"], ((0, 0.9, -2.3), (0, 2.4, -4.3), (0, 4.4, -3.7)), 2.2, 1.6, 5, tip=False)
    for a, long, heat in ((0, 2.4, 1), (60, 2.6, 2), (118, 2.6, 3)):
        out = np.array((math.sin(math.radians(a)), 0.5 * math.cos(math.radians(a)), 0.8 * math.cos(math.radians(a))))
        p.slice(plume_small(rnd, long, 1.5, heat), np.array((0, 3.6, -3.7)) + out * 0.75, out * 0.3 + (0, -1, 0.35), out, 0.3, pair=0 < a < 180, sides="nsewu", lift=8)
    p.box("ember", (0, 5.0, -4.1), (2.1, 1.9, 2.7), (8, 0, 0), light=6)
    p.box("gold", (0, 5.95, -4.0), (1.5, 0.5, 2.4), (10, 0, 0))
    p.box("gold", (1.0, 5.6, -4.6), (0.35, 0.5, 1.5), (14, 0, 0), True)
    p.horn(["gold", "gold", "obsidian"], ((0, 4.9, -5.3), (0, 5.0, -6.4), (0, 4.1, -6.9)), 1.05, 0.4, 4)
    p.box("black", (1.07, 5.1, -4.6), (0.12, 0.75, 0.8), (8, 0, 0), True)
    p.box("ruby", (1.14, 5.15, -4.75), (0.1, 0.4, 0.4), (8, 0, 0), True, light=15)
    for up, back, long, side, heat, z in ((1, 0.5, 3.8, 0, 3, -4.6), (0.75, 0.9, 4.2, 0, 2, -3.9), (0.45, 1.1, 3.8, 0, 3, -3.2), (0.85, 0.8, 3.4, 0.4, 2, -4.2),
                                          (0.45, 1.1, 3.4, 0.5, 1, -3.5)):
        p.slice(plume_small(rnd, long, 1.1, heat), (side * 1.3, 5.9, z), (side, up, back), (1, 0, 0), 0.35, pair=side > 0, curve=-24)
    # talons drawn up under the belly
    for s in (-0.6, 0.0, 0.6):
        p.horn("gold", ((0.95, -1.5, 0.6), (1.05, -2.6, 0.5), (1.05 + s, -3.0, -0.7)), 0.6, 0.3, 3, True)
    # the tail
    eye = tail_eye()
    for i, (x, y, long, heat) in enumerate(((0, 0.12, 12.5, 3), (0.32, 0.0, 11.0, 2), (0.66, -0.16, 9.0, 3), (0.2, -0.3, 8.0, 1), (0.5, -0.42, 6.4, 1))):
        way = (x, y, 1)
        end, m = p.slice(flame(rnd, long, 1.5, heat, blunt=1.0, root=0.3), (x * 1.3, 0.4 + y, 3.4), way, (x * 0.2, 1, 0), 0.35, pair=x > 0, lift=-22, sides="nsewu")
        if i < 3:
            p.slice(eye, end - m @ (0, 1.5, 0), m @ (0, 1, 0), m @ (0, 0, 1), 0.65, pair=x > 0, light=12, thin=0)
    return p


def plume_small(rnd, length, width, heat):
    """A small feather of the phoenix with fewer stairs in its outline."""
    return flame(rnd, length, width, heat, step=3, slits=0, root=0.6)


def tail_eye():
    """The burning eye at the end of a tail feather."""
    size = 11
    image = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    c = size // 2
    for y in range(size):
        for x in range(size):
            d = math.hypot(x - c, y - c)
            if d <= c + 0.3:
                image.putpixel((x, y), rgb("#fff6c0" if d < 1.2 else "#ffcc30" if d < 2.4 else "#d8240c" if d < 3.6 else "#ffb01c" if d < 4.7 else "#a8480c") + (255,))
    return image


def phoenix_wing():
    """The right wing of the pet: the zero is its joint with the body, it reaches to +x."""
    p = Piece(67)
    rnd = p.rnd
    arm = p.path(((0, 0, 0), (2.4, 1.6, -0.6), (5.2, 1.8, 0.0)), 10)
    for i in range(8):
        t = i / 7
        at = arm[round(t * 10)]
        angle = math.radians(84 - 80 * t)
        p.slice(flame(rnd, 6.4 + 3.4 * math.sin(math.pi * (0.25 + 0.6 * t)), 2.0, (1, 2, 3)[i % 3]), at + (0, -0.12 * i, 0),
                (math.cos(angle), -0.1, math.sin(angle)), (0, 1, 0), 0.35, curve=12, sides="nsewu")
    for i in range(6):
        t = i / 5
        at = arm[round(t * 9)]
        angle = math.radians(80 - 74 * t)
        p.slice(flame(rnd, 3.8, 1.8, (0, 1)[i % 2]), at + (0, 0.35 - 0.06 * i, 0), (math.cos(angle), 0.02, math.sin(angle)), (0, 1, 0), 0.35, curve=12, sides="ns")
    p.horn(["scarlet", "ember"], tuple(arm[::2]), 1.3, 0.6, 5)
    return p


def pet():
    """The pet with both wings spread, as the shop shows it."""
    p, joint = phoenix_body(), np.array(PET_JOINT)
    for mirrored in (False, True):
        w = phoenix_wing().moved(joint, turned(0, 0, 16))
        for b in w.boxes:
            p.boxes.append(b.mirrored() if mirrored else b)
    return p


PET_JOINT = (1.5, 1.3, -1.0)


def phoenix_coat(coat):
    """Under the plates: black scales on the arms with a red band, and trousers of the same with red knees."""
    top, low = coat(5), coat(6)
    top.sleeve("obsidian", 7, "crimson", tone=0.04)
    low.all("chest", 0, 12, "obsidian").all("leg", 0, 12, "obsidian", tone=0.04)
    low.put("leg", "front", 0.5, 2, 3, 4, "crimson", rim=("gold", "udew", 1)).put("leg", "outer", 1, 0, 2, 7, "crimson", rim=("gold", "ew", 1))
    return top, low


PIECES = {
    "glowa_helm_feniksa": (phoenix_helm, "head"),
    "zbroja_feniksa": (phoenix_armour, "body"),
    "rekawice_ogniste": (phoenix_gauntlet, "arm"),
    "buty_ogniste": (phoenix_boot, "leg"),
    "peleryna_feniksa": (phoenix_cape, "cape"),
    "latajacy_feniks": (pet, "winged"),
}
MOVING = {"latajacy_feniks": {"body": phoenix_body, "wing": phoenix_wing}}
JOINTS = {"latajacy_feniks": PET_JOINT, "peleryna_feniksa": CAPE_JOINTS}
COATS = {"zbroja_feniksa": phoenix_coat}
