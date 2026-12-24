"""Pets that fly beside their player, part two (gear3d_flyers.py): a small ghast that is a balloon, a dragon of the End, a
ghost with a lantern, a whale that carries an island through the clouds and a dragon of ice."""

import math

import numpy as np
from PIL import Image

import wings3d_kit
from gear3d_beasts import coat_of, eyes, gaze, lock, orb, tube
from gear3d_capes import cloud
from gear3d_cloaks import cabin, crystal, lantern
from gear3d_form import around, evenly, plate, rope, skin, solid
from gear3d_hoods import fox_fire
from gear3d_kit import MATERIALS, Piece, along, rgb, turned, unit
from gear3d_parts import flower, shard, snowflake, wing

MATERIALS.update({
    "puff": (("#8c9cd4", "#b4c4ec", "#d8e4fc", "#f2f7ff", "#ffffff", "#ffffff"), "plain", 0.16, 0.2),
    "wicker": (("#5c3410", "#8c5820", "#bc8438", "#e0ac5c", "#f8d490", "#fff4d0"), "laced", 0.2, 0.5),
    "enderscale": (("#0a0614", "#181028", "#2a1c44", "#443068", "#6c4ca0", "#c098f4"), "scales", 0.2, 0.4),
    "enderbelly": (("#2c0c58", "#50188c", "#7c34c4", "#a860ec", "#d4a0ff", "#ffffff"), "laced", 0.2, 0.4),
    "shroud": (("#70a8d4", "#a4d0ec", "#d0ecfc", "#f0fbff", "#ffffff", "#ffffff"), "cloth", 0.14, 0.2),
    "whale": (("#0c1c58", "#143080", "#1c4cac", "#2c70d4", "#5ca0f0", "#c0e4ff"), "sky", 0.2, 0.3),
    "whalebelly": (("#7c98c8", "#acc4e4", "#d8e6f8", "#f4faff", "#ffffff", "#ffffff"), "laced", 0.16, 0.3),
    "glacierscale": (("#1450a8", "#2478dc", "#4ca4fc", "#88ccff", "#c4ecff", "#ffffff"), "scales", 0.16, 0.3),
    "icicle": (("#1c5cc8", "#3c98f4", "#74c4ff", "#b0e4ff", "#e0f6ff", "#ffffff"), "cut", 0.14, 0.3),
    "blossoms": (("#c04880", "#ec78ac", "#ffa4cc", "#ffc8e0", "#ffe8f4", "#ffffff"), "leafy", 0.2, 0.2),
})


