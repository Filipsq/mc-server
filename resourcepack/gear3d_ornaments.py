"""Small treasures that fly over a player's head: a halo and a crown that hover there, six others that circle around it. Their
middle is their zero, the crown looks to -z like the player. Tools: gear3d_beasts.py, gear3d_form.py."""

import math

import numpy as np
from PIL import Image

import wings3d_kit
from gear3d_beasts import coat_of, orb, spot, tube
from gear3d_cloaks import crystal
from gear3d_critters import bubble
from gear3d_form import around, glass, plate, rope, skin, solid, spread, thick_star
from gear3d_hats import glints
from gear3d_hoods import fox_fire
from gear3d_kit import CORNER, MATERIALS, Piece, along, mix, rgb, turned, unit
from gear3d_packs import RUNES
from gear3d_parts import veil
from gear3d_skies import pixels_of

MATERIALS.update({
    "halo": (("#ffac20", "#ffc83c", "#ffdc68", "#ffeea0", "#fffbd8", "#ffffff"), "plain", 0.1, 0.0),
    "aether": (("#38a8ff", "#60ccff", "#98ecff", "#ccfbff", "#ffffff", "#ffffff"), "plain", 0.12, 0.2),
    "halfaether": (("#1c68e0", "#2c8cff", "#58b8ff", "#90e0ff", "#d0f8ff", "#ffffff"), "plain", 0.12, 0.2),
    "giant": (("#606070", "#8c8c9c", "#b8b8c8", "#dcdce8", "#f8f8ff", "#ffffff"), "plain", 0.0, 0.0),
    "seashell": (("#b85c94", "#e08cb8", "#ffbcd4", "#ffe0e8", "#fffaf4", "#ffffff"), "plain", 0.16, 0.4),
    "grimoire": (("#200a3c", "#38125c", "#582088", "#7c34b8", "#ac64ec", "#e0b8ff"), "lacquer", 0.2, 0.9),
    "endheart": (("#8c10d0", "#c02cf4", "#f060ff", "#ffa8ff", "#ffe8ff", "#ffffff"), "cut", 0.2, 0.6),
    "endrod": (("#6c2cd0", "#9048f4", "#b478ff", "#d4acff", "#f4e4ff", "#ffffff"), "enamel", 0.2, 0.9),
    "endglass": (("#7868b8", "#a898e0", "#d4c8ff", "#f0eaff", "#ffffff", "#ffffff"), "plain", 0.16, 0.8),
})


def circle(r, n, y=0.0, turn=0.0, m=None, at=(0, 0, 0)):
    """n places on a circle that lies around the height of m; the first one is in front."""
    m = np.eye(3) if m is None else m
    return [np.array(at, float) + m @ np.array((math.sin(a) * r, y, -math.cos(a) * r)) for a in np.linspace(0, 2 * math.pi, n, False) + math.radians(turn)]


def torus(p, mat, r, thick, n=20, sides=6, m=None, **more):
    """A round ring that lies around the height of m."""
    rings = [circle(r + thick * math.cos(g), n, thick * math.sin(g), 0, m) for g in np.linspace(-math.pi, math.pi, sides + 1)]
    skin(p, mat, rings, **more)


def twinkles(p, spots, colour, size=1.5):
    light = wings3d_kit.sparkle("#ffffff", colour)
    for i, at in enumerate(spots):
        for turn in (0, 90):
            p.picture(light[i * 3 % 8 :] + light[: i * 3 % 8], at, (size, size, 0.0), (0, turn + 30 * i, 0), light=15)


def rays(w=96, h=12, frames=16, tones=("#fffbe0", "#ffdc70")):
    """Light that falls from a ring in stripes, live frames; the brightest at its upper edge. They wander once around."""
    out = []
    x = np.arange(w)
    for f in range(frames):
        t = 2 * math.pi * f / frames
        high = 0.55 + 0.25 * np.sin(x / w * 2 * math.pi * 5 + t) + 0.2 * np.sin(x / w * 2 * math.pi * 13 - 2 * t)
        image = np.zeros((h, w, 4), np.uint8)
        for y in range(h):
            k = np.clip(high - (y + 0.5) / h, 0, 1)
            image[y, :, :3] = np.array(rgb(tones[0])) * (1 - y / h) + np.array(rgb(tones[1])) * (y / h)
            image[y, :, 3] = np.where(k > 0, 40 + 170 * k, 0)
        out.append(Image.fromarray(image, "RGBA"))
    return out


