"""The set of the northern lights: the head and the fur of a grey wolf, black stone with teal edges, and light that stands
over it like a curtain in the wind."""

import math

import numpy as np
from PIL import Image

import wings3d_kit
from gear3d_kit import MATERIALS, Piece, mix, ramp, rgb, turned, unit
from gear3d_parts import CAPE_JOINTS, drape, glow_lines, pelt, veil

MATERIALS.update({
    "slate": (("#070b16", "#0f1828", "#1a283e", "#293d58", "#3f5a78", "#7096ae"), "stone", 0.24, 0.9),
    "teal": (("#02302e", "#065450", "#0b7e74", "#16aa9a", "#38d8c0", "#a8fff0"), "metal", 0.26, 1.0),
    "wolf": (("#101828", "#1c2a42", "#2c4060", "#425c80", "#6886a8", "#acc8dc"), "fur", 0.22, 0.4),
    "amethyst": (("#2a0a66", "#4a16a8", "#7030e0", "#9a58fc", "#c494ff", "#f6e8ff"), "cut", 0.15, 0.25),
    "polar": (("#089c84", "#12c4a0", "#2ee8bc", "#6cffd8", "#b0fff0", "#ffffff"), "plain", 0.0, 0.2),
    "fang": (("#6c7088", "#949ab0", "#bcc4d4", "#dce4ee", "#f4f8fc", "#ffffff"), "enamel", 0.2, 0.6),
})
DARK = "#060a1c"
FUR = ("#141e34", "#2a3e5e", "#4c6c92", "#9cc4d8")
MANE = ("#1a2c4a", "#1c6c84", "#24c4b0", "#a4ffe8")
RUNES = ("#0a5a5c", "#0fa496", "#30ecc4", "#d4fff4")
VIOLET = ("#3a1484", "#6c30d0", "#a868ff", "#f0dcff")
LIGHTS = ("#c4ffe8", "#3cf4b8", "#1cd4b4", "#2090d8", "#6c50e4", "#b44cf0")


def curtain(rnd, w, h, frames=16, tones=LIGHTS):
    """Northern lights, bright at their lower edge; they fade in the height and wander: live frames of w x h pixels."""
    streak = [rnd.uniform(-1, 1) for _ in range(w)]
    a, b, c = (rnd.uniform(0, 6.28) for _ in range(3))
    bayer = ((0, 8, 2, 10), (12, 4, 14, 6), (3, 11, 1, 9), (15, 7, 13, 5))
    out = []
    for i in range(frames):
        turn = 2 * math.pi * i / frames
        image = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        for x in range(w):
            k = x / w * 2 * math.pi
            tall = h * (0.7 + 0.16 * math.sin(k * 1.5 + a + turn) + 0.12 * math.sin(k * 3 + b - turn) + 0.05 * streak[x])
            foot = h * (0.05 + 0.05 * math.sin(k * 2 + c + turn))
            shine = 0.10 * streak[x] + 0.14 * math.sin(k * 4 + turn * 2 + b)
            for y in range(h):
                up = h - 1 - y - foot
                if up < 0 or up > tall:
                    continue
                t = up / tall
                if t > 0.45 and (1 - t) / 0.55 < (bayer[y % 4][x % 4] + 0.5) / 16:
                    continue
                image.putpixel((x, y), tuple(int(v) for v in ramp(tones, max(0, min(1, t * 0.95 - shine)))) + (255,))
        out.append(image)
    return out


def silk_band(rnd, width, length, frames=8):
    from wings3d import silk

    return silk(rnd, ("#2a1078", "#5a2cc8", "#1c9cc4", "#30ecc0"), width, length, "#c8fff0", frames)


def band(p, points, width, frames, n=5, out=(0, 0, 1), pair=False, thick=0.0, light=8):
    """A ribbon of silk along a curve: every piece of it shows its part of the picture."""
    spots = p.path(points, n)
    w, h = frames[0].size
    for i, (a, b) in enumerate(zip(spots, spots[1:])):
        y = unit(a - b)
        x = unit(np.cross(y, out))
        m = np.stack([x, y, np.cross(x, y)], 1) @ turned(0, 14 * (-1) ** i, 0)
        k = width * (1 - 0.5 * max(0, i - n + 2) / 2)
        p.picture(frames, (a + b) / 2, (k, float(np.linalg.norm(b - a)) + 0.12, thick), m, pair, "ns", light, (0, round(h * i / n), w, round(h * (i + 1) / n)))


