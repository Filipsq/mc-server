"""Capes that belong to no set, part two: the star of Avalon with its sword, a prism, mountains at night, amber, the abyss,
dragon scales, the cape of mchosting and the pelt of a white wolf (part one: gear3d_capes.py)."""

import math

import numpy as np
from PIL import Image

import wings3d_kit
from gear3d_aurora import curtain, night_cloth, ring_of_runes
from gear3d_beasts import ear, lock, orb
from gear3d_capes import begin, cloth, facing, fir, full_moon, glitter, yoke
from gear3d_form import plate, rope, skin, solid, thick_star, tube
from gear3d_kit import MATERIALS, Piece, along, ramp, rgb, turned, unit
from gear3d_parts import CAPE_JOINTS, drape, gilded, glow_lines, hoop, pelt, shard, veil

MATERIALS.update({
    "steel": (("#3c4c68", "#6c84a8", "#a4bcd8", "#d4e4f4", "#f4fbff", "#ffffff"), "metal", 0.16, 0.7),
    "glassedge": (("#a8d8ff", "#d0ecff", "#f0faff", "#ffffff", "#ffffff", "#ffffff"), "plain", 0.1, 0.2),
    "peakfar": (("#4c2468", "#743c88", "#a0589c", "#cc7cac", "#f0a8bc", "#ffd8d8"), "stone", 0.2, 0.2),
    "peakmid": (("#281448", "#40246c", "#5c388c", "#7c54ac", "#a07cc8", "#d0b0e8"), "stone", 0.2, 0.2),
    "peaknear": (("#100c2c", "#1c1844", "#2c2860", "#40407c", "#60609c", "#9090c4"), "stone", 0.2, 0.2),
    "peaksnow": (("#8c78c4", "#b8a4e0", "#dcccf4", "#f4ecff", "#ffffff", "#ffffff"), "plain", 0.2, 0.2),
    "nightfir": (("#041c24", "#08303c", "#104c58", "#1c6c70", "#48a094", "#b8f0e0"), "leafy", 0.24, 0.3),
    "duskfur": (("#3c2c54", "#5c4878", "#84709c", "#ac9cc0", "#d4c8e0", "#f8f0ff"), "fur", 0.2, 0.3),
    "copper": (("#5c1c10", "#94381c", "#cc6030", "#f08c50", "#ffb884", "#ffe8d0"), "metal", 0.26, 1.0),
    "timber": (("#2c140c", "#4c2818", "#744024", "#9c5c34", "#c4824c", "#ecb884"), "wood", 0.2, 0.7),
    "amber": (("#701c02", "#b03c04", "#ec7006", "#ffa01c", "#ffd060", "#fff6c8"), "cut", 0.2, 0.5),
    "honey": (("#a84c04", "#e08408", "#ffb01c", "#ffd050", "#ffec9c", "#ffffff"), "plain", 0.14, 0.3),
    "umber": (("#1c0c08", "#30180e", "#4c2a18", "#6c4024", "#946038", "#c89460"), "stone", 0.24, 0.8),
    "abyss": (("#0c0420", "#200c44", "#38186c", "#54289c", "#7c44cc", "#b484f4"), "skin", 0.2, 0.3),
    "sucker": (("#8c2c80", "#c04cac", "#ec78d0", "#ffa4e8", "#ffd0f8", "#ffffff"), "plain", 0.1, 0.4),
    "iris": (("#3c0c8c", "#6c1cd0", "#a048ff", "#cc88ff", "#ecc8ff", "#ffffff"), "cut", 0.2, 0.2),
    "drake": (("#04281c", "#08482c", "#0c7044", "#1ca060", "#58d088", "#c0ffd8"), "scales", 0.22, 0.5),
    "jade": (("#045430", "#089048", "#18cc68", "#50f090", "#a8ffc4", "#ffffff"), "cut", 0.2, 0.25),
    "coinfield": (("#5c2804", "#8c4408", "#b8640c", "#d88818", "#f0ac34", "#ffd878"), "metal", 0.2, 0.4),
    "navy": (("#04101c", "#081c30", "#0c2c48", "#144464", "#246c90", "#58b0d0"), "enamel", 0.2, 0.8),
    "neon": (("#009cb0", "#00d0e0", "#28f4f8", "#80ffff", "#ccffff", "#ffffff"), "plain", 0.08, 0.2),
    "wolfwhite": (("#8ca0cc", "#b8cae8", "#dce8f8", "#f4f9ff", "#ffffff", "#ffffff"), "fur", 0.18, 0.3),
    "wolfgrey": (("#4c5c80", "#6c80a8", "#90a4c8", "#b4c4e0", "#d8e4f4", "#ffffff"), "fur", 0.18, 0.3),
})
DARK = "#0c0814"
WHITE = ("#5c70a4", "#a4b8e0", "#e4eeff", "#ffffff")


# ---- the star of Avalon -----------------------------------------------------------------------------------


def sword(p, pommel, tip, face, wide=1.7):
    """A knight's sword: a blade with a ridge and a line of light, a bent guard with stones, a bound grip."""
    a, b = np.array(pommel, float), np.array(tip, float)
    m = along(b - a, face)  # its y runs to the tip, its z looks at who sees it
    long = float(np.linalg.norm(b - a))
    hilt = long * 0.235
    at = lambda x, y, z=0.0: a + m @ np.array((x, y, z))  # noqa: E731
    rows = []
    for t, k in ((0, 0.86), (0.08, 1.0), (0.8, 0.82), (1, 0.03)):
        y = hilt + (long - hilt) * t
        rows.append([at(-wide / 2 * k, y), at(0, y, 0.42 * k), at(wide / 2 * k, y), at(0, y, -0.42 * k)])
    skin(p, "steel", [r[::-1] for r in rows], span=(0.7, 0.7), tone=lambda r, i: (0.16, -0.12, 0.1, -0.1)[i], light=5)
    p.box("azurite", (at(0, hilt + 0.8, 0.42) + at(0, long * 0.8, 0.38)) / 2, (0.28, long * 0.8 - hilt - 0.8, 0.14), m, light=15, edge=0)
    p.horn("gold", (at(-3.1, hilt + 1.0, 0), at(-1.6, hilt - 0.1, 0.1), at(0, hilt - 0.1, 0.2), at(1.6, hilt - 0.1, 0.1), at(3.1, hilt + 1.0, 0)), 1.1, 1.1, 8, tip=False)
    for s in (-1, 1):
        p.gem(at(s * 3.1, hilt + 1.1, 0.1), 1.0, m @ turned(0, 180, 0), "azurite", light=12)
    p.gem(at(0, hilt - 0.1, 0.65), 1.5, m @ turned(0, 180, 0), "ruby", light=12)
    p.box("leather", at(0, hilt * 0.55), (0.8, hilt * 0.8, 0.8), m)
    for y in (0.3, 0.52, 0.74):
        p.box("gold", at(0, hilt * y), (1.0, 0.26, 1.0), m, edge=0.6)
    p.round("gold", at(0, 0), 0.95, 0.8, m @ turned(90, 0, 0))
    p.gem(at(0, 0, 0.45), 1.1, m @ turned(0, 180, 0), "azurite", light=12)


