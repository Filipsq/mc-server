"""What players wear, as real 3D models: whole sets that belong to the collections of the mcoin shop, hats and pets.
Tools: gear3d_kit.py. Look at the drawings on a player:

    python3 resourcepack/gear3d.py board.png [piece ...]
"""

import math
import sys

import numpy as np
from PIL import Image

import wings3d_kit
from gear3d_kit import T, Baked, Box, Piece, along, mix, ramp, rgb, smooth, turned, unit

K = T / wings3d_kit.PX  # the wings are drawn with more pixels for a unit


def calm(image, step=3):
    """Makes the outline of a feather change only every `step` rows: fewer, clearer stairs and half as many boxes."""
    p = np.asarray(image).copy()
    h, w = p.shape[:2]
    for end in range(h, 0, -step):
        rows = [y for y in range(max(0, end - step), end) if p[y, :, 3].any()]
        if not rows:
            continue
        run = np.flatnonzero(p[rows[-1], :, 3])
        x0, x1 = run[0], run[-1]
        for y in range(max(0, end - step), end):
            own = np.flatnonzero(p[y, :, 3])
            if not len(own):
                p[y] = p[rows[0]]
                own = np.flatnonzero(p[y, :, 3])
            for x in range(w):
                p[y, x] = p[y, min(max(x, own[0]), own[-1])] if x0 <= x <= x1 else 0
    return Image.fromarray(p)


def plume(rnd, length, width, colors, shadow, light, step=3, **more):
    """A feather `length` pixels of the skin long (wings3d_kit.feather)."""
    return calm(wings3d_kit.feather(rnd, length * K, width * K, colors, shadow, light, **more), step)


# ---- Feniks ----------------------------------------------------------------------------------------------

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


def ember_frames(count=8):
    from wings3d import ember_frame

    return [ember_frame(i, count) for i in range(count)]