def halo():
    """A ring of light with golden rays around it and light that falls from it. None of its sides looks straight down, where
    the game would leave it dark."""
    p = Piece(901, "#a86c10")
    n = 20
    skin(p, "halo", [circle(4.6, n, 0.5), circle(5.05, n, 1.35), circle(4.6, n, 2.0)], light=15, span=(0.7, 0.45))
    skin(p, "halo", [circle(4.2, n, 1.25), circle(4.6, n, 0.5)], light=15, span=(0.5, 0.5))
    skin(p, "halo", [circle(4.6, n, 2.0), circle(4.2, n, 1.25)], light=15, span=(0.7, 0.6))
    rope(p, "gold", circle(5.6, n), 0.36, 0.5, closed=True, light=6, edge=0.9)
    for i in range(n):
        out, side = circle(1, n)[i], circle(1, n, turn=90)[i]
        if i % 2:
            rope(p, "gold", (out * 4.75 + (0, 0.8, 0), out * 5.55), 0.26, 0.34, (0, 1, 0), light=6, edge=0.6)
            continue
        foot, tip = out * 5.7, out * (9.0 if i % 4 == 0 else 7.7)
        for y in (-1, 1):  # a ray of four slanted sides, higher than wide
            for x in (-1, 1):
                q = [foot + (0, 0.72 * y, 0), foot + side * 0.5 * x, tip]
                plate(p, "gold", q if x * y > 0 else [q[1], q[0], q[2]], 0.08 * x, (1.0, 0.7), light=8)
        p.box("bloom", foot, (0.8, 0.8, 0.8), along(out, (0, 1, 0)) @ CORNER, light=14, edge=0.3)
    veil(p, [*circle(4.4, 16, 0.9), circle(4.4, 16, 0.9)[0]], rays(), 3.1, up=(0, -1, 0), light=15)
    twinkles(p, ((3.4, 1.4, -4.6), (-5.4, 1.2, 1.6), (4.0, 1.6, 4.0), (-2.2, 1.7, -5.4)), "#ffe27a", 1.5)
    return p


def page(w=18, h=28, frames=16, seed=3):
    """A page of a book of spells: lines of writing, a light runs down over them, live frames."""
    rng = np.random.default_rng(seed)
    ink = np.zeros((h, w), bool)
    for y in range(4, h - 3, 3):
        x = 2
        while x < w - 3:
            long = int(rng.integers(1, 4))
            ink[y, x : min(w - 2, x + long)] = True
            ink[y - 1, x] = rng.random() < 0.5
            x += long + 1
    out = []
    for f in range(frames):
        image = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        for y in range(h):
            for x in range(w):
                c = mix("#fff6dc", "#e8cc94", max(0.0, abs(x + 0.5 - w / 2) / w * 1.2 - 0.25) + 0.25 * (y in (0, h - 1)))
                if ink[y, x]:
                    near = abs((y / h - f / frames + 0.5) % 1 - 0.5) * h
                    c = mix("#c040ff", "#7c4c9c", min(1, near / 6))
                image.putpixel((x, y), tuple(int(q) for q in c) + (255,))
        out.append(image)
    return out


