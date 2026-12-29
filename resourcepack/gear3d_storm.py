"""The set of the storm: bronze and leather around glass that holds the lightning; wheels turn in it and sparks jump."""

import math

import numpy as np
from PIL import Image

from gear3d_kit import MATERIALS, Piece, T, along, mix, ramp, rgb, turned, unit
from gear3d_parts import CAPE_JOINTS, drape

MATERIALS.update({
    "bronze": (("#2e1608", "#5c3212", "#945a20", "#c88a38", "#ecba64", "#ffecb4"), "metal", 0.26, 1.0),
    "brass": (("#4a2a08", "#855410", "#c08a20", "#eab83c", "#ffdc74", "#fff8cc"), "metal", 0.24, 1.0),
    "tan": (("#180d08", "#2c1a10", "#46301e", "#64472c", "#886640", "#b89468"), "lacquer", 0.22, 0.8),
    "glass": (("#0868a8", "#0c94d8", "#1cc4f8", "#54e4ff", "#a0f8ff", "#ffffff"), "cut", 0.1, 0.3),
    "arc": (("#0cb4ff", "#28d0ff", "#54e8ff", "#90f8ff", "#ccffff", "#ffffff"), "plain", 0.0, 0.2),
    "cloud": (("#5468a0", "#7c94c8", "#a4bce4", "#c8dcf6", "#e8f2ff", "#ffffff"), "plain", 0.3, 0.25),
})
DARK = "#0c0c1c"


def lightning(rnd, w, h, start, end, frames=12, lit=(0, 1, 2, 5, 6)):
    """Lightning from one place of the picture to another, a new way in every frame it shows."""
    from wings3d import bolt

    return bolt(rnd, w, h, start, end, frames, lit)


def wheel(p, at, size, m, teeth=10, thick=0.7, pair=False, frames=6, hub="glass", light=0):
    """A toothed wheel that turns, a cut stone or a cap in its middle; it looks along -z of m."""
    from wings3d import cog

    pictures = cog(round(size * T), teeth, frames, ("#3c200c", "#c07c2c", "#ffe08c"))
    at = np.array(at, float)
    p.round("bronze", at + m @ (0, 0, thick * 0.3), size * 0.40, thick * 0.5, m @ turned(90, 0, 0), pair, edge=0.4)
    p.picture(pictures, at - m @ (0, 0, thick * 0.1), (size, size, 0.0), m, pair, "ns")
    if hub:
        p.box(hub, at - m @ (0, 0, thick * 0.35), (size * 0.28, size * 0.28, thick * 0.8), m @ turned(0, 0, 45), pair, light=15 if hub == "glass" else light)


def zigzag(p, points, wide, thick, face, pair=False, light=15, frame=None):
    """A bolt of glass along a line with corners, brighter in its middle, in a frame of metal if there is one. It gets
    narrower towards its end."""
    pts = [np.array(q, float) for q in points]
    n = len(pts) - 1
    for i, (a, b) in enumerate(zip(pts, pts[1:])):
        k = wide * (1 - 0.72 * i / n)
        m = along(b - a, face)
        long = float(np.linalg.norm(b - a))
        if frame:
            p.box(frame, (a + b) / 2 - m @ (0, 0, thick * 0.3), (k + 0.7, long + k * 0.5, thick * 0.8), m, pair)
        p.box("glass", (a + b) / 2, (k, long + k * 0.42, thick), m, pair, light=light)
        p.box("arc", (a + b) / 2 + m @ (0, 0, thick * 0.12), (k * 0.4, long + k * 0.2, thick), m, pair, light=15)
    m = along(pts[-1] - pts[-2], face)
    p.box("arc", pts[-1], (wide * 0.26, wide * 0.26, thick * 0.8), m @ turned(0, 0, 45), pair, light=15)