def aurora_helm():
    """The head of a wolf over the brow: ears, a long snout with fangs, burning eyes, and northern lights for a mane."""
    p = Piece(121, DARK)
    rnd = p.rnd
    # the hood
    p.box("wolf", (0, 9.3, 1.0), (6.0, 1.6, 7.4))
    p.box("wolf", (4.1, 8.3, 0.8), (3.2, 1.3, 7.8), (0, 0, -40), True)
    p.box("wolf", (0, 8.2, 5.1), (7.2, 1.4, 3.0), (44, 0, 0))
    p.box("wolf", (0, 4.4, 5.3), (7.6, 7.4, 1.1))
    p.box("wolf", (4.6, 4.4, 4.6), (2.1, 7.4, 1.1), (0, 45, 0), True)
    p.box("wolf", (5.15, 4.6, 0.9), (1.1, 7.0, 6.6), (0, 0, 0), True)
    # the skull of the wolf, its brows, its snout
    p.box("wolf", (0, 9.9, -2.8), (7.4, 3.2, 4.4), (-6, 0, 0))
    p.box("wolf", (0, 11.2, -1.8), (4.6, 1.4, 5.4), (-10, 0, 0), tone=-0.06)
    p.box("wolf", (2.6, 9.0, -4.6), (3.4, 2.8, 1.8), (0, 18, 6), True)
    p.box("wolf", (0, 9.5, -6.6), (3.6, 2.4, 4.6), (7, 0, 0))
    p.box("wolf", (0, 10.7, -5.9), (2.1, 0.9, 5.0), (12, 0, 0), tone=-0.08)
    p.box("wolf", (1.35, 8.5, -6.9), (1.5, 1.2, 4.2), (4, 5, 0), True, tone=0.12)
    p.box("black", (0, 9.7, -9.0), (2.1, 1.4, 0.9), (4, 0, 0))
    p.box("wolf", (2.45, 10.75, -4.7), (2.8, 0.8, 1.7), (16, 24, 20), True, tone=-0.12)
    p.box("black", (2.55, 9.75, -5.3), (2.5, 1.7, 0.7), (0, 24, 14), True)
    p.box("amethyst", (2.6, 9.75, -5.68), (1.8, 1.0, 0.4), (0, 24, 18), True, light=15, tone=0.12)
    # the fangs and the teeth
    p.horn("fang", ((1.55, 8.0, -8.1), (1.6, 6.9, -8.3), (1.35, 5.6, -8.0)), 0.85, 0.35, 3, True)
    for z, long in ((-7.0, 0.9), (-6.1, 0.7), (-5.2, 0.8)):
        p.box("fang", (1.75, 7.75 - long / 4, z), (0.45, long, 0.5), (0, 0, 0), True)
    p.box("fang", (0.5, 7.9, -8.7), (0.45, 0.7, 0.4), (0, 0, 0), True)
    # ears
    for y, z, w, h, tone in ((12.0, -0.6, 2.7, 2.0, 0), (13.6, -0.4, 2.1, 1.6, 0), (14.9, -0.2, 1.4, 1.4, 0.06), (16.0, 0.0, 0.7, 1.1, 0.1)):
        p.box("wolf", (3.0 + (y - 12) * 0.16, y, z), (w, h, 1.3), (-6, 8, -9), True, tone=tone)
    p.box("amethyst", (3.05, 12.8, -1.35), (1.3, 2.2, 0.3), (-6, 8, -9), True, light=6, edge=0.6)
    p.box("amethyst", (3.3, 14.3, -1.15), (0.7, 1.1, 0.3), (-6, 8, -9), True, light=6, edge=0.6)
    # runes on the forehead and on the cheeks
    runes = glow_lines(12, 16, [[(5, 15), (5, 8), (2, 5), (2, 1)], [(6, 15), (6, 8), (9, 5), (9, 1)], [(5, 3), (6, 3)], [(5, 0), (6, 0)]], RUNES)
    p.picture(runes, (0, 11.98, -1.9), (3.0, 4.6, 0.0), turned(-100, 0, 0), sides="n", light=15)
    marks = glow_lines(16, 14, [[(1, 2), (8, 2), (12, 6), (12, 12)], [(1, 6), (6, 6), (8, 8), (8, 13)], [(1, 10), (4, 10), (4, 13)]], RUNES)
    p.picture(marks, (5.74, 5.2, 0.4), (4.4, 3.8, 0.0), (0, -90, 0), True, "n", 15)
    # cheeks and neck: thick fur
    for k, (y, long) in enumerate(((5.6, 3.6), (2.9, 3.4))):
        pelt(p, [((5.3, y, z), (1, 0.05, z * 0.09 - 0.12)) for z in (-2.9, -0.6, 1.8)], 2.7, long, FUR, 0.66, 1 + k, pair=True)
    pelt(p, [((x, 5.8, 5.8), (x * 0.06, 0, 1)) for x in (-3.4, -1.1, 1.1, 3.4)], 2.7, 4.0, FUR, 0.72, 1)
    pelt(p, [((x, 2.2, 5.6), (x * 0.07, 0, 1)) for x in (-4.6, -2.3, 0, 2.3, 4.6)], 2.8, 4.6, FUR, 0.7)
    # the mane of light
    line = p.path(((0, 11.6, -3.2), (0, 13.0, 1.6), (0, 10.6, 6.8), (0, 4.4, 6.4)), 8)
    ups = [unit((0, math.cos(i * 0.22), 0.5 + math.sin(i * 0.22))) for i in range(8)]
    veil(p, line, curtain(rnd, 64, 32), 7.6, ups, 15)
    side = p.path(((1.9, 11.4, -2.0), (3.0, 12.0, 1.8), (3.1, 9.6, 5.8), (2.4, 5.4, 6.4)), 7)
    ups = [unit((0.55, math.cos(i * 0.24), 0.45 + math.sin(i * 0.24))) for i in range(7)]
    veil(p, side, curtain(rnd, 52, 24), 5.6, ups, 15, True)
    return p


