"""The set of the rainbow: the helmet of a unicorn with a golden horn and a mane in seven colours, mother-of-pearl plates,
crystals from red to violet."""

import math

import numpy as np
from PIL import Image

import wings3d_kit
from gear3d_kit import MATERIALS, Piece, along, mix, ramp, rgb, turned, unit
from gear3d_parts import CAPE_JOINTS, drape, outlined, plume, shard, star, veil

# dark, main, bright and the edges of every colour, from the outside of a rainbow inwards
HUES = (
    ("#9c0c30", "#f01c40", "#ff5c64", "#ffc0b4"),
    ("#a43c00", "#ff7410", "#ffa040", "#ffe0ac"),
    ("#a87400", "#ffc000", "#ffe048", "#fff8bc"),
    ("#0c7428", "#20cc4c", "#64f070", "#d4ffc0"),
    ("#006c88", "#00c0e4", "#4cecff", "#d0fcff"),
    ("#1438b0", "#2c74ff", "#68a8ff", "#d0e4ff"),
    ("#581ca4", "#9c3cff", "#c47cff", "#f0d8ff"),
)
MATERIALS.update({
    "opal": (("#8078b4", "#b0a8dc", "#d6d0f4", "#ecebff", "#fbf8ff", "#ffffff"), "enamel", 0.2, 0.9),
    "blush": (("#b03c78", "#e060a0", "#ff8cc0", "#ffb4d8", "#ffd8ec", "#ffffff"), "plain", 0.15, 0.4),
    "fluff": (("#88b0f8", "#a8ccff", "#cce6ff", "#ecf8ff", "#ffffff", "#ffffff"), "plain", 0.34, 0.5),
    **{f"hue{i}": ((mix(a, "#000000", 0.35), a, b, c, d, "#ffffff"), "enamel", 0.15, 0.8) for i, (a, b, c, d) in enumerate(HUES)},
})
DARK = "#3c2c6c"


def tint(t):
    """The colour of a rainbow at t: 0 red, 1 violet, and on around the circle."""
    k = t % 1 * 7
    return mix(HUES[int(k) % 7][1], HUES[(int(k) + 1) % 7][1], k % 1)


def quill(rnd, hue, length, width, tip=None, **more):
    """A feather in one colour of the rainbow; tip: the number of the colour it ends in."""
    dark, main, bright, edge = HUES[hue % 7]
    look = {"tip": None if tip is None else HUES[tip % 7][1], "tip_at": 0.78, "skew": 0.4, "slant": 0.5, "power": 1.6, "blunt": 1.5, "contrast": 0.6, "slits": 1,
            "root": 0.2}
    return plume(rnd, length, width, (main, bright, bright), mix(dark, main, 0.35), edge, **{**look, **more})


def stream(w, h, frames=16):
    """A mane of light, spread out: red at its front, violet at its end, waves of brightness run along it and its upper edge
    is torn into locks."""
    out = []
    for i in range(frames):
        t = i / frames
        image = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        for x in range(w):
            u = x / w
            end = h * (0.70 + 0.16 * math.sin(2 * math.pi * (4 * u - t)) + 0.12 * math.sin(2 * math.pi * (9 * u - 2 * t)))
            for y in range(h):
                v = (h - 1 - y) / h  # from its root outwards
                if v * h > end:
                    continue
                k = 6.6 * u + 0.5 * math.sin(2 * math.pi * (2 * v - t))
                c = mix(HUES[max(0, min(6, int(k)))][1], HUES[max(0, min(6, int(k) + 1))][1], round(k % 1 * 3) / 3 if k > 0 else 0)
                run = (u * 4 + v * 0.8 - t) % 1
                c = mix(c, "#ffffff", 0.75 if run < 0.07 else 0.4 if run < 0.16 else 0.3 if v * h > end - 1.5 else 0.05)
                image.putpixel((x, y), tuple(int(p) for p in c) + (255,))
        out.append(image)
    return out