def coil(p, at, way, long, r, rings, pair=False):
    """A coil: rings of bronze over a rod, a ball of glass on top."""
    way, at = unit(way), np.array(at, float)
    m = along(way)
    p.box("tan", at + way * long / 2, (r * 1.1, long, r * 1.1), m, pair)
    for i in range(rings):
        k = 1 - 0.32 * i / max(1, rings - 1)
        p.round(("bronze", "brass")[i % 2], at + way * long * (0.1 + 0.8 * i / max(1, rings - 1)), r * k * 1.25, long / rings * 0.62, m, pair)
    top = at + way * (long + r * 0.5)
    for spin in ((0, 0, 0), (45, 0, 45)):
        p.box("glass", top, (r * 1.35,) * 3, m @ turned(*spin), pair, light=15)
    return top


def storm_helm():
    """A bronze helmet with goggles of glass and two bolts for horns; a wheel turns at each temple and lightning jumps from
    one horn to the other."""
    p = Piece(201, DARK)
    rnd = p.rnd
    p.box("bronze", (0, 9.4, 0.6), (5.2, 1.4, 7.8))
    p.box("bronze", (3.8, 8.5, 0.6), (3.6, 1.2, 8.0), (0, 0, -38), True)
    p.box("bronze", (0, 8.4, 4.7), (6.8, 1.2, 3.0), (42, 0, 0))
    p.box("bronze", (0, 8.6, -4.0), (6.4, 1.2, 3.0), (-36, 0, 0))
    p.box("tan", (0, 4.6, 5.0), (7.6, 7.2, 1.0), rim=("brass", "d", 1))
    p.box("tan", (4.45, 4.6, 4.4), (1.9, 7.2, 1.0), (0, 45, 0), True, rim=("brass", "d", 1))
    p.box("tan", (5.05, 4.9, 1.0), (1.0, 6.6, 6.2), (0, 0, 0), True, rim=("brass", "d", 1))
    for x, y, z, size, turn_ in ((0, 10.2, 0.4, (1.3, 0.9, 8.0), (0, 0, 0)), (0, 9.0, 5.1, (1.3, 0.9, 3.2), (46, 0, 0)), (0, 9.2, -4.5, (1.3, 0.9, 2.8), (-38, 0, 0))):
        p.box("brass", (x, y, z), size, turn_)
    for z in (-2.4, 0.4, 3.2):  # rivets
        p.box("brass", (2.1, 10.2, z), (0.6, 0.5, 0.6), (0, 45, 0), True)
    p.box("brass", (0, 7.4, -4.95), (8.8, 1.1, 1.0), (-4, 0, 0))
    p.box("brass", (5.4, 7.4, 0.4), (0.8, 1.1, 9.4), (0, 0, 0), True)
    p.box("brass", (0, 7.4, 5.4), (8.0, 1.1, 0.9))
    # goggles pushed up on the brow
    p.box("tan", (0, 8.9, -5.0), (9.4, 1.0, 0.9), (-22, 0, 0))
    m = turned(-20, 0, 0)
    for s in (-1, 1):
        at = np.array((s * 2.05, 8.9, -5.7))
        p.round("bronze", at, 1.95, 1.5, m @ turned(90, 0, 0))
        p.round("brass", at - m @ (0, 0, 0.6), 1.95, 0.6, m @ turned(90, 0, 0))
        p.round("glass", at - m @ (0, 0, 0.85), 1.35, 0.5, m @ turned(90, 0, 0), light=15)
        p.box("arc", at - m @ (s * 0.35, -0.4, 1.1), (0.9, 0.35, 0.2), m @ turned(0, 0, 40), light=15)
    p.box("brass", (0, 8.9, -6.1), (0.9, 0.8, 1.0), (-20, 0, 0))
    # cheeks with pipes
    p.box("bronze", (5.0, 2.8, -2.4), (1.0, 5.2, 3.6), (0, 0, 0), True, rim=("brass", "udew", 1))
    p.box("bronze", (4.7, 1.2, -4.2), (0.9, 3.0, 2.0), (0, 26, 0), True, rim=("brass", "udew", 1))
    p.horn("brass", ((5.8, 5.4, 3.6), (7.0, 4.6, 3.0), (7.0, 1.2, 1.0), (5.9, 0.6, -1.4)), 0.75, 0.75, 7, True, tip=False)
    # wheels at the temples
    m = turned(0, -90, 0)
    wheel(p, (6.2, 6.8, 0.4), 5.2, m, 12, 1.0, True, 12)
    wheel(p, (5.9, 3.6, 2.9), 3.0, m, 8, 0.7, True, 6, "brass")
    # the horns: bolts of glass in bronze
    zigzag(p, ((5.2, 8.6, -1.2), (8.6, 11.6, -1.8), (7.8, 13.6, -1.0), (11.2, 17.0, -0.6), (10.6, 18.8, 0.2), (12.4, 22.0, 1.0)), 2.1, 0.9, (0, 0, -1), True, frame="bronze")
    p.round("bronze", (5.5, 8.6, -1.2), 1.7, 1.6, (0, 0, 50), True)
    # sparks between them
    p.picture(lightning(rnd, 72, 34, (3, 10), (68, 10), 12, (0, 1, 2, 5, 6, 7)), (0, 16.6, 0.2), (18.0, 8.5, 0.0), sides="ns", light=15)
    p.picture(lightning(rnd, 72, 34, (4, 24), (67, 22), 12, (3, 4, 8, 9)), (0, 15.4, 0.8), (18.0, 8.5, 0.0), (0, 4, 0), sides="ns", light=15)
    # a rod on the crown
    coil(p, (0, 10.2, 1.0), (0, 1, 0.12), 3.6, 0.9, 3)
    return p