def avalon_cape():
    """The star of Avalon: a great golden star with eight arms, a knight's sword in front of it, laurel at both sides."""

    def stars(x, y, u, t):
        a, b = (x + 7 * (y // 14 % 2)) % 14 - 6, y % 14 - 6
        if (abs(a) + abs(b) < 3 and a * b == 0) and abs(u) < 0.8:
            return "#5c8cf0" if a or b else "#d8e8ff"
        return None

    rnd = Piece(601).rnd
    p, place, at, on = begin(601, cloth(rnd, ("#1c3cb0", "#16309c", "#102484", "#0c1864"), pattern=stars), "#04082c")
    middle, out = at(0, 8.8, 1.0)
    m = facing(out)
    k = 360 / 16
    for i in range(16):  # rays behind it
        q = m @ turned(0, 0, k * i + k / 2)
        p.slice(gilded(rnd, 1.9 if i % 2 else 2.4, 0.9), middle + q @ (0, 2.2, 0.5), q @ (0, 1, 0), out, 0.3, sides="ns", light=8)
    thick_star(p, middle, (6.3, 4.3, 5.6, 4.3, 6.3, 4.3, 5.6, 4.3), m, points=8, deep=1.5, light=9, dent=0.5)
    sword(p, on(0, 1.8, 3.0), on(0, 18.4, 2.5), out)
    for s in (-1, 1):  # laurel
        line = [on(s * 5.3 * math.sin(a) * (1 + 0.02 * i), 11.4 - 6.4 * math.cos(a), 0.7) for i, a in enumerate(np.linspace(math.pi - 0.12, 0.95, 10))]
        rope(p, "gold", line, 0.35, 0.35, (0, 0, 1), edge=0.5)
        for i, (a, b) in enumerate(zip(line, line[1:])):
            way = unit(b - a)
            side = np.cross(way, out)
            for z in (-1, 1):
                p.slice(gilded(rnd, 2.1, 1.05), a, way + side * z * 0.75, out, 0.3, sides="ns", light=3)
            if i % 3 == 1:
                p.box("ruby", a + out * 0.35, (0.6, 0.6, 0.5), facing(out, 45), light=8, edge=0.3)
    for i in range(9):  # golden leaves under the hem, drops of sapphire between them
        spot, _ = place(0.04 + 0.92 * i / 8, 0.965, 0.15)
        if i % 2 == 0:
            p.slice(gilded(rnd, 2.8, 1.7), spot, (0, -1, 0.08), (0, 0, 1), 0.4, sides="ns")
        else:
            p.box("gold", spot + (0, -0.7, 0.1), (0.3, 1.0, 0.3), edge=0.4)
            p.box("azurite", spot + (0, -1.8, 0.1), (0.95, 0.95, 0.7), (0, 0, 45), light=12, edge=0.4)
    yoke(p, "azurite", "gold", "azurite", clasps=False)
    for s in (-1, 1):
        thick_star(p, (s * 4.9, 0.2, 1.9), (2.6, 1.6) * 2, turned(0, 180, 0), points=4, deep=0.8, light=8)
        p.gem((s * 4.9, 0.2, 2.7), 1.1, (0, 180, 0), "ruby", light=12)
    glitter(p, (on(-4.4, 3.4, 1.6), on(4.6, 4.4, 1.6), on(-2.9, 13.6, 2.0), on(3.0, 16.2, 1.8), on(1.7, 6.0, 3.2)), "#8cc8ff")
    return p


# ---- the prism --------------------------------------------------------------------------------------------


def pane(size=30):
    """A pane of clear glass with three corners: its rim, a few streaks of light, the rest is empty."""
    image = Image.new("RGBA", (size, round(size * 0.866)), (0, 0, 0, 0))
    w, h = image.size
    for y in range(h):
        half = (y + 1) / h * w / 2
        for x in range(w):
            d = half - abs(x + 0.5 - w / 2)
            if d < 0:
                continue
            streak = (x - y * 0.6 + 40) % 17
            if d < 1.6 or y >= h - 2:
                c = "#ffffff"
            elif streak < 2.2:
                c = "#e8f8ff"
            elif 4 <= streak < 5:
                c = "#b8e4ff"
            elif d < 3 or y > h - 5:
                c = "#a0d4f8" if (x + y) % 2 else None
            else:
                c = None
            if c:
                image.putpixel((x, y), rgb(c) + (255,))
    return image


def spectrum(rnd, w, h, start, frames=16):
    """Seven beams of light that open downwards, waves of brightness run along them. start: how wide they are above."""
    from gear3d_rainbow import HUES

    out = []
    for i in range(frames):
        image = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        for y in range(h):
            t = (y + 0.5) / h
            half = (start + (1 - start) * t) * w / 2
            for x in range(w):
                u = (x + 0.5 - w / 2) / half
                if abs(u) >= 1:
                    continue
                k = (u + 1) / 2 * 7
                n, part = int(k), k % 1
                gap = 0.02 + 0.16 * t
                if part < gap or part > 1 - gap:
                    continue
                dark, main, bright, edge = HUES[6 - n]
                wave = 0.5 + 0.5 * math.sin(2 * math.pi * (y / 26 - 2 * i / frames) + n * 0.9)
                middle = 1 - abs(part - 0.5) * 2
                image.putpixel((x, y), tuple(int(q) for q in ramp((dark, main, bright, edge), 0.3 + 0.36 * middle + 0.3 * wave * middle)) + (255,))
        out.append(image)
    return out


def prism_cape():
    """A prism of clear glass: a beam of white light falls into it from above and comes out as seven beams that spread over
    the whole cape and end in crystals of their colours."""
    from gear3d_rainbow import HUES

    def dust(x, y, u, t):
        n = (x * 37 + y * 23 + x * y * 5) % 191
        return ("#ffffff", "#7c84c8", "#4c5494")[n] if n < 3 else None

    rnd = Piece(607).rnd
    p, place, at, on = begin(607, cloth(rnd, ("#0c0c1c", "#101024", "#14142c", "#181834"), ("#ffffff", "#c8d8f0", "#8090b8"), dust), "#040410")
    # the beams
    beams = spectrum(rnd, 60, 48, 0.24)
    for i in range(4):
        y0, y1 = 9.4 + 2.72 * i, 9.4 + 2.72 * (i + 1)
        a, b = on(0, y0, 1.0), on(0, y1, 1.0)
        p.picture(beams, (a + b) / 2, (14.6, float(np.linalg.norm(b - a)) + 0.1, 0.0), along(a - b, (0, 0, -1)), sides="ns", light=15, rect=(0, 12 * i, 60, 12 * i + 12))
    # the prism, a corner up
    middle, out = at(0, 6.6, 1.9)
    m = facing(out)
    size, deep = 7.6, 2.6
    h = size * 0.866
    corners = [np.array((0, h * 0.6)), np.array((-size / 2, -h * 0.4)), np.array((size / 2, -h * 0.4))]
    glass = pane()
    for z in (-deep / 2, deep / 2):
        p.picture(glass, middle + m @ (0, h * 0.1, z), (size, h, 0.0), m, sides="ns", light=9)
    for i in range(3):
        a, b = corners[i], corners[(i + 1) % 3]
        for z in (-deep / 2, deep / 2):
            p.box("glassedge", middle + m @ (*(a + b) / 2, z), (0.45, float(np.linalg.norm(b - a)) + 0.3, 0.45), m @ turned(0, 0, -math.degrees(math.atan2((b - a)[0], (b - a)[1]))), light=13, edge=0.2)
        p.box("glassedge", middle + m @ (*a, 0), (0.45, 0.45, deep), m, light=13, edge=0.2)
    # light in it: a bright heart
    for n in range(7):
        a, b = middle + m @ (0, h * 0.18, 0), middle + m @ ((n - 3) * 0.72, -h * 0.4, 0.2)
        name = f"beam{6 - n}"
        dark, main, bright, edge = HUES[6 - n]
        MATERIALS[name] = ((dark, main, main, bright, bright, edge), "plain", 0.1, 0.2)
        p.box(name, (a + b) / 2, (0.42, float(np.linalg.norm(b - a)), 0.3), along(b - a, out), light=15, edge=0)
    p.box("glassedge", middle + m @ (0, h * 0.18, 0), (1.1, 1.1, 1.1), m @ turned(45, 0, 45), light=15, edge=0)
    a, b = np.array((0, -0.9, 2.6)), middle + m @ (0, h * 0.18, 0)
    p.box("glassedge", (a + b) / 2, (0.6, float(np.linalg.norm(b - a)), 0.6), along(b - a, out), light=15, edge=0)
    halo = Image.new("RGBA", (9, 24), (0, 0, 0, 0))
    for y in range(24):
        for x in range(9):
            if abs(x - 4) < 4.4 and (x + y) % 2 == 0 and (x * 5 + y * 3) % 7 < 5 - abs(x - 4):
                halo.putpixel((x, y), rgb("#d8f0ff") + (255,))
    p.picture(halo, (a + b) / 2, (2.2, float(np.linalg.norm(b - a)), 0.0), along(b - a, out), sides="ns", light=15)
    # crystals under the hem, two of every colour
    for i in range(14):
        n = i // 2
        dark, main, bright, edge = HUES[n]
        spot, _ = place(0.035 + 0.93 * i / 13, 0.97, 0.25)
        shard(p, spot, ((i - 6.5) * 0.045, -1, 0.1), (3.6, 2.4)[i % 2] * (1.0 + 0.12 * math.sin(i)), 1.15, (dark, main, bright, edge), light=12, core=False)
    # crystals fly over the beams
    for i, (x, y, s) in enumerate(((-5.4, 9.0, 0.9), (5.5, 10.0, 1.0), (-4.2, 5.2, 0.7), (4.4, 4.2, 0.8), (-5.9, 14.2, 0.8), (6.2, 15.0, 0.7))):
        spot, way = at(x, y, 1.5)
        p.box(f"beam{(i * 3) % 7}", spot, (1.2 * s, 1.2 * s, 1.0 * s), facing(way, 45) @ turned(20, 20, 0), light=13, edge=0.7)
    yoke(p, "nightcloth", "silver", "azurite", clasps=False)
    from gear3d_rainbow import diamond

    diamond(p, (4.9, 0.3, 1.9), 2.6, turned(0, 180, 0), pair=True)
    glitter(p, (middle + m @ (0, h * 0.6, -1.5), middle + m @ (-size / 2, -h * 0.4, -1.5), middle + m @ (size / 2, -h * 0.4, -1.5), on(-3.6, 12.6, 2.0), on(3.8, 16.4, 1.8)), "#a8e0ff", 2.0)
    return p


# ---- mountains at night -----------------------------------------------------------------------------------


def peak(p, on, x, top, foot, half, off, rock, snow="peaksnow", deep=1.3, cap=0.42, lit=1):
    """A mountain with one lit and one dark side and snow on its top. x, y as on the cape; lit: which side has light."""
    r = p.rnd
    lean, bend = r.uniform(-0.25, 0.25) * half, r.uniform(-0.3, 0.3) * half
    rows = []
    for t in (0, 1 - cap, 1):
        y = foot + (top - foot) * t
        wide = half * (1 - t)
        ridge = x + lean * (1 - t) + bend * math.sin(math.pi * t) * 0.5
        jag = r.uniform(-0.12, 0.12) * half * (0 < t < 1)
        rows.append([on(x + wide + jag, y, off), on(ridge, y + 0.5 * (0 < t < 1), off + deep * (1 - t)), on(x - wide + jag, y, off)] if t < 1 else [on(x, y, off + 0.1)] * 3)
    skin(p, lambda q, i: snow if q == 1 else rock, rows, False, span=(0.62, 0.42), tone=lambda q, i: (0.17 if (i == 0) == (lit > 0) else -0.14) + (0.06 if q else 0))


def bank(seed, w=30, h=10):
    """A flat cloud in the light of the moon, a picture."""
    import random

    rnd = random.Random(seed)
    balls = [(w * (0.16 + 0.17 * i) + rnd.uniform(-1, 1), h - 3.2 - rnd.uniform(0, 2.4) * (0 < i < 4), rnd.uniform(2.4, 3.4) + (1.1 if i in (1, 2) else 0)) for i in range(5)]
    image = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    for y in range(h):
        for x in range(w):
            near = min((math.hypot((x + 0.5 - a) / 1.35, y + 0.5 - b) / r for a, b, r in balls))
            if (near < 1 or y >= h - 3 and abs(x + 0.5 - w / 2) < w * (0.5 - 0.06 * (y - h + 3))) and y < h - 1 + (abs(x - w / 2) < w * 0.3):
                t = 0.12 + 0.75 * y / h + (0.12 if near < 0.6 else 0)
                image.putpixel((x, y), tuple(int(q) for q in ramp(("#fff0f8", "#dca8e4", "#9c6cc4", "#6c489c"), min(1, t))) + (255,))
    return image


def cabin(p, at, size, m):
    """A log cabin with a warm window, snow on its roof and smoke from its chimney."""
    q = lambda x, y, z=0.0: np.array(at, float) + m @ np.array((x, y, z)) * size  # noqa: E731
    p.box("timber", q(0, 0.8, 0), np.array((3.0, 1.6, 2.0)) * size, m)
    for s in (-1, 1):
        p.box("peaksnow", q(s * 0.95, 2.1, 0), np.array((2.6, 0.45, 2.6)) * size, m @ turned(0, 0, -s * 38), edge=0.3)
        p.box("timber", q(s * 0.9, 1.8, 0), np.array((2.2, 0.35, 2.3)) * size, m @ turned(0, 0, -s * 38))
    plate(p, "timber", [q(-1.4, 1.5, -1.0), q(1.4, 1.5, -1.0), q(0, 2.6, -1.0)][::-1])
    p.box("bloom", q(-0.7, 0.9, -1.02), np.array((0.8, 0.8, 0.2)) * size, m, light=15, edge=0)
    p.box("timber", q(-0.7, 0.9, -1.12), np.array((0.12, 0.8, 0.12)) * size, m, edge=0)
    p.box("leather", q(0.65, 0.6, -1.02), np.array((0.75, 1.2, 0.2)) * size, m)
    p.box("purpur", q(0.9, 2.6, 0.3), np.array((0.6, 1.3, 0.6)) * size, m)
    for i, (dx, dy, r) in enumerate(((1.0, 3.7, 0.38), (1.35, 4.6, 0.5), (1.2, 5.7, 0.62))):
        orb(p, "peaksnow", q(dx, dy, 0.3 - 0.2 * i), (r * size,) * 3, 6, 3, 2.0, span=(0.7, 0.4))


def lantern(p, at, size=1.0):
    """A small lantern with a warm light, its zero is where it hangs."""
    at = np.array(at, float)
    p.box("copper", at + (0, -0.35 * size, 0), (0.22, 0.7 * size, 0.22), edge=0.4)
    p.box("copper", at + (0, -0.85 * size, 0), (1.3 * size, 0.35 * size, 1.3 * size), edge=0.7)
    p.box("bloom", at + (0, -1.6 * size, 0), (0.95 * size, 1.2 * size, 0.95 * size), light=15, edge=0.3)
    for s in (-1, 1):
        p.box("copper", at + (s * 0.5 * size, -1.6 * size, 0.5 * size), (0.2 * size, 1.2 * size, 0.2 * size), edge=0.3)
    p.box("copper", at + (0, -2.3 * size, 0), (1.3 * size, 0.3 * size, 1.3 * size), edge=0.7)


def peaks_cape():
    """Mountains at night, three ranges behind each other: snow on their tops, a full moon, firs and a cabin with a light in
    its window, lanterns under the hem."""

    def heaven(x, y, u, t):
        n = (x * 31 + y * 17 + x * y * 3) % 173
        if n < 3 and t < 0.55:
            return ("#ffffff", "#ffe0f0", "#c8a8ff")[n]
        return ramp(("#140c3c", "#2c1864", "#64308c", "#b84c94", "#f87c80", "#ffb878"), min(1, max(0, t * 1.5 + 0.04 * math.sin(x * 0.4 + t * 9))))

    rnd = Piece(613).rnd
    p, place, at, on = begin(613, cloth(rnd, ("#140c3c", "#f87c80"), ("#ffd0a8", "#d87c48", "#8c3c28"), heaven, noise=0.05), "#0c0628")
    spot, out = at(2.3, 4.9, 0.7)
    p.picture(full_moon(rnd, 26), spot, (6.4, 6.4, 0.6), facing(out), sides="ns", light=14)
    for x, y, off, wide, seed in ((3.4, 6.9, 1.3, 6.4, 1), (-2.9, 3.6, 1.0, 5.0, 2), (-3.8, 8.0, 0.9, 5.6, 5)):
        spot, way = at(x, y, off)
        p.picture(bank(seed), spot, (wide, wide * 10 / 30, 0.0), facing(way), sides="ns", light=6)
    for x, top, foot, half in ((-4.6, 9.4, 15.5, 3.0), (-0.6, 7.8, 15.5, 3.6), (3.6, 9.0, 15.5, 3.2), (6.0, 10.6, 15.5, 1.6)):
        peak(p, on, x, top, foot, half, 0.35, "peakfar")
    for x, top, foot, half in ((-2.9, 10.2, 18.0, 3.6), (1.8, 11.4, 18.0, 3.2), (5.0, 12.0, 18.0, 2.2), (-5.9, 12.6, 18.0, 1.7)):
        peak(p, on, x, top, foot, half, 1.0, "peakmid", deep=1.6)
    for x, top, foot, half in ((-5.2, 14.4, 19.4, 2.3), (-0.4, 13.6, 19.4, 2.9), (4.2, 14.8, 19.4, 2.9)):
        peak(p, on, x, top, foot, half, 1.8, "peaknear", deep=1.5)
    # snow in front, with firs and the cabin
    rows = []
    for dy, dz in ((0, 0.0), (0.45, 0.7), (1.5, 1.0), (3.4, 0.9)):
        rows.append([on(x, min(20.3, 17.2 + dy + 0.6 * math.sin(x * 0.8 + 1) * (dy < 2)), 2.5 + dz) for x in np.linspace(7.2, -7.2, 9)])
    skin(p, "peaksnow", rows[::-1], False, span=(0.8, 0.4))
    cabin(p, on(-2.4, 17.9, 3.7), 1.25, facing(at(0, 17)[1]) @ turned(0, 14, 0))
    for x, y, off, size in ((-5.6, 18.2, 3.4, 1.0), (2.0, 18.0, 3.2, 1.15), (4.0, 18.7, 3.9, 1.35), (6.1, 18.0, 3.2, 0.95), (-6.6, 19.2, 3.8, 0.8)):
        fir(p, on(x, y, off), size, x, lights=False, mat="nightfir")
    for i in range(6):
        lantern(p, place(0.07 + 0.86 * i / 5, 0.985, 0.4)[0], (1.0, 1.25)[i % 2])
    # a collar of fur with copper clasps
    line = p.path(((-5.4, 0.2, 0.9), (-2.6, -0.9, 1.9), (2.6, -0.9, 1.9), (5.4, 0.2, 0.9)), 8)
    tube(p, "duskfur", line, [(1.25, 1.1)] * 9, 8, (0, 0, 1))
    pelt(p, [((x, 0.1 - 0.9 * math.cos(x * 0.29), 2.4 - abs(x) * 0.16), (x * 0.05, 0, 1)) for x in (-5.0, -3.0, -1.0, 1.0, 3.0, 5.0)], 2.6, 3.0, ("#3c2c54", "#6c5488", "#a890c0", "#e8dcf4"), 0.8)
    p.round("copper", (4.9, 0.2, 2.0), 1.75, 1.0, (90, 0, 0), True)
    p.gem((4.9, 0.2, 2.6), 2.0, (0, 180, 0), "iris", "copper", pair=True, light=13)
    glitter(p, (on(-4.4, 2.8, 1.4), on(-1.2, 5.4, 1.4), on(5.2, 2.6, 1.4), on(-5.0, 6.4, 1.4)), "#ffc8f0", 1.6)
    return p


# ---- amber ------------------------------------------------------------------------------------------------


def crystal(p, foot, way, r, long, mat, face=(0, 0, 1), light=10, sides=6, shoulder=0.74, lean=0.0):
    """A crystal with a pointed end; one of its sides looks to `face`."""
    m = along(way, face)
    foot = np.array(foot, float)

    def ring(q, y):
        return [foot + m @ np.array((math.sin(a) * q + lean * y / long, y, math.cos(a) * q)) for a in (2 * math.pi * (i + 0.5) / sides for i in range(sides))][::-1]

    skin(p, mat, [ring(r * 0.86, 0), ring(r, long * shoulder), ring(0.04, long)], span=(0.72, 0.16), tone=lambda q, i: 0.15 * math.sin(i * 2.2 + 0.4) + (0.16 if q else 0), light=light, edge=0.8)
    solid(p, foot + m @ (0, long * shoulder / 2, 0), (r * 1.1, long * shoulder * 0.9, r * 1.1), m)
    return foot + m @ (lean, long, 0)


def dragonfly(body=("#3c1404", "#702c08", "#5c2008"), wings=("#a04c08", "#ffd880")):
    """A dragonfly (as it is: one shut in amber), a picture seen from above, its head up. body: its dark rings, its light ones,
    its eyes and its tail; wings: they and their glints."""
    rows = ("......oo......", ".....oxxo.....", "ww....xx....ww", "wwwww.xx.wwwww", ".wwwwwxxwwwww.", "....wwxxww....", ".wwwwwxxwwwww.", "wwwww.xx.wwwww", "ww....xx....ww", "......xx......", "......xx......", "......xx......", "......xx......", "......xx......", "......oo......")
    image = Image.new("RGBA", (14, len(rows)), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c != ".":
                colour = {"x": body[0 if y % 3 else 1], "o": body[2], "w": wings[0 if (x + y) % 3 else 1]}[c]
                image.putpixel((x, y), rgb(colour) + (255,))
    return image


def bee(p, at, m, size=1.0):
    """A small bee."""
    at = np.array(at, float)
    stripes = lambda r, i: "inkblack" if r % 2 else "honey"  # noqa: E731
    tube(p, stripes, [at + m @ (0, 0, z * size) for z in (0.95, 0.6, 0.2, -0.2, -0.6, -0.9)], [q * size for q in (0.2, 0.52, 0.66, 0.66, 0.56, 0.3)], 6)
    for s in (-1, 1):
        p.box("snowball", at + m @ (s * 0.55 * size, 0.85 * size, 0.1 * size), (0.75 * size, 1.0 * size, 0.12), m @ turned(30, 0, -s * 40), light=6, edge=0.2)
        p.box("inkblack", at + m @ (s * 0.25 * size, 0.5 * size, -0.95 * size), (0.12, 0.5 * size, 0.12), m @ turned(-30, 0, -s * 15), edge=0)


def amber_cape():
    """Amber: a cluster of great crystals grows from dark rock, a dragonfly is shut in the biggest one; honey runs down from
    the collar and bees fly around it."""

    def comb(x, y, u, t):
        a = x % 10
        b = (y + 6 * (x // 10 % 2)) % 12
        line = b == 0 or (a == 0 and True)
        return ramp(("#6c3408", "#a05410", "#50240c"), t) if line and (x // 10 + y // 12) % 3 else None

    rnd = Piece(617).rnd
    p, place, at, on = begin(617, cloth(rnd, ("#38180c", "#44200c", "#5c2c0c", "#7c3c0c"), ("#fff0a0", "#ffb020", "#a85408"), comb), "#1c0804")
    out = at(0, 14)[1]
    up = unit(on(0, 6, 1.2) - on(0, 19, 1.2))
    tip = crystal(p, on(0, 18.6, 2.5), up, 2.35, 14.6, "amber", out, 11)
    for x, r, long, lean, off, light in ((-3.3, 1.75, 10.6, -0.13, 2.0, 10), (3.4, 1.8, 9.0, 0.15, 2.0, 10), (-5.7, 1.35, 6.6, -0.3, 1.8, 9), (5.8, 1.3, 5.8, 0.33, 1.8, 9),
                                          (-1.9, 1.15, 5.6, -0.12, 4.2, 12), (2.1, 1.05, 4.8, 0.2, 4.2, 12), (-4.4, 0.95, 4.0, -0.4, 3.6, 12), (4.5, 1.0, 3.8, 0.42, 3.6, 12), (0.4, 0.8, 3.0, 0.05, 5.0, 13)):
        crystal(p, on(x, 19.0, off), up + np.array((lean, 0, 0.06)), r, long, "amber", out, light)
    m = along(up, -out)
    p.picture(dragonfly(), on(0, 11.4, 2.5) + out * 2.13, (3.3, 3.55, 0.0), along(up, out), sides="ns", light=8)
    for i in range(12):
        x = -6.6 + 13.2 * i / 11
        p.box("umber", on(x, 19.3 - 0.4 * math.cos(x * 0.4), 2.6 + 1.2 * math.cos(x * 0.24)), (1.9, 1.6 * rnd.uniform(0.8, 1.3), 2.2), (rnd.uniform(-25, 25), rnd.uniform(0, 90), rnd.uniform(-25, 25)), edge=0.8)
    for i, long in enumerate((3.4, 5.8, 2.6, 4.2, 2.2, 5.0, 3.0)):  # honey
        x = -4.5 + 1.5 * i
        line = [on(x, y, 0.45) for y in np.linspace(0.6, long, 4)]
        rope(p, "honey", line, 0.75, 0.5, (0, 0, 1), light=8, edge=0.3)
        orb(p, "honey", line[-1] + (0, -0.2, 0.15), (0.62, 0.75, 0.55), 6, 3, 2.2, light=9)
    for i in range(9):  # drops under the hem
        spot, _ = place(0.05 + 0.9 * i / 8, 0.985, 0.3)
        long = (1.0, 1.9, 1.3, 2.4, 1.6, 2.4, 1.3, 1.9, 1.0)[i]
        p.box("gold", spot + (0, -long / 2, 0), (0.24, long, 0.24), edge=0.4)
        p.gem(spot + (0, -long - 0.5, 0.1), 1.35, (0, 180, 0), "amber", light=12)
    bee(p, on(-4.7, 7.6, 2.8), facing(out) @ turned(0, 0, 25) @ turned(0, 60, 0), 1.0)
    bee(p, on(4.7, 9.0, 3.2), facing(out) @ turned(0, 0, -15) @ turned(0, -50, 0), 0.9)
    yoke(p, "honey", "gold", "amber", middle="amber")
    glitter(p, (tip + (0, 0.2, 0.4), on(-3.0, 9.4, 3.6), on(3.6, 11.6, 3.8), on(-5.6, 14.0, 2.8), on(1.4, 15.0, 5.0)), "#ffc840", 2.0)
    _ = m
    return p


# ---- the abyss --------------------------------------------------------------------------------------------


def tentacle(p, points, r, face=(0, 0, 1), n=9, sides=6, mat="abyss", light=0):
    """An arm of the deep: it gets thinner to its end and has suckers on the side that looks to `face`."""
    line = p.path(points, n)
    sizes = [max(0.12, r * (1 - (i / n) ** 1.25)) for i in range(n + 1)]
    tube(p, mat, line, [(s, s * 0.86) for s in sizes], sides, face, span=(0.6, 0.6), tone=lambda q, i: 0.13 * math.cos(2 * math.pi * (i + 0.5) / sides) + 0.05 * (q % 2))
    for i in range(1, n):
        if sizes[i] > 0.3:
            way = unit(line[i + 1] - line[i - 1])
            k = along(way, unit(np.array(face, float) - way * (np.array(face) @ way)))
            p.box("sucker", line[i] + k @ (0, 0, sizes[i] * 0.84), (sizes[i] * 0.85, sizes[i] * 0.85, 0.3), k @ turned(0, 0, 45), light=9, edge=0.8, sides="s")
    return line


def abyss_cape():
    """What lives in the deep: a great violet eye between heavy lids, arms with suckers reach out from behind it, over the
    hem and up to the shoulders."""

    def depth(x, y, u, t):
        a, r = math.atan2((t - 0.42) * 1.35, u), math.hypot(u, (t - 0.42) * 1.35)
        k = math.sin(a * 3 + r * 11)
        n = (x * 29 + y * 41 + x * y) % 151
        if n < 2:
            return "#c078ff" if n else "#ff90f0"
        return ramp(("#08031a", "#1c0a40", "#3c1478"), 0.5 + 0.42 * k * (1 - r * 0.4))

    rnd = Piece(619).rnd
    p, place, at, on = begin(619, cloth(rnd, ("#0c0420", "#240c50"), ("#ecb0ff", "#a050e8", "#401878"), depth, noise=0.05), "#05020e")
    middle, out = at(0, 8.4, 1.3)
    m = facing(out)
    p.picture(ring_of_runes_in(("#4c14a0", "#9c40ff", "#f0b8ff")), on(0, 8.4, 0.75), (12.4, 12.4, 0.0), m, sides="ns", light=15)

    def look(picture, spot):
        q = (spot - middle) @ m
        r = np.hypot(q[..., 0], q[..., 1])
        a = np.arctan2(q[..., 1], q[..., 0])
        rays = 0.5 + 0.5 * np.sin(a * 13)
        picture = np.where((r < 2.35)[..., None], picture * (0.72 + 0.5 * rays[..., None]), np.array(rgb("#f0d8ff"), float) * np.clip(1.25 - 0.09 * r[..., None] ** 1.5, 0.45, 1))
        picture = np.where((np.abs(r - 2.35) < 0.2)[..., None], np.array(rgb("#2c0860"), float), picture)
        slit = np.hypot(q[..., 0] / 0.62, q[..., 1] / 1.95) < 1
        rim = np.hypot(q[..., 0] / 0.9, q[..., 1] / 2.2) < 1
        picture = np.where((rim & ~slit)[..., None], np.array(rgb("#ff9cf8"), float), picture)
        picture = np.where(slit[..., None], np.array(rgb("#0c0218"), float), picture)
        return np.where((np.hypot(q[..., 0] + 1.15, q[..., 1] - 1.2) < 0.5)[..., None], 255.0, picture)

    orb(p, "iris", middle, (3.7, 3.7, 2.1), 14, 8, 2.1, m, light=13, paint=look)
    for s, high, thick in ((1, 3.5, 0.85), (-1, 3.4, 0.7)):  # the lids
        line = [middle + m @ np.array((4.7 * math.cos(a), s * high * math.sin(a), -1.35 * math.sin(a) - 0.1)) for a in np.linspace(0, math.pi, 10)]
        tube(p, "abyss", line, [(0.28 + thick * math.sin(math.pi * i / 9), 0.25 + 0.9 * math.sin(math.pi * i / 9)) for i in range(10)], 8, out, span=(0.62, 0.62), tone=lambda r, i, s=s: 0.12 * math.cos(2 * math.pi * i / 8))
        line = [middle + m @ np.array((4.6 * math.cos(a), s * (high + 1.05) * math.sin(a) + 0.2, -0.7 * math.sin(a) + 0.2)) for a in np.linspace(0.25, math.pi - 0.25, 8)]
        tube(p, "abyss", line, [0.25 + 0.5 * math.sin(math.pi * i / 7) for i in range(8)], 6, out, span=(0.5, 0.5))
        for i in range(5):  # spines on the lids
            a = math.pi * (0.2 + 0.15 * i)
            foot = middle + m @ np.array((4.7 * math.cos(a), s * (high + 0.9) * math.sin(a), -1.8 * math.sin(a)))
            way = unit(m @ np.array((math.cos(a) * 0.9, s * math.sin(a), -0.55)))
            p.horn(["abyss", "sucker"], (foot, foot + way * 0.9, foot + way * 1.9 + (0, 0.25, 0)), 0.75, 0.3, 2)
    # arms: (places as x, y, off on the cape), how thick
    arms = (
        (((-2.2, 11.4, 0.6), (-3.4, 14.4, 2.2), (-2.2, 17.6, 2.4), (-3.2, 20.6, 1.6), (-5.2, 22.0, 2.6), (-5.8, 20.6, 3.8)), 1.15),
        (((2.2, 11.4, 0.6), (3.2, 14.8, 2.0), (1.8, 18.2, 2.6), (2.8, 21.2, 1.8), (4.8, 22.4, 2.8), (5.4, 21.0, 4.0)), 1.15),
        (((0.0, 11.8, 0.6), (0.7, 14.8, 2.4), (-0.6, 17.8, 2.8), (0.3, 20.8, 2.2), (-0.5, 23.2, 3.0), (-1.7, 22.6, 4.0)), 1.05),
        (((-3.4, 9.8, 0.6), (-5.8, 11.8, 1.9), (-5.4, 14.6, 2.0), (-7.0, 16.6, 1.7), (-8.0, 14.6, 2.6)), 0.95),
        (((3.4, 9.8, 0.6), (5.8, 12.0, 1.9), (5.6, 15.0, 2.0), (7.2, 17.0, 1.7), (8.2, 15.0, 2.6)), 0.95),
        (((-3.0, 6.2, 0.6), (-5.2, 4.8, 1.8), (-4.9, 1.8, 2.2), (-6.5, 0.0, 1.8), (-7.0, 2.0, 2.6)), 0.9),
        (((3.0, 6.2, 0.6), (5.2, 4.8, 1.8), (4.9, 1.8, 2.2), (6.5, 0.0, 1.8), (7.0, 2.0, 2.6)), 0.9),
    )
    for spots, r in arms:
        tentacle(p, [on(x, min(y, 19.9), off) + (0, -max(0, y - 19.9), 0) for x, y, off in spots], r)
    for i in range(8):  # drops of the deep under the hem
        spot, _ = place(0.05 + 0.9 * i / 7, 0.985, 0.2)
        shard(p, spot, ((i - 3.5) * 0.05, -1, 0.1), (1.8, 2.8, 2.2, 1.6)[i % 4], 1.0, ("#240c50", "#6c28c0", "#c078ff", "#ffd8ff"), light=9, core=False, sides="ns")
    yoke(p, "abyss", None, clasps=False)
    for s in (-1, 1):  # small eyes for clasps
        heart = np.array((s * 4.4, 0.0, 2.1))

        def small(picture, spot, heart=heart):
            q = spot - heart
            r = np.hypot(q[..., 0], q[..., 1])
            picture = np.where((r > 1.02)[..., None], np.array(rgb("#e8c8ff"), float), picture)
            return np.where((np.hypot(q[..., 0] / 0.32, q[..., 1] / 0.95) < 1)[..., None], np.array(rgb("#0c0218"), float), picture)

        orb(p, "sucker", heart, (1.45, 1.45, 1.0), 8, 5, 2.1, light=13, paint=small)
        hoop(p, heart + (0, 0, 0.15), 1.6, turned(90, 0, 0), "abyss", 0.8, 0.9, 8)
    glitter(p, (on(-4.4, 7.0, 2.4), on(4.6, 9.2, 2.4), on(-1.2, 3.0, 1.8), on(1.8, 13.4, 3.0), on(-4.0, 17.4, 2.8)), "#e080ff", 1.7)
    return p


def ring_of_runes_in(tones, size=49, frames=16, marks=12):
    """A turning ring with marks on it in colours of its own."""
    out, c = [], (size - 1) / 2
    for i in range(frames):
        image = Image.new("RGBA", (size, size), (0, 0, 0, 0))
        for y in range(size):
            for x in range(size):
                r, a = math.hypot(x - c, y - c) / c, math.atan2(y - c, x - c)
                k = (a / (2 * math.pi) * marks + i / frames) % 1
                if 0.94 < r <= 1.01 or 0.72 < r < 0.77 or 0.77 <= r <= 0.94 and (0.1 < k < 0.2 or 0.34 < k < 0.44 or 0.1 < k < 0.44 and 0.83 < r < 0.88 or 0.62 < k < 0.7 and r > 0.82):
                    wave = 0.5 + 0.5 * math.cos(a * 3 - 2 * math.pi * i / frames)
                    image.putpixel((x, y), tuple(int(v) for v in ramp(tones, 0.3 + 0.7 * wave)) + (255,))
        out.append(image)
    return out


# ---- dragon scales ----------------------------------------------------------------------------------------


def scale(rnd, w, h, tones, rim=("#fff0a0", "#f0b430", "#a86410"), bright=0.0):
    """One scale of a dragon, its point down: a ridge in the middle and a golden rim along its lower edge."""
    image, tone = Image.new("RGBA", (w, h), (0, 0, 0, 0)), rnd.uniform(-0.08, 0.08) + bright
    c = (w - 1) / 2

    def inside(x, y):
        t = (y + 0.5) / h
        half = w / 2 if t < 0.42 else w / 2 * (1 - ((t - 0.42) / 0.58) ** 2.1) ** 0.75
        return 0 <= y < h and abs(x - c) <= half - 0.1

    for y in range(h):
        for x in range(w):
            if not inside(x, y):
                continue
            t, u = (y + 0.5) / h, (x - c) / (w / 2)
            if not (inside(x, y + 1) and inside(x - 1, y) and inside(x + 1, y)) and t > 0.3:
                colour = ramp(rim, 0.25 + 0.4 * u + 0.3 * t)
            else:
                k = 0.2 + 0.62 * t + tone + (0.2 if abs(u) < 0.14 else -0.16 * u) - (0.14 if (x + y * 2) % 7 == 0 else 0)
                colour = ramp(tones, max(0, min(1, k)))
            image.putpixel((x, y), tuple(int(q) for q in colour) + (255,))
    return image


def dragon_cape():
    """The hide of a dragon: rows of scales with golden rims that stand off like tiles, a ridge of spikes down the middle,
    talons that hold emeralds at the shoulders and claws at the hem."""
    rnd = Piece(631).rnd
    p, place, at, on = begin(631, cloth(rnd, ("#04281c", "#063824", "#04281c"), None), "#021410")
    tones = ("#032418", "#08603a", "#18a45c", "#58e08c", "#d0ffc8")
    for r in range(10):
        y = 0.2 + 1.98 * r
        half = 4.9 + 0.125 * (y + 1)
        n = 7 + (r % 2)
        for c in range(n):
            x = (c - (n - 1) / 2) * (2 * half / 7.0)
            spot, way = at(x, y + 1.5, 0.75)
            m = facing(way) @ turned(15, 0, 0) @ turned(0, 5 * x / half, 0)
            wide, long = 2 * half / 7.0 * 1.14, 3.5
            p.picture(scale(p.rnd, 8, 14, tones, bright=0.1 * math.sin(r * 1.3 + c)), spot, (wide, long, 0.35), m, sides="ns", light=2, ghost=False)
    # the ridge of spikes
    for i in range(8):
        y = 1.6 + 2.35 * i
        size = 0.75 + 0.55 * math.sin(math.pi * (i + 0.8) / 8.5)
        foot, way = at(0, y, 0.9)
        p.horn(["drake", "drake", "gold", "gold"], (foot + (0, 0.9 * size, 0), foot + way * 1.9 * size + (0, 0.1, 0), foot + way * 2.5 * size + (0, -2.6 * size, 0)), 1.9 * size, 0.3, 5, face=(0, 0, 1))
        for s in (-1, 1):
            p.horn(["drake", "gold"], (foot + (s * 0.9, 0.2, 0), foot + way * 1.0 * size + (s * 1.7 * size, -0.3, 0), foot + way * 1.2 * size + (s * 2.3 * size, -1.5 * size, 0)), 0.95 * size, 0.3, 3)
    # claws at the hem
    for i in range(9):
        spot, _ = place(0.05 + 0.9 * i / 8, 0.985, 0.35)
        long = (2.6, 1.8)[i % 2]
        p.box("gold", spot + (0, -0.2, 0), (1.15, 0.7, 0.9), edge=0.8)
        p.horn("ivory", (spot + (0, -0.4, 0), spot + (0, -long * 0.7, 0.55), spot + (0, -long, 1.4)), 0.9, 0.25, 4)
    # the shoulders
    yoke(p, "drake", "gold", "jade", clasps=False)
    for s in (-1, 1):
        heart = np.array((s * 4.8, 0.2, 1.7))
        orb(p, "jade", heart + (0, 0, 0.3), (1.5, 1.5, 1.2), 8, 5, 2.1, light=13)
        for i, a in enumerate((-46, 0, 46)):
            q = turned(0, 0, a - s * 10)
            p.horn(["drake", "drake", "ivory"], (heart + q @ (0, 2.3, -0.3), heart + q @ (0, 2.1, 1.5), heart + q @ (0, 0.5, 2.1)), 1.0, 0.35, 5)
            _ = i
        q = turned(0, 0, 180 - s * 10)
        p.horn(["drake", "ivory"], (heart + q @ (0, 2.2, 0), heart + q @ (0, 1.8, 1.4), heart + q @ (0, 0.7, 1.9)), 0.9, 0.35, 4)
    p.gem((0, -2.3, 2.9), 2.2, (0, 180, 0), "jade", light=14)
    glitter(p, (on(-3.6, 5.6, 2.2), on(3.8, 8.6, 2.2), on(-4.4, 13.4, 2.4), on(4.6, 16.0, 2.2), on(1.6, 11.6, 2.8)), "#a0ffc0", 1.6)
    return p


# ---- mchosting --------------------------------------------------------------------------------------------

FONT = {
    "M": ("x...x", "xx.xx", "x.x.x", "x...x", "x...x", "x...x"), "C": (".xxx", "x...", "x...", "x...", "x...", ".xxx"), "H": ("x..x", "x..x", "xxxx", "x..x", "x..x", "x..x"),
    "O": (".xx.", "x..x", "x..x", "x..x", "x..x", ".xx."), "S": (".xxx", "x...", ".xx.", "...x", "...x", "xxx."), "T": ("xxx", ".x.", ".x.", ".x.", ".x.", ".x."),
    "I": ("x", "x", "x", "x", "x", "x"), "N": ("x...x", "xx..x", "x.x.x", "x..xx", "x...x", "x...x"), "G": (".xxx", "x...", "x...", "x.xx", "x..x", ".xxx"),
}


def lettering(text, tones=("#0890a8", "#30f0f8", "#ffffff"), frames=16):
    """Glowing letters, a gleam runs along them; frames as wide as the text."""
    w = sum(len(FONT[c][0]) + 1 for c in text) - 1
    out = []
    for i in range(frames):
        image, x0 = Image.new("RGBA", (w, 6), (0, 0, 0, 0)), 0
        for c in text:
            for y, row in enumerate(FONT[c]):
                for x, dot in enumerate(row):
                    if dot == "x":
                        d = (x0 + x + y - (w + 24) * i / frames + 12)
                        image.putpixel((x0 + x, y), tuple(int(q) for q in ramp(tones, 0.55 + 0.45 * max(0, 1 - abs(d) / 5))) + (255,))
            x0 += len(FONT[c][0]) + 1
        out.append(image)
    return out


def dashes(tones, w=96, h=4, parts=6, frames=16, back=False):
    """A band of light with gaps that runs around a ring."""
    out = []
    for i in range(frames):
        image = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        for x in range(w):
            k = ((x + 0.5) / w * parts + (-1 if back else 1) * i / frames) % 1
            if k < 0.78:
                for y in range(h):
                    image.putpixel((x, y), tuple(int(q) for q in ramp(tones, k / 0.78 * (0.75 if y in (0, h - 1) else 1))) + (255,))
        out.append(image)
    return out


def blinks(size, seed, frames=16):
    """The front of a server: slots and small lights that blink."""
    import random

    rnd = random.Random(seed)
    dots = [(x, y, rnd.randrange(frames), rnd.choice(("#30f8f8", "#30f8f8", "#ffc830", "#60ff80"))) for y in range(2, size - 1, 3) for x in range(2, size - 2, 2)]
    out = []
    for i in range(frames):
        image = Image.new("RGBA", (size, size), rgb("#0c2438") + (255,))
        for y in range(size):
            for x in range(size):
                if x in (0, size - 1) or y in (0, size - 1):
                    image.putpixel((x, y), rgb("#4cc8e0" if x == 0 or y == 0 else "#18607c") + (255,))
                elif y % 3 == 1:
                    image.putpixel((x, y), rgb("#04101c") + (255,))
        for x, y, q, c in dots:
            if (i - q) % frames < 9:
                image.putpixel((x, y), rgb(c) + (255,))
        out.append(image)
    return out


def coin(p, at, r, m, thick=1.0):
    """A great golden coin with a raised rim and an M."""
    n = 20
    ring = lambda q, z: [np.array(at, float) + m @ np.array((math.sin(a) * q, math.cos(a) * q, z)) for a in np.linspace(0, 2 * math.pi, n, False)][::-1]  # noqa: E731
    t = thick / 2
    skin(p, lambda k, i: "coinfield" if k == 2 else "gold", [ring(r, t), ring(r, -t), ring(r * 0.86, -t), ring(r * 0.82, -t * 0.35)], span=(0.72, 0.72), tone=lambda k, i: (-0.12 if k == 2 else 0) + 0.12 * math.cos(2 * math.pi * (i - 2) / n) * (1 if k != 2 else -1), lids="az", light=5)
    for i in range(n):  # the milled edge
        k = m @ turned(0, 0, 360 / n * i)
        p.box("gold", np.array(at, float) + k @ (0, r, 0), (0.35, 0.3, thick * 0.9), k, edge=0.6)
    solid(p, at, (r * 1.3, r * 1.3, thick * 0.5), m)
    q = lambda x, y: np.array(at, float) + m @ np.array((x, y, -t * 0.7))  # noqa: E731
    h = r * 0.52
    for a, b in (((-h, -h), (-h, h)), ((h, -h), (h, h)), ((-h, h), (0, -h * 0.25)), ((h, h), (0, -h * 0.25))):
        a, b = q(*a), q(*b)
        p.box("bloom", (a + b) / 2, (r * 0.24, float(np.linalg.norm(b - a)) + r * 0.2, 0.7), along(b - a, m @ (0, 0, 1)), light=10, edge=0.8)


def mchosting_cape():
    """The cape of mchosting.pl: a great golden coin in turning rings of turquoise light, circuits that pulse over dark blue
    cloth, the name of the server, small servers with blinking lights under the hem."""

    def circuits(x, y, u, t):
        a, b = x % 12, y % 16
        n = (x // 12 * 5 + y // 16 * 3) % 4
        if b == 8 and a < 8 or a == 7 and (b < 8 if n % 2 else b > 8) or (a, b) in ((1, 7), (1, 9), (0, 8)):
            return "#0c4c64"
        return None

    rnd = Piece(641).rnd
    p, place, at, on = begin(641, cloth(rnd, ("#081828", "#0a2034", "#0c2c44", "#0c3854"), ("#d0ffff", "#28e8f0", "#0c7c90"), circuits), "#020a14")
    middle, out = at(0, 7.4, 1.7)
    m = facing(out)
    w, h = 56, 76
    lines = [[(28, 28), (28 + s * a, 28 + b), (28 + s * (a + c), 28 + b), (28 + s * (a + c), 28 + b + d)] for s in (-1, 1) for a, b, c, d in ((6, -14, 10, -8), (14, 6, 8, 12), (8, 18, 12, 14), (4, 24, 4, 20))]
    light = glow_lines(w, h, lines, ("#064c60", "#10c0d0", "#d8ffff"), wide=1)
    for i in range(3):
        a, b = on(0, 0.6 + 6.33 * i, 0.55), on(0, 0.6 + 6.33 * (i + 1), 0.55)
        p.picture(light, (a + b) / 2, (13.2, float(np.linalg.norm(b - a)) + 0.05, 0.0), along(a - b, (0, 0, -1)), sides="ns", light=15, rect=(0, round(h * i / 3), w, round(h * (i + 1) / 3)))
    coin(p, middle, 3.7, m, 1.2)
    glow = ("#046c84", "#10d0e0", "#a8ffff", "#ffffff")
    hoop(p, middle + out * 0.2, 4.7, m @ turned(90, 0, 0), None, 0.75, 0.35, 20, dashes(glow), 15)
    hoop(p, middle + out * 0.1, 5.7, m @ turned(90, 0, 0) @ turned(16, 0, 10), None, 0.55, 0.3, 20, dashes(("#8c4c04", "#ffb820", "#fff4b0"), 96, 3, 4, back=True), 14)
    for i in range(4):
        q = m @ turned(0, 0, 90 * i + 45)
        p.box("neon", middle + q @ (0, 4.75, -0.1), (1.15, 1.15, 0.9), q @ turned(0, 0, 45), light=15, edge=0.6)
        p.box("gold", middle + q @ (0, 4.75, 0.15), (1.7, 1.7, 0.6), q @ turned(0, 0, 45), edge=0.9)
    # the name
    sign, way = at(0, 15.6, 1.5)
    k = facing(way)
    p.box("navy", sign, (13.0, 3.1, 0.7), k, edge=0.9)
    for y in (-1.5, 1.5):
        p.box("gold", sign + k @ (0, y, -0.1), (13.4, 0.5, 0.95), k, edge=0.8)
    for s in (-1, 1):
        p.box("gold", sign + k @ (s * 6.6, 0, -0.1), (0.6, 3.6, 1.0), k, edge=0.8)
        p.gem(sign + k @ (s * 6.6, 0, -0.6), 1.5, k, "neon", light=15)
    text = lettering("MCHOSTING")
    tw, th = text[0].size
    p.picture(text, sign + k @ (0, 0, -0.42), (10.5, 10.5 * th / tw, 0.0), k @ turned(0, 180, 0), sides="ns", light=15)
    # small servers under the hem
    for i in range(7):
        spot, _ = place(0.06 + 0.88 * i / 6, 0.985, 0.35)
        long = (1.0, 1.9)[i % 2]
        p.box("gold", spot + (0, -long / 2, 0), (0.3, long, 0.3), edge=0.5)
        p.picture(blinks(9, 11 + i), spot + (0, -long - 0.9, 0), (1.9, 1.9, 1.7), sides="ns", light=12)
        p.box("navy", spot + (0, -long - 0.9, 0), (1.94, 1.94, 1.66), edge=0.8, sides="ewud")
    yoke(p, "navy", "gold", "neon", middle="neon")
    for s in (-1, 1):
        hoop(p, (s * 4.9, 0.2, 2.2), 2.3, turned(90, 0, 0), None, 0.5, 0.3, 12, dashes(glow, 48, 2, 3), 15)
    glitter(p, (on(-5.0, 3.2, 2.0), on(5.2, 11.6, 2.0), on(-4.8, 12.6, 2.0), on(1.8, 4.6, 3.2)), "#60f8ff", 1.8)
    return p


# ---- the pelt of a white wolf -----------------------------------------------------------------------------


def wolf_head(seed=653):
    """The head of a great white wolf that looks along -z, its zero is the middle of the skull."""
    p = Piece(seed, "#101c3c")
    orb(p, "wolfwhite", (0, 0, 0), (2.5, 2.05, 2.3), 12, 6, 2.4, span=(0.72, 0.45))
    tube(p, "wolfwhite", [(0, 0.1, -1.2), (0, -0.25, -2.6), (0, -0.55, -3.9), (0, -0.7, -4.9)], [(1.65, 1.35), (1.2, 1.0), (0.95, 0.8), (0.8, 0.62)], 8, span=(0.6, 0.72), k=2.6)
    tube(p, "wolfgrey", [(0, 1.25, -0.9), (0, 0.72, -2.6), (0, 0.2, -4.0), (0, 0.0, -5.0)], [(0.75, 0.45), (0.55, 0.3), (0.45, 0.24), (0.4, 0.2)], 6, span=(0.62, 0.5))
    tube(p, "wolfwhite", [(0, -1.2, -1.2), (0, -1.65, -2.6), (0, -1.95, -4.0)], [(1.15, 0.6), (0.8, 0.42), (0.5, 0.3)], 6, span=(0.4, 0.55))
    p.box("rosy", (0, -1.42, -3.0), (0.9, 0.25, 2.2), (12, 0, 0), edge=0.3)
    orb(p, "inkblack", (0, -0.3, -5.1), (0.62, 0.46, 0.42), 6, 3, 2.4)
    for s in (-1, 1):
        p.horn("ivory", ((s * 0.62, -0.95, -4.4), (s * 0.66, -1.7, -4.55), (s * 0.55, -2.4, -4.3)), 0.5, 0.2, 3)
        p.horn("ivory", ((s * 0.42, -1.75, -3.8), (s * 0.42, -1.1, -3.95)), 0.36, 0.18, 2)
        for z in (-3.5, -2.8):
            p.box("ivory", (s * (0.78 - 0.08 * (z + 3.5)), -1.2, z), (0.24, 0.45, 0.3), (0, 0, 0), edge=0.2)
        # eyes under heavy brows
        p.box("inkblack", (s * 1.18, 0.42, -2.02), (1.35, 0.8, 0.4), (0, s * -24, s * 16), edge=0)
        p.box("neon", (s * 1.2, 0.44, -2.22), (0.95, 0.5, 0.2), (0, s * -24, s * 18), light=15, edge=0)
        p.box("wolfgrey", (s * 1.2, 0.98, -2.1), (1.75, 0.55, 0.8), (12, s * -24, s * 20), edge=0.3)
        ear(p, "wolfwhite", "wolfgrey", (s * 1.65, 1.55, 0.4), (s * 0.3, 1, 0.12), 1.9, 2.9, 0.75, (s * 0.25, 0.15, -1), 0.4, tuft=("#b8cae8", "#ffffff"))
        for i, (x, y, z, a, long) in enumerate(((2.1, 0.5, 0.1, 68, 2.3), (2.2, -0.4, 0.0, 96, 2.7), (2.0, -1.2, 0.1, 122, 2.5), (1.3, -1.8, 0.3, 150, 2.3))):  # cheeks
            q = turned(0, 0, -s * a)
            p.slice(lock(1.5, long, WHITE), (s * x, y, z), q @ (0, 1, 0) + (0, 0, 0.25), (0, 0, -1), 0.0, sides="ns", lift=0)
            _ = i
    marks = glow_lines(10, 12, [[(4, 11), (4, 6), (1, 3), (1, 0)], [(5, 11), (5, 6), (8, 3), (8, 0)], [(4, 2), (5, 2)]], ("#0c6c8c", "#40f0f0", "#f0ffff"))
    p.picture(marks, (0, 1.72, -1.62), (1.9, 2.3, 0.0), turned(-52, 0, 0), sides="n", light=15)
    return p


def wolf_cape():
    """The pelt of a white wolf over a night full of northern lights: its head with burning eyes on the back, its fur over the
    shoulders, curtains of light that rise from crystals of ice at the hem."""
    p = Piece(647, "#040c24")
    rnd = p.rnd
    place, at = drape(p, night_cloth(rnd, 60, 80))
    on = lambda x, y, off=0.0: at(x, y, off)[0]  # noqa: E731
    lights = ("#c8fff4", "#50f4d0", "#20a8e0", "#5848d8", "#8c30c0")
    for x, y0, wide, high, off, n in ((0.0, 19.6, 13.6, 10.4, 0.8, 7), (-1.0, 20.0, 10.4, 8.4, 1.8, 6), (1.6, 20.2, 9.6, 6.6, 2.7, 6)):
        path = [on(x + wide * (i / n - 0.5), y0, off + 0.55 * math.sin(i * 1.9)) for i in range(n + 1)]
        veil(p, path, curtain(rnd, 56, 40, tones=lights), high, (0, 1, -0.13), 15)
    for i in range(11):
        spot, _ = place(0.03 + 0.94 * i / 10, 0.965, 0.6)
        shard(p, spot + (0, 0.9, 0), ((i - 5) * 0.05, -1, 0.12), (3.2, 4.6, 3.6, 5.4, 4.0, 5.8)[min(i, 10 - i)], 1.5, ("#1c78c0", "#64d0ff", "#d0fcff", "#ffffff"), light=10, core=i % 2 == 1)
    # the pelt: three rows of long hair, each over the one below it
    for y, off, n, long in ((6.4, 0.8, 7, 4.6), (4.0, 1.3, 7, 4.4), (1.7, 1.8, 6, 4.2)):
        half = 4.6 + 0.125 * y
        spots = [at(-half + 2 * half * (i + 0.5) / n, y, off - 0.05 * (i % 2)) for i in range(n)]
        pelt(p, [(q, w + np.array(((q[0]) * 0.05, 0, 0))) for q, w in spots], 2 * half / n * 1.3, long, WHITE, 0.82, 1, stretch=lambda i, n=n: 1.0 + 0.22 * math.sin(math.pi * (i + 0.5) / n))
    for s in (-1, 1):  # its paws hang at both sides
        line = [on(s * 4.6, 2.6, 1.4), on(s * 5.7, 5.8, 1.7), on(s * 5.9, 8.6, 1.9), on(s * 6.0, 10.6, 1.9)]
        tube(p, "wolfwhite", line, [(1.7, 1.0), (1.45, 1.0), (1.05, 0.9), (0.9, 0.8)], 7, (0, 0, 1), span=(0.7, 0.5))
        orb(p, "wolfwhite", line[-1] + (0, -0.9, 0.3), (1.3, 1.05, 1.2), 8, 4, 2.4)
        for i, (y, a, long) in enumerate(((4.6, 38, 3.0), (6.4, 30, 2.8), (8.2, 24, 2.4))):
            q = turned(0, 0, 180 + s * a)
            p.slice(lock(1.7, long, WHITE), on(s * (5.4 + 0.12 * y), y, 1.4), q @ (0, 1, 0) + (0, 0, 0.15 + 0.05 * i), (0, 0, 1), 0.0, sides="ns")
        for i in (-1, 0, 1):
            foot = line[-1] + (i * 0.7, -1.6, 0.8)
            p.horn("inkblack", (foot, foot + (0, -0.6, 0.35), foot + (0, -1.25, 0.2)), 0.42, 0.2, 2)
    middle, out = at(0, 5.0, 3.5)
    head = wolf_head()
    p.put(head, middle, facing(out) @ turned(-14, 0, 0), size=1.12)
    line = p.path(((-5.5, 0.3, 0.9), (-2.6, -0.7, 1.9), (2.6, -0.7, 1.9), (5.5, 0.3, 0.9)), 8)
    tube(p, "wolfwhite", line, [(1.35, 1.25)] * 9, 8, (0, 0, 1), span=(0.8, 0.5))
    p.round("teal", (4.9, 0.3, 2.1), 1.75, 1.0, (90, 0, 0), True)
    p.picture(ring_of_runes(), (4.9, 0.3, 2.75), (3.0, 3.0, 0.0), sides="s", light=15, pair=True)
    p.box("neon", (4.9, 0.3, 2.75), (0.95, 0.95, 0.6), (0, 0, 45), True, light=15, edge=0.3)
    light = wings3d_kit.sparkle("#ffffff", "#8cffe8")
    for i, (x, y, off) in enumerate(((-3.0, 11.6, 2.6), (3.4, 12.8, 2.6), (0.4, 14.6, 3.4), (-4.6, 16.0, 2.6), (4.8, 17.0, 3.0))):
        p.picture(light[i * 3 % 8 :] + light[: i * 3 % 8], on(x, y, off), (1.7, 1.7, 0.0), sides="ns", light=15)
    return p


PIECES = {
    "peleryna_gwiazdy_avalonu": (avalon_cape, "cape"),
    "peleryna_spektrum": (prism_cape, "cape"),
    "peleryna_nocnych_szczytow": (peaks_cape, "cape"),
    "peleryna_bursztynowa": (amber_cape, "cape"),
    "peleryna_otchlani": (abyss_cape, "cape"),
    "peleryna_smoczej_luski": (dragon_cape, "cape"),
    "peleryna_mchosting": (mchosting_cape, "cape"),
    "plaszcz_zorzy": (wolf_cape, "cape"),
}
JOINTS = {name: CAPE_JOINTS for name in PIECES}