def shimmer(size, frames=16):
    """The face of a diamond in which all the colours turn."""
    out, c = [], (size - 1) / 2
    for i in range(frames):
        image = Image.new("RGBA", (size, size), (0, 0, 0, 0))
        for y in range(size):
            for x in range(size):
                dx, dy = x - c, y - c
                if abs(dx) + abs(dy) > c + 0.5:
                    continue
                r = (abs(dx) + abs(dy)) / (c + 0.5)
                facet = math.floor((math.atan2(dy, dx) / (2 * math.pi)) * 8) / 8
                col = tint(facet + r * 0.4 - i / frames)
                white = 0.75 if r > 0.86 or r < 0.24 else 0.4 if abs(dx) < 0.6 or abs(dy) < 0.6 else 0.12 + 0.2 * (dy < 0)
                image.putpixel((x, y), tuple(int(p) for p in mix(col, "#ffffff", white)) + (255,))
        out.append(image)
    return out


def diamond(p, at, size, m, pair=False):
    """A diamond in a golden frame that stands on its corner; it looks along -z of m."""
    at = np.array(at, float)
    p.box("gold", at, (size * 0.86, size * 0.86, 1.0), m @ turned(0, 0, 45), pair)
    p.box("opal", at - m @ (0, 0, 0.45), (size * 0.66, size * 0.66, 0.8), m @ turned(0, 0, 45), pair, light=8)
    p.picture(shimmer(round(size * 4 * 0.9) | 1), at - m @ (0, 0, 0.92), (size * 0.92, size * 0.92, 0.0), m, pair, "n", 15)


def puff(p, at, size, m=None, pair=False):
    """A small cloud of blocks."""
    m, at = np.eye(3) if m is None else m, np.array(at, float)
    for spot, box in (((0, 0.25, 0), (2.7, 2.1, 1.9)), ((-1.7, -0.1, 0.1), (1.9, 1.4, 1.5)), ((1.75, 0, 0), (2.1, 1.6, 1.6)), ((0.1, -0.65, 0), (5.7, 0.9, 1.4)), ((0.75, 0.95, 0.05), (1.5, 1.2, 1.3))):
        p.box("fluff", at + m @ np.array(spot) * size, np.array(box) * size, m, pair, light=3)


def glints(p, spots, size=1.7, turns=True):
    for i, spot in enumerate(spots):
        light = wings3d_kit.sparkle("#ffffff", HUES[(i * 3 + 1) % 7][1])
        p.picture(light[i * 3 % 8 :] + light[: i * 3 % 8], spot, (size, size, 0.0), (0, 40 * i * turns, 0), sides="ns", light=15)