def storm_armour():
    """A bronze breastplate around a reactor of glass, wheels and pipes, coils on the shoulders with sparks between them,
    blades of glass on the hips."""
    p = Piece(203, DARK)
    rnd = p.rnd
    p.box("tan", (0, 18.4, -2.6), (8.4, 11.0, 1.0))
    p.box("bronze", (2.45, 21.2, -3.5), (4.4, 4.8, 1.4), (8, -14, 0), True, rim=("brass", "udew", 1))
    p.box("bronze", (2.6, 16.9, -3.4), (3.4, 3.4, 1.1), (4, -10, 8), True, rim=("brass", "udew", 1))
    p.box("bronze", (0, 14.5, -3.3), (7.0, 2.2, 1.0), (6, 0, 0), rim=("brass", "ud", 1))
    # the reactor
    m = turned(5, 0, 0)
    middle = np.array((0, 19.4, -4.4))
    p.round("bronze", middle, 3.0, 1.2, m @ turned(90, 0, 0))
    wheel(p, middle - (0, 0, 0.75), 5.6, m, 14, 0.4, False, 12, None)
    p.round("brass", middle - (0, 0, 0.75), 1.9, 0.9, m @ turned(90, 0, 0))
    p.round("glass", middle - (0, 0, 1.0), 1.45, 0.8, m @ turned(90, 0, 0), light=15)
    p.box("arc", middle - (0, 0, 1.35), (1.1, 1.1, 0.5), m @ turned(0, 0, 45), light=15)
    p.horn("brass", ((2.2, 20.8, -4.7), (4.4, 21.8, -5.4), (4.8, 24.2, -3.4)), 0.8, 0.8, 5, True, tip=False)
    p.horn("glass", ((2.0, 18.0, -4.7), (4.2, 16.8, -5.2), (4.7, 13.6, -4.0)), 0.7, 0.7, 5, True, tip=False, light=12)
    # straps and collar
    p.box("tan", (3.2, 24.3, -0.4), (2.0, 1.1, 6.8), (0, 0, -10), True, rim=("brass", "ew", 1))
    p.box("bronze", (4.8, 24.8, 0), (1.0, 1.9, 6.4), (0, 0, -24), True, rim=("brass", "u", 1))
    p.box("bronze", (0, 24.4, 2.5), (8.6, 1.7, 0.8), (-12, 0, 0), rim=("brass", "u", 1))
    p.box("brass", (2.35, 24.0, -3.5), (4.9, 1.1, 1.0), (22, -16, 8), True)
    # shoulders
    arms = len(p.boxes)
    for at, size, z in (((6.8, 24.8, 0), (4.4, 1.2, 6.8), -26), ((8.5, 23.2, 0), (4.0, 1.2, 7.6), -52), ((9.5, 21.2, 0), (3.4, 1.1, 7.0), -74)):
        k = turned(0, 0, z)
        p.box("bronze", at, size, (0, 0, z), True)
        p.box("brass", np.array(at) + k @ (size[0] / 2 - 0.1, 0.12, 0), (0.7, 1.4, size[2] + 0.4), (0, 0, z), True)
        for s in (-1, 1):
            p.box("brass", np.array(at) + k @ (0.4, 0.7, s * (size[2] / 2 - 0.8)), (0.7, 0.5, 0.7), k @ turned(0, 45, 0), True)
    a = coil(p, (7.4, 25.2, -1.7), (0.28, 1, -0.16), 4.4, 1.15, 4, True)
    b = coil(p, (8.0, 25.0, 1.9), (0.42, 1, 0.2), 5.0, 1.15, 4, True)
    way = b - a
    p.picture(lightning(rnd, 30, 24, (2, 14), (27, 10), 12, (0, 1, 4, 5, 6, 9)), (a + b) / 2 + (0, 0.4, 0), (7.0, 6.0, 0.0), turned(0, -math.degrees(math.atan2(way[2], way[0])), 0), True, "ns", 15)
    wheel(p, (10.0, 21.2, 0), 4.8, turned(0, -90, 0), 12, 0.9, True, 12)
    p.shoulders(arms)
    # belt
    p.box("tan", (0, 12.7, 0), (9.6, 1.8, 6.2))
    p.box("brass", (0, 13.5, 0), (9.9, 0.5, 6.5))
    p.box("brass", (0, 11.9, 0), (9.9, 0.5, 6.5))
    wheel(p, (0, 12.7, -3.8), 4.2, turned(0, 0, 0), 10, 0.9, False, 6)
    for x in (3.2,):
        p.box("bronze", (x, 12.5, -3.7), (2.0, 2.0, 1.0), (0, 0, 0), True, rim=("brass", "udew", 1))
    # hips: plates of leather with bronze, blades of glass between them
    p.box("tan", (5.3, 9.9, 0), (0.9, 4.4, 5.4), (0, 0, 12), True, rim=("brass", "udew", 1))
    p.box("bronze", (5.75, 9.9, 0), (0.6, 2.8, 3.0), (0, 0, 12), True, rim=("brass", "udew", 1))
    p.box("tan", (2.8, 10.0, -3.6), (3.2, 4.0, 0.8), (-9, -6, 4), True, rim=("brass", "udew", 1))
    p.box("tan", (2.6, 10.0, 3.6), (3.6, 4.0, 0.8), (9, 6, 4), True, rim=("brass", "udew", 1))
    for z in (-3.0, 3.0):
        zigzag(p, ((5.0, 11.8, z), (6.4, 9.6, z * 1.1), (5.7, 8.4, z * 1.15), (6.8, 5.6, z * 1.2)), 1.2, 0.6, (0.5, 0, 1 if z > 0 else -1), True, frame="bronze")
    zigzag(p, ((0, 10.6, -4.1), (0.9, 8.6, -4.6), (-0.3, 7.8, -4.6), (0.4, 5.2, -4.5)), 1.2, 0.6, (0, 0, -1), frame="bronze")
    # the back lies flat, so that a cape and wings fit over it
    p.box("tan", (0, 18.4, 2.35), (8.2, 10.4, 0.7))
    p.box("bronze", (2.2, 19.4, 2.62), (3.7, 7.0, 0.6), (0, 0, 0), True, rim=("brass", "udew", 1))
    p.box("glass", (0, 18.4, 2.72), (0.9, 9.6, 0.6), light=12)
    return p