def ring_of_runes(size=25, frames=16):
    """A turning ring with marks on it."""
    out = []
    c = (size - 1) / 2
    for i in range(frames):
        image = Image.new("RGBA", (size, size), (0, 0, 0, 0))
        for y in range(size):
            for x in range(size):
                r, a = math.hypot(x - c, y - c) / c, math.atan2(y - c, x - c)
                k = (a / (2 * math.pi) * 8 + i / frames) % 1
                if 0.74 < r <= 1.02 or 0.42 < r < 0.56 or 0.56 <= r <= 0.74 and k < 0.24:
                    wave = 0.5 + 0.5 * math.cos(a * 2 - 2 * math.pi * i / frames)
                    image.putpixel((x, y), tuple(int(v) for v in ramp(RUNES, 0.35 + 0.65 * wave)) + (255,))
        out.append(image)
    return out


def small_wolf():
    """The head of a wolf that looks along -z; its zero is the middle of the skull."""
    p = Piece(122, DARK)
    p.box("wolf", (0, 0, 0.3), (4.6, 3.4, 4.0))
    p.box("wolf", (0, 1.6, 0.2), (3.0, 0.8, 3.6), tone=-0.06)
    p.box("wolf", (0, -0.35, -3.0), (2.5, 1.7, 3.2), (8, 0, 0))
    p.box("wolf", (0, 0.5, -2.6), (1.5, 0.7, 3.2), (14, 0, 0), tone=-0.08)
    p.box("wolf", (0, -1.75, -2.4), (2.1, 0.7, 3.0), (-12, 0, 0), tone=0.1)
    p.box("black", (0, 0.05, -4.6), (1.4, 0.9, 0.6), (8, 0, 0))
    p.box("wolf", (1.4, 1.1, -1.8), (1.8, 0.7, 0.9), (0, 14, 22), True, tone=-0.12)
    p.box("black", (1.35, 0.45, -1.72), (1.7, 1.1, 0.4), (0, 10, 14), True)
    p.box("polar", (1.4, 0.45, -1.95), (1.1, 0.6, 0.3), (0, 10, 18), True, light=15)
    p.horn("fang", ((0.85, -1.0, -4.0), (0.9, -1.7, -4.1), (0.8, -2.6, -3.9)), 0.55, 0.25, 2, True)
    p.horn("fang", ((0.75, -1.5, -3.3), (0.75, -0.9, -3.4)), 0.45, 0.2, pair=True)
    for y, w in ((2.3, 1.7), (3.4, 1.2), (4.4, 0.6)):
        p.box("wolf", (1.6 + (y - 2) * 0.14, y, 0.9), (w, 1.3, 0.9), (0, 0, -8), True, tone=0.04)
    p.box("amethyst", (1.65, 2.6, 0.4), (0.8, 1.4, 0.3), (0, 0, -8), True, light=6, edge=0.6)
    return p