def spell_book():
    """A book of spells that flies with its covers for wings: a page turns by itself, signs rise from it."""
    p = Piece(903, "#1c0834")
    m0 = turned(-24, 0, 0)  # its pages look a little to the front
    text = page()
    for s in (-1, 1):
        k = m0 @ turned(0, 0, s * 17)
        # the cover, with golden corners and an eye that shines on its outer side
        p.box("grimoire", k @ (s * 2.75, -0.55, 0), (5.1, 0.42, 7.2), k, edge=0.9)
        for z in (-3.4, 3.4):
            rope(p, "gold", (k @ (s * 0.5, -0.55, z), k @ (s * 5.2, -0.55, z)), 0.36, 0.56, k[:, 1], edge=0.8)
            p.box("gold", k @ (s * 4.75, -0.6, z * 0.9), (1.4, 0.62, 1.4), k, edge=0.9)
            p.box("bloom", k @ (s * 4.75, -0.92, z * 0.9), (0.5, 0.3, 0.5), k @ turned(0, 45, 0), light=9, edge=0.3)
        rope(p, "gold", (k @ (s * 5.25, -0.55, -3.5), k @ (s * 5.25, -0.55, 3.5)), 0.36, 0.56, k[:, 1], edge=0.8)
        thick_star(p, k @ (s * 2.7, -0.76, 0), 1.75, k @ turned(-90, 0, 0) @ turned(0, 0, 0), deep=0.42, light=11)
        p.gem(k @ (s * 2.7, -1.05, 0), 1.15, k @ turned(-90, 0, 0), "amethyst", light=15)
        # the pages: a block that bends away from the spine
        bend = [k @ np.array((s * x, y, 0)) for x, y in ((0.0, 0.1), (0.5, 0.95), (1.5, 1.32), (2.8, 1.18), (3.9, 0.72), (4.75, 0.3))]
        w = text[0].width
        far = np.concatenate([[0], np.cumsum([np.linalg.norm(b - a) for a, b in zip(bend, bend[1:])])])
        for i, (a, b) in enumerate(zip(bend, bend[1:])):
            x = unit(b - a) * s
            face = np.stack([x, np.cross(k[:, 2], x), k[:, 2]], 1) @ turned(-90, 0, 0)
            u0, u1 = (round(q / far[-1] * w) for q in (far[i], far[i + 1]))
            rect = (u0, 0, u1, text[0].height) if s > 0 else (w - u1, 0, w - u0, text[0].height)
            frames = text if s > 0 else text[8:] + text[:8]
            p.picture(frames, (a + b) / 2, (float(np.linalg.norm(b - a)) + 0.04, 6.5, 0.0), face, sides="s", light=9, rect=rect)
        for z in (-3.25, 3.25):  # its edges
            row = [q + k[:, 2] * z for q in bend] + [k @ np.array((s * 4.75, -0.35, z)), k @ np.array((0, -0.35, z))]
            row = row if (z > 0) == (s < 0) else row[::-1]
            plate(p, "ivory", row, span=(0.75, 0.5))
        a, b = bend[-1], k @ np.array((s * 4.75, -0.35, 0))
        x = np.cross(unit(a - b), k[:, 2]) * -s
        p.box("ivory", (a + b) / 2 - x * 0.05, (0.12, float(np.linalg.norm(a - b)), 6.5), np.stack([x, unit(a - b), np.cross(x, unit(a - b))], 1), edge=0.3)
    # the spine with golden bands
    tube(p, "grimoire", [m0 @ (0, -0.75, z) for z in (-3.6, 0, 3.6)], [(0.95, 0.5)] * 3, 8, m0[:, 1])
    for z in (-2.7, 0, 2.7):
        p.box("gold", m0 @ (0, -0.95, z), (1.9, 0.72, 0.5), m0, edge=0.9)
    # the page that turns
    leaf = [m0 @ np.array((x, y, 0)) for x, y in ((0.0, 0.4), (0.25, 2.0), (0.95, 3.4), (2.05, 4.2))]
    for i, (a, b) in enumerate(zip(leaf, leaf[1:])):
        y = unit(b - a)
        p.box("ivory", (a + b) / 2, (0.12, float(np.linalg.norm(b - a)) + 0.06, 6.2), np.stack([np.cross(y, m0[:, 2]), y, m0[:, 2]], 1), edge=0.2, light=6, tone=0.05 * i)
    # its ribbon
    line = p.path((m0 @ (0.3, -0.6, 3.6), m0 @ (0.4, -1.0, 4.6), m0 @ (0.9, -2.6, 4.6), m0 @ (0.3, -4.0, 5.4)), 4)
    for i, (a, b) in enumerate(zip(line, line[1:])):
        p.box("cherryred", (a + b) / 2, (0.95, float(np.linalg.norm(b - a)) + 0.12, 0.2), along(b - a, m0[:, 2]), edge=0.4, tone=0.06 * (-1) ** i)
    # signs that rise from it
    for i, (x, y, z, size) in enumerate(((-2.4, 3.2, -0.6, 1.5), (3.3, 4.6, 0.4, 1.3), (-0.6, 5.6, 0.6, 1.2), (-3.6, 5.3, 0.8, 0.95))):
        for turn in (0, 90):
            p.picture(pixels_of(RUNES[i], {"x": "#f0a0ff" if i % 2 else "#d060ff"}), (x, y, z), (size * 5 / 7, size, 0.0), (0, turn + 25 * i, 0), light=15)
    twinkles(p, ((1.4, 3.0, -2.6), (-4.8, 2.4, 2.2), (5.6, 2.8, -2.6)), "#e07cff", 1.4)
    return p


def nether_star():
    """A star cut from light: four great points and four small ones, shards and a thin ring of gold that float around it."""
    p = Piece(905, "#3c78d0")
    for turn, arms, deep in ((0, (6.4, 4.6, 5.8, 4.6), 1.9), (90, (6.39, 4.4, 5.79, 4.4), 1.85)):
        for half in (0, 180):
            thick_star(p, (0, 0, 0), arms if half == 0 else (arms[0], *arms[:0:-1]), turned(0, turn + half, 0), ("aether", "halfaether"), 4, deep, 14, 0.4)
    m = turned(16, 0, 24)
    torus(p, "gold", 5.4, 0.2, 20, 4, m, light=6, span=(0.95, 0.7))
    for i, at in enumerate(circle(5.4, 4, 0, 30, m)):
        p.box(("azure", "bloom")[i % 2], at, (0.95 - 0.2 * (i % 2),) * 3, m @ CORNER, light=14, edge=0.5)
        way = unit(turned(0, 0, 45 + 90 * i) @ np.array((0.0, 1, 0.12 * (-1) ** i)))
        crystal(p, way * 4.5, way, 0.5, 1.7, "aether", (0, 0, 1), 14, 5)
        crystal(p, way * 4.55, -way, 0.44, 0.8, "aether", (0, 0, 1), 14, 5)
    twinkles(p, ((2.4, 3.8, -2.2), (-3.4, -2.6, -2.4), (2.6, -3.6, 2.4), (-2.6, 3.6, 2.6)), "#9ce4ff", 1.7)
    return p