def rainbow_helm():
    """The head of a unicorn: smooth plates of pearl, a twisted golden horn, ears, and a mane in all the colours."""
    p = Piece(241, DARK)
    rnd = p.rnd
    p.box("opal", (0, 9.5, 0.4), (5.6, 1.5, 7.8))
    p.box("opal", (3.95, 8.6, 0.4), (3.6, 1.3, 8.0), (0, 0, -38), True)
    p.box("opal", (0, 8.4, 4.7), (6.8, 1.3, 3.0), (42, 0, 0))
    p.box("opal", (0, 8.7, -4.0), (6.6, 1.3, 3.0), (-36, 0, 0))
    p.box("opal", (0, 4.6, 5.1), (7.6, 7.4, 1.0), rim=("gold", "d", 1))
    p.box("opal", (4.5, 4.6, 4.5), (2.0, 7.4, 1.0), (0, 45, 0), True, rim=("gold", "d", 1))
    p.box("opal", (5.1, 4.9, 1.2), (1.0, 6.8, 6.0), (0, 0, 0), True, rim=("gold", "d", 1))
    # the brow with a golden bridle
    p.box("opal", (0, 9.0, -5.1), (4.4, 3.4, 1.4), (-14, 0, 0), rim=("gold", "udew", 1))
    p.box("gold", (2.9, 8.0, -5.1), (3.4, 0.9, 0.9), (0, -6, -16), True)
    p.box("gold", (0, 7.3, -4.95), (9.0, 0.9, 1.0), (-4, 0, 0))
    p.box("gold", (5.45, 7.4, 0.2), (0.8, 0.9, 9.4), (0, 0, 0), True)
    # cheeks
    p.box("opal", (5.0, 3.1, -2.6), (1.0, 5.6, 3.6), (0, 0, 0), True, rim=("gold", "dw", 1))
    p.box("opal", (4.7, 1.6, -4.4), (0.9, 3.8, 2.2), (0, 28, 0), True, rim=("gold", "udew", 1))
    for i in range(3):
        shard(p, (5.7, 4.4 - i * 1.3, -2.7 + i * 0.2), (0.25, 0.25, 1), 3.6 - i * 0.6, 1.2, HUES[(4, 5, 6)[i]], (1, 0, 0), core=False, pair=True, sides="ns", light=8)
    p.round("gold", (5.75, 6.6, -1.4), 1.5, 0.7, (0, 0, 90), True)
    diamond(p, (6.2, 6.6, -1.4), 2.3, turned(0, -90, 0), True)
    # the horn: every piece is twisted a little more than the one below it
    foot, way = np.array((0, 9.9, -5.4)), unit((0, 1, -0.55))
    m = along(way, (0, 0, 1))
    p.round("gold", foot, 1.75, 1.0, m)
    n, long = 14, 13.0
    for i in range(n):
        w = 2.05 * (1 - i / n) + 0.4
        p.box("gold" if i % 2 == 0 else "opal", foot + way * (long * (i + 0.5) / n), (w, long / n + 0.16, w), m @ turned(0, 20 * i, 0), light=3 if i < 9 else 9, edge=0.7)
    glints(p, [foot + way * 13.6, foot + way * 9 + (1.6, 0.4, 0), foot + way * 6.4 + (-1.7, 0, 0.4)])
    # ears
    p.horn("opal", ((3.5, 9.6, -1.4), (4.9, 11.6, -1.4), (4.7, 14.4, -2.0)), 2.5, 0.5, 4, True, flat=0.5)
    p.horn("blush", ((3.6, 10.0, -1.95), (4.85, 11.6, -1.95), (4.7, 13.4, -2.3)), 1.5, 0.4, 3, True, flat=0.4)
    # the mane: a curtain of light from the brow over the head and down the neck, feathers on both its sides
    spine = p.path(((0, 9.9, -3.2), (0, 12.8, 2.4), (0, 10.6, 7.4), (0, 1.6, 5.6)), 11)
    ways = [unit((0, 1.0 - 1.3 * i / 11, 0.35 + 0.85 * i / 11)) for i in range(12)]
    veil(p, spine, stream(80, 32), 8.0, ways, 14)
    for i, (spot, way) in enumerate(zip(spine, ways)):
        hue, long = round(i * 6 / 11), 6.6 - 2.2 * abs(i / 11 - 0.45)
        for s in (-1, 1):
            p.slice(quill(rnd, hue, long, 3.1), np.array(spot) + (s * 0.5, -0.3, 0.2), way + np.array((s * 0.42, 0, 0)), (s, -0.42, 0), 0.45, curve=-10 * s, sides="nsew")
    return p