def aurora_armour():
    """Black stone with teal edges and runes of light, a wolf's fur over the shoulders with the heads of two wolves, silk
    in the colours of the northern lights at the belt."""
    p = Piece(123, DARK)
    rnd = p.rnd
    p.box("slate", (0, 18.4, -2.6), (8.4, 11.0, 1.0))
    p.box("slate", (2.25, 20.8, -3.5), (4.6, 5.4, 1.4), (8, -14, 0), True, rim=("teal", "ude", 1))
    for y, wide, out in ((16.9, 7.6, -3.4), (15.2, 7.2, -3.3), (13.7, 6.8, -3.2)):
        p.box("slate", (0, y, out), (wide, 1.9, 1.1), (10, 0, 0), rim=("teal", "d", 1))
    lines = glow_lines(14, 18, [[(0, 9), (4, 9), (7, 6), (7, 1), (12, 1)], [(0, 12), (6, 12), (10, 8), (13, 8)], [(2, 15), (8, 15), (12, 11)]], VIOLET)
    p.picture(lines, (2.6, 20.6, -4.32), (3.5, 4.5, 0.0), (8, -14, 0), True, "n", 15)
    p.round("teal", (0, 19.8, -4.35), 2.7, 0.9, (96, 0, 0))
    p.round("slate", (0, 19.8, -4.65), 2.1, 0.8, (96, 0, 0))
    p.picture(ring_of_runes(), (0, 19.85, -5.12), (4.4, 4.4, 0.0), (6, 0, 0), sides="n", light=15)
    p.box("amethyst", (0, 19.85, -5.0), (1.2, 1.2, 0.9), (6, 0, 45), light=15)
    # the fur around the neck
    p.box("wolf", (4.0, 24.7, 0), (2.8, 1.8, 6.8), (0, 0, -18), True)
    p.box("wolf", (0, 24.4, 2.4), (7.6, 1.9, 1.6))
    p.box("wolf", (1.9, 23.9, -2.9), (4.4, 1.7, 1.6), (0, -12, 18), True)
    pelt(p, [((x, 23.9, -3.4 + x * 0.1), (x * 0.1, 0.05, -1)) for x in (1.0, 3.2)], 2.6, 3.0, FUR, 0.66, pair=True)
    pelt(p, [((x, 24.2, 2.9), (x * 0.06, 0, 1)) for x in (-3.4, -1.1, 1.1, 3.4)], 2.8, 3.2, FUR, 0.76)
    # shoulders: the head of a wolf looks out over each arm
    arms = len(p.boxes)
    p.box("slate", (6.6, 24.6, 0), (4.4, 1.2, 7.0), (0, 0, -26), True, rim=("teal", "udew", 1))
    p.put(small_wolf(), (7.5, 25.5, -0.4), turned(12, -40, 0), True)
    pelt(p, [((8.9, 23.5, z), (1, 0, z * 0.1)) for z in (-2.9, 2.9)], 2.4, 4.2, FUR, 0.72, pair=True)
    pelt(p, [((x, 24.5, s * 3.1), (0.25, 0, s)) for s in (-1, 1) for x in (6.4, 8.6)], 2.6, 3.8, FUR, 0.76, pair=True)
    veil(p, [(5.0, 26.6, 2.2), (6.4, 27.2, 2.5), (7.8, 27.2, 2.2), (9.2, 26.4, 1.5)], curtain(rnd, 24, 28), 6.6, [(0.2, 1, 0.3), (0.4, 1, 0.34), (0.62, 1, 0.3)], 15, True)
    p.shoulders(arms)
    # belt and silk
    p.box("slate", (0, 12.7, 0), (9.6, 1.7, 6.2))
    p.box("teal", (0, 13.5, 0), (9.9, 0.5, 6.5))
    p.box("teal", (0, 11.9, 0), (9.9, 0.5, 6.5))
    p.gem((0, 12.7, -3.6), 2.9, (0, 0, 0), "amethyst", "teal", 1.2, light=15)
    pelt(p, [((5.0, 12.1, z), (1, -0.1, z * 0.08)) for z in (-2.0, 0, 2.0)], 2.6, 5.2, FUR, 0.86, pair=True)
    pelt(p, [((x, 12.1, -3.3), (0.05, -0.1, -1)) for x in (3.4,)], 2.8, 4.4, FUR, 0.86, pair=True)
    pelt(p, [((x, 12.1, 3.3), (0.03, -0.1, 1)) for x in (1.3, 3.7)], 2.8, 4.8, FUR, 0.86, pair=True)
    silk = silk_band(rnd, 9, 48)
    band(p, ((0, 12.2, -3.8), (0, 8.6, -4.9), (0, 4.4, -4.1)), 3.4, silk, 4, (0, 0, -1))
    band(p, ((5.7, 12.4, -1.6), (7.4, 9.0, -2.0), (6.8, 4.2, -1.0)), 2.1, silk, 4, (1, 0, 0), True)
    band(p, ((5.7, 12.4, 1.6), (7.8, 9.4, 2.2), (7.0, 5.0, 2.8)), 2.1, silk, 4, (1, 0, 0), True)
    # the back lies flat, so that a cape and wings fit over it
    p.box("slate", (0, 18.4, 2.35), (8.2, 10.4, 0.7))
    p.box("slate", (2.2, 19.6, 2.62), (3.7, 6.8, 0.6), (0, 0, 0), True, rim=("teal", "udew", 1))
    p.box("teal", (0, 18.4, 2.72), (0.9, 9.6, 0.6))
    return p