def surf(w=96, h=10, frames=16):
    """The waves of the sea around a ring, live frames: they roll once around."""
    out = []
    x = np.arange(w)
    for f in range(frames):
        t = 2 * math.pi * f / frames
        image = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        for i in x:
            k = (i / w * 8 - f / frames * 1) % 1  # eight crests, each moves on to the next one
            top = h * (0.62 - 0.5 * (1 - k) ** 1.7 + 0.08 * math.sin(i / w * 2 * math.pi * 3 + t))
            for y in range(h):
                if y >= top:
                    c = "#ffffff" if y < top + 1.4 else "#90f0ff" if y < top + 3 else "#30b4f0" if (i + y) % 5 else "#5cd0ff"
                    image.putpixel((int(i), y), rgb(c) + (255 if y < h - 2 else 170,))
        out.append(image)
    return out


def small_fish(p, at, m, size=1.0, mat="koi"):
    """A small fish that swims along -z of m."""
    at = np.array(at, float)
    tube(p, mat, [at + m @ (0, 0, z * size) for z in (-1.3, -0.8, 0.0, 0.7, 1.2)], [(q * size * 0.62, q * size) for q in (0.24, 0.55, 0.66, 0.42, 0.16)], 6, m[:, 1], light=5)
    for way, long in (((0, 0.75, 1), 1.25), ((0, -0.75, 1), 1.1)):
        tip = at + m @ (np.array(way) * long * size + (0, 0, 1.0 * size))
        plate(p, "snowball", [at + m @ (0, 0, 1.0 * size), tip, at + m @ (0, way[1] * 0.1 * size, 1.9 * size)], sides="ns", light=6)
    plate(p, "snowball", [at + m @ (0, 0.55 * size, -0.4 * size), at + m @ (0, 1.25 * size, 0.35 * size), at + m @ (0, 0.5 * size, 0.6 * size)], sides="ns", light=6)
    for s in (-1, 1):
        p.box("inkblack", at + m @ (s * 0.3 * size, 0.12 * size, -0.95 * size), (0.14 * size, 0.24 * size, 0.24 * size), m, edge=0)


def sea_heart():
    """The heart of the sea: a drop of the deep in a shell with golden edges, among corals; waves run around it and two fish
    follow each other."""
    p = Piece(907, "#041c4c")

    def deep(x, y, z):
        return np.clip(np.sin(y * 1.9 + 1.3 * np.sin(np.arctan2(x, z) * 2) + 0.8) * 1.6 - 0.4, 0, 1)

    orb(p, "deepwater", (0, 0, 0), (2.75, 2.75, 2.75), 14, 8, 2.0, end=76, light=10, span=(0.7, 0.35), paint=coat_of([("#50e8ff", lambda x, y, z: deep(x, y, z) * 0.8), ("#ffffff", lambda x, y, z: np.clip(deep(x, y, z) * 3 - 2.35, 0, 1))], 110))
    rings = [around(math.sin(math.radians(t)) * 3.2, math.cos(math.radians(t)) * 3.2, 2.0, 14) for t in (-62, -36, -12, 12, 36, 62)]
    glass(p, rings, "#a0f0ff", 34, 16, 11)
    # the shell that holds it: ribs that open like a fan, their edges of gold; corals grow beside it
    n = 11
    for i in range(n):
        a, b, c = (2 * math.pi * (i + d) / n for d in (0, 0.5, 1))
        place = lambda g, q, y: np.array((math.sin(g) * q, -4.2 + y, -math.cos(g) * q))  # noqa: E731
        for y0, y1, r0, r1, bulge in ((0.0, 0.9, 0.5, 2.1, 0.3), (0.9, 2.1, 2.1, 3.35, 0.4)):
            for g0, g1, out0, out1, tone in ((a, b, 0, bulge, 0.12), (b, c, bulge, 0, -0.1)):
                far0, far1 = (0 if y0 == 0 else 0.35 * (k > 0) for k in (out0, out1))
                high = 0.5 if y1 > 2 else 0.0  # the ridge of a rib stands higher than its edges
                q = [place(g1, r0 + far1, y0), place(g0, r0 + far0, y0), place(g0, r1 + out0, y1 + high * (out0 > 0)), place(g1, r1 + out1, y1 + high * (out1 > 0))]
                plate(p, "seashell", q, tone, (0.85, 0.5) if y1 > 2 else (0.6, 0.35), sides="ns", light=4)
        rope(p, "gold", (place(a, 3.35, 2.1), place(b, 3.75, 2.6), place(c, 3.35, 2.1)), 0.3, 0.3, (0, 1, 0), light=3, edge=0.8)
    orb(p, "seashell", (0, -4.2, 0), (0.75, 0.5, 0.75), 8, 3, 2.2, light=4)
    for g, mat, high in ((40, "coral", 0.95), (165, "talon", 0.85), (285, "coral", 0.8)):
        k = turned(0, -g, 0)
        root = k @ np.array((0, -3.2, -3.0))
        for way, long in (((0.1, 1, -0.35), 3.4), ((-0.75, 1, -0.5), 2.4), ((0.8, 1, -0.45), 2.6)):
            way = unit(k @ np.array(way))
            mid = root + way * long * 0.55 * high
            p.horn(mat, (root, mid, root + way * long * high + (0, 0.5, 0)), 0.66, 0.36, 3, light=9)
            p.horn(mat, (mid, mid + unit(way + k @ np.array((0.8, 0.2, 0))) * 0.9 * high), 0.4, 0.28, 1, light=9)
    # the waves and the fish
    m = turned(9, 0, -12)
    waves = surf()
    path = circle(4.7, 16, -0.75, 0, m)
    veil(p, [*path, path[0]], waves, 1.7, up=tuple(m @ (0, 1, 0)), light=11)
    path = circle(4.25, 16, -0.8, 0, m)
    veil(p, [*path, path[0]], waves[5:] + waves[:5], 1.35, up=tuple(m @ (0, 1, 0)), light=10)
    for a in (35, 215):
        k = m @ turned(0, -a - 90, 0)
        small_fish(p, m @ np.array((math.sin(math.radians(a)) * 5.0, 1.15, -math.cos(math.radians(a)) * 5.0)), k @ turned(14, 0, 0), 1.0)
    rise = bubble()
    for i, (x, y, z, size) in enumerate(((3.6, 3.4, -1.2, 1.1), (-3.3, 4.2, 1.4, 0.9), (-3.9, -2.8, -2.4, 1.0), (2.6, -3.6, 2.8, 0.8))):
        for turn in (0, 90):
            p.picture(rise[i * 2 :] + rise[: i * 2], (x, y, z), (size, size, 0.0), (0, turn, 0), light=14)
    return p