def balloon_ghast():
    """A small ghast that is a balloon: a wreath of flowers, under it a basket with a lantern, flags on its ropes."""
    p = Piece(751, "#28305c")
    shade = ("#a8bcf0", lambda x, y, z: np.clip((-1.2 - y) * 0.5, 0, 1) * 0.6)
    blush = ("#ff9cb8", lambda x, y, z: np.clip(1.5 - np.hypot((np.abs(x) - 2.5) / 0.7, (y + 0.55) / 0.5), 0, 1) * (z < -2))
    seam = ("#9cc4ff", lambda x, y, z: ((np.sin(np.arctan2(x, -z) * 6) > 0.35) & (y > -2.4) & (z > -2.6)) * 0.55)
    orb(p, "puff", (0, 0, 0), (4.1, 3.7, 4.0), 14, 7, 2.5, paint=coat_of([seam, shade, blush], 225), light=5)
    for at, face, colour, tilt in (((2.6, -1.1, 3.05), (0.62, -0.12, 0.78), "rosy", 8), ((-3.95, 0.6, 0.9), (-1, 0.05, 0.1), "honey", -10)):
        m = along((0, 1, 0), face) @ turned(0, 0, tilt)
        p.box(colour, at, (1.7, 1.7, 0.5), m, edge=0.3, light=4)
        for x in (-0.62, 0, 0.62):
            for y in (-0.92, 0.92):
                p.box("inkblack", np.array(at) + m @ (x, y, 0.12), (0.18, 0.5, 0.36), m, edge=0)
    eyes(p, (1.75, 0.35, -3.72), 1.9, gaze(7, 8, "#5878ff", "#101838"), (0, -16, 0), light=8)
    rope(p, "inkblack", [(0.6 * math.sin(a), -0.7 - 0.36 * math.cos(a), -4.06) for a in np.linspace(-1.3, 1.3, 6)], 0.22, 0.18, (0, 0, -1), edge=0)
    p.box("rosy", (0, -1.2, -4.02), (0.5, 0.34, 0.2), edge=0)
    # the wreath
    ring = around(2.75, 3.25, 2.4, 12)
    rope(p, "moss", ring, 0.7, 0.6, (0, 1, 0), closed=True, edge=0.4)
    kinds = ((("#d83880", "#ff80b4", "#ffd0e4"), 2.3), (("#f0a010", "#ffd048", "#fff4b0"), 1.8), (("#8058e0", "#b494ff", "#ece0ff"), 2.0))
    for i, q in enumerate(evenly(ring, 9, 0.5)):
        colours, size = kinds[i % 3]
        out = unit(np.array(q) * (1, 0, 1)) * 0.8 + (0, 0.75, 0)
        flower(p, q + unit(out) * 0.35, size, out, colours, petals=5, cup=22, light=5)
        p.slice(lock(0.9, 1.5, ("#1f5c18", "#5cb430", "#c8ff80"), 1), q, unit(np.cross(out, (0, 1, 0))) + (0, 0.35, 0), out, 0.0, sides="ns")
    # tentacles
    p.part = "wisi"
    for i in range(9):
        a = 2 * math.pi * (i + 0.5) / 9
        foot = np.array((math.sin(a) * 2.7, -2.9, -math.cos(a) * 2.7))
        long = (3.4, 4.6, 3.8)[i % 3]
        way = np.array((math.sin(a), 0, -math.cos(a)))
        line = p.path((foot, foot + way * 0.5 + (0, -long * 0.4, 0), foot + way * 0.1 + (0, -long * 0.8, 0), foot + way * 1.0 + (0, -long, 0)), 4)
        tube(p, "puff", line, [0.62, 0.55, 0.46, 0.36, 0.16], 6, way, lids="z", paint=coat_of([("#88a8ff", lambda x, y, z, long=long: np.clip((-2.9 - y) / long, 0, 1) ** 1.5)], 225))
    # the basket
    p.part = "kosz"
    box = [around(y, r, 3.4, 12) for y, r in ((-9.6, 1.35), (-8.6, 1.75), (-7.7, 1.85))]
    skin(p, "wicker", box, lids="a", span=(0.75, 0.45))
    skin(p, "wicker", [[(x * 0.9, y, z * 0.9) for x, y, z in ring][::-1] for ring in box[1:]], span=(0.35, 0.3))
    plate(p, "timber", around(-8.3, 1.6, 3.4, 12), span=(0.4, 0.4))
    rope(p, "leather", around(-7.6, 1.9, 3.4, 12), 0.5, 0.5, closed=True, edge=0.7)
    rope(p, "gold", around(-9.5, 1.42, 3.4, 12), 0.36, 0.36, closed=True, edge=0.6)
    for x, z in ((1, 1), (1, -1), (-1, 1), (-1, -1)):
        rope(p, "leather", ((x * 1.45, -7.6, z * 1.45), (x * 1.7, -2.8, z * 1.7)), 0.24, 0.24, (0, 0, -1), edge=0.3)
    p.box("cherry", (0.55, -7.5, 0.4), (1.1, 1.1, 1.1), (0, 22, 0))
    p.box("gold", (0.55, -7.5, 0.4), (1.16, 1.16, 0.3), (0, 22, 0), edge=0.4)
    p.box("bloom", (-0.6, -7.55, 0.3), (0.95, 0.9, 0.95), (0, -14, 0), light=12)
    lantern(p, (0, -9.4, 0), 0.9)
    colours = ("cherry", "bloom", "azurite", "moss")
    for k, (sx, sz) in enumerate(((1, -1), (1, 1), (-1, 1), (-1, -1))):
        tx, tz = ((1, 1), (-1, 1), (-1, -1), (1, -1))[k]
        a, b = np.array((sx * 1.58, -5.2, sz * 1.58)), np.array((tx * 1.58, -5.2, tz * 1.58))
        for i in range(3):
            t = (i + 0.5) / 3
            q = a + (b - a) * t - (0, 0.5 * math.sin(math.pi * t), 0)
            side = unit(b - a)
            plate(p, colours[(k + i) % 4], [q + side * 0.42, q - side * 0.42, q - (0, 0.95, 0)][::-1], sides="ns")
        rope(p, "leather", [a + (b - a) * t - (0, 0.5 * math.sin(math.pi * t), 0) for t in (0, 0.33, 0.67, 1)], 0.16, 0.16, (0, 0, -1), edge=0)
    return p


def slit_eye(iris, light, rim, side):
    """The burning eye of a dragon, 6 x 4 pixels; side: -1 or 1, its inner corner is the one near the nose."""
    look = pixels_of(("..xxx.", ".xilix", "xiipix", ".xxix."), {"x": rim, "p": rim, "i": iris, "l": light})
    return look if side < 0 else look.transpose(Image.FLIP_LEFT_RIGHT)