def aurora_gauntlet():
    """Black stone with runes: a turning ring on the back of the hand, fur at the elbow, the claws of a wolf."""
    p = Piece(127, DARK)
    p.box("slate", (1.3, -6.8, 0), (5.8, 4.6, 6.5))
    for s in (-1, 1):
        p.box("slate", (1.5, -6.7, s * 3.4), (4.4, 3.8, 0.8), rim=("teal", "udew", 1))
    p.box("slate", (4.4, -6.7, 0), (1.0, 4.0, 5.6), (0, 0, 3), rim=("teal", "udew", 1))
    p.picture(ring_of_runes(19), (4.98, -6.7, 0), (3.2, 3.2, 0.0), (0, -90, 3), sides="n", light=15)
    p.box("amethyst", (4.9, -6.7, 0), (0.8, 1.0, 1.0), (45, 0, 3), light=15)
    lines = glow_lines(14, 12, [[(0, 6), (4, 6), (6, 3), (13, 3)], [(1, 9), (7, 9), (9, 6), (13, 6)]], VIOLET)
    p.picture(lines, (1.6, -6.7, -3.82), (3.4, 2.9, 0.0), sides="n", light=15)
    p.picture(lines, (1.6, -6.7, 3.82), (3.4, 2.9, 0.0), sides="s", light=15)
    p.box("wolf", (1.35, -3.9, 0), (6.6, 1.8, 7.3))
    ring = [((4.6, -3.5, z), (1, 0.25, z * 0.1)) for z in (-2.4, 0, 2.4)] + [((x, -3.5, s * 3.5), (x * 0.05, 0.25, s)) for s in (-1, 1) for x in (0.2, 2.8)]
    pelt(p, ring, 2.7, 3.0, FUR, 0.55)
    silk = silk_band(p.rnd, 8, 40)
    band(p, ((4.8, -4.4, 1.0), (7.2, -5.4, 2.0), (6.4, -10.4, 3.0)), 1.9, silk, 4, (1, 0, 0.3))
    band(p, ((4.8, -4.4, -0.8), (6.8, -4.8, -1.8), (6.6, -8.6, -2.6)), 1.7, silk, 3, (1, 0, -0.3))
    p.box("teal", (1.3, -8.95, 0), (6.2, 0.8, 6.9))
    p.box("wolf", (1.25, -10.2, 0), (5.7, 2.2, 6.4), tone=-0.08)
    p.box("slate", (4.2, -10.1, 0), (0.8, 2.2, 5.6), (0, 0, 3), rim=("teal", "ud", 1))
    for z in (-2.3, -0.77, 0.77, 2.3):
        p.box("teal", (3.9, -11.4, z), (0.9, 1.2, 1.2), (0, 0, 8))
        p.horn(["fang", "fang", "polar"], ((3.3, -11.6, z), (3.9, -12.8, z), (3.0, -14.1, z)), 0.9, 0.3, 4, light=4)
    p.horn(["fang", "fang", "polar"], ((0.4, -10.9, -3.3), (0.4, -12.2, -3.9), (0.5, -13.0, -3.2)), 0.95, 0.35, 3, light=4)
    return p