def storm_gauntlet():
    """A gauntlet of bronze over leather: glass on the back of the hand, a small coil, sparks around the arm."""
    p = Piece(207, DARK)
    rnd = p.rnd
    p.box("tan", (1.3, -6.7, 0), (5.8, 4.8, 6.5))
    for s in (-1, 1):
        p.box("bronze", (1.5, -6.6, s * 3.4), (4.4, 3.8, 0.8), rim=("brass", "udew", 1))
        zigzag(p, ((2.6, -5.0, s * 3.9), (1.2, -6.4, s * 3.9), (2.0, -6.9, s * 3.9), (0.6, -8.2, s * 3.9)), 0.8, 0.35, (0, 0, s), light=15)
    p.box("bronze", (4.4, -6.6, 0), (1.0, 4.0, 5.6), (0, 0, 3), rim=("brass", "udew", 1))
    wheel(p, (5.2, -6.6, 0), 3.8, turned(0, -90, 3), 10, 0.8, False, 6)
    # the cuff
    p.box("bronze", (4.6, -4.0, 0), (0.8, 2.4, 7.0), (0, 0, -18), rim=("brass", "ud", 1))
    for s in (-1, 1):
        p.box("bronze", (1.4, -4.0, s * 3.65), (6.0, 2.4, 0.8), (s * 16, 0, 0), rim=("brass", "ud", 1))
    coil(p, (5.2, -4.2, -1.4), (0.6, 1, -0.2), 3.0, 0.75, 3)
    coil(p, (5.2, -4.2, 1.6), (0.6, 1, 0.25), 3.4, 0.75, 3)
    p.picture(lightning(rnd, 24, 40, (12, 2), (9, 37), 12, (0, 1, 2, 6, 7)), (6.6, -6.4, 0.2), (6.0, 10.0, 0.0), (0, 90, 0), sides="ns", light=15)
    # the wrist and the hand
    p.box("brass", (1.3, -8.95, 0), (6.2, 0.8, 6.9))
    p.box("tan", (1.25, -10.3, 0), (5.7, 2.3, 6.4))
    p.box("bronze", (4.2, -10.1, 0), (0.8, 2.0, 5.8), (0, 0, 3), rim=("brass", "ud", 1))
    for z in (-2.3, -0.77, 0.77, 2.3):
        p.box("glass", (4.7, -10.1, z), (0.5, 0.8, 0.8), (45, 0, 3), light=12)
        p.box("brass", (4.0, -11.4, z), (1.0, 1.3, 1.3), (0, 0, 8))
        p.box("bronze", (3.6, -12.5, z), (1.1, 1.3, 1.15), (0, 0, -12), rim=("brass", "d", 1))
    p.box("bronze", (0.4, -11.4, -3.4), (1.2, 1.4, 1.1), (12, 0, 0))
    return p