def rainbow_armour():
    """Pearl with golden edges, a rainbow that meets in the middle of the chest, crystals and feathers on the shoulders, a
    skirt of coloured ribbons."""
    p = Piece(243, DARK)
    rnd = p.rnd
    p.box("opal", (0, 18.4, -2.6), (8.4, 11.0, 1.0))
    p.box("opal", (2.25, 22.4, -3.4), (4.6, 2.4, 1.4), (12, -14, 6), True, rim=("gold", "u", 1))
    for i in range(7):
        y = 21.6 - i * 1.02
        p.box(f"hue{i}", (2.15, y, -3.62 - 0.1 * math.sin(math.pi * i / 6)), (4.5, 1.06, 1.1), (4, -14, 17), True, edge=0.8, light=3)
    p.box("gold", (4.35, 18.6, -2.9), (0.7, 7.6, 0.9), (0, -20, 0), True)
    p.box("opal", (0, 14.2, -3.3), (7.0, 1.8, 1.0), (6, 0, 0), rim=("gold", "ud", 1))
    m = turned(5, 0, 0)
    p.box("gold", (0, 18.0, -4.5), (0.9, 6.6, 0.8), (2, 0, 0))
    diamond(p, (0, 22.2, -4.6), 3.6, m)
    # collar
    p.box("gold", (2.35, 24.0, -3.5), (4.9, 1.1, 1.0), (22, -16, 8), True)
    p.box("opal", (4.8, 24.9, 0), (1.0, 2.3, 6.4), (0, 0, -24), True, rim=("gold", "u", 1))
    p.box("opal", (0, 24.7, 2.7), (8.8, 2.1, 0.8), (-14, 0, 0), rim=("gold", "u", 1))
    # shoulders: plates of pearl, a crown of crystals, feathers below
    arms = len(p.boxes)
    for at, size, z in (((6.5, 25.2, 0), (4.2, 1.3, 6.4), -22), ((8.3, 24.0, 0), (3.8, 1.3, 7.6), -48), ((9.5, 21.9, 0), (3.6, 1.2, 7.6), -74)):
        k = turned(0, 0, z)
        p.box("opal", at, size, (0, 0, z), True)
        p.box("gold", np.array(at) + k @ (size[0] / 2 - 0.1, 0.1, 0), (0.7, 1.45, size[2] + 0.4), (0, 0, z), True)
        for s in (-1, 1):
            p.box("opal", np.array(at) + k @ (0, -0.45, s * (size[2] / 2 + 0.2)), (size[0], 1.3, 1.1), k @ turned(-s * 38, 0, 0), True)
    for i in range(7):
        a = math.radians(-66 + 22 * i)
        long = 6.6 - 0.5 * abs(i - 3)
        shard(p, (7.6 + 0.35 * math.cos(a), 25.2, math.sin(a) * 2.7), (0.42, 1.0 * math.cos(a * 0.75), math.sin(a) * 0.95), long, 1.8, HUES[i], (1, -0.3, 0), pair=True, light=10, step=3)
    diamond(p, (9.5, 24.4, 0), 2.7, turned(0, 0, -48) @ turned(0, -90, 0) @ turned(0, 0, 0), True)
    for i in range(7):
        z = -3.6 + 1.2 * i
        p.slice(quill(rnd, i, 6.0 - 0.35 * abs(i - 3), 2.3), (10.0, 21.4, z), (0.2, -1, z * 0.06), (1, 0.2, z * 0.05), 0.4, pair=True, lift=5)
    for i in range(6):
        z = -3.0 + 1.2 * i
        p.slice(quill(rnd, i, 3.8, 2.2), (10.35, 21.5, z), (0.28, -1, z * 0.06), (1, 0.25, z * 0.05), 0.4, pair=True, sides="ns", lift=5)
    p.shoulders(arms)
    # belt
    p.box("gold", (0, 12.8, 0), (9.7, 1.5, 6.3))
    p.box("opal", (0, 12.8, 0), (9.85, 0.6, 6.45))
    p.round("gold", (0, 12.8, -3.5), 2.0, 0.8, (90, 0, 0))
    outlined(p, star(15), (0, 12.9, -4.2), 3.7, np.eye(3), 0.6, light=12)
    # ribbons of the skirt, once around in all the colours
    ribbons = len(p.boxes)
    for i in range(7):
        x = -3.9 + 1.3 * i
        edge = abs(x) / 3.9
        for z, turn in ((-3.55, 0), (3.55, 180)):
            hue = i if turn == 0 else 6 - i
            long = 6.6 + 1.2 * edge
            k = turned(0, turn, 0) @ turned(-5 - (i % 2) * 2.5, 0, x * (2.2 if turn == 0 else -2.2))
            at = np.array((x, 12.2, z - (0.18 * (i % 2)) * (1 if turn == 0 else -1)))
            ribbon(p, at, k, hue, 1.36, long)
    for i, z in enumerate((-2.2, -0.75, 0.75, 2.2)):
        for s in (-1, 1):
            k = turned(0, -90 * s, 0) @ turned(-9 - 2.5 * (i % 2), 0, -z * 2.4 * s)
            ribbon(p, np.array((s * (5.0 + 0.18 * (i % 2)), 12.2, z)), k, (1, 3, 4, 6)[i] if s > 0 else (5, 4, 2, 0)[i], 1.5, 7.2)
    p.skirt(ribbons)
    # the back lies flat, so that a cape and wings fit over it
    p.box("opal", (0, 18.4, 2.35), (8.2, 10.4, 0.7))
    p.box("opal", (2.2, 19.4, 2.62), (3.7, 7.0, 0.6), (0, 0, 0), True, rim=("gold", "udew", 1))
    p.box("gold", (0, 18.4, 2.72), (0.9, 9.6, 0.6))
    glints(p, ((8.6, 32.6, -2.0), (-9.4, 31.6, 1.6), (12.6, 25.0, 3.4), (-12.4, 26.4, -3.0)))
    return p