def crack(rnd, w, h, frames=8, branches=2, wide=1):
    """Burning cracks on a clear ground, their light running down: live frames of w x h pixels."""
    heat = {}

    def walk(x, y, way, left):
        while 0 <= x < w and 0 <= y < h and left > 0:
            heat[x, y] = 2
            left -= 1
            if rnd.random() < 0.62:
                y += 1
            else:
                x += way if rnd.random() < 0.75 else -way
    x = rnd.randrange(w // 4, max(w // 4 + 1, 3 * w // 4))
    walk(x, 0, rnd.choice((-1, 1)), h * 3)
    for _ in range(branches):
        spots = sorted(heat)
        bx, by = spots[rnd.randrange(len(spots))]
        walk(bx, by, rnd.choice((-1, 1)), rnd.randrange(h // 3, h))
    for (x, y), v in list(heat.items()):
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            if 0 <= x + dx < w and 0 <= y + dy < h and (x + dx, y + dy) not in heat and rnd.random() < 0.8:
                heat[x + dx, y + dy] = 1
    out = []
    for i in range(frames):
        image = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        for (x, y), v in heat.items():
            wave = 0.5 + 0.5 * math.sin(2 * math.pi * i / frames - y * 0.45 + x * 0.1)
            color = ramp(("#ff7a14", "#ffa626", "#ffd850", "#fff6c0"), wave) if v == 2 else ramp(("#6a1206", "#a82a08", "#d84a0a"), wave)
            image.putpixel((x, y), tuple(int(c) for c in color) + (255,))
        out.append(image)
    return out


def cracks(p, at, size, turn, seed=1, sides="n", pair=False, branches=2):
    """Lays burning cracks over a side of a plate: `at` is the middle of that side."""
    import random

    frames = crack(random.Random(seed), max(4, round(size[0] * T)), max(4, round(size[1] * T)), branches=branches)
    p.picture(frames, at, (size[0], size[1], 0.0), turn, pair, sides, 15)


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


GILD = ("#7a4208", "#d08a1a", "#ffd050")


def gilded(rnd, length, width, **more):
    """A feather of beaten gold."""
    return plume(rnd, length, width, GILD, "#4a2404", "#fff8c4", **{**{"blunt": 1.2, "power": 1.5, "slits": 0, "root": 0.3, "skew": 0.3,
                                                                     "contrast": 1.2, "barb": 4}, **more})


EYE = np.array((0, 27.65, 0))  # of the wearer, over the ground


def fan(p, base, ways, pictures, thick=0.45, step=0.35, pair=True, sides="nsewu", curve=0):
    """Feathers that spread from a place in a plane that goes through the wearer's eyes: they show their broad sides to
    everybody in front and behind, but only a thin edge to the player who wears them."""
    for i, (way, picture) in enumerate(zip(ways, pictures)):
        at = np.array(base, float) + (0, 0, step * i)
        face = unit(np.cross(at - EYE, (0, 1, 0)))
        p.slice(picture, at, way - face * (face @ way), face if face[2] > 0 else -face, thick, pair=pair, sides=sides, curve=curve)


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


def pleats(p, picture, high, tops, lows, rows, columns, depth, profile, thick=0.45, sides="ns"):
    """Cloth that hangs in folds: strips that stand to each other like the sides of an accordion. tops and lows: half of
    its width at the upper and the lower edge; depth: how deep the folds are there; profile(t): how far the cloth is off
    the back, t from 0 at the top to 1. The picture covers the whole cloth. Returns place(u, v, off): a point `off` in
    front of the cloth, u from 0 to 1 across and v from 0 to 1 down, and the direction the cloth looks to there."""
    w, h = picture.width, picture.height
    for r in range(rows):
        v0, v1 = r / rows, (r + 1) / rows
        v = (v0 + v1) / 2
        half = tops + (lows - tops) * v
        deep = depth[0] + (depth[1] - depth[0]) * v
        z0, z1 = profile(v0), profile(v1)
        lean = math.degrees(math.atan2(z1 - z0, high / rows))
        for c in range(columns):
            u0, u1 = c / columns, (c + 1) / columns
            x0, x1 = (u0 * 2 - 1) * half, (u1 * 2 - 1) * half
            a, b = (0, deep) if c % 2 else (deep, 0)
            fold = -math.degrees(math.atan2(b - a, x1 - x0))
            fan = math.degrees(math.atan2((lows - tops) * ((u0 + u1) - 1), high))
            m = turned(-lean, 0, 0) @ turned(0, 0, fan) @ turned(0, fold, 0)
            wide = math.hypot(x1 - x0, b - a) + thick * abs(b - a) / (x1 - x0) + 0.06  # the folds close on the outside too
            long = math.hypot(high / rows, z1 - z0) + 0.1
            rect = (round(u0 * w), round(v0 * h), round(u1 * w), round(v1 * h))
            edge = sides + ("w" if c == 0 else "") + ("e" if c == columns - 1 else "") + ("d" if r == rows - 1 else "") + ("u" if r == 0 else "")
            p.picture(picture, ((x0 + x1) / 2, -high * v, (z0 + z1) / 2 + deep / 2), (wide, long, thick), m, sides=edge, rect=rect, ghost=False)

    def place(u, v, off=0.0):
        half = tops + (lows - tops) * v
        deep = depth[0] + (depth[1] - depth[0]) * v
        step = 0.05
        lean = math.atan2(profile(min(1, v + step)) - profile(max(0, v - step)), high * (min(1, v + step) - max(0, v - step)))
        out = np.array((0, math.sin(lean), math.cos(lean)))
        return np.array(((u * 2 - 1) * half, -high * v, profile(v) + deep + 0.25)) + out * off, out

    return place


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


CAPE = 20.0  # how long it is, without the feathers of its hem


def phoenix_cape():
    """Black cloth in deep folds under golden clasps: a phoenix of flames rises on it, its hem is a tail of fire. The zero is
    the middle of its upper edge, +z looks away from the back."""
    p = Piece(53)
    rnd = p.rnd

    def profile(t):
        return 0.5 + 0.5 * math.sin(t * math.pi) * 0.6 + 2.4 * t**2

    # the tail feathers under the hem come first, so the cloth lies over them
    place = pleats(p, ash_cloth(rnd, 60, 80), CAPE, 4.9, 7.4, 7, 10, (0.35, 1.25), profile)
    for deep, count, long, heats in ((-0.6, 7, 6.0, (1, 0)), (-0.1, 8, 4.6, (3, 2)), (0.5, 7, 3.2, (2, 3))):
        for i in range(count):
            u = 0.05 + 0.9 * i / (count - 1)
            at, out = place(u, 0.955 if deep < 0.4 else 0.93, deep)
            side = u * 2 - 1
            stretch = 1 + 0.22 * math.cos(side * 1.4) + rnd.uniform(-0.08, 0.08)
            p.slice(flame(rnd, long * stretch, 2.5, heats[i % 2]), at, (side * 0.32, -1, 0.42), (side * 0.15, 0.4, 1), 0.4, lift=-8, curve=6 if i % 2 else -6)
    # the phoenix
    def at(x, y, off):
        """x and y in pixels of the skin on the cloth, y under its upper edge."""
        v = y / CAPE
        half = 4.9 + 2.5 * v
        return place((x / half + 1) / 2, v, off)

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


# ---- hats ------------------------------------------------------------------------------------------------


STAR = ("....#....", "....#....", "...###...", "#########", ".#######.", "..#####..", "..#####..", ".###.###.", ".#.....#.")


def star(light="#fff6c0", colour="#ffd84a", dark="#e09a1c"):
    """A five-pointed star of gold thread, 9 x 9 pixels."""
    image = Image.new("RGBA", (9, 9), (0, 0, 0, 0))
    for y, row in enumerate(STAR):
        for x, c in enumerate(row):
            if c == "#":
                image.putpixel((x, y), rgb(light if (x, y) in ((4, 1), (3, 3), (4, 3), (4, 4), (4, 2)) else dark if y > 5 or x > 6 else colour) + (255,))
    return image


def wizard_hat():
    """A wizard's hat: a wide brim that waves, a tall soft cone that bends over, stars sewn on it, a band with a buckle and a
    little moon that hangs from the tip."""
    p = Piece(71)
    rnd = p.rnd
    # the brim: twelve flaps around the head, each at its own angle
    flaps = 12
    for i in range(flaps):
        g = 360 / flaps * i
        wave = math.sin(math.radians(g * 2 + 30)) * 9 + (6 if 60 < g < 120 else 0)
        m = turned(0, -g, 0)
        for near, far, drop in ((3.6, 7.0, wave * 0.5), (6.6, 9.6, wave)):
            r = (near + far) / 2
            wide = 2 * far * math.tan(math.pi / flaps) * 0.99
            y = 8.0 + math.sin(math.radians(drop)) * (r - 4.4) * (1.0 if near < 5 else 1.0)
            p.box("velvet", m @ (0, 0, -r) + (0, y, 0), (wide, 0.75, far - near), m @ turned(-drop, 0, 0), edge=0.4)
            if near > 5:
                p.box("gold", m @ (0, 0, -far) + (0, 8.0 + math.sin(math.radians(drop)) * (far - 4.4), 0), (wide + 0.1, 0.95, 0.5), m @ turned(-drop, 0, 0), edge=0.6)
    # the cone: rings that get narrower along a bent line
    line = p.path(((0, 8.2, 0), (0, 14.5, -0.6), (0.6, 19.5, 1.0), (4.0, 20.5, 6.4), (5.4, 16.6, 8.6)), 11)

    def radius(t):
        return 4.95 * (1 - t) ** 0.86 + 0.55

    for i, (a, b) in enumerate(zip(line, line[1:])):
        r = radius(i / 10)
        p.round("velvet", (a + b) / 2, r, float(np.linalg.norm(b - a)) + r * 0.16, along(b - a, (0, 0, 1)), tone=0.05 * (-1) ** i, edge=0.7)
    # the band, its buckle
    p.round("gold", (0, 8.75, -0.05), 5.95, 0.5)
    p.round("leather", (0, 9.7, -0.05), 5.8, 1.7)
    p.round("gold", (0, 10.65, -0.1), 5.75, 0.45)
    p.box("gold", (0, 9.7, -5.75), (3.1, 3.0, 0.7))
    p.box("leather", (0, 9.7, -6.05), (1.9, 1.8, 0.4))
    p.gem((0, 9.7, -6.3), 1.8, (0, 0, 0), "sapphire", light=12)
    sewn = star()
    # stars sewn on the cloth: t is how far up the cone, g the way around it
    for t, g, size in ((0.26, 48, 2.6), (0.4, -30, 2.0), (0.3, 140, 2.4), (0.42, -118, 2.2), (0.54, 26, 1.8), (0.24, -80, 1.8), (0.58, 100, 1.7), (0.7, -20, 1.4)):
        i = min(int(t * 11), 10)
        m = along(line[i + 1] - line[i], (0, 0, 1)) @ turned(0, g, 0)
        slope = 4.95 * 0.86 / 13.5 * (1 - t) ** -0.14
        spot = line[i] + (line[i + 1] - line[i]) * (t * 11 - i) - m @ (0, 0, radius(t) * 0.97 + 0.4)
        p.picture(sewn, spot, (size, size, 0.0), m @ turned(math.degrees(slope), 0, 0), sides="n", light=12)
    # a moon on a thread
    tip = line[-1]
    p.box("gold", tip + (0.05, -0.9, 0.2), (0.25, 1.8, 0.25))
    p.picture(moon(), tip + (0.05, -3.0, 0.2), (2.9, 2.9, 0.6), (0, 30, 0), sides="nsewud", light=15, ghost=False)
    # small lights that circle the tip
    light = wings3d_kit.sparkle("#ffffff", "#8ad4ff")
    for i, spot in enumerate(((7.4, 21.0, 2.0), (-3.6, 18.6, 3.6), (2.4, 23.0, 7.4), (-5.2, 13.8, -2.4))):
        p.picture(light[i * 2 % 8 :] + light[: i * 2 % 8], spot, (1.9, 1.9, 0.0), (0, 40 * i, 0), sides="ns", light=15)
    return p


def moon(size=12):
    image = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    c = (size - 1) / 2
    for y in range(size):
        for x in range(size):
            d, e = math.hypot(x - c, y - c), math.hypot(x - c - 2.6, y - c + 1.4)
            if d <= c + 0.2 and e > c * 0.74:
                image.putpixel((x, y), rgb("#fffbe0" if x + y < c * 1.5 else "#ffe27a" if d < c * 0.92 else "#e8a020") + (255,))
    return image


PIECES = {
    "glowa_helm_feniksa": (phoenix_helm, "head"),
    "zbroja_feniksa": (phoenix_armour, "body"),
    "rekawice_ogniste": (phoenix_gauntlet, "arm"),
    "buty_ogniste": (phoenix_boot, "leg"),
    "peleryna_feniksa": (phoenix_cape, "cape"),
    "latajacy_feniks": (pet, "winged"),
    "glowa_czarodziej": (wizard_hat, "head"),
}

BARE = {
    "head": (((0, 4, 0), (8, 8, 8)),),
    "body": (((0, 18, 0), (8, 12, 4)), ((0, 28, 0), (8, 8, 8))),
    "arm": (((1, -4, 0), (4, 12, 4)),),
    "leg": (((0, 6, 0), (4, 12, 4)),),
    "cape": (),
    "winged": (),
}


# The moving parts of a drawing: "name:part" bakes one of them.
MOVING = {"latajacy_feniks": {"body": phoenix_body, "wing": phoenix_wing}}
# Where moving parts join: the wing of a pet with its body; the three parts of a cape, each with the one over it.
JOINTS = {"latajacy_feniks": PET_JOINT, "peleryna_feniksa": ((0, 0, 0), (0, -5.714, 1.0), (0, -11.429, 1.6))}


def phoenix_coat(coat):
    """Under the plates: black scales on the arms with a red band, and trousers of the same with red knees."""
    top, low = coat(5), coat(6)
    top.sleeve("obsidian", 7, "crimson", tone=0.04)
    low.all("chest", 0, 12, "obsidian").all("leg", 0, 12, "obsidian", tone=0.04)
    low.put("leg", "front", 0.5, 2, 3, 4, "crimson", rim=("gold", "udew", 1)).put("leg", "outer", 1, 0, 2, 7, "crimson", rim=("gold", "ew", 1))
    return top, low


COATS = {"zbroja_feniksa": phoenix_coat}


def baked(name):
    name, _, part = name.partition(":")
    draw, place = PIECES[name]
    under = [Box(None, at, size, np.eye(3)) for at, size in BARE[place]]
    return Baked(MOVING[name][part]() if part else draw(), under)


def main(path, names):
    import time

    import gear3d_view as look

    faces = look.player()
    total = 0
    for name in names or list(PIECES):
        start = time.time()
        b = baked(name)
        place = PIECES[name][1]
        both = place in ("arm", "leg")
        total += len(b.faces) * (1 + both)
        print(name, len(b.boxes), "boxes", len(b.faces), "faces", b.still and b.still.size, b.live and b.live[0].size, round(time.time() - start, 1), "s")
        for left in (False, True) if both else (False,):
            faces += look.worn(b, place, name, left, turn=turned(-4.6, 0, 0) if place == "cape" else None)
    print(total, "faces together")
    look.board(faces, ((208, 10), (270, 5), (332, 12), (180, 2), (0, 4)), 900, middle=(0, 18.5, 0), reach=20).save(path)


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2:])