def storm_boot():
    """A boot of leather and bronze with a glass sole that glows, bolts on its sides and a wheel at the ankle."""
    p = Piece(209, DARK)
    rnd = p.rnd
    p.box("bronze", (0.7, 0.45, -0.9), (5.5, 0.9, 8.3))
    p.box("glass", (0.7, 1.05, -0.9), (5.6, 0.5, 8.4), light=14)
    p.box("tan", (0.65, 2.6, 0.1), (5.3, 2.5, 6.5))
    p.box("bronze", (0.65, 2.2, -3.8), (5.2, 2.0, 2.8), (-6, 0, 0), rim=("brass", "udew", 1))
    p.box("bronze", (0.65, 3.5, -2.9), (4.6, 1.0, 3.6), (-24, 0, 0), rim=("brass", "d", 1))
    p.gem((0.65, 2.4, -5.3), 1.7, (-6, 0, 0), "glass", "brass", light=15)
    for x in (-1.3, 2.6):
        p.box("brass", (x, 2.2, -5.3), (0.8, 0.8, 0.5), (0, 0, 45))
    p.box("tan", (0.6, 6.0, 0), (5.2, 5.0, 6.4))
    p.box("bronze", (0.65, 6.1, -3.45), (4.0, 4.6, 0.9), (-4, 0, 0), rim=("brass", "udew", 1))
    zigzag(p, ((1.8, 8.0, -4.1), (0.1, 6.2, -4.1), (1.2, 5.6, -4.1), (-0.4, 3.9, -4.0)), 0.9, 0.4, (0, 0, -1))
    p.box("bronze", (3.35, 5.8, 0.1), (0.7, 4.2, 5.6), rim=("brass", "udew", 1))
    wheel(p, (4.0, 4.6, 1.6), 3.4, turned(0, -90, 0), 8, 0.7, False, 6, "brass")
    zigzag(p, ((3.9, 8.2, -1.8), (3.9, 6.2, -0.4), (3.9, 5.6, -1.6), (3.9, 3.6, -0.6)), 0.9, 0.4, (1, 0, 0))
    p.box("bronze", (0.65, 5.6, 3.4), (4.2, 4.0, 0.8), rim=("brass", "udew", 1))
    p.horn("brass", ((2.4, 2.4, 3.6), (2.6, 4.0, 4.9), (2.4, 7.6, 4.6)), 0.8, 0.8, 5, tip=False)
    p.horn("glass", ((-0.8, 2.4, 3.6), (-1.0, 4.0, 4.9), (-0.8, 7.6, 4.6)), 0.7, 0.7, 5, tip=False, light=12)
    # the collar
    p.box("bronze", (0.7, 8.8, -3.55), (5.4, 2.2, 0.8), (-12, 0, 0), rim=("brass", "ud", 1))
    p.box("bronze", (0.7, 8.6, 3.55), (5.4, 2.2, 0.8), (12, 0, 0), rim=("brass", "ud", 1))
    p.box("bronze", (3.65, 8.8, 0), (0.8, 2.4, 7.0), (0, 0, -14), rim=("brass", "ud", 1))
    p.gem((0.65, 9.0, -4.2), 2.2, (-12, 0, 0), "glass", "brass", light=15)
    coil(p, (3.9, 9.2, 1.2), (0.5, 1, 0.1), 2.8, 0.75, 3)
    p.picture(lightning(rnd, 28, 36, (8, 2), (18, 33), 12, (0, 1, 5, 6, 10)), (5.2, 5.6, 0.4), (7.0, 9.0, 0.0), (0, 90, 0), sides="ns", light=15)
    return p