def ribbon(p, at, k, hue, wide, long):
    """A strip of cloth in one colour with a golden end; it hangs from `at` along -y of k."""
    p.box(f"hue{hue}", at + k @ (0, -long / 2, 0), (wide, long, 0.45), k, sides="nsewd", edge=0.6)
    p.box("gold", at + k @ (0, -long, 0), (wide + 0.2, 0.7, 0.65), k)
    p.box("opal", at + k @ (0, -long + 1.3, 0), (wide * 0.5, wide * 0.5, 0.6), k @ turned(0, 0, 45), light=8)


def rainbow_gauntlet():
    """Crystals from red at the fingers to violet at the cuff grow out of a glove of pearl."""
    p = Piece(247, DARK)
    p.box("opal", (1.3, -6.7, 0), (5.8, 4.8, 6.5))
    for s in (-1, 1):
        p.box("opal", (1.5, -6.6, s * 3.4), (4.4, 3.8, 0.8), rim=("gold", "udew", 1))
        diamond(p, (1.5, -6.6, s * 3.75), 2.3, turned(0, 0 if s < 0 else 180, 0))
    p.box("opal", (4.4, -6.6, 0), (1.0, 4.0, 5.6), (0, 0, 3), rim=("gold", "udew", 1))
    # crystals in rows, each row in its own colours
    for row, (y, wide, long) in enumerate(((-9.4, 1.5, 3.6), (-7.9, 1.7, 4.6), (-6.4, 1.8, 5.4), (-5.0, 1.8, 6.0))):
        for i, z in enumerate((-2.1, 0.0, 2.1) if row % 2 else (-1.1, 1.1)):
            shard(p, (4.5, y, z), (0.62, 1, z * 0.12), long - 0.5 * abs(z), wide, HUES[(0, 2, 3, 5)[row]], (1, -0.6, 0), light=10, step=3)
    # the cuff with small windows of colour
    p.box("opal", (4.6, -3.9, 0), (0.8, 2.6, 7.0), (0, 0, -18), rim=("gold", "ud", 1))
    for s in (-1, 1):
        p.box("opal", (1.4, -3.9, s * 3.65), (6.0, 2.6, 0.8), (s * 16, 0, 0), rim=("gold", "ud", 1))
        for i in range(4):
            p.box(f"hue{i + (3 if s > 0 else 0)}", (-0.7 + 1.35 * i, -3.9, s * 4.05), (0.95, 0.95, 0.5), turned(s * 16, 0, 0) @ turned(0, 0, 45), light=10)
    # the wrist and the hand
    p.box("gold", (1.3, -9.0, 0), (6.2, 0.7, 6.9))
    p.box("opal", (1.25, -10.3, 0), (5.7, 2.3, 6.4))
    p.box("opal", (4.2, -10.1, 0), (0.8, 2.0, 5.8), (0, 0, 3), rim=("gold", "ud", 1))
    for i, z in enumerate((-2.3, -0.77, 0.77, 2.3)):
        hue = (0, 1, 3, 5)[i]
        p.box(f"hue{hue}", (4.6, -10.4, z), (0.9, 1.5, 1.3), (0, 0, 6), light=5)
        p.box(f"hue{hue}", (4.05, -11.5, z), (1.0, 1.3, 1.3), (0, 0, 8), light=5)
        p.box(f"hue{(hue + 1) % 7}", (3.6, -12.5, z), (1.1, 1.3, 1.15), (0, 0, -12), light=5)
    p.box("hue6", (0.4, -11.4, -3.4), (1.2, 1.4, 1.1), (12, 0, 0), light=5)
    glints(p, ((8.2, -1.0, 1.6), (7.6, -4.4, -2.8)), 1.5)
    return p


