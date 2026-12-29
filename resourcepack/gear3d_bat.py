"""The set of the abyss: the lord of the bats in black steel, with skin between long bones, claws and cold violet light."""

import math

import numpy as np
from PIL import Image

import wings3d_kit
from gear3d_kit import MATERIALS, Piece, ramp, rgb, turned, unit
from gear3d_parts import CAPE_JOINTS, drape, web, wing

MATERIALS.update({
    "night": (("#07050c", "#120d1e", "#1f1832", "#31274c", "#4a3c6e", "#7e6cac"), "metal", 0.24, 1.0),
    "lilac": (("#240e42", "#421c74", "#6630a8", "#9054d8", "#bc88ff", "#f0dcff"), "metal", 0.26, 1.0),
    "flesh": (("#160628", "#2a0e48", "#461870", "#66269c", "#8c44cc", "#c48cff"), "skin", 0.2, 0.6),
    "bone": (("#241e30", "#443c54", "#6e6480", "#9c92ac", "#c8c0d2", "#f4f0f8"), "enamel", 0.2, 0.6),
    "curse": (("#5a08e0", "#7818ff", "#9434ff", "#ae5cff", "#c888ff", "#ecd4ff"), "plain", 0.0, 0.2),
})
DARK = "#08040e"
SKIN = ("#1a0830", "#38125e", "#5e2090", "#8a3cc4")
BRIGHT = ("#3c1268", "#6a28ac", "#9a4ce8")


# Half of a bat, from its middle to the tip of its wing: how far out, how far down.
BAT = ((0, 0.26), (0.035, 0.2), (0.075, 0.0), (0.13, 0.24), (0.27, 0.27), (0.5, 0.02), (0.74, 0.08), (1.0, 0.34), (0.93, 0.62), (0.8, 0.5), (0.69, 0.84), (0.53, 0.6),
       (0.38, 0.95), (0.25, 0.66), (0.13, 0.74), (0, 1.0))


def bat(size, tones=("#1c0a30", "#4c1c86", "#a45cff", "#e0b8ff"), wide=2.2):
    """A bat with spread wings as a sign of light: its outline shines, the skin is dark and veined. size: its height."""
    from PIL import ImageDraw

    h, w = size, round(size * wide) | 1
    image, c = Image.new("RGBA", (w, h), (0, 0, 0, 0)), (w - 1) / 2
    big = Image.new("L", (w * 4, h * 4), 0)
    for s in (-1, 1):
        ImageDraw.Draw(big).polygon([((c + 0.5 + s * u * (c + 0.5)) * 4, v * (h * 4 - 1)) for u, v in BAT], fill=255)
    solid = np.asarray(big.resize((w, h), Image.BOX)) > 115
    p = np.pad(solid, 1)
    for y in range(h):
        for x in range(w):
            if solid[y, x]:
                edge = not (p[y, x + 1] and p[y + 2, x + 1] and p[y + 1, x] and p[y + 1, x + 2])
                u, v = abs(x - c) / c, y / (h - 1)
                vein = u > 0.13 and abs((math.atan2(v - 0.05, u - 0.1) * 2.6) % 1 - 0.5) < 0.12
                colour = ramp(tones, 0.8 + 0.2 * (1 - v) if edge or u < 0.1 else 0.5 if vein else 0.3 + 0.1 * (1 - v) - 0.12 * u)
                image.putpixel((x, y), tuple(int(k) for k in colour) + (255,))
    return image