def paw(size=13):
    """The print of a wolf in light."""
    rows = ("....##.##....", "....##.##....", ".##.##.##.##.", ".##.......##.", ".##..###..##.", "....#####....", "...#######...", "...#######...",
            "...###.###...")
    image = Image.new("RGBA", (13, 9), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c == "#":
                image.putpixel((x, y), rgb("#e0d0ff" if y < 3 else "#b07cff" if y < 6 else "#8a50f0") + (255,))
    return image


def aurora_boot():
    """A boot of black stone and fur on a violet sole of light, straps of teal, the print of a wolf and its claws."""
    p = Piece(129, DARK)
    rnd = p.rnd
    p.box("amethyst", (0.7, 0.6, -0.9), (5.5, 1.2, 8.3), light=13)
    p.box("slate", (0.65, 2.5, 0.1), (5.3, 2.7, 6.5))
    p.box("teal", (0.65, 2.1, -3.7), (5.2, 1.9, 2.9), (-6, 0, 0))
    p.box("slate", (0.65, 3.4, -2.9), (4.6, 1.0, 3.6), (-24, 0, 0), rim=("teal", "d", 1))
    for x in (-1.1, 0.65, 2.4):
        p.horn(["fang", "fang", "polar"], ((x, 2.1, -4.7), (x, 2.4, -6.2), (x, 0.3, -7.0)), 1.15, 0.35, 4, light=4)
    p.box("slate", (0.6, 6.0, 0), (5.2, 5.0, 6.4))
    # straps
    for y, z in ((4.3, -3.4), (5.6, -3.5)):
        p.box("teal", (0.65, y, z), (4.8, 0.7, 0.7), (-8, 0, 5))
    p.box("slate", (0.65, 7.0, -3.5), (4.3, 2.6, 0.9), (-4, 0, 0), rim=("teal", "udew", 1))
    p.picture(paw(), (0.65, 7.0, -4.0), (2.6, 1.8, 0.0), (-4, 0, 0), sides="n", light=15)
    p.box("slate", (3.35, 5.4, 0.1), (0.7, 3.8, 5.4), rim=("teal", "udew", 1))
    lines = glow_lines(16, 12, [[(0, 10), (4, 10), (8, 6), (8, 1), (15, 1)], [(3, 7), (3, 3), (6, 0)], [(11, 11), (11, 5), (15, 5)]], VIOLET)
    p.picture(lines, (3.74, 5.4, 0.1), (4.3, 3.0, 0.0), (0, -90, 0), sides="n", light=15)
    p.box("slate", (0.65, 5.4, 3.4), (4.2, 3.8, 0.8), rim=("teal", "udew", 1))
    p.box("wolf", (0.7, 8.7, 0), (5.8, 1.9, 7.2))
    ring = [((3.5, 8.8, z), (1, 0.1, z * 0.1)) for z in (-2.4, 0, 2.4)] + [((x, 8.8, s * 3.4), ((x - 0.7) * 0.06, 0.1, s)) for s in (-1, 1) for x in (-0.7, 2.1)]
    pelt(p, ring, 2.7, 3.0, FUR, 0.62)
    veil(p, [(3.4, 8.9, -2.6), (4.2, 9.0, -0.6), (3.7, 9.0, 1.4), (4.0, 9.0, 3.2)], curtain(rnd, 24, 20), 4.6, (0.5, 1, 0.12), 15)
    p.horn(["slate", "teal"], ((0.65, 2.6, 3.4), (0.65, 3.0, 5.0), (0.65, 4.8, 5.7)), 1.5, 0.45, 4)
    return p


def night_cloth(rnd, w, h):
    """The sky of a polar night with its stars, a teal border along the sides."""
    image = Image.new("RGBA", (w, h))
    px = image.load()
    cloud = {(x // 4, y // 5): rnd.uniform(-1, 1) for x in range(w) for y in range(h)}
    stars = {(rnd.randrange(5, w - 5), rnd.randrange(2, h)): rnd.random() for _ in range(90)}
    for y in range(h):
        t = y / (h - 1)
        for x in range(w):
            c = ramp(("#0a0c2a", "#14144a", "#1e1c6c", "#1c3480", "#14506c", "#0c3444"), t)
            f = 1 + 0.12 * cloud[x // 4, y // 5]
            d = min(x, w - 1 - x)
            if d in (1, 2):
                c, f = ramp(("#a8fff0", "#38d8c0", "#0b7e74"), 0.3 * (d - 1) + 0.5 * t), 1
            elif d in (0, 3):
                c, f = rgb("#065450" if d == 0 else "#070b1c"), 1
            elif (x, y) in stars:
                c, f = mix("#8ca4f0", "#ffffff", stars[x, y]), 1
            px[x, y] = tuple(int(max(0, min(255, v * f))) for v in c[:3]) + (255,)
    return image


def ridge(rnd, w, h, peaks, rock, snow, line):
    """Mountains, a picture with a clear sky: every peak is (x, height); snow lies above `line` of their height."""
    image = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    for x in range(w):
        best = max((high - abs(x - px) * slope, high, px) for px, high, slope in peaks)
        top = best[0] + rnd.uniform(-0.6, 0.6)
        for y in range(h):
            up = h - y
            if up > top:
                continue
            lit = x < best[2] + (best[1] - up) * 0.25 * math.sin(up * 0.9)
            c = ramp(rock, (0.75 if lit else 0.2) + rnd.uniform(-0.08, 0.08) - 0.2 * (1 - up / best[1]))
            if up > best[1] * line + 2.2 * math.sin(x * 1.3) and best[0] > best[1] * line * 0.6:
                c = ramp(snow, 0.95 if lit else 0.25)
            image.putpixel((x, y), tuple(int(v) for v in c) + (255,))
    return image


def forest(rnd, w, h, colours):
    """The black tops of fir trees in a row."""
    image = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    for x0 in range(-2, w + 3, 5):
        middle, high = x0 + rnd.randrange(3), h * rnd.uniform(0.6, 1.0)
        for y in range(h):
            down = y - (h - high)
            if down < 0:
                continue
            half = 0.2 + (down % 4) * 0.6 + down * 0.16
            for x in range(max(0, round(middle - half)), min(w, round(middle + half) + 1)):
                c = ramp(colours, 0.75 - 0.5 * (x - middle + half) / (2 * half + 1) + rnd.uniform(-0.1, 0.1))
                image.putpixel((x, y), tuple(int(v) for v in c) + (255,))
    return image


def aurora_cape():
    """A polar night: curtains of light hang in the sky over mountains with snow and a black forest, each in front of the
    one behind it; a collar of wolf's fur."""
    p = Piece(131, DARK)
    rnd = p.rnd
    place, at = drape(p, night_cloth(rnd, 60, 80))

    def sheet(picture, x, y, wide, high, off, light=0, parts=1, fold=0.0, bow=0.0):
        """A picture that follows the cloth; x, y: the middle of its lower edge on it; fold: like the folds of a curtain;
        bow: how far its sides come back to the cloth."""
        w, h = (picture[0] if isinstance(picture, list) else picture).size
        for i in range(parts):
            u = (i + 0.5) / parts * 2 - 1
            spot, out = at(x + wide * u / 2, y - high / 2, off - bow * u * u + 0.35 * (i % 2) * (fold > 0))
            m = turned(-math.degrees(math.atan2(out[1], out[2])), 0, 0) @ turned(0, fold * (-1) ** i + math.degrees(math.atan2(bow * 4 * u, wide)), 0)
            p.picture(picture, spot, (wide / parts * 1.05, high, 0.0), m, sides="ns", light=light, rect=(round(w * i / parts), 0, round(w * (i + 1) / parts), h))

    sheet(curtain(rnd, 48, 40), 0.4, 10.2, 11.6, 9.0, 0.9, 15, 6, 24)
    sheet(curtain(rnd, 40, 34), -1.2, 12.4, 9.6, 8.0, 1.7, 15, 5, 24)
    sheet(ridge(rnd, 52, 32, ((9, 20, 0.9), (24, 30, 1.0), (40, 25, 1.0), (50, 16, 0.8)), ("#101a34", "#22365c", "#46648c"), ("#7ca4d0", "#ecf8ff"), 0.62), 0, 19.0, 13.6, 7.6, 1.7, 0, 4, bow=1.0)
    sheet(ridge(rnd, 54, 22, ((3, 16, 0.9), (17, 14, 0.8), (33, 20, 1.0), (49, 17, 0.9)), ("#0a1226", "#18284a", "#30507c"), ("#8cb8e0", "#ffffff"), 0.7), 0, 19.8, 14.2, 5.4, 2.4, 0, 4, bow=1.5)
    sheet(forest(rnd, 56, 18, ("#04121c", "#0a2830", "#12464a")), 0, 20.6, 14.7, 4.4, 3.0, 0, 5, bow=2.0)
    sheet(forest(rnd, 56, 14, ("#02080e", "#061a20", "#0c3034")), 0, 21.4, 15.0, 3.4, 3.6, 0, 5, bow=2.5)
    light = wings3d_kit.sparkle("#ffffff", "#8cffe8")
    for i, (x, y) in enumerate(((-3.8, 3.0), (3.4, 2.4), (4.9, 6.4), (-4.9, 7.4), (0.8, 4.2))):
        p.picture(light[i * 3 % 8 :] + light[: i * 3 % 8], at(x, y, 1.9)[0], (1.6, 1.6, 0.0), (0, 0, 0), sides="ns", light=15)
    p.horn("wolf", ((-5.4, 0.3, 0.9), (-2.6, -0.8, 1.9), (2.6, -0.8, 1.9), (5.4, 0.3, 0.9)), 2.3, 2.3, 7, tip=False)
    pelt(p, [((x, 0.2 - 0.9 * math.cos(x * 0.29), 2.3 - abs(x) * 0.16), (x * 0.05, 0, 1)) for x in (-5.0, -3.0, -1.0, 1.0, 3.0, 5.0)], 2.6, 3.6, FUR, 0.8)
    p.round("teal", (4.7, 0.4, 2.0), 1.7, 1.0, (90, 0, 0), True)
    p.gem((4.7, 0.4, 2.6), 1.9, (0, 180, 0), "amethyst", "teal", pair=True, light=15)
    return p


def aurora_coat(coat):
    """Under the plates: a wolf's fur on the arms with a teal band, trousers of black stone with plates on the knees."""
    top, low = coat(5), coat(6)
    top.sleeve("wolf", 7, "slate", trim="teal")
    low.all("chest", 0, 12, "slate").all("leg", 0, 12, "wolf", tone=-0.08)
    low.put("leg", "front", 0.5, 2, 3, 4, "slate", rim=("teal", "udew", 1)).put("leg", "outer", 1, 0, 2, 7, "slate", rim=("teal", "ew", 1))
    return top, low


PIECES = {
    "glowa_helm_zorzy": (aurora_helm, "head"),
    "zbroja_zorzy": (aurora_armour, "body"),
    "rekawice_zorzy": (aurora_gauntlet, "arm"),
    "buty_zorzy": (aurora_boot, "leg"),
    "peleryna_zorzy_polarnej": (aurora_cape, "cape"),
}
JOINTS = {"peleryna_zorzy_polarnej": CAPE_JOINTS}
COATS = {"zbroja_zorzy": aurora_coat}