def end_dragon():
    """A dragon from the End: black scales, wings that glow like its skies, golden horns, violet fire in its throat."""
    p = Piece(753, "#0c0418")
    spine = [(0, 1.7, -3.4), (0, 1.0, -2.2), (0, 0.4, -0.4), (0, 0.2, 1.6), (0, 0.4, 3.4), (0, 0.6, 4.6)]
    tube(p, "enderscale", spine, [(1.5, 1.6), (2.0, 2.1), (2.2, 2.2), (1.95, 1.95), (1.5, 1.5), (1.0, 1.05)], 10, k=2.2)
    solid(p, (0, 0.6, 0.0), (2.8, 2.8, 6.0))
    tube(p, "enderbelly", [(0, 0.5, -3.9), (0, -0.7, -2.6), (0, -1.35, -0.6), (0, -1.35, 1.4), (0, -0.8, 3.4)], [(0.9, 0.35), (1.25, 0.45), (1.4, 0.5), (1.2, 0.45), (0.6, 0.3)], 8, k=2.4, light=5)
    p.gem((0, 0.35, -4.25), 1.9, (-26, 0, 0), "amethyst", light=15)
    # legs, drawn up in flight
    for x, y, z, k in ((1.7, -0.5, -1.8, 0.9), (1.5, -0.4, 2.8, 1.0)):
        orb(p, "enderscale", (x, y, z), (0.95 * k, 1.3 * k, 1.35 * k), 8, 4, 2.3, turned(24, 0, 0), pair=True)
        tube(p, "enderscale", [(x + 0.2, y - 0.9, z + 0.3), (x + 0.3, y - 1.9, z + 1.0), (x + 0.25, y - 2.4, z + 0.4)], [0.62 * k, 0.5 * k, 0.55 * k], 7, (0, 0, -1), pair=True)
        for i in (-1, 0, 1):
            foot = np.array((x + 0.25 + i * 0.4, y - 2.5, z + 0.1))
            p.horn("gold", (foot, foot + (i * 0.12, -0.35, -0.55), foot + (i * 0.16, -0.95, -0.55)), 0.4, 0.16, 2, True)
    for i, (y, z, h) in enumerate(((3.1, -2.6, 1.2), (2.7, -1.2, 1.5), (2.5, 0.4, 1.6), (2.2, 2.0, 1.4), (2.0, 3.4, 1.1))):
        p.horn(["amethyst", "gold"], ((0, y - 0.4, z), (0, y + h * 0.5, z + 0.35), (0, y + h, z + 1.0)), 0.95, 0.26, 3, flat=0.5, face=(1, 0, 0), light=7)
    # the tail
    p.part = "ogon"
    tail = p.path(((0, 0.6, 4.2), (0, 0.4, 7.0), (0, -1.2, 9.4), (0, -0.2, 12.4), (0, 1.8, 13.6)), 9)
    tube(p, "enderscale", tail, [1.05, 0.95, 0.85, 0.76, 0.66, 0.56, 0.46, 0.38, 0.3, 0.2], 8, k=2.2)
    for i in (1, 3, 5, 7):
        up = unit(np.cross(tail[i + 1] - tail[i - 1], (1, 0, 0)))
        up = up if up[1] > 0 else -up
        p.horn(["amethyst", "gold"], (tail[i] + up * 0.5, tail[i] + up * 1.5 + (0, 0, 0.5)), 0.66 - 0.04 * i, 0.2, 1, flat=0.5, face=(1, 0, 0), light=7)
    end, way = tail[-1], unit(tail[-1] - tail[-2])
    for s in (-1, 1):
        p.horn(["amethyst", "gold"], (end - way * 0.4, end + way * 1.0 + (s * 1.3, 0, 0), end + way * 2.4 + (s * 0.5, 0, 0)), 0.75, 0.2, 3, flat=0.5, face=np.cross(way, (1, 0, 0)), light=9)
    crystal(p, end - way * 0.2, way, 0.55, 2.6, "amethyst", (0, 1, -0.3), light=15, sides=5)
    # neck and head
    p.part = "glowa"
    neck = p.path(((0, 1.5, -2.8), (0, 2.4, -4.6), (0, 5.4, -4.0), (0, 6.6, -5.6)), 6)
    tube(p, "enderscale", neck, [(1.35, 1.4), (1.2, 1.25), (1.1, 1.15), (1.02, 1.08), (1.0, 1.05), (1.0, 1.05), (1.0, 1.0)], 9, (0, 0.5, 1), 2.2)
    for i in (1, 2, 3, 4, 5):
        back = unit(np.cross(neck[i + 1] - neck[i - 1], (1, 0, 0)))
        back = back if back[1] + back[2] > 0 else -back
        p.horn(["amethyst", "gold"], (neck[i] + back * 0.8, neck[i] + back * 1.9 + (0, 0.3, 0)), 0.72, 0.22, 1, flat=0.5, face=(1, 0, 0), light=7)
        p.box("enderbelly", neck[i] - back * 0.98, (1.3, 0.95, 0.42), along(neck[i + 1] - neck[i - 1], back), light=5, edge=0.6)
    head = np.array((0, 7.3, -6.3))
    orb(p, "enderscale", head, (1.6, 1.35, 1.6), 10, 5, 2.5)
    tube(p, "enderscale", [head + (0, 0.1, -1.0), head + (0, -0.05, -2.4), head + (0, -0.2, -3.6), head + (0, -0.25, -4.1)], [(1.35, 0.95), (1.1, 0.72), (0.88, 0.58), (0.6, 0.42)], 9, k=2.7)
    tube(p, "enderscale", [head + (0, -0.95, -0.6), head + (0, -1.35, -2.2), head + (0, -1.5, -3.5)], [(1.1, 0.42), (0.88, 0.32), (0.58, 0.24)], 8, k=2.6, tone=lambda r, i: -0.06)
    p.box("nova", head + (0, -0.9, -2.0), (1.5, 0.3, 2.4), (9, 0, 0), light=15, edge=0)
    for x, z in ((0.72, -3.6), (0.9, -2.9), (1.0, -2.2)):
        p.horn("ivory", (head + (x, -0.62, z), head + (x, -1.15, z)), 0.32, 0.12, 1, True)
        p.horn("ivory", (head + (x * 0.72, -1.3, z), head + (x * 0.72, -0.85, z)), 0.26, 0.1, 1, True)
    for s in (-1, 1):
        p.picture(slit_eye("#ff58ff", "#ffd8ff", "#100318", s), head + (s * 1.4, 0.35, -1.05), (1.5, 1.0, 0.3), (0, -s * 52, s * 8), sides="n", light=15)
        p.horn(["enderscale", "gold"], (head + (s * 0.8, 0.95, -2.2), head + (s * 1.5, 1.2, -1.2), head + (s * 1.9, 1.5, 0.2)), 0.6, 0.24, 3)
    p.horn(["enderscale", "gold", "gold", "bloom"], (head + (0.9, 1.0, 0.4), head + (1.7, 2.6, 1.0), head + (2.4, 3.4, 3.0), head + (2.0, 4.6, 4.8)), 1.05, 0.24, 7, True, ribs=True)
    p.horn(["enderscale", "gold"], (head + (1.4, 0.1, 0.6), head + (2.4, 0.2, 1.6), head + (2.8, 0.9, 3.0)), 0.7, 0.2, 4, True)
    p.box("gold", head + (0, 0.62, -3.35), (0.5, 0.5, 0.9), (16, 0, 45), edge=0.7)
    for x in (0.45,):
        p.box("nova", head + (x, 0.32, -4.0), (0.3, 0.26, 0.24), (0, 0, 0), True, light=13, edge=0)
    # the wings
    p.part = "skrzydlo_p"
    shoulder, elbow, wrist = (1.5, 1.8, -1.6), (4.2, 5.0, -1.4), (7.4, 6.4, -2.2)
    p.horn("enderscale", (shoulder, elbow), 1.3, 1.0, 1, True, tip=False)
    p.horn("enderscale", (elbow, wrist), 1.0, 0.8, 1, True, tip=False)
    p.box("enderscale", elbow, (1.2, 1.2, 1.2), (20, 0, 45), True)
    tones = ("#240a4c", "#5c1ca8", "#b04cf4", "#ffc0ff")
    wing(p, wrist, ((15.6, 8.6, 0.6), (16.4, 3.0, 2.8), (13.2, -1.8, 4.2), (8.4, -3.2, 4.4)), tones, "enderscale", "gold", 0.8, (2.0, -0.6, 2.4), 0.26, "#ffb0ff", bend=0.7, veins=3)
    p.horn(["gold", "bloom"], (wrist, np.array(wrist) + (0.3, 1.3, -0.8), np.array(wrist) + (-0.3, 2.2, -0.9)), 0.8, 0.2, 3, True)
    p.part = "krag"
    light = wings3d_kit.sparkle("#ffffff", "#e070ff")
    for i, (g, r, y) in enumerate(((20, 7.4, 3.6), (100, 8.0, 0.4), (190, 7.6, 5.0), (280, 7.8, 1.6))):
        for turn in (0, 90):
            p.picture(light[i * 2 :] + light[: i * 2], (r * math.sin(math.radians(g)), y, -r * math.cos(math.radians(g))), (2.0, 2.0, 0.0), (0, turn + 45, 0), light=15)
    return p