def flying_bat(p, at, size, m, lift=14, light=15):
    """The bat as a relief: its wings rise from the ground, its body stands out. at: its middle; it looks along -z of m."""
    picture = bat(round(size * 4))
    w, h = picture.width, picture.height
    for s in (-1, 1):
        k = m @ turned(0, s * lift, 0)
        half = w / 8
        x0, x1 = (0, w // 2 + 1) if s < 0 else (w // 2, w)
        p.picture(picture, np.array(at, float) + k @ (s * half / 2, 0, -0.1), (half + 0.1, h / 4, 0.0), k, sides="ns", light=light, rect=(x0, 0, x1, h))
    at = np.array(at, float)
    p.box("lilac", at + m @ (0, 0.02 * size, -0.35), (size * 0.2, size * 0.56, 0.7), m, light=light // 2)
    p.box("lilac", at + m @ (0, -size * 0.36, -0.25), (size * 0.1, size * 0.24, 0.5), m, light=light // 2)
    for s in (-1, 1):
        p.box("lilac", at + m @ (s * size * 0.075, size * 0.38, -0.4), (size * 0.08, size * 0.22, 0.5), m @ turned(0, 0, -s * 14), light=light // 2)
        p.box("black", at + m @ (s * size * 0.05, size * 0.2, -0.74), (size * 0.06, size * 0.06, 0.1), m)


def bat_helm():
    """A black helmet with the ears of a bat, two burning slits for eyes, fangs at the cheeks and wings at the temples."""
    p = Piece(141, DARK)
    # the skull
    p.box("night", (0, 9.3, 0.6), (5.0, 1.4, 7.6))
    p.box("night", (3.75, 8.5, 0.6), (3.7, 1.2, 7.8), (0, 0, -38), True)
    p.box("night", (0, 8.4, 4.7), (6.8, 1.2, 3.0), (42, 0, 0))
    p.box("night", (0, 8.7, -4.0), (6.2, 1.2, 3.2), (-36, 0, 0))
    p.box("night", (0, 4.8, 5.1), (7.4, 7.2, 1.0), rim=("lilac", "d", 1))
    p.box("night", (4.45, 4.8, 4.45), (1.9, 7.2, 1.0), (0, 45, 0), True, rim=("lilac", "d", 1))
    p.box("night", (5.05, 5.1, 1.0), (1.0, 6.6, 6.2), (0, 0, 0), True, rim=("lilac", "d", 1))
    # a row of spikes from the brow to the neck
    line = p.path(((0, 9.6, -3.6), (0, 11.0, 1.0), (0, 9.0, 5.6), (0, 5.0, 6.0)), 5)
    for i, spot in enumerate(line):
        out = unit((0, math.cos(i * 0.42 - 0.2), 0.45 + math.sin(i * 0.42 - 0.2)))
        long = (2.6, 3.6, 4.0, 3.6, 3.0, 2.4)[i]
        p.horn(["night", "bone"], (spot, spot + out * long * 0.6, spot + out * long + (0, -0.5, 0.7)), 1.5, 0.35, 3, flat=0.6)
    # the mask: black sockets, slanting eyes, a brow like a flying bat
    p.box("black", (0, 5.1, -4.3), (8.0, 3.0, 0.5))
    p.box("curse", (2.05, 5.0, -4.62), (2.5, 0.8, 0.3), (0, 0, 16), True, light=15)
    p.box("night", (2.5, 6.8, -4.95), (4.6, 1.7, 1.3), (0, -8, 18), True, rim=("lilac", "u", 1))
    p.box("night", (0, 4.9, -5.1), (1.5, 3.6, 1.3), (-6, 0, 0))
    p.box("lilac", (0, 3.0, -5.3), (1.0, 1.2, 1.0), (-6, 0, 45))
    p.box("night", (2.6, 3.7, -4.9), (3.4, 1.3, 1.1), (0, -14, -10), True, rim=("lilac", "d", 1))
    p.box("night", (4.8, 3.2, -3.5), (1.0, 5.2, 3.2), (0, 8, 0), True, rim=("lilac", "w", 1))
    p.horn(["night", "bone", "bone"], ((4.5, 2.4, -4.8), (4.3, 0.2, -5.6), (3.0, -1.4, -5.2)), 1.5, 0.35, 4, True)
    p.horn(["night", "bone"], ((3.0, 3.0, -5.3), (2.8, 1.7, -5.7), (2.2, 0.7, -5.4)), 0.9, 0.3, 3, True)
    p.gem((0, 7.9, -5.7), 2.6, (0, 0, 0), "amethyst", "lilac", light=15)
    # ears
    for y, w, x, tone in ((10.4, 3.2, 3.5, 0), (12.0, 2.7, 3.9, 0), (13.5, 2.0, 4.3, 0.03), (14.8, 1.3, 4.7, 0.06), (15.9, 0.7, 5.0, 0.1)):
        p.box("night", (x, y, -2.2 + (y - 10) * 0.12), (w, 1.9, 1.1), (-8, 14, -15), True, tone=tone)
    for y, w, x in ((10.7, 1.8, 3.35), (12.2, 1.4, 3.75), (13.5, 0.8, 4.12)):
        p.box("flesh", (x, y, -2.95 + (y - 10) * 0.12), (w, 1.7, 0.4), (-8, 14, -15), True, light=4)
    # wings at the temples
    wing(p, (5.8, 7.0, 0.6), ((9.0, 16.6, 2.2), (13.6, 13.0, 4.4), (14.2, 7.8, 6.2), (10.8, 3.6, 6.6)), SKIN, "night", "bone", 1.0, (6.0, 2.4, 3.6), 0.3, "#b070ff", bend=0.7)
    p.gem((5.9, 6.9, 0.2), 2.3, (0, -90, 0), "amethyst", "lilac", pair=True, light=12)
    return p


def bat_armour():
    """Black plates with a bat of light on the breast, a high collar, long spikes and skin hanging from the shoulders."""
    p = Piece(143, DARK)
    p.box("night", (0, 18.4, -2.6), (8.4, 11.0, 1.0))
    p.box("night", (2.3, 20.8, -3.5), (4.8, 5.6, 1.4), (8, -16, 0), True, rim=("lilac", "ud", 1))
    for y, wide, out, z in ((16.6, 4.3, -3.5, 16), (15.0, 4.1, -3.4, 16), (13.6, 3.9, -3.25, 16)):
        p.box("night", (wide / 2 - 0.2, y, out), (wide, 1.9, 1.0), (9, -9, z), True, rim=("lilac", "d", 1))
    flying_bat(p, (0, 20.4, -5.0), 4.3, turned(6, 0, 0), 14)
    for x, y in ((3.9, 17.4), (3.7, 15.6)):
        p.horn(["night", "bone"], ((x, y, -3.6), (x + 0.9, y - 0.2, -4.6), (x + 0.6, y + 0.9, -5.4)), 1.0, 0.3, 3, True)
    # the collar: skin between bones, it stands behind the head
    spots = [(6.4, 24.6, -1.4), (6.6, 24.7, 1.4), (4.6, 24.7, 3.6), (1.6, 24.7, 4.2)]
    tips = [(9.0, 29.6, -3.4), (9.8, 32.0, 0.8), (7.4, 33.0, 5.0), (2.6, 31.6, 6.4)]
    for a, b in zip(spots, tips):
        a, b = np.array(a), np.array(b)
        p.horn(["night", "night", "bone"], (a, (a + b) / 2 + (0.3, 0, 0.2), b), 0.95, 0.4, 5, True)
    for i in range(3):
        a, b = np.array(spots[i]), np.array(spots[i + 1])
        web(p, a, tips[i], tips[i + 1], SKIN, 0.24, 1, "#b070ff", True)
        web(p, b, a, tips[i + 1], ("#12061f", "#260c42"), 0.0, 0, None, True)
    # both halves meet at the back
    web(p, (0, 24.6, 4.3), (2.6, 31.6, 6.4), (-2.6, 31.6, 6.4), SKIN, 0.2, 1, "#b070ff")
    p.box("night", (4.4, 24.5, 0), (3.0, 1.5, 6.4), (0, 0, -20), True, rim=("lilac", "ew", 1))
    p.box("night", (0, 24.2, 2.6), (8.0, 1.6, 1.2))
    p.gem((0, 23.7, -4.5), 2.1, (10, 0, 0), "amethyst", "lilac", light=15)
    # shoulders: pointed plates, spikes that curve up
    arms = len(p.boxes)
    for at, size, z in (((6.8, 24.8, 0), (4.6, 1.2, 6.8), -26), ((8.5, 23.2, 0), (4.2, 1.2, 7.6), -50), ((9.6, 21.2, 0), (3.6, 1.1, 7.0), -72)):
        m = turned(0, 0, z)
        p.box("night", at, size, (0, 0, z), True)
        p.box("lilac", np.array(at) + m @ (size[0] / 2 - 0.1, 0.12, 0), (0.7, 1.4, size[2] + 0.4), (0, 0, z), True)
    for at, way, long in (((7.6, 25.2, -1.8), (0.55, 1, -0.3), 6.2), ((7.8, 25.2, 1.0), (0.7, 1, 0.2), 7.6), ((9.4, 23.8, -0.4), (1, 0.55, -0.1), 5.6)):
        at, way = np.array(at), unit(way)
        p.horn(["night", "night", "bone", "bone"], (at, at + way * long * 0.6 + (0.5, 0, 0), at + way * long + (-0.6, 0.9, 0)), 1.7, 0.35, 6, True)
    wing(p, (8.6, 23.6, 2.6), ((13.4, 24.4, 4.6), (13.6, 18.8, 5.0), (11.6, 14.6, 4.2)), SKIN, "night", "bone", 0.8, (8.6, 17.0, 3.0), 0.32, "#b070ff", bend=0.4)
    p.shoulders(arms)
    # belt, fangs, skin over the hips
    p.box("night", (0, 12.7, 0), (9.6, 1.7, 6.2))
    p.box("lilac", (0, 13.5, 0), (9.9, 0.5, 6.5))
    p.box("lilac", (0, 11.9, 0), (9.9, 0.5, 6.5))
    p.gem((0, 12.7, -3.7), 3.1, (0, 0, 0), "amethyst", "lilac", 1.2, light=15)
    for x in (2.2, 3.7):
        p.horn("bone", ((x, 12.0, -3.5), (x + 0.1, 11.0, -3.9), (x - 0.1, 9.9, -3.6)), 0.8, 0.25, 3, True)
    for s in (-1, 1):
        wing(p, (4.4, 12.4, s * 3.0), ((7.4, 9.0, s * 4.8), (6.0, 5.6, s * 4.9), (3.2, 5.0, s * 4.3)), SKIN, "night", "bone", 0.65, (0.9, 7.2, s * 3.6), 0.3, "#b070ff", veins=1)
    p.box("night", (5.35, 9.8, 0), (0.9, 4.6, 4.0), (0, 0, 12), True, rim=("lilac", "udew", 1))
    p.box("night", (5.8, 7.0, 0), (0.9, 2.1, 2.1), turned(0, 0, 12) @ turned(45, 0, 0), True, rim=("lilac", "udew", 1))
    # the back lies flat, so that a cape and wings fit over it
    p.box("night", (0, 18.4, 2.35), (8.2, 10.4, 0.7))
    p.box("night", (2.2, 19.4, 2.62), (3.7, 7.0, 0.6), (0, 0, 0), True, rim=("lilac", "udew", 1))
    p.box("lilac", (0, 18.4, 2.72), (0.9, 9.6, 0.6))
    return p


def bat_gauntlet():
    """A black gauntlet with the sign of the bat, a fin of skin along the forearm and long claws."""
    p = Piece(147, DARK)
    p.box("night", (1.3, -6.8, 0), (5.8, 5.0, 6.5))
    for s in (-1, 1):
        p.box("night", (1.5, -6.5, s * 3.4), (4.4, 4.2, 0.8), rim=("lilac", "ud", 1))
        p.picture(bat(13), (1.5, -6.5, s * 3.84), (4.4, 1.9, 0.0), sides="n" if s < 0 else "s", light=15)
    p.box("night", (4.45, -6.5, 0), (0.9, 4.3, 6.2), (0, 0, 3), rim=("lilac", "ud", 1))
    flying_bat(p, (5.1, -6.4, 0), 2.5, turned(0, -90, 3), 10)
    # the cuff in points
    for z, y in ((-2.3, -3.9), (0, -3.4), (2.3, -3.9)):
        p.box("night", (4.75, y, z), (0.8, 2.4, 2.4), turned(0, 0, -16) @ turned(45, 0, 0), rim=("lilac", "udew", 1))
    for s in (-1, 1):
        for x in (0.2, 2.6):
            p.box("night", (x, -4.0, s * 3.75), (2.3, 2.3, 0.7), turned(s * 14, 0, 0) @ turned(0, 0, 45), rim=("lilac", "udew", 1))
    # the fin
    root = np.array((4.8, -9.0, 0.6))
    wing(p, root, ((8.8, -8.4, 2.2), (10.0, -4.6, 2.8), (8.0, -0.8, 2.2)), SKIN, "night", "bone", 0.6, (5.0, -3.2, 0.9), 0.3, "#b070ff", pair=False, veins=1)
    # the wrist and the claws
    p.box("lilac", (1.3, -9.15, 0), (6.2, 0.7, 6.9))
    p.box("night", (1.25, -10.3, 0), (5.7, 2.2, 6.4))
    p.box("night", (4.2, -10.2, 0), (0.8, 2.2, 5.8), (0, 0, 3), rim=("lilac", "d", 1))
    for z in (-2.3, -0.77, 0.77, 2.3):
        p.box("night", (4.0, -11.5, z), (1.0, 1.5, 1.25), (0, 0, 8), rim=("lilac", "d", 1))
        p.horn(["bone", "bone"], ((3.4, -11.9, z), (4.4, -13.6, z * 1.04), (2.9, -15.4, z)), 0.95, 0.3, 4)
    p.horn(["bone", "bone"], ((0.4, -10.9, -3.3), (0.4, -12.4, -4.2), (0.6, -13.6, -3.3)), 1.0, 0.3, 4)
    return p


def bat_boot():
    """A black boot with claws, a cut stone on the shin and the wing of a bat at the ankle."""
    p = Piece(149, DARK)
    p.box("night", (0.7, 0.5, -0.9), (5.4, 1.0, 8.2), tone=-0.06)
    p.box("lilac", (0.7, 1.15, -0.9), (5.55, 0.35, 8.3))
    p.box("night", (0.65, 2.5, 0.1), (5.3, 2.4, 6.5))
    p.box("night", (0.65, 2.1, -3.8), (5.1, 1.7, 2.6), (-6, 0, 0), rim=("lilac", "u", 1))
    p.box("night", (0.65, 3.3, -3.0), (4.4, 1.0, 3.4), (-26, 0, 0), rim=("lilac", "d", 1))
    for x in (-1.1, 0.65, 2.4):
        p.horn(["night", "bone", "bone"], ((x, 2.0, -4.6), (x, 2.7, -6.4), (x, 0.3, -7.4)), 1.25, 0.35, 4)
    p.box("night", (0.6, 6.0, 0), (5.2, 5.2, 6.4))
    p.box("night", (0.65, 5.6, -3.5), (3.8, 4.4, 0.9), (-5, 0, 0), rim=("lilac", "udew", 1))
    p.gem((0.65, 6.0, -4.15), 2.7, (-5, 0, 0), "amethyst", "lilac", light=15)
    p.box("night", (3.35, 5.4, -0.6), (0.7, 4.0, 4.4), rim=("lilac", "udew", 1))
    p.box("night", (0.65, 5.4, 3.4), (4.2, 4.0, 0.8), rim=("lilac", "udew", 1))
    p.box("lilac", (0.65, 3.8, 0.4), (5.45, 0.5, 6.2))
    # the collar in points
    for z, y in ((-2.2, 8.8), (0, 9.6), (2.2, 8.8)):
        p.box("night", (3.6, y, z), (0.8, 2.6, 2.6), turned(0, 0, -14) @ turned(45, 0, 0), rim=("lilac", "udew", 1))
    for s in (-1, 1):
        for x, y in ((-0.6, 8.6), (1.9, 8.6)):
            p.box("night", (x, y, s * 3.5), (2.4, 2.4, 0.8), turned(s * 12, 0, 0) @ turned(0, 0, 45), rim=("lilac", "udew", 1))
    p.box("night", (0.65, 8.4, 0), (5.3, 1.2, 6.6))
    wing(p, (3.7, 5.2, 1.2), ((8.4, 13.0, 3.6), (9.6, 9.0, 6.6), (8.0, 5.0, 7.8)), SKIN, "night", "bone", 0.7, (4.0, 2.6, 4.0), 0.3, "#b070ff", pair=False, veins=1)
    p.gem((3.9, 5.2, 0.8), 2.0, (0, -90, 0), "amethyst", "lilac", light=12)
    p.horn(["night", "bone"], ((0.65, 2.6, 3.4), (0.65, 3.0, 5.2), (0.65, 5.2, 6.0)), 1.6, 0.35, 4)
    return p


def bat_cloth(rnd, w, h):
    """Black skin in folds, violet towards the hem, a border of dull violet metal."""
    image = Image.new("RGBA", (w, h))
    px = image.load()
    grain = {(x // 2, y // 3): rnd.uniform(-1, 1) for x in range(w) for y in range(h)}
    for y in range(h):
        t = y / (h - 1)
        for x in range(w):
            c = ramp(("#0c0716", "#150c26", "#22103e", "#3a1862", "#5a248e"), t)
            f = 1 + 0.12 * grain[x // 2, y // 3] - (0.22 if (x * 0.5 + y) % 13 < 1 else 0)
            d = min(x, w - 1 - x)
            if d in (1, 2):
                c, f = ramp(("#d8a8ff", "#9054d8", "#5a2c98"), 0.35 * (d - 1) + 0.5 * t), 1
            elif d in (0, 3):
                c, f = rgb("#2c1050" if d == 0 else "#08040e"), 1
            px[x, y] = tuple(int(max(0, min(255, v * f))) for v in c[:3]) + (255,)
    return image


def bat_cape():
    """The folded wings of a great bat: bones run down over the skin to claws at its hem, a bat of light flies on it."""
    p = Piece(151, DARK)
    rnd = p.rnd
    place, at = drape(p, bat_cloth(rnd, 60, 80))
    # bones, claws at their ends, and the skin cut out between them
    us = (0.03, 0.225, 0.41, 0.59, 0.775, 0.97)
    ends = []
    for i, u in enumerate(us):
        top = 0.36 + 0.28 * u
        spots = [place(top + (u - top) * min(1, v * 1.5 + 0.12) if 0 < i < 5 else u, v, 0.55)[0] for v in (0.03, 0.25, 0.5, 0.75, 0.97)]
        tip = spots[-1] + (spots[-1] - spots[-2]) * (0.62 if 0 < i < 5 else 0.4) + (0, 0, 0.5)
        p.horn(["night", "night", "night", "bone"], [*spots, tip][:1] + spots[1:] + [tip], 1.0, 0.45, 9)
        ends.append((spots[-1], tip))
    for (a, tip_a), (b, tip_b) in zip(ends, ends[1:]):
        middle = (a + b) / 2 + (0, 0.7, -0.35)
        low = (tip_a + tip_b) / 2
        wide, high = float(np.linalg.norm(b - a)) + 0.3, float(np.linalg.norm(low - middle)) + 0.2
        w, h = round(wide * 4), round(high * 4)
        picture = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        for x in range(w):
            u = abs(x / (w - 1) * 2 - 1)
            end = h * (0.42 + 0.58 * u**2.2)
            for y in range(h):
                if y <= end:
                    c = "#c88cff" if y > end - 1.6 else ramp(("#5a248e", "#7030ac", "#8a40cc"), y / h + rnd.uniform(-0.08, 0.08))
                    picture.putpixel((x, y), tuple(int(v) for v in rgb(c)) + (255,))
        y_ = unit(middle - low)
        x_ = unit(np.cross(y_, (0, 0, 1)))
        x_ = x_ if x_[0] > 0 else -x_
        p.picture(picture, (middle + low) / 2, (wide, high, 0.0), np.stack([x_, y_, np.cross(x_, y_)], 1), sides="ns")
    middle, out = at(0, 9.2, 1.5)
    lean = -math.degrees(math.atan2(out[1], out[2]))
    flying_bat(p, middle, 5.4, turned(lean, 0, 0) @ turned(0, 180, 0), 16)
    for y, size in ((3.8, 1.9), (14.6, 1.7), (17.6, 1.3)):
        p.gem(at(0, y, 1.3)[0], size, turned(lean, 180, 0), "amethyst", "lilac", 0.8, light=15)
    light = wings3d_kit.sparkle("#ffffff", "#b070ff")
    for i, (x, y) in enumerate(((-3.6, 4.6), (3.8, 5.4), (-4.4, 15.0), (4.6, 13.8))):
        p.picture(light[i * 3 % 8 :] + light[: i * 3 % 8], at(x, y, 1.6)[0], (1.5, 1.5, 0.0), sides="ns", light=15)
    # the yoke: plates like two folded wings with a skull of metal between them
    p.horn("night", ((-5.4, 0.3, 0.8), (-2.6, -1.0, 1.9), (2.6, -1.0, 1.9), (5.4, 0.3, 0.8)), 2.0, 2.0, 7, tip=False, flat=0.7)
    p.horn("lilac", ((-5.0, -0.7, 1.6), (-2.2, -2.8, 2.4), (2.2, -2.8, 2.4), (5.0, -0.7, 1.6)), 0.6, 0.6, 9, tip=False)
    for s in (-1, 1):
        p.horn(["night", "bone"], ((s * 5.0, 0.4, 1.6), (s * 6.6, 1.6, 2.4), (s * 7.4, 3.8, 2.2)), 1.3, 0.35, 4)
    p.round("lilac", (4.8, 0.2, 1.7), 1.7, 1.0, (90, 0, 0), True)
    p.gem((4.8, 0.2, 2.3), 1.9, (0, 180, 0), "amethyst", "lilac", pair=True, light=12)
    return p


def bat_coat(coat):
    """Under the plates: violet skin on the arms, black trousers with plates on the knees."""
    top, low = coat(5), coat(6)
    top.sleeve("flesh", 7, "night", trim="lilac")
    low.all("chest", 0, 12, "night").all("leg", 0, 12, "night", tone=-0.04)
    low.put("leg", "front", 0.5, 2, 3, 4, "night", rim=("lilac", "udew", 1)).put("leg", "outer", 1, 0, 2, 7, "flesh", rim=("lilac", "ew", 1))
    return top, low


PIECES = {
    "glowa_helm_nietoperza": (bat_helm, "head"),
    "zbroja_nietoperza": (bat_armour, "body"),
    "rekawice_otchlani": (bat_gauntlet, "arm"),
    "buty_otchlani": (bat_boot, "leg"),
    "peleryna_nocnego_nietoperza": (bat_cape, "cape"),
}
JOINTS = {"peleryna_nocnego_nietoperza": CAPE_JOINTS}
COATS = {"zbroja_nietoperza": bat_coat}