def stripes(w, h, seed=3):
    """Slanting stripes in all the colours, a little shine in every one of them."""
    rnd, image = __import__("random").Random(seed), Image.new("RGBA", (w, h))
    for y in range(h):
        for x in range(w):
            k = (x + (h - y) * 0.9) / (w + h * 0.9) * 7
            i, f = min(6, int(k)), k % 1
            c = ramp(HUES[i][:3], 0.35 + 0.5 * f + rnd.uniform(-0.06, 0.06) - 0.25 * y / h)
            image.putpixel((x, y), tuple(int(v) for v in c) + (255,))
    return image


def badge(w, h):
    image = Image.new("RGBA", (w, h))
    for y in range(h):
        for x in range(w):
            c = rgb(HUES[min(6, y * 7 // h)][1] if 0 < x < w - 1 and 0 < y < h - 1 else "#2c2c8c")
            image.putpixel((x, y), tuple(int(v) for v in c) + (255,))
    return image


def rainbow_boot():
    """A high shoe with a white toe and white laces, all colours on its sides, small wings of coloured feathers and a cloud at
    the heel."""
    p = Piece(249, DARK)
    rnd = p.rnd
    p.box("blush", (0.7, 0.4, -0.9), (5.6, 0.8, 8.5), edge=0.6)
    p.box("opal", (0.7, 1.15, -0.9), (5.7, 0.8, 8.7))
    # white toe, violet sides
    p.box("opal", (0.65, 2.4, -3.9), (5.2, 2.0, 2.6), (-4, 0, 0))
    p.box("opal", (0.65, 3.2, -3.5), (4.4, 1.2, 2.6), (-22, 0, 0))
    p.box("hue6", (0.65, 2.9, -1.3), (5.4, 2.9, 3.0))
    p.box("hue5", (0.65, 2.9, 1.7), (5.3, 2.9, 3.6))
    # the high part with its stripes
    p.box("opal", (0.6, 6.4, 0), (5.0, 5.6, 6.2))
    side = stripes(24, 22)
    p.picture(side, (3.35, 5.9, 0.2), (6.0, 5.6, 0.5), (0, -90, 0), sides="nsew", ghost=False)
    p.picture(side, (-1.95, 5.9, 0.2), (6.0, 5.6, 0.5), (0, 90, 0), sides="nsew", ghost=False)
    p.picture(stripes(18, 22, 5), (0.65, 5.9, 3.35), (4.7, 5.6, 0.5), sides="nsew", ghost=False)
    # tongue and laces
    p.box("hue6", (0.65, 6.3, -3.3), (3.4, 5.6, 0.8), (-4, 0, 0))
    for i in range(4):
        p.box("fluff", (0.65, 4.1 + i * 1.25, -3.85 + 0.09 * i), (4.4, 0.65, 0.6), (-4, 0, (-7, 7)[i % 2]), edge=0.5)
    p.box("fluff", (-0.4, 8.7, -4.0), (1.9, 0.6, 0.5), (0, 0, 32))
    p.box("fluff", (1.7, 8.7, -4.0), (1.9, 0.6, 0.5), (0, 0, -32))
    # the red collar with its badge
    p.box("hue0", (0.65, 9.3, 0), (5.7, 1.5, 7.0))
    p.box("hue0", (0.65, 9.9, -3.6), (3.6, 2.6, 0.8), (-10, 0, 0))
    p.picture(badge(9, 7), (0.65, 10.0, -4.1), (2.3, 1.8, 0.2), (-10, 0, 0), sides="n")
    p.box("gold", (0.65, 8.45, 0), (5.8, 0.5, 7.1))
    diamond(p, (3.55, 7.9, -1.4), 2.4, turned(0, -90, 0))
    # wings in four colours
    for i, (way, long) in enumerate((((0.42, 1.0, 0.5), 7.6), ((0.46, 0.76, 0.8), 7.6), ((0.48, 0.44, 1.0), 6.8), ((0.46, 0.12, 1.0), 5.6))):
        p.slice(quill(rnd, i * 2, long, 2.2), (3.7 + i * 0.1, 5.6 - i * 0.55, 0.6 + i * 0.1), way, (1, -0.3, -0.35), 0.4, curve=-12, lift=5)
    for i, (way, long) in enumerate((((0.46, 0.9, 0.7), 4.4), ((0.5, 0.55, 1.0), 4.2), ((0.5, 0.2, 1.1), 3.6))):
        p.slice(quill(rnd, i * 2 + 1, long, 2.0), (4.05 + i * 0.1, 5.4 - i * 0.6, 0.6), way, (1, -0.3, -0.35), 0.4, curve=-8, sides="ns", lift=5)
    p.round("gold", (4.0, 4.9, 0.6), 1.0, 0.7, (0, 0, 90))
    puff(p, (1.4, 1.6, 4.3), 0.82, turned(0, 180, 0))
    puff(p, (4.0, 1.4, 2.6), 0.62, turned(0, 90, 0))
    glints(p, ((6.4, 9.8, 4.6), (5.4, 2.6, -2.6)), 1.4)
    return p


def sky(rnd, w, h):
    """A blue sky that gets lighter below, stars at the top and golden seams."""
    image = Image.new("RGBA", (w, h))
    grain = {(x // 3, y // 4): rnd.uniform(-1, 1) for x in range(w) for y in range(h)}
    for y in range(h):
        t = y / (h - 1)
        for x in range(w):
            c = ramp(("#1c48c8", "#2878ec", "#3ca8ff", "#7cd0ff"), max(0, min(1, t + 0.05 * grain[x // 3, y // 4])))
            d = min(x, w - 1 - x)
            if rnd.random() > 0.988:
                c = rgb("#ffffff")
            if d in (1, 2) or y >= h - 2:
                c = ramp(("#fff0a0", "#f0b430", "#b87414"), 0.25 + 0.4 * t + 0.25 * (d == 2))
            elif d == 0:
                c = rgb("#8a500c")
            image.putpixel((x, y), tuple(int(max(0, min(255, v))) for v in c[:3]) + (255,))
    return image


def rainbow_cape():
    """The sky with a rainbow that rises out of one cloud and goes over to another, built up in steps of seven colours."""
    p = Piece(251, DARK)
    rnd = p.rnd
    place, at = drape(p, sky(rnd, 60, 80))
    centre = np.array((8.6, 17.4))
    p.part = "2"  # the arc hangs in one piece on the middle board, though it reaches over the joints
    for i in range(7):
        r, wide = 14.0 - i * 1.12, 1.16
        n = 9
        for j in range(n):
            a = math.radians(181 - j * 9.0)
            x, y = centre[0] + math.cos(a) * r, centre[1] - math.sin(a) * r
            half = 4.9 + (7.4 - 4.9) * y / 20
            if x > half + 0.2 or y > 19.4:
                continue
            spot, out = at(x, y, 1.0 + 0.16 * (6 - i) + 0.05 * (j % 2))
            m = turned(-math.degrees(math.atan2(out[1], out[2])), 0, 0)
            p.box(f"hue{i}", spot, (wide, 2 * (r + wide / 2) * math.tan(math.radians(4.5)) + 0.05, 1.0), m @ turned(0, 0, math.degrees(a)), light=6, edge=0.4)
    p.part = ""
    for x, y, size, off in ((-3.4, 17.0, 1.5, 2.9), (-5.6, 18.4, 1.0, 2.0), (4.9, 5.6, 1.05, 2.1), (-3.7, 3.4, 0.95, 1.6), (4.6, 14.6, 1.0, 1.7)):
        spot, out = at(x, y, off)
        puff(p, spot, size, turned(-math.degrees(math.atan2(out[1], out[2])), 0, 0) @ turned(0, 180 if x > 0 else 0, 0))
    for i in range(8):  # feathers under the hem
        u = 0.06 + 0.88 * i / 7
        spot, out = place(u, 0.96, -0.3 + 0.25 * (i % 2))
        side = u * 2 - 1
        p.slice(quill(rnd, min(i, 6), 4.8 - 0.8 * abs(side), 2.4), spot, (side * 0.24, -1, 0.25), (side * 0.12, 0.3, 1), 0.4, lift=-6)
    # the yoke
    p.horn("opal", ((-5.3, 0.2, 0.7), (-2.6, -1.4, 1.8), (2.6, -1.4, 1.8), (5.3, 0.2, 0.7)), 2.1, 2.1, 7, tip=False, flat=0.7)
    p.horn("gold", ((-4.7, -0.6, 1.8), (-2.0, -3.0, 2.4), (2.0, -3.0, 2.4), (4.7, -0.6, 1.8)), 0.6, 0.6, 9, tip=False)
    p.round("gold", (4.9, 0.2, 1.5), 1.8, 1.0, (90, 0, 0), True)
    diamond(p, (4.9, 0.2, 2.1), 2.6, turned(0, 180, 0), True)
    diamond(p, (0, -1.6, 2.7), 3.2, turned(0, 180, 0))
    glints(p, [at(x, y, 1.6)[0] for x, y in ((-1.2, 6.6), (2.4, 2.6), (1.6, 17.6), (5.2, 10.6), (-5.0, 9.4))], turns=False)
    return p


def rainbow_coat(coat):
    """Under the plates: pearl cloth with golden bands."""
    top, low = coat(5), coat(6)
    top.sleeve("opal", 7, "hue5", drop=(2.6, 1.0, 0.0, 0.0))
    low.all("chest", 0, 12, "opal").all("leg", 0, 12, "opal")
    low.put("leg", "front", 0.5, 2, 3, 4, "hue5", rim=("gold", "udew", 1)).put("leg", "outer", 1, 0, 2, 7, "hue6", rim=("gold", "ew", 1))
    return top, low


PIECES = {
    "glowa_helm_teczy": (rainbow_helm, "head"),
    "zbroja_teczy": (rainbow_armour, "body"),
    "rekawice_teczowe": (rainbow_gauntlet, "arm"),
    "buty_teczowe": (rainbow_boot, "leg"),
    "peleryna_teczy": (rainbow_cape, "cape"),
}
JOINTS = {"peleryna_teczy": CAPE_JOINTS}
COATS = {"zbroja_teczy": rainbow_coat}