def soul_lantern():
    """A lantern with the blue fire of souls: iron like lace, silver points, wisps that found the way to it."""
    p = Piece(909, "#0c1c44")

    def ring(y, r, n=6, **more):
        return around(y, r, 2.0, n, **{"spin": 30, **more})

    skin(p, "wrought", [ring(-4.5, 1.5), ring(-4.1, 2.7), ring(-3.4, 2.7), ring(-3.0, 2.1)], lids="az", span=(0.6, 0.35), tone=lambda r, i: 0.06 * (-1) ** i)
    skin(p, "wrought", [ring(1.0, 2.2), ring(1.3, 3.0), ring(1.7, 2.9), ring(3.0, 1.2), ring(3.6, 0.9)], lids="az", span=(0.65, 0.35), tone=lambda r, i: 0.08 * (-1) ** i)
    for y, r in ((-4.1, 2.75), (-3.4, 2.75), (1.35, 3.05)):
        rope(p, "silver", ring(y, r), 0.28, 0.28, closed=True, edge=0.9)
    low, high = [np.array(q) for q in ring(-3.1, 2.15)], [np.array(q) for q in ring(1.1, 2.15)]
    for i in range(6):
        rope(p, "wrought", (low[i], high[i]), 0.42, 0.42, unit(low[i] * (1, 0, 1)), edge=0.9)
        a, b = high[i] - (0, 1.3, 0), high[(i + 1) % 6] - (0, 1.3, 0)
        rope(p, "silver", (a, (a * 3 + b) / 4 + (0, 0.7, 0), (a + b) / 2 + (0, 1.15, 0), (a + b * 3) / 4 + (0, 0.7, 0), b), 0.22, 0.28, unit((a + b) * (1, 0, 1)), edge=0.7)
        corner = np.array(ring(1.35, 3.0)[i])
        out = unit(corner * (1, 0, 1))
        p.horn(["wrought", "silver"], (corner, corner + out * 0.75 + (0, 0.1, 0), corner + out * 0.7 + (0, 1.3, 0)), 0.5, 0.14, 3)
        rope(p, "silver", (ring(1.75, 2.9)[i], ring(3.05, 1.2)[i]), 0.24, 0.24, out, edge=0.8)
        q = [np.array(k) for k in (ring(-4.1, 2.7)[(i + 1) % 6], ring(-4.1, 2.7)[i], ring(-3.4, 2.7)[i], ring(-3.4, 2.7)[(i + 1) % 6])]
        _, m, *_ = spread(q)
        p.picture(pixels_of(RUNES[i % 4], {"x": "#90f0ff"}), sum(q) / 4 + m[:, 2] * 0.06, (0.5, 0.62, 0.0), m, sides="s", light=15)
    glass(p, [ring(-3.0, 2.05), ring(1.0, 2.05)], "#90dcff", 22, 16, 9)
    fire = fox_fire(12, 20, 16, ("#ffffff", "#c4fbff", "#5cd8ff", "#2c80ff"))
    for turn in (0, 60, 120):
        k = turn // 12
        p.picture(fire[k:] + fire[:k], (0, -1.0, 0), (2.9, 3.9, 0.0), (0, turn, 0), light=15)
    # its handle: a ring on a neck
    p.round("silver", (0, 3.75, 0), 0.8, 0.4, edge=0.9)
    rope(p, "wrought", (np.array((0, 3.6, 0)), np.array((0, 4.4, 0))), 0.5, 0.5, edge=0.8)
    rope(p, "silver", [(math.sin(a) * 0.95, 5.2 + math.cos(a) * 0.95, 0) for a in np.linspace(0, 2 * math.pi, 9, False)], 0.3, 0.34, (0, 0, 1), True, edge=0.9)
    p.horn(["wrought", "silver"], ((0, -4.4, 0), (0, -5.6, 0)), 0.7, 0.2, 2)
    p.box("azure", (0, -5.0, 0), (0.8,) * 3, CORNER, light=13, edge=0.5)
    # wisps
    for i, (a, r, y, size) in enumerate(((20, 4.4, 1.6, 1.0), (140, 4.6, -1.6, 0.9), (260, 4.3, 3.0, 0.8))):
        at = np.array((math.sin(math.radians(a)) * r, y, -math.cos(math.radians(a)) * r))
        for turn in (0, 90):
            p.picture(fire[5 * i + 2 :] + fire[: 5 * i + 2], at, (1.7 * size, 2.7 * size, 0.0), (0, turn - a, 0), light=15)
    return p