def storm_cloth(rnd, w, h):
    """A dark sky with a glow behind the bolt, a wide golden frame with corners like on an old chart."""
    image = Image.new("RGBA", (w, h))
    px = image.load()
    grain = {(x // 3, y // 3): rnd.uniform(-1, 1) for x in range(w) for y in range(h)}
    for y in range(h):
        t = y / (h - 1)
        for x in range(w):
            u = (x - (w - 1) / 2) / w
            glow = max(0, 1 - math.hypot(u * 2.2, (t - 0.5) * 1.5))
            c = mix(ramp(("#081030", "#0e1c50", "#142a70", "#1a3a88"), t), "#2c7ce0", 0.75 * glow**1.6)
            f = 1 + 0.12 * grain[x // 3, y // 3]
            d, e = min(x, w - 1 - x), min(y, h - 1 - y)
            line = d in (1, 2) or e in (1, 2) or d in (6, 7) and 8 <= e or e in (7,) and d >= 8 and d < 22 or d + e in (16, 17) and d < 12 and e < 12
            if line:
                c, f = ramp(("#fff0a0", "#e8b03c", "#945a18"), 0.2 + 0.5 * t + 0.2 * grain[x // 3, y // 3] + 0.15 * (d in (2, 7))), 1
            elif d == 0 or e == 0:
                c, f = rgb("#5a3210"), 1
            px[x, y] = tuple(int(max(0, min(255, v * f))) for v in c[:3]) + (255,)
    return image


def puff(p, at, size, seed=0):
    """A small cloud of blocks."""
    at = np.array(at, float)
    for dx, dy, dz, k in ((0, 0, 0, 1.0), (-0.75, -0.18, 0.1, 0.72), (0.78, -0.15, -0.1, 0.76), (0.3, 0.42, 0.05, 0.66), (-0.35, 0.34, 0, 0.6)):
        p.box("cloud", at + np.array((dx, dy, dz)) * size, (size * k * 1.15, size * k * 0.8, size * k * 0.7), (0, 0, 0), edge=0.6)


def storm_cape():
    """A stormy night in a golden frame: a great bolt of glass strikes out of it, small ones flash beside it, clouds of
    blocks roll over the hem."""
    p = Piece(211, DARK)
    rnd = p.rnd
    place, at = drape(p, storm_cloth(rnd, 60, 80))

    def on(x, y, off):
        return at(x, y, off)[0]

    zigzag(p, (on(2.6, 3.2, 1.3), on(-1.4, 8.2, 1.6), on(1.4, 9.0, 1.6), on(-1.8, 13.4, 1.7), on(0.6, 14.0, 1.7), on(-1.4, 18.6, 1.5)), 2.3, 0.9, (0, 0.1, 1), frame="bronze")
    for a, b, c in (((-0.6, 7.6), (-3.2, 9.0), (-3.6, 11.4)), ((0.6, 9.2), (3.6, 10.6), (3.4, 13.2)), ((-0.6, 12.4), (-3.2, 13.6), (-4.4, 16.0)), ((0.2, 14.2), (2.6, 15.0), (3.4, 17.4))):
        zigzag(p, (on(*a, 1.3), on(*b, 1.2), on(*c, 1.0)), 0.8, 0.5, (0, 0.1, 1))
    spot, out = place(0.5, 0.5, 2.4)
    flash = lightning(rnd, 56, 72, (34, 6), (20, 66), 12, (0, 1, 2, 6, 7))
    for v0, v1 in ((0.12, 0.42), (0.42, 0.72), (0.72, 1.0)):
        spot, out = place(0.5, (v0 + v1) / 2, 2.3)
        p.picture(flash, spot, (13.4, 20.4 * (v1 - v0), 0.0), turned(-math.degrees(math.atan2(out[1], out[2])), 0, 0), sides="ns", light=15,
                  rect=(0, round(72 * (v0 - 0.12) / 0.88), 56, round(72 * (v1 - 0.12) / 0.88)))
    for x, y, size in ((-5.6, 19.0, 2.5), (-2.2, 20.0, 2.9), (1.8, 19.8, 2.7), (5.4, 19.1, 2.5), (-4.0, 17.2, 1.7), (4.2, 17.0, 1.8)):
        puff(p, on(x, y, 1.0 + 0.2 * size), size)
    # the yoke: a wheel with a stone between plates of bronze
    p.horn("bronze", ((-5.3, 0.2, 0.7), (-2.6, -1.0, 1.8), (2.6, -1.0, 1.8), (5.3, 0.2, 0.7)), 2.0, 2.0, 7, tip=False, flat=0.7)
    p.horn("brass", ((-4.9, -0.8, 1.6), (-2.2, -2.4, 2.3), (2.2, -2.4, 2.3), (4.9, -0.8, 1.6)), 0.6, 0.6, 9, tip=False)
    wheel(p, (0, -1.2, 2.9), 4.6, turned(0, 180, 0), 12, 0.9, False, 12)
    p.round("brass", (4.9, 0.2, 1.7), 1.8, 1.0, (90, 0, 0), True)
    p.gem((4.9, 0.2, 2.3), 2.0, (0, 180, 0), "glass", "bronze", pair=True, light=15)
    return p


def storm_coat(coat):
    """Under the plates: leather on the arms with a bronze band, leather trousers with bronze knees."""
    top, low = coat(5), coat(6)
    top.sleeve("tan", 7, "bronze", trim="brass", tone=0.06)
    low.all("chest", 0, 12, "tan").all("leg", 0, 12, "tan", tone=0.03)
    low.put("leg", "front", 0.5, 2, 3, 4, "bronze", rim=("brass", "udew", 1)).put("leg", "outer", 1, 0, 2, 7, "bronze", rim=("brass", "ew", 1))
    return top, low


PIECES = {
    "glowa_helm_burzy": (storm_helm, "head"),
    "zbroja_burzy": (storm_armour, "body"),
    "rekawice_cyber": (storm_gauntlet, "arm"),
    "buty_cyber": (storm_boot, "leg"),
    "peleryna_burzy": (storm_cape, "cape"),
}
JOINTS = {"peleryna_burzy": CAPE_JOINTS}
COATS = {"zbroja_burzy": storm_coat}