def kind_ghost():
    """A ghost that lights the way: a small hat, a bow tie, in its hand a lantern with a blue fire, two will-o'-the-wisps."""
    p = Piece(755, "#24487c")
    glow = ("#58c8ff", lambda x, y, z: np.clip((-1.6 - y) * 0.42, 0, 1) * 0.75)
    blush = ("#ff9cc4", lambda x, y, z: np.clip(1.5 - np.hypot((np.abs(x) - 1.75) / 0.6, (y - 1.55) / 0.42), 0, 1) * (z < -1.6))
    rows = [around(y, r, 2.3, 12) for y, r in ((4.9, 0.4), (4.5, 1.7), (3.4, 2.55), (1.8, 2.85), (0.0, 2.7), (-1.8, 2.75))]
    skin(p, "shroud", rows[::-1], span=(0.8, 0.55), paint=coat_of([glow, blush], 220), light=5)
    skin(p, "shroud", [around(-1.8, 2.7, 2.3, 12)[::-1], around(0.2, 0.3, 2.3, 12)[::-1]], span=(0.4, 0.4))
    eyes(p, (1.05, 2.55, -2.62), 1.35, gaze(6, 9, "#3c80d0", "#0c1430"), (0, -14, 0), light=6)
    mouth = pixels_of((".xxxx.", "xxxxxx", "xxxxxx", "xrrrrx", ".xrrx."), {"x": "#0c1430", "r": "#ff6c94"})
    p.picture(mouth, (0, 1.05, -2.86), (0.95, 0.8, 0.16), sides="n", light=4)
    # arms
    for s, hand in ((1, (4.4, 1.4, -1.7)), (-1, (-4.5, 2.3, -0.7))):
        tube(p, "shroud", [(s * 2.3, 1.0, -0.4), (s * 3.5, 0.9, -0.9), hand], [(0.85, 0.85), (0.7, 0.7), (0.55, 0.55)], 7, (0, 1, 0), 2.3, "z", light=5, paint=coat_of([("#58c8ff", lambda x, y, z: np.clip((np.abs(x) - 3.6) * 0.7, 0, 1) * 0.5)], 220))
    # the tail of the sheet
    p.part = "ogon"
    hem = [around(-1.7, 2.72, 2.3, 12), around(-3.4, 2.5, 2.3, 12, (0, 0.4)), around(lambda g: -5.0 - 1.1 * (round(g / 30) % 2), 2.35, 2.3, 12, (0, 1.2))]
    skin(p, "shroud", hem[::-1], span=(0.66, 0.4), paint=coat_of([glow], 220), light=8, sides="ns")
    for i, (x, z, long) in enumerate(((0.0, 1.6, 4.4), (1.2, 0.6, 3.4), (-1.1, 0.8, 3.7))):
        line = p.path(((x, -3.6, z), (x * 1.1, -5.4, z + 0.4), (x * 0.4 + 0.5, -4.6 - long * 0.6, z + 1.0 + 0.4 * i), (x * 0.6 - 0.4, -4.0 - long, z + 1.8)), 5)
        tube(p, "shroud", line, [0.95, 0.85, 0.66, 0.48, 0.3, 0.08], 6, (0, 0, -1), light=9, paint=coat_of([glow], 220))
    p.part = ""
    # a hat, a bow tie
    m = turned(-6, 0, -14)
    at = np.array((-0.7, 4.45, -0.1))
    ring = lambda y, r, n=12: [at + m @ np.array(q) for q in around(y, r, 2.1, n)]  # noqa: E731
    skin(p, "satin", [ring(0.1, 2.1), ring(0.36, 2.05), ring(0.4, 1.2)], lids="", span=(0.7, 0.6))
    plate(p, "satin", ring(0.08, 2.1)[::-1], span=(0.4, 0.4))
    skin(p, "satin", [ring(0.3, 1.2), ring(2.5, 1.4)], lids="z", span=(0.85, 0.5))
    rope(p, "iris", ring(0.62, 1.28), 0.62, 0.34, m[:, 1], closed=True, edge=0.5)
    p.gem(at + m @ (0.2, 0.7, -1.4), 0.95, m, "amethyst", light=12)
    for s in (-1, 1):
        plate(p, "iris", [np.array(q) for q in ((s * 1.35, -0.62, -3.0), (0, -0.1, -3.05), (s * 1.35, 0.62, -3.0))][:: -s], sides="ns", thick=0.3, span=(0.8, 0.5))
    p.box("gold", (0, 0, -3.1), (0.62, 0.62, 0.5), (0, 0, 45), edge=0.7)
    # the lantern
    p.part = "wisi"
    hand = np.array((4.5, 1.3, -2.0))
    rope(p, "copper", (hand + (0, -0.1, 0.6), hand + (0, 0.5, -0.5), hand + (0, 0.4, -1.6)), 0.34, 0.34, (1, 0, 0), edge=0.6)
    top = hand + (0, 0.25, -1.5)
    for y, r, h in ((-0.75, 0.75, 0.34), (-0.42, 0.42, 0.4), (-3.1, 0.95, 0.36)):
        p.round("copper", top + (0, y, 0), r, h)
    for g in range(45, 360, 90):
        k = np.array((math.sin(math.radians(g)), 0, -math.cos(math.radians(g)))) * 0.92
        p.box("copper", top + k + (0, -1.95, 0), (0.24, 2.1, 0.24), (0, -g, 0), edge=0.5)
    rope(p, "copper", (top + (0, -0.2, 0), top + (0, 0.2, 0)), 0.3, 0.3, edge=0.4)
    fire = fox_fire()
    for turn in (0, 90):
        p.picture(fire, top + (0, -1.95, 0), (1.35, 2.0, 0.0), (0, turn + 45, 0), light=15)
    p.part = "krag"
    for i, (g, r, y) in enumerate(((70, 5.6, 3.6), (250, 5.4, -1.4))):
        for turn in (0, 90):
            p.picture(fire[5 + i * 5 :] + fire[: 5 + i * 5], (r * math.sin(math.radians(g)), y, -r * math.cos(math.radians(g))), (1.7, 2.55, 0.0), (0, turn + 45, 0), light=15)
    return p


