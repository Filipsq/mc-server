"""Ears, hoods, a fox mask and hair for the head (tools: gear3d_beasts.py, gear3d_form.py)."""

import math

import numpy as np
from PIL import Image

import wings3d_kit
from gear3d_beasts import coat_of, ear, eyes, gaze, lock, orb, snout, spot, tube, whiskers
from gear3d_form import around, evenly, plate, rope, skin, solid, squircle
from gear3d_kit import GRAINS, MATERIALS, Piece, along, mix, ramp, rgb, turned, unit
from gear3d_parts import flower, outlined, plume, star


def _curls(v, w, h, rnd, side):
    """Curly hair: small bent strokes in all directions."""
    out = v.copy()
    for _ in range(max(1, w * h // 7)):
        x, y, turn = rnd.uniform(0, w), rnd.uniform(0, h), rnd.uniform(0, 6.3)
        shade = rnd.choice((-0.16, -0.1, 0.1, 0.15))
        for k in range(5):
            a = turn + k * 0.8
            u, t = int(x + 1.35 * math.cos(a)), int(y + 1.35 * math.sin(a))
            if 0 <= u < w and 0 <= t < h:
                out[t, u] = v[t, u] + shade
    return out


GRAINS["curls"] = _curls
MATERIALS.update({
    "afro": (("#1c0c08", "#341a10", "#54301c", "#7a4a2c", "#a46c44", "#d49c6c"), "curls", 0.2, 0.2),
    "clay": (("#6c6480", "#a098b8", "#d4d0e4", "#f4f2fc", "#ffffff", "#ffffff"), "plain", 0.18, 0.4),
    "jade": (("#083c1c", "#0e6028", "#189038", "#2cc04c", "#70e878", "#d0ffc0"), "scales", 0.22, 0.4),
    "underjade": (("#0c2c14", "#164420", "#24602c", "#38803c", "#58a454", "#90d080"), "plain", 0.24, 0.3),
    "horn": (("#6c3c08", "#a86410", "#e09820", "#ffc848", "#ffe898", "#ffffff"), "laced", 0.24, 0.5),
    "bamboo": (("#2c5c10", "#48841c", "#6cb02c", "#94d448", "#c4f07c", "#f4ffd0"), "lacquer", 0.2, 0.6),
    "ribbon": (("#8c0c3c", "#c41858", "#f03078", "#ff6098", "#ff9cc0", "#ffe0ec"), "cloth", 0.2, 0.6),
    "plush": (("#7c7484", "#aca4b4", "#d8d2dc", "#f4f0f4", "#ffffff", "#ffffff"), "fur", 0.18, 0.3),
    "band": (("#101018", "#1c1c28", "#2c2c3c", "#404054", "#60607c", "#a0a0c0"), "lacquer", 0.2, 0.6),
})
DARK = "#0c0814"


def hair_band(p, mat="band", z=0.0, wide=1.7):
    """A band over the head from ear to ear."""
    line = ((4.75, 4.6), (4.75, 7.6), (3.6, 8.65), (1.2, 8.85), (-1.2, 8.85), (-3.6, 8.65), (-4.75, 7.6), (-4.75, 4.6))
    for (x, y), (x1, y1) in zip(line, line[1:]):
        way = np.array((x1 - x, y1 - y, 0.0))
        m = along(way, np.cross(way, (0, 0, 1)))
        p.box(mat, ((x + x1) / 2, (y + y1) / 2, z), (wide, float(np.linalg.norm(way)) + 0.3, 0.7), m, edge=0.4)


def bow(p, at, m, mat, size=1.0, gem="gold"):
    """A ribbon tied to a bow, its front looks along -z of m."""
    at = np.array(at, float)

    def place(x, y, z):
        return at + m @ np.array((x, y, z)) * size

    for s in (-1, 1):
        loop = [[place(s * x, y * k, z) for y in (-1, 1)] for x, k, z in ((0.3, 0.45, -0.3), (1.6, 1.0, -0.75), (2.7, 1.45, -0.35), (2.7, 1.45, 0.15), (1.5, 0.95, 0.45), (0.3, 0.45, 0.2))]
        skin(p, mat, loop if s > 0 else [r[::-1] for r in loop], False, thick=0.25 * size, sides="ns", span=(0.7, 0.58))
        rope(p, mat, [r[1] for r in loop[:4]], 0.35 * size, 0.35 * size, m @ (0, 1, 0), edge=0.4, ghost=True)
        rope(p, mat, [r[0] for r in loop[:4]], 0.35 * size, 0.35 * size, m @ (0, 1, 0), edge=0.4, ghost=True)
        tail = [place(*q) for q in ((s * 0.2, -0.2, 0.1), (s * 0.8, -1.7, -0.1), (s * 1.5, -3.2, 0.2))]
        for i, (a, b) in enumerate(zip(tail, tail[1:])):
            p.box(mat, (a + b) / 2, ((0.9 + 0.35 * i) * size, float(np.linalg.norm(b - a)) + 0.15, 0.28 * size), along(b - a, m @ (0, 0, -1)), edge=0.4)
    p.box(gem, place(0, 0, -0.35), (1.0 * size, 1.15 * size, 0.8 * size), m, edge=0.8)


def bell(p, at, r):
    at = np.array(at, float)
    p.round("gold", at, r, r * 1.5)
    p.box("gold", at + (0, r * 0.9, 0), (r * 0.7, r * 0.6, r * 0.7))
    p.box("inkblack", at + (0, -r * 0.4, -r * 0.92), (r * 0.3, r * 0.8, 0.2))
    p.box("inkblack", at + (0, -r * 0.1, -r * 0.92), (r * 1.1, r * 0.25, 0.2))


def cat_ears():
    """Ears of a white cat on a band, with a bow of ribbon and two golden bells."""
    p = Piece(401, "#40304c")
    hair_band(p, "ribbon")
    m = ear(p, "snowy", "rosy", (2.75, 8.7, 0.3), (0.38, 1, 0.05), 4.1, 5.2, 1.6, (-0.14, 0, -1), 0.6, True, tuft=("#ffc8dc", "#fff0f6", "#ffffff"))
    for s in (-1, 1):
        for x, y, w, l in ((-1.7, 0.3, 1.5, 1.6), (1.7, 0.4, 1.5, 1.6), (0, 0.1, 2.4, 1.5)):  # fur around their roots
            at = np.array((s * 2.75, 8.8, 0.0)) + (s * x, 0, -0.55)
            p.slice(lock(w, l, ("#d8dcf0", "#ffffff", "#ffffff")), at + (0, y * 0.4, 0), (s * x * 0.22, 1, -0.25), (0, 0.1, -1), 0.0, sides="ns")
    bow(p, (-2.7, 9.7, -2.0), turned(8, 14, 10), "ribbon", 1.15)
    bell(p, (2.75, 9.5, -1.7), 0.95)
    light = wings3d_kit.sparkle("#ffffff", "#ff9cc8")
    for i, at in enumerate(((5.6, 13.6, -1.6), (-5.4, 11.4, -2.0))):
        p.picture(light[i * 4 :] + light[: i * 4], at, (1.9, 1.9, 0.0), light=15)
    del m
    return p


def bunny_ears():
    """Long ears of a rabbit, one of them folded, with a wreath of flowers and a carrot stuck behind it."""
    p = Piece(403, "#40304c")
    hair_band(p, "plush")

    def long_ear(spine, wide, face):
        """An ear along a bent line: a soft back and a pink hollow. face: where the hollow looks at its root."""
        spine = [np.array(q, float) for q in spine]
        n = len(spine) - 1
        backs, fronts, rims = [], [], ([], [])
        for i, at in enumerate(spine):
            t = i / n
            way = unit(spine[min(i + 1, n)] - spine[max(i - 1, 0)])
            side = unit(np.cross(way, face))
            front = unit(np.cross(side, way))
            half = wide * (0.62 + 0.55 * math.sin(math.pi * min(1, t * 1.05)) - 0.45 * t**5)
            if i == n:
                half = 0.35
            backs.append([at + side * half * u - front * 0.75 * math.cos(u * math.pi / 2) for u in (-1, -0.5, 0, 0.5, 1)])
            fronts.append([at + side * half * u * 0.86 - front * 0.12 * math.cos(u * math.pi / 2) for u in (1, 0, -1)])
            rims[0].append(at - side * half)
            rims[1].append(at + side * half)
        skin(p, "plush", backs, False, span=(0.7, 0.55))
        skin(p, "rosy", fronts, False, span=(0.8, 0.5), light=3)
        for i, (a, b) in enumerate(zip(rims[0] + rims[1][::-1], (rims[0] + rims[1][::-1])[1:])):
            p.box("plush", (a + b) / 2, (0.6, float(np.linalg.norm(b - a)) + 0.25, 0.65), along(b - a, face), edge=0.3, ghost=True)

    long_ear(p.path(((2.3, 8.6, 0.6), (2.8, 13.0, 1.2), (3.9, 17.0, 1.4), (4.6, 20.4, 0.6)), 7), 1.75, (0.12, 0, -1))
    long_ear(p.path(((-2.3, 8.6, 0.6), (-2.5, 15.4, 1.6), (-4.4, 19.4, 0.6), (-7.4, 15.0, -1.4), (-8.0, 13.0, -1.8)), 8), 1.75, (-0.15, 0, -1))
    # the wreath
    ring = around(8.6, 4.9, 5, 32)
    rope(p, "bamboo", evenly(ring, 20), 0.55, 0.55, closed=True, edge=0.3)
    sorts = (("#e84c88", "#ff86b4", "#ffd8e8"), ("#e8e8ff", "#ffffff", "#ffffff"), ("#f0a020", "#ffd040", "#fff4b0"), ("#8058f0", "#ac8cff", "#e4d8ff"))
    for i, at in enumerate(evenly(ring, 14, 0.5)):
        out = unit((at[0], 2.2, at[2]))
        if i % 7 != 6:
            flower(p, at + out * 0.45, 2.5 if i % 2 else 3.0, out, sorts[i % 4], ("#ffd040", "#e08818"), 5, 18, spin=i * 47, light=3)
        way = unit(np.cross(out, (0, 1, 0))) * (-1) ** i + (0, 0.5, 0)
        p.slice(plume(p.rnd, 2.4, 1.3, ("#1c7a30", "#40b850", "#a0e868"), "#0c3414", "#f4ffb8", slits=0, blunt=1.1), at + out * 0.2, way, out, 0.0, sides="ns", lift=12)
    # the carrot
    spine = [(4.4, 6.0, -4.6), (4.9, 7.6, -4.4), (5.3, 9.2, -3.9), (5.6, 10.5, -3.4)]
    tube(p, "carrot", spine, [0.18, 0.75, 1.05, 0.8], 7, (0, 0, -1), lids="z", tone=lambda r, i: 0.1 * (-1) ** (r + i))
    for way in ((0.2, 1, -0.4), (0.9, 1, 0.2), (0.1, 1, 0.7)):
        p.slice(plume(p.rnd, 3.4, 1.5, ("#1c7a30", "#40b850", "#a0e868"), "#0c3414", "#f4ffb8", slits=3), (5.65, 10.4, -3.35), way, (0.3, 0, -1), 0.0, sides="ns", lift=16)
    return p


MATERIALS["carrot"] = (("#a83c04", "#e06008", "#ff8418", "#ffa440", "#ffcc88", "#fff0d8"), "laced", 0.2, 0.3)


def hood(p, mat, lining, trim, paint=None, top=11.4, wide=5.35, open_=52, low=-1.6):
    """A hood around the head, open at the face: returns ring(g, y), a place on it."""
    more = {"paint": paint} if paint else {}
    part = (open_, 360 - open_)
    lower = [around(y, r, k, 14, part=part) for y, r, k in ((low, wide + 0.35, 4.6), (1.4, wide + 0.05, 5), (4.2, wide + 0.05, 5.2), (6.7, wide, 5.2))]
    skin(p, mat, lower, False, span=(0.6, 0.42), **more)
    dome = ((6.7, wide, 5.2), (8.6, wide - 0.12, 4.6), (10.2, wide - 0.85, 3.6), (top - 0.35, wide - 2.3, 2.8), (top, wide - 4.0, 2.2))
    skin(p, mat, [around(y, r, k, 16) for y, r, k in dome], span=(0.74, 0.58), lids="z", **more)
    solid(p, (0, 8.4, 0), (8.6, 2.6, 8.6))
    # the lining and the edge of the opening
    skin(p, lining, [[(x * 0.93, y, z * 0.93) for x, y, z in ring[::-1]] for ring in (around(low, wide, 4.6, 14, part=part), around(6.7, wide, 5.2, 14, part=part))], False, span=(0.3, 0.3))
    a, b = lower[0], lower[-1]
    del b
    edge = [ring[0] for ring in lower] + [q for q in around(6.75, wide, 5.2, 8, part=(-open_, open_))][::-1][1:-1] + [ring[-1] for ring in lower[::-1]]
    rope(p, trim, edge, 1.0, 1.0, (0, 0, -1), edge=0.4)
    rope(p, trim, a, 1.0, 0.8, (0, 1, 0), edge=0.4)
    return edge


def cat_hood():
    """A hood that is a grey tabby cat: ears, green eyes, a nose with whiskers and a collar with a bell and a golden fish."""
    p = Piece(409, "#141824")
    stripes = [("#2c3044", lambda x, y, z: ((np.sin(y * 2.4 + np.abs(x) * 0.5) > 0.5) & (np.abs(x) > 2.6) & (z > -4.6)) * 0.85),
               ("#2c3044", lambda x, y, z: ((y > 9.6) & (np.abs(np.abs(x) - 1.1) < 0.35) & (z < 3.5)) * 0.85),
               ("#2c3044", lambda x, y, z: ((y > 10) & (np.abs(x) < 0.3)) * 0.85),
               ("#f4f6ff", lambda x, y, z: ((y < 8.2) & (y > 6.4) & (np.abs(x) < 2.6) & (z < -4)) * 1.0)]
    hood(p, "ashen", "rosy", "snowy", coat_of(stripes))
    snout(p, "snowy", (0, 7.9, -5.5), (1.2, 0.85, 0.75), "rosy", (1.0, 0.6, 0.6))
    eyes(p, (2.5, 9.15, -5.15), 2.3, gaze(9, 8, "#78f050", "#142010", slit=True), (-12, -14, 0), light=8)
    whiskers(p, (1.9, 7.9, -6.0), 3.4)
    ear(p, "ashen", "rosy", (3.0, 10.4, 0.4), (0.42, 1, 0.05), 3.6, 4.0, 1.5, (-0.14, 0, -1), 0.6, True, tuft=("#c8d0e8", "#ffffff", "#ffffff"))
    for way, at in (((1, -0.5, -0.1), (5.2, 7.6, -3.6)), ((1, -0.95, -0.1), (5.1, 6.2, -3.8))):
        p.slice(lock(2.0, 2.0, ("#8890b0", "#c0c8e0", "#ffffff"), 2), at, way, (0, 0.2, -1), 0.0, sides="ns", pair=True)
    # the collar
    ring = around(-1.5, 5.75, 4.2, 24)
    rope(p, "berry", evenly(ring, 20), 1.1, 0.7, closed=True, edge=0.4)
    for at in evenly(ring, 10, 0.5):
        out = unit((at[0], 0, at[2]))
        p.box("gold", at + out * 0.3, (0.7, 0.7, 0.7), along((0, 1, 0), out) @ turned(0, 0, 45), edge=0.8)
    bell(p, (0, -2.4, -6.1), 1.25)
    return p


def bamboo(p, spots, r=0.75, leaves=()):
    """A stalk of bamboo with knots and leaves."""
    spots = [np.array(q, float) for q in spots]
    for a, b in zip(spots, spots[1:]):
        tube(p, "bamboo", [a, b], [r, r], 6, (0, 0, 1), lids="az")
        p.round("bamboo", b, r * 1.2, 0.4, along(b - a, (0, 0, 1)), tone=0.2)
    for at, way in leaves:
        p.slice(plume(p.rnd, 3.0, 1.2, ("#2c7c18", "#58b030", "#b4f068"), "#143808", "#f4ffb8", slits=0, blunt=1.0), at, way, (0, 0.6, -1), 0.0, sides="ns", lift=12)


def panda_hood():
    """A hood that is a panda chewing bamboo: round black ears, black patches around shining eyes."""
    p = Piece(419, "#1c1824")
    marks = [("#1c1c28", lambda x, y, z: np.where((((np.abs(x) - 2.5) * 0.8 + (y - 9.0) * 0.45) / 1.35) ** 2 + (((np.abs(x) - 2.5) * 0.45 - (y - 9.0) * 0.9) / 1.0) ** 2 < 1, 1.0, 0.0) * (z < -3)),
             ("#1c1c28", lambda x, y, z: ((y < 0.6)) * 1.0)]
    hood(p, "plush", "inky", "inky", coat_of(marks))
    snout(p, "plush", (0, 8.0, -5.5), (1.15, 0.9, 0.85), "inkblack", (1.2, 0.75, 0.6))
    eyes(p, (2.3, 9.1, -5.1), 1.5, gaze(6, 7, "#7c5030"), (-14, -14, 0))
    for s in (-1, 1):  # round ears
        m = along((s * 0.6, 1, 0), (0, 0, -1))
        orb(p, "inky", (s * 3.9, 11.3, 0.4), (1.9, 1.8, 1.0), 10, 5, 2.3, m)
        plate(p, "ashen", [np.array((s * 3.9, 11.4, -0.75)) + m @ np.array((math.cos(a) * 1.05, math.sin(a) * 1.0, 0)) * (1, 1, 1) for a in np.linspace(0, -2 * math.pi, 9, False)], tone=-0.2)
    bamboo(p, ((-5.6, 6.6, -6.4), (-2.9, 6.9, -6.6), (0.1, 7.2, -6.7), (3.0, 7.4, -6.6), (5.4, 7.5, -6.4)), 0.5,
           (((5.2, 7.7, -6.4), (1, 0.8, 0)), ((3.2, 7.7, -6.6), (0.6, 1, -0.2)), ((-5.4, 6.8, -6.4), (-1, 0.5, 0.1)), ((5.3, 7.4, -6.4), (1, -0.4, 0.1))))
    # black paws hold on to the collar, a green scarf of leaves
    for s in (-1, 1):
        orb(p, "inky", (s * 3.9, 0.2, -5.0), (1.25, 1.5, 1.1), 8, 4, 2.6, turned(0, 0, s * 12))
        for x, y in ((-0.65, 0.35), (0, 0.6), (0.65, 0.35)):
            p.box("rosy", (s * 3.9 + x, 0.2 + y, -6.05), (0.42, 0.42, 0.25), (0, 0, 45), edge=0)
        p.box("rosy", (s * 3.9, -0.35, -6.1), (0.95, 0.75, 0.25), edge=0)
    ring = around(-1.4, 5.8, 4.2, 24)
    for i, at in enumerate(evenly(ring, 18)):
        out = unit((at[0], 0, at[2]))
        way = unit(np.cross(out, (0, 1, 0))) * (1 if i % 2 else -1) + (0, -0.35, 0)
        p.slice(plume(p.rnd, 3.0, 1.5, ("#1c6c1c", "#48a830", "#b4f068"), "#143808", "#f4ffb8", slits=0, blunt=1.1), at + out * 0.25, way, out, 0.0, sides="ns", lift=10)
    bell(p, (0, -2.2, -6.3), 0.95)
    return p


def dragon_hood():
    """A hood that is a green dragon: golden horns, a crest of fins down the neck, glowing eyes and teeth over the brow."""
    p = Piece(421, "#04180c")
    belly = [("#ffe08c", lambda x, y, z: ((y < 8.1) & (np.abs(x) < 3.0) & (z < -4.4)) * 0.0)]
    hood(p, "jade", "underjade", "horn", coat_of(belly), top=11.6)
    # the upper jaw stands out over the brow
    jaw = [around(y, r, 3.2, 8, (0, z), w, 1.0, (-90, 90)) for y, r, z, w in ((7.2, 2.6, -4.9, 1.45), (8.2, 2.9, -4.9, 1.4), (9.3, 2.3, -4.7, 1.35), (10.2, 0.9, -4.0, 1.6))]
    skin(p, "jade", jaw, False, span=(0.78, 0.5))
    plate(p, "underjade", [(q[0], 7.2, q[2]) for q in jaw[0]], span=(0.4, 0.4))
    solid(p, (0, 8.3, -5.6), (5.4, 1.4, 2.6))
    for s in (-1, 1):
        p.box("inkblack", (s * 1.1, 9.0, -7.35), (0.8, 0.5, 0.4), (-20, 0, s * -14))
        p.box("jade", (s * 1.15, 9.45, -7.1), (1.4, 0.6, 1.1), (-24, 0, s * -10), tone=0.2)
    for x, z, long in ((0.7, -7.55, 1.0), (1.9, -7.35, 1.5), (3.0, -6.5, 1.1), (3.7, -5.6, 0.9)):
        p.horn("ivory", ((x, 7.35, z), (x, 7.35 - long * 0.6, z - 0.05), (x * 0.99, 7.3 - long, z + 0.1)), 0.7, 0.24, 2, True, face=(0, 0, -1))
    glow = gaze(7, 6, "#ffd020", "#3c1800", slit=True)
    eyes(p, (2.75, 9.7, -5.1), 1.8, glow, (-18, -24, 0), light=14)
    for s in (-1, 1):  # brows
        p.horn("jade", ((s * 1.2, 10.4, -5.6), (s * 2.6, 11.0, -5.2), (s * 4.6, 11.6, -3.6)), 0.9, 0.5, 4, face=(0, 0, -1), ribs=False)
    # horns, fins at the cheeks, the crest
    p.horn("horn", ((2.6, 10.8, -0.8), (4.6, 13.2, -0.6), (5.4, 15.6, 2.2), (4.6, 17.4, 5.0)), 2.0, 0.5, 8, True, ribs=True)
    p.horn("horn", ((4.4, 9.4, 0.6), (6.6, 10.2, 1.4), (7.8, 11.8, 3.4)), 1.2, 0.35, 4, True)
    for s in (-1, 1):
        root = np.array((s * 5.2, 5.6, 0.4))
        tips = [root + np.array((s * x, y, z)) for x, y, z in ((2.2, 3.4, 2.6), (3.2, 1.0, 3.2), (2.6, -1.6, 2.8))]
        for a, b in zip(tips, tips[1:]):
            deep = (a + b) / 2 * 0.72 + root * 0.28
            plate(p, "underjade", [root, a, deep, b] if s > 0 else [root, b, deep, a], sides="ns", tone=0.2, span=(0.9, 0.5))
        for tip in tips:
            p.horn("jade", (root, (root + tip) / 2 + (0, 0.2, 0), tip), 0.75, 0.25, 3)
    for y, z, high in ((11.6, -1.4, 1.9), (11.6, 1.0, 2.5), (10.7, 3.5, 2.8), (8.4, 5.2, 2.7), (5.6, 5.5, 2.4), (2.6, 5.5, 2.0), (-0.2, 5.6, 1.6)):
        out = unit((0, max(0, y - 8.5) * 0.55, max(0.05, z)))
        foot = np.array((0, y, z))
        up = unit(out + np.array((0, 0.5, 0.2)))
        p.horn("horn", (foot - out * 0.4, foot + out * high * 0.5, foot + out * high * 0.8 + up * 0.8), 2.1, 0.7, 3, flat=0.4, face=(1, 0, 0))
    # embers of its breath
    light = wings3d_kit.sparkle("#ffffff", "#a0ff60")
    for i, at in enumerate(((2.8, 6.4, -9.0), (-1.6, 9.8, -9.2), (6.8, 14.6, -1.6))):
        p.picture(light[i * 3 :] + light[: i * 3], at, (1.8, 1.8, 0.0), (0, 20 * i, 0), light=15)
    return p


def fox_fire(w=12, h=18, frames=16):
    """A small blue flame that burns without wood."""
    out = []
    for i in range(frames):
        image = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        for y in range(h):
            t = 1 - (y + 0.5) / h
            sway = 1.5 * math.sin(2 * math.pi * (i / frames - t * 0.9)) * t
            half = 5.2 * (math.sin(math.pi * min(1, t * 0.98 + 0.12) ** 0.62)) * (1 - 0.35 * t) * (1 + 0.1 * math.sin(2 * math.pi * (2 * i / frames + t)))
            for x in range(w):
                d = abs(x + 0.5 - w / 2 - sway)
                if d < half:
                    r = d / half
                    c = "#ffffff" if r < 0.3 and t < 0.45 else "#a0f4ff" if r < 0.55 and t < 0.62 else "#38b8ff" if r < 0.82 else "#1c5cf0"
                    image.putpixel((x, y), rgb(c) + (255,))
        out.append(image)
    return out


def fox_mask():
    """A mask of the nine-tailed fox: white clay with red and golden marks, tall ears, cords with tassels, blue fox fire."""
    p = Piece(431, "#3c1424")

    def depth(x, y):
        bend = 1 - (x / 5.1) ** 2 * 0.42
        muzzle = 2.7 * math.exp(-((x / 1.35) ** 2) - ((y - 2.5) / 1.5) ** 2)
        cheek = 0.5 * math.exp(-(((abs(x) - 2.7) / 1.3) ** 2) - ((y - 3.2) / 1.5) ** 2)
        brow = 0.55 * math.exp(-(((abs(x) - 2.0) / 1.3) ** 2) - ((y - 6.6) / 0.8) ** 2)
        return -4.35 - 1.0 * bend - muzzle - cheek - brow

    def half(y):
        """Half of the width of the mask at a height."""
        return np.interp(y, (-0.5, 0.6, 2.2, 4.4, 6.6, 8.2, 9.2), (1.2, 2.5, 4.0, 4.75, 4.85, 4.5, 3.4))

    rows = (-0.5, 0.4, 1.3, 2.0, 2.7, 3.4, 4.3, 5.4, 6.4, 7.4, 8.4, 9.2)
    red, gold = "#e0203c", "#f0a81c"
    marks = [("#ffb0c4", lambda x, y, z: np.clip(1 - np.hypot((np.abs(x) - 3.2) / 1.1, (y - 2.9) / 0.7), 0, 1) * 0.9),
             (red, lambda x, y, z: np.where(np.abs(y - 8.6 + 0.42 * np.abs(x)) < 0.0, 1, 0) + ((np.abs(x) < 0.42 + 0.25 * (y - 6.6)) & (y > 6.5) & (np.abs(x) > 0.12 * (y - 6.0))) * 1.0),
             (red, lambda x, y, z: (np.abs(y - (3.5 + 0.55 * (np.abs(x) - 2.6))) < 0.2) * (np.abs(x) > 2.7) * 1.0),
             (red, lambda x, y, z: (np.abs(y - (2.2 + 0.4 * (np.abs(x) - 2.6))) < 0.18) * (np.abs(x) > 2.5) * 1.0),
             (gold, lambda x, y, z: (np.abs(np.hypot(x / 0.62, (y - 8.0) / 0.85) - 1) < 0.22) * 0.0 + (np.hypot(x / 0.5, (y - 5.6) / 0.7) < 1) * 1.0),
             (red, lambda x, y, z: (np.hypot((np.abs(x) - 2.35) / 1.75, (y - 5.0 - 0.28 * (np.abs(x) - 2.3)) / 1.0) < 1) * 1.0),
             (red, lambda x, y, z: ((np.abs(y - 1.65) < 0.14) & (np.abs(x) < 1.9) & (np.abs(x) > 0.2)) * 1.0)]
    grid = [[(half(y) * u, y, depth(half(y) * u, y)) for u in np.linspace(-1, 1, 11)] for y in rows]
    skin(p, "clay", grid, False, span=(0.78, 0.56), paint=coat_of(marks))
    solid(p, (0, 4.4, -4.5), (7.6, 7.0, 0.8))
    rim = [ring[0] for ring in grid] + grid[-1][1:-1] + [ring[-1] for ring in grid[::-1]] + grid[0][::-1][1:-1]
    rope(p, "gold", rim, 0.55, 0.8, (0, 0, -1), True, edge=0.5, ghost=True)
    # the nose, the eyes: dark slits with a golden light in them
    p.box("inkblack", (0, 3.0, -8.25), (0.95, 0.7, 0.6), (20, 0, 0), light=3)
    look = Image.new("RGBA", (9, 6), (0, 0, 0, 0))
    for y, row in enumerate(("......xx.", "...xxxoox", ".xxohoxx.", "xoohhox..", ".xxooxx..", "...xx....")):
        for x, c in enumerate(row):
            if c != ".":
                look.putpixel((x, y), rgb({"x": "#180810", "o": "#ffb020", "h": "#fff4b0"}[c]) + (255,))
    for s in (-1, 1):
        m = turned(0, -s * 15, 0) @ turned(0, 0, s * 8)
        p.picture(look if s < 0 else look.transpose(Image.FLIP_LEFT_RIGHT), (s * 2.35, 5.05, depth(2.35, 5.0) - 0.25), (2.7, 1.8, 0.3), m, sides="n", light=13)
    # the ears
    ear(p, "clay", "cherryred", (3.0, 8.5, -3.9), (0.3, 1, 0.12), 3.2, 4.6, 0.9, (-0.1, 0, -1), 0.5, True, tuft=("#ffc8d4", "#ffffff", "#ffffff"))
    # cords, tassels and bells
    for s in (-1, 1):
        p.box("cherryred", (s * 4.9, 6.2, -0.4), (0.5, 0.6, 8.2))
        p.round("gold", (s * 5.0, 6.2, -4.3), 0.95, 0.6, (0, 0, 90))
        cord = p.path(((s * 5.1, 6.0, -4.3), (s * 5.9, 3.4, -4.7), (s * 5.2, 1.8, -4.4)), 3)
        rope(p, "cherryred", cord, 0.4, 0.4, (0, 0, -1))
        bell(p, (s * 5.2, 1.2, -4.4), 0.75)
        for i, turn in enumerate((0, 60, 120)):
            p.slice(lock(1.7, 3.2, ("#8c0c24", "#e0203c", "#ff7888"), 4), (s * 5.2, 0.4, -4.4), (0.0, -1, 0), turned(0, turn, 0) @ (0, 0, -1), 0.0, sides="ns")
    p.box("cherryred", (0, 6.2, 4.5), (9.6, 0.6, 0.5))
    fire = fox_fire()
    for i, (x, y, z, size) in enumerate(((7.4, 9.0, -2.4, 2.6), (-7.6, 6.4, -1.6, 2.2), (-6.4, 12.6, -0.6, 1.9))):
        for turn in (0, 90):
            p.picture(fire[i * 5 :] + fire[: i * 5], (x, y, z), (size, size * 1.5, 0.0), (0, turn + 20, 0), light=15)
    return p


MATERIALS["cherryred"] = (("#700818", "#a81028", "#e0203c", "#ff4860", "#ff8c98", "#ffd8dc"), "cloth", 0.2, 0.4)


def afro():
    """A huge round afro of curls with a golden comb, a band with a sun over the brow and small stars that glitter in it."""
    p = Piece(433, "#100604")

    def bump(g, t):
        return 1 + 0.045 * math.sin(math.radians(g) * 5 + t * 5) + 0.04 * math.sin(math.radians(g) * 3 - t * 9)

    def ring(t, part=(0, 360), n=18):
        out = []
        for i in range(n if part[1] == 360 else n + 1):
            g = part[0] + (part[1] - part[0]) * i / n
            x, z = squircle(g, 7.3 * math.cos(t) * bump(g, t), 2.3)
            out.append((x, 9.2 + 6.9 * math.sin(t) * bump(g, t), z + 0.9))
        return out

    face = 44  # the hair is open at the face
    skin(p, "afro", [ring(t) for t in (-0.27, 0.05, 0.37, 0.69, 1.0, 1.28, 1.46)], lids="z", span=(0.76, 0.56))
    lower = [ring(t, (face, 360 - face), 14) for t in (-0.98, -0.75, -0.5, -0.27)]
    skin(p, "afro", lower, False, span=(0.56, 0.4))
    skin(p, "afro", [[(x * 0.55, 6.9, -4.2) for x, _, _ in ring(-0.27, (-face, face), 6)], ring(-0.27, (-face, face), 6)], False, span=(0.36, 0.36))
    for s in (0, -1):  # the inner side of the hair beside the face
        side = [r[s] for r in lower]
        skin(p, "afro", [side, [(math.copysign(4.4, x), y, 0.0) for x, y, z in side]][:: 1 if s == 0 else -1], False, span=(0.36, 0.36), sides="ns")
    solid(p, (0, 10.8, 0.9), (9.0, 6.4, 9.0))
    solid(p, (0, 5.6, 2.9), (10.0, 5.0, 6.4))
    for i in range(46):  # curls
        y = 1 - 1.5 * (i + 0.5) / 46
        a, d = i * 2.39996, math.sqrt(max(0, 1 - y * y))
        out = np.array((math.cos(a) * d, y, math.sin(a) * d))
        at = np.array((0, 9.2, 0.9)) + out * (7.1, 6.7, 7.1)
        if at[1] < 8.4 and at[2] < -3.0:
            continue
        size = p.rnd.uniform(1.9, 2.7)
        p.box("afro", at, (size, 1.7, size), along(out, (0.3, 0.2, 1)) @ turned(p.rnd.uniform(-20, 20), 40 * i, p.rnd.uniform(-20, 20)), sides="nsewu", edge=0.12, ghost=True, tone=p.rnd.uniform(-0.05, 0.05) + 0.06 * y)
    # the band
    ring = around(7.0, 5.0, 5.5, 32, part=(0, 360))
    hues = ("#e8283c", "#ff8c1c", "#ffd428", "#3cc848", "#2c8cf0", "#8c48e0")
    del hues
    front = [q for q in evenly(ring, 28) if q[2] < -1.0]
    front = sorted(front, key=lambda q: math.atan2(q[0], -q[2]))
    for j, mat in enumerate(("cherryred", "bloom", "ribbon")):
        rope(p, mat, [(x * 1.0, 6.55 + 0.62 * j, z * 1.0) for x, y, z in front], 0.62, 0.5 + 0.06 * (j == 1), (0, 0, 1) if False else (0, 1, 0), edge=0.3)
    p.round("gold", (0, 7.2, -5.35), 1.25, 0.5, (90, 0, 0))
    for i in range(8):
        k = turned(0, 0, 45 * i)
        p.box("gold", np.array((0, 7.2, -5.35)) + k @ (0, 1.65, 0), (0.55, 0.9, 0.4), k, edge=0.6)
    p.gem((0, 7.2, -5.7), 1.2, (0, 0, 0), "ruby", light=12)
    # the comb
    m = turned(0, 0, -34) @ turned(0, 24, 0)
    root = np.array((5.4, 14.6, -2.4))
    p.box("gold", root + m @ (0, 1.2, 0), (4.4, 1.5, 0.8), m)
    p.round("gold", root + m @ (0, 2.8, 0), 1.35, 0.7, m @ turned(90, 0, 0))
    p.gem(root + m @ (0, 2.8, -0.5), 1.5, m, "sapphire", light=12)
    for i in range(6):
        p.box("gold", root + m @ (-1.8 + 0.72 * i, -0.8, 0), (0.36, 2.8, 0.45), m, edge=0.5)
    light = wings3d_kit.sparkle("#ffffff", "#ffd84a")
    for i, at in enumerate(((-5.0, 13.4, -5.0), (2.4, 11.6, -7.6), (6.0, 9.0, -5.2), (-6.8, 8.6, 5.0), (0.6, 16.0, 1.6))):
        p.picture(light[i * 3 % 8 :] + light[: i * 3 % 8], at, (1.8, 1.8, 0.0), (0, 40 * i, 0), light=15)
    return p


def mohawk():
    """A rainbow mohawk: tall blades of hair in all the colours, light that runs along their tips, studs and an earring."""
    from gear3d_rainbow import HUES, tint

    p = Piece(439, "#14081c")
    # the band that holds it, with studs
    for side in (-1, 1):
        rope(p, "band", [(side * 1.5, y, z) for y, z in ((6.4, -4.6), (8.5, -4.3), (8.75, 0), (8.5, 4.3), (4.6, 4.7), (1.6, 4.6))], 0.6, 0.8, (1, 0, 0), edge=0.4)
    line = p.path(((0, 6.9, -4.9), (0, 10.0, -5.2), (0, 9.2, 0.0), (0, 9.8, 5.4), (0, 4.6, 5.4), (0, 0.8, 5.0)), 15)
    n = len(line) - 1
    for i, (a, b) in enumerate(zip(line, line[1:])):
        p.box("band", (a + b) / 2, (2.6, float(np.linalg.norm(b - a)) + 0.2, 0.8), along(b - a, np.cross((1, 0, 0), b - a)), edge=0.3)
    hair = []
    for i, at in enumerate(line):
        t = i / n
        way = unit(line[min(i + 1, n)] - line[max(i - 1, 0)])
        out = unit(np.cross(way, (1, 0, 0)))
        out = unit(out + np.array((0, 0.25, 0.45)))  # combed back
        long = 4.2 + 5.4 * math.sin(math.pi * min(1, 0.16 + 0.8 * t)) ** 1.2
        colour = tuple(int(q) for q in tint(0.02 + 0.86 * t))
        tones = (mix(colour, "#180420", 0.35), colour, mix(colour, "#ffffff", 0.45))
        for x, lean, k in ((0, 0, 1.0), (0.62, 0.16, 0.86), (-0.62, -0.16, 0.86)):
            p.slice(plume(p.rnd, long * k, 3.0, tones, mix(colour, "#180420", 0.7), "#ffffff", slits=2, blunt=1.0, skew=0.3, barb=2), at + (x, -0.2, 0), out + (lean, 0, 0), (1, 0, 0), 0.4, curve=-10, sides="nsew" if x == 0 else "ns")
        hair.append(at + out * long * 0.86)
    del HUES
    # studs at the sides, a ring in the ear
    for i, (y, z) in enumerate(((7.4, -2.6), (7.5, 0.2), (7.3, 3.0))):
        p.horn("silver", ((4.3, y, z), (5.0, y + 0.1, z), (5.9, y + 0.3, z)), 1.0, 0.3, 2, True)
        p.round("band", (4.35, y, z), 0.95, 0.5, (0, 0, 90), True)
    for y, z, r in ((3.2, -0.6, 1.0),):
        for i in range(8):
            k = turned(45 * i, 0, 0)
            p.box("gold", np.array((-4.6, y, z)) + k @ (0, r, 0), (0.35, 0.35, 0.9), k, edge=0.5)
    glint = wings3d_kit.sparkle("#ffffff", "#ffe070")
    for i, at in enumerate(hair[2::4]):
        p.picture(glint[i * 3 % 8 :] + glint[: i * 3 % 8], at + (0.9 * (-1) ** i, 0.6, 0), (2.0, 2.0, 0.0), (0, 90, 0), light=15)
    return p


PIECES = {
    "glowa_kocie_uszy": (cat_ears, "head"),
    "glowa_krolicze_uszy": (bunny_ears, "head"),
    "glowa_kaptur_kotka": (cat_hood, "head"),
    "glowa_kaptur_pandy": (panda_hood, "head"),
    "glowa_kaptur_smoka": (dragon_hood, "head"),
    "glowa_maska_lisa": (fox_mask, "head"),
    "glowa_afro": (afro, "head"),
    "glowa_irokez": (mohawk, "head"),
}
_ = (ramp, star, outlined, spot)
