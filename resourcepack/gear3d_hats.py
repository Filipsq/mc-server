"""Hats that belong to no set."""

import math

import numpy as np
from PIL import Image

import wings3d_kit
from gear3d_kit import MATERIALS, Piece, along, rgb, turned

MATERIALS["velvet"] = ("#160a38", "#24125a", "#381c86", "#5230b4", "#7450dc", "#a88cff"), "cloth", 0.24, 0.6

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
    "glowa_czarodziej": (wizard_hat, "head"),
}