def clear_pane(size=22, frames=16, tint="#e8d8ff"):
    """A pane one looks through, with bright edges; a gleam runs over it, live frames."""
    out = []
    y, x = np.mgrid[0:size, 0:size]
    rim = np.minimum(np.minimum(x, y), size - 1 - np.maximum(x, y))
    for f in range(frames):
        k = (x + y) / (2 * size) - (f / frames * 1.6 - 0.3)
        gleam = np.where(np.abs(k) < 0.045, 1.0, np.where(np.abs(k + 0.11) < 0.022, 0.6, 0.0))
        gleam = np.maximum(gleam, np.where(rim == 1, 0.35, 0))
        image = np.zeros((size, size, 4), np.uint8)
        image[..., :3] = np.array(rgb(tint)) * (1 - gleam[..., None]) + 255 * gleam[..., None]
        image[..., 3] = 20 + 170 * gleam
        out.append(Image.fromarray(image, "RGBA"))
    return out


def cage(p, size, m, mat, wide, panes=None, light=5):
    """The edges of a cube of glass."""
    h = size / 2
    for i in range(3):
        for a in (-1, 1):
            for b in (-1, 1):
                q = np.array([a * h, b * h, 0.0])
                one, two = np.roll(q, i) - np.roll((0, 0, h), i), np.roll(q, i) + np.roll((0, 0, h), i)
                rope(p, mat, (m @ one, m @ two), wide, wide, m[:, (i + 1) % 3], light=light, edge=0.9)
    for x in (-h, h):
        for y in (-h, h):
            for z in (-h, h):
                p.box("bloom" if mat == "gold" else "snowball", m @ (x, y, z), (wide * 1.7,) * 3, m, light=11, edge=0.5)
    if panes:
        for i, turn in enumerate(((0, 0, 0), (0, 90, 0), (90, 0, 0))):
            for s in (-1, 1):
                k = m @ turned(*turn)
                shift = (i * 5 + 2 * (s + 1)) % len(panes)
                p.picture(panes[shift:] + panes[:shift], k @ (0, 0, s * h), (size, size, 0.0), k, light=10)


def end_crystal():
    """A crystal of the End: a heart of violet light in two cages of glass that stand across each other."""
    p = Piece(911, "#2c0c5c")
    n = 6
    heart = [circle(r, n, y, 30 * (i % 2)) for i, (y, r) in enumerate(((-3.0, 0.03), (-0.9, 1.55), (0.9, 1.55), (3.0, 0.03)))]
    skin(p, "endheart", heart, span=(0.8, 0.35), light=15, tone=lambda r, i: 0.12 * (-1) ** (i + r))
    solid(p, (0, 0, 0), (1.7, 2.6, 1.7), mat="amethyst")
    cage(p, 4.9, CORNER, "endglass", 0.3, clear_pane())
    cage(p, 7.0, turned(28, 38, 12), "endrod", 0.28, light=11)
    for i in range(6):  # splinters around it
        a = 60 * i + 15
        way = unit((math.sin(math.radians(a)), 0.5 * (-1) ** i, -math.cos(math.radians(a))))
        crystal(p, way * 5.0, way, 0.42, 1.5, "amethyst", (0, 1, 0), 13, 5)
        crystal(p, way * 5.05, -way, 0.36, 0.7, "amethyst", (0, 1, 0), 13, 5)
    twinkles(p, ((3.2, 3.8, -2.0), (-4.2, 2.2, -2.6), (-2.6, -4.2, 1.8), (4.4, -2.4, 2.4)), "#ff84ff", 1.6)
    return p