def pixels_of(rows, colours):
    image = Image.new("RGBA", (max(map(len, rows)), len(rows)), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c in colours:
                image.putpixel((x, y), rgb(colours[c]) + (255,))
    return image


def waterfall(w=8, h=26, frames=8):
    """Water that falls, live frames."""
    rng = np.random.default_rng(5)
    base = rng.random((h, w))
    base = (base + np.roll(base, 1, 0) + np.roll(base, 2, 0)) / 3
    out = []
    for f in range(frames):
        k = np.roll(base, round(f * h / frames), 0)
        image = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        for y in range(h):
            wide = 0.72 + 0.28 * min(1, y / h * 1.6)
            for x in range(w):
                if abs(x + 0.5 - w / 2) <= w / 2 * wide and (y < h - 5 or k[y, x] > 0.42 + 0.05 * (y - h + 5)):
                    v = k[y, x]
                    image.putpixel((x, y), rgb("#ffffff" if v > 0.62 or y > h - 4 else "#a0e4ff" if v > 0.45 else "#48b0f8") + (255,))
        out.append(image)
    return out


def island_whale():
    """A whale that swims through the sky and carries an island: a house, a tree in blossom, a waterfall, clouds around it.
    The stars of its skin shine."""
    p = Piece(757, "#081440")
    pale = ("#dcecff", lambda x, y, z: np.clip((-1.0 - 0.12 * np.abs(z) - y) * 1.4, 0, 1))
    line = [(0, 0.2, -7.4), (0, 0.1, -6.4), (0, 0.0, -4.4), (0, 0.0, -1.6), (0, 0.1, 1.4), (0, 0.4, 4.0), (0, 0.8, 6.0)]
    tube(p, "whale", line, [(1.7, 1.3), (2.9, 2.3), (3.7, 3.0), (3.9, 3.3), (3.3, 2.8), (2.1, 1.9), (1.2, 1.15)], 12, k=2.4, paint=coat_of([pale], 90))
    solid(p, (0, 0, -1.8), (5.0, 4.0, 9.0))
    tube(p, "whalebelly", [(0, -1.2, -7.2), (0, -1.9, -5.8), (0, -2.35, -3.6), (0, -2.55, -1.0), (0, -2.0, 1.6)], [(1.5, 0.4), (2.4, 0.7), (2.85, 0.9), (2.6, 0.85), (1.2, 0.5)], 9, k=2.5)
    for s in (-1, 1):
        smile = [(s * x, y, z) for x, y, z in ((1.2, -0.75, -7.35), (2.6, -0.95, -6.45), (3.45, -0.85, -5.0), (3.75, -0.35, -3.9))]
        rope(p, "inkblack", smile, 0.24, 0.2, (s, 0, -0.6), edge=0)
        look = gaze(7, 7, "#58c0ff")
        p.picture(look, (s * 3.42, 0.35, -5.2), (1.5, 1.5, 0.35), (0, -s * 66, 0), sides="n", light=8)
        orb(p, "rosy", (s * 3.72, -0.15, -4.0), (0.2, 0.42, 0.6), 6, 3, 2.0, turned(0, -s * 8, 0))
    stars = [(3.5, 1.6, -3.4), (3.95, 0.4, -1.8), (3.75, 1.5, -0.2), (3.4, 0.2, 1.5), (2.8, 1.3, 2.8)]
    for a, b in zip(stars, stars[1:]):  # a constellation on its side
        rope(p, "glare", (a, b), 0.12, 0.12, (1, 0, 0), pair=True, light=12, edge=0, ghost=True)
    for q in stars:
        p.box("bloom", q, (0.5, 0.5, 0.5), (45, 0, 45), True, light=15, edge=0)
    # fins and the tail
    p.part = "skrzydlo_p"
    for r, (a, b, k) in enumerate((((3.2, -1.2, -3.2), (5.6, -1.9, -2.2), 1.5), ((5.6, -1.9, -2.2), (7.8, -2.3, 0.0), 1.05), ((7.8, -2.3, 0.0), (9.0, -2.2, 2.2), 0.45))):
        tube(p, "whale", [a, b], [(k, 0.42), ((1.05, 0.45, 0.08)[r], (0.36, 0.26, 0.08)[r])], 8, (0, 1, 0), 2.2, "a" if r == 0 else "", pair=True, paint=coat_of([("#dcecff", lambda x, y, z: (y < -1.55 - 0.14 * np.abs(x)) * 1.0)], 90))
    p.part = "ogon"
    tube(p, "whale", [(0, 0.8, 5.6), (0, 1.2, 7.4), (0, 1.8, 9.2)], [(1.25, 1.2), (0.8, 0.75), (0.5, 0.42)], 9, k=2.3, lids="")
    tube(p, "whale", [(0.1, 1.8, 9.0), (2.0, 2.2, 9.7), (3.9, 2.5, 11.4), (4.6, 2.6, 12.6)], [(0.95, 0.34), (1.1, 0.32), (0.72, 0.22), (0.08, 0.06)], 7, (0, 1, 0), 2.2, "", pair=True)
    # the island
    p.part = ""
    ground = [around(y, r, 2.5, 12, (0, z), long=1.35) for y, r, z in ((2.2, 2.5, -1.6), (3.0, 3.0, -1.6), (3.7, 3.15, -1.6))]
    skin(p, "umber", ground, span=(0.7, 0.4))
    skin(p, "moss", [around(3.6, 3.3, 2.5, 12, (0, -1.6), long=1.35), around(4.15, 3.05, 2.5, 12, (0, -1.6), long=1.35), around(4.45, 1.4, 2.5, 12, (0, -1.6), long=1.35)], lids="z", span=(0.9, 0.6))
    for i in range(9):
        a = 2 * math.pi * i / 9
        p.box("moss", (math.sin(a) * 3.1, 3.35, -1.6 - math.cos(a) * 4.2), (1.0, 1.0 + 0.5 * (i % 2), 0.8), (0, -math.degrees(a), 0), edge=0.5)
    cabin(p, (1.05, 4.3, -3.2), 0.92, turned(0, 24, 0))
    trunk = [(-1.0, 4.2, -0.6), (-1.2, 5.6, -0.5), (-0.7, 6.9, -0.7), (-0.9, 7.6, -0.6)]
    tube(p, "branch", trunk, [0.52, 0.4, 0.34, 0.24], 6, (0, 0, -1))
    for at, r in (((-0.9, 8.6, -0.6), 1.75), ((-2.2, 7.9, -0.2), 1.25), ((0.4, 8.0, -1.0), 1.3), ((-0.8, 8.0, 0.8), 1.15)):
        orb(p, "blossoms", at, (r, r * 0.8, r), 8, 4, 2.2, span=(0.86, 0.5))
    fall = waterfall()
    p.box("glare", (-2.35, 4.15, -3.0), (1.7, 0.3, 1.5), (0, 30, 0), light=9, edge=0.2)
    p.picture(fall, (-3.62, 1.9, -3.9), (1.7, 4.6, 0.0), turned(0, 62, 0), sides="ns", light=9)
    for x, z in ((2.3, 0.4), (1.6, 1.2)):
        p.box("umber", (x, 4.4, z), (0.9, 0.7, 0.8), (0, 30 * x, 0), edge=0.7)
    p.part = "krag"
    for at, r in (((6.2, 3.6, -3.6), 1.0), ((-6.4, 5.2, 0.6), 1.2), ((1.8, 6.6, 6.0), 0.9)):
        cloud(p, at, r)
    return p


def ice_dragon():
    """A dragon of the oldest ice: wings of cut crystal, a mane of snow, a crown of icicles, snowflakes that dance around it."""
    p = Piece(759, "#0c2468")
    spine = [(0, 2.2, -3.0), (0, 1.2, -2.0), (0, 0.3, -0.4), (0, 0.1, 1.6), (0, 0.5, 3.4), (0, 1.0, 4.8)]
    tube(p, "glacierscale", spine, [(1.25, 1.35), (1.75, 1.85), (1.95, 1.95), (1.7, 1.7), (1.3, 1.3), (0.9, 0.9)], 10, k=2.2)
    solid(p, (0, 0.6, 0.2), (2.4, 2.4, 5.6))
    tube(p, "rime", [(0, 1.0, -3.5), (0, -0.3, -2.3), (0, -1.1, -0.5), (0, -1.15, 1.4), (0, -0.5, 3.4)], [(0.75, 0.32), (1.05, 0.4), (1.2, 0.45), (1.0, 0.4), (0.5, 0.26)], 8, k=2.4)
    for x, y, z, k in ((1.45, -0.3, -1.6, 0.86), (1.3, -0.2, 2.8, 0.95)):
        orb(p, "glacierscale", (x, y, z), (0.85 * k, 1.2 * k, 1.25 * k), 8, 4, 2.3, turned(24, 0, 0), pair=True)
        tube(p, "glacierscale", [(x + 0.2, y - 0.8, z + 0.3), (x + 0.3, y - 1.8, z + 1.0), (x + 0.25, y - 2.3, z + 0.4)], [0.56 * k, 0.45 * k, 0.5 * k], 7, (0, 0, -1), pair=True)
        for i in (-1, 0, 1):
            foot = np.array((x + 0.25 + i * 0.36, y - 2.4, z + 0.1))
            p.horn("ice", (foot, foot + (i * 0.12, -0.35, -0.5), foot + (i * 0.16, -0.95, -0.5)), 0.38, 0.14, 2, True, light=8)
    tones = ("#1c5cd0", "#5cb4ff", "#d0f4ff", "#ffffff")
    for i, (y, z, h) in enumerate(((3.0, -1.6, 1.9), (2.5, -0.3, 2.3), (2.3, 1.1, 2.4), (2.2, 2.6, 2.0), (2.2, 4.0, 1.6))):
        crystal(p, (0, y - 0.7, z), (0.0, 1, 0.55), 0.5, h + 0.5, "icicle", (1, 0, 0), light=12, sides=5)
    # the mane of snow
    for r, n, y, z, long in ((1.25, 9, 2.5, -2.6, 2.5), (1.15, 8, 3.2, -3.1, 2.1)):
        m = along((0, 0.75, -0.8))
        for i in range(n):
            a = 2 * math.pi * (i + 0.5 * (n == 8)) / n
            out = m @ np.array((math.sin(a), 0, -math.cos(a)))
            p.slice(lock(1.6, long, ("#78c0ff", "#d8f2ff", "#ffffff")), np.array((0, y, z)) + out * r, out * 0.8 + (0, -0.5, 0.7), out + (0, 0.5, 0), 0.0, sides="ns", light=8)
    # the tail with a blade
    p.part = "ogon"
    tail = p.path(((0, 0.9, 4.4), (0, 1.6, 7.0), (0, -0.8, 9.6), (0, -1.2, 12.0), (0, 1.0, 14.0)), 9)
    tube(p, "glacierscale", tail, [0.95, 0.88, 0.8, 0.7, 0.6, 0.5, 0.42, 0.34, 0.26, 0.18], 8, k=2.2)
    for i in (1, 3, 5, 7):
        up = unit(np.cross(tail[i + 1] - tail[i - 1], (1, 0, 0)))
        up = up if up[1] > 0 else -up
        crystal(p, tail[i] + up * 0.2, up + (0, 0, 0.5), 0.4 - 0.03 * i, 1.9 - 0.12 * i, "icicle", (1, 0, 0), light=12, sides=5)
    end, way = tail[-1], unit(tail[-1] - tail[-2])
    for side, long in ((0, 3.8), (0.62, 2.9), (-0.62, 2.9)):
        crystal(p, end - way * 0.3, way + np.array((side, 0, 0)), 0.55, long, "icicle", np.cross(way, (1, 0, 0)), light=13, sides=5)
    # neck and head
    p.part = "glowa"
    neck = p.path(((0, 2.0, -2.6), (0, 3.2, -4.4), (0, 5.8, -3.6), (0, 7.0, -5.2)), 6)
    tube(p, "glacierscale", neck, [(1.15, 1.2), (1.02, 1.08), (0.95, 1.0), (0.9, 0.95), (0.88, 0.92), (0.88, 0.92), (0.88, 0.9)], 9, (0, 0.5, 1), 2.2)
    for i in (2, 3, 4, 5):
        back = unit(np.cross(neck[i + 1] - neck[i - 1], (1, 0, 0)))
        back = back if back[1] + back[2] > 0 else -back
        for s in (-1, 1):
            p.slice(lock(1.2, 1.9, ("#78c0ff", "#d8f2ff", "#ffffff")), neck[i] + back * 0.7 + (s * 0.3, 0, 0), back + (s * 0.55, 0.25, 0.2), (s, 0.3, -0.2), 0.0, sides="ns", light=8)
    head = np.array((0, 7.7, -5.9))
    orb(p, "glacierscale", head, (1.45, 1.25, 1.5), 10, 5, 2.5)
    tube(p, "glacierscale", [head + (0, 0.05, -0.9), head + (0, -0.1, -2.2), head + (0, -0.25, -3.3), head + (0, -0.3, -3.8)], [(1.2, 0.86), (0.95, 0.64), (0.72, 0.5), (0.48, 0.36)], 9, k=2.7)
    tube(p, "rime", [head + (0, -0.85, -0.5), head + (0, -1.15, -2.0), head + (0, -1.25, -3.1)], [(0.95, 0.36), (0.74, 0.28), (0.48, 0.2)], 8, k=2.6)
    p.box("glare", head + (0, -0.78, -1.9), (1.2, 0.24, 2.0), (6, 0, 0), light=15, edge=0)
    for x, z in ((0.6, -3.2), (0.76, -2.5), (0.86, -1.9)):
        p.horn("ice", (head + (x, -0.58, z), head + (x, -1.1, z)), 0.28, 0.1, 1, True, light=8)
    for s in (-1, 1):
        p.picture(slit_eye("#28e8ff", "#e0ffff", "#04103c", s), head + (s * 1.26, 0.32, -0.95), (1.5, 1.0, 0.3), (0, -s * 52, s * 8), sides="n", light=15)
    for (x, y, z), way, long in (((0.55, 0.9, -0.1), (0.25, 1, 0.45), 3.4), ((1.05, 0.7, 0.2), (0.65, 1, 0.85), 2.9), ((1.2, 0.2, 0.5), (0.95, 0.4, 1.1), 2.4), ((1.1, -0.4, 0.6), (0.8, -0.35, 1.1), 1.8)):
        for s in (-1, 1):
            crystal(p, head + (s * x, y, z), (s * way[0], way[1], way[2]), 0.42, long, "icicle", light=13, sides=5)
    crystal(p, head + (0, 0.9, -0.7), (0, 1, 0.2), 0.42, 2.4, "icicle", light=13, sides=5)
    # the wings
    p.part = "skrzydlo_p"
    shoulder, wrist = np.array((1.3, 1.8, -1.2)), np.array((5.6, 5.6, -1.2))
    p.horn(["glacierscale", "ice"], (shoulder, (3.2, 4.4, -1.4), wrist), 1.15, 0.85, 4, True, tip=False)
    for i, (a, long, wide) in enumerate(((34, 11.0, 2.0), (18, 11.6, 2.2), (2, 11.0, 2.2), (-15, 9.8, 2.1), (-33, 8.4, 2.0), (-52, 6.8, 1.8))):
        way = turned(0, 0, a) @ np.array((1.0, 0, 0)) + (0, 0, 0.12 + 0.05 * i)
        shard(p, wrist + (-0.55 * i, -0.5 * i, 0.14 * i), way, long, wide, tones, (0, 0, 1), light=11, pair=True, core=i in (0, 2), thick=0.4, sides="nsewu" if i < 3 else "ns")
    for i, (a, long) in enumerate(((24, 5.2), (4, 5.4), (-18, 5.0), (-42, 4.4))):
        way = turned(0, 0, a) @ np.array((1.0, 0, 0)) + (0, 0, 0.1)
        shard(p, wrist + (-0.6 * i - 0.2, -0.55 * i - 0.1, -0.5), way, long, 1.5, ("#5cb4ff", "#b0e8ff", "#ffffff", "#ffffff"), (0, 0, 1), light=13, pair=True, core=False, thick=0.0, sides="ns")
    p.horn(["ice", "glare"], (wrist, wrist + (0.2, 1.4, -0.6), wrist + (-0.5, 2.3, -0.7)), 0.8, 0.18, 3, True, light=10)
    p.part = "krag"
    flake = snowflake(11)
    for i, (g, r, y, size) in enumerate(((20, 7.0, 4.0, 2.2), (110, 7.6, 0.6, 1.8), (200, 7.2, 5.4, 1.6), (290, 7.4, 2.0, 2.0))):
        for turn in (0, 90):
            p.picture(flake, (r * math.sin(math.radians(g)), y, -r * math.cos(math.radians(g))), (size, size, 0.0), (0, turn + 45, 12 * i), light=15)
    return p


PIECES = {
    "latajacy_ghast": (balloon_ghast, "pet"),
    "latajacy_smok": (end_dragon, "pet"),
    "latajacy_duszek": (kind_ghost, "pet"),
    "latajacy_wieloryb": (island_whale, "pet"),
    "latajacy_lodowy_smok": (ice_dragon, "pet"),
}
JOINTS = {
    "latajacy_ghast": {"wisi": ("swing", (0, -2.6, 0)), "kosz": ("swing", (0, -2.6, 0))},
    "latajacy_smok": {"glowa": ("head", (0, 1.5, -2.8)), "skrzydlo_p": ("wing_p", (1.5, 1.8, -1.0)), "ogon": ("tail", (0, 0.6, 4.4)), "krag": ("orbit", (0, 2.0, 0))},
    "latajacy_duszek": {"ogon": ("tail", (0, -1.6, 0)), "wisi": ("swing", (4.5, 1.4, -2.0)), "krag": ("orbit", (0, 0, 0))},
    "latajacy_wieloryb": {"skrzydlo_p": ("wing_p", (3.2, -1.2, -2.8)), "ogon": ("fluke", (0, 0.8, 5.8)), "krag": ("orbit", (0, 4.0, 0))},
    "latajacy_lodowy_smok": {"glowa": ("head", (0, 2.0, -2.6)), "skrzydlo_p": ("wing_p", (1.3, 1.8, -1.0)), "ogon": ("tail", (0, 0.9, 4.6)), "krag": ("orbit", (0, 2.0, 0))},
}
SIZES = {"latajacy_ghast": 1.05, "latajacy_smok": 1.12, "latajacy_duszek": 0.92, "latajacy_wieloryb": 1.1, "latajacy_lodowy_smok": 1.1}