def floating_crown():
    """The crown of an emperor: a rim of ermine, great stones, bows of gold with pearls and a star on their top."""
    p = Piece(913, "#5c1408")
    at = np.array((0, -1.7, 0))
    for y, r, thick in ((-0.55, 4.25, 0.72),):
        rings = [circle(r + thick * math.cos(g), 18, y + at[1] + thick * math.sin(g)) for g in np.linspace(-math.pi, math.pi, 7)]
        skin(p, "ermine", rings, span=(0.8, 0.55))
    for i, q in enumerate(circle(4.85, 12, at[1] - 0.45, 15)):
        out = unit(q * (1, 0, 1))
        p.box("inkblack", q + out * 0.08, (0.3, 0.75, 0.24), along((0, 1, 0), out), edge=0.2)
    skin(p, "gold", [circle(4.05, 16, at[1]), circle(4.3, 16, at[1] + 1.6)], span=(0.85, 0.5), light=2)
    skin(p, "gold", [circle(4.15, 16, at[1] + 1.6), circle(3.9, 16, at[1])], span=(0.4, 0.4))
    for y, r in ((0.08, 4.15), (1.6, 4.4)):
        rope(p, "gold", circle(r, 16, at[1] + y), 0.46, 0.46, closed=True, edge=0.9, light=2)
    for i in range(16):
        m = turned(0, -22.5 * i, 0)
        high, wide = ((3.3, 1.0), (1.7, 0.62))[i % 2]
        q = lambda x, y, z: m @ np.array((x, at[1] + 1.6 + y * high, -4.35 - z))  # noqa: E731
        for x0, x1, tone in ((-1, 0, 0.12), (0, 1, -0.08)):  # a leaf with a ridge that bends outwards
            low = [q(x0 * wide * 0.7, 0, 0.0 + 0.14 * (x0 == 0)), q(x1 * wide * 0.7, 0, 0.0 + 0.14 * (x1 == 0))]
            middle = [q(x0 * wide, 0.42, 0.1 + 0.3 * (x0 == 0)), q(x1 * wide, 0.42, 0.1 + 0.3 * (x1 == 0))]
            plate(p, "gold", [low[1], low[0], middle[0], middle[1]], tone, (0.85, 0.6), sides="ns", light=3)
            tip = q(0, 1, 0.75)
            plate(p, "gold", [middle[1], middle[0], tip], tone, (1.0, 0.8), sides="ns", light=3)
        if i % 2 == 0:
            p.box("pearlwhite", q(0, 1.06, 0.78), (0.62,) * 3, m @ CORNER, light=7, edge=0.2)
            p.box(("ruby", "sapphire", "emerald", "sapphire")[i // 2 % 4], q(0, 0.36, 0.42), (0.62,) * 3, m @ CORNER, light=13, edge=0.5)
        p.gem(m @ np.array((0, at[1] + 0.84, -4.3)), (1.3, 0.85)[i % 2], m, ("ruby", "bloom", "sapphire", "bloom", "emerald", "bloom")[i % 6], light=12)
    skin(p, "cherryred", [circle(3.6, 16, at[1] + 0.9), circle(3.75, 16, at[1] + 2.2), circle(3.1, 16, at[1] + 3.6), circle(1.6, 16, at[1] + 4.3), circle(0.2, 16, at[1] + 4.45)], span=(0.8, 0.45), tone=lambda r, i: 0.08 * (-1) ** i)
    plate(p, "berry", circle(3.55, 16, at[1] + 0.3), span=(0.4, 0.4))
    solid(p, (0, 0.2, 0), (4.6, 3.2, 4.6))
    for g in (0, 45, 90, 135, 180, 225, 270, 315):
        m = turned(0, -g, 0)
        line = p.path((m @ (0, at[1] + 2.0, -4.35), m @ (0, at[1] + 5.0, -4.6), m @ (0, at[1] + 6.2, -1.6), m @ (0, at[1] + 5.0, -0.2)), 5 if g % 90 == 0 else 1)
        if g % 90:
            continue
        rope(p, "gold", line, 0.85, 0.42, unit(m @ (0, 0.8, -0.6)), edge=0.9)
        for q, r in zip(line[1:-1], line[2:]):
            out = np.cross(unit(r - q), m[:, 0])
            p.box("pearlwhite", q + out * math.copysign(0.32, out[1] - out @ m[:, 2]), (0.46,) * 3, m @ turned(45, 0, 45), light=6, edge=0.2)
    top = np.array((0, at[1] + 5.35, 0))
    orb(p, "gold", top, (0.95, 0.85, 0.95), 8, 4, 2.0)
    for turn in (0, 180):
        thick_star(p, top + (0, 2.0, 0), 1.6, turned(0, turn, 0), deep=0.62, light=13)
    p.gem(top + (0, 2.0, -0.62), 0.8, stone="ruby", light=14)
    p.gem(top + (0, 2.0, 0.62), 0.8, turned(0, 180, 0), "ruby", light=14)
    glints(p, ((4.6, 1.6, -2.6), (-4.4, 2.4, -1.8), (-2.0, -2.6, -5.4), (3.2, -2.2, 4.4), (-3.4, 0.6, 4.2)), "#ffe27a", 1.6)
    return p


def star_ring(size=56, frames=16):
    """The rings of a planet seen from above, live frames: stars wander along them."""
    out, c = [], (size - 1) / 2
    y, x = np.mgrid[0:size, 0:size]
    r, g = np.hypot(x - c, y - c) / (size / 2), np.arctan2(y - c, x - c) / 2 / math.pi % 1
    band = np.zeros((size, size, 4), np.uint8)
    for low, high, colour, clear in ((0.58, 0.65, "#30c0f0", 220), (0.65, 0.76, "#9cf0ff", 250), (0.79, 0.83, "#ff80d8", 235), (0.83, 0.93, "#ffc4f0", 250), (0.93, 0.99, "#b058ff", 215)):
        k = (r >= low) & (r < high)
        band[k] = (*rgb(colour), clear)
    rng = np.random.default_rng(4)
    stars = [(rng.random(), low, 1 if i % 2 else 2) for i, low in enumerate((0.70, 0.88, 0.74, 0.90, 0.68, 0.86, 0.72, 0.89))]
    for f in range(frames):
        image = band.copy()
        for g0, far, wide in stars:
            for eighth in range(4):  # after all frames each star is where the next one began
                near = np.abs((g - g0 - (eighth + f / frames) / 4 + 0.5) % 1 - 0.5) * 2 * math.pi * far * size / 2
                image[(near < 0.5 * wide) & (np.abs(r - far) * size / 2 < 0.6)] = (255, 255, 255, 255)
        out.append(Image.fromarray(image, "RGBA"))
    return out


def small_planet():
    """A planet with bands of clouds and a storm, rings on which stars wander, two moons."""
    p = Piece(915, "#2c0c5c")
    tilt = turned(18, 0, -20)
    axis = tilt[:, 1]
    tones = ("#5c24b4", "#8c3cdc", "#e060d0", "#ffa0dc", "#b04ce8", "#6c30cc", "#d858d8", "#ffb8e8", "#9040e0", "#4c1c9c")
    eye = spot(tilt @ np.array((1.0, -0.9, -2.9)), (1.15, 0.62, 1.2), 0.5)

    def clouds(picture, where):
        up = where @ axis
        turn = np.arctan2(where @ tilt[:, 0], where @ tilt[:, 2])
        t = np.clip((up + 3.2) / 6.4 + 0.022 * np.sin(turn * 3 + up * 2) + 0.014 * np.sin(turn * 7 - up * 3), 0, 0.999)
        out = np.array([rgb(c) for c in tones], float)[(t * len(tones)).astype(int)]
        k = np.clip(eye(where[..., 0], where[..., 1], where[..., 2]), 0, 1)[..., None]
        out = out * (1 - k) + np.array(rgb("#ffe8a0"), float) * k
        return out * (picture.mean(2, keepdims=True) / 200).clip(0.5, 1.2)

    orb(p, "giant", (0, 0, 0), (3.1, 3.1, 3.1), 14, 9, 2.0, tilt, span=(0.72, 0.4), end=78, paint=clouds, light=7)
    rings = star_ring()
    p.picture(rings, (0, 0, 0), (12.6, 12.6, 0.0), tilt @ turned(90, 0, 0), light=12)
    p.picture(rings[2:] + rings[:2], tilt @ (0, 0.24, 0), (12.6, 12.6, 0.0), tilt @ turned(90, 0, 0), light=12)
    for at, r, mat in (((4.2, 3.2, -2.2), 0.95, "shell"), ((-5.0, -2.6, 1.4), 0.62, "jade")):
        orb(p, mat, at, (r, r, r), 8, 5, 2.0, light=5, span=(0.95, 0.5))
        if mat == "shell":
            for x, y, z in ((0.2, 0.5, -0.75), (-0.5, -0.1, -0.7), (0.62, 0.0, 0.5)):
                p.box("umber", np.array(at) + np.array((x, y, z)) * 0.98, (0.36, 0.36, 0.2), along((0.1, 1, 0), (x, y, z)), edge=0.2)
    twinkles(p, ((-3.6, 4.0, -1.6), (4.6, -3.4, -2.0), (-2.4, -4.4, -2.4), (2.4, 4.6, 2.6)), "#ff9cf4", 1.5)
    return p


PIECES = {
    "aureola": (halo, "ornament"),
    "ksiega": (spell_book, "ornament"),
    "gwiazda": (nether_star, "ornament"),
    "serce_oceanu": (sea_heart, "ornament"),
    "latarenka": (soul_lantern, "ornament"),
    "krysztal": (end_crystal, "ornament"),
    "korona": (floating_crown, "ornament"),
    "planeta": (small_planet, "ornament"),
}
